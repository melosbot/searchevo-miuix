package com.searchevo.miuix.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.searchevo.miuix.R
import com.searchevo.miuix.SearchEvoApp
import com.searchevo.miuix.data.AppShortcutItem
import com.searchevo.miuix.data.InstalledApp
import com.searchevo.miuix.data.PinyinMatcher
import com.searchevo.miuix.data.SearchEngine
import com.searchevo.miuix.data.UserSettings
import com.searchevo.miuix.data.WheelSlotItem
import com.searchevo.miuix.data.hasSubmenu
import com.searchevo.miuix.data.isShellShortcut
import com.searchevo.miuix.data.sortShortcutsByPriority
import com.searchevo.miuix.data.sortedEngines
import com.searchevo.miuix.ui.components.AppIconView
import com.searchevo.miuix.ui.components.EvoIcons
import com.searchevo.miuix.ui.components.EvoSymbolIcon
import com.searchevo.miuix.ui.components.GroupedCardItemContainer
import com.searchevo.miuix.ui.components.ReorderModeButton
import com.searchevo.miuix.ui.components.ShortcutIconView
import com.searchevo.miuix.ui.components.SmoothReorderColumn
import com.searchevo.miuix.ui.components.WheelSlotIconView
import top.yukonga.miuix.kmp.anim.folmeSpring
import top.yukonga.miuix.kmp.basic.Badge
import top.yukonga.miuix.kmp.basic.BadgedBox
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDropdownPopup
import top.yukonga.miuix.kmp.glass.GlassMotion
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.Clear
import top.yukonga.miuix.kmp.icon.symbol.CollapseList
import top.yukonga.miuix.kmp.icon.symbol.Edit
import top.yukonga.miuix.kmp.icon.symbol.ExpandList
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.icon.symbol.Reset
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixPopupUtils.Companion.PopupLayout
import top.yukonga.miuix.kmp.utils.overScrollHorizontal
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun ShortcutsScreen(
    settings: UserSettings,
    apps: List<InstalledApp>,
    isScanningShortcuts: Boolean = false,
    topPadding: Dp,
    bottomPadding: Dp,
    scrollBehavior: ScrollBehavior,
    listState: LazyListState,
    backdrop: Backdrop?,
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
        apps,
    ) {
        val visible = settings.shortcuts.filter { sc ->
            sc.isShellShortcut || repo.isPackageInstalledOrFrozen(sc.packageName)
        }
        sortShortcutsByPriority(visible, settings.pinnedShortcutIds, settings.shortcutUsageCounts)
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

    val appNames = remember(apps) { apps.associate { it.packageName to it.label } }
    var expandedPackages by rememberSaveable { mutableStateOf(emptySet<String>()) }
    // Precompute group metadata outside LazyColumn to keep scroll frames allocation-free.
    val shortcutGroups = remember(unpinnedShortcuts, appNames) {
        unpinnedShortcuts.groupBy { shortcut ->
            if (shortcut.isShellShortcut || shortcut.packageName.isBlank()) "single:${shortcut.id}"
            else "app:${shortcut.packageName}"
        }.values.map { group ->
            val pkg = group.first().packageName
            val publisher = if (group.size > 1) group.publisherLabel(appNames) else null
            ShortcutGroupUi(pkg = pkg, publisher = publisher, items = group)
        }
    }
    val filteredShortcuts = remember(availableShortcuts, shortcutQuery, settings.pinnedShortcutIds, settings.shortcutUsageCounts, appNames) {
        val q = shortcutQuery.trim()
        if (q.isEmpty()) {
            availableShortcuts
        } else {
            val pinOrder = settings.pinnedShortcutIds.withIndex().associate { it.value to it.index }
            availableShortcuts.mapNotNull { sc ->
                val publisher = appNames[sc.packageName].orEmpty()
                val label = "${sc.name} ${sc.category} $publisher"
                val py = pinyinCache.getOrPut(label) { PinyinMatcher.buildIndex(label) }
                val extra = if (sc.isShellShortcut) {
                    "${sc.category} shell 命令 ${sc.shellCommand}"
                } else {
                    "${sc.category} $publisher ${sc.packageName} ${sc.uri}"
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

    // Hoist the single GlassDropdownPopup out of Lazy items so recycling never kills it and Back dismisses it.
    var activeItemMenu by remember { mutableStateOf<ShortcutItemMenuRequest?>(null) }
    var menuVisible by remember { mutableStateOf(false) }
    val menuMounted = remember { mutableStateOf(false) }
    BackHandler(enabled = menuVisible) { menuVisible = false }

    val openItemMenu: (ShortcutItemMenuRequest) -> Unit = { request ->
        activeItemMenu = request
        menuMounted.value = true
        menuVisible = true
    }

    val barState = scrollBehavior.state
    val onOverscroll: (Float) -> Unit = remember(barState) { { barState.overscrollOffset = it } }
    val cardModifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp)
        .padding(bottom = 12.dp)

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 780.dp)
                .fillMaxSize()
                .scrollEndHaptic()
                .overScrollVertical(onOffsetChanged = onOverscroll)
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            overscrollEffect = null,
            contentPadding = PaddingValues(
                top = topPadding,
                bottom = bottomPadding + 16.dp,
            ),
        ) {
            item(key = "wheel_banner", contentType = "section_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    ListTitle(stringResource(R.string.page_wheel_count, settings.wheelSlots.size, WheelSlotItem.MAX_WHEEL_SLOTS))
                    IconButton(
                        onClick = onOpenWheelEditor,
                        modifier = Modifier.padding(end = 12.dp),
                    ) {
                        EvoSymbolIcon(
                            symbol = MiuixIcons.Symbol.Edit,
                            contentDescription = stringResource(R.string.page_wheel_edit),
                            tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                            size = EvoIcons.SizeRow,
                        )
                    }
                }
            }

            item(key = "wheel_card", contentType = "wheel_preview") {
                Card(modifier = cardModifier) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth().overScrollHorizontal(),
                        overscrollEffect = null,
                        contentPadding = PaddingValues(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        items(settings.wheelSlots, key = { it.id }) { slot ->
                            PreviewItem(
                                label = slot.label,
                                onClickLabel = stringResource(R.string.page_wheel_edit),
                                onClick = onOpenWheelEditor,
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (slot.hasSubmenu) {
                                            val children = stringResource(R.string.page_wheel_children, slot.children.size)
                                            Badge(
                                                modifier = Modifier.clearAndSetSemantics { contentDescription = children },
                                                containerColor = MiuixTheme.colorScheme.primary,
                                                contentColor = MiuixTheme.colorScheme.onPrimary,
                                            ) { Text(slot.children.size.toString()) }
                                        }
                                    },
                                ) {
                                    WheelSlotIconView(slot = slot, size = 40.dp)
                                }
                            }
                        }
                    }
                }
            }

            item(key = "engines_header", contentType = "section_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    ListTitle(stringResource(R.string.page_engine_count, enabledEngineCount, sortedEngines.size))
                    Row(
                        modifier = Modifier.padding(end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        if (enginesExpanded && sortedEngines.size > 1) {
                            ReorderModeButton(
                                isReordering = isReorderingEngines,
                                onToggle = { isReorderingEngines = !isReorderingEngines },
                            )
                        }
                        if (!isReorderingEngines) {
                            IconButton(onClick = onResetEngines) {
                                EvoSymbolIcon(
                                    symbol = MiuixIcons.Symbol.Reset,
                                    contentDescription = stringResource(R.string.page_reset_engines),
                                    tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                    size = EvoIcons.SizeRow,
                                )
                            }
                            IconButton(onClick = onAddEngine) {
                                EvoSymbolIcon(
                                    symbol = MiuixIcons.Symbol.Add,
                                    contentDescription = stringResource(R.string.page_add_engine),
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
                                contentDescription = stringResource(if (enginesExpanded) R.string.page_engine_collapse else R.string.page_engine_expand),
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
                        if (!expanded || sortedEngines.isEmpty()) {
                            if (enabledEngines.isEmpty()) {
                                Text(
                                    text = stringResource(
                                        if (sortedEngines.isEmpty()) R.string.page_no_engines else R.string.page_no_active_engines,
                                    ),
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                )
                            } else {
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth().overScrollHorizontal(),
                                    overscrollEffect = null,
                                    contentPadding = PaddingValues(8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    items(enabledEngines, key = { it.id }) { engine ->
                                        PreviewItem(
                                            label = engine.name,
                                            onClickLabel = stringResource(R.string.editor_engine_edit),
                                            onClick = { onEditEngine(engine) },
                                        ) {
                                            EngineIcon(engine)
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
                                val target = remember(engine.urlTemplate) { formatCompactTarget(engine.urlTemplate) }
                                val subtitle = listOfNotNull(
                                    usageLabel(isPinned, usageCount),
                                    engine.tag.takeIf { it.isNotBlank() }?.let { "-$it" },
                                    target,
                                ).joinToString(" · ")
                                ManagedRow(
                                    name = engine.name,
                                    summary = subtitle,
                                    icon = { EngineIcon(engine) },
                                    onClick = { onEditEngine(engine) },
                                    onClickLabel = stringResource(R.string.editor_engine_edit),
                                    isReordering = isReorderingEngines,
                                    dragHandle = dragHandle,
                                ) {
                                    val switchLabel = stringResource(R.string.page_engine_enable, engine.name)
                                    Switch(
                                        checked = engine.enabled,
                                        onCheckedChange = { onToggleEngine(engine, it) },
                                        modifier = Modifier.align(Alignment.CenterVertically).semantics { contentDescription = switchLabel },
                                    )
                                    ItemActionsButton(
                                        name = engine.name,
                                        isPinned = isPinned,
                                        onTogglePin = { onTogglePinEngine(engine.id) },
                                        onAddToWheel = { onAddEngineToWheel(engine) },
                                        onOpenMenu = openItemMenu,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "shortcuts_header", contentType = "section_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    ListTitle(stringResource(R.string.page_shortcut_count, filteredShortcuts.size))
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
                                contentDescription = stringResource(if (isScanningShortcuts) R.string.page_scanning else R.string.settings_shortcut_scan_title),
                                tint = if (isScanningShortcuts) MiuixTheme.colorScheme.disabledOnSurface else MiuixTheme.colorScheme.onSurfaceVariantActions,
                                size = EvoIcons.SizeRow,
                            )
                        }
                        IconButton(onClick = onRestoreShortcuts) {
                            EvoSymbolIcon(
                                symbol = MiuixIcons.Symbol.Reset,
                                contentDescription = stringResource(R.string.page_restore_shortcuts),
                                tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                size = EvoIcons.SizeRow,
                            )
                        }
                        IconButton(onClick = onOpenShortcutCreator) {
                            EvoSymbolIcon(
                                symbol = MiuixIcons.Symbol.Add,
                                contentDescription = stringResource(R.string.page_add_shortcut),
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
                    label = stringResource(R.string.page_shortcut_search),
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
                                    contentDescription = stringResource(R.string.editor_clear_filter),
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
                            ListTitle(stringResource(R.string.editor_pinned_apps, pinnedShortcuts.size))
                            if (pinnedShortcuts.size > 1) {
                                ReorderModeButton(
                                    isReordering = isReorderingPinnedShortcuts,
                                    onToggle = { isReorderingPinnedShortcuts = !isReorderingPinnedShortcuts },
                                    modifier = Modifier.padding(end = 12.dp),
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
                                    onOpenMenu = openItemMenu,
                                )
                            }
                        }
                    }
                }

                if (pinnedShortcuts.isEmpty() && unpinnedShortcuts.isEmpty()) {
                    item(key = "shortcuts_empty", contentType = "card") {
                        Card(modifier = cardModifier) {
                            Text(
                                text = stringResource(R.string.page_no_shortcuts),
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                } else if (pinnedShortcuts.isNotEmpty() && unpinnedShortcuts.isNotEmpty()) {
                    item(key = "all_shortcuts_header", contentType = "section_header") {
                        SmallTitle(
                            text = stringResource(R.string.page_other_shortcuts, unpinnedShortcuts.size),
                            modifier = Modifier.semantics { heading() },
                        )
                    }
                }
            } else if (filteredShortcuts.isEmpty()) {
                item(key = "shortcuts_search_empty", contentType = "card") {
                    Card(modifier = cardModifier) {
                        Text(
                            text = stringResource(R.string.editor_wheel_no_shortcuts),
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            }

            val searching = shortcutQuery.isNotBlank()
            val groups = if (searching) {
                listOf(ShortcutGroupUi(pkg = "", publisher = null, items = filteredShortcuts))
            } else {
                shortcutGroups
            }
            for (groupUi in groups) {
                val group = groupUi.items
                val publisher = groupUi.publisher
                val headerSize = if (publisher != null) 1 else 0
                if (publisher != null) {
                    val pkg = groupUi.pkg
                    val expanded = pkg in expandedPackages
                    item(key = "sc_group:$pkg", contentType = "shortcut_group") {
                        GroupedCardItemContainer(
                            index = 0,
                            totalCount = if (expanded) group.size + 1 else 1,
                            modifier = Modifier.animateItem(
                                fadeInSpec = null,
                                fadeOutSpec = null,
                                placementSpec = folmeSpring(0.92f, 0.24f),
                            ),
                        ) {
                            ShortcutGroupHeader(pkg, publisher, group.size, expanded) {
                                expandedPackages = if (expanded) expandedPackages - pkg else expandedPackages + pkg
                            }
                        }
                    }
                    if (!expanded) continue
                }
                itemsIndexed(
                    items = group,
                    key = { _, sc -> "sc:${sc.id}" },
                    contentType = { _, _ -> "shortcut_row" },
                ) { index, shortcut ->
                    GroupedCardItemContainer(
                        index = index + headerSize,
                        totalCount = group.size + headerSize,
                        modifier = Modifier.animateItem(
                            fadeInSpec = GlassMotion.fadeIn(),
                            placementSpec = folmeSpring(0.92f, 0.24f),
                            fadeOutSpec = GlassMotion.fadeOut(),
                        ),
                    ) {
                        ShortcutRowContent(
                            shortcut = shortcut,
                            publisher = publisher,
                            isPinned = shortcut.id in pinnedShortcutSet,
                            isFrozen = !shortcut.isShellShortcut && repo.isAppFrozenCached(shortcut.packageName),
                            isAvailable = shortcut.isShellShortcut || repo.isPackageInstalledOrFrozen(shortcut.packageName),
                            usageCount = settings.shortcutUsageCounts[shortcut.id] ?: 0,
                            onLaunch = { onLaunchShortcut(shortcut) },
                            onTogglePin = { onTogglePinShortcut(shortcut.id) },
                            dragHandle = null,
                            onAddToWheel = { onAddShortcutToWheel(shortcut) },
                            onEdit = { onEditShortcut(shortcut) },
                            onOpenMenu = openItemMenu,
                        )
                    }
                }
            }
        }

        val menu = activeItemMenu
        if (menuMounted.value && menu != null) {
            PopupLayout(
                visible = menuMounted,
                enableWindowDim = false,
                enableBackHandler = false,
                enterTransition = EnterTransition.None,
                exitTransition = ExitTransition.None,
                enableTouchBlocking = menuVisible,
            ) {
                Box(Modifier.fillMaxSize()) {
                    val guardedItems = remember(menu, menuVisible) {
                        menu.items.map { item ->
                            item.copy(
                                onClick = {
                                    if (menuVisible) {
                                        menuVisible = false
                                        item.onClick?.invoke()
                                    }
                                },
                            )
                        }
                    }
                    GlassDropdownPopup(
                        entry = DropdownEntry(guardedItems),
                        show = menuVisible,
                        onDismissRequest = { menuVisible = false },
                        onDismissFinished = {
                            if (!menuVisible) {
                                menuMounted.value = false
                                activeItemMenu = null
                            }
                        },
                        anchorBounds = menu.anchorBounds,
                        backdrop = backdrop,
                    )
                }
            }
        }
    }
}

private data class ShortcutGroupUi(
    val pkg: String,
    val publisher: String?,
    val items: List<AppShortcutItem>,
)

private data class ShortcutItemMenuRequest(
    val anchorBounds: Rect,
    val items: List<DropdownItem>,
)

private fun List<AppShortcutItem>.publisherLabel(appNames: Map<String, String>): String {
    val pkg = first().packageName
    return appNames[pkg] ?: firstNotNullOfOrNull { shortcut ->
        shortcut.category.takeUnless { it.isBlank() || it == "自定义" }
    } ?: pkg
}

@Composable
private fun ShortcutGroupHeader(packageName: String, label: String, count: Int, expanded: Boolean, toggle: () -> Unit) {
    BasicComponent(
        startAction = { AppIconView(packageName, label, size = 40.dp) },
        endActions = {
            Text(
                text = stringResource(R.string.page_shortcut_group_count, count),
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                style = MiuixTheme.textStyles.body2,
                modifier = Modifier.padding(end = 12.dp),
            )
            AnimatedContent(
                targetState = expanded,
                transitionSpec = { fadeIn(GlassMotion.fadeIn()) togetherWith fadeOut(GlassMotion.fadeOut()) },
                label = "groupExpandIcon",
            ) { isExpanded ->
                EvoSymbolIcon(
                    symbol = if (isExpanded) MiuixIcons.Symbol.CollapseList else MiuixIcons.Symbol.ExpandList,
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                    size = EvoIcons.SizeRow,
                )
            }
        },
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        onClick = toggle,
        role = Role.Button,
        onClickLabel = stringResource(if (expanded) R.string.page_collapse_shortcuts else R.string.page_expand_shortcuts),
    ) {
        Text(label, style = MiuixTheme.textStyles.body1, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ShortcutRowContent(
    shortcut: AppShortcutItem,
    publisher: String? = null,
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
    onOpenMenu: (ShortcutItemMenuRequest) -> Unit,
) {
    val subtitle = listOfNotNull(
        when {
            !isAvailable -> stringResource(R.string.page_not_installed)
            isFrozen -> stringResource(R.string.page_frozen)
            else -> null
        },
        if (shortcut.isShellShortcut) stringResource(R.string.editor_shortcut_shell) else null,
        usageLabel(isPinned, usageCount),
        shortcut.category.takeIf { it.isNotBlank() && it != publisher },
    ).joinToString(" · ")
    ManagedRow(
        name = shortcut.name,
        summary = subtitle,
        icon = {
            ShortcutIconView(
                shortcut = shortcut,
                size = if (publisher == null) 40.dp else 32.dp,
                modifier = Modifier.padding(start = if (publisher == null) 0.dp else 20.dp)
                    .then(if (isFrozen) Modifier.alpha(0.56f) else Modifier),
            )
        },
        onClick = onLaunch,
        onClickLabel = stringResource(R.string.page_launch_shortcut),
        isReordering = isReordering,
        dragHandle = dragHandle,
    ) {
        ItemActionsButton(
            name = shortcut.name,
            isPinned = isPinned,
            onTogglePin = onTogglePin,
            onAddToWheel = onAddToWheel,
            onEdit = onEdit,
            onOpenMenu = onOpenMenu,
        )
    }
}

@Composable
private fun RowScope.ListTitle(text: String) {
    SmallTitle(
        text = text,
        modifier = Modifier.weight(1f).semantics { heading() },
        insideMargin = PaddingValues(start = 28.dp, top = 8.dp, end = 4.dp, bottom = 8.dp),
    )
}

@Composable
private fun PreviewItem(label: String, onClickLabel: String, onClick: () -> Unit, icon: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .widthIn(min = 60.dp, max = 120.dp)
            .squircleClip(12.dp)
            .clickable(role = Role.Button, onClickLabel = onClickLabel, onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        icon()
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun EngineIcon(engine: SearchEngine) {
    AppIconView(
        packageName = "",
        fallbackLetter = engine.shortLabel.ifBlank { engine.name },
        customIconPath = engine.customIconPath,
        size = 40.dp,
    )
}

@Composable
private fun usageLabel(isPinned: Boolean, usageCount: Int): String? = when {
    isPinned -> stringResource(R.string.page_pinned)
    usageCount > 0 -> stringResource(R.string.page_usage_count, usageCount)
    else -> null
}

@Composable
private fun ManagedRow(
    name: String,
    summary: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    onClickLabel: String,
    isReordering: Boolean = false,
    dragHandle: (@Composable () -> Unit)?,
    actions: @Composable RowScope.() -> Unit,
) {
    val reorderActive = isReordering && dragHandle != null
    BasicComponent(
        startAction = icon,
        endActions = {
            AnimatedVisibility(
                visible = !reorderActive,
                enter = fadeIn(GlassMotion.fadeIn()),
                exit = fadeOut(GlassMotion.fadeOut()),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    actions()
                }
            }
            dragHandle?.invoke()
        },
        insideMargin = PaddingValues(start = 16.dp, top = 8.dp, end = 8.dp, bottom = 8.dp),
        onClick = if (!reorderActive) onClick else null,
        role = Role.Button,
        onClickLabel = onClickLabel,
    ) {
        Text(
            text = name,
            style = MiuixTheme.textStyles.body1,
            fontWeight = FontWeight.Medium,
            maxLines = if (!reorderActive) 2 else 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (summary.isNotBlank()) {
            Text(
                text = summary,
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = if (!reorderActive) 2 else 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ItemActionsButton(
    name: String,
    isPinned: Boolean,
    onTogglePin: () -> Unit,
    onAddToWheel: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onOpenMenu: (ShortcutItemMenuRequest) -> Unit,
) {
    var bounds by remember { mutableStateOf(Rect.Zero) }
    val editText = stringResource(R.string.editor_shortcut_edit)
    val pinText = stringResource(if (isPinned) R.string.editor_app_unpin else R.string.editor_app_pin)
    val wheelText = stringResource(R.string.app_add_wheel)
    IconButton(
        onClick = {
            val items = listOfNotNull(
                if (onEdit != null) DropdownItem(text = editText, onClick = onEdit) else null,
                DropdownItem(text = pinText, onClick = onTogglePin),
                DropdownItem(text = wheelText, onClick = onAddToWheel),
            )
            onOpenMenu(ShortcutItemMenuRequest(anchorBounds = bounds, items = items))
        },
        modifier = Modifier.onGloballyPositioned { bounds = it.boundsInWindow() },
    ) {
        EvoSymbolIcon(
            symbol = MiuixIcons.Symbol.More,
            contentDescription = stringResource(R.string.page_more_actions, name),
            tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
            size = EvoIcons.SizeAction,
        )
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
