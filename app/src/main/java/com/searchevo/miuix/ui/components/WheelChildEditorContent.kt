package com.searchevo.miuix.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset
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
import com.searchevo.miuix.data.toWheelSlot
import top.yukonga.miuix.kmp.anim.folmeSpring
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassMotion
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

/**
 * Shared 4-source wheel item picker (Builtin / Engine / App / Shortcut) used by both Level-1 and Level-2 editors.
 */
@Composable
internal fun WheelSlotPickerContent(
    backdrop: Backdrop?,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    appFilterState: TextFieldState,
    engines: List<SearchEngine>,
    allApps: List<InstalledApp>,
    shortcuts: List<AppShortcutItem>,
    addActionDescription: String,
    onPickSlot: (WheelSlotItem, String) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SheetGlassTabRow(
            tabs = listOf("内置功能", "搜索引擎", "应用", "捷径"),
            selectedIndex = selectedTab,
            onSelect = onSelectTab,
            backdrop = backdrop,
            modifier = Modifier.fillMaxWidth(),
        )

        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                val forward = targetState >= initialState
                val slideSpec = folmeSpring<IntOffset>(damping = 0.92f, response = 0.31f)
                (slideInHorizontally(animationSpec = slideSpec) { if (forward) it / 10 else -it / 10 } + fadeIn(GlassMotion.fadeIn())) togetherWith
                    (slideOutHorizontally(animationSpec = slideSpec) { if (forward) -it / 10 else it / 10 } + fadeOut(GlassMotion.fadeOut()))
            },
            label = "wheelAddTab",
        ) { tab ->
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (tab) {
                    0 -> {
                        val builtins = EdgeTriggerAction.entries.filter { it != EdgeTriggerAction.NONE }
                        builtins.forEach { action ->
                            SheetSelectableRowCard(
                                title = action.label,
                                onClick = {
                                    onPickSlot(
                                        WheelSlotItem(
                                            id = "",
                                            label = action.label.trim(),
                                            type = WheelSlotType.BUILTIN,
                                            action = action,
                                        ),
                                        action.label,
                                    )
                                },
                                leading = { BuiltinActionIconView(action = action, size = 32.dp) },
                                trailing = {
                                    EvoSymbolIcon(
                                        symbol = MiuixIcons.Symbol.Add,
                                        contentDescription = addActionDescription,
                                        tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                        size = EvoIcons.SizeRow,
                                    )
                                },
                            )
                        }
                    }

                    1 -> {
                        engines.forEach { eng ->
                            SheetSelectableRowCard(
                                title = eng.name,
                                onClick = {
                                    val tpl = eng.urlTemplate.trim()
                                    val isAppEngine = tpl.startsWith("app://", ignoreCase = true)
                                    onPickSlot(
                                        WheelSlotItem(
                                            id = "",
                                            label = eng.name.trim(),
                                            type = if (isAppEngine) WheelSlotType.APP else WheelSlotType.ENGINE,
                                            packageName = if (isAppEngine) tpl.removePrefix("app://").trim() else "",
                                            uri = if (isAppEngine) "" else tpl,
                                            customIconPath = eng.customIconPath,
                                        ),
                                        "${eng.name}（自动搜索剪贴板）",
                                    )
                                },
                                leading = {
                                    AppIconView(
                                        packageName = "",
                                        fallbackLetter = eng.shortLabel.ifBlank { eng.name },
                                        customIconPath = eng.customIconPath,
                                        size = 34.dp,
                                    )
                                },
                                trailing = {
                                    EvoSymbolIcon(
                                        symbol = MiuixIcons.Symbol.Add,
                                        contentDescription = addActionDescription,
                                        tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                        size = EvoIcons.SizeRow,
                                    )
                                },
                            )
                        }
                    }

                    2 -> {
                        GlassTextField(
                            state = appFilterState,
                            label = "搜索应用加入…",
                            useLabelAsPlaceholder = true,
                            lineLimits = TextFieldLineLimits.SingleLine,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        val appFilter = appFilterState.text.toString()
                        val matched = allApps.filter {
                            val q = appFilter.trim()
                            q.isEmpty() || PinyinMatcher.score(q, it.label, it.fullPinyin, it.initials, it.packageName) > 0
                        }.take(40)
                        matched.forEach { app ->
                            SheetSelectableRowCard(
                                title = app.label,
                                onClick = {
                                    onPickSlot(
                                        WheelSlotItem(
                                            id = "",
                                            label = app.label.trim(),
                                            type = WheelSlotType.APP,
                                            packageName = app.packageName,
                                        ),
                                        app.label,
                                    )
                                },
                                leading = { AppIconView(app.packageName, app.label, size = 34.dp) },
                                trailing = {
                                    EvoSymbolIcon(
                                        symbol = MiuixIcons.Symbol.Add,
                                        contentDescription = addActionDescription,
                                        tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                        size = EvoIcons.SizeRow,
                                    )
                                },
                            )
                        }
                    }

                    else -> {
                        shortcuts.forEach { sc ->
                            SheetSelectableRowCard(
                                title = sc.name,
                                subtitle = if (sc.isShellShortcut) "${sc.category} · Shell 命令" else sc.category,
                                onClick = {
                                    onPickSlot(sc.toWheelSlot(), sc.name)
                                },
                                leading = {
                                    ShortcutIconView(
                                        shortcut = sc,
                                        size = 34.dp,
                                    )
                                },
                                trailing = {
                                    EvoSymbolIcon(
                                        symbol = MiuixIcons.Symbol.Add,
                                        contentDescription = addActionDescription,
                                        tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                        size = EvoIcons.SizeRow,
                                    )
                                },
                            )
                        }
                    }
                }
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
    var isReorderingChildren by remember(parent.id) { mutableStateOf(false) }
    val children = parent.children

    LaunchedEffect(children.size) {
        if (children.size <= 1) isReorderingChildren = false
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
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 18.dp),
    ) {
        item(key = "child_current_header") {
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
                        onToggle = { isReorderingChildren = !isReorderingChildren },
                    )
                }
            }
        }

        if (children.isEmpty()) {
            item(key = "child_empty") {
                Text(
                    text = "暂无子项，可从下方选择内置功能、搜索引擎、应用或捷径添加",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                )
            }
        } else {
            item(key = "child_current_list") {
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

        item(key = "child_add_header") {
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
            item(key = "child_add_picker") {
                WheelSlotPickerContent(
                    backdrop = backdrop,
                    selectedTab = addTab,
                    onSelectTab = { addTab = it },
                    appFilterState = appFilterState,
                    engines = engines,
                    allApps = allApps,
                    shortcuts = shortcuts,
                    addActionDescription = "添加子项",
                    onPickSlot = { slot, displayName ->
                        onAddChild(slot)
                        onShowNotice("已添加子项：$displayName")
                    },
                )
            }
        }
    }
}
