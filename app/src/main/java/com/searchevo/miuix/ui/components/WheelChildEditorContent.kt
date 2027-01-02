package com.searchevo.miuix.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.searchevo.miuix.R
import com.searchevo.miuix.data.AppShortcutItem
import com.searchevo.miuix.data.EdgeTriggerAction
import com.searchevo.miuix.data.InstalledApp
import com.searchevo.miuix.data.PinyinMatcher
import com.searchevo.miuix.data.SearchEngine
import com.searchevo.miuix.data.WheelSlotItem
import com.searchevo.miuix.data.WheelSlotType
import com.searchevo.miuix.data.hasSubmenu
import com.searchevo.miuix.data.isShellShortcut
import com.searchevo.miuix.data.semanticKey
import com.searchevo.miuix.data.toWheelSlot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical

@Composable
internal fun wheelSlotTypeSubtitle(slot: WheelSlotItem): String = when (slot.type) {
    WheelSlotType.BUILTIN -> stringResource(R.string.editor_wheel_builtin)
    WheelSlotType.APP -> stringResource(R.string.editor_wheel_app)
    WheelSlotType.SHORTCUT -> stringResource(if (slot.isShellShortcut) R.string.editor_shortcut_shell else R.string.editor_wheel_shortcut)
    WheelSlotType.ENGINE -> stringResource(R.string.editor_wheel_engine_type)
}

@Composable
private fun WheelCandidate(
    candidate: WheelSlotItem,
    existingKeys: Set<String>,
    addActionDescription: String,
    onPickSlot: (WheelSlotItem, String) -> Unit,
    subtitle: String? = null,
    displayName: String = candidate.label,
    selectedLabelRes: Int = R.string.editor_wheel_selected,
    pickLabelRes: Int = R.string.editor_wheel_pick,
    leading: @Composable () -> Unit,
) {
    val added = candidate.semanticKey() in existingKeys
    SheetSelectableRowCard(
        title = candidate.label,
        subtitle = subtitle,
        onClick = if (added) null else { { onPickSlot(candidate, displayName) } },
        modifier = if (added) Modifier.semantics(mergeDescendants = true) { disabled() } else Modifier,
        leading = leading,
        trailing = {
            Text(
                text = stringResource(if (added) selectedLabelRes else pickLabelRes),
                style = MiuixTheme.textStyles.body2,
                color = if (added) MiuixTheme.colorScheme.onSurfaceVariantSummary else MiuixTheme.colorScheme.primary,
                modifier = if (added) Modifier else Modifier.semantics { contentDescription = addActionDescription },
            )
        },
    )
}

