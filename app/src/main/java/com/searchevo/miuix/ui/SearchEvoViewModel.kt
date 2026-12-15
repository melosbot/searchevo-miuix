package com.searchevo.miuix.ui

import android.net.Uri
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.searchevo.miuix.SearchEvoApp
import com.searchevo.miuix.data.AppShortcutItem
import com.searchevo.miuix.data.AppUsageSnapshot
import com.searchevo.miuix.data.AppUsageStatus
import com.searchevo.miuix.data.BackupImportSummary
import com.searchevo.miuix.data.BackupManager
import com.searchevo.miuix.data.BrowserEntry
import com.searchevo.miuix.data.BrowserSyncResult
import com.searchevo.miuix.data.ContactItem
import com.searchevo.miuix.data.CopyDirectMatch
import com.searchevo.miuix.data.EdgeConfig
import com.searchevo.miuix.data.EngineTags
import com.searchevo.miuix.data.InstalledApp
import com.searchevo.miuix.data.ItemDisplayMode
import com.searchevo.miuix.data.LocalFileItem
import com.searchevo.miuix.data.LocalSearchIndex
import com.searchevo.miuix.data.MathEvaluator
import com.searchevo.miuix.data.OcrConfig
import com.searchevo.miuix.data.OverlayBackgroundBlurMode
import com.searchevo.miuix.data.OverlayBlurPreset
import com.searchevo.miuix.data.OverlayStrokeStyle
import com.searchevo.miuix.data.PinyinMatcher
import com.searchevo.miuix.data.RawInstalledApp
import com.searchevo.miuix.data.SearchEngine
import com.searchevo.miuix.data.SearchFilterTab
import com.searchevo.miuix.data.SearchSectionType
import com.searchevo.miuix.data.ShortcutLaunchResult
import com.searchevo.miuix.data.ShortcutScanResult
import com.searchevo.miuix.data.SmsItem
import com.searchevo.miuix.data.SuggestionSourceOption
import com.searchevo.miuix.data.SystemSettingItem
import com.searchevo.miuix.data.ThemeModeOption
import com.searchevo.miuix.data.UserSettings
import com.searchevo.miuix.data.WheelSlotItem
import com.searchevo.miuix.data.isShellShortcut
import com.searchevo.miuix.data.projectInstalledApps
import com.searchevo.miuix.data.sortEnginesByPriority
import com.searchevo.miuix.data.sortShortcutsByPriority
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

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
    val clipboardText: String = "",
    val clipboardDirectMatch: CopyDirectMatch? = null,
    val isLoadingApps: Boolean = true,
)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class SearchEvoViewModel : ViewModel() {

    private val app = SearchEvoApp.instance
    private val store = app.settingsStore
    val repository = app.searchRepository

    val settings: StateFlow<UserSettings> = store.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UserSettings(),
    )

    val queryField = TextFieldState()
    private val queryFlow = snapshotFlow { queryField.text.toString() }

    private val _filter = MutableStateFlow(SearchFilterTab.ALL)
    val filter: StateFlow<SearchFilterTab> = _filter.asStateFlow()

    private val asyncResults = MutableStateFlow(AsyncResults())
    private val refreshVersion = MutableStateFlow(0)
    private val _clipboardText = MutableStateFlow("")
    private val _clipboardDirectMatch = MutableStateFlow<CopyDirectMatch?>(null)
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
    private val clipboardMetaFlow = combine(_clipboardText, _clipboardDirectMatch) { text, match ->
        text to match?.takeIf { it.sourceText == text }
    }
    private val metaFlow = combine(
        asyncResults,
        clipboardMetaFlow,
        browserMetaFlow,
        shortcutScanMetaFlow,
        ::MetaBundle,
    )

    private data class MetaBundle(
        val async: AsyncResults,
        val clipboard: Pair<String, CopyDirectMatch?>,
        val browser: BrowserMeta,
        val shortcutScan: ShortcutScanMeta,
    )

    private data class SearchSettingsSlice(
        val engines: List<SearchEngine>,
        val pinnedEngineIds: List<String>,
        val engineUsageCounts: Map<String, Int>,
        val shortcuts: List<AppShortcutItem>,
        val pinnedShortcutIds: List<String>,
        val shortcutUsageCounts: Map<String, Int>,
        val pinnedAppOrder: List<String>,
        val hiddenPackages: Set<String>,
        val localUsageCounts: Map<String, Int>,
        val systemUsage: AppUsageSnapshot,
        val enableCalculator: Boolean,
        val enableContactsSearch: Boolean,
        val enableSmsSearch: Boolean,
        val disabledSections: Set<SearchSectionType>,
        val enableClipboardHint: Boolean,
    )

    private data class SearchCombineInput(
        val query: String,
        val filter: SearchFilterTab,
        val slice: SearchSettingsSlice,
        val rawApps: List<RawInstalledApp>?,
        val meta: MetaBundle,
    )

    private data class AsyncSearchSettingsSlice(
        val enableContactsSearch: Boolean,
        val enableSmsSearch: Boolean,
        val disabledSections: Set<SearchSectionType>,
        val contactUsageCounts: Map<Long, Int>,
    )

    private val searchSettingsFlow = combine(settings, repository.recentAppUsage.state) { s, usage ->
        SearchSettingsSlice(
            engines = s.engines,
            pinnedEngineIds = s.pinnedEngineIds,
            engineUsageCounts = s.engineUsageCounts,
            shortcuts = s.shortcuts,
            pinnedShortcutIds = s.pinnedShortcutIds,
            shortcutUsageCounts = s.shortcutUsageCounts,
            pinnedAppOrder = s.pinnedAppOrder,
            hiddenPackages = s.hiddenPackages,
            localUsageCounts = s.usageCounts,
            systemUsage = usage,
            enableCalculator = s.enableCalculator,
            enableContactsSearch = s.enableContactsSearch,
            enableSmsSearch = s.enableSmsSearch,
            disabledSections = s.disabledSections,
            enableClipboardHint = s.enableClipboardHint,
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

    val searchState: StateFlow<SearchUiState> = combine(
        queryFlow,
        _filter,
        searchSettingsFlow,
        repository.rawAppCatalog,
        metaFlow,
        ::SearchCombineInput,
    ).mapLatest { input ->
        withContext(Dispatchers.Default) {
            computeSearchUiState(input)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SearchUiState(),
    )

    private fun computeSearchUiState(input: SearchCombineInput): SearchUiState {
        val q = input.query
        val tab = input.filter
        val slice = input.slice
        val rawApps = input.rawApps
        val usage = slice.systemUsage.rankingFor(rawApps.orEmpty(), slice.localUsageCounts)
        val allApps = projectInstalledApps(rawApps.orEmpty(), slice.pinnedAppOrder, slice.hiddenPackages, usage.counts)
        val meta = input.meta
        val trimmed = q.trim()
        val sortedEngines = sortEnginesByPriority(slice.engines, slice.pinnedEngineIds, slice.engineUsageCounts)
        val tagged = EngineTags.resolve(trimmed, sortedEngines)
        val visibleApps = if (SearchSectionType.APPS in slice.disabledSections) emptyList() else allApps.filterNot { it.isHidden }
        val matchedApps = if (trimmed.isEmpty()) {
            visibleApps
        } else {
            visibleApps.mapNotNull { item ->
                val s = PinyinMatcher.score(trimmed, item.label, item.fullPinyin, item.initials, item.packageName)
                if (s > 0) {
                    val freqBoost = item.usageCount.coerceAtMost(30) * 160
                    item to (s + freqBoost)
                } else {
                    null
                }
            }.sortedWith(
                compareByDescending<Pair<InstalledApp, Int>> {
                    it.first.label.equals(trimmed, ignoreCase = true) || it.first.packageName.equals(trimmed, ignoreCase = true)
                }.thenByDescending { it.first.isPinned }
                    .thenBy { it.first.pinOrder }
                    .thenByDescending { it.second }
                    .thenByDescending { it.first.usageCount }
            ).map { it.first }
        }

        val installedShortcuts = if (SearchSectionType.SHORTCUTS in slice.disabledSections) emptyList() else {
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

        val calc = if (slice.enableCalculator) MathEvaluator.evaluateOrNull(trimmed) else null
        val looksLikeUrl = tagged == null && trimmed.isDirectSearchUrl(allowBareDomain = tab != SearchFilterTab.FILES)

        val contactsEnabled = slice.enableContactsSearch && SearchSectionType.CONTACTS !in slice.disabledSections
        val smsEnabled = slice.enableSmsSearch && SearchSectionType.SMS !in slice.disabledSections
        val browserEnabled = SearchSectionType.BROWSER !in slice.disabledSections
        val settingsEnabled = SearchSectionType.SETTINGS !in slice.disabledSections
        val filesEnabled = SearchSectionType.FILES !in slice.disabledSections

        val matchedBrowser = if (!browserEnabled) {
            emptyList()
        } else if (trimmed.isEmpty()) {
            meta.browser.entries.take(24)
        } else {
            meta.browser.entries.mapNotNull { entry ->
                val s = PinyinMatcher.score(trimmed, entry.title, entry.fullPinyin, entry.initials, "${entry.domain} ${entry.url}")
                if (s > 0) entry to (s + (if (entry.isBookmark) 120 else 0) + entry.visitCount.coerceAtMost(40)) else null
            }.sortedByDescending { it.second }.map { it.first }.take(40)
        }

        val matchedSettings = if (settingsEnabled && (tab == SearchFilterTab.SETTINGS || trimmed.isNotEmpty())) {
            LocalSearchIndex.searchSystemSettings(trimmed)
        } else {
            emptyList()
        }

        val currentAsync = meta.async.takeIf { it.query == q && it.filter == tab }
        return SearchUiState(
            query = q,
            filter = tab,
            calcResult = calc,
            isUrlQuery = looksLikeUrl,
            taggedEngine = tagged,
            apps = matchedApps,
            allAppsIncludingHidden = allApps,
            appUsageStatus = usage.status,
            shortcuts = matchedShortcuts,
            browserEntries = matchedBrowser,
            totalBrowserCount = meta.browser.entries.size,
            isSyncingBrowser = meta.browser.syncing,
            lastBrowserSyncNotice = meta.browser.notice,
            isScanningShortcuts = meta.shortcutScan.scanning,
            lastShortcutScanNotice = meta.shortcutScan.notice,
            contacts = if (contactsEnabled) currentAsync?.contacts.orEmpty() else emptyList(),
            smsList = if (smsEnabled) currentAsync?.sms.orEmpty() else emptyList(),
            systemSettings = matchedSettings,
            localFiles = if (filesEnabled) currentAsync?.files.orEmpty() else emptyList(),
            clipboardText = if (slice.enableClipboardHint) meta.clipboard.first else "",
            clipboardDirectMatch = if (slice.enableClipboardHint) meta.clipboard.second else null,
            isLoadingApps = rawApps == null,
        )
    }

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
                    val contactsEnabled = s.enableContactsSearch && SearchSectionType.CONTACTS !in s.disabledSections
                    val smsEnabled = s.enableSmsSearch && SearchSectionType.SMS !in s.disabledSections
                    val filesEnabled = SearchSectionType.FILES !in s.disabledSections
                    val contacts = if (contactsEnabled && (hasQuery || tab == SearchFilterTab.CONTACTS)) {
                        repository.searchContacts(q, s.contactUsageCounts)
                    } else emptyList()
                    val sms = if (smsEnabled && (hasQuery || tab == SearchFilterTab.SMS)) repository.searchSms(q) else emptyList()
                    val files = if (filesEnabled && (hasQuery || tab == SearchFilterTab.FILES)) repository.searchLocalFiles(q) else emptyList()
                    asyncResults.value = AsyncResults(q, tab, contacts, sms, files)
                }
        }

        viewModelScope.launch {
            combine(
                _clipboardText,
                settings.map { it.enableClipboardHint }.distinctUntilChanged(),
                repository.rawAppCatalog,
            ) { clip, enabled, _ -> clip to enabled }
                .collectLatest { (clip, enabled) ->
                    if (!enabled || clip.isBlank()) {
                        _clipboardDirectMatch.value = null
                        return@collectLatest
                    }
                    if (_clipboardDirectMatch.value?.sourceText != clip) {
                        _clipboardDirectMatch.value = null
                    }
                    val resolved = withContext(Dispatchers.IO) {
                        repository.resolveCopyDirect(clip)
                    }
                    if (_clipboardText.value == clip) {
                        _clipboardDirectMatch.value = resolved
                    }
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
        val next = repository.readClipboardText()
        if (next != _clipboardText.value) {
            _clipboardDirectMatch.value = null
            _clipboardText.value = next
        }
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

    fun refreshAll() {
        viewModelScope.launch {
            repository.invalidatePackageCache()
            repository.ensureAppCatalogLoaded(forceRefresh = true)
            refreshSearchSources()
            refreshClipboard()
        }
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

    fun launchAppInFreeform(packageName: String, onResult: ((launched: Boolean) -> Unit)? = null) {
        viewModelScope.launch {
            val wasFrozen = repository.isAppFrozen(packageName)
            val ok = repository.launchAppInFreeform(packageName)
            if (wasFrozen && ok) {
                repository.refreshSinglePackage(packageName)
            }
            onResult?.invoke(ok)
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

    fun movePinnedApp(packageName: String, moveUp: Boolean) {
        viewModelScope.launch { store.movePinnedApp(packageName, moveUp) }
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

    fun moveSection(type: SearchSectionType, moveUp: Boolean) {
        viewModelScope.launch { store.moveSection(type, moveUp) }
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

    fun setShortcutsOrderByIds(orderedVisibleIds: List<String>) {
        viewModelScope.launch { store.setShortcutsOrderByIds(orderedVisibleIds) }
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

    fun setOverlayBgBlurMode(mode: OverlayBackgroundBlurMode) {
        viewModelScope.launch { store.setOverlayBgBlurMode(mode) }
    }

    fun setOverlayBlurRadiusDp(radiusDp: Int) {
        viewModelScope.launch { store.setOverlayBlurRadiusDp(radiusDp) }
    }

    fun setOverlayBlurPreset(preset: OverlayBlurPreset) {
        viewModelScope.launch { store.setOverlayBlurPreset(preset) }
    }

    fun setOverlayStrokeStyle(style: OverlayStrokeStyle) {
        viewModelScope.launch { store.setOverlayStrokeStyle(style) }
    }

    fun setEnableContactsSearch(enabled: Boolean) {
        viewModelScope.launch { store.toggleSection(SearchSectionType.CONTACTS, enabled) }
    }

    fun setEnableSmsSearch(enabled: Boolean) {
        viewModelScope.launch { store.toggleSection(SearchSectionType.SMS, enabled) }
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

    fun moveWheelSlot(id: String, moveUp: Boolean) {
        viewModelScope.launch { store.moveWheelSlot(id, moveUp) }
    }

    fun reorderWheelSlots(fromIndex: Int, toIndex: Int) {
        viewModelScope.launch { store.reorderWheelSlots(fromIndex, toIndex) }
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
        viewModelScope.launch { store.setSuggestionSource(source) }
    }

    fun saveEngine(engine: SearchEngine) {
        viewModelScope.launch { store.addOrUpdateEngine(engine) }
    }

    fun deleteEngine(id: String) {
        viewModelScope.launch { store.deleteEngine(id) }
    }

    fun moveEngine(id: String, moveUp: Boolean) {
        viewModelScope.launch { store.moveEngine(id, moveUp) }
    }

    fun reorderEngines(fromIndex: Int, toIndex: Int) {
        viewModelScope.launch { store.reorderEngines(fromIndex, toIndex) }
    }

    fun reorderShortcutsById(fromId: String, toId: String) {
        viewModelScope.launch { store.reorderShortcutsById(fromId, toId) }
    }

    fun resetDefaultEngines() {
        viewModelScope.launch { store.resetDefaultEngines() }
    }

    fun saveShortcut(shortcut: AppShortcutItem) {
        viewModelScope.launch { store.addOrUpdateShortcut(shortcut) }
    }

    fun deleteShortcut(id: String) {
        viewModelScope.launch { store.deleteShortcut(id) }
    }

    fun restorePresetShortcuts() {
        viewModelScope.launch { store.restorePresetShortcuts() }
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
            }
            onDone(summary)
        }
    }
}
