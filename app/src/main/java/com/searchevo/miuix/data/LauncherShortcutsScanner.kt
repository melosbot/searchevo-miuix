package com.searchevo.miuix.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Resources
import android.content.res.XmlResourceParser
import android.net.Uri
import android.os.Process as AndroidProcess
import android.os.UserHandle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.util.Base64
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

data class ShortcutScanResult(
    val items: List<AppShortcutItem>,
    val staticCount: Int,
    val dynamicCount: Int,
)

/**
 * Scans desktop long-press App Shortcuts (`ShortcutManager` / `ShortcutInfo` and static XML)
 * from all installed apps:
 * - Static shortcuts from `<meta-data android:name="android.app.shortcuts" />` across both launcher
 *   aliases and concrete activities (`PackageManager.GET_ACTIVITIES or GET_META_DATA`).
 * - Dynamic and pinned shortcuts from the primary user's `shortcut_service` XML, only
 *   when Root reads are enabled. Diagnostic dumps do not preserve the published Intent.
 */
object LauncherShortcutsScanner {

    private const val ANDROID_NS = "http://schemas.android.com/apk/res/android"
    private const val FLAG_DYNAMIC = 1
    private const val FLAG_PINNED = 2
    private const val FLAG_MANIFEST = 32
    private const val FLAG_DISABLED = 64
    private const val MAX_DYNAMIC_PER_PKG = 12
    private const val MAX_SERVICE_OUTPUT_CHARS = 16 * 1024 * 1024

    suspend fun scan(context: Context, includeRootDynamic: Boolean): ShortcutScanResult = withContext(Dispatchers.IO) {
        val staticItems = scanStaticShortcuts(context)
        val dynamicItems = if (includeRootDynamic && AndroidProcess.myUserHandle() == UserHandle.getUserHandleForUid(0)) {
            scanDynamicShortcutsViaRoot(context)
        } else {
            emptyList()
        }
        ShortcutScanResult(
            items = staticItems + dynamicItems,
            staticCount = staticItems.size,
            dynamicCount = dynamicItems.size,
        )
    }

    private fun scanStaticShortcuts(context: Context): List<AppShortcutItem> {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val queryFlags = PackageManager.GET_META_DATA or
            PackageManager.MATCH_ALL or
            PackageManager.MATCH_DISABLED_COMPONENTS or
            PackageManager.MATCH_DISABLED_UNTIL_USED_COMPONENTS
        val launcherResolves = runCatching { pm.queryIntentActivities(mainIntent, queryFlags) }.getOrDefault(emptyList())

        val candidateActivities = ArrayList<ActivityInfo>(launcherResolves.size * 2)
        val seenPackages = HashSet<String>()

        for (ri in launcherResolves) {
            val ai = ri.activityInfo ?: continue
            val pkg = ai.packageName ?: continue
            if (pkg == context.packageName) continue
            candidateActivities.add(ai)
            if (seenPackages.add(pkg)) {
                val pkgFlags = PackageManager.GET_ACTIVITIES or
                    PackageManager.GET_META_DATA or
                    PackageManager.MATCH_DISABLED_COMPONENTS or
                    PackageManager.MATCH_DISABLED_UNTIL_USED_COMPONENTS
                runCatching { pm.getPackageInfo(pkg, pkgFlags).activities }.getOrNull()?.forEach { act ->
                    if (act.metaData?.containsKey("android.app.shortcuts") == true) {
                        candidateActivities.add(act)
                    }
                }
            }
        }

        val result = ArrayList<AppShortcutItem>()
        val scannedXmlKeys = HashSet<String>()
        val seenUris = HashSet<String>()
        val labelCache = HashMap<String, String>()
        val resCache = HashMap<String, Resources?>()

        for (ai in candidateActivities) {
            val pkg = ai.packageName ?: continue
            val meta = ai.metaData ?: continue
            if (!meta.containsKey("android.app.shortcuts")) continue

            val resId = meta.getInt("android.app.shortcuts", 0)
            val xmlKey = "$pkg:$resId"
            if (!scannedXmlKeys.add(xmlKey)) continue

            val appLabel = labelCache.getOrPut(pkg) {
                resolveAppLabel(pm, pkg)
            }
            val appRes = resCache.getOrPut(pkg) {
                runCatching { pm.getResourcesForApplication(pkg) }.getOrNull()
            }

            runCatching {
                ai.loadXmlMetaData(pm, "android.app.shortcuts")?.use { parser ->
                    val parsed = parseStaticShortcutsXml(parser, pkg, appLabel, appRes)
                    for (item in parsed) {
                        if (seenUris.add("${item.packageName}|${item.uri}")) {
                            result.add(item)
                        }
                    }
                }
            }
        }
        return result
    }

