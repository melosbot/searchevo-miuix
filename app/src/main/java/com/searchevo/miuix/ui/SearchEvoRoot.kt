package com.searchevo.miuix.ui

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.searchevo.miuix.OverlaySearchActivity
import com.searchevo.miuix.R
import com.searchevo.miuix.ScreenContentActivity
import com.searchevo.miuix.ScreenOcrActivity
import com.searchevo.miuix.data.ActionRouter
import com.searchevo.miuix.data.AppShortcutItem
import com.searchevo.miuix.data.IconStorage
import com.searchevo.miuix.data.InstalledApp
import com.searchevo.miuix.data.LocalSearchIndex
import com.searchevo.miuix.data.SearchEngine
import com.searchevo.miuix.data.SearchFilterTab
import com.searchevo.miuix.data.ShortcutLaunchResult
import com.searchevo.miuix.data.ShortcutType
import com.searchevo.miuix.data.WheelSlotItem
import com.searchevo.miuix.data.WheelSlotType
import com.searchevo.miuix.data.isShellShortcut
import com.searchevo.miuix.data.semanticKey
import com.searchevo.miuix.data.orderedSearchFilterTabs
import com.searchevo.miuix.data.sortedEngines
import com.searchevo.miuix.data.toWheelSlot
import com.searchevo.miuix.ocr.CopyEvoOcrEngine
import com.searchevo.miuix.ocr.OnlineOcrEngines
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import com.searchevo.miuix.service.EvoAccessibilityService
import com.searchevo.miuix.ui.components.AppManagerSheet
import com.searchevo.miuix.ui.components.AppQuickActionSheet
import com.searchevo.miuix.ui.components.DualFieldCredentialDialog
import com.searchevo.miuix.ui.components.EngineEditorDialog
import com.searchevo.miuix.ui.components.EvoIcons
import com.searchevo.miuix.ui.components.EvoSymbolIcon
import com.searchevo.miuix.ui.components.IconPickerSheet
import com.searchevo.miuix.ui.components.ShortcutCreatorSheet
import com.searchevo.miuix.ui.components.ShortcutEditorDialog
import com.searchevo.miuix.ui.components.WheelEditorSheet
import com.searchevo.miuix.ui.screens.SearchScreen
import com.searchevo.miuix.ui.screens.SettingsScreen
import com.searchevo.miuix.ui.screens.ShortcutsScreen
import com.searchevo.miuix.ui.screens.ToolsScreen
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarDuration
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.AiScan
import top.yukonga.miuix.kmp.icon.symbol.Link
import top.yukonga.miuix.kmp.icon.symbol.Scan
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.icon.symbol.SmallWindow
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun SearchEvoRoot(
    viewModel: SearchEvoViewModel,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isWideWindow = configuration.screenWidthDp >= 840 ||
        (configuration.screenWidthDp >= 600 && configuration.screenHeightDp.toFloat() / configuration.screenWidthDp.coerceAtLeast(1) < 1.2f)
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val searchState by viewModel.searchState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTab by remember { mutableIntStateOf(0) }
    val mainPagerState = rememberPagerState(initialPage = 0, pageCount = { 4 })
    var isNavigatingMain by remember { mutableStateOf(false) }
    var mainNavReqId by remember { mutableIntStateOf(0) }

    val scrollBehaviors = listOf(
        MiuixScrollBehavior(),
        MiuixScrollBehavior(),
        MiuixScrollBehavior(),
        MiuixScrollBehavior(),
    )
    val scrollBehavior = scrollBehaviors[selectedTab]

    val backdrop = rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface)
    // Full-screen backdrop sampling is expensive while the main pager is moving.
    // Keep the glass surfaces on their cheap fallback for the duration of that motion.
    val isMainPagerScrolling = mainPagerState.isScrollInProgress
    val glassSamplingEnabled = settings.enableGlassBlur && !isMainPagerScrolling
    val activeBackdrop = if (glassSamplingEnabled) backdrop else null

    LaunchedEffect(mainPagerState) {
        snapshotFlow { mainPagerState.currentPage }
            .distinctUntilChanged()
            .collect { page ->
                if (!isNavigatingMain && selectedTab != page) {
                    selectedTab = page
                }
            }
    }
    LaunchedEffect(mainPagerState) {
        mainPagerState.interactionSource.interactions.collect { interaction ->
            if (interaction is androidx.compose.foundation.interaction.DragInteraction.Start) {
                isNavigatingMain = false
                mainNavReqId++
            }
        }
    }

    val navItems = remember {
        listOf(
            GlassNavigationItem(
                icon = MiuixIcons.Symbol.Search.toImageVector(weight = EvoIcons.Weight),
                label = "搜索",
            ),
            GlassNavigationItem(
                icon = MiuixIcons.Symbol.Link.toImageVector(weight = EvoIcons.Weight),
                label = "捷径",
            ),
            GlassNavigationItem(
                icon = MiuixIcons.Symbol.AiScan.toImageVector(weight = EvoIcons.Weight),
                label = "工具",
            ),
            GlassNavigationItem(
                icon = MiuixIcons.Symbol.Settings.toImageVector(weight = EvoIcons.Weight),
                label = "设置",
            ),
        )
    }

    val pageTitles = listOf("搜索进化", "引擎与捷径", "效率工具", "设置")
    val searchFilterTabs = remember(
        settings.sectionOrder,
        settings.disabledSections,
        settings.enableContactsSearch,
        settings.enableSmsSearch,
    ) {
        settings.orderedSearchFilterTabs()
    }
    LaunchedEffect(searchFilterTabs, searchState.filter) {
        if (searchState.filter !in searchFilterTabs) viewModel.setFilter(SearchFilterTab.ALL)
    }

    // Modal states (always keep GlassDialog / GlassBottomSheet composed!)
    var showEngineDialog by remember { mutableStateOf(false) }
    var editingEngineId by remember { mutableStateOf("") }
    val engineNameState = rememberTextFieldState()
    val engineUrlState = rememberTextFieldState()
    val engineTagState = rememberTextFieldState()
    var engineIconPathDraft by remember { mutableStateOf("") }

    var showShortcutDialog by remember { mutableStateOf(false) }
    var editingShortcutId by remember { mutableStateOf("") }
    var shortcutTypeDraft by remember { mutableStateOf(ShortcutType.URI) }
    val shortcutNameState = rememberTextFieldState()
    val shortcutCategoryState = rememberTextFieldState("自定义")
    val shortcutPkgState = rememberTextFieldState()
    val shortcutUriState = rememberTextFieldState()
    val shortcutShellCommandState = rememberTextFieldState()
    var shortcutIconPathDraft by remember { mutableStateOf("") }

    val uiScope = rememberCoroutineScope()
    fun showNotice(message: String, long: Boolean = false) {
        uiScope.launch {
            snackbarHostState.newestSnackbarData()?.dismiss()
            snackbarHostState.showSnackbar(
                message = message,
                duration = if (long) SnackbarDuration.Long else SnackbarDuration.Short,
            )
        }
    }

    fun showShortcutResult(shortcut: AppShortcutItem, result: ShortcutLaunchResult) {
        val customToast = when (result) {
            is ShortcutLaunchResult.Launched -> result.toastMessage
            is ShortcutLaunchResult.Failed -> result.toastMessage
        }
        if (customToast != null) {
            if (customToast.isNotEmpty()) {
                val toastLong = when (result) {
                    is ShortcutLaunchResult.Launched -> result.toastLong
                    is ShortcutLaunchResult.Failed -> result.toastLong
                }
                Toast.makeText(
                    context.applicationContext,
                    customToast,
                    if (toastLong) Toast.LENGTH_LONG else Toast.LENGTH_SHORT,
                ).show()
            }
            return
        }
        when (result) {
            is ShortcutLaunchResult.Launched -> when {
                shortcut.isShellShortcut -> showNotice("已执行「${shortcut.name}」")
                result.unfrozenPackage != null -> showNotice("已解冻并启动「${shortcut.name}」")
            }
            is ShortcutLaunchResult.Failed -> showNotice(shortcutLaunchFailureMessage(result.reason))
        }
    }

    var showIconPickerSheet by remember { mutableStateOf(false) }
    var activeIconTarget by remember { mutableStateOf<RootIconPickTarget?>(null) }

    fun applyPickedIconPath(target: RootIconPickTarget, path: String) {
        when (target) {
            RootIconPickTarget.Engine -> engineIconPathDraft = path
            RootIconPickTarget.Shortcut -> shortcutIconPathDraft = path
            is RootIconPickTarget.WheelSlot -> {
                viewModel.updateWheelSlotIcon(target.slotId, path)
                showNotice(if (path.isNotBlank()) "轮盘自定义图标已更新" else "已恢复轮盘默认图标")
            }
            is RootIconPickTarget.WheelChild -> {
                viewModel.updateWheelChildIcon(target.parentId, target.childId, path)
                showNotice(if (path.isNotBlank()) "子项自定义图标已更新" else "已恢复子项默认图标")
            }
        }
    }

    fun iconKeyFor(target: RootIconPickTarget?): String = when (target) {
        RootIconPickTarget.Engine -> "engine_${editingEngineId.ifBlank { engineNameState.text.toString() }}"
        RootIconPickTarget.Shortcut -> "shortcut_${editingShortcutId.ifBlank { shortcutNameState.text.toString() }}"
        is RootIconPickTarget.WheelSlot -> "wheel_${target.slotId}"
        is RootIconPickTarget.WheelChild -> "wheel_child_${target.childId}"
        null -> "custom"
    }

    val galleryIconPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val target = activeIconTarget
        if (uri != null && target != null) {
            uiScope.launch {
                val path = IconStorage.saveIconFromUri(context, uri, iconKeyFor(target))
                if (path != null) applyPickedIconPath(target, path)
            }
        }
    }
    val importBackupPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            viewModel.importBackup(uri) { summary ->
                val msg = if (summary.success) {
                    "已导入 ${summary.formatLabel}：${summary.engineCount} 引擎 · ${summary.shortcutCount} 捷径 · ${summary.wheelCount} 轮盘 · ${summary.iconCount} 图标"
                } else {
                    summary.errorMessage
                }
                showNotice(msg, long = true)
            }
        }
    }
    val exportBackupPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) {
            viewModel.exportBackup(uri) { res ->
                val msg = res.fold(
                    onSuccess = { icons -> "备份导出成功（含 $icons 个自定义图标）" },
                    onFailure = { err -> "导出失败：${err.message ?: err.javaClass.simpleName}" },
                )
                showNotice(msg, long = true)
            }
        }
    }

    var showAppSheet by remember { mutableStateOf(false) }
    var selectedAppForSheet by remember { mutableStateOf<InstalledApp?>(null) }

    var showAppManagerSheet by remember { mutableStateOf(false) }

    var showShortcutCreatorSheet by remember { mutableStateOf(false) }
    var showWheelEditorSheet by remember { mutableStateOf(false) }

    var ocrModelRevision by remember { mutableIntStateOf(0) }
    val ocrModelZipPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            uiScope.launch {
                val res = CopyEvoOcrEngine.importModelsFromZip(context, uri)
                ocrModelRevision++
                val msg = res.fold(
                    onSuccess = { it },
                    onFailure = { err -> "导入失败：${err.message ?: err.javaClass.simpleName}" },
                )
                showNotice(msg, long = true)
            }
        }
    }

    var showBaiduOcrDialog by remember { mutableStateOf(false) }
    val baiduKeyState = rememberTextFieldState()
    val baiduSecretState = rememberTextFieldState()

    var showXunfeiOcrDialog by remember { mutableStateOf(false) }
    val xunfeiAppIdState = rememberTextFieldState()
    val xunfeiApiKeyState = rememberTextFieldState()

    val hasAnyPopup = showEngineDialog || showShortcutDialog || showAppSheet || showAppManagerSheet ||
        showShortcutCreatorSheet || showWheelEditorSheet || showIconPickerSheet || showBaiduOcrDialog || showXunfeiOcrDialog

    BackHandler(enabled = !hasAnyPopup && (selectedTab != 0 || searchState.query.isNotEmpty())) {
        if (selectedTab == 0 && searchState.query.isNotEmpty()) {
            viewModel.setQuery("")
        } else {
            selectedTab = 0
            val req = ++mainNavReqId
            isNavigatingMain = true
            uiScope.launch {
                try {
                    mainPagerState.scrollToPage(0)
                } finally {
                    if (mainNavReqId == req) isNavigatingMain = false
                }
            }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(state = snackbarHostState) },
        topBar = {
            GlassTopAppBar(
                title = pageTitles[selectedTab],
                expandable = !isWideWindow,
                progressiveBlur = glassSamplingEnabled,
                backdrop = activeBackdrop,
                scrollBehavior = scrollBehavior,
                actions = actions@{
                    if (selectedTab == 2) return@actions
                    GlassIconButton(
                        onClick = { viewModel.launchScanner() },
                        modifier = Modifier.padding(end = 6.dp),
                    ) {
                        EvoSymbolIcon(
                            symbol = MiuixIcons.Symbol.Scan,
                            contentDescription = "扫码",
                            tint = MiuixTheme.colorScheme.onBackground,
                            size = EvoIcons.SizeGlassTopBar,
                        )
                    }
                    GlassIconButton(
                        onClick = { ActionRouter.openOverlaySearch(context, delayMs = 0L) },
                        modifier = Modifier.padding(end = 12.dp),
                    ) {
                        EvoSymbolIcon(
                            symbol = MiuixIcons.Symbol.SmallWindow,
                            contentDescription = "悬浮快搜",
                            tint = MiuixTheme.colorScheme.onBackground,
                            size = EvoIcons.SizeGlassTopBar,
                        )
                    }
                },
            )
        },
        bottomBar = {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                GlassNavigationBar(
                    items = navItems,
                    selectedIndex = selectedTab,
                    onSelect = { idx ->
                        selectedTab = idx
                        val req = ++mainNavReqId
                        isNavigatingMain = true
                        uiScope.launch {
                            try {
                                mainPagerState.animateScrollToPage(idx)
                            } finally {
                                if (mainNavReqId == req) isNavigatingMain = false
                            }
                        }
                    },
                    backdrop = activeBackdrop,
                    modifier = Modifier
                        .padding(horizontal = 36.dp)
                        .widthIn(max = 286.dp),
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(innerPadding)
                .layerBackdrop(backdrop),
        ) {
            HorizontalPager(
                state = mainPagerState,
                overscrollEffect = null,
                beyondViewportPageCount = 0,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
            when (page) {
                0 -> SearchScreen(
                    state = searchState,
                    queryField = viewModel.queryField,
                    settings = settings,
                    filterTabs = searchFilterTabs,
                    onSelectFilter = viewModel::setFilter,
                    topPadding = innerPadding.calculateTopPadding(),
                    bottomPadding = innerPadding.calculateBottomPadding(),
                    scrollBehavior = scrollBehaviors[0],
                    onQueryChange = viewModel::setQuery,
                    onShowNotice = { msg -> showNotice(msg) },
                    onLaunchApp = { app ->
                        viewModel.launchApp(app.packageName) { launched, wasFrozen ->
                            if (wasFrozen) {
                                showNotice(
                                    if (launched) "已通过 Root 解冻并启动「${app.label}」" else "解冻失败：请授予 Root 权限",
                                )
                            } else if (!launched) {
                                showNotice("无法启动「${app.label}」")
                            }
                        }
                    },
                    onLongPressApp = { app ->
                        selectedAppForSheet = app
                        showAppSheet = true
                    },
                    onOpenAppManager = {
                        showAppManagerSheet = true
                    },
                    onLaunchShortcut = { sc ->
                        viewModel.launchShortcutAsync(sc) { result -> showShortcutResult(sc, result) }
                    },
                    onSearchEngine = viewModel::searchWithEngine,
                    onOpenUrl = { url -> viewModel.repository.openUrl(url, settings.useCustomTabs) },
                    onLaunchCopyDirect = { match ->
                        if (!viewModel.launchCopyDirect(match)) {
                            showNotice("无法打开「${match.appName}」")
                        }
                    },
                    onDialPhone = { phone ->
                        val matched = searchState.contacts.firstOrNull { it.phone == phone || phone in it.extraPhones }
                        if (matched != null) viewModel.recordContactUse(matched.id)
                        viewModel.repository.dialPhone(phone)
                    },
                    onOpenContactCard = { id ->
                        viewModel.recordContactUse(id)
                        viewModel.repository.openContactCard(id)
                    },
                    onCopyText = { label, text ->
                        val matchedContact = searchState.contacts.firstOrNull { it.name == label || it.phone == text }
                        if (matchedContact != null) viewModel.recordContactUse(matchedContact.id)
                        viewModel.repository.copyToClipboard(label, text)
                        showNotice("已复制：$label")
                    },
                    onOpenQrScan = { viewModel.launchScanner() },
                    onOpenJieba = { text ->
                        context.startActivity(
                            Intent(context, ScreenContentActivity::class.java).apply {
                                if (text.isNotBlank()) putExtra(ScreenContentActivity.EXTRA_TEXT, text)
                            }
                        )
                    },
                    onSyncBrowser = {
                        viewModel.syncBrowserData { res ->
                            val msg = if (res.success) {
                                "同步成功：${res.bookmarkCount} 条书签、${res.historyCount} 条历史"
                            } else {
                                res.errorMessage
                            }
                            showNotice(msg, long = true)
                        }
                    },
                    onClearHistory = viewModel::clearHistory,
                    onRefreshContacts = {
                        viewModel.refreshContacts()
                        showNotice("正在刷新完整通讯录…")
                    },
                    onOpenSystemSetting = { item ->
                        if (!viewModel.openSystemSetting(item)) {
                            showNotice("无法打开「${item.title}」")
                        }
                    },
                    onOpenLocalFile = { item ->
                        if (!viewModel.openLocalFile(item)) {
                            showNotice("无法打开「${item.name}」")
                        }
                    },
                    onPermissionsChanged = viewModel::refreshSearchSources,
                )

                1 -> ShortcutsScreen(
                    settings = settings,
                    isScanningShortcuts = searchState.isScanningShortcuts,
                    topPadding = innerPadding.calculateTopPadding(),
                    bottomPadding = innerPadding.calculateBottomPadding(),
                    scrollBehavior = scrollBehaviors[1],
                    onOpenWheelEditor = { showWheelEditorSheet = true },
                    onAddEngine = {
                        editingEngineId = ""
                        engineNameState.setTextAndPlaceCursorAtEnd("")
                        engineUrlState.setTextAndPlaceCursorAtEnd("https://www.baidu.com/s?wd={query}")
                        engineTagState.setTextAndPlaceCursorAtEnd("")
                        engineIconPathDraft = ""
                        showEngineDialog = true
                    },
                    onEditEngine = { eng ->
                        editingEngineId = eng.id
                        engineNameState.setTextAndPlaceCursorAtEnd(eng.name)
                        engineUrlState.setTextAndPlaceCursorAtEnd(eng.urlTemplate)
                        engineTagState.setTextAndPlaceCursorAtEnd(eng.tag)
                        engineIconPathDraft = eng.customIconPath
                        showEngineDialog = true
                    },
                    onToggleEngine = { eng, enabled -> viewModel.saveEngine(eng.copy(enabled = enabled)) },
                    onTogglePinEngine = viewModel::togglePinEngine,
                    onCommitEnginesOrder = viewModel::setEnginesOrder,
                    onAddEngineToWheel = { eng ->
                        val tpl = eng.urlTemplate.trim()
                        val isAppEngine = tpl.startsWith("app://", ignoreCase = true)
                        val candidate = WheelSlotItem(
                            id = "",
                            label = eng.name.trim(),
                            type = if (isAppEngine) WheelSlotType.APP else WheelSlotType.ENGINE,
                            packageName = if (isAppEngine) tpl.removePrefix("app://").trim() else "",
                            uri = if (isAppEngine) "" else tpl,
                            customIconPath = eng.customIconPath,
                        )
                        val alreadyExists = settings.wheelSlots.any { it.semanticKey() == candidate.semanticKey() }
                        when {
                            alreadyExists -> showNotice("「${eng.name}」已在扇形轮盘中")
                            settings.wheelSlots.size >= WheelSlotItem.MAX_WHEEL_SLOTS -> showNotice("轮盘最多 8 个扇区")
                            else -> {
                                viewModel.addWheelSlot(candidate)
                                showNotice("已将「${eng.name}」加入轮盘（自动搜索剪贴板）")
                            }
                        }
                    },
                    onResetEngines = {
                        viewModel.resetDefaultEngines()
                        showNotice("已恢复默认搜索引擎")
                    },
                    onOpenShortcutCreator = { showShortcutCreatorSheet = true },
                    onEditShortcut = { sc ->
                        editingShortcutId = sc.id
                        shortcutTypeDraft = sc.type
                        shortcutNameState.setTextAndPlaceCursorAtEnd(sc.name)
                        shortcutCategoryState.setTextAndPlaceCursorAtEnd(sc.category)
                        shortcutPkgState.setTextAndPlaceCursorAtEnd(sc.packageName)
                        shortcutUriState.setTextAndPlaceCursorAtEnd(sc.uri)
                        shortcutShellCommandState.setTextAndPlaceCursorAtEnd(sc.shellCommand)
                        shortcutIconPathDraft = sc.customIconPath
                        showShortcutDialog = true
                    },
                    onLaunchShortcut = { sc ->
                        viewModel.launchShortcutAsync(sc) { result -> showShortcutResult(sc, result) }
                    },
                    onTogglePinShortcut = viewModel::togglePinShortcut,
                    onCommitPinnedShortcutsOrder = viewModel::setPinnedShortcutsOrder,
                    onAddShortcutToWheel = { sc ->
                        val candidate = sc.toWheelSlot()
                        val alreadyExists = settings.wheelSlots.any { it.semanticKey() == candidate.semanticKey() }
                        when {
                            alreadyExists -> showNotice("「${sc.name}」已在扇形轮盘中")
                            settings.wheelSlots.size >= WheelSlotItem.MAX_WHEEL_SLOTS -> showNotice("轮盘最多 8 个扇区，请先打开轮盘编辑器调整")
                            else -> {
                                viewModel.addWheelSlot(candidate)
                                showNotice("已将「${sc.name}」加入扇形轮盘")
                            }
                        }
                    },
                    onRestoreShortcuts = {
                        viewModel.restorePresetShortcuts()
                        showNotice("已补全预置快捷方式")
                    },
                    onScanLauncherShortcuts = {
                        viewModel.scanLauncherShortcuts { result, added ->
                            val msg = if (settings.enableRootBrowserSync) {
                                "扫描完成：静态 ${result.staticCount} · 动态 ${result.dynamicCount}（新增 $added）"
                            } else {
                                "扫描完成：静态 ${result.staticCount}（新增 $added）；动态捷径需在设置开启 Root 只读同步"
                            }
                            showNotice(msg, long = true)
                        }
                    },
                )

                2 -> ToolsScreen(
                    settings = settings,
                    topPadding = innerPadding.calculateTopPadding(),
                    bottomPadding = innerPadding.calculateBottomPadding(),
                    scrollBehavior = scrollBehaviors[2],
                    onOpenQrScan = { viewModel.launchScanner() },
                    onOpenOcrGallery = {
                        context.startActivity(Intent(context, ScreenOcrActivity::class.java).setAction(ScreenOcrActivity.ACTION_PICK_IMAGE))
                    },
                    onOpenFullJieba = { text ->
                        context.startActivity(
                            Intent(context, ScreenContentActivity::class.java).apply {
                                if (text.isNotBlank()) putExtra(ScreenContentActivity.EXTRA_TEXT, text)
                            }
                        )
                    },
                    onToggleSingleChar = viewModel::setJiebaSingleCharMode,
                    onSearchEngine = viewModel::searchWithEngine,
                    onCopyText = { label, text ->
                        val matchedContact = searchState.contacts.firstOrNull { it.name == label || it.phone == text }
                        if (matchedContact != null) viewModel.recordContactUse(matchedContact.id)
                        viewModel.repository.copyToClipboard(label, text)
                        showNotice("已复制：$label")
                    },
                    onReadClipboard = { viewModel.repository.readClipboardText() },
                )

                else -> SettingsScreen(
                    settings = settings,
                    backdrop = activeBackdrop,
                    isXiaomiScannerInstalled = remember { viewModel.repository.isXiaomiScannerInstalled() },
                    totalBrowserCount = searchState.totalBrowserCount,
                    isSyncingBrowser = searchState.isSyncingBrowser,
                    lastBrowserSyncNotice = searchState.lastBrowserSyncNotice,
                    isScanningShortcuts = searchState.isScanningShortcuts,
                    lastShortcutScanNotice = searchState.lastShortcutScanNotice,
                    topPadding = innerPadding.calculateTopPadding(),
                    bottomPadding = innerPadding.calculateBottomPadding(),
                    scrollBehavior = scrollBehaviors[3],
                    onSelectTheme = viewModel::setThemeMode,
                    onToggleGlassBlur = viewModel::setEnableGlassBlur,
                    onSelectOverlayBgBlurMode = viewModel::setOverlayBgBlurMode,
                    onChangeOverlayBlurRadius = viewModel::setOverlayBlurRadiusDp,
                    onSelectOverlayBlurPreset = viewModel::setOverlayBlurPreset,
                    onSelectOverlayStrokeStyle = viewModel::setOverlayStrokeStyle,
                    onTogglePreferXiaomiScanner = viewModel::setPreferXiaomiScanner,
                    onToggleRootBrowserSync = viewModel::setEnableRootBrowserSync,
                    onScanLauncherShortcuts = {
                        viewModel.scanLauncherShortcuts { result, added ->
                            val msg = if (settings.enableRootBrowserSync) {
                                "捷径扫描完成：静态 ${result.staticCount} · 动态 ${result.dynamicCount}（新增 $added）"
                            } else {
                                "捷径扫描完成：静态 ${result.staticCount}（新增 $added）；开启 Root 只读同步可扫系统动态捷径"
                            }
                            showNotice(msg, long = true)
                        }
                    },
                    onSyncBrowserNow = {
                        viewModel.syncBrowserData { res ->
                            val msg = if (res.success) {
                                "同步成功：${res.bookmarkCount} 条书签、${res.historyCount} 条历史"
                            } else {
                                res.errorMessage
                            }
                            showNotice(msg, long = true)
                        }
                    },
                    onClearBrowserCache = {
                        viewModel.clearBrowserData()
                        showNotice("已清除浏览器本地索引缓存")
                    },
                    onImportBackup = {
                        importBackupPicker.launch(arrayOf("*/*"))
                    },
                    onExportBackup = {
                        val stamp = java.text.SimpleDateFormat("yyyyMMdd-HHmm", java.util.Locale.getDefault()).format(java.util.Date())
                        exportBackupPicker.launch("SearchEVO-MIUIX-$stamp.evoBak")
                    },
                    onToggleSection = viewModel::toggleSection,
                    onCommitSectionOrder = viewModel::setSectionOrder,
                    onToggleCalc = viewModel::setEnableCalculator,
                    onToggleClipboardHint = viewModel::setEnableClipboardHint,
                    onToggleCustomTabs = viewModel::setUseCustomTabs,
                    onToggleEnterOpensFirst = viewModel::setEnterOpensFirstResult,
                    onToggleExitAfterCopy = viewModel::setExitAfterCopy,
                    onSelectSuggestionSource = viewModel::setSuggestionSource,
                    onSelectEngineDisplayMode = viewModel::setEngineDisplayMode,
                    onSelectWheelDisplayMode = viewModel::setWheelDisplayMode,
                    onChangeGridColumns = viewModel::setAppGridColumns,
                    onChangeHomeAppCount = viewModel::setHomeAppCount,
                    onOpenAppManager = {
                        showAppManagerSheet = true
                    },
                    appUsageStatus = searchState.appUsageStatus,
                    onOpenUsageAccess = {
                        if (!LocalSearchIndex.openUsageAccessSettings(context)) {
                            showNotice(context.getString(R.string.settings_app_usage_unavailable))
                        }
                    },
                    onOpenWheelEditor = { showWheelEditorSheet = true },
                    onUpdateEdge = viewModel::updateEdgeConfig,
                    onUpdateOcr = viewModel::updateOcrConfig,
                    ocrModelRevision = ocrModelRevision,
                    onImportOcrModelZip = {
                        ocrModelZipPicker.launch(arrayOf("application/zip", "application/x-zip-compressed", "*/*"))
                    },
                    onClearImportedOcrModels = {
                        uiScope.launch {
                            CopyEvoOcrEngine.clearImportedModels(context)
                            ocrModelRevision++
                            showNotice("已清除外置导入模型")
                        }
                    },
                    onOpenBaiduOcrDialog = {
                        baiduKeyState.setTextAndPlaceCursorAtEnd(settings.ocrConfig.baiduApiKey)
                        baiduSecretState.setTextAndPlaceCursorAtEnd(settings.ocrConfig.baiduSecretKey)
                        showBaiduOcrDialog = true
                    },
                    onOpenXunfeiOcrDialog = {
                        xunfeiAppIdState.setTextAndPlaceCursorAtEnd(settings.ocrConfig.xunfeiAppId)
                        xunfeiApiKeyState.setTextAndPlaceCursorAtEnd(settings.ocrConfig.xunfeiApiKey)
                        showXunfeiOcrDialog = true
                    },
                    onShowNotice = { msg -> showNotice(msg, long = true) },
                )
            }
            }
        }

        // === Glass Dialogs & Sheets (outside recorded backdrop!) ===

        EngineEditorDialog(
            show = showEngineDialog,
            editingEngineId = editingEngineId,
            engines = settings.engines,
            backdrop = activeBackdrop,
            nameState = engineNameState,
            urlState = engineUrlState,
            tagState = engineTagState,
            iconPathDraft = engineIconPathDraft,
            onIconPathChange = { engineIconPathDraft = it },
            onPickIcon = {
                activeIconTarget = RootIconPickTarget.Engine
                showIconPickerSheet = true
            },
            onDismiss = { showEngineDialog = false },
            onDismissFinished = {
                if (!showEngineDialog) {
                    editingEngineId = ""
                    engineNameState.setTextAndPlaceCursorAtEnd("")
                    engineUrlState.setTextAndPlaceCursorAtEnd("")
                    engineTagState.setTextAndPlaceCursorAtEnd("")
                    engineIconPathDraft = ""
                }
            },
            onSave = viewModel::saveEngine,
            onDelete = viewModel::deleteEngine,
            onShowNotice = ::showNotice,
        )

        DualFieldCredentialDialog(
            show = showBaiduOcrDialog,
            backdrop = activeBackdrop,
            title = "百度 OCR API 配置",
            summary = "填入百度智能云文字识别应用的 API Key 与 Secret Key",
            firstLabel = "API Key",
            secondLabel = "Secret Key",
            firstState = baiduKeyState,
            secondState = baiduSecretState,
            onDismiss = { showBaiduOcrDialog = false },
            onSave = { key, secret ->
                viewModel.updateOcrConfig { it.copy(baiduApiKey = key, baiduSecretKey = secret) }
                showBaiduOcrDialog = false
                showNotice("已保存百度 OCR 密钥")
            },
        )

        DualFieldCredentialDialog(
            show = showXunfeiOcrDialog,
            backdrop = activeBackdrop,
            title = "讯飞 OCR API 配置",
            summary = "填入讯飞开放平台印刷文字识别服务的 AppID 与 APIKey",
            firstLabel = "AppID",
            secondLabel = "APIKey",
            firstState = xunfeiAppIdState,
            secondState = xunfeiApiKeyState,
            onDismiss = { showXunfeiOcrDialog = false },
            onSave = { appId, apiKey ->
                viewModel.updateOcrConfig { it.copy(xunfeiAppId = appId, xunfeiApiKey = apiKey) }
                showXunfeiOcrDialog = false
                showNotice("已保存讯飞 OCR 密钥")
            },
        )

        ShortcutEditorDialog(
            show = showShortcutDialog,
            editingShortcutId = editingShortcutId,
            backdrop = activeBackdrop,
            shortcutType = shortcutTypeDraft,
            onShortcutTypeChange = { shortcutTypeDraft = it },
            nameState = shortcutNameState,
            categoryState = shortcutCategoryState,
            pkgState = shortcutPkgState,
            uriState = shortcutUriState,
            shellCommandState = shortcutShellCommandState,
            iconPathDraft = shortcutIconPathDraft,
            onIconPathChange = { shortcutIconPathDraft = it },
            onPickIcon = {
                activeIconTarget = RootIconPickTarget.Shortcut
                showIconPickerSheet = true
            },
            onDismiss = { showShortcutDialog = false },
            onDismissFinished = {
                if (!showShortcutDialog) {
                    editingShortcutId = ""
                    shortcutTypeDraft = ShortcutType.URI
                    shortcutNameState.setTextAndPlaceCursorAtEnd("")
                    shortcutCategoryState.setTextAndPlaceCursorAtEnd("自定义")
                    shortcutPkgState.setTextAndPlaceCursorAtEnd("")
                    shortcutUriState.setTextAndPlaceCursorAtEnd("")
                    shortcutShellCommandState.setTextAndPlaceCursorAtEnd("")
                    shortcutIconPathDraft = ""
                }
            },
            onSave = viewModel::saveShortcut,
            onDelete = viewModel::deleteShortcut,
            onShowNotice = ::showNotice,
        )

        AppQuickActionSheet(
            show = showAppSheet,
            app = selectedAppForSheet?.let { selected ->
                searchState.allAppsIncludingHidden.firstOrNull { it.packageName == selected.packageName } ?: selected
            },
            appUsageStatus = searchState.appUsageStatus,
            shortcuts = settings.shortcuts,
            wheelSlotCount = settings.wheelSlots.size,
            backdrop = activeBackdrop,
            onDismiss = { showAppSheet = false },
            onDismissFinished = { if (!showAppSheet) selectedAppForSheet = null },
            onLaunchShortcut = { sc ->
                viewModel.launchShortcutAsync(sc) { result -> showShortcutResult(sc, result) }
            },
            onTogglePin = { app -> viewModel.togglePinApp(app.packageName) },
            onToggleHide = { app -> viewModel.toggleHideApp(app.packageName) },
            onAddToWheel = viewModel::addWheelSlot,
            onToggleFreeze = { app ->
                if (app.isFrozen) {
                    viewModel.launchApp(app.packageName) { launched, _ ->
                        showNotice(
                            if (launched) "已通过 Root 解冻并打开「${app.label}」" else "解冻失败：请授予 Root 权限",
                        )
                    }
                } else {
                    viewModel.toggleFreezeApp(app.packageName, currentlyFrozen = false) { ok ->
                        showNotice(
                            if (ok) "已通过 Root 冻结「${app.label}」" else "冻结失败：请授予 Root 权限",
                        )
                    }
                }
            },
            onLaunchFreeform = { app ->
                viewModel.launchAppInFreeform(app.packageName) { launched ->
                    if (!launched) showNotice("无法启动「${app.label}」")
                }
            },
            onOpenDetails = { app -> viewModel.repository.openAppDetails(app.packageName) },
            onShowNotice = ::showNotice,
        )

        AppManagerSheet(
            show = showAppManagerSheet,
            allApps = searchState.allAppsIncludingHidden,
            backdrop = activeBackdrop,
            onDismiss = { showAppManagerSheet = false },
            onTogglePinApp = viewModel::togglePinApp,
            onToggleHideApp = viewModel::toggleHideApp,
            onCommitPinnedAppsOrder = viewModel::setPinnedAppOrder,
        )

        // Visual 2-mode Shortcut Creator Sheet (Open Webpage / Root Shell)
        ShortcutCreatorSheet(
            show = showShortcutCreatorSheet,
            backdrop = activeBackdrop,
            onDismiss = { showShortcutCreatorSheet = false },
            onAddShortcut = viewModel::saveShortcut,
            onTestShortcut = { shortcut ->
                viewModel.launchShortcutAsync(shortcut, recordUse = false) { result ->
                    showShortcutResult(shortcut, result)
                }
            },
            onShowNotice = { msg -> showNotice(msg) },
        )

        // Radial Pie Wheel Editor Sheet
        WheelEditorSheet(
            show = showWheelEditorSheet,
            backdrop = activeBackdrop,
            slots = settings.wheelSlots,
            engines = remember(settings.engines, settings.pinnedEngineIds, settings.engineUsageCounts) {
                settings.sortedEngines()
            },
            allApps = searchState.allAppsIncludingHidden,
            shortcuts = settings.shortcuts,
            onDismiss = { showWheelEditorSheet = false },
            onAddSlot = viewModel::addWheelSlot,
            onRemoveSlot = viewModel::removeWheelSlot,
            onCommitSlotsOrder = viewModel::setWheelSlotsOrder,
            onRequestSlotIcon = { slot ->
                activeIconTarget = RootIconPickTarget.WheelSlot(slot.id, slot.customIconPath.isNotBlank())
                showIconPickerSheet = true
            },
            onAddChild = viewModel::addWheelChild,
            onRemoveChild = viewModel::removeWheelChild,
            onCommitChildrenOrder = viewModel::setWheelChildrenOrder,
            onRequestChildIcon = { parentId, child ->
                activeIconTarget = RootIconPickTarget.WheelChild(parentId, child.id, child.customIconPath.isNotBlank())
                showIconPickerSheet = true
            },
            onResetDefault = viewModel::resetDefaultWheelSlots,
            onShowNotice = { msg -> showNotice(msg) },
        )

        // Unified Icon Picker Sheet (direct gallery pick + full Miuix Icons & Lucide library)
        val currentIconHasCustom = when (val t = activeIconTarget) {
            RootIconPickTarget.Engine -> engineIconPathDraft.isNotBlank()
            RootIconPickTarget.Shortcut -> shortcutIconPathDraft.isNotBlank()
            is RootIconPickTarget.WheelSlot -> t.hasCustom
            is RootIconPickTarget.WheelChild -> t.hasCustom
            null -> false
        }
        IconPickerSheet(
            show = showIconPickerSheet,
            backdrop = activeBackdrop,
            iconStorageKey = iconKeyFor(activeIconTarget),
            hasCustomIcon = currentIconHasCustom,
            onDismiss = { showIconPickerSheet = false },
            onPickFromGallery = {
                galleryIconPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onResetDefault = {
                activeIconTarget?.let { applyPickedIconPath(it, "") }
            },
            onIconSaved = { path ->
                activeIconTarget?.let { applyPickedIconPath(it, path) }
            },
        )
    }
}

private sealed interface RootIconPickTarget {
    data object Engine : RootIconPickTarget
    data object Shortcut : RootIconPickTarget
    data class WheelSlot(val slotId: String, val hasCustom: Boolean) : RootIconPickTarget
    data class WheelChild(val parentId: String, val childId: String, val hasCustom: Boolean) : RootIconPickTarget
}
