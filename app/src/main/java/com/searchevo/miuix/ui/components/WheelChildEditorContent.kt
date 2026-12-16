package com.searchevo.miuix.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal fun wheelSlotTypeSubtitle(slot: WheelSlotItem): String = when (slot.type) {
    WheelSlotType.BUILTIN -> slot.action.label
    WheelSlotType.APP -> "应用"
    WheelSlotType.SHORTCUT -> if (slot.isShellShortcut) "Shell 命令" else "捷径"
    WheelSlotType.ENGINE -> "搜索引擎（搜剪贴板）"
}

@Composable
private fun PickerTrailingIndicator(
    alreadyAdded: Boolean,
    addActionDescription: String,
) {
    if (alreadyAdded) {
        Text(
            text = "已添加",
            style = MiuixTheme.textStyles.footnote2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            fontWeight = FontWeight.Medium,
        )
    } else {
        EvoSymbolIcon(
            symbol = MiuixIcons.Symbol.Add,
            contentDescription = addActionDescription,
            tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
            size = EvoIcons.SizeRow,
        )
    }
}

/**
 * Virtualized LazyListScope items for the 4-source wheel picker (Builtin / Engine / App / Shortcut).
 * Emitting rows directly into LazyColumn avoids composing 100+ shortcut/app cards synchronously on tab switch.
 */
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
) {
    item(key = "${keyPrefix}_tabs", contentType = "picker_tabs") {
        SheetGlassTabRow(
            tabs = listOf("内置功能", "搜索引擎", "应用", "捷径"),
            selectedIndex = selectedTab,
            onSelect = onSelectTab,
            backdrop = backdrop,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    when (selectedTab) {
        0 -> {
            val builtins = EdgeTriggerAction.entries.filter { it != EdgeTriggerAction.NONE }
            items(
                items = builtins,
                key = { "${keyPrefix}_builtin_${it.name}" },
                contentType = { "picker_row" },
            ) { action ->
                val candidate = remember(action) {
                    WheelSlotItem(
                        id = "",
                        label = action.label.trim(),
                        type = WheelSlotType.BUILTIN,
                        action = action,
                    )
                }
                val alreadyAdded = candidate.semanticKey() in existingKeys
                SheetSelectableRowCard(
                    title = action.label,
                    onClick = if (alreadyAdded) null else {
                        { onPickSlot(candidate, action.label) }
                    },
                    leading = { BuiltinActionIconView(action = action, size = 32.dp) },
                    trailing = { PickerTrailingIndicator(alreadyAdded, addActionDescription) },
                )
            }
        }

        1 -> {
            items(
                items = engines,
                key = { "${keyPrefix}_engine_${it.id}" },
                contentType = { "picker_row" },
            ) { eng ->
                val candidate = remember(eng.id, eng.name, eng.urlTemplate, eng.customIconPath) {
                    val tpl = eng.urlTemplate.trim()
                    val isAppEngine = tpl.startsWith("app://", ignoreCase = true)
                    WheelSlotItem(
                        id = "",
                        label = eng.name.trim(),
                        type = if (isAppEngine) WheelSlotType.APP else WheelSlotType.ENGINE,
                        packageName = if (isAppEngine) tpl.removePrefix("app://").trim() else "",
                        uri = if (isAppEngine) "" else tpl,
                        customIconPath = eng.customIconPath,
                    )
                }
                val alreadyAdded = candidate.semanticKey() in existingKeys
                SheetSelectableRowCard(
                    title = eng.name,
                    onClick = if (alreadyAdded) null else {
                        { onPickSlot(candidate, "${eng.name}（自动搜索剪贴板）") }
                    },
                    leading = {
                        AppIconView(
                            packageName = "",
                            fallbackLetter = eng.shortLabel.ifBlank { eng.name },
                            customIconPath = eng.customIconPath,
                            size = 34.dp,
                        )
                    },
                    trailing = { PickerTrailingIndicator(alreadyAdded, addActionDescription) },
                )
            }
        }

        2 -> {
            item(key = "${keyPrefix}_app_search", contentType = "picker_search") {
                GlassTextField(
                    state = appFilterState,
                    label = "搜索应用（拼音/名称/包名）…",
                    useLabelAsPlaceholder = true,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (filteredApps.isEmpty()) {
                item(key = "${keyPrefix}_app_empty", contentType = "picker_empty") {
                    Text(
                        text = "暂无匹配应用",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                    )
                }
            } else {
                items(
                    items = filteredApps,
                    key = { "${keyPrefix}_app_${it.packageName}" },
                    contentType = { "picker_row" },
                ) { app ->
                    val candidate = remember(app.packageName, app.label) {
                        WheelSlotItem(
                            id = "",
                            label = app.label.trim(),
                            type = WheelSlotType.APP,
                            packageName = app.packageName,
                        )
                    }
                    val alreadyAdded = candidate.semanticKey() in existingKeys
                    SheetSelectableRowCard(
                        title = app.label,
                        onClick = if (alreadyAdded) null else {
                            { onPickSlot(candidate, app.label) }
                        },
                        leading = { AppIconView(app.packageName, app.label, size = 34.dp) },
                        trailing = { PickerTrailingIndicator(alreadyAdded, addActionDescription) },
                    )
                }
            }
        }

        else -> {
            item(key = "${keyPrefix}_sc_search", contentType = "picker_search") {
                GlassTextField(
                    state = shortcutFilterState,
                    label = "搜索捷径（名称/拼音/分组/命令）…",
                    useLabelAsPlaceholder = true,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (filteredShortcuts.isEmpty()) {
                item(key = "${keyPrefix}_sc_empty", contentType = "picker_empty") {
                    Text(
                        text = "暂无匹配捷径",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                    )
                }
            } else {
                items(
                    items = filteredShortcuts,
                    key = { "${keyPrefix}_sc_${it.id}" },
                    contentType = { "picker_row" },
                ) { sc ->
                    val candidate = remember(sc) { sc.toWheelSlot() }
                    val alreadyAdded = candidate.semanticKey() in existingKeys
                    SheetSelectableRowCard(
                        title = sc.name,
                        subtitle = if (sc.isShellShortcut) "${sc.category} · Shell 命令" else sc.category,
                        onClick = if (alreadyAdded) null else {
                            { onPickSlot(candidate, sc.name) }
                        },
                        leading = { ShortcutIconView(shortcut = sc, size = 34.dp) },
                        trailing = { PickerTrailingIndicator(alreadyAdded, addActionDescription) },
                    )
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
    val pinyinCache = remember { HashMap<String, PinyinMatcher.PinyinIndex>() }
    return remember(shortcuts, query) {
        val q = query.trim()
        if (q.isEmpty()) {
            shortcuts
        } else {
            shortcuts.filter { sc ->
                val py = pinyinCache.getOrPut("${sc.name}|${sc.category}") {
                    PinyinMatcher.buildIndex("${sc.name} ${sc.category}")
                }
                val extra = if (sc.isShellShortcut) {
                    "${sc.category} shell 命令 ${sc.shellCommand}"
                } else {
                    "${sc.category} ${sc.packageName} ${sc.uri}"
                }
                PinyinMatcher.score(q, sc.name, py.fullPinyin, py.initials, extra) > 0
            }
        }
    }
}

/**
 * In-sheet Level-2 submenu editor for a single parent wheel slot.
 */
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
    var addTab by remember(parent.id) { mutableIntStateOf(0) }
    val children = parent.children
    val existingKeys = remember(parent) {
        buildSet {
            add(parent.semanticKey())
            children.forEach { add(it.semanticKey()) }
        }
    }
    val filteredApps = rememberFilteredAppsForWheelPicker(allApps, appFilterState.text.toString())
    val filteredShortcuts = rememberFilteredShortcutsForWheelPicker(shortcuts, shortcutFilterState.text.toString())

    LaunchedEffect(children.size) {
        if (children.size <= 1 && isReorderingChildren) onToggleReordering()
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        WheelSlotIconView(slot = parent, size = 32.dp)
        Text(
            text = if (parent.hasSubmenu) {
                "按住「${parent.label}」展开后滑向子项松手执行"
            } else {
                "至少添加 2 项后，按住「${parent.label}」才会展开子项"
            },
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.weight(1f),
        )
    }

    LazyColumn(
        state = listState,
        userScrollEnabled = !isReorderingChildren,
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 18.dp),
    ) {
        item(key = "child_current_header", contentType = "section_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                SmallTitle(
                    text = "当前子项 (${children.size}/${WheelSlotItem.MAX_WHEEL_CHILDREN})",
                    insideMargin = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                )
                if (children.size > 1) {
                    ReorderModeTogglePill(
                        isReordering = isReorderingChildren,
                        onToggle = onToggleReordering,
                    )
                }
            }
        }

        if (children.isEmpty()) {
            item(key = "child_empty", contentType = "picker_empty") {
                Text(
                    text = "暂无子项，可从下方选择内置功能、搜索引擎、应用或捷径添加",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                )
            }
        } else {
            item(key = "child_current_list", contentType = "reorder_list") {
                SmoothReorderColumn(
                    items = children,
                    itemKey = { it.id },
                    reorderEnabled = isReorderingChildren,
                    onReorderCommit = onCommitChildrenOrder,
                    itemSpacing = 7.dp,
                    highlightDraggingBg = false,
                    modifier = Modifier.fillMaxWidth(),
                ) { child, _, dragHandle ->
                    SheetSelectableRowCard(
                        title = child.label,
                        subtitle = wheelSlotTypeSubtitle(child),
                        leading = { WheelSlotIconView(slot = child, size = 34.dp) },
                        trailing = {
                            if (isReorderingChildren) {
                                dragHandle()
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "换图标",
                                        style = MiuixTheme.textStyles.footnote2,
                                        color = MiuixTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .squircleClip(8.dp)
                                            .clickable { onRequestPickChildIcon(child.id) }
                                            .padding(horizontal = 6.dp, vertical = 4.dp),
                                    )
                                    IconButton(onClick = { onRemoveChild(child.id) }) {
                                        EvoSymbolIcon(
                                            symbol = MiuixIcons.Symbol.Delete,
                                            contentDescription = "移除子项",
                                            tint = MiuixTheme.colorScheme.error,
                                            size = EvoIcons.SizeRow,
                                        )
                                    }
                                }
                            }
                        },
                    )
                }
            }
        }

        item(key = "child_add_header", contentType = "section_header") {
            SmallTitle(
                text = if (children.size >= WheelSlotItem.MAX_WHEEL_CHILDREN) {
                    "子项已满（最多 ${WheelSlotItem.MAX_WHEEL_CHILDREN} 个，可先删除）"
                } else {
                    "点击添加到子项"
                },
                insideMargin = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
            )
        }

        if (children.size < WheelSlotItem.MAX_WHEEL_CHILDREN) {
            wheelSlotPickerItems(
                keyPrefix = "child_${parent.id}",
                backdrop = backdrop,
                selectedTab = addTab,
                onSelectTab = { addTab = it },
                appFilterState = appFilterState,
                shortcutFilterState = shortcutFilterState,
                engines = engines,
                filteredApps = filteredApps,
                filteredShortcuts = filteredShortcuts,
                existingKeys = existingKeys,
                addActionDescription = "添加子项",
                onPickSlot = { slot, displayName ->
                    onAddChild(slot)
                    onShowNotice("已添加子项：$displayName")
                },
            )
        }
    }
}
