package com.searchevo.miuix.ui

import android.net.Uri
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.searchevo.miuix.SearchEvoApp
import com.searchevo.miuix.data.AppSearchIndex
import com.searchevo.miuix.data.AppShortcutItem
import com.searchevo.miuix.data.AppUsageStatus
import com.searchevo.miuix.data.BackupImportSummary
import com.searchevo.miuix.data.BackupManager
import com.searchevo.miuix.data.BrowserEntry
import com.searchevo.miuix.data.BrowserSyncResult
import com.searchevo.miuix.data.ClipboardPhone
import com.searchevo.miuix.data.ContactItem
import com.searchevo.miuix.data.CopyDirectMatch
import com.searchevo.miuix.data.EdgeConfig
import com.searchevo.miuix.data.EngineTags
import com.searchevo.miuix.data.IconStorage
import com.searchevo.miuix.data.InstalledApp
import com.searchevo.miuix.data.ItemDisplayMode
import com.searchevo.miuix.data.LocalFileItem
import com.searchevo.miuix.data.LocalSearchIndex
import com.searchevo.miuix.data.MathEvaluator
import com.searchevo.miuix.data.OcrConfig
import com.searchevo.miuix.data.PinyinMatcher
import com.searchevo.miuix.data.SearchEngine
import com.searchevo.miuix.data.SearchFilterTab
import com.searchevo.miuix.data.SearchSectionType
import com.searchevo.miuix.data.ShortcutLaunchResult
import com.searchevo.miuix.data.ShortcutScanResult
import com.searchevo.miuix.data.SmsItem
import com.searchevo.miuix.data.SuggestionFetcher
import com.searchevo.miuix.data.SuggestionSourceOption
import com.searchevo.miuix.data.SystemSettingItem
import com.searchevo.miuix.data.ThemeModeOption
import com.searchevo.miuix.data.UserSettings
import com.searchevo.miuix.data.WheelSlotItem
import com.searchevo.miuix.data.isShellShortcut
import com.searchevo.miuix.data.singleClipboardPhone
import com.searchevo.miuix.data.sortEnginesByPriority
import com.searchevo.miuix.data.sortShortcutsByPriority
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

data class ClipboardHint(
    val text: String,
    val url: String?,
    val directMatch: CopyDirectMatch? = null,
    val phone: ClipboardPhone? = null,
)

data class SearchUiState(
    val query: String = "",
    val filter: SearchFilterTab = SearchFilterTab.ALL,
    val calcResult: String? = null,
    val isUrlQuery: Boolean = false,
    val taggedEngine: Pair<SearchEngine, String>? = null,
    val apps: List<InstalledApp> = emptyList(),
    val allAppsIncludingHidden: List<InstalledApp> = emptyList(),
    val appUsageStatus: AppUsageStatus = AppUsageStatus.NOT_GRANTED,
    val shortcuts: List<AppShortcutItem> = emptyList(),
    val browserEntries: List<BrowserEntry> = emptyList(),
    val totalBrowserCount: Int = 0,
    val isSyncingBrowser: Boolean = false,
    val lastBrowserSyncNotice: String = "",
    val isScanningShortcuts: Boolean = false,
    val lastShortcutScanNotice: String = "",
    val contacts: List<ContactItem> = emptyList(),
    val smsList: List<SmsItem> = emptyList(),
    val systemSettings: List<SystemSettingItem> = emptyList(),
    val localFiles: List<LocalFileItem> = emptyList(),
    val clipboard: ClipboardHint? = null,
    val isLoadingApps: Boolean = true,
)

@OptIn(FlowPreview::class)
class SearchEvoViewModel : ViewModel() {

    private val app = SearchEvoApp.instance
    private val store = app.settingsStore
    val repository = app.searchRepository

