package com.searchevo.miuix.data

import android.Manifest
import android.app.ActivityOptions
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import android.provider.Telephony
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.content.ContextCompat
import com.searchevo.miuix.QrScanActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class RawInstalledApp(
    val packageName: String,
    val label: String,
    val fullPinyin: String,
    val initials: String,
    val isFrozen: Boolean,
)

fun projectInstalledApps(
    raw: List<RawInstalledApp>,
    pinnedOrder: List<String>,
    hiddenPackages: Set<String>,
    usageCounts: Map<String, Int>,
): List<InstalledApp> {
    if (raw.isEmpty()) return emptyList()
    val pinIndexMap = pinnedOrder.withIndex().associate { it.value to it.index }
    return raw.map { item ->
        val pinIdx = pinIndexMap[item.packageName]
        InstalledApp(
            packageName = item.packageName,
            label = item.label,
            fullPinyin = item.fullPinyin,
            initials = item.initials,
            isPinned = pinIdx != null,
            pinOrder = pinIdx ?: Int.MAX_VALUE,
            isHidden = item.packageName in hiddenPackages,
            isFrozen = item.isFrozen,
            usageCount = usageCounts[item.packageName] ?: 0,
        )
    }.sortedWith(
        compareBy<InstalledApp> { it.isHidden }
            .thenByDescending { it.isPinned }
            .thenBy { it.pinOrder }
            .thenByDescending { it.usageCount }
            .thenBy { it.isFrozen }
            .thenBy { it.fullPinyin },
    )
}

internal fun String.isCommandShortcut(): Boolean = trimStart().let {
    it.startsWith("shell", ignoreCase = true) && it.getOrNull(5)?.isWhitespace() == true
}