/** Every source contributes lazy rows to the same scrolling surface as the current slots. */
internal fun LazyListScope.wheelSlotPickerItems(
    keyPrefix: String,
    backdrop: Backdrop?,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    appFilterState: TextFieldState,
    shortcutFilterState: TextFieldState,
    engines: List<SearchEngine>,
    filteredApps: List<InstalledApp>,
    filteredShortcuts: List<AppShortcutItem>,
    existingKeys: Set<String>,
    addActionDescription: String,
    onPickSlot: (WheelSlotItem, String) -> Unit,
    selectedLabelRes: Int = R.string.editor_wheel_selected,
    pickLabelRes: Int = R.string.editor_wheel_pick,
) {
    item(key = "${keyPrefix}_tabs", contentType = "picker_tabs") {
        val focus = LocalFocusManager.current
        SheetGlassTabRow(
            tabs = listOf(
                stringResource(R.string.editor_wheel_builtin), stringResource(R.string.editor_wheel_engine),
                stringResource(R.string.editor_wheel_app), stringResource(R.string.editor_wheel_shortcut),
            ),
            selectedIndex = selectedTab,
            onSelect = {
                focus.clearFocus()
                onSelectTab(it)
            },
            backdrop = backdrop,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    when (selectedTab) {
        0 -> items(
            items = EdgeTriggerAction.entries.filter { it != EdgeTriggerAction.NONE },
            key = { "${keyPrefix}_builtin_${it.name}" },
            contentType = { "picker_row" },
        ) { action ->
            val candidate = remember(action) {
                WheelSlotItem(id = "", label = action.label.trim(), type = WheelSlotType.BUILTIN, action = action)
            }
            WheelCandidate(
                candidate, existingKeys, addActionDescription, onPickSlot,
                selectedLabelRes = selectedLabelRes, pickLabelRes = pickLabelRes,
            ) {
                BuiltinActionIconView(action = action, size = 40.dp)
            }
        }
        1 -> {
            if (engines.isEmpty()) {
                item(key = "${keyPrefix}_engine_empty", contentType = "empty") {
                    EditorNote(stringResource(R.string.editor_wheel_no_engines))
                }
            }
            items(engines, key = { "${keyPrefix}_engine_${it.id}" }, contentType = { "picker_row" }) { engine ->
                val candidate = remember(engine) {
                    val template = engine.urlTemplate.trim()
                    val app = template.startsWith("app://", ignoreCase = true)
                    WheelSlotItem(
                        id = "",
                        label = engine.name.trim(),
                        type = if (app) WheelSlotType.APP else WheelSlotType.ENGINE,
                        packageName = if (app) template.substringAfter("://").trim() else "",
                        uri = if (app) "" else template,
                        customIconPath = engine.customIconPath,
                    )
                }
                WheelCandidate(
                    candidate, existingKeys, addActionDescription, onPickSlot,
                    displayName = if (candidate.type == WheelSlotType.APP) engine.name
                    else stringResource(R.string.editor_wheel_engine_added, engine.name),
                    selectedLabelRes = selectedLabelRes, pickLabelRes = pickLabelRes,
                ) {
                    AppIconView(
                        packageName = candidate.packageName,
                        fallbackLetter = engine.shortLabel.ifBlank { engine.name },
                        customIconPath = engine.customIconPath,
                        size = 40.dp,
                    )
                }
            }
        }
        2 -> {
            item(key = "${keyPrefix}_app_search", contentType = "picker_search") {
                SheetFilterField(appFilterState, stringResource(R.string.editor_app_filter))
            }
            if (filteredApps.isEmpty()) {
                item(key = "${keyPrefix}_app_empty", contentType = "empty") {
                    EditorNote(stringResource(R.string.editor_app_empty))
                }
            }
            items(filteredApps, key = { "${keyPrefix}_app_${it.packageName}" }, contentType = { "picker_row" }) { app ->
                val candidate = remember(app.packageName, app.label) {
                    WheelSlotItem(id = "", label = app.label.trim(), type = WheelSlotType.APP, packageName = app.packageName)
                }
                WheelCandidate(
                    candidate, existingKeys, addActionDescription, onPickSlot,
                    subtitle = app.packageName,
                    selectedLabelRes = selectedLabelRes, pickLabelRes = pickLabelRes,
                ) {
                    AppIconView(app.packageName, app.label, size = 40.dp)
                }
            }
        }
        else -> {
            item(key = "${keyPrefix}_shortcut_search", contentType = "picker_search") {
                SheetFilterField(shortcutFilterState, stringResource(R.string.editor_wheel_shortcut_filter))
            }
            if (filteredShortcuts.isEmpty()) {
                item(key = "${keyPrefix}_shortcut_empty", contentType = "empty") {
                    EditorNote(stringResource(R.string.editor_wheel_no_shortcuts))
                }
            }
            items(filteredShortcuts, key = { "${keyPrefix}_shortcut_${it.id}" }, contentType = { "picker_row" }) { shortcut ->
                val candidate = remember(shortcut) { shortcut.toWheelSlot() }
                WheelCandidate(
                    candidate, existingKeys, addActionDescription, onPickSlot,
                    subtitle = if (shortcut.isShellShortcut) {
                        stringResource(R.string.editor_wheel_shortcut_type, shortcut.category)
                    } else shortcut.category,
                    selectedLabelRes = selectedLabelRes, pickLabelRes = pickLabelRes,
                ) {
                    ShortcutIconView(shortcut = shortcut, size = 40.dp)
                }
            }
        }
    }
}

@Composable
internal fun rememberFilteredAppsForWheelPicker(
    allApps: List<InstalledApp>,
    query: String,
): List<InstalledApp> = remember(allApps, query) {
    val q = query.trim()
    if (q.isEmpty()) allApps
    else allApps.filter { PinyinMatcher.score(q, it.label, it.fullPinyin, it.initials, it.packageName) > 0 }
}

@Composable
internal fun rememberFilteredShortcutsForWheelPicker(
    shortcuts: List<AppShortcutItem>,
    query: String,
): List<AppShortcutItem> {
    val q = query.trim()
    if (q.isEmpty()) return shortcuts
    val indexes = remember(shortcuts) {
        lazy { shortcuts.map { PinyinMatcher.buildIndex("${it.name} ${it.category}") } }
    }
    val filtered by produceState(emptyList<AppShortcutItem>(), shortcuts, q) {
        value = withContext(Dispatchers.Default) {
            shortcuts.filterIndexed { index, shortcut ->
                val py = indexes.value[index]
                val extra = if (shortcut.isShellShortcut) {
                    "${shortcut.category} shell 命令 ${shortcut.shellCommand}"
                } else {
                    "${shortcut.category} ${shortcut.packageName} ${shortcut.uri}"
                }
                PinyinMatcher.score(q, shortcut.name, py.fullPinyin, py.initials, extra) > 0
            }
        }
    }
    return filtered
}

@Composable
internal fun WheelChildEditorContent(
    parent: WheelSlotItem,
    listState: LazyListState,
    backdrop: Backdrop?,
    appFilterState: TextFieldState,
    shortcutFilterState: TextFieldState,
    isReorderingChildren: Boolean,
    onToggleReordering: () -> Unit,
    engines: List<SearchEngine>,
    allApps: List<InstalledApp>,
    shortcuts: List<AppShortcutItem>,
    onAddChild: (WheelSlotItem) -> Unit,
    onRemoveChild: (String) -> Unit,
    onCommitChildrenOrder: (List<WheelSlotItem>) -> Unit,
    onRequestPickChildIcon: (String) -> Unit,
    onShowNotice: (String) -> Unit,
) {
    var addTab by rememberSaveable(parent.id) { mutableIntStateOf(0) }
    LaunchedEffect(parent.children.size) {
        if (parent.children.size < 2 && isReorderingChildren) onToggleReordering()
    }
    WheelSlotList(
        parent = parent,
        slots = parent.children,
        listState = listState,
        backdrop = backdrop,
        appFilterState = appFilterState,
        shortcutFilterState = shortcutFilterState,
        addTab = addTab,
        onSelectTab = { addTab = it },
        sorting = isReorderingChildren,
        engines = engines,
        allApps = allApps,
        shortcuts = shortcuts,
        onAdd = onAddChild,
        onRemove = { onRemoveChild(it.id) },
        onCommitOrder = onCommitChildrenOrder,
        onRequestIcon = { onRequestPickChildIcon(it.id) },
        onShowNotice = onShowNotice,
    )
}

@Composable
internal fun WheelSlotList(
    parent: WheelSlotItem?,
    slots: List<WheelSlotItem>,
    listState: LazyListState,
    backdrop: Backdrop?,
    appFilterState: TextFieldState,
    shortcutFilterState: TextFieldState,
    addTab: Int,
    onSelectTab: (Int) -> Unit,
    sorting: Boolean,
    engines: List<SearchEngine>,
    allApps: List<InstalledApp>,
    shortcuts: List<AppShortcutItem>,
    onEditChildren: ((WheelSlotItem) -> Unit)? = null,
    onReset: (() -> Unit)? = null,
    onAdd: (WheelSlotItem) -> Unit,
    onRemove: (WheelSlotItem) -> Unit,
    onCommitOrder: (List<WheelSlotItem>) -> Unit,
    onRequestIcon: (WheelSlotItem) -> Unit,
    onShowNotice: (String) -> Unit,
) {
    val context = LocalContext.current
    val limit = if (parent == null) WheelSlotItem.MAX_WHEEL_SLOTS else WheelSlotItem.MAX_WHEEL_CHILDREN
    val full = slots.size >= limit
    val existing = remember(parent, slots) {
        buildSet {
            if (parent != null) add(parent.semanticKey())
            slots.forEach { add(it.semanticKey()) }
        }
    }
    val apps = if (!sorting && !full && addTab == 2) {
        rememberFilteredAppsForWheelPicker(allApps, appFilterState.text.toString())
    } else emptyList()
    val matches = if (!sorting && !full && addTab == 3) {
        rememberFilteredShortcutsForWheelPicker(shortcuts, shortcutFilterState.text.toString())
    } else emptyList()
    val addLabel = stringResource(if (parent == null) R.string.editor_wheel_add else R.string.editor_wheel_add_child)
    val sortListState = rememberLazyListState()
    LazyColumn(
        state = if (sorting) sortListState else listState,
        modifier = Modifier.fillMaxWidth().overScrollVertical(),
        overscrollEffect = null,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        if (sorting) {
            // The drag handle consumes its own gesture. The rest of a row remains scrollable.
            item(key = "reorder", contentType = "reorder") {
                SmoothReorderColumn(
                    items = slots,
                    itemKey = { it.id },
                    onReorderCommit = onCommitOrder,
                    itemSpacing = 8.dp,
                    highlightDraggingBg = false,
                    modifier = Modifier.fillMaxWidth(),
                ) { slot, _, dragHandle ->
                    SheetSelectableRowCard(
                        title = slot.label,
                        subtitle = wheelSlotTypeSubtitle(slot),
                        leading = { WheelSlotIconView(slot = slot, size = 40.dp) },
                        trailing = dragHandle,
                    )
                }
            }
            return@LazyColumn
        }
        item(key = "instructions", contentType = "instructions") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (parent == null) {
                    Column(Modifier.weight(1f)) {
                        EditorNote(stringResource(R.string.editor_wheel_hint, WheelSlotItem.MIN_CHILDREN_FOR_SUBMENU))
                    }
                    if (onReset != null) SheetTextAction(stringResource(R.string.editor_reset), onReset)
                } else {
                    WheelSlotIconView(slot = parent, size = 40.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(text = parent.label, style = MiuixTheme.textStyles.body1, fontWeight = FontWeight.Medium)
                        Text(
                            text = if (parent.hasSubmenu) stringResource(R.string.editor_wheel_children_ready)
                            else stringResource(R.string.editor_wheel_children_needed, WheelSlotItem.MIN_CHILDREN_FOR_SUBMENU),
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
            }
        }
        items(slots, key = { "current_${it.id}" }, contentType = { "current" }) { slot ->
            val type = wheelSlotTypeSubtitle(slot)
            SheetRowWithActions(
                title = slot.label,
                subtitle = if (slot.children.isEmpty()) type else stringResource(R.string.editor_wheel_slot_children, type, slot.children.size),
                onClick = onEditChildren?.let { open -> { open(slot) } },
                leading = { WheelSlotIconView(slot = slot, size = 40.dp) },
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    SheetTextAction(stringResource(R.string.editor_change_icon), { onRequestIcon(slot) })
                    IconButton(onClick = { onRemove(slot) }) {
                        EvoSymbolIcon(
                            symbol = MiuixIcons.Symbol.Delete,
                            contentDescription = stringResource(if (parent == null) R.string.editor_wheel_remove_slot else R.string.editor_wheel_remove_child),
                            tint = MiuixTheme.colorScheme.error,
                            size = EvoIcons.SizeRow,
                        )
                    }
                }
            }
        }
        item(key = "add_header", contentType = "header") {
            SmallTitle(
                text = if (full) {
                    stringResource(if (parent == null) R.string.editor_wheel_full else R.string.editor_wheel_children_full, limit)
                } else addLabel,
                insideMargin = PaddingValues(start = 4.dp, top = 12.dp, end = 4.dp, bottom = 4.dp),
            )
        }
        if (!full) {
            wheelSlotPickerItems(
                keyPrefix = parent?.let { "child_${it.id}" } ?: "wheel",
                backdrop = backdrop,
                selectedTab = addTab,
                onSelectTab = onSelectTab,
                appFilterState = appFilterState,
                shortcutFilterState = shortcutFilterState,
                engines = engines,
                filteredApps = apps,
                filteredShortcuts = matches,
                existingKeys = existing,
                addActionDescription = addLabel,
                onPickSlot = { slot, displayName ->
                    onAdd(slot)
                    onShowNotice(context.getString(if (parent == null) R.string.editor_wheel_added else R.string.editor_wheel_child_added, displayName))
                },
            )
        }
    }
}