    val settings: StateFlow<UserSettings> = store.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = store.currentSnapshot() ?: UserSettings(),
    )

    val queryField = TextFieldState()
    private val queryFlow = snapshotFlow { queryField.text.toString() }

    private val _filter = MutableStateFlow(SearchFilterTab.ALL)
    val filter: StateFlow<SearchFilterTab> = _filter.asStateFlow()

    private val asyncResults = MutableStateFlow(AsyncResults())
    private val refreshVersion = MutableStateFlow(0)
    private val _clipboardText = MutableStateFlow("")
    private val _allBrowserEntries = MutableStateFlow<List<BrowserEntry>>(emptyList())
    private val _isSyncingBrowser = MutableStateFlow(false)
    private val _browserSyncNotice = MutableStateFlow("")
    private val _isScanningShortcuts = MutableStateFlow(false)
    private val _shortcutScanNotice = MutableStateFlow("")
    private var scanningShortcuts = false
    private val shortcutPinyinCache = ConcurrentHashMap<String, PinyinMatcher.PinyinIndex>()

    private data class AsyncResults(
        val query: String = "",
        val filter: SearchFilterTab = SearchFilterTab.ALL,
        val contacts: List<ContactItem> = emptyList(),
        val sms: List<SmsItem> = emptyList(),
        val files: List<LocalFileItem> = emptyList(),
    )

    private data class BrowserMeta(
        val entries: List<BrowserEntry>,
        val syncing: Boolean,
        val notice: String,
    )

    private data class ShortcutScanMeta(
        val scanning: Boolean,
        val notice: String,
    )

    private val browserMetaFlow = combine(_allBrowserEntries, _isSyncingBrowser, _browserSyncNotice, ::BrowserMeta)
    private val shortcutScanMetaFlow = combine(_isScanningShortcuts, _shortcutScanNotice, ::ShortcutScanMeta)

    // Publish the preview and URL first. New text or a disabled hint cancels both lookups.
    @OptIn(ExperimentalCoroutinesApi::class)
    private val clipboardMetaFlow = combine(
        _clipboardText,
        settings.map { it.enableClipboardHint }.distinctUntilChanged(),
        repository.rawAppCatalog,
    ) { text, enabled, _ -> if (enabled) text else "" }
        .transformLatest<String, ClipboardHint?> { text ->
            if (text.isBlank()) {
                emit(null)
                return@transformLatest
            }
            val hint = ClipboardHint(text, text.firstClipboardUrl())
            emit(hint)
            val resolved = withContext(Dispatchers.IO) {
                val match = repository.resolveCopyDirect(text)
                if (match != null) hint.copy(directMatch = match)
                else hint.copy(phone = text.singleClipboardPhone())
            }
            if (resolved != hint) emit(resolved)
        }
        .onStart { emit(null) }

    private val metaFlow = combine(
        asyncResults,
        clipboardMetaFlow,
        browserMetaFlow,
        shortcutScanMetaFlow,
        ::MetaBundle,
    )

    private data class MetaBundle(
        val async: AsyncResults,
        val clipboard: ClipboardHint?,
        val browser: BrowserMeta,
        val shortcutScan: ShortcutScanMeta,
    )

    private data class SearchSettingsSlice(
        val engines: List<SearchEngine>,
        val enableCalculator: Boolean,
        val enableContactsSearch: Boolean,
        val enableSmsSearch: Boolean,
        val disabledSections: Set<SearchSectionType>,
    )

    private data class LocalSourceSettingsSlice(
        val shortcuts: List<AppShortcutItem>,
        val pinnedShortcutIds: List<String>,
        val shortcutUsageCounts: Map<String, Int>,
        val disabledSections: Set<SearchSectionType>,
    )

    private data class AppResults(
        val query: String,
        val filter: SearchFilterTab,
        val index: AppSearchIndex,
        val matches: List<InstalledApp>,
    )

    private data class LocalResults(
        val query: String = "",
        val filter: SearchFilterTab = SearchFilterTab.ALL,
        val shortcuts: List<AppShortcutItem> = emptyList(),
        val browser: List<BrowserEntry> = emptyList(),
        val systemSettings: List<SystemSettingItem> = emptyList(),
    )

    private data class AsyncSearchSettingsSlice(
        val enableContactsSearch: Boolean,
        val enableSmsSearch: Boolean,
        val disabledSections: Set<SearchSectionType>,
        val contactUsageCounts: Map<Long, Int>,
    )

    private val appResults = combine(
        queryFlow, _filter, app.appSearchIndex,
        store.settingsFlow.map { SearchSectionType.APPS !in it.disabledSections }.distinctUntilChanged(),
    ) { query, tab, index, enabled ->
        val visible = enabled && (tab == SearchFilterTab.ALL || tab == SearchFilterTab.APPS)
        AppResults(query, tab, index, if (visible) index.search(query) else emptyList())
    }.flowOn(Dispatchers.Default)

    private val searchSettingsFlow = settings.map { s ->
        SearchSettingsSlice(
            engines = sortEnginesByPriority(s.engines, s.pinnedEngineIds, s.engineUsageCounts),
            enableCalculator = s.enableCalculator,
            enableContactsSearch = s.enableContactsSearch,
            enableSmsSearch = s.enableSmsSearch,
            disabledSections = s.disabledSections,
        )
    }.distinctUntilChanged()

    private val localSourceSettingsFlow = settings.map { s ->
        LocalSourceSettingsSlice(
            shortcuts = s.shortcuts,
            pinnedShortcutIds = s.pinnedShortcutIds,
            shortcutUsageCounts = s.shortcutUsageCounts,
            disabledSections = s.disabledSections,
        )
    }.distinctUntilChanged()

    private val asyncSettingsFlow = settings.map { s ->
        AsyncSearchSettingsSlice(
            enableContactsSearch = s.enableContactsSearch,
            enableSmsSearch = s.enableSmsSearch,
            disabledSections = s.disabledSections,
            contactUsageCounts = s.contactUsageCounts,
        )
    }.distinctUntilChanged()

    // A cold shortcut/settings index or a large browser history must not hold up an app hit.
    // Package changes also invalidate the installed-shortcut filter.
    private val localResults = combine(
        queryFlow, _filter, localSourceSettingsFlow, _allBrowserEntries, repository.rawAppCatalog,
    ) { query, tab, slice, entries, _ ->
        searchOtherSources(query, tab, slice, entries)
    }.flowOn(Dispatchers.Default).onStart { emit(LocalResults()) }

    private fun searchOtherSources(
        query: String,
        tab: SearchFilterTab,
        slice: LocalSourceSettingsSlice,
        entries: List<BrowserEntry>,
    ): LocalResults {
        fun enabled(section: SearchSectionType) = section !in slice.disabledSections &&
            (tab == SearchFilterTab.ALL || tab.section == section)
        val trimmed = query.trim()
        val installedShortcuts = if (!enabled(SearchSectionType.SHORTCUTS)) emptyList() else {
            slice.shortcuts.filter { sc -> sc.isShellShortcut || repository.isPackageInstalledOrFrozen(sc.packageName) }
        }
        val pinnedShortcutOrder = slice.pinnedShortcutIds.withIndex().associate { it.value to it.index }
        val matchedShortcuts = if (trimmed.isEmpty()) {
            sortShortcutsByPriority(installedShortcuts, slice.pinnedShortcutIds, slice.shortcutUsageCounts)
        } else {
            installedShortcuts.mapNotNull { sc ->
                val py = shortcutPinyinCache.getOrPut("${sc.name}|${sc.category}") {
                    PinyinMatcher.buildIndex(sc.name + sc.category)
                }
                val extra = if (sc.isShellShortcut) "${sc.category} shell 命令 ${sc.shellCommand}" else "${sc.category} ${sc.packageName}"
                val s = PinyinMatcher.score(trimmed, sc.name, py.fullPinyin, py.initials, extra)
                if (s > 0) {
                    val freqBoost = (slice.shortcutUsageCounts[sc.id] ?: 0).coerceAtMost(30) * 120
                    sc to (s + freqBoost)
                } else {
                    null
                }
            }.sortedWith(
                compareByDescending<Pair<AppShortcutItem, Int>> { pinnedShortcutOrder.containsKey(it.first.id) }
                    .thenBy { pinnedShortcutOrder[it.first.id] ?: Int.MAX_VALUE }
                    .thenByDescending { it.second }
            ).map { it.first }
        }

        val matchedBrowser = if (!enabled(SearchSectionType.BROWSER)) {
            emptyList()
        } else if (trimmed.isEmpty()) {
            entries.take(24)
        } else {
            entries.mapNotNull { entry ->
                val s = PinyinMatcher.score(trimmed, entry.title, entry.fullPinyin, entry.initials, "${entry.domain} ${entry.url}")
                if (s > 0) entry to (s + (if (entry.isBookmark) 120 else 0) + entry.visitCount.coerceAtMost(40)) else null
            }.sortedByDescending { it.second }.map { it.first }.take(40)
        }

        val matchedSettings = if (enabled(SearchSectionType.SETTINGS) && (tab == SearchFilterTab.SETTINGS || trimmed.isNotEmpty())) {
            LocalSearchIndex.searchSystemSettings(trimmed)
        } else {
            emptyList()
        }
        return LocalResults(query, tab, matchedShortcuts, matchedBrowser, matchedSettings)
    }

    val searchState: StateFlow<SearchUiState> = combine(
        appResults, localResults, searchSettingsFlow, metaFlow,
    ) { apps, local, slice, meta ->
        val q = apps.query
        val tab = apps.filter
        val trimmed = q.trim()
        val tagged = EngineTags.resolve(trimmed, slice.engines)
        val calc = if (slice.enableCalculator) MathEvaluator.evaluateOrNull(trimmed) else null
        val looksLikeUrl = tagged == null && trimmed.isDirectSearchUrl(allowBareDomain = tab != SearchFilterTab.FILES)
        val contactsEnabled = slice.enableContactsSearch && SearchSectionType.CONTACTS !in slice.disabledSections
        val smsEnabled = slice.enableSmsSearch && SearchSectionType.SMS !in slice.disabledSections
        val filesEnabled = SearchSectionType.FILES !in slice.disabledSections
        val currentLocal = local.takeIf { it.query == q && it.filter == tab }
        val currentAsync = meta.async.takeIf { it.query == q && it.filter == tab }
        SearchUiState(
            query = q,
            filter = tab,
            calcResult = calc,
            isUrlQuery = looksLikeUrl,
            taggedEngine = tagged,
            apps = apps.matches,
            allAppsIncludingHidden = apps.index.all,
            appUsageStatus = apps.index.usageStatus,
            shortcuts = currentLocal?.shortcuts.orEmpty(),
            browserEntries = currentLocal?.browser.orEmpty(),
            totalBrowserCount = meta.browser.entries.size,
            isSyncingBrowser = meta.browser.syncing,
            lastBrowserSyncNotice = meta.browser.notice,
            isScanningShortcuts = meta.shortcutScan.scanning,
            lastShortcutScanNotice = meta.shortcutScan.notice,
            contacts = if (contactsEnabled) currentAsync?.contacts.orEmpty() else emptyList(),
            smsList = if (smsEnabled) currentAsync?.sms.orEmpty() else emptyList(),
            systemSettings = currentLocal?.systemSettings.orEmpty(),
            localFiles = if (filesEnabled) currentAsync?.files.orEmpty() else emptyList(),
            clipboard = meta.clipboard,
            isLoadingApps = apps.index.loading,
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SearchUiState(),
    )

    init {
        viewModelScope.launch {
            repository.ensureAppCatalogLoaded()
        }

        viewModelScope.launch {
            _allBrowserEntries.value = repository.loadCachedBrowserEntries()
        }

        viewModelScope.launch {
            combine(queryFlow.debounce(110), _filter, asyncSettingsFlow, refreshVersion) { q, tab, s, _ -> Triple(q, tab, s) }
                .collectLatest { (q, tab, s) ->
                    val hasQuery = q.isNotBlank()
                    fun enabled(section: SearchSectionType) = section !in s.disabledSections &&
                        (tab == SearchFilterTab.ALL || tab.section == section)
                    val contactsEnabled = s.enableContactsSearch && enabled(SearchSectionType.CONTACTS)
                    val smsEnabled = s.enableSmsSearch && enabled(SearchSectionType.SMS)
                    val filesEnabled = enabled(SearchSectionType.FILES)
                    val contacts = if (contactsEnabled && (hasQuery || tab == SearchFilterTab.CONTACTS)) {
                        repository.searchContacts(q, s.contactUsageCounts)
                    } else emptyList()
                    val sms = if (smsEnabled && (hasQuery || tab == SearchFilterTab.SMS)) repository.searchSms(q) else emptyList()
                    val files = if (filesEnabled && (hasQuery || tab == SearchFilterTab.FILES)) repository.searchLocalFiles(q) else emptyList()
                    asyncResults.value = AsyncResults(q, tab, contacts, sms, files)
                }
        }
    }

    fun setQuery(value: String) {
        queryField.setTextAndPlaceCursorAtEnd(value)
    }

    fun setFilter(tab: SearchFilterTab) {
        _filter.value = tab
    }

    fun refreshClipboard() {
        _clipboardText.value = repository.readClipboardText()
    }

    fun launchCopyDirect(match: CopyDirectMatch): Boolean = repository.launchCopyDirect(match)

    fun refreshAppUsage() {
        viewModelScope.launch { repository.recentAppUsage.refresh() }
    }

    fun refreshContacts() = refreshSearchSources()

    fun refreshSearchSources() {
        repository.invalidateContactsCache()
        asyncResults.value = AsyncResults()
        refreshVersion.update { it + 1 }
    }

    fun recordContactUse(contactId: Long) {
        viewModelScope.launch { store.recordContactUse(contactId) }
    }

    fun openSystemSetting(item: SystemSettingItem): Boolean = repository.openSystemSetting(item)

    fun openLocalFile(item: LocalFileItem): Boolean = repository.openLocalFile(item)

    fun launchApp(packageName: String, onResult: ((launched: Boolean, wasFrozen: Boolean) -> Unit)? = null) {
        viewModelScope.launch {
            val wasFrozen = repository.isAppFrozen(packageName)
            val ok = repository.launchApp(packageName)
            if (wasFrozen && ok) {
                repository.refreshSinglePackage(packageName)
            }
            onResult?.invoke(ok, wasFrozen)
        }
    }

    fun toggleFreezeApp(packageName: String, currentlyFrozen: Boolean, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = if (currentlyFrozen) {
                repository.unfreezeAppWithRoot(packageName)
            } else {
                repository.freezeAppWithRoot(packageName)
            }
            if (ok) {
                repository.refreshSinglePackage(packageName)
            }
            onDone(ok)
        }
    }

    fun togglePinApp(packageName: String) {
        viewModelScope.launch { store.togglePinApp(packageName) }
    }

    fun setPinnedAppOrder(order: List<String>) {
        viewModelScope.launch { store.setPinnedAppOrder(order) }
    }

    fun toggleHideApp(packageName: String) {
        viewModelScope.launch { store.toggleHideApp(packageName) }
    }

    fun toggleSection(type: SearchSectionType, enabled: Boolean) {
        viewModelScope.launch { store.toggleSection(type, enabled) }
    }

    fun setSectionOrder(order: List<SearchSectionType>) {
        viewModelScope.launch { store.setSectionOrder(order) }
    }

    fun setEnginesOrder(order: List<SearchEngine>) {
        viewModelScope.launch { store.setEnginesOrder(order) }
    }

    fun setWheelSlotsOrder(order: List<WheelSlotItem>) {
        viewModelScope.launch { store.setWheelSlotsOrder(order) }
    }

    fun togglePinEngine(engineId: String) {
        viewModelScope.launch { store.togglePinEngine(engineId) }
    }

    fun togglePinShortcut(shortcutId: String) {
        viewModelScope.launch { store.togglePinShortcut(shortcutId) }
    }

    fun setPinnedShortcutsOrder(orderedPinnedIds: List<String>) {
        viewModelScope.launch { store.setPinnedShortcutsOrder(orderedPinnedIds) }
    }

    fun setAppGridColumns(columns: Int) {
        viewModelScope.launch { store.setAppGridColumns(columns) }
    }

    fun setHomeAppCount(count: Int) {
        viewModelScope.launch { store.setHomeAppCount(count) }
    }

    fun setEnableClipboardHint(enabled: Boolean) {
        viewModelScope.launch { store.setEnableClipboardHint(enabled) }
    }

    fun launchShortcutAsync(
        shortcut: AppShortcutItem,
        recordUse: Boolean = true,
        onResult: (ShortcutLaunchResult) -> Unit,
    ) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { repository.launchShortcut(shortcut) }
            if (result is ShortcutLaunchResult.Launched) {
                if (recordUse) store.recordShortcutUse(shortcut.id)
                result.unfrozenPackage?.let { repository.refreshSinglePackage(it) }
            }
            onResult(result)
        }
    }

    fun searchWithEngine(engine: SearchEngine, queryText: String) {
        viewModelScope.launch { repository.searchWithEngine(engine, queryText) }
    }

    fun setThemeMode(mode: ThemeModeOption) {
        viewModelScope.launch { store.setThemeMode(mode) }
    }

    fun setEnableGlassBlur(enabled: Boolean) {
        viewModelScope.launch { store.update { it.copy(enableGlassBlur = enabled) } }
    }

    fun setEnableCalculator(enabled: Boolean) {
        viewModelScope.launch { store.update { it.copy(enableCalculator = enabled) } }
    }

    fun setJiebaSingleCharMode(enabled: Boolean) {
        viewModelScope.launch { store.setJiebaSingleCharMode(enabled) }
    }

    fun updateEdgeConfig(transform: (EdgeConfig) -> EdgeConfig) {
        viewModelScope.launch { store.updateEdgeConfig(transform) }
    }

    fun updateOcrConfig(transform: (OcrConfig) -> OcrConfig) {
        viewModelScope.launch { store.updateOcrConfig(transform) }
    }

    fun addWheelSlot(slot: WheelSlotItem) {
        viewModelScope.launch { store.addWheelSlot(slot) }
    }

    fun removeWheelSlot(id: String) {
        viewModelScope.launch { store.removeWheelSlot(id) }
    }

    fun resetDefaultWheelSlots() {
        viewModelScope.launch { store.resetDefaultWheelSlots() }
    }

    fun updateWheelSlotIcon(id: String, iconPath: String) {
        viewModelScope.launch { store.updateWheelSlotIcon(id, iconPath) }
    }

    fun addWheelChild(parentId: String, child: WheelSlotItem) {
        viewModelScope.launch { store.addWheelChild(parentId, child) }
    }

    fun removeWheelChild(parentId: String, childId: String) {
        viewModelScope.launch { store.removeWheelChild(parentId, childId) }
    }

    fun setWheelChildrenOrder(parentId: String, order: List<WheelSlotItem>) {
        viewModelScope.launch { store.setWheelChildrenOrder(parentId, order) }
    }

    fun updateWheelChildIcon(parentId: String, childId: String, iconPath: String) {
        viewModelScope.launch { store.updateWheelChildIcon(parentId, childId, iconPath) }
    }

    fun setUseCustomTabs(enabled: Boolean) {
        viewModelScope.launch { store.setUseCustomTabs(enabled) }
    }

    fun setEnterOpensFirstResult(enabled: Boolean) {
        viewModelScope.launch { store.setEnterOpensFirstResult(enabled) }
    }

    fun setExitAfterCopy(enabled: Boolean) {
        viewModelScope.launch { store.setExitAfterCopy(enabled) }
    }

    fun setPreferXiaomiScanner(enabled: Boolean) {
        viewModelScope.launch { store.setPreferXiaomiScanner(enabled) }
    }

    fun setEnableRootBrowserSync(enabled: Boolean) {
        viewModelScope.launch {
            store.setEnableRootBrowserSync(enabled)
            if (enabled) {
                scanLauncherShortcuts()
                if (_allBrowserEntries.value.isEmpty()) {
                    syncBrowserData()
                }
            }
        }
    }

    fun launchScanner() {
        repository.launchScanner(settings.value.preferXiaomiScanner)
    }

    fun syncBrowserData(onComplete: ((BrowserSyncResult) -> Unit)? = null) {
        if (_isSyncingBrowser.value) return
        viewModelScope.launch {
            _isSyncingBrowser.value = true
            val (result, entries) = repository.syncBrowserEntriesFromRoot()
            _allBrowserEntries.value = entries
            _browserSyncNotice.value = if (result.success) {
                val sources = buildList {
                    if (result.chromeFound) add("Chrome")
                    if (result.edgeFound) add("Edge")
                }.joinToString(" + ")
                "已同步 $sources：${result.bookmarkCount} 条书签 · ${result.historyCount} 条历史"
            } else {
                result.errorMessage
            }
            _isSyncingBrowser.value = false
            onComplete?.invoke(result)
        }
    }

    fun clearBrowserData() {
        viewModelScope.launch {
            repository.clearBrowserEntries()
            _allBrowserEntries.value = emptyList()
            _browserSyncNotice.value = "已清除本地浏览器索引缓存"
        }
    }

    fun setEngineDisplayMode(mode: ItemDisplayMode) {
        viewModelScope.launch { store.setEngineDisplayMode(mode) }
    }

    fun setWheelDisplayMode(mode: ItemDisplayMode) {
        viewModelScope.launch { store.setWheelDisplayMode(mode) }
    }

    fun setSuggestionSource(source: SuggestionSourceOption) {
        SuggestionFetcher.resetBackoff()
        viewModelScope.launch { store.setSuggestionSource(source) }
    }

    fun saveEngine(engine: SearchEngine) {
        viewModelScope.launch {
            store.addOrUpdateEngine(engine)
            pruneUnusedIcons()
        }
    }

    fun deleteEngine(id: String) {
        viewModelScope.launch {
            store.deleteEngine(id)
            pruneUnusedIcons()
        }
    }

    fun resetDefaultEngines() {
        viewModelScope.launch {
            store.resetDefaultEngines()
            pruneUnusedIcons()
        }
    }

    fun saveShortcut(shortcut: AppShortcutItem) {
        viewModelScope.launch {
            store.addOrUpdateShortcut(shortcut)
            pruneUnusedIcons()
        }
    }

    fun deleteShortcut(id: String) {
        viewModelScope.launch {
            store.deleteShortcut(id)
            pruneUnusedIcons()
        }
    }

    fun restorePresetShortcuts() {
        viewModelScope.launch { store.restorePresetShortcuts() }
    }

    /** Defer automatic startup shortcut scanning so cold launch stays instant. */
    fun scheduleStartupShortcutScan() {
        viewModelScope.launch {
            val prefs = app.getSharedPreferences(SCAN_META_PREFS, android.content.Context.MODE_PRIVATE)
            val lastScan = prefs.getLong(KEY_LAST_SHORTCUT_SCAN_MS, 0L)
            val now = System.currentTimeMillis()
            val hasDiscovered = store.settingsFlow.first().shortcuts.any { it.id.startsWith("sys_") }
            if (hasDiscovered && now - lastScan < STARTUP_RESCAN_INTERVAL_MS) return@launch
            delay(STARTUP_SCAN_DELAY_MS)
            scanLauncherShortcuts()
        }
    }

    fun scanLauncherShortcuts(onComplete: ((result: ShortcutScanResult, addedCount: Int) -> Unit)? = null) {
        if (scanningShortcuts) return
        scanningShortcuts = true
        _isScanningShortcuts.value = true
        viewModelScope.launch {
            try {
                val includeRootDynamic = store.settingsFlow.first().enableRootBrowserSync
                val result = repository.scanLauncherAppShortcuts(includeRootDynamic)
                val added = if (result.items.isNotEmpty()) store.mergeDiscoveredShortcuts(result.items) else 0
                app.getSharedPreferences(SCAN_META_PREFS, android.content.Context.MODE_PRIVATE)
                    .edit().putLong(KEY_LAST_SHORTCUT_SCAN_MS, System.currentTimeMillis()).apply()
                _shortcutScanNotice.value = if (includeRootDynamic) {
                    "静态 ${result.staticCount} · 动态 ${result.dynamicCount}（新增 $added）"
                } else {
                    "静态 ${result.staticCount}（新增 $added；开 Root 可扫动态）"
                }
                onComplete?.invoke(result, added)
            } finally {
                _isScanningShortcuts.value = false
                scanningShortcuts = false
            }
        }
    }

    fun clearHistory() {
        viewModelScope.launch { store.clearSearchHistory() }
    }

    fun exportBackup(uri: Uri, onDone: (Result<Int>) -> Unit) {
        viewModelScope.launch {
            val res = BackupManager.exportBackupToUri(app, uri, settings.value)
            onDone(res)
        }
    }

    fun importBackup(uri: Uri, onDone: (BackupImportSummary) -> Unit) {
        viewModelScope.launch {
            val (summary, restored) = BackupManager.importBackupFromUri(app, uri, settings.value)
            if (summary.success && restored != null) {
                store.replaceSettings(restored)
                pruneUnusedIcons()
            }
            onDone(summary)
        }
    }

    private suspend fun pruneUnusedIcons() {
        val current = store.currentSnapshot() ?: return
        IconStorage.pruneUnusedIcons(app, store.collectReferencedIconPaths(current))
    }

    private companion object {
        const val SCAN_META_PREFS = "searchevo_scan_meta"
        const val KEY_LAST_SHORTCUT_SCAN_MS = "last_shortcut_scan_ms"
        const val STARTUP_RESCAN_INTERVAL_MS = 24L * 60L * 60L * 1000L
        const val STARTUP_SCAN_DELAY_MS = 2_200L
    }
}