class SearchRepository(
    private val context: Context,
    private val settingsStore: SettingsStore,
    private val rootShellExecutor: RootShellExecutor = DefaultRootShellExecutor(),
) {
    private val iconCache = ConcurrentHashMap<String, Bitmap>()
    private val installedPkgCache = ConcurrentHashMap<String, Boolean>()
    private val frozenPkgCache = ConcurrentHashMap<String, Boolean>()
    private val otpRegex = Regex("""(?<!\d)\d{4,6}(?!\d)""")
    private val safePkgRegex = Regex("""^[a-zA-Z0-9._]+$""")
    private val browserRootSync = BrowserRootSync(context)
    internal val recentAppUsage = RecentAppUsage(context)
    private val catalogMutex = Mutex()
    private val _rawAppCatalog = MutableStateFlow<List<RawInstalledApp>?>(null)
    val rawAppCatalog: StateFlow<List<RawInstalledApp>?> = _rawAppCatalog.asStateFlow()

    @Volatile
    private var cachedContacts: List<ContactItem>? = null

    private fun isPackageFrozen(pm: PackageManager, pkg: String, appInfo: ApplicationInfo?): Boolean {
        if (appInfo != null) {
            if (!appInfo.enabled) return true
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
                (appInfo.flags and ApplicationInfo.FLAG_SUSPENDED) != 0
            ) {
                return true
            }
        }
        val state = runCatching { pm.getApplicationEnabledSetting(pkg) }
            .getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
        return state == PackageManager.COMPONENT_ENABLED_STATE_DISABLED ||
            state == PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER ||
            state == PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED
    }

    suspend fun ensureAppCatalogLoaded(forceRefresh: Boolean = false): List<RawInstalledApp> = catalogMutex.withLock {
        val current = _rawAppCatalog.value
        if (!forceRefresh && current != null) return@withLock current
        withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val mainIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val queryFlags = PackageManager.MATCH_ALL or
                PackageManager.MATCH_DISABLED_COMPONENTS or
                PackageManager.MATCH_DISABLED_UNTIL_USED_COMPONENTS
            val resolveInfos = pm.queryIntentActivities(mainIntent, queryFlags)
            installedPkgCache.clear()
            frozenPkgCache.clear()
            val seen = HashSet<String>()
            val list = ArrayList<RawInstalledApp>(resolveInfos.size + 16)

            for (ri in resolveInfos) {
                val pkg = ri.activityInfo?.packageName ?: continue
                if (pkg == context.packageName || !seen.add(pkg)) continue
                val appInfo = ri.activityInfo?.applicationInfo
                val label = ri.loadLabel(pm)?.toString()?.trim().takeUnless { it.isNullOrEmpty() } ?: pkg
                val py = PinyinMatcher.buildIndex(label)
                val frozen = isPackageFrozen(pm, pkg, appInfo)
                installedPkgCache[pkg] = true
                frozenPkgCache[pkg] = frozen
                list.add(
                    RawInstalledApp(
                        packageName = pkg,
                        label = label,
                        fullPinyin = py.fullPinyin,
                        initials = py.initials,
                        isFrozen = frozen,
                    )
                )
            }

            // Also discover apps fully disabled/frozen by IceBox / 冰箱 / Hail / 小黑屋
            runCatching {
                val installedApps = pm.getInstalledApplications(
                    PackageManager.MATCH_DISABLED_COMPONENTS or PackageManager.MATCH_DISABLED_UNTIL_USED_COMPONENTS
                )
                for (appInfo in installedApps) {
                    val pkg = appInfo.packageName ?: continue
                    if (pkg == context.packageName || pkg in seen) continue
                    val frozen = isPackageFrozen(pm, pkg, appInfo)
                    if (!frozen) continue
                    val isUserOrUpdated = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) == 0 ||
                        (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
                    if (!isUserOrUpdated) continue
                    seen.add(pkg)
                    val label = runCatching { pm.getApplicationLabel(appInfo).toString().trim() }
                        .getOrNull().takeUnless { it.isNullOrEmpty() } ?: pkg
                    val py = PinyinMatcher.buildIndex(label)
                    installedPkgCache[pkg] = true
                    frozenPkgCache[pkg] = true
                    list.add(
                        RawInstalledApp(
                            packageName = pkg,
                            label = label,
                            fullPinyin = py.fullPinyin,
                            initials = py.initials,
                            isFrozen = true,
                        )
                    )
                }
            }

            _rawAppCatalog.value = list
            list
        }
    }

    /**
     * Incrementally refreshes a single installed/updated/removed/unfrozen package instead of
     * rescanning every PackageManager entry across the device.
     */
    suspend fun refreshSinglePackage(packageName: String) {
        if (packageName.isBlank() || packageName == context.packageName) return
        catalogMutex.withLock {
            withContext(Dispatchers.IO) {
                iconCache.remove(packageName)
                val pm = context.packageManager
                val disabledFlags = PackageManager.MATCH_DISABLED_COMPONENTS or
                    PackageManager.MATCH_DISABLED_UNTIL_USED_COMPONENTS
                val queryIntent = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                    setPackage(packageName)
                }
                val launcherMatches = runCatching {
                    pm.queryIntentActivities(queryIntent, PackageManager.MATCH_ALL or disabledFlags)
                }.getOrDefault(emptyList())

                val appInfo = runCatching {
                    pm.getApplicationInfo(packageName, disabledFlags)
                }.getOrNull()

                val updatedEntry: RawInstalledApp? = when {
                    appInfo == null -> null
                    launcherMatches.isNotEmpty() -> {
                        val ri = launcherMatches.first()
                        val label = ri.loadLabel(pm)?.toString()?.trim().takeUnless { it.isNullOrEmpty() }
                            ?: runCatching { pm.getApplicationLabel(appInfo).toString().trim() }
                                .getOrNull().takeUnless { it.isNullOrEmpty() }
                            ?: packageName
                        val py = PinyinMatcher.buildIndex(label)
                        RawInstalledApp(
                            packageName = packageName,
                            label = label,
                            fullPinyin = py.fullPinyin,
                            initials = py.initials,
                            isFrozen = isPackageFrozen(pm, packageName, ri.activityInfo?.applicationInfo ?: appInfo),
                        )
                    }
                    else -> {
                        val frozen = isPackageFrozen(pm, packageName, appInfo)
                        val isUserOrUpdated = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) == 0 ||
                            (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
                        if (frozen && isUserOrUpdated) {
                            val label = runCatching { pm.getApplicationLabel(appInfo).toString().trim() }
                                .getOrNull().takeUnless { it.isNullOrEmpty() } ?: packageName
                            val py = PinyinMatcher.buildIndex(label)
                            RawInstalledApp(
                                packageName = packageName,
                                label = label,
                                fullPinyin = py.fullPinyin,
                                initials = py.initials,
                                isFrozen = true,
                            )
                        } else {
                            null
                        }
                    }
                }

                if (appInfo == null) {
                    installedPkgCache[packageName] = false
                    frozenPkgCache.remove(packageName)
                } else {
                    installedPkgCache[packageName] = true
                    frozenPkgCache[packageName] = updatedEntry?.isFrozen ?: isPackageFrozen(pm, packageName, appInfo)
                }

                val current = _rawAppCatalog.value ?: return@withContext
                val filtered = current.filterNot { it.packageName == packageName }
                _rawAppCatalog.value = if (updatedEntry != null) filtered + updatedEntry else filtered
            }
        }
    }

    suspend fun loadInstalledApps(
        pinnedOrder: List<String>,
        hiddenPackages: Set<String>,
        usageCounts: Map<String, Int>,
    ): List<InstalledApp> {
        val raw = ensureAppCatalogLoaded(forceRefresh = false)
        return projectInstalledApps(raw, pinnedOrder, hiddenPackages, usageCounts)
    }

    fun getCachedAppIconBitmap(packageName: String): Bitmap? {
        if (packageName.isBlank()) return null
        return iconCache[packageName]
    }

    fun getAppIconBitmap(packageName: String): Bitmap? {
        if (packageName.isBlank()) return null
        iconCache[packageName]?.let { return it }
        return runCatching {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            drawableToBitmap(drawable).also { iconCache[packageName] = it }
        }.getOrNull()
    }

    private fun drawableToBitmap(drawable: Drawable): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return drawable.bitmap
        }
        val size = 192
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(canvas)
        return bmp
    }

    fun invalidateContactsCache() {
        cachedContacts = null
    }

    /**
     * Loads the COMPLETE contact book (all contacts + all phone numbers + organization/company)
     * without arbitrary row cutoffs, and indexes every contact with Pinyin once in memory.
     */
    suspend fun loadAllContacts(forceRefresh: Boolean = false): List<ContactItem> = withContext(Dispatchers.IO) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            cachedContacts = null
            return@withContext emptyList()
        }
        if (!forceRefresh) {
            cachedContacts?.let { return@withContext it }
        }

        val nameById = LinkedHashMap<Long, String>()
        val phonesById = HashMap<Long, LinkedHashSet<String>>()
        val orgById = HashMap<Long, String>()

        // 1) Read ALL contacts (even those without phone numbers or stored in SIM/Xiaomi Cloud/Google)
        runCatching {
            context.contentResolver.query(
                ContactsContract.Contacts.CONTENT_URI,
                arrayOf(ContactsContract.Contacts._ID, ContactsContract.Contacts.DISPLAY_NAME_PRIMARY),
                null,
                null,
                "${ContactsContract.Contacts.SORT_KEY_PRIMARY} ASC",
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(ContactsContract.Contacts._ID)
                val nameIdx = cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)
                if (idIdx >= 0 && nameIdx >= 0) {
                    while (cursor.moveToNext()) {
                        val cid = cursor.getLong(idIdx)
                        val name = cursor.getString(nameIdx)?.trim().orEmpty()
                        if (name.isNotEmpty()) {
                            nameById[cid] = name
                        }
                    }
                }
            }
        }

        // 2) Read ALL phone numbers linked to contact IDs (no limit!)
        runCatching {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                ),
                null,
                null,
                null,
            )?.use { cursor ->
                val cidIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY)
                val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                if (cidIdx >= 0 && numIdx >= 0) {
                    while (cursor.moveToNext()) {
                        val cid = cursor.getLong(cidIdx)
                        val rawNum = cursor.getString(numIdx)?.trim().orEmpty()
                        val cleaned = rawNum.replace(Regex("""[\s\-()]"""), "")
                        if (cleaned.isNotEmpty()) {
                            phonesById.getOrPut(cid) { LinkedHashSet() }.add(cleaned)
                        }
                        if (!nameById.containsKey(cid) && nameIdx >= 0) {
                            val nm = cursor.getString(nameIdx)?.trim().orEmpty()
                            if (nm.isNotEmpty()) nameById[cid] = nm
                        }
                    }
                }
            }
        }

        // 3) Read organization / company names so searching by company also finds contacts
        runCatching {
            context.contentResolver.query(
                ContactsContract.Data.CONTENT_URI,
                arrayOf(
                    ContactsContract.Data.CONTACT_ID,
                    ContactsContract.CommonDataKinds.Organization.COMPANY,
                    ContactsContract.CommonDataKinds.Organization.TITLE,
                ),
                "${ContactsContract.Data.MIMETYPE} = ?",
                arrayOf(ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE),
                null,
            )?.use { cursor ->
                val cidIdx = cursor.getColumnIndex(ContactsContract.Data.CONTACT_ID)
                val compIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Organization.COMPANY)
                val titleIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Organization.TITLE)
                if (cidIdx >= 0) {
                    while (cursor.moveToNext()) {
                        val cid = cursor.getLong(cidIdx)
                        val comp = if (compIdx >= 0) cursor.getString(compIdx)?.trim().orEmpty() else ""
                        val title = if (titleIdx >= 0) cursor.getString(titleIdx)?.trim().orEmpty() else ""
                        val combined = listOf(comp, title).filter { it.isNotEmpty() }.joinToString(" · ")
                        if (combined.isNotEmpty()) orgById[cid] = combined
                    }
                }
            }
        }

        val all = ArrayList<ContactItem>(nameById.size)
        for ((cid, name) in nameById) {
            val phones = phonesById[cid]?.toList().orEmpty()
            val primaryPhone = phones.firstOrNull().orEmpty()
            val extra = if (phones.size > 1) phones.drop(1) else emptyList()
            val org = orgById[cid].orEmpty()
            val py = PinyinMatcher.buildIndex(if (org.isNotEmpty()) "$name $org" else name)
            all.add(
                ContactItem(
                    id = cid,
                    name = name,
                    phone = primaryPhone,
                    extraPhones = extra,
                    noteOrOrg = org,
                    fullPinyin = py.fullPinyin,
                    initials = py.initials,
                )
            )
        }

        val sorted = all.sortedWith(
            compareByDescending<ContactItem> { it.phone.isNotEmpty() }
                .thenBy { it.fullPinyin }
        )
        cachedContacts = sorted
        sorted
    }

    suspend fun searchContacts(
        query: String,
        contactUsageCounts: Map<Long, Int> = emptyMap(),
        forceRefresh: Boolean = false,
    ): List<ContactItem> = withContext(Dispatchers.Default) {
        val all = loadAllContacts(forceRefresh).map { c ->
            val count = contactUsageCounts[c.id] ?: 0
            if (count > 0) c.copy(usageCount = count) else c
        }
        val q = query.trim()
        if (q.isEmpty()) {
            return@withContext all.sortedWith(
                compareByDescending<ContactItem> { it.usageCount }
                    .thenByDescending { it.phone.isNotEmpty() }
                    .thenBy { it.fullPinyin }
            )
        }
        all.mapNotNull { c ->
            val allPhones = (listOf(c.phone) + c.extraPhones).joinToString(" ")
            val s = PinyinMatcher.score(q, c.name, c.fullPinyin, c.initials, "$allPhones ${c.noteOrOrg}")
            if (s > 0) {
                val freqBoost = c.usageCount.coerceAtMost(30) * 160
                c to (s + freqBoost)
            } else {
                null
            }
        }.sortedWith(
            compareByDescending<Pair<ContactItem, Int>> { it.second }
                .thenByDescending { it.first.usageCount }
        ).map { it.first }
    }

    suspend fun searchSms(query: String, limit: Int = 50): List<SmsItem> = withContext(Dispatchers.IO) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) != PackageManager.PERMISSION_GRANTED) {
            return@withContext emptyList()
        }
        val results = ArrayList<SmsItem>()
        val q = query.trim().lowercase()
        val projection = arrayOf(
            Telephony.Sms._ID,
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE,
        )
        runCatching {
            context.contentResolver.query(
                Telephony.Sms.CONTENT_URI,
                projection,
                null,
                null,
                "${Telephony.Sms.DATE} DESC",
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(Telephony.Sms._ID)
                val addrIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
                val bodyIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)
                val dateIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.DATE)
                var scanned = 0
                while (cursor.moveToNext() && scanned < 1000) {
                    scanned++
                    val address = cursor.getString(addrIdx)?.trim().orEmpty()
                    val body = cursor.getString(bodyIdx)?.trim().orEmpty()
                    if (q.isNotEmpty() && !body.lowercase().contains(q) && !address.lowercase().contains(q)) {
                        continue
                    }
                    val otp = if (body.contains("验证码") || body.contains("校验码") || body.contains("OTP", ignoreCase = true) || body.contains("code", ignoreCase = true)) {
                        otpRegex.find(body)?.value
                    } else {
                        null
                    }
                    results.add(
                        SmsItem(
                            id = cursor.getLong(idIdx),
                            address = address.ifBlank { "未知号码" },
                            body = body,
                            timestamp = cursor.getLong(dateIdx),
                            otpCode = otp,
                        )
                    )
                    if (results.size >= limit) break
                }
            }
        }
        results
    }

    fun invalidatePackageCache() {
        installedPkgCache.clear()
        frozenPkgCache.clear()
        _rawAppCatalog.value = null
    }

    fun trimUiCaches() {
        iconCache.clear()
        cachedContacts = null
    }

    fun isAppFrozenCached(packageName: String): Boolean {
        if (packageName.isBlank()) return false
        return frozenPkgCache[packageName] == true
    }

    fun isAppFrozen(packageName: String): Boolean {
        if (packageName.isBlank()) return false
        frozenPkgCache[packageName]?.let { return it }
        val pm = context.packageManager
        val appInfo = runCatching {
            pm.getApplicationInfo(packageName, PackageManager.MATCH_DISABLED_COMPONENTS)
        }.getOrNull()
        return isPackageFrozen(pm, packageName, appInfo).also {
            frozenPkgCache[packageName] = it
        }
    }

    suspend fun unfreezeAppWithRoot(packageName: String): Boolean = withContext(Dispatchers.IO) {
        if (!safePkgRegex.matches(packageName)) return@withContext false
        runCatching {
            val cmd = "pm enable --user 0 '$packageName' ; pm unsuspend --user 0 '$packageName' ; pm unhide --user 0 '$packageName'"
            val proc = ProcessBuilder("su", "-c", cmd).redirectErrorStream(true).start()
            val finished = proc.waitFor(6, TimeUnit.SECONDS)
            if (!finished) {
                proc.destroyForcibly()
                return@runCatching false
            }
            frozenPkgCache.remove(packageName)
            // Verify enabled state or exit code
            !isAppFrozen(packageName) || proc.exitValue() == 0
        }.getOrDefault(false)
    }

    fun freezableAppLabel(packageName: String): String? {
        if (!safePkgRegex.matches(packageName) || packageName == context.packageName) return null
        val pm = context.packageManager
        val info = runCatching { pm.getApplicationInfo(packageName, 0) }.getOrNull() ?: return null
        if (info.flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0) return null
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        if (pm.queryIntentActivities(home, 0).any { it.activityInfo.packageName == packageName }) return null
        if (pm.getLaunchIntentForPackage(packageName) == null) return null
        return info.loadLabel(pm).toString().ifBlank { packageName }
    }

    suspend fun freezeAppWithRoot(packageName: String): Boolean = withContext(Dispatchers.IO) {
        if (freezableAppLabel(packageName) == null) return@withContext false
        runCatching {
            val cmd = "pm disable-user --user 0 '$packageName'"
            val proc = ProcessBuilder("su", "-c", cmd).redirectErrorStream(true).start()
            val finished = proc.waitFor(6, TimeUnit.SECONDS)
            if (!finished) {
                proc.destroyForcibly()
                return@runCatching false
            }
            frozenPkgCache.remove(packageName)
            proc.exitValue() == 0 || isAppFrozen(packageName)
        }.getOrDefault(false)
    }

    suspend fun launchApp(packageName: String): Boolean {
        val wasFrozen = isAppFrozen(packageName)
        if (wasFrozen) {
            val unfrozen = unfreezeAppWithRoot(packageName)
            if (!unfrozen) return false
            delay(160)
        }
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
        val ok = if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(launchIntent) }.isSuccess
        } else if (wasFrozen && safePkgRegex.matches(packageName)) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val proc = ProcessBuilder("su", "-c", "monkey -p '$packageName' -c android.intent.category.LAUNCHER 1")
                        .redirectErrorStream(true)
                        .start()
                    proc.waitFor(5, TimeUnit.SECONDS) && proc.exitValue() == 0
                }.getOrDefault(false)
            }
        } else {
            false
        }
        if (ok) {
            settingsStore.recordAppLaunch(packageName)
        }
        return ok
    }

    fun homeLauncherPackages(): Set<String> {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        return runCatching {
            context.packageManager.queryIntentActivities(home, 0)
                .mapNotNull { it.activityInfo?.packageName }
                .toSet()
        }.getOrDefault(emptySet())
    }

    /**
     * Detects the current foreground app package via Root `dumpsys` when Accessibility is unavailable
     * or transiently missed right after the floating wheel closes.
     */
    suspend fun detectForegroundPackageWithRoot(): String? = withContext(Dispatchers.IO) {
        val excluded = homeLauncherPackages() + setOf(context.packageName, "com.android.systemui")
        val cmd = "dumpsys activity activities | grep -E 'topResumedActivity=|mResumedActivity:' | head -n 5; " +
            "dumpsys window | grep -E 'mCurrentFocus=|mFocusedApp=' | head -n 5"
        val output = runCatching {
            val proc = ProcessBuilder("su", "-c", cmd).redirectErrorStream(true).start()
            val text = proc.inputStream.bufferedReader().use { it.readText() }
            val finished = proc.waitFor(3, TimeUnit.SECONDS)
            if (!finished) {
                proc.destroyForcibly()
                return@runCatching ""
            }
            text
        }.getOrDefault("")
        parseForegroundPackageFromDumpsys(output, excluded)
    }

    suspend fun launchAppInFreeform(
        packageName: String,
        isForegroundApp: Boolean = false,
    ): Boolean {
        if (!safePkgRegex.matches(packageName) || packageName == context.packageName) return false
        val wasFrozen = isAppFrozen(packageName)
        if (wasFrozen) {
            val unfrozen = unfreezeAppWithRoot(packageName)
            if (!unfrozen) return false
            delay(160)
        }
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                putExtra("miui.intent.extra.WINDOW_MODE", 5)
            } ?: return false

        val comp = launchIntent.component
        val cls = comp?.className.orEmpty()
        val hasSafeComponent = comp != null &&
            safePkgRegex.matches(comp.packageName) &&
            Regex("""^[a-zA-Z0-9._$]+$""").matches(cls)

        // 1. Prefer Root `am start --windowingMode 5` because Android 12+ blocks ActivityOptions
        //    reflection for third-party apps (silently launching fullscreen instead of freeform).
        //    When converting the currently foreground fullscreen app, briefly return to Home first
        //    so HyperOS / Android moves the existing task into a floating freeform window.
        if (hasSafeComponent) {
            val startFreeformCmd = "am start --user 0 --windowingMode 5 -f 0x10000000 -n '${comp.packageName}/$cls'"
            val fullCmd = if (isForegroundApp) {
                "am start -a android.intent.action.MAIN -c android.intent.category.HOME >/dev/null 2>&1; " +
                    "sleep 0.18; $startFreeformCmd"
            } else {
                startFreeformCmd
            }
            val shellRes = rootShellExecutor.execute(fullCmd, timeoutMs = 6_000L)
            if (shellRes.status == RootShellStatus.SUCCESS) {
                settingsStore.recordAppLaunch(packageName)
                return true
            }
        }

        // 2. Non-Root fallback: only claim success if hidden setLaunchWindowingMode actually worked.
        val dm = context.resources.displayMetrics
        val w = (dm.widthPixels * 0.74f).toInt().coerceAtLeast(320)
        val h = (dm.heightPixels * 0.62f).toInt().coerceAtLeast(420)
        val left = (dm.widthPixels - w) / 2
        val top = (dm.heightPixels - h) / 2
        val bounds = Rect(left, top, left + w, top + h)

        val options = ActivityOptions.makeBasic()
        val setModeOk = runCatching {
            ActivityOptions::class.java
                .getMethod("setLaunchWindowingMode", Int::class.javaPrimitiveType)
                .invoke(options, 5)
        }.isSuccess
        runCatching { options.setLaunchBounds(bounds) }

        if (setModeOk) {
            if (isForegroundApp) {
                com.searchevo.miuix.service.EvoAccessibilityService.instance
                    ?.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_HOME)
                delay(180)
            }
            val startedViaOptions = runCatching {
                context.startActivity(launchIntent, options.toBundle())
            }.isSuccess
            if (startedViaOptions) {
                settingsStore.recordAppLaunch(packageName)
                return true
            }
        }
        return false
    }

    fun openAppDetails(packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun isPackageInstalledOrFrozen(packageName: String): Boolean {
        if (packageName.isBlank()) return true
        installedPkgCache[packageName]?.let { return it }
        val pm = context.packageManager
        val flags = PackageManager.MATCH_DISABLED_COMPONENTS or PackageManager.MATCH_DISABLED_UNTIL_USED_COMPONENTS
        return runCatching {
            pm.getApplicationInfo(packageName, flags)
            true
        }.getOrDefault(false).also {
            installedPkgCache[packageName] = it
        }
    }

    suspend fun launchShortcut(shortcut: AppShortcutItem): ShortcutLaunchResult {
        if (shortcut.isShellShortcut) {
            val command = shortcut.shellCommand.trim()
            if (command.isEmpty()) return ShortcutLaunchResult.Failed(ShortcutLaunchFailure.INVALID_URI)
            val result = rootShellExecutor.execute(command)
            val customTabUrl = result.customTabUrl
            val customTabOpened = if (customTabUrl != null) {
                openUrl(customTabUrl, useCustomTabs = true)
            } else {
                null
            }
            val effectiveToast = when {
                result.toastMessage != null -> result.toastMessage
                customTabOpened == true -> ""
                customTabOpened == false -> "无法打开 Custom Tab"
                else -> null
            }
            return when (result.status) {
                RootShellStatus.SUCCESS -> ShortcutLaunchResult.Launched(
                    toastMessage = effectiveToast,
                    toastLong = result.toastLong,
                )
                RootShellStatus.ROOT_UNAVAILABLE -> ShortcutLaunchResult.Failed(ShortcutLaunchFailure.ROOT_UNAVAILABLE)
                RootShellStatus.TIMEOUT -> ShortcutLaunchResult.Failed(
                    reason = ShortcutLaunchFailure.SHELL_TIMEOUT,
                    toastMessage = effectiveToast,
                    toastLong = result.toastLong,
                )
                RootShellStatus.FAILED -> ShortcutLaunchResult.Failed(
                    reason = ShortcutLaunchFailure.SHELL_FAILED,
                    toastMessage = effectiveToast,
                    toastLong = result.toastLong,
                )
            }
        }
        val raw = shortcut.uri.trim().trimEnd('\'')
        if (raw.isEmpty()) return ShortcutLaunchResult.Failed(ShortcutLaunchFailure.INVALID_URI)
        if (raw.isCommandShortcut()) return ShortcutLaunchResult.Failed(ShortcutLaunchFailure.UNSUPPORTED_COMMAND)
        if (shortcut.isPublishedDynamicShortcut) return launchPublishedShortcut(shortcut.packageName, raw)

        val intent = parseShortcutIntent(raw)
            ?: return ShortcutLaunchResult.Failed(ShortcutLaunchFailure.INVALID_URI)
        if (!canDispatchConfiguredIntent(intent)) {
            return ShortcutLaunchResult.Failed(ShortcutLaunchFailure.TARGET_UNAVAILABLE)
        }
        val explicitPackage = intent.component?.packageName ?: intent.`package`
        val isPlainWebShortcut = intent.action == Intent.ACTION_VIEW &&
            intent.hasWebData() &&
            explicitPackage == null &&
            (intent.extras == null || intent.extras!!.isEmpty)
        if (isPlainWebShortcut) {
            val useCustomTabs = runCatching { settingsStore.settingsFlow.first().useCustomTabs }.getOrDefault(true)
            val webUrl = intent.dataString ?: raw
            return if (openUrl(webUrl, useCustomTabs = useCustomTabs)) {
                ShortcutLaunchResult.Launched()
            } else {
                ShortcutLaunchResult.Failed(ShortcutLaunchFailure.NO_ACTIVITY)
            }
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        val targetPackage = explicitPackage ?: shortcut.packageName.takeIf { pkg ->
            pkg.isNotBlank() && !intent.hasWebData()
        }
        var unfrozenPackage: String? = null
        if (targetPackage != null && isAppFrozen(targetPackage)) {
            if (!unfreezeAppWithRoot(targetPackage)) {
                return ShortcutLaunchResult.Failed(ShortcutLaunchFailure.UNFREEZE_FAILED)
            }
            unfrozenPackage = targetPackage
            delay(160)
        }
        return dispatchShortcut(intent, targetPackage, unfrozenPackage)
    }

    private suspend fun launchPublishedShortcut(publisher: String, raw: String): ShortcutLaunchResult {
        if (publisher.isBlank()) return ShortcutLaunchResult.Failed(ShortcutLaunchFailure.INVALID_URI)
        if (!isPackageInstalledOrFrozen(publisher)) {
            return ShortcutLaunchResult.Failed(ShortcutLaunchFailure.APP_NOT_INSTALLED)
        }
        var unfrozenPackage: String? = null
        if (isAppFrozen(publisher)) {
            if (!unfreezeAppWithRoot(publisher)) {
                return ShortcutLaunchResult.Failed(ShortcutLaunchFailure.UNFREEZE_FAILED)
            }
            unfrozenPackage = publisher
            delay(160)
        }
        val intent = parseShortcutIntent(raw)
            ?: return ShortcutLaunchResult.Failed(ShortcutLaunchFailure.INVALID_URI)
        val bound = intent.bindToShortcutPublisher(publisher)
            ?: return ShortcutLaunchResult.Failed(ShortcutLaunchFailure.TARGET_UNAVAILABLE)
        if (!canDispatchConfiguredIntent(bound)) {
            return ShortcutLaunchResult.Failed(ShortcutLaunchFailure.TARGET_UNAVAILABLE)
        }
        val pm = context.packageManager
        val component = bound.component
        val activity = runCatching {
            if (component != null) {
                pm.getActivityInfo(component, 0)
            } else {
                pm.resolveActivity(bound, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo
            }
        }.getOrNull() ?: return ShortcutLaunchResult.Failed(
            if (component != null && component.packageName != publisher) {
                ShortcutLaunchFailure.TARGET_UNAVAILABLE
            } else if (!isPackageInstalledOrFrozen(publisher)) {
                ShortcutLaunchFailure.APP_NOT_INSTALLED
            } else {
                ShortcutLaunchFailure.NO_ACTIVITY
            },
        )
        if (activity.packageName != publisher) {
            return ShortcutLaunchResult.Failed(ShortcutLaunchFailure.TARGET_UNAVAILABLE)
        }
        if (!activity.exported) {
            return ShortcutLaunchResult.Failed(ShortcutLaunchFailure.PERMISSION_DENIED)
        }
        if (!activity.enabled) {
            return ShortcutLaunchResult.Failed(ShortcutLaunchFailure.TARGET_UNAVAILABLE)
        }

        // Preserve safe activity launch flags (e.g. SINGLE_TOP for Flutter quick_actions) while stripping URI grants.
        val stripGrants = Intent.FLAG_GRANT_READ_URI_PERMISSION or
            Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
            Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or
            Intent.FLAG_GRANT_PREFIX_URI_PERMISSION
        bound.flags = (bound.flags and stripGrants.inv()) or Intent.FLAG_ACTIVITY_NEW_TASK
        return dispatchShortcut(bound, publisher, unfrozenPackage)
    }

    private fun parseShortcutIntent(raw: String): Intent? {
        if (raw.startsWith("intent:", ignoreCase = true)) {
            return runCatching { Intent.parseUri(raw, Intent.URI_INTENT_SCHEME) }.getOrNull()
        }
        val fragment = raw.indexOf("#Intent;", ignoreCase = true)
        if (fragment >= 0) {
            val baseUri = raw.substring(0, fragment).trimEnd()
            val spec = "intent:" + raw.substring(fragment)
            return runCatching {
                val intent = Intent.parseUri(spec, Intent.URI_INTENT_SCHEME)
                if (intent.data == null && baseUri.isNotEmpty()) intent.data = Uri.parse(baseUri)
                intent
            }.getOrNull()
        }
        return runCatching { Intent(Intent.ACTION_VIEW, Uri.parse(raw)) }.getOrNull()
    }

    private fun Intent.hasWebData(): Boolean = data?.scheme?.let {
        it.equals("http", ignoreCase = true) || it.equals("https", ignoreCase = true)
    } == true

    private fun dispatchShortcut(
        intent: Intent,
        targetPackage: String?,
        unfrozenPackage: String?,
    ): ShortcutLaunchResult {
        intent.component?.let { component ->
            val activity = runCatching {
                context.packageManager.getActivityInfo(component, PackageManager.MATCH_DISABLED_COMPONENTS)
            }.getOrNull()
            if (activity == null) {
                val failure = if (!isPackageInstalledOrFrozen(component.packageName)) {
                    ShortcutLaunchFailure.APP_NOT_INSTALLED
                } else {
                    ShortcutLaunchFailure.TARGET_UNAVAILABLE
                }
                return ShortcutLaunchResult.Failed(failure)
            }
            if (!activity.exported) return ShortcutLaunchResult.Failed(ShortcutLaunchFailure.PERMISSION_DENIED)
            if (!activity.enabled) return ShortcutLaunchResult.Failed(ShortcutLaunchFailure.TARGET_UNAVAILABLE)
        }
        return try {
            context.startActivity(intent)
            ShortcutLaunchResult.Launched(unfrozenPackage)
        } catch (_: ActivityNotFoundException) {
            val failure = if (targetPackage != null && !isPackageInstalledOrFrozen(targetPackage)) {
                ShortcutLaunchFailure.APP_NOT_INSTALLED
            } else {
                ShortcutLaunchFailure.NO_ACTIVITY
            }
            ShortcutLaunchResult.Failed(failure)
        } catch (_: SecurityException) {
            ShortcutLaunchResult.Failed(ShortcutLaunchFailure.PERMISSION_DENIED)
        } catch (_: RuntimeException) {
            ShortcutLaunchResult.Failed(ShortcutLaunchFailure.START_FAILED)
        }
    }

    private fun canDispatchConfiguredIntent(intent: Intent): Boolean = intent.selector == null &&
        intent.component?.packageName != context.packageName && intent.`package` != context.packageName

    fun resolveCopyDirect(
        text: String,
        rules: List<CopyDirectRule> = CopyDirectRules.builtIn,
    ): CopyDirectMatch? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        for (candidate in CopyDirectEngine.matchCandidates(trimmed, rules)) {
            val intent = buildValidatedCopyDirectIntent(candidate) ?: continue
            return CopyDirectMatch(
                appName = candidate.appName,
                packageName = candidate.packageName,
                intent = intent,
                sourceText = text,
            )
        }
        return null
    }

    fun launchCopyDirect(match: CopyDirectMatch): Boolean {
        val intent = Intent(match.intent).apply {
            val stripGrants = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or
                Intent.FLAG_GRANT_PREFIX_URI_PERMISSION
            flags = (flags and stripGrants.inv()) or Intent.FLAG_ACTIVITY_NEW_TASK
        }
        if (!canDispatchConfiguredIntent(intent)) return false
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun buildValidatedCopyDirectIntent(candidate: CopyDirectCandidate): Intent? {
        val pkg = candidate.packageName.trim()
        if (pkg.isEmpty() || pkg == context.packageName) return null
        val pm = context.packageManager

        val intent = if (candidate.destinationUri.isEmpty()) {
            pm.getLaunchIntentForPackage(pkg)?.let { Intent(it) } ?: return null
        } else {
            val parsed = runCatching {
                if (candidate.isIntentUri) {
                    Intent.parseUri(candidate.destinationUri, Intent.URI_INTENT_SCHEME)
                } else {
                    Intent(candidate.action, Uri.parse(candidate.destinationUri))
                }
            }.getOrNull() ?: return null
            parsed.setPackage(pkg)
            candidate.extras.forEach { (k, v) -> parsed.putExtra(k, v) }
            parsed
        }

        val stripGrants = Intent.FLAG_GRANT_READ_URI_PERMISSION or
            Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
            Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or
            Intent.FLAG_GRANT_PREFIX_URI_PERMISSION
        intent.flags = (intent.flags and stripGrants.inv()) or Intent.FLAG_ACTIVITY_NEW_TASK

        if (!canDispatchConfiguredIntent(intent)) return null

        val activity = runCatching {
            val component = intent.component
            if (component != null) {
                pm.getActivityInfo(component, 0)
            } else {
                pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo
            }
        }.getOrNull() ?: return null

        if (activity.packageName != pkg || !activity.enabled || !activity.exported) return null
        return intent
    }

    suspend fun searchWithEngine(engine: SearchEngine, query: String): Boolean {
        val trimmed = query.trim()
        if (trimmed.isNotEmpty()) {
            settingsStore.recordSearchHistory(trimmed)
        }
        val tpl = engine.urlTemplate.trim()
        // Intercept Google Translate engine cleanly in-app without opening an external browser window
        if (engine.id == "gtranslate" || tpl.startsWith("https://translate.google.com", ignoreCase = true)) {
            ActionRouter.openTranslate(context, trimmed)
            if (engine.id.isNotBlank() && engine.id != "pie_clip") {
                settingsStore.recordEngineUse(engine.id)
            }
            return true
        }
        // Support app-only legacy SearchEVO engines (e.g. AMap with pkgName only)
        if (tpl.startsWith("app://", ignoreCase = true)) {
            val pkg = tpl.removePrefix("app://").trim()
            val ok = launchApp(pkg)
            if (ok && engine.id.isNotBlank() && engine.id != "pie_clip") {
                settingsStore.recordEngineUse(engine.id)
            }
            return ok
        }
        val encoded = URLEncoder.encode(trimmed, Charsets.UTF_8.name())
        val url = when {
            tpl.contains("{query}") -> tpl.replace("{query}", encoded)
            tpl.contains("%s") -> tpl.replace("%s", encoded)
            tpl.startsWith("intent:", ignoreCase = true) || tpl.startsWith("#Intent;", ignoreCase = true) -> tpl
            else -> tpl + encoded
        }.trim()

        // Support intent: URIs from legacy SearchEVO backups (e.g. CoolApk)
        if (url.startsWith("intent:", ignoreCase = true) || url.startsWith("#Intent;", ignoreCase = true)) {
            val normalized = if (url.startsWith('#')) "intent:$url" else url
            val ok = runCatching {
                val intent = Intent.parseUri(normalized, Intent.URI_INTENT_SCHEME).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (!canDispatchConfiguredIntent(intent)) return false
                context.startActivity(intent)
            }.isSuccess
            if (ok && engine.id.isNotBlank() && engine.id != "pie_clip") {
                settingsStore.recordEngineUse(engine.id)
            }
            return ok
        }

        val useCustomTabs = runCatching { settingsStore.settingsFlow.first().useCustomTabs }.getOrDefault(true)
        val ok = openUrl(url, useCustomTabs = useCustomTabs)
        if (ok && engine.id.isNotBlank() && engine.id != "pie_clip") {
            settingsStore.recordEngineUse(engine.id)
        }
        return ok
    }

    fun openUrl(rawUrl: String, useCustomTabs: Boolean = true): Boolean {
        val normalized = if (rawUrl.startsWith("http://", true) || rawUrl.startsWith("https://", true) || rawUrl.contains("://")) {
            rawUrl
        } else {
            "https://$rawUrl"
        }
        val uri = Uri.parse(normalized)
        val isHttp = normalized.startsWith("http://", true) || normalized.startsWith("https://", true)
        if (useCustomTabs && isHttp) {
            val launchedCustomTab = runCatching {
                val customTabs = CustomTabsIntent.Builder()
                    .setShowTitle(true)
                    .setUrlBarHidingEnabled(true)
                    .setShareState(CustomTabsIntent.SHARE_STATE_ON)
                    .setColorScheme(CustomTabsIntent.COLOR_SCHEME_SYSTEM)
                    .build()
                customTabs.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                customTabs.launchUrl(context, uri)
            }.isSuccess
            if (launchedCustomTab) return true
        }
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.isSuccess
    }

    fun dialPhone(phone: String) {
        if (phone.isBlank()) return
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openContactCard(contactId: Long) {
        val uri = Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_URI, contactId.toString())
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun copyToClipboard(label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun readClipboardText(): String {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return ""
        val clip = cm.primaryClip ?: return ""
        if (clip.itemCount == 0) return ""
        return clip.getItemAt(0).coerceToText(context)?.toString()?.trim().orEmpty()
    }

    fun isXiaomiScannerInstalled(): Boolean {
        return runCatching {
            context.packageManager.getPackageInfo("com.xiaomi.scanner", 0)
            true
        }.getOrDefault(false)
    }

    /**
     * Launches Xiaomi's native AI Scanner (`miui.intent.action.scanner` / `com.xiaomi.scanner`)
     * when preferred and installed; gracefully falls back to the built-in offline [QrScanActivity].
     */
    fun launchScanner(preferXiaomiScanner: Boolean): Boolean {
        if (preferXiaomiScanner) {
            val miuiScanner = Intent("miui.intent.action.scanner").apply {
                setPackage("com.xiaomi.scanner")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { context.startActivity(miuiScanner) }.isSuccess) {
                return true
            }
            val pkgLaunch = context.packageManager.getLaunchIntentForPackage("com.xiaomi.scanner")?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (pkgLaunch != null && runCatching { context.startActivity(pkgLaunch) }.isSuccess) {
                return true
            }
        }
        val builtin = Intent(context, QrScanActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(builtin) }.isSuccess
    }

    suspend fun loadCachedBrowserEntries(): List<BrowserEntry> = browserRootSync.loadCachedEntries()

    suspend fun syncBrowserEntriesFromRoot(): Pair<BrowserSyncResult, List<BrowserEntry>> {
        val (res, list) = browserRootSync.syncFromRoot()
        if (res.success) {
            settingsStore.setLastBrowserSyncTime(res.syncedAtMs)
        }
        return res to list
    }

    suspend fun clearBrowserEntries() {
        browserRootSync.clearCache()
        settingsStore.setLastBrowserSyncTime(0L)
    }

    suspend fun scanLauncherAppShortcuts(includeRootDynamic: Boolean): ShortcutScanResult {
        return LauncherShortcutsScanner.scan(context, includeRootDynamic)
    }

    fun openSystemSetting(item: SystemSettingItem): Boolean =
        LocalSearchIndex.openSystemSetting(context, item)

    suspend fun searchLocalFiles(query: String, limit: Int = 24): List<LocalFileItem> = withContext(Dispatchers.IO) {
        if (!LocalSearchIndex.hasLocalFilePermission(context)) return@withContext emptyList()
        val uri = MediaStore.Files.getContentUri("external")
        val projection = buildList {
            add(MediaStore.Files.FileColumns._ID)
            add(MediaStore.MediaColumns.DISPLAY_NAME)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) add(MediaStore.MediaColumns.RELATIVE_PATH)
            add(MediaStore.MediaColumns.MIME_TYPE)
            add(MediaStore.MediaColumns.SIZE)
            add(MediaStore.MediaColumns.DATE_MODIFIED)
        }.toTypedArray()
        val queryText = query.trim().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
        val (selection, selectionArgs) = if (queryText.isNotEmpty()) {
            "${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ? ESCAPE '\\' AND ${MediaStore.MediaColumns.SIZE} > 0" to arrayOf("%$queryText%")
        } else {
            "${MediaStore.MediaColumns.SIZE} > 0" to null
        }
        val results = ArrayList<LocalFileItem>()
        runCatching {
            context.contentResolver.query(
                uri,
                projection,
                selection,
                selectionArgs,
                "${MediaStore.MediaColumns.DATE_MODIFIED} DESC",
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
                val nameIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                val pathIdx = cursor.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH)
                val mimeIdx = cursor.getColumnIndex(MediaStore.MediaColumns.MIME_TYPE)
                val sizeIdx = cursor.getColumnIndex(MediaStore.MediaColumns.SIZE)
                val dateIdx = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_MODIFIED)
                while (cursor.moveToNext() && results.size < limit) {
                    val name = cursor.getString(nameIdx)?.trim().orEmpty()
                    if (name.isEmpty() || name.startsWith(".")) continue
                    val id = cursor.getLong(idIdx)
                    val rel = if (pathIdx >= 0) cursor.getString(pathIdx)?.trim().orEmpty().trimEnd('/') else ""
                    val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx)?.trim().orEmpty() else ""
                    val size = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else 0L
                    val modified = if (dateIdx >= 0) cursor.getLong(dateIdx) else 0L
                    val itemUri = ContentUris.withAppendedId(uri, id).toString()
                    results.add(
                        LocalFileItem(
                            id = id,
                            name = name,
                            relativePath = rel,
                            mimeType = mime,
                            sizeBytes = size,
                            dateModifiedSec = modified,
                            contentUri = itemUri,
                        )
                    )
                }
            }
        }
        results
    }

    fun openLocalFile(item: LocalFileItem): Boolean {
        val uri = Uri.parse(item.contentUri)
        val mime = item.mimeType.ifBlank { "*/*" }
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        if (runCatching { context.startActivity(intent) }.isSuccess) return true
        return runCatching {
            val chooser = Intent.createChooser(intent, item.name).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }.isSuccess
    }
}

private val dumpsysComponentRegex = Regex("""\b([a-zA-Z0-9_]+(?:\.[a-zA-Z0-9_]+)+)/[a-zA-Z0-9_.$]+""")

/**
 * Extracts the first non-excluded foreground app package from `dumpsys activity activities`
 * / `dumpsys window` output lines.
 */
internal fun parseForegroundPackageFromDumpsys(
    output: String,
    excludedPackages: Set<String>,
): String? {
    for (line in output.lineSequence()) {
        for (match in dumpsysComponentRegex.findAll(line)) {
            val pkg = match.groupValues[1]
            if (pkg !in excludedPackages) return pkg
        }
    }
    return null
}
