package com.searchevo.miuix.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class BackupImportSummary(
    val success: Boolean,
    val formatLabel: String = "",
    val engineCount: Int = 0,
    val shortcutCount: Int = 0,
    val wheelCount: Int = 0,
    val appPriorityCount: Int = 0,
    val iconCount: Int = 0,
    val errorMessage: String = "",
)

/**
 * Full Import & Export manager supporting:
 * 1) Native SearchEVO MIUIX `.evoBak` ZIP (`miuix_settings.json` + saved icon files)
 * 2) Original SearchEVO legacy `.evoBak` ZIP (`info.json` + saved `saveIcon-*` PNGs)
 * 3) Raw JSON fallback (`miuix_settings.json` or legacy `info.json`)
 */
object BackupManager {

    private const val NATIVE_SETTINGS_ENTRY = "miuix_settings.json"
    private const val LEGACY_INFO_ENTRY = "info.json"
    private const val MAX_JSON_ENTRY_BYTES = 4 * 1024 * 1024
    private const val MAX_ICON_ENTRY_BYTES = 2 * 1024 * 1024
    private const val MAX_TOTAL_UNCOMPRESSED_BYTES = 32L * 1024L * 1024L
    private const val MAX_ZIP_ENTRIES = 512

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        encodeDefaults = true
        prettyPrint = true
    }

    suspend fun exportBackupToUri(
        context: Context,
        uri: Uri,
        settings: UserSettings,
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val iconFiles = LinkedHashMap<String, File>()
            fun collectIcon(path: String): String {
                if (path.isBlank()) return ""
                val f = File(path)
                if (!f.exists() || !f.isFile) return ""
                val entryName = f.name
                iconFiles[entryName] = f
                return entryName
            }

            // Rewrite local absolute icon paths to portable entry names inside backup JSON
            val portableCenterSlot = settings.edgeConfig.wheelCenterSlot?.let { slot ->
                slot.copy(
                    customIconPath = collectIcon(slot.customIconPath),
                    children = emptyList(),
                )
            }
            val portableSettings = settings.copy(
                edgeConfig = settings.edgeConfig.copy(wheelCenterSlot = portableCenterSlot),
                engines = settings.engines.map { it.copy(customIconPath = collectIcon(it.customIconPath)) },
                shortcuts = settings.shortcuts.map { it.copy(customIconPath = collectIcon(it.customIconPath)) },
                wheelSlots = settings.wheelSlots.map { slot ->
                    slot.copy(
                        customIconPath = collectIcon(slot.customIconPath),
                        children = slot.children.take(WheelSlotItem.MAX_WHEEL_CHILDREN).map { child ->
                            child.copy(
                                customIconPath = collectIcon(child.customIconPath),
                                children = emptyList(),
                            )
                        },
                    )
                },
            )

            val settingsJson = json.encodeToString(UserSettings.serializer(), portableSettings)
            val os = context.contentResolver.openOutputStream(uri)
                ?: error("无法写入目标备份文件")

            os.use { rawOut ->
                ZipOutputStream(rawOut).use { zos ->
                    zos.putNextEntry(ZipEntry(NATIVE_SETTINGS_ENTRY))
                    zos.write(settingsJson.toByteArray(Charsets.UTF_8))
                    zos.closeEntry()

                    for ((name, file) in iconFiles) {
                        zos.putNextEntry(ZipEntry("files/icon/$name"))
                        file.inputStream().use { it.copyTo(zos) }
                        zos.closeEntry()
                    }
                }
            }
            iconFiles.size
        }
    }

    suspend fun importBackupFromUri(
        context: Context,
        uri: Uri,
        currentSettings: UserSettings,
    ): Pair<BackupImportSummary, UserSettings?> = withContext(Dispatchers.IO) {
        runCatching {
            val rawStream = context.contentResolver.openInputStream(uri)
                ?: return@withContext BackupImportSummary(false, errorMessage = "无法读取所选文件") to null

            rawStream.use { input ->
                val buffered = BufferedInputStream(input, 16 * 1024)
                buffered.mark(4)
                val header = ByteArray(4)
                var headerRead = 0
                while (headerRead < 4) {
                    val n = buffered.read(header, headerRead, 4 - headerRead)
                    if (n < 0) break
                    headerRead += n
                }
                buffered.reset()

                val isZip = headerRead == 4 &&
                    header[0] == 0x50.toByte() &&
                    header[1] == 0x4B.toByte() &&
                    header[2] == 0x03.toByte() &&
                    header[3] == 0x04.toByte()

                if (!isZip) {
                    val rawBytes = readBoundedBytes(buffered, MAX_JSON_ENTRY_BYTES)
                        ?: return@withContext BackupImportSummary(false, errorMessage = "备份文件过大（超过 4 MB 限制）") to null
                    val rawText = rawBytes.toString(Charsets.UTF_8).trim()
                    if (rawText.startsWith("{")) {
                        val obj = JSONObject(rawText)
                        return@withContext if (obj.has("search") || obj.has("shortcut") || obj.has("corner")) {
                            parseLegacyInfoJson(context, obj, emptyMap(), currentSettings)
                        } else {
                            parseNativeSettingsJson(rawText, emptyMap())
                        }
                    }
                    return@withContext BackupImportSummary(false, errorMessage = "不支持的备份文件格式（请选择 .evoBak 或 .zip 文件）") to null
                }

                var nativeJson: String? = null
                var legacyJson: String? = null
                val savedIconPathByName = LinkedHashMap<String, String>()
                var entryCount = 0
                var totalBytes = 0L

                ZipInputStream(buffered).use { zis ->
                    while (true) {
                        val entry = zis.nextEntry ?: break
                        entryCount++
                        if (entryCount > MAX_ZIP_ENTRIES) {
                            return@withContext BackupImportSummary(false, errorMessage = "备份压缩包条目数过多") to null
                        }
                        if (!entry.isDirectory) {
                            val name = entry.name.replace('\\', '/')
                            if (!name.contains("..")) {
                                val remaining = (MAX_TOTAL_UNCOMPRESSED_BYTES - totalBytes).coerceAtLeast(0L)
                                when {
                                    name == NATIVE_SETTINGS_ENTRY || name.endsWith("/$NATIVE_SETTINGS_ENTRY") -> {
                                        val limit = minOf(MAX_JSON_ENTRY_BYTES.toLong(), remaining).toInt()
                                        val bytes = readBoundedBytes(zis, limit)
                                            ?: return@withContext BackupImportSummary(false, errorMessage = "备份配置内容过大，已中止导入") to null
                                        totalBytes += bytes.size
                                        nativeJson = bytes.toString(Charsets.UTF_8)
                                    }
                                    name == LEGACY_INFO_ENTRY || name.endsWith("/$LEGACY_INFO_ENTRY") -> {
                                        val limit = minOf(MAX_JSON_ENTRY_BYTES.toLong(), remaining).toInt()
                                        val bytes = readBoundedBytes(zis, limit)
                                            ?: return@withContext BackupImportSummary(false, errorMessage = "备份配置内容过大，已中止导入") to null
                                        totalBytes += bytes.size
                                        legacyJson = bytes.toString(Charsets.UTF_8)
                                    }
                                    name.contains("icon/", ignoreCase = true) -> {
                                        val iconKey = name.substringAfterLast('/')
                                        if (iconKey.isNotBlank()) {
                                            val limit = minOf(MAX_ICON_ENTRY_BYTES.toLong(), remaining).toInt()
                                            val bytes = readBoundedBytes(zis, limit)
                                                ?: return@withContext BackupImportSummary(false, errorMessage = "备份文件解压体积超过限制，已中止导入") to null
                                            totalBytes += bytes.size
                                            if (bytes.isNotEmpty()) {
                                                IconStorage.saveIconBytes(context, bytes, iconKey)?.let { saved ->
                                                    savedIconPathByName[iconKey] = saved
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        zis.closeEntry()
                    }
                }

                when {
                    nativeJson != null -> parseNativeSettingsJson(nativeJson, savedIconPathByName)
                    legacyJson != null -> parseLegacyInfoJson(context, JSONObject(legacyJson), savedIconPathByName, currentSettings)
                    else -> BackupImportSummary(false, errorMessage = "压缩包中未找到 info.json 或 miuix_settings.json") to null
                }
            }
        }.getOrElse { err ->
            BackupImportSummary(false, errorMessage = "导入失败：${err.message ?: err.javaClass.simpleName}") to null
        }
    }

    private fun parseNativeSettingsJson(
        rawJson: String,
        iconMap: Map<String, String>,
    ): Pair<BackupImportSummary, UserSettings?> {
        val parsed = json.decodeFromString(UserSettings.serializer(), rawJson)
        fun resolveIcon(keyOrPath: String): String {
            if (keyOrPath.isBlank()) return ""
            val name = keyOrPath.substringAfterLast('/')
            return iconMap[name].orEmpty()
        }

        val restoredCenterSlot = parsed.edgeConfig.wheelCenterSlot
            ?.takeUnless { !it.isShellShortcut && it.uri.isCommandShortcut() }
            ?.let { slot ->
                slot.copy(
                    customIconPath = resolveIcon(slot.customIconPath),
                    children = emptyList(),
                )
            }
        val restored = parsed.copy(
            edgeConfig = parsed.edgeConfig.copy(wheelCenterSlot = restoredCenterSlot),
            engines = parsed.engines.map { it.copy(customIconPath = resolveIcon(it.customIconPath)) },
            shortcuts = parsed.shortcuts.filterNot { !it.isShellShortcut && it.uri.isCommandShortcut() }
                .map { it.copy(customIconPath = resolveIcon(it.customIconPath)) },
            wheelSlots = parsed.wheelSlots.filterNot { !it.isShellShortcut && it.uri.isCommandShortcut() }
                .take(WheelSlotItem.MAX_WHEEL_SLOTS)
                .map { slot ->
                    slot.copy(
                        customIconPath = resolveIcon(slot.customIconPath),
                        children = slot.children
                            .filterNot { !it.isShellShortcut && it.uri.isCommandShortcut() }
                            .take(WheelSlotItem.MAX_WHEEL_CHILDREN)
                            .map { child ->
                                child.copy(
                                    customIconPath = resolveIcon(child.customIconPath),
                                    children = emptyList(),
                                )
                            },
                    )
                },
        )
        return BackupImportSummary(
            success = true,
            formatLabel = "SearchEVO MIUIX 备份",
            engineCount = restored.engines.size,
            shortcutCount = restored.shortcuts.size,
            wheelCount = restored.wheelSlots.size,
            appPriorityCount = restored.usageCounts.size,
            iconCount = iconMap.size,
        ) to restored
    }

    /**
     * Parses original SearchEVO (`com.jwg.searchEVO`) `info.json` v3 backup format:
     * - `search[]` -> `engines` (including `%s` URLs, `externUrl` intents, app schemes, and saved custom icons)
     * - `shortcut[]` -> `shortcuts` + `shortcutUsageCounts` (preserving custom icons, ShortX/IceBox/System intents)
     * - `app[]` -> `usageCounts` (from `priority > 0`) + `pinnedAppOrder` (from `order >= 0`)
     * - `corner[]` -> `wheelSlots` (resolving `feature` cross-references into `shortcut[]` / `search[]`)
     */
    private fun parseLegacyInfoJson(
        context: Context,
        root: JSONObject,
        iconMap: Map<String, String>,
        current: UserSettings,
    ): Pair<BackupImportSummary, UserSettings?> {
        fun resolveLegacyIcon(raw: String?): String {
            val clean = raw?.trim().orEmpty()
            if (clean.isEmpty()) return ""
            val fileName = clean.substringAfterLast('/')
            return iconMap[fileName].orEmpty()
        }

        // 1) Parse Search Engines (`search`)
        val searchArr = root.optJSONArray("search") ?: JSONArray()
        data class LegacyEngineRec(
            val feature: String,
            val order: Int,
            val engine: SearchEngine,
            val pkgName: String,
        )
        val legacyEngines = ArrayList<LegacyEngineRec>()
        val engineByFeature = HashMap<String, LegacyEngineRec>()

        for (i in 0 until searchArr.length()) {
            val o = searchArr.optJSONObject(i) ?: continue
            val name = o.optString("name").trim()
            if (name.isEmpty()) continue
            val rawUrl = o.optString("url").trim()
            val externUrl = o.optString("externUrl").trim()
            val pkgName = o.optString("pkgName").trim()
            val template = when {
                rawUrl.isNotEmpty() -> rawUrl
                externUrl.isNotEmpty() -> externUrl
                pkgName.isNotEmpty() -> "app://$pkgName"
                else -> continue
            }
            val rawTag = o.optString("tag").trim()
            val cleanTag = EngineTags.normalize(rawTag).takeIf(EngineTags::isValid).orEmpty()
            val order = o.optInt("order", i)
            val feature = o.optString("feature").trim()
            val iconPath = resolveLegacyIcon(o.optString("icon"))
            val engine = SearchEngine(
                id = feature.ifBlank { "evo_eng_${i}_${UUID.randomUUID().toString().take(6)}" },
                name = name,
                urlTemplate = template,
                shortLabel = rawTag.ifBlank { name.take(2) },
                tag = cleanTag,
                enabled = true,
                customIconPath = iconPath,
            )
            val rec = LegacyEngineRec(feature, order, engine, pkgName)
            legacyEngines.add(rec)
            if (feature.isNotEmpty()) engineByFeature[feature] = rec
        }
        val importedEngines = legacyEngines.sortedBy { it.order }.map { it.engine }

        // 2) Parse Shortcuts (`shortcut`)
        val shortcutArr = root.optJSONArray("shortcut") ?: JSONArray()
        data class LegacyShortcutRec(
            val feature: String,
            val order: Int,
            val priority: Int,
            val hasIcon: Boolean,
            val item: AppShortcutItem,
        )
        val shortcutRecs = ArrayList<LegacyShortcutRec>()
        val shortcutByFeature = HashMap<String, LegacyShortcutRec>()
        val seenShortcutUris = HashSet<String>()
        val importedShortcutUsage = LinkedHashMap<String, Int>(current.shortcutUsageCounts)

        for (i in 0 until shortcutArr.length()) {
            val o = shortcutArr.optJSONObject(i) ?: continue
            val name = o.optString("name").trim()
            val pkg = o.optString("pkgName").trim()
            if (name.isEmpty() || pkg == "com.jwg.searchEVO") continue
            val targetClass = o.optString("targetClass").trim()
            val rawUri = o.optString("intentUri").trim()
            val resolvedUri = when {
                rawUri.isNotEmpty() -> rawUri
                pkg.isNotEmpty() && targetClass.isNotEmpty() -> "intent:#Intent;component=$pkg/$targetClass;end"
                else -> continue
            }
            if (resolvedUri.isCommandShortcut()) continue
            val dedupKey = "$name|$resolvedUri"
            if (!seenShortcutUris.add(dedupKey)) continue

            val appName = o.optString("appName").trim().ifBlank { "原版导入" }
            val order = o.optInt("order", -1)
            val priority = o.optInt("priority", 0)
            val feature = o.optString("feature").trim()
            val iconPath = resolveLegacyIcon(o.optString("icon"))
            val id = feature.ifBlank { "evo_sc_${i}_${UUID.randomUUID().toString().take(6)}" }
            val item = AppShortcutItem(
                id = id,
                name = name,
                category = appName,
                packageName = pkg,
                uri = resolvedUri,
                customIconPath = iconPath,
            )
            val rec = LegacyShortcutRec(feature, order, priority, iconPath.isNotBlank(), item)
            shortcutRecs.add(rec)
            if (feature.isNotEmpty()) shortcutByFeature[feature] = rec
            if (priority > 0) importedShortcutUsage[id] = maxOf(importedShortcutUsage[id] ?: 0, priority)
        }

        // Sort imported shortcuts so user's ordered, icon-customized, and high-priority items come first
        val legacyPinnedShortcuts = shortcutRecs.filter { it.order >= 0 }
            .sortedBy { it.order }
            .map { it.item.id }
        val sortedLegacyShortcuts = shortcutRecs.sortedWith(
            compareByDescending<LegacyShortcutRec> { it.order >= 0 }
                .thenBy { if (it.order >= 0) it.order else Int.MAX_VALUE }
                .thenByDescending { it.hasIcon }
                .thenByDescending { it.priority }
        ).map { it.item }

        // Keep user's existing shortcuts merged behind imported ones (deduplicated by URI)
        val importedUriSet = sortedLegacyShortcuts.map { it.uri }.toSet()
        val mergedShortcuts = (
            sortedLegacyShortcuts + current.shortcuts.filterNot { !it.isShellShortcut && it.uri in importedUriSet }
        ).take(260)

        // 3) Parse Apps (`app`) -> usage priorities & pinned order
        val appArr = root.optJSONArray("app") ?: JSONArray()
        val mergedUsage = LinkedHashMap<String, Int>(current.usageCounts)
        val orderedPins = ArrayList<Pair<Int, String>>()
        var appPriorityCount = 0

        for (i in 0 until appArr.length()) {
            val o = appArr.optJSONObject(i) ?: continue
            val pkg = o.optString("pkgName").trim()
            if (pkg.isEmpty() || pkg == context.packageName) continue
            val priority = o.optInt("priority", 0)
            val order = o.optInt("order", -1)
            if (priority > 0) {
                mergedUsage[pkg] = maxOf(mergedUsage[pkg] ?: 0, priority)
                appPriorityCount++
            }
            if (order >= 0) {
                orderedPins.add(order to pkg)
            }
        }
        val legacyPinned = orderedPins.sortedBy { it.first }.map { it.second }
        val mergedPinnedOrder = (legacyPinned + current.pinnedAppOrder).distinct()

        // 4) Parse Corner / Wheel Slots (`corner`)
        val cornerArr = root.optJSONArray("corner") ?: JSONArray()
        val importedWheel = ArrayList<WheelSlotItem>()
        for (i in 0 until cornerArr.length()) {
            if (importedWheel.size >= WheelSlotItem.MAX_WHEEL_SLOTS) break
            val o = cornerArr.optJSONObject(i) ?: continue
            val type = o.optString("type").trim()
            val feature = o.optString("feature").trim()
            val rawName = o.optString("name").trim()
            val pkg = o.optString("pkg").takeUnless { it == "null" }?.trim().orEmpty()
            val iconPath = resolveLegacyIcon(o.optString("icon"))

            when (type) {
                "OPEN_EVO" -> importedWheel.add(
                    WheelSlotItem(
                        id = "evo_wheel_search_$i",
                        label = rawName.ifBlank { "快搜" }.take(4),
                        type = WheelSlotType.BUILTIN,
                        action = EdgeTriggerAction.OVERLAY_SEARCH,
                        customIconPath = iconPath,
                    )
                )
                "PARTICIPLE" -> importedWheel.add(
                    WheelSlotItem(
                        id = "evo_wheel_jieba_$i",
                        label = "取词分词",
                        type = WheelSlotType.BUILTIN,
                        action = EdgeTriggerAction.SCREEN_CONTENT,
                        customIconPath = iconPath,
                    )
                )
                "SCREEN_CONTENT" -> importedWheel.add(
                    WheelSlotItem(
                        id = "evo_wheel_ocr_$i",
                        label = "屏幕识别",
                        type = WheelSlotType.BUILTIN,
                        action = EdgeTriggerAction.SCREEN_OCR,
                        customIconPath = iconPath,
                    )
                )
                "OPEN_SHORTCUT" -> {
                    val matchedSc = shortcutByFeature[feature]?.item
                    val uri = matchedSc?.uri.orEmpty()
                    val resolvedPkg = pkg.ifBlank { matchedSc?.packageName.orEmpty() }
                    val resolvedIcon = iconPath.ifBlank { matchedSc?.customIconPath.orEmpty() }
                    if (uri.isNotBlank() || resolvedPkg.isNotBlank()) {
                        importedWheel.add(
                            WheelSlotItem(
                                id = "evo_wheel_sc_$i",
                                label = rawName.ifBlank { matchedSc?.name ?: "捷径" }.take(4),
                                type = if (uri.isNotBlank()) WheelSlotType.SHORTCUT else WheelSlotType.APP,
                                packageName = resolvedPkg,
                                uri = uri,
                                customIconPath = resolvedIcon,
                            )
                        )
                    }
                }
                "SEARCH" -> {
                    val matchedEng = engineByFeature[feature]
                    val engUrl = matchedEng?.engine?.urlTemplate?.trim().orEmpty()
                    val resolvedPkg = pkg.ifBlank { matchedEng?.pkgName.orEmpty() }
                    val resolvedIcon = iconPath.ifBlank { matchedEng?.engine?.customIconPath.orEmpty() }
                    val isAppEngine = engUrl.startsWith("app://", ignoreCase = true)
                    val finalPkg = if (isAppEngine) engUrl.removePrefix("app://").trim().ifBlank { resolvedPkg } else resolvedPkg
                    if (engUrl.isNotBlank() || finalPkg.isNotBlank()) {
                        importedWheel.add(
                            WheelSlotItem(
                                id = "evo_wheel_eng_$i",
                                label = rawName.ifBlank { matchedEng?.engine?.name ?: "搜索" }.take(4),
                                type = if (engUrl.isNotBlank() && !isAppEngine) WheelSlotType.ENGINE else WheelSlotType.APP,
                                packageName = finalPkg,
                                uri = if (isAppEngine) "" else engUrl,
                                customIconPath = resolvedIcon,
                            )
                        )
                    }
                }
                "OPEN_APP" -> if (pkg.isNotBlank()) {
                    importedWheel.add(
                        WheelSlotItem(
                            id = "evo_wheel_app_$i",
                            label = rawName.ifBlank { pkg.substringAfterLast('.') }.take(4),
                            type = WheelSlotType.APP,
                            packageName = pkg,
                            customIconPath = iconPath,
                        )
                    )
                }
                "FREEFORM_FOREGROUND" -> importedWheel.add(
                    WheelSlotItem(
                        id = "evo_wheel_freeform_$i",
                        label = rawName.ifBlank { "小窗前台" }.take(4),
                        type = WheelSlotType.BUILTIN,
                        action = EdgeTriggerAction.FREEFORM_FOREGROUND,
                        customIconPath = iconPath,
                    )
                )
                "FREEZE_FOREGROUND" -> importedWheel.add(
                    WheelSlotItem(
                        id = "evo_wheel_freeze_$i",
                        label = rawName.ifBlank { "冻结前台" }.take(4),
                        type = WheelSlotType.BUILTIN,
                        action = EdgeTriggerAction.FREEZE_FOREGROUND,
                        customIconPath = iconPath,
                    )
                )
            }
        }

        val legacySetting = root.optJSONObject("setting")
        val baiduKey = legacySetting?.optString("baiduApiKey").orEmpty()
            .ifBlank { root.optString("baiduApiKey") }
            .ifBlank { legacySetting?.optString("baiduKey").orEmpty() }
        val baiduSecret = legacySetting?.optString("baiduSecretKey").orEmpty()
            .ifBlank { root.optString("baiduSecretKey") }
            .ifBlank { legacySetting?.optString("baiduSecret").orEmpty() }
        val xfAppId = legacySetting?.optString("xunfeiAppId").orEmpty()
            .ifBlank { root.optString("xunfeiAppId") }
            .ifBlank { legacySetting?.optString("xfAppId").orEmpty() }
        val xfApiKey = legacySetting?.optString("xunfeiApiKey").orEmpty()
            .ifBlank { root.optString("xunfeiApiKey") }
            .ifBlank { legacySetting?.optString("xfApiKey").orEmpty() }

        val updated = current.copy(
            engines = importedEngines.ifEmpty { current.engines },
            shortcuts = mergedShortcuts,
            wheelSlots = importedWheel.ifEmpty { current.wheelSlots },
            usageCounts = mergedUsage,
            shortcutUsageCounts = importedShortcutUsage,
            pinnedShortcutIds = (legacyPinnedShortcuts + current.pinnedShortcutIds).distinct(),
            pinnedAppOrder = mergedPinnedOrder,
            pinnedPackages = mergedPinnedOrder.toSet(),
            ocrConfig = current.ocrConfig.copy(
                baiduApiKey = baiduKey.ifBlank { current.ocrConfig.baiduApiKey },
                baiduSecretKey = baiduSecret.ifBlank { current.ocrConfig.baiduSecretKey },
                xunfeiAppId = xfAppId.ifBlank { current.ocrConfig.xunfeiAppId },
                xunfeiApiKey = xfApiKey.ifBlank { current.ocrConfig.xunfeiApiKey },
            ),
        )

        return BackupImportSummary(
            success = true,
            formatLabel = "原版 SearchEVO (.evoBak)",
            engineCount = importedEngines.size,
            shortcutCount = sortedLegacyShortcuts.size,
            wheelCount = importedWheel.size,
            appPriorityCount = appPriorityCount,
            iconCount = iconMap.size,
        ) to updated
    }

    private fun readBoundedBytes(input: InputStream, maxBytes: Int): ByteArray? {
        if (maxBytes <= 0) return null
        val baos = ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        var total = 0
        while (true) {
            val n = input.read(buf)
            if (n < 0) break
            total += n
            if (total > maxBytes) return null
            baos.write(buf, 0, n)
        }
        return baos.toByteArray()
    }
}
