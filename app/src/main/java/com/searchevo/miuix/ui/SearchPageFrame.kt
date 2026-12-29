package com.searchevo.miuix.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.searchevo.miuix.R
import com.searchevo.miuix.ui.components.EvoIcons
import com.searchevo.miuix.ui.components.EvoSymbolIcon
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationBarDefaults
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.glass.GlassNavigationRail
import top.yukonga.miuix.kmp.glass.GlassNavigationRailDefaults
import top.yukonga.miuix.kmp.glass.GlassNavigationRailState
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.rememberGlassNavigationRailState
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.AiScan
import top.yukonga.miuix.kmp.icon.symbol.Link
import top.yukonga.miuix.kmp.icon.symbol.Scan
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.icon.symbol.SmallWindow
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PagerGestureNestedScrollConnection
import top.yukonga.miuix.kmp.utils.PagerNavigationSpringSpec
import top.yukonga.miuix.kmp.utils.pagerGestureOverride

/** The root popup host is outside this boundary. Don't expose the underlying page to keyboard or TalkBack. */
internal fun Modifier.behindModal(active: Boolean): Modifier = focusProperties {
    onEnter = { if (active) cancelFocusChange() }
}.focusGroup().then(if (active) Modifier.clearAndSetSemantics {} else Modifier)

internal fun Modifier.recordScene(source: LayerBackdrop?): Modifier = if (source == null) this else layerBackdrop(source)

// Read progress during layout, not composition, as the rail morphs between a capsule and a panel.
private class RailClearance(private val rail: GlassNavigationRailState) : WindowInsets {
    private fun width(density: Density) = with(density) {
        ((GlassNavigationRailDefaults.Margin + GlassNavigationRailDefaults.ExpandedWidth) * rail.progress).roundToPx()
    }

    override fun getLeft(density: Density, layoutDirection: LayoutDirection) =
        if (layoutDirection == LayoutDirection.Ltr) width(density) else 0
    override fun getRight(density: Density, layoutDirection: LayoutDirection) =
        if (layoutDirection == LayoutDirection.Rtl) width(density) else 0
    override fun getTop(density: Density) = 0
    override fun getBottom(density: Density) = 0
}

