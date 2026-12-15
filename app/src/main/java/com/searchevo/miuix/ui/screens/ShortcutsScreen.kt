package com.searchevo.miuix.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.searchevo.miuix.SearchEvoApp
import com.searchevo.miuix.data.AppShortcutItem
import com.searchevo.miuix.data.PinyinMatcher
import com.searchevo.miuix.data.SearchEngine
import com.searchevo.miuix.data.UserSettings
import com.searchevo.miuix.data.hasSubmenu
import com.searchevo.miuix.data.isShellShortcut
import com.searchevo.miuix.data.sortShortcutsByPriority
import com.searchevo.miuix.data.sortedEngines
import com.searchevo.miuix.ui.components.AppIconView
import com.searchevo.miuix.ui.components.EvoIcons
import com.searchevo.miuix.ui.components.EvoSymbolIcon
import com.searchevo.miuix.ui.components.GroupedCardItemContainer
import com.searchevo.miuix.ui.components.PinActionButton
import com.searchevo.miuix.ui.components.ReorderModeTogglePill
import com.searchevo.miuix.ui.components.ShortcutIconView
import com.searchevo.miuix.ui.components.SmoothReorderColumn
import com.searchevo.miuix.ui.components.WheelSlotIconView
import top.yukonga.miuix.kmp.anim.folmeSpring
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.glass.GlassMotion
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.Clear
import top.yukonga.miuix.kmp.icon.symbol.CollapseList
import top.yukonga.miuix.kmp.icon.symbol.Edit
import top.yukonga.miuix.kmp.icon.symbol.ExpandList
import top.yukonga.miuix.kmp.icon.symbol.FreezePanes
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.icon.symbol.Reset
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun ShortcutsScreen(
    settings: UserSettings,
    isScanningShortcuts: Boolean = false,
    topPadding: Dp,
    bottomPadding: Dp,
    scrollBehavior: ScrollBehavior,
    onOpenWheelEditor: () -> Unit,
    onAddEngine: () -> Unit,
    onEditEngine: (SearchEngine) -> Unit,
    onToggleEngine: (SearchEngine, Boolean) -> Unit,
    onTogglePinEngine: (String) -> Unit,
    onCommitEnginesOrder: (List<SearchEngine>) -> Unit,
    onAddEngineToWheel: (SearchEngine) -> Unit,
    onResetEngines: () -> Unit,
    onOpenShortcutCreator: () -> Unit,
    onEditShortcut: (AppShortcutItem) -> Unit,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onTogglePinShortcut: (String) -> Unit,
    onCommitPinnedShortcutsOrder: (List<String>) -> Unit,
    onAddShortcutToWheel: (AppShortcutItem) -> Unit,
    onRestoreShortcuts: () -> Unit,
    onScanLauncherShortcuts: () -> Unit,
) {
    val repo = remember { SearchEvoApp.instance.searchRepository }
    val pinyinCache = remember { HashMap<String, PinyinMatcher.PinyinIndex>() }

    val shortcutSearchState = rememberTextFieldState()
    val shortcutQuery = shortcutSearchState.text.toString()

    val sortedEngines = remember(settings.engines, settings.pinnedEngineIds, settings.engineUsageCounts) {
        settings.sortedEngines()
    }
    val pinnedEngineSet = remember(settings.pinnedEngineIds) { settings.pinnedEngineIds.toSet() }
    val enabledEngines = remember(sortedEngines) { sortedEngines.filter { it.enabled } }
    val enabledEngineCount = enabledEngines.size
    var enginesExpanded by rememberSaveable { mutableStateOf(false) }
    var isReorderingEngines by remember { mutableStateOf(false) }

    val availableShortcuts = remember(
        settings.shortcuts,
        settings.pinnedShortcutIds,
        settings.shortcutUsageCounts,
    ) {
        sortShortcutsByPriority(settings.shortcuts, settings.pinnedShortcutIds, settings.shortcutUsageCounts)
    }
    val pinnedShortcutSet = remember(settings.pinnedShortcutIds) { settings.pinnedShortcutIds.toSet() }
    val pinnedShortcuts = remember(availableShortcuts, pinnedShortcutSet) {
        availableShortcuts.filter { it.id in pinnedShortcutSet }
    }
    var isReorderingPinnedShortcuts by remember { mutableStateOf(false) }

    LaunchedEffect(enginesExpanded, sortedEngines.size) {
        if (!enginesExpanded || sortedEngines.size <= 1) isReorderingEngines = false
    }
    LaunchedEffect(pinnedShortcuts.size) {
        if (pinnedShortcuts.size <= 1) isReorderingPinnedShortcuts = false
    }
    val unpinnedShortcuts = remember(availableShortcuts, pinnedShortcutSet) {
        availableShortcuts.filterNot { it.id in pinnedShortcutSet }
    }

    val filteredShortcuts = remember(availableShortcuts, shortcutQuery, pinnedShortcutSet) {
        val q = shortcutQuery.trim()
        if (q.isEmpty()) {
            availableShortcuts
        } else {
            val pinOrder = settings.pinnedShortcutIds.withIndex().associate { it.value to it.index }
            availableShortcuts.mapNotNull { sc ->
                val py = pinyinCache.getOrPut("${sc.name}|${sc.category}") {
                    PinyinMatcher.buildIndex("${sc.name} ${sc.category}")
                }
                val extra = if (sc.isShellShortcut) {
                    "${sc.category} shell 命令 ${sc.shellCommand}"
                } else {
                    "${sc.category} ${sc.packageName} ${sc.uri}"
                }
                val score = PinyinMatcher.score(q, sc.name, py.fullPinyin, py.initials, extra)
                if (score > 0) {
                    val freq = (settings.shortcutUsageCounts[sc.id] ?: 0).coerceAtMost(30) * 120
                    sc to (score + freq)
                } else null
            }.sortedWith(
                compareByDescending<Pair<AppShortcutItem, Int>> { it.first.id in pinOrder }
                    .thenBy { pinOrder[it.first.id] ?: Int.MAX_VALUE }
                    .thenByDescending { it.second }
            ).map { it.first }
        }
    }

    val cardModifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp)
        .padding(bottom = 12.dp)

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp)
                .scrollEndHaptic()
                .overScrollVertical(onOffsetChanged = { scrollBehavior.state.overscrollOffset = it })
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(
                top = topPadding + 4.dp,
                bottom = bottomPadding + 16.dp,
            ),
        ) {
            // === 1. COMPACT PIE WHEEL PREVIEW (PINNED AT TOP OF SHORTCUTS TAB) ===
            item(key = "wheel_banner", contentType = "section_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    SmallTitle(text = "扇形轮盘 (${settings.wheelSlots.size}/8)")
                    IconButton(
                        onClick = onOpenWheelEditor,
                        modifier = Modifier.padding(end = 12.dp),
                    ) {
                        EvoSymbolIcon(
                            symbol = MiuixIcons.Symbol.Edit,
                            contentDescription = "编辑轮盘",
                            tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                            size = EvoIcons.SizeRow,
                        )
                    }
                }
            }

            item(key = "wheel_card", contentType = "wheel_preview") {
                Card(modifier = cardModifier) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(settings.wheelSlots, key = { it.id }) { slot ->
                            Box(
                                modifier = Modifier
                                    .width(56.dp)
                                    .squircleClip(14.dp)
                                    .squircleBackground(MiuixTheme.colorScheme.surfaceContainerHigh, 14.dp)
                                    .clickable(onClick = onOpenWheelEditor),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    WheelSlotIconView(
                                        slot = slot,
                                        size = 30.dp,
                                    )
                                    Spacer(Modifier.height(5.dp))
                                    Text(
                                        text = slot.label,
                                        style = MiuixTheme.textStyles.footnote2,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (slot.hasSubmenu) {
                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(top = 5.dp, end = 5.dp),
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(4.dp)
                                                .clip(CircleShape)
                                                .background(MiuixTheme.colorScheme.primary),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(3.5.dp)
                                                .clip(CircleShape)
                                                .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.72f)),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // === 2. SEARCH ENGINES (SINGLE HEADER TOGGLE + EXPLICIT SORT MODE) ===
            item(key = "engines_header", contentType = "section_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    SmallTitle(text = "搜索引擎 ($enabledEngineCount/${sortedEngines.size})")
                    Row(
                        modifier = Modifier.padding(end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        if (enginesExpanded && sortedEngines.size > 1) {
                            ReorderModeTogglePill(
                                isReordering = isReorderingEngines,
                                onToggle = { isReorderingEngines = !isReorderingEngines },
                            )
                        }
                        if (!isReorderingEngines) {
                            IconButton(onClick = onResetEngines) {
                                EvoSymbolIcon(
                                    symbol = MiuixIcons.Symbol.Reset,
                                    contentDescription = "重置引擎",
                                    tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                    size = EvoIcons.SizeRow,
                                )
                            }
                            IconButton(onClick = onAddEngine) {
                                EvoSymbolIcon(
                                    symbol = MiuixIcons.Symbol.Add,
                                    contentDescription = "添加引擎",
                                    tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                    size = EvoIcons.SizeRow,
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                if (enginesExpanded) isReorderingEngines = false
                                enginesExpanded = !enginesExpanded
                            },
                        ) {
                            EvoSymbolIcon(
                                symbol = if (enginesExpanded) MiuixIcons.Symbol.CollapseList else MiuixIcons.Symbol.ExpandList,
                                contentDescription = if (enginesExpanded) "收起引擎列表" else "展开引擎列表",
                                tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                size = EvoIcons.SizeRow,
                            )
                        }
                    }
                }
            }

            item(key = "engines_card", contentType = "card") {
                Card(modifier = cardModifier) {
                    AnimatedContent(
                        targetState = enginesExpanded,
                        transitionSpec = {
                            (fadeIn(GlassMotion.fadeIn()) togetherWith fadeOut(GlassMotion.fadeOut()))
                                .using(
                                    SizeTransform(
                                        clip = true,
                                        sizeAnimationSpec = { _, _ -> folmeSpring(0.92f, 0.28f) },
                                    ),
                                )
                        },
                        label = "enginesCardContent",
                    ) { expanded ->
                        if (!expanded) {
                            if (enabledEngines.isEmpty()) {
                                Text(
                                    text = "当前未启用搜索引擎，点击右上角展开开启",
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                )
                            } else {
                                LazyRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    items(enabledEngines, key = { it.id }) { engine ->
                                        Column(
                                            modifier = Modifier
                                                .width(56.dp)
                                                .squircleClip(14.dp)
                                                .squircleBackground(MiuixTheme.colorScheme.surfaceContainerHigh, 14.dp)
                                                .clickable { onEditEngine(engine) }
                                                .padding(vertical = 8.dp, horizontal = 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            AppIconView(
                                                packageName = "",
                                                fallbackLetter = engine.shortLabel.ifBlank { engine.name },
                                                customIconPath = engine.customIconPath,
                                                size = 30.dp,
                                            )
                                            Spacer(Modifier.height(5.dp))
                                            Text(
                                                text = engine.name,
                                                style = MiuixTheme.textStyles.footnote2,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            SmoothReorderColumn(
                                items = sortedEngines,
                                itemKey = { it.id },
                                reorderEnabled = isReorderingEngines,
                                onReorderCommit = onCommitEnginesOrder,
                                modifier = Modifier.padding(vertical = 4.dp),
                            ) { engine, _, dragHandle ->
                                val isPinned = engine.id in pinnedEngineSet
                                val usageCount = settings.engineUsageCounts[engine.id] ?: 0
                                val subtitleText = remember(engine.tag, engine.urlTemplate, isPinned, usageCount) {
                                    val target = formatCompactTarget(engine.urlTemplate)
                                    buildString {
                                        if (isPinned) append("已置顶 · ")
                                        else if (usageCount > 0) append("常用 $usageCount 次 · ")
                                        if (engine.tag.isNotBlank()) append("-${engine.tag} · ")
                                        append(target)
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = !isReorderingEngines) { onEditEngine(engine) }
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AppIconView(
                                        packageName = "",
                                        fallbackLetter = engine.shortLabel.ifBlank { engine.name },
                                        customIconPath = engine.customIconPath,
                                        size = 36.dp,
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = engine.name,
                                            style = MiuixTheme.textStyles.body1,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = subtitleText,
                                            style = MiuixTheme.textStyles.footnote2,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Spacer(Modifier.width(4.dp))
                                    if (isReorderingEngines) {
                                        dragHandle()
                                    } else {
                                        PinActionButton(
                                            isPinned = isPinned,
                                            onClick = { onTogglePinEngine(engine.id) },
                                        )
                                        IconButton(onClick = { onAddEngineToWheel(engine) }) {
                                            EvoSymbolIcon(
                                                symbol = MiuixIcons.Symbol.Add,
                                                contentDescription = "加入轮盘",
                                                tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                                size = EvoIcons.SizeRow,
                                            )
                                        }
                                        Spacer(Modifier.width(4.dp))
                                        Switch(
                                            checked = engine.enabled,
                                            onCheckedChange = { onToggleEngine(engine, it) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // === 3. APP SHORTCUTS (ALWAYS VISIBLE BELOW ENGINES) ===
            item(key = "shortcuts_header", contentType = "section_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    SmallTitle(text = "应用捷径 (${availableShortcuts.size})")
                    Row(
                        modifier = Modifier.padding(end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = onScanLauncherShortcuts,
                            enabled = !isScanningShortcuts,
                        ) {
                            EvoSymbolIcon(
                                symbol = MiuixIcons.Symbol.Refresh,
                                contentDescription = "扫描长按捷径",
                                tint = if (isScanningShortcuts) MiuixTheme.colorScheme.disabledOnSurface else MiuixTheme.colorScheme.onSurfaceVariantActions,
                                size = EvoIcons.SizeRow,
                            )
                        }
                        IconButton(onClick = onRestoreShortcuts) {
                            EvoSymbolIcon(
                                symbol = MiuixIcons.Symbol.Reset,
                                contentDescription = "恢复预置",
                                tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                size = EvoIcons.SizeRow,
                            )
                        }
                        IconButton(onClick = onOpenShortcutCreator) {
                            EvoSymbolIcon(
                                symbol = MiuixIcons.Symbol.Add,
                                contentDescription = "新增捷径",
                                tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                size = EvoIcons.SizeRow,
                            )
                        }
                    }
                }
            }

            item(key = "shortcuts_search_bar", contentType = "search_input") {
                TextField(
                    state = shortcutSearchState,
                    label = "搜索捷径",
                    useLabelAsPlaceholder = true,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    cornerRadius = 16.dp,
                    leadingIcon = {
                        EvoSymbolIcon(
                            symbol = MiuixIcons.Symbol.Search,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                            size = EvoIcons.SizeAction,
                            modifier = Modifier.padding(start = 12.dp, end = 4.dp),
                        )
                    },
                    trailingIcon = if (shortcutSearchState.text.isNotEmpty()) {
                        {
                            IconButton(
                                onClick = { shortcutSearchState.setTextAndPlaceCursorAtEnd("") },
                                modifier = Modifier.padding(end = 4.dp),
                            ) {
                                EvoSymbolIcon(
                                    symbol = MiuixIcons.Symbol.Clear,
                                    contentDescription = "清除",
                                    tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                    size = EvoIcons.SizeRow,
                                )
                            }
                        }
                    } else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp),
                )
            }

            if (shortcutQuery.isBlank()) {
                if (pinnedShortcuts.isNotEmpty()) {
                    item(key = "pinned_shortcuts_header", contentType = "section_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            SmallTitle(text = "已置顶 (${pinnedShortcuts.size})")
                            if (pinnedShortcuts.size > 1) {
                                ReorderModeTogglePill(
                                    isReordering = isReorderingPinnedShortcuts,
                                    onToggle = { isReorderingPinnedShortcuts = !isReorderingPinnedShortcuts },
                                    modifier = Modifier.padding(end = 16.dp),
                                )
                            }
                        }
                    }
                    item(key = "pinned_shortcuts_card", contentType = "card") {
                        Card(modifier = cardModifier) {
                            SmoothReorderColumn(
                                items = pinnedShortcuts,
                                itemKey = { it.id },
                                reorderEnabled = isReorderingPinnedShortcuts,
                                onReorderCommit = { reordered ->
                                    onCommitPinnedShortcutsOrder(reordered.map { it.id })
                                },
                                modifier = Modifier.padding(vertical = 4.dp),
                            ) { shortcut, _, dragHandle ->
                                ShortcutRowContent(
                                    shortcut = shortcut,
                                    isPinned = true,
                                    isFrozen = !shortcut.isShellShortcut && repo.isAppFrozenCached(shortcut.packageName),
                                    isAvailable = shortcut.isShellShortcut || repo.isPackageInstalledOrFrozen(shortcut.packageName),
                                    usageCount = settings.shortcutUsageCounts[shortcut.id] ?: 0,
                                    isReordering = isReorderingPinnedShortcuts,
                                    onLaunch = { onLaunchShortcut(shortcut) },
                                    onTogglePin = { onTogglePinShortcut(shortcut.id) },
                                    dragHandle = dragHandle,
                                    onAddToWheel = { onAddShortcutToWheel(shortcut) },
                                    onEdit = { onEditShortcut(shortcut) },
                                )
                            }
                        }
                    }
                }

                if (pinnedShortcuts.isEmpty() && unpinnedShortcuts.isEmpty()) {
                    item(key = "shortcuts_empty", contentType = "card") {
                        Card(modifier = cardModifier) {
                            Text(
                                text = "暂无可用应用捷径",
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                } else if (unpinnedShortcuts.isNotEmpty()) {
                    if (pinnedShortcuts.isNotEmpty()) {
                        item(key = "all_shortcuts_header", contentType = "section_header") {
                            SmallTitle(text = "全部捷径 (${unpinnedShortcuts.size})")
                        }
                    }
                    itemsIndexed(
                        items = unpinnedShortcuts,
                        key = { _, sc -> "sc_${sc.id}" },
                        contentType = { _, _ -> "shortcut_row" },
                    ) { index, shortcut ->
                        GroupedCardItemContainer(
                            index = index,
                            totalCount = unpinnedShortcuts.size,
                        ) {
                            ShortcutRowContent(
                                shortcut = shortcut,
                                isPinned = false,
                                isFrozen = !shortcut.isShellShortcut && repo.isAppFrozenCached(shortcut.packageName),
                                isAvailable = shortcut.isShellShortcut || repo.isPackageInstalledOrFrozen(shortcut.packageName),
                                usageCount = settings.shortcutUsageCounts[shortcut.id] ?: 0,
                                onLaunch = { onLaunchShortcut(shortcut) },
                                onTogglePin = { onTogglePinShortcut(shortcut.id) },
                                dragHandle = null,
                                onAddToWheel = { onAddShortcutToWheel(shortcut) },
                                onEdit = { onEditShortcut(shortcut) },
                            )
                        }
                    }
                }
            } else {
                if (filteredShortcuts.isEmpty()) {
                    item(key = "shortcuts_search_empty", contentType = "card") {
                        Card(modifier = cardModifier) {
                            Text(
                                text = "暂无匹配捷径",
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                } else {
                    itemsIndexed(
                        items = filteredShortcuts,
                        key = { _, sc -> "sc_q_${sc.id}" },
                        contentType = { _, _ -> "shortcut_row" },
                    ) { index, shortcut ->
                        GroupedCardItemContainer(
                            index = index,
                            totalCount = filteredShortcuts.size,
                        ) {
                            ShortcutRowContent(
                                shortcut = shortcut,
                                isPinned = shortcut.id in pinnedShortcutSet,
                                isFrozen = !shortcut.isShellShortcut && repo.isAppFrozenCached(shortcut.packageName),
                                isAvailable = shortcut.isShellShortcut || repo.isPackageInstalledOrFrozen(shortcut.packageName),
                                usageCount = settings.shortcutUsageCounts[shortcut.id] ?: 0,
                                onLaunch = { onLaunchShortcut(shortcut) },
                                onTogglePin = { onTogglePinShortcut(shortcut.id) },
                                dragHandle = null,
                                onAddToWheel = { onAddShortcutToWheel(shortcut) },
                                onEdit = { onEditShortcut(shortcut) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShortcutRowContent(
    shortcut: AppShortcutItem,
    isPinned: Boolean,
    isFrozen: Boolean,
    isAvailable: Boolean,
    usageCount: Int,
    isReordering: Boolean = false,
    onLaunch: () -> Unit,
    onTogglePin: () -> Unit,
    dragHandle: (@Composable () -> Unit)?,
    onAddToWheel: () -> Unit,
    onEdit: () -> Unit,
) {
    val subtitleText = remember(shortcut.category, shortcut.type, isPinned, isFrozen, isAvailable, usageCount) {
        buildString {
            if (isPinned) append("已置顶 · ")
            append(shortcut.category)
            if (shortcut.isShellShortcut) append(" · Shell 命令")
            if (!isPinned && usageCount > 0) append(" · 常用 $usageCount 次")
            if (!isAvailable) append(" · 应用未安装")
            else if (isFrozen) append(" · 已冻结")
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isReordering, onClick = onLaunch)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            ShortcutIconView(
                shortcut = shortcut,
                size = 38.dp,
                modifier = if (isFrozen) Modifier.alpha(0.56f) else Modifier,
            )
            if (isFrozen) {
                Box(
                    modifier = Modifier
                        .size(15.dp)
                        .clip(CircleShape)
                        .background(Color(0xD91E293B)),
                    contentAlignment = Alignment.Center,
                ) {
                    EvoSymbolIcon(
                        symbol = MiuixIcons.Symbol.FreezePanes,
                        contentDescription = "已冻结",
                        tint = EvoIcons.FrozenBadgeTint,
                        size = EvoIcons.SizeMicro,
                        weight = EvoIcons.BadgeWeight,
                    )
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = shortcut.name,
                style = MiuixTheme.textStyles.body1,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitleText,
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(4.dp))
        if (isReordering && dragHandle != null) {
            dragHandle()
        } else {
            PinActionButton(isPinned = isPinned, onClick = onTogglePin)
            IconButton(onClick = onAddToWheel) {
                EvoSymbolIcon(
                    symbol = MiuixIcons.Symbol.Add,
                    contentDescription = "加入轮盘",
                    tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                    size = EvoIcons.SizeRow,
                )
            }
            IconButton(onClick = onEdit) {
                EvoSymbolIcon(
                    symbol = MiuixIcons.Symbol.Edit,
                    contentDescription = "编辑",
                    tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                    size = EvoIcons.SizeRow,
                )
            }
        }
    }
}

private fun formatCompactTarget(urlTemplate: String): String {
    val clean = urlTemplate.trim()
    if (clean.startsWith("app://")) return "应用直达 · ${clean.removePrefix("app://")}"
    if (clean.startsWith("intent:") || clean.startsWith("#Intent;")) return "应用内深度搜索"
    return runCatching {
        val uri = Uri.parse(clean.replace("{query}", "q").replace("%s", "q"))
        val scheme = uri.scheme.orEmpty()
        val host = uri.host.orEmpty().removePrefix("www.")
        when {
            scheme == "http" || scheme == "https" -> host.ifBlank { clean }
            scheme.isNotBlank() -> "$scheme:// 应用搜索"
            else -> clean
        }
    }.getOrDefault(clean)
}
