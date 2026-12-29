package com.searchevo.miuix.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.searchevo.miuix.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.util.UUID

private val Context.evoDataStore: DataStore<Preferences> by preferencesDataStore(name = "searchevo_miuix_prefs")

class SettingsStore(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        encodeDefaults = true
    }

    private val settingsKey = stringPreferencesKey("user_settings_v1")

    // Root capture is opt-in on this install only. Neither settings JSON nor Android's
    // backup/transfer of the DataStore should carry that choice onto a new device.
    private val rootScreenshotOptIn by lazy { context.noBackupFilesDir.resolve("root-ocr-enabled") }

    private val storeScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val stateLock = Any()

    @Volatile
    private var commitSeq: Long = 0L

    @Volatile
    private var lastRawJson: String? = null

    @Volatile
    private var cachedNormalized: UserSettings? = null

    private val _settingsState = MutableStateFlow<UserSettings?>(null)

    private val presetShortcuts: List<AppShortcutItem> by lazy {
        runCatching {
            val raw = context.assets.open("preset_shortcuts.json").bufferedReader().use { it.readText() }
            json.decodeFromString<List<AppShortcutItem>>(raw)
        }.getOrDefault(emptyList())
    }

    init {
        storeScope.launch {
            context.evoDataStore.data.collect { prefs ->
                val seqAtRead = commitSeq
                val decoded = decodePrefs(prefs)
                synchronized(stateLock) {
                    if (seqAtRead == commitSeq && _settingsState.value != decoded) {
                        _settingsState.value = decoded
                    }
                }
            }
        }
    }

    private suspend fun decodePrefs(prefs: Preferences): UserSettings {
        val raw = prefs[settingsKey]
        if (raw.isNullOrBlank()) {
            return synchronized(stateLock) {
                if (lastRawJson == "" && cachedNormalized != null) {
                    cachedNormalized!!
                } else {
                    normalize(UserSettings(shortcuts = presetShortcuts)).also {
                        lastRawJson = ""
                        cachedNormalized = it
                    }
                }
            }
        }
        synchronized(stateLock) {
            if (raw == lastRawJson && cachedNormalized != null) {
                return cachedNormalized!!
            }
        }
        val decoded = withContext(Dispatchers.IO) {
            val parsed = runCatching { json.decodeFromString<UserSettings>(raw) }
                .getOrElse { return@withContext normalize(UserSettings(shortcuts = presetShortcuts)) }
            normalize(parsed.copy(ocrConfig = parsed.ocrConfig.copy(rootScreenshot = rootScreenshotOptIn.isFile)))
        }
        synchronized(stateLock) {
            lastRawJson = raw
            cachedNormalized = decoded
        }
        return decoded
    }

    val settingsFlow: Flow<UserSettings> = _settingsState.filterNotNull()

    fun currentSnapshot(): UserSettings? = _settingsState.value

    private fun normalize(parsed: UserSettings): UserSettings {
        val fullOrder = (parsed.sectionOrder + SearchSectionType.entries).distinct()
        val pinnedOrder = (parsed.pinnedAppOrder + parsed.pinnedPackages).distinct()
            .filter { it in parsed.pinnedPackages || it in parsed.pinnedAppOrder }
        val usedTags = HashSet<String>()
        val normalizedEngines = parsed.engines.distinctBy { it.id }.map { engine ->
            val tag = EngineTags.normalize(engine.tag).takeIf { EngineTags.isValid(it) && usedTags.add(it) }.orEmpty()
            if (tag == engine.tag) engine else engine.copy(tag = tag)
        }
        val validEngineIds = normalizedEngines.mapTo(HashSet()) { it.id }
        val normalizedPinnedEngines = parsed.pinnedEngineIds.distinct().filter { it in validEngineIds }
        val validShortcutIds = parsed.shortcuts.mapTo(HashSet()) { it.id }
        val normalizedPinnedShortcuts = parsed.pinnedShortcutIds.distinct().filter { it in validShortcutIds }
        val normalizedDeletedShortcutIds = parsed.deletedShortcutIds.filterNot { it in validShortcutIds }.toSet()
        val sanitizedOcr = if (parsed.ocrConfig.captureMode == OcrCaptureMode.ROOT) {
            parsed.ocrConfig.copy(captureMode = OcrCaptureMode.ACCESSIBILITY)
        } else {
            parsed.ocrConfig
        }
        val normalizedOcr = if (!BuildConfig.HAS_EMBEDDED_PADDLE_OCR &&
            sanitizedOcr.engine == OcrEngineOption.PADDLE_OFFLINE
        ) {
            // Never opt into uploading screenshots just because the local model is unavailable.
            sanitizedOcr.copy(engine = OcrEngineOption.COPY_EVO_PLUGIN)
        } else {
            sanitizedOcr
        }
        val normalizedWheelSlots = normalizeWheelSlots(parsed.wheelSlots)
        return parsed.copy(
            engines = normalizedEngines,
            edgeConfig = parsed.edgeConfig.normalizedCornerSize(),
            wheelSlots = normalizedWheelSlots,
            sectionOrder = fullOrder,
            pinnedPackages = pinnedOrder.toSet(),
            pinnedAppOrder = pinnedOrder,
            pinnedEngineIds = normalizedPinnedEngines,
            pinnedShortcutIds = normalizedPinnedShortcuts,
            deletedShortcutIds = normalizedDeletedShortcutIds,
            ocrConfig = normalizedOcr,
        )
    }

    private fun normalizeWheelSlots(raw: List<WheelSlotItem>): List<WheelSlotItem> {
        val base = raw.ifEmpty { DefaultPresets.defaultWheelSlots }.take(WheelSlotItem.MAX_WHEEL_SLOTS)
        val usedIds = HashSet<String>(base.size * 2)
        return base.mapIndexed { parentIdx, slot ->
            val parentId = uniqueSlotId(slot.id, "wheel_${parentIdx}_", usedIds)
            val normalizedChildren = slot.children
                .take(WheelSlotItem.MAX_WHEEL_CHILDREN)
                .mapIndexed { childIdx, child ->
                    val childId = uniqueSlotId(child.id, "wheel_child_${parentIdx}_${childIdx}_", usedIds)
                    child.copy(id = childId, children = emptyList())
                }
            slot.copy(id = parentId, children = normalizedChildren)
        }
    }

    private fun uniqueSlotId(candidate: String, fallbackPrefix: String, usedIds: MutableSet<String>): String {
        val trimmed = candidate.trim()
        if (trimmed.isNotEmpty() && usedIds.add(trimmed)) return trimmed
        var suffix = 0
        while (true) {
            val generated = "${fallbackPrefix}${if (suffix == 0) UUID.randomUUID().toString().take(8) else suffix}"
            if (usedIds.add(generated)) return generated
            suffix++
        }
    }

    suspend fun update(transform: (UserSettings) -> UserSettings) {
        var committed: UserSettings? = null
        var committedRaw: String? = null
        context.evoDataStore.edit { prefs ->
            val current = decodePrefs(prefs)
            val updated = normalize(transform(current))
            val persisted = if (updated.ocrConfig.rootScreenshot != current.ocrConfig.rootScreenshot) {
                withContext(Dispatchers.IO) {
                    runCatching {
                        if (updated.ocrConfig.rootScreenshot) {
                            rootScreenshotOptIn.parentFile?.mkdirs()
                            rootScreenshotOptIn.createNewFile()
                        } else {
                            rootScreenshotOptIn.delete()
                        }
                    }
                    updated.copy(ocrConfig = updated.ocrConfig.copy(rootScreenshot = rootScreenshotOptIn.isFile))
                }
            } else {
                updated
            }
            committed = persisted
            if (persisted != current || prefs[settingsKey].isNullOrBlank()) {
                val encoded = json.encodeToString(UserSettings.serializer(), persisted)
                prefs[settingsKey] = encoded
                committedRaw = encoded
            }
        }
        committed?.let { updated ->
            synchronized(stateLock) {
                commitSeq++
                if (committedRaw != null) {
                    lastRawJson = committedRaw
                }
                cachedNormalized = updated
                _settingsState.value = updated
            }
        }
    }

    suspend fun replaceSettings(newSettings: UserSettings) = update { newSettings }

    suspend fun setThemeMode(mode: ThemeModeOption) = update { it.copy(themeMode = mode) }

    suspend fun updateEdgeConfig(transform: (EdgeConfig) -> EdgeConfig) = update {
        it.copy(edgeConfig = transform(it.edgeConfig))
    }

    suspend fun updateOcrConfig(transform: (OcrConfig) -> OcrConfig) = update {
        it.copy(ocrConfig = transform(it.ocrConfig))
    }

    suspend fun addWheelSlot(slot: WheelSlotItem) = update { current ->
        if (current.wheelSlots.size >= WheelSlotItem.MAX_WHEEL_SLOTS) return@update current
        val key = slot.semanticKey()
        if (current.wheelSlots.any { it.semanticKey() == key }) return@update current
        val id = slot.id.ifBlank { "wheel_${UUID.randomUUID()}" }
        current.copy(wheelSlots = current.wheelSlots + slot.copy(id = id))
    }

    suspend fun removeWheelSlot(id: String) = update { current ->
        val next = current.wheelSlots.filterNot { it.id == id }
        current.copy(wheelSlots = next.ifEmpty { DefaultPresets.defaultWheelSlots })
    }

    suspend fun moveWheelSlot(id: String, moveUp: Boolean) = update { current ->
        val list = current.wheelSlots.toMutableList()
        val idx = list.indexOfFirst { it.id == id }
        if (idx == -1) return@update current
        val target = if (moveUp) idx - 1 else idx + 1
        if (target !in list.indices) return@update current
        val item = list.removeAt(idx)
        list.add(target, item)
        current.copy(wheelSlots = list)
    }

    suspend fun reorderWheelSlots(fromIndex: Int, toIndex: Int) = update { current ->
        val list = current.wheelSlots.toMutableList()
        if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) return@update current
        val item = list.removeAt(fromIndex)
        list.add(toIndex, item)
        current.copy(wheelSlots = list)
    }

    suspend fun resetDefaultWheelSlots() = update {
        it.copy(wheelSlots = DefaultPresets.defaultWheelSlots)
    }

    suspend fun updateWheelSlotIcon(id: String, iconPath: String) = update { current ->
        current.copy(
            wheelSlots = current.wheelSlots.map { if (it.id == id) it.copy(customIconPath = iconPath) else it }
        )
    }

    suspend fun addWheelChild(parentId: String, child: WheelSlotItem) = update { current ->
        val childKey = child.semanticKey()
        current.copy(
            wheelSlots = current.wheelSlots.map { parent ->
                if (
                    parent.id != parentId ||
                    parent.children.size >= WheelSlotItem.MAX_WHEEL_CHILDREN ||
                    parent.semanticKey() == childKey ||
                    parent.children.any { it.semanticKey() == childKey }
                ) {
                    parent
                } else {
                    val childId = child.id.ifBlank { "wheel_child_${UUID.randomUUID()}" }
                    parent.copy(children = parent.children + child.copy(id = childId, children = emptyList()))
                }
            }
        )
    }

    suspend fun removeWheelChild(parentId: String, childId: String) = update { current ->
        current.copy(
            wheelSlots = current.wheelSlots.map { parent ->
                if (parent.id == parentId) {
                    parent.copy(children = parent.children.filterNot { it.id == childId })
                } else {
                    parent
                }
            }
        )
    }

    suspend fun reorderWheelChildren(parentId: String, fromIndex: Int, toIndex: Int) = update { current ->
        current.copy(
            wheelSlots = current.wheelSlots.map { parent ->
                if (parent.id != parentId) return@map parent
                val list = parent.children.toMutableList()
                if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) return@map parent
                val item = list.removeAt(fromIndex)
                list.add(toIndex, item)
                parent.copy(children = list)
            }
        )
    }

    suspend fun setWheelChildrenOrder(parentId: String, order: List<WheelSlotItem>) = update { current ->
        current.copy(
            wheelSlots = current.wheelSlots.map { parent ->
                if (parent.id == parentId) {
                    parent.copy(children = order.map { it.copy(children = emptyList()) })
                } else {
                    parent
                }
            }
        )
    }

    suspend fun updateWheelChildIcon(parentId: String, childId: String, iconPath: String) = update { current ->
        current.copy(
            wheelSlots = current.wheelSlots.map { parent ->
                if (parent.id == parentId) {
                    parent.copy(
                        children = parent.children.map { child ->
                            if (child.id == childId) child.copy(customIconPath = iconPath) else child
                        }
                    )
                } else {
                    parent
                }
            }
        )
    }

    suspend fun setUseCustomTabs(enabled: Boolean) = update { it.copy(useCustomTabs = enabled) }
    suspend fun setEnterOpensFirstResult(enabled: Boolean) = update { it.copy(enterOpensFirstResult = enabled) }
    suspend fun setExitAfterCopy(enabled: Boolean) = update { it.copy(exitAfterCopy = enabled) }
    suspend fun setPreferXiaomiScanner(enabled: Boolean) = update { it.copy(preferXiaomiScanner = enabled) }
    suspend fun setEnableRootBrowserSync(enabled: Boolean) = update { it.copy(enableRootBrowserSync = enabled) }
    suspend fun setLastBrowserSyncTime(ts: Long) = update { it.copy(lastBrowserSyncTime = ts) }
    suspend fun setEngineDisplayMode(mode: ItemDisplayMode) = update { it.copy(engineDisplayMode = mode) }
    suspend fun setWheelDisplayMode(mode: ItemDisplayMode) = update { it.copy(wheelDisplayMode = mode) }
    suspend fun setSuggestionSource(source: SuggestionSourceOption) = update { it.copy(suggestionSource = source) }

    suspend fun recordAppLaunch(packageName: String) = update { current ->
        val nextCount = (current.usageCounts[packageName] ?: 0) + 1
        current.copy(usageCounts = current.usageCounts + (packageName to nextCount))
    }

    suspend fun recordContactUse(contactId: Long) = update { current ->
        val nextCount = (current.contactUsageCounts[contactId] ?: 0) + 1
        current.copy(contactUsageCounts = current.contactUsageCounts + (contactId to nextCount))
    }

    suspend fun recordShortcutUse(shortcutId: String) = update { current ->
        val nextCount = (current.shortcutUsageCounts[shortcutId] ?: 0) + 1
        current.copy(shortcutUsageCounts = current.shortcutUsageCounts + (shortcutId to nextCount))
    }

    suspend fun recordEngineUse(engineId: String) {
        if (engineId.isBlank()) return
        update { current ->
            val nextCount = (current.engineUsageCounts[engineId] ?: 0) + 1
            current.copy(engineUsageCounts = current.engineUsageCounts + (engineId to nextCount))
        }
    }

    suspend fun togglePinEngine(engineId: String) = update { current ->
        val nextPinned = if (engineId in current.pinnedEngineIds) {
            current.pinnedEngineIds.filterNot { it == engineId }
        } else {
            current.pinnedEngineIds + engineId
        }
        current.copy(pinnedEngineIds = nextPinned)
    }

    suspend fun togglePinShortcut(shortcutId: String) = update { current ->
        val nextPinned = if (shortcutId in current.pinnedShortcutIds) {
            current.pinnedShortcutIds.filterNot { it == shortcutId }
        } else {
            current.pinnedShortcutIds + shortcutId
        }
        current.copy(pinnedShortcutIds = nextPinned)
    }

    suspend fun setPinnedShortcutsOrder(orderedPinnedIds: List<String>) = update { current ->
        val currentSet = current.pinnedShortcutIds.toSet()
        val nextPinned = (orderedPinnedIds.filter { it in currentSet } + current.pinnedShortcutIds).distinct()
        val orderedSubset = nextPinned.filter { id -> current.shortcuts.any { it.id == id } }
        val byId = current.shortcuts.associateBy { it.id }
        val subsetSet = orderedSubset.toSet()
        val queue = ArrayDeque(orderedSubset.mapNotNull { byId[it] })
        val nextShortcuts = current.shortcuts.map { sc ->
            if (sc.id in subsetSet && queue.isNotEmpty()) queue.removeFirst() else sc
        }
        current.copy(pinnedShortcutIds = nextPinned, shortcuts = nextShortcuts)
    }

    suspend fun togglePinApp(packageName: String) = update { current ->
        val isPinned = packageName in current.pinnedPackages
        if (isPinned) {
            current.copy(
                pinnedPackages = current.pinnedPackages - packageName,
                pinnedAppOrder = current.pinnedAppOrder.filterNot { it == packageName },
            )
        } else {
            current.copy(
                pinnedPackages = current.pinnedPackages + packageName,
                pinnedAppOrder = current.pinnedAppOrder + packageName,
                hiddenPackages = current.hiddenPackages - packageName,
            )
        }
    }

    suspend fun movePinnedApp(packageName: String, moveUp: Boolean) = update { current ->
        val list = current.pinnedAppOrder.toMutableList()
        val idx = list.indexOf(packageName)
        if (idx == -1) return@update current
        val target = if (moveUp) idx - 1 else idx + 1
        if (target !in list.indices) return@update current
        val item = list.removeAt(idx)
        list.add(target, item)
        current.copy(pinnedAppOrder = list, pinnedPackages = list.toSet())
    }

    suspend fun setPinnedAppOrder(order: List<String>) = update { current ->
        val distinct = order.distinct()
        current.copy(pinnedAppOrder = distinct, pinnedPackages = distinct.toSet())
    }

    suspend fun toggleHideApp(packageName: String) = update { current ->
        if (packageName in current.hiddenPackages) {
            current.copy(hiddenPackages = current.hiddenPackages - packageName)
        } else {
            current.copy(
                hiddenPackages = current.hiddenPackages + packageName,
                pinnedPackages = current.pinnedPackages - packageName,
                pinnedAppOrder = current.pinnedAppOrder.filterNot { it == packageName },
            )
        }
    }

    suspend fun toggleSection(type: SearchSectionType, enabled: Boolean) = update { current ->
        val nextDisabled = if (enabled) current.disabledSections - type else current.disabledSections + type
        current.copy(
            disabledSections = nextDisabled,
            enableContactsSearch = if (type == SearchSectionType.CONTACTS) enabled else current.enableContactsSearch,
            enableSmsSearch = if (type == SearchSectionType.SMS) enabled else current.enableSmsSearch,
        )
    }

    suspend fun moveSection(type: SearchSectionType, moveUp: Boolean) = update { current ->
        val list = current.sectionOrder.toMutableList()
        val idx = list.indexOf(type)
        if (idx == -1) return@update current
        val target = if (moveUp) idx - 1 else idx + 1
        if (target !in list.indices) return@update current
        val item = list.removeAt(idx)
        list.add(target, item)
        current.copy(sectionOrder = list)
    }

    suspend fun setSectionOrder(order: List<SearchSectionType>) = update { current ->
        val full = (order + SearchSectionType.entries).distinct()
        current.copy(sectionOrder = full)
    }

    suspend fun setEnginesOrder(order: List<SearchEngine>) = update { current ->
        if (order.isEmpty()) current else {
            val orderIds = order.map { it.id }
            val pinnedSet = current.pinnedEngineIds.toSet()
            val nextPinned = (orderIds.filter { it in pinnedSet } + current.pinnedEngineIds).distinct()
            current.copy(engines = order, pinnedEngineIds = nextPinned)
        }
    }

    suspend fun setWheelSlotsOrder(order: List<WheelSlotItem>) = update { current ->
        if (order.isEmpty()) current else current.copy(wheelSlots = order)
    }

    suspend fun setShortcutsOrderByIds(orderedVisibleIds: List<String>) = update { current ->
        if (orderedVisibleIds.isEmpty()) return@update current
        val byId = current.shortcuts.associateBy { it.id }
        val visibleSet = orderedVisibleIds.toSet()
        val reorderedQueue = ArrayDeque(orderedVisibleIds.mapNotNull { byId[it] })
        val merged = current.shortcuts.map { sc ->
            if (sc.id in visibleSet && reorderedQueue.isNotEmpty()) reorderedQueue.removeFirst() else sc
        }
        val pinnedSet = current.pinnedShortcutIds.toSet()
        val reorderedPinned = orderedVisibleIds.filter { it in pinnedSet }
        val nextPinned = if (reorderedPinned.isEmpty()) {
            current.pinnedShortcutIds
        } else {
            val rq = ArrayDeque(reorderedPinned)
            val reorderedSet = reorderedPinned.toSet()
            current.pinnedShortcutIds.map { id ->
                if (id in reorderedSet && rq.isNotEmpty()) rq.removeFirst() else id
            }
        }
        current.copy(shortcuts = merged, pinnedShortcutIds = nextPinned)
    }

    suspend fun setAppGridColumns(columns: Int) = update {
        it.copy(appGridColumns = columns.coerceIn(4, 6))
    }

    suspend fun setHomeAppCount(count: Int) = update {
        it.copy(homeAppCount = count.coerceIn(8, 30))
    }

    suspend fun setEnableClipboardHint(enabled: Boolean) = update {
        it.copy(enableClipboardHint = enabled)
    }

    suspend fun recordSearchHistory(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        update { current ->
            val next = (listOf(trimmed) + current.searchHistory.filterNot { it == trimmed }).take(16)
            current.copy(searchHistory = next)
        }
    }

    suspend fun clearSearchHistory() = update { it.copy(searchHistory = emptyList()) }

    suspend fun addOrUpdateEngine(engine: SearchEngine) = update { current ->
        val id = engine.id.ifBlank { UUID.randomUUID().toString() }
        val tag = EngineTags.normalize(engine.tag)
        if (tag.isNotEmpty() && (!EngineTags.isValid(tag) || current.engines.any { it.id != id && it.tag == tag })) {
            return@update current
        }
        val normalized = engine.copy(id = id, shortLabel = engine.shortLabel.ifBlank { engine.name.take(2) }, tag = tag)
        val exists = current.engines.any { it.id == id }
        val nextList = if (exists) {
            current.engines.map { if (it.id == id) normalized else it }
        } else {
            current.engines + normalized
        }
        current.copy(engines = nextList)
    }

    suspend fun deleteEngine(id: String) = update { current ->
        current.copy(
            engines = current.engines.filterNot { it.id == id },
            pinnedEngineIds = current.pinnedEngineIds.filterNot { it == id },
        )
    }

    suspend fun moveEngine(id: String, moveUp: Boolean) = update { current ->
        val list = current.engines.toMutableList()
        val idx = list.indexOfFirst { it.id == id }
        if (idx == -1) return@update current
        val target = if (moveUp) idx - 1 else idx + 1
        if (target !in list.indices) return@update current
        val item = list.removeAt(idx)
        list.add(target, item)
        current.copy(engines = list)
    }

    suspend fun reorderEngines(fromIndex: Int, toIndex: Int) = update { current ->
        val list = current.engines.toMutableList()
        if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) return@update current
        val item = list.removeAt(fromIndex)
        list.add(toIndex, item)
        current.copy(engines = list)
    }

    suspend fun reorderShortcutsById(fromId: String, toId: String) = update { current ->
        val list = current.shortcuts.toMutableList()
        val fromIdx = list.indexOfFirst { it.id == fromId }
        val toIdx = list.indexOfFirst { it.id == toId }
        if (fromIdx == -1 || toIdx == -1 || fromIdx == toIdx) return@update current
        val item = list.removeAt(fromIdx)
        list.add(toIdx, item)
        current.copy(shortcuts = list)
    }

    suspend fun resetDefaultEngines() = update {
        it.copy(engines = DefaultPresets.defaultEngines, pinnedEngineIds = emptyList())
    }

    suspend fun addOrUpdateShortcut(shortcut: AppShortcutItem) = update { current ->
        val id = shortcut.id.ifBlank { UUID.randomUUID().toString() }
        val normalized = shortcut.copy(id = id)
        val exists = current.shortcuts.any { it.id == id }
        val next = if (exists) {
            current.shortcuts.map { if (it.id == id) normalized else it }
        } else {
            listOf(normalized) + current.shortcuts
        }
        current.copy(
            shortcuts = next,
            deletedShortcutIds = current.deletedShortcutIds - id,
        )
    }

    suspend fun deleteShortcut(id: String) = update { current ->
        current.copy(
            shortcuts = current.shortcuts.filterNot { it.id == id },
            pinnedShortcutIds = current.pinnedShortcutIds.filterNot { it == id },
            shortcutUsageCounts = current.shortcutUsageCounts - id,
            deletedShortcutIds = current.deletedShortcutIds + id,
        )
    }

    suspend fun restorePresetShortcuts() = update { current ->
        val existingIds = current.shortcuts.map { it.id }.toSet()
        val missing = presetShortcuts.filterNot { it.id in existingIds }
        current.copy(shortcuts = current.shortcuts + missing)
    }

    suspend fun mergeDiscoveredShortcuts(discovered: List<AppShortcutItem>): Int {
        if (discovered.isEmpty()) return 0
        var addedCount = 0
        var committed: UserSettings? = null
        var committedRaw: String? = null
        context.evoDataStore.edit { prefs ->
            val current = decodePrefs(prefs)

            val next = current.shortcuts.toMutableList()
            val positions = next.withIndex().associate { (index, item) -> item.id to index }.toMutableMap()
            val existingUris = next.filter { !it.isShellShortcut && it.uri.isNotBlank() }
                .map { it.uri.trim() }
                .toHashSet()
            val existingPkgNames = next.filterNot { it.isShellShortcut }
                .map { it.packageName to it.name.trim() }
                .toHashSet()

            for (item in discovered) {
                if (item.id in current.deletedShortcutIds) continue
                val index = positions[item.id]
                val uri = item.uri.trim()
                val name = item.name.trim()
                if (item.isPublishedDynamicShortcut) {
                    if (!current.enableRootBrowserSync) continue
                    if (index != null) {
                        // The publisher owns the destination; keep the user's label, icon and order.
                        val saved = next[index]
                        if (saved.packageName == item.packageName) next[index] = saved.copy(uri = item.uri)
                        continue
                    }
                } else {
                    if (index != null || uri in existingUris || (item.packageName to name) in existingPkgNames) continue
                    val suffix = name.substringAfter(" · ", name).trim()
                    val samePkgSuffixDup = item.packageName.isNotBlank() && suffix.isNotEmpty() &&
                        current.shortcuts.any {
                            it.packageName == item.packageName && it.name.trim().endsWith(suffix, ignoreCase = true)
                        }
                    if (samePkgSuffixDup) continue
                }
                positions[item.id] = next.size
                existingUris.add(uri)
                existingPkgNames.add(item.packageName to name)
                next.add(item)
                addedCount++
            }

            if (next != current.shortcuts) {
                val updated = normalize(current.copy(shortcuts = next))
                val encoded = json.encodeToString(UserSettings.serializer(), updated)
                prefs[settingsKey] = encoded
                committed = updated
                committedRaw = encoded
            }
        }
        committed?.let { updated ->
            synchronized(stateLock) {
                commitSeq++
                if (committedRaw != null) {
                    lastRawJson = committedRaw
                }
                cachedNormalized = updated
                _settingsState.value = updated
            }
        }
        return addedCount
    }

    suspend fun setJiebaSingleCharMode(enabled: Boolean) = update {
        it.copy(jiebaSingleCharMode = enabled)
    }
}