@Composable
internal fun SearchPageFrame(
    pager: PagerState,
    pageBackdrop: LayerBackdrop?,
    modal: Boolean,
    notices: SnackbarHostState,
    onScan: () -> Unit,
    onQuickSearch: () -> Unit,
    content: @Composable (Int, PaddingValues, LazyListState, ScrollBehavior) -> Unit,
) {
    val titles = listOf(R.string.title_home, R.string.title_shortcuts, R.string.title_tools, R.string.nav_settings)
    val labels = listOf(R.string.nav_search, R.string.nav_shortcuts, R.string.nav_tools, R.string.nav_settings).map { stringResource(it) }
    val items = remember(labels) {
        listOf(MiuixIcons.Symbol.Search, MiuixIcons.Symbol.Link, MiuixIcons.Symbol.AiScan, MiuixIcons.Symbol.Settings)
            .mapIndexed { index, symbol -> GlassNavigationItem(symbol.toImageVector(weight = EvoIcons.Weight), labels[index]) }
    }
    val lists = List(items.size) { rememberLazyListState() }
    val scrolls = List(items.size) { MiuixScrollBehavior() }
    val selected = pager.currentPage
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val select: (Int) -> Unit = { page ->
        if (!modal && (pager.currentPage != page || pager.isScrollInProgress)) {
            focus.clearFocus()
            scope.launch(start = CoroutineStart.UNDISPATCHED) { pager.scrollToPage(page) }
        }
    }
    val fling = PagerDefaults.flingBehavior(state = pager, snapAnimationSpec = PagerNavigationSpringSpec)
    LaunchedEffect(pager, modal) {
        if (modal && (pager.isScrollInProgress || pager.currentPageOffsetFraction != 0f)) {
            pager.requestScrollToPage(pager.currentPage)
        }
    }

    val safe = WindowInsets.systemBars.union(WindowInsets.displayCutout).union(WindowInsets.captionBar)
    val horizontal = safe.only(WindowInsetsSides.Horizontal)
    val direction = LocalLayoutDirection.current
    val surface = MiuixTheme.colorScheme.surface
    BoxWithConstraints(Modifier.fillMaxSize().behindModal(modal).recordScene(pageBackdrop)) {
        val insets = horizontal.asPaddingValues()
        val usable = maxWidth - insets.calculateLeftPadding(direction) - insets.calculateRightPadding(direction)
        val wide = usable >= 600.dp && (maxWidth >= 840.dp || maxHeight < maxWidth * 1.2f)
        val expanded = maxWidth >= 1200.dp
        val rail = rememberGlassNavigationRailState(initialExpanded = expanded)
        var previousExpanded by rememberSaveable { mutableStateOf(expanded) }
        LaunchedEffect(expanded) {
            if (previousExpanded != expanded) {
                rail.expanded = expanded
                previousExpanded = expanded
            }
        }
        val aligned = safe.union(WindowInsets(top = GlassNavigationRailDefaults.MinTopInset))
        val clearance = Modifier.windowInsetsPadding(horizontal).then(
            if (wide) Modifier.padding(remember(rail) { RailClearance(rail) }.asPaddingValues()) else Modifier,
        )
        // Each consumer is outside its own recording: body -> bars -> rail -> root-hosted popups.
        val bars = if (pageBackdrop != null) rememberLayerBackdrop(backgroundColor = surface) else null
        val behindRail = if (wide && pageBackdrop != null) rememberLayerBackdrop() else null
        Scaffold(
            modifier = Modifier.fillMaxSize().recordScene(behindRail),
            containerColor = Color.Transparent,
            contentWindowInsets = safe.only(WindowInsetsSides.Vertical),
            snackbarHost = { SnackbarHost(state = notices) },
            topBar = {
                GlassTopAppBar(
                    title = stringResource(titles[selected]),
                    expandable = !wide,
                    scrollBehavior = scrolls[selected],
                    isContentScrolled = lists[selected].canScrollBackward,
                    backdrop = bars,
                    progressiveBlur = bars != null,
                    titleBlurRadius = if (bars != null) GlassTopAppBarDefaults.TitleBlurRadius else 0.dp,
                    defaultWindowInsetsPadding = false,
                    contentModifier = clearance.windowInsetsPadding(aligned.only(WindowInsetsSides.Top))
                        .consumeWindowInsets(WindowInsets.systemBars.only(WindowInsetsSides.Top)),
                    titleAlpha = { if (wide) rail.progress else 1f },
                    centerObstructionStart = if (wide && !rail.expanded && rail.collapsedWidth > 0.dp) rail.collapsedStart else Dp.Unspecified,
                    actions = {
                        if (selected == 0) {
                            GlassIconButton(onClick = onScan, modifier = Modifier.padding(end = 8.dp)) {
                                EvoSymbolIcon(MiuixIcons.Symbol.Scan, stringResource(R.string.qr_scan_title),
                                    tint = MiuixTheme.colorScheme.onBackground, size = EvoIcons.SizeGlassTopBar)
                            }
                            GlassIconButton(onClick = onQuickSearch) {
                                EvoSymbolIcon(MiuixIcons.Symbol.SmallWindow, stringResource(R.string.open_quick_search),
                                    tint = MiuixTheme.colorScheme.onBackground, size = EvoIcons.SizeGlassTopBar)
                            }
                        }
                    },
                )
            },
            bottomBar = {
                if (!wide) {
                    GlassNavigationBar(
                        items = items,
                        selectedIndex = selected,
                        onSelect = select,
                        backdrop = bars,
                        capsuleMaxWidth = GlassNavigationBarDefaults.maxWidth(items.size),
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }
            },
        ) { padding ->
            Box(
                Modifier.fillMaxSize()
                    .then(if (bars == null) Modifier.background(surface) else Modifier.layerBackdrop(bars))
                    .then(clearance).consumeWindowInsets(padding),
            ) {
                HorizontalPager(
                    state = pager,
                    modifier = Modifier.fillMaxSize().pagerGestureOverride(pager, fling, enabled = !modal),
                    flingBehavior = fling,
                    userScrollEnabled = false,
                    pageNestedScrollConnection = PagerGestureNestedScrollConnection,
                    overscrollEffect = null,
                ) { page -> content(page, padding, lists[page], scrolls[page]) }
            }
        }
        if (wide) {
            GlassNavigationRail(
                items = items,
                selectedIndex = selected,
                onSelect = select,
                state = rail,
                backdrop = behindRail,
                modifier = Modifier.windowInsetsPadding(aligned.exclude(WindowInsets(bottom = GlassNavigationRailDefaults.Margin))),
                defaultWindowInsetsPadding = false,
                expandContentDescription = stringResource(R.string.expand_nav),
                collapseContentDescription = stringResource(R.string.collapse_nav),
            )
        }
    }
}