    private fun parseStaticShortcutsXml(
        parser: XmlResourceParser,
        pkg: String,
        appLabel: String,
        appRes: Resources?,
    ): List<AppShortcutItem> {
        val items = ArrayList<AppShortcutItem>()
        var inShortcut = false
        var shortcutEnabled = true
        var shortcutId = ""
        var shortLabel = ""
        var longLabel = ""
        val shortcutIntents = ArrayList<Intent>()
        var currentIntent: Intent? = null

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "shortcut" -> {
                        inShortcut = true
                        shortcutEnabled = parser.getAttributeBooleanValue(ANDROID_NS, "enabled", true)
                        shortcutId = parser.getAttributeValue(ANDROID_NS, "shortcutId").orEmpty().trim()
                        shortLabel = resolveXmlAttrText(parser, "shortcutShortLabel", appRes)
                        longLabel = resolveXmlAttrText(parser, "shortcutLongLabel", appRes)
                        shortcutIntents.clear()
                        currentIntent = null
                    }
                    "intent" -> if (inShortcut && shortcutEnabled) {
                        currentIntent = buildStaticIntentFromTag(parser, pkg, appRes)
                    }
                    "extra" -> if (currentIntent != null) {
                        val name = parser.getAttributeValue(ANDROID_NS, "name").orEmpty().trim()
                        val rawVal = resolveXmlAttrText(parser, "value", appRes)
                        if (name.isNotEmpty() && rawVal.isNotEmpty()) {
                            putXmlExtra(currentIntent, name, rawVal)
                        }
                    }
                    "categories" -> if (currentIntent != null) {
                        val cat = parser.getAttributeValue(ANDROID_NS, "name").orEmpty().trim()
                        if (cat.isNotEmpty()) currentIntent.addCategory(cat)
                    }
                }
                XmlPullParser.END_TAG -> when (parser.name) {
                    "intent" -> {
                        currentIntent?.let { shortcutIntents.add(it) }
                        currentIntent = null
                    }
                    "shortcut" -> {
                        val targetIntent = shortcutIntents.lastOrNull()
                        val rawLabel = shortLabel.ifBlank { longLabel }.trim()
                        if (inShortcut && shortcutEnabled && targetIntent != null && rawLabel.isNotEmpty()) {
                            val uri = targetIntent.toUri(Intent.URI_INTENT_SCHEME)
                            if (uri.isNotBlank()) {
                                val displayName = formatShortcutName(appLabel, rawLabel)
                                val safeIdKey = shortcutId.ifBlank { rawLabel.hashCode().toString() }
                                items.add(
                                    AppShortcutItem(
                                        id = "sys_static_${pkg}_$safeIdKey",
                                        name = displayName,
                                        category = appLabel,
                                        packageName = pkg,
                                        uri = uri,
                                    )
                                )
                            }
                        }
                        inShortcut = false
                        currentIntent = null
                        shortcutIntents.clear()
                    }
                }
            }
            event = parser.next()
        }
        return items
    }

    private fun buildStaticIntentFromTag(
        parser: XmlResourceParser,
        defaultPkg: String,
        appRes: Resources?,
    ): Intent {
        val action = resolveXmlAttrText(parser, "action", appRes)
        val targetPkg = resolveXmlAttrText(parser, "targetPackage", appRes).ifBlank { defaultPkg }
        val targetClsRaw = resolveXmlAttrText(parser, "targetClass", appRes)
        val data = resolveXmlAttrText(parser, "data", appRes)
        val mimeType = resolveXmlAttrText(parser, "mimeType", appRes)

        return Intent().apply {
            this.action = action.ifBlank { Intent.ACTION_VIEW }
            if (targetClsRaw.isNotEmpty()) {
                val fullCls = if (targetClsRaw.startsWith(".")) targetPkg + targetClsRaw else targetClsRaw
                component = ComponentName(targetPkg, fullCls)
            } else {
                `package` = targetPkg
            }
            when {
                data.isNotEmpty() && mimeType.isNotEmpty() -> setDataAndType(Uri.parse(data), mimeType)
                data.isNotEmpty() -> this.data = Uri.parse(data)
                mimeType.isNotEmpty() -> type = mimeType
            }
        }
    }

    private fun resolveXmlAttrText(parser: XmlResourceParser, attrName: String, appRes: Resources?): String {
        val resId = parser.getAttributeResourceValue(ANDROID_NS, attrName, 0)
        if (resId != 0 && appRes != null) {
            runCatching { return appRes.getString(resId).trim() }
        }
        val raw = parser.getAttributeValue(ANDROID_NS, attrName)?.trim().orEmpty()
        if (raw.startsWith("@") && appRes != null) {
            val parsedId = raw.drop(1).toIntOrNull()
            if (parsedId != null && parsedId != 0) {
                runCatching { return appRes.getString(parsedId).trim() }
            }
        }
        return raw
    }

    private fun putXmlExtra(intent: Intent, name: String, rawVal: String) {
        when {
            rawVal.equals("true", ignoreCase = true) -> intent.putExtra(name, true)
            rawVal.equals("false", ignoreCase = true) -> intent.putExtra(name, false)
            else -> intent.putExtra(name, rawVal)
        }
    }

    private fun scanDynamicShortcutsViaRoot(context: Context): List<AppShortcutItem> {
        val script = """
            for dir in /data/system_ce/0/shortcut_service/packages /data/system_ce/0/shortcut_service; do
              [ -d "${'$'}dir" ] || continue
              for f in "${'$'}dir"/*.xml; do
                [ -f "${'$'}f" ] || continue
                echo "===EVO_PKG_START:${'$'}(basename "${'$'}f" .xml)==="
                if command -v base64 >/dev/null 2>&1; then
                  echo "===EVO_FMT:B64==="
                  base64 "${'$'}f" 2>/dev/null || true
                else
                  echo "===EVO_FMT:RAW==="
                  cat "${'$'}f" 2>/dev/null || true
                fi
                echo ""
                echo "===EVO_PKG_END==="
              done
            done
            exit 0
        """.trimIndent()

        val output = runRootShell(script, timeoutSec = 15L) ?: return emptyList()
        if (!output.contains("===EVO_PKG_START:")) return emptyList()

        val pm = context.packageManager
        val discovered = ArrayList<AppShortcutItem>()
        val startMarker = "===EVO_PKG_START:"
        val b64Marker = "===EVO_FMT:B64==="
        val rawMarker = "===EVO_FMT:RAW==="
        val endMarker = "===EVO_PKG_END==="
        val seenXmlPackages = HashSet<String>()

        var cursor = 0
        while (true) {
            val startIdx = output.indexOf(startMarker, cursor)
            if (startIdx < 0) break
            val headerEnd = output.indexOf("===", startIdx + startMarker.length)
            if (headerEnd < 0) break
            val fileStem = output.substring(startIdx + startMarker.length, headerEnd).trim()
            val bodyStart = headerEnd + 3
            val endIdx = output.indexOf(endMarker, bodyStart)
            if (endIdx < 0) break
            cursor = endIdx + endMarker.length

            if (fileStem.isBlank() || fileStem == context.packageName) continue
            val isMonolithic = fileStem == "shortcuts"
            if (!isMonolithic && ('.' !in fileStem || fileStem in seenXmlPackages)) continue

            val rawBody = output.substring(bodyStart, endIdx)
            val xmlContent = decodeBlockToXml(rawBody, b64Marker, rawMarker) ?: continue

            if (isMonolithic) {
                val perPkgItems = runCatching { parseMonolithicShortcutsXml(xmlContent, context, pm, seenXmlPackages) }
                    .getOrDefault(emptyList())
                discovered.addAll(perPkgItems)
            } else {
                val appInfo = runCatching {
                    pm.getApplicationInfo(fileStem, PackageManager.MATCH_DISABLED_COMPONENTS)
                }.getOrNull() ?: continue
                val appLabel = runCatching { pm.getApplicationLabel(appInfo).toString().trim() }
                    .getOrNull().takeUnless { it.isNullOrEmpty() } ?: fileStem
                val appRes = runCatching { pm.getResourcesForApplication(fileStem) }.getOrNull()

                runCatching { parseServicePackageXml(xmlContent, fileStem, appLabel, appRes) }.getOrNull()
                    ?.takeIf { it.isNotEmpty() }
                    ?.let {
                        seenXmlPackages.add(fileStem)
                        discovered.addAll(it)
                    }
            }
        }
        return discovered
    }

    private fun decodeBlockToXml(rawBody: String, b64Marker: String, rawMarker: String): String? {
        val b64Idx = rawBody.indexOf(b64Marker)
        if (b64Idx >= 0) {
            val b64Payload = rawBody.substring(b64Idx + b64Marker.length).replace(Regex("\\s+"), "")
            if (b64Payload.isEmpty()) return null
            val bytes = runCatching { Base64.getMimeDecoder().decode(b64Payload) }.getOrNull() ?: return null
            val decoded = AbxXmlDecoder.decodeToXmlOrNull(bytes)?.trim().orEmpty()
            val xmlStart = decoded.indexOf('<')
            return if (xmlStart >= 0) decoded.substring(xmlStart) else null
        }
        val rawIdx = rawBody.indexOf(rawMarker)
        val body = if (rawIdx >= 0) rawBody.substring(rawIdx + rawMarker.length) else rawBody
        val xmlStart = body.indexOf('<')
        return if (xmlStart >= 0) body.substring(xmlStart).trim() else null
    }

    private fun parseMonolithicShortcutsXml(
        xmlContent: String,
        context: Context,
        pm: PackageManager,
        seenXmlPackages: MutableSet<String>,
    ): List<AppShortcutItem> {
        val parser = XmlPullParserFactory.newInstance().newPullParser()
        parser.setInput(StringReader(xmlContent))
        val rootEvent = parser.nextTag()
        if (rootEvent != XmlPullParser.START_TAG) return emptyList()
        if (parser.name == "package") {
            val pkg = parser.getAttributeValue(null, "name")?.trim().orEmpty()
            if (pkg.isBlank() || pkg == context.packageName || '.' !in pkg || pkg in seenXmlPackages) return emptyList()
            val appInfo = runCatching { pm.getApplicationInfo(pkg, PackageManager.MATCH_DISABLED_COMPONENTS) }.getOrNull() ?: return emptyList()
            val appLabel = runCatching { pm.getApplicationLabel(appInfo).toString().trim() }.getOrNull().takeUnless { it.isNullOrEmpty() } ?: pkg
            val appRes = runCatching { pm.getResourcesForApplication(pkg) }.getOrNull()
            val items = parseCurrentPackageNode(parser, pkg, appLabel, appRes)
            if (items.isNotEmpty()) seenXmlPackages.add(pkg)
            return items
        }
        if (parser.name != "user") return emptyList()
        val out = ArrayList<AppShortcutItem>()
        parser.forEachChild { child ->
            if (child.name != "package") return@forEachChild
            val pkg = child.getAttributeValue(null, "name")?.trim().orEmpty()
            if (pkg.isBlank() || pkg == context.packageName || '.' !in pkg || pkg in seenXmlPackages) return@forEachChild
            val appInfo = runCatching { pm.getApplicationInfo(pkg, PackageManager.MATCH_DISABLED_COMPONENTS) }.getOrNull() ?: return@forEachChild
            val appLabel = runCatching { pm.getApplicationLabel(appInfo).toString().trim() }.getOrNull().takeUnless { it.isNullOrEmpty() } ?: pkg
            val appRes = runCatching { pm.getResourcesForApplication(pkg) }.getOrNull()
            val items = parseCurrentPackageNode(child, pkg, appLabel, appRes)
            if (items.isNotEmpty()) {
                seenXmlPackages.add(pkg)
                out.addAll(items)
            }
        }
        return out
    }

    internal fun parseServicePackageXml(
        xmlContent: String,
        pkg: String,
        appLabel: String,
        appRes: Resources?,
    ): List<AppShortcutItem> {
        val parser = XmlPullParserFactory.newInstance().newPullParser()
        parser.setInput(StringReader(xmlContent))
        if (parser.nextTag() != XmlPullParser.START_TAG) return emptyList()
        return when (parser.name) {
            "package" -> {
                if (parser.getAttributeValue(null, "name") != pkg) emptyList()
                else parseCurrentPackageNode(parser, pkg, appLabel, appRes)
            }
            "user" -> {
                var matched: List<AppShortcutItem> = emptyList()
                parser.forEachChild { child ->
                    if (child.name == "package" && child.getAttributeValue(null, "name") == pkg) {
                        matched = parseCurrentPackageNode(child, pkg, appLabel, appRes)
                    }
                }
                matched
            }
            else -> emptyList()
        }
    }

    private fun parseCurrentPackageNode(
        parser: XmlPullParser,
        pkg: String,
        appLabel: String,
        appRes: Resources?,
    ): List<AppShortcutItem> {
        val candidates = ArrayList<Pair<Int, AppShortcutItem>>()
        val seenIds = HashSet<String>()
        parser.forEachChild shortcut@{ entry ->
            if (entry.name != "shortcut") return@shortcut
            val flagsRaw = entry.getAttributeValue(null, "flags")?.trim() ?: return@shortcut
            val flags = if (flagsRaw.startsWith("0x", ignoreCase = true)) {
                flagsRaw.drop(2).toIntOrNull(16)
            } else {
                flagsRaw.toIntOrNull()
            } ?: return@shortcut
            if (flags and (FLAG_DISABLED or FLAG_MANIFEST) != 0 || flags and (FLAG_DYNAMIC or FLAG_PINNED) == 0) {
                return@shortcut
            }
            val id = entry.getAttributeValue(null, "id")?.takeIf { it.isNotBlank() } ?: return@shortcut
            val label = resolveServiceShortcutLabel(entry, pkg, appRes).takeIf { it.isNotBlank() } ?: return@shortcut
            val rank = entry.getAttributeValue(null, "rank")?.toIntOrNull() ?: Int.MAX_VALUE
            val shortcutActivity = entry.getAttributeValue(null, "activity")?.trim()
            var lastIntent: Intent? = null
            entry.forEachChild { node ->
                if (node.name == "intent") lastIntent = parsePublishedIntent(node, shortcutActivity, pkg)
            }
            val target = lastIntent?.bindToShortcutPublisher(pkg) ?: return@shortcut
            if (!seenIds.add(id)) return@shortcut
            candidates.add(
                rank to AppShortcutItem(
                    id = "sys_dyn_${pkg}_$id",
                    name = formatShortcutName(appLabel, label),
                    category = appLabel,
                    packageName = pkg,
                    uri = target.toUri(Intent.URI_INTENT_SCHEME),
                )
            )
        }
        return candidates.sortedBy { it.first }.take(MAX_DYNAMIC_PER_PKG).map { it.second }
    }

    private inline fun XmlPullParser.forEachChild(onChild: (XmlPullParser) -> Unit) {
        val parentDepth = depth
        var event = next()
        while (event != XmlPullParser.END_DOCUMENT && (event != XmlPullParser.END_TAG || depth > parentDepth)) {
            if (event == XmlPullParser.START_TAG && depth == parentDepth + 1) onChild(this)
            event = next()
        }
    }

    private fun parsePublishedIntent(
        parser: XmlPullParser,
        shortcutActivity: String?,
        pkg: String,
    ): Intent? {
        val base = parser.getAttributeValue(null, "intent-base")?.takeIf { it.isNotBlank() }
            ?: parser.getAttributeValue(null, "intent")?.takeIf { it.isNotBlank() }
            ?: return null
        val parseFlags = if (base.startsWith("intent:", ignoreCase = true)) Intent.URI_INTENT_SCHEME else 0
        val intent = runCatching { Intent.parseUri(base, parseFlags) }.getOrNull() ?: return null
        if (intent.component == null && intent.data == null && !shortcutActivity.isNullOrBlank()) {
            ComponentName.unflattenFromString(shortcutActivity)
                ?.takeIf { it.packageName == pkg }
                ?.let { intent.component = it }
        }
        var canSerialize = true
        parser.forEachChild { node ->
            if (node.name == "extras") {
                node.forEachChild { extra ->
                    if (!applyPersistableExtra(extra, intent)) canSerialize = false
                }
            }
        }
        // Intent.toUri preserves scalar extras only. Do not publish a partially reconstructed action.
        return intent.takeIf { canSerialize }
    }

    private fun resolveServiceShortcutLabel(
        parser: XmlPullParser,
        pkg: String,
        appRes: Resources?,
    ): String {
        val directTitle = parser.getAttributeValue(null, "title")?.trim().orEmpty()
        if (directTitle.isNotEmpty()) return directTitle
        val titleId = parser.getAttributeValue(null, "titleid")?.toIntOrNull() ?: 0
        if (titleId != 0 && appRes != null) {
            runCatching { return appRes.getString(titleId).trim() }
        }
        val titleResName = parser.getAttributeValue(null, "titlename")?.trim().orEmpty()
        if (titleResName.isNotEmpty()) {
            resolveResName(titleResName, pkg, appRes)?.let { return it }
        }
        val directText = parser.getAttributeValue(null, "text")?.trim().orEmpty()
        if (directText.isNotEmpty()) return directText
        val textId = parser.getAttributeValue(null, "textid")?.toIntOrNull() ?: 0
        if (textId != 0 && appRes != null) {
            runCatching { return appRes.getString(textId).trim() }
        }
        val textResName = parser.getAttributeValue(null, "textname")?.trim().orEmpty()
        if (textResName.isNotEmpty()) {
            resolveResName(textResName, pkg, appRes)?.let { return it }
        }
        return ""
    }

    private fun applyPersistableExtra(parser: XmlPullParser, intent: Intent): Boolean {
        val key = parser.getAttributeValue(null, "name") ?: return false
        val value = parser.getAttributeValue(null, "value")
        when (parser.name) {
            "string" -> intent.putExtra(key, value ?: parser.nextText())
            "boolean" -> intent.putExtra(key, value?.toBooleanStrictOrNull() ?: return false)
            "int" -> intent.putExtra(key, value?.toIntOrNull() ?: return false)
            "long" -> intent.putExtra(key, value?.toLongOrNull() ?: return false)
            "float" -> intent.putExtra(key, value?.toFloatOrNull() ?: return false)
            "double" -> intent.putExtra(key, value?.toDoubleOrNull() ?: return false)
            "short" -> intent.putExtra(key, value?.toShortOrNull() ?: return false)
            "byte" -> intent.putExtra(key, value?.toByteOrNull() ?: return false)
            "null" -> Unit
            else -> return false
        }
        return true
    }

    private fun resolveResName(rawName: String, defaultPkg: String, appRes: Resources?): String? {
        if (appRes == null || rawName.isBlank() || rawName == "null") return null
        val clean = rawName.trim()
        val colonIdx = clean.indexOf(':')
        val pkgName = if (colonIdx > 0) clean.substring(0, colonIdx) else defaultPkg
        val rest = if (colonIdx > 0) clean.substring(colonIdx + 1) else clean
        val slashIdx = rest.indexOf('/')
        val type = if (slashIdx > 0) rest.substring(0, slashIdx) else "string"
        val entry = if (slashIdx > 0) rest.substring(slashIdx + 1) else rest
        val id = runCatching { appRes.getIdentifier(entry, type, pkgName) }.getOrDefault(0)
        if (id == 0) return null
        return runCatching { appRes.getString(id).trim() }.getOrNull()?.takeIf { it.isNotEmpty() }
    }

    private fun resolveAppLabel(pm: PackageManager, pkg: String): String {
        return runCatching {
            val appInfo = pm.getApplicationInfo(pkg, PackageManager.MATCH_DISABLED_COMPONENTS)
            pm.getApplicationLabel(appInfo).toString().trim()
        }.getOrNull().takeUnless { it.isNullOrEmpty() } ?: pkg
    }

    private fun formatShortcutName(appLabel: String, rawLabel: String): String {
        return if (rawLabel.contains(appLabel, ignoreCase = true)) {
            rawLabel
        } else {
            "$appLabel · $rawLabel"
        }
    }

    private fun runRootShell(cmd: String, timeoutSec: Long): String? = runCatching {
        val proc = ProcessBuilder("su", "-c", cmd).redirectErrorStream(true).start()
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(timeoutSec)
        val output = FutureTask {
            proc.inputStream.bufferedReader().use { reader ->
                val result = StringBuilder()
                val buffer = CharArray(8192)
                while (true) {
                    val count = reader.read(buffer)
                    if (count == -1) break
                    if (result.length + count > MAX_SERVICE_OUTPUT_CHARS) {
                        proc.destroyForcibly()
                        return@use null
                    }
                    result.append(buffer, 0, count)
                }
                result.toString()
            }
        }
        try {
            // Drain the pipe while the read-only scan is still running.
            thread(name = "launcher-shortcut-output", isDaemon = true) { output.run() }
            if (!proc.waitFor(timeoutSec, TimeUnit.SECONDS) || proc.exitValue() != 0) return@runCatching null
            output.get((deadline - System.nanoTime()).coerceAtLeast(0), TimeUnit.NANOSECONDS)
        } finally {
            if (proc.isAlive) proc.destroyForcibly()
            output.cancel(true)
        }
    }.getOrNull()
}
