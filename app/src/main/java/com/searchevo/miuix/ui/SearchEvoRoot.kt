package com.searchevo.miuix.ui

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.searchevo.miuix.R
import com.searchevo.miuix.ScreenContentActivity
import com.searchevo.miuix.ScreenOcrActivity
import com.searchevo.miuix.data.ActionRouter
import com.searchevo.miuix.data.AppShortcutItem
import com.searchevo.miuix.data.IconStorage
import com.searchevo.miuix.data.LocalSearchIndex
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
import com.searchevo.miuix.ui.components.AppManagerSheet
import com.searchevo.miuix.ui.components.DualFieldCredentialDialog
import com.searchevo.miuix.ui.components.EngineEditorDialog
import com.searchevo.miuix.ui.components.IconPickerSheet
import com.searchevo.miuix.ui.components.ShortcutCreatorSheet
import com.searchevo.miuix.ui.components.ShortcutEditorDialog
import com.searchevo.miuix.ui.components.WheelCenterPickerSheet
import com.searchevo.miuix.ui.components.WheelEditorSheet
import com.searchevo.miuix.ui.screens.SearchScreen
import com.searchevo.miuix.ui.screens.SettingsScreen
import com.searchevo.miuix.ui.screens.ShortcutsScreen
import com.searchevo.miuix.ui.screens.ToolsScreen
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarDuration
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.utils.springAnimateToPage
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@Composable
fun SearchEvoRoot(
    viewModel: SearchEvoViewModel,
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val searchState by viewModel.searchState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val mainPagerState = rememberPagerState(pageCount = { 4 })
    val selectedTab = mainPagerState.currentPage
    val activeBackdrop = if (settings.enableGlassBlur && isRuntimeShaderSupported()) rememberLayerBackdrop() else null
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

    // One editor at a time. The icon picker suspends its owner without discarding the draft.
    var panel by rememberSaveable { mutableStateOf<RootPanel?>(null) }
    var exitingPanel by remember { mutableStateOf<RootPanel?>(null) }
    var editingEngineId by rememberSaveable { mutableStateOf("") }
    val engineNameState = rememberTextFieldState()
    val engineUrlState = rememberTextFieldState()
    val engineTagState = rememberTextFieldState()
    var engineIconPathDraft by rememberSaveable { mutableStateOf("") }

    var editingShortcutId by rememberSaveable { mutableStateOf("") }
    var shortcutTypeDraft by rememberSaveable { mutableStateOf(ShortcutType.URI) }
    val shortcutNameState = rememberTextFieldState()
    val shortcutCategoryState = rememberTextFieldState("自定义")
    val shortcutPkgState = rememberTextFieldState()
    val shortcutUriState = rememberTextFieldState()
    val shortcutShellCommandState = rememberTextFieldState()
    var shortcutIconPathDraft by rememberSaveable { mutableStateOf("") }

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
        val feedback = result.resolveFeedback(label = shortcut.name, isShell = shortcut.isShellShortcut) ?: return
        if (feedback.isCustomToast) {
            Toast.makeText(
                context.applicationContext,
                feedback.message,
                if (feedback.isLong) Toast.LENGTH_LONG else Toast.LENGTH_SHORT,
            ).show()
        } else {
            showNotice(feedback.message, long = feedback.isLong)
        }
    }

    var showIconPickerSheet by remember { mutableStateOf(false) }
    var iconRequest by remember { mutableStateOf<IconRequest?>(null) }
    val activeIconTarget = iconRequest?.target

    fun closePanel(owner: RootPanel): Boolean {
        if (panel != owner || showIconPickerSheet) return false
        exitingPanel = owner
        panel = null
        iconRequest = null
        return true
    }

    fun finishExit(owner: RootPanel) {
        if (exitingPanel == owner) exitingPanel = null
    }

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

    fun pickIcon(target: RootIconPickTarget) {
        val key = when (target) {
            RootIconPickTarget.Engine -> "engine_${editingEngineId.ifBlank { engineNameState.text.toString() }}"
            RootIconPickTarget.Shortcut -> "shortcut_${editingShortcutId.ifBlank { shortcutNameState.text.toString() }}"
            is RootIconPickTarget.WheelSlot -> "wheel_${target.slotId}"
            is RootIconPickTarget.WheelChild -> "wheel_child_${target.childId}"
        }
        iconRequest = IconRequest(target, key)
        showIconPickerSheet = true
    }

    var galleryRequest by remember { mutableStateOf<IconRequest?>(null) }
    val galleryIconPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val request = galleryRequest
        galleryRequest = null
        if (uri != null && request != null && request === iconRequest) {
            uiScope.launch {
                val path = IconStorage.saveIconFromUri(context, uri, request.key)
                if (request !== iconRequest) return@launch
                if (path != null) applyPickedIconPath(request.target, path) else showNotice("无法读取所选图片")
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

    val appMenu = remember { SearchAppMenuState() }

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

    // The sheet handles Back while shown. A second Back during exit must not leave the page.
    val hasAnyPopup = panel != null || exitingPanel != null || showIconPickerSheet || appMenu.selected != null
    BackHandler(enabled = exitingPanel != null) {}

    BackHandler(enabled = !hasAnyPopup && (selectedTab != 0 || searchState.query.isNotEmpty())) {
        if (selectedTab == 0 && searchState.query.isNotEmpty()) {
            viewModel.setQuery("")
        } else {
            uiScope.launch(start = CoroutineStart.UNDISPATCHED) { mainPagerState.springAnimateToPage(0) }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(state = snackbarHostState) },
    ) { _ ->
        SearchPageFrame(
            pager = mainPagerState,
            pageBackdrop = activeBackdrop,
            modal = hasAnyPopup,
            onScan = { viewModel.launchScanner() },
            onQuickSearch = { ActionRouter.openOverlaySearch(context, delayMs = 0L) },
        ) { page, innerPadding, listState, scrollBehavior ->
            when (page) {
                0 -> SearchScreen(
                    state = searchState,
                    queryField = viewModel.queryField,
                    settings = settings,
                    filterTabs = searchFilterTabs,
                    onSelectFilter = viewModel::setFilter,
                    topPadding = innerPadding.calculateTopPadding(),
                    bottomPadding = innerPadding.calculateBottomPadding(),
                    scrollBehavior = scrollBehavior,
                    listState = listState,
                    onQueryChange = viewModel::setQuery,
                    onShowNotice = { msg -> showNotice(msg) },
                    onLaunchApp = { app ->
                        viewModel.launchApp(app.packageName) { launched, wasFrozen ->
                            if (wasFrozen) {
                                showNotice(
                                    if (launched) "已解冻并启动「${app.label}」" else "解冻失败：请授权 Root 或 Shizuku",
                                )
                            } else if (!launched) {
                                showNotice("无法启动「${app.label}」")
                            }
                        }
                    },
                    onLongPressApp = { app -> if (panel == null) appMenu.open(app) },
                    onOpenAppManager = { panel = RootPanel.AppManager },
                    onLaunchShortcut = { sc ->
                        viewModel.launchShortcutAsync(sc) { result -> showShortcutResult(sc, result) }
                    },
                    onSearchEngine = viewModel::searchWithEngine,
                    onOpenUrl = { url ->
                        if (!viewModel.repository.openUrl(url, settings.useCustomTabs)) {
                            showNotice(context.getString(R.string.open_url_failed))
                        }
                    },
                    onLaunchCopyDirect = { match ->
                        if (!viewModel.launchCopyDirect(match)) {
                            showNotice("无法打开「${match.appName}」")
                        }
                    },
                    onDialPhone = { phone ->
                        if (viewModel.repository.dialPhone(phone)) {
                            val matched = searchState.contacts.firstOrNull { it.phone == phone || phone in it.extraPhones }
                            if (matched != null) viewModel.recordContactUse(matched.id)
                        } else showNotice(context.getString(R.string.dial_unavailable))
                    },
                    onComposeSms = { phone ->
                        if (!viewModel.repository.composeSms(phone)) showNotice(context.getString(R.string.sms_unavailable))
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
                    apps = searchState.allAppsIncludingHidden,
                    isScanningShortcuts = searchState.isScanningShortcuts,
                    topPadding = innerPadding.calculateTopPadding(),
                    bottomPadding = innerPadding.calculateBottomPadding(),
                    scrollBehavior = scrollBehavior,
                    listState = listState,
                    backdrop = activeBackdrop,
                    onOpenWheelEditor = { panel = RootPanel.Wheel },
                    onAddEngine = {
                        editingEngineId = ""
                        engineNameState.setTextAndPlaceCursorAtEnd("")
                        engineUrlState.setTextAndPlaceCursorAtEnd("https://www.baidu.com/s?wd={query}")
                        engineTagState.setTextAndPlaceCursorAtEnd("")
                        engineIconPathDraft = ""
                        panel = RootPanel.Engine
                    },
                    onEditEngine = { eng ->
                        editingEngineId = eng.id
                        engineNameState.setTextAndPlaceCursorAtEnd(eng.name)
                        engineUrlState.setTextAndPlaceCursorAtEnd(eng.urlTemplate)
                        engineTagState.setTextAndPlaceCursorAtEnd(eng.tag)
                        engineIconPathDraft = eng.customIconPath
                        panel = RootPanel.Engine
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
                            settings.wheelSlots.size >= WheelSlotItem.MAX_WHEEL_SLOTS -> showNotice(context.getString(R.string.wheel_limit, WheelSlotItem.MAX_WHEEL_SLOTS))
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
                    onOpenShortcutCreator = { panel = RootPanel.CreateShortcut },
                    onEditShortcut = { sc ->
                        editingShortcutId = sc.id
                        shortcutTypeDraft = sc.type
                        shortcutNameState.setTextAndPlaceCursorAtEnd(sc.name)
                        shortcutCategoryState.setTextAndPlaceCursorAtEnd(sc.category)
                        shortcutPkgState.setTextAndPlaceCursorAtEnd(sc.packageName)
                        shortcutUriState.setTextAndPlaceCursorAtEnd(sc.uri)
                        shortcutShellCommandState.setTextAndPlaceCursorAtEnd(sc.shellCommand)
                        shortcutIconPathDraft = sc.customIconPath
                        panel = RootPanel.Shortcut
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
                            settings.wheelSlots.size >= WheelSlotItem.MAX_WHEEL_SLOTS -> showNotice(context.getString(R.string.wheel_limit, WheelSlotItem.MAX_WHEEL_SLOTS))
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
                    scrollBehavior = scrollBehavior,
                    listState = listState,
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
                    scrollBehavior = scrollBehavior,
                    listState = listState,
                    onSelectTheme = viewModel::setThemeMode,
                    onToggleGlassBlur = viewModel::setEnableGlassBlur,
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
                        val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmm"))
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
                    onOpenAppManager = { panel = RootPanel.AppManager },
                    appUsageStatus = searchState.appUsageStatus,
                    onOpenUsageAccess = {
                        if (!LocalSearchIndex.openUsageAccessSettings(context)) {
                            showNotice(context.getString(R.string.settings_app_usage_unavailable))
                        }
                    },
                    onOpenWheelEditor = { panel = RootPanel.Wheel },
                    onOpenWheelCenterPicker = { panel = RootPanel.WheelCenter },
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
                    onOpenBaiduOcrDialog = { panel = RootPanel.BaiduOcr },
                    onOpenXunfeiOcrDialog = { panel = RootPanel.XunfeiOcr },
                    onShowNotice = { msg -> showNotice(msg, long = true) },
                )
            }
        }

        // The picker temporarily replaces its editor. Keep the logical session and draft alive.
        EngineEditorDialog(
            show = panel == RootPanel.Engine && !showIconPickerSheet,
            editingEngineId = editingEngineId,
            engines = settings.engines,
            backdrop = activeBackdrop,
            nameState = engineNameState,
            urlState = engineUrlState,
            tagState = engineTagState,
            iconPathDraft = engineIconPathDraft,
            onIconPathChange = { engineIconPathDraft = it },
            onPickIcon = { pickIcon(RootIconPickTarget.Engine) },
            onDismiss = { closePanel(RootPanel.Engine) },
            onDismissFinished = {
                finishExit(RootPanel.Engine)
                if (panel != RootPanel.Engine) {
                    editingEngineId = ""
                    engineNameState.setTextAndPlaceCursorAtEnd("")
                    engineUrlState.setTextAndPlaceCursorAtEnd("")
                    engineTagState.setTextAndPlaceCursorAtEnd("")
                    engineIconPathDraft = ""
                }
            },
            onSave = { if (closePanel(RootPanel.Engine)) viewModel.saveEngine(it) },
            onDelete = { if (closePanel(RootPanel.Engine)) viewModel.deleteEngine(it) },
            onShowNotice = ::showNotice,
        )

        DualFieldCredentialDialog(
            show = panel == RootPanel.BaiduOcr,
            backdrop = activeBackdrop,
            title = "百度 OCR API 配置",
            summary = "填入百度智能云文字识别应用的 API Key 与 Secret Key",
            firstLabel = "API Key",
            secondLabel = "Secret Key",
            firstValue = settings.ocrConfig.baiduApiKey,
            secondValue = settings.ocrConfig.baiduSecretKey,
            onDismiss = { closePanel(RootPanel.BaiduOcr) },
            onDismissFinished = { finishExit(RootPanel.BaiduOcr) },
            onSave = { key, secret ->
                if (closePanel(RootPanel.BaiduOcr)) {
                    viewModel.updateOcrConfig { it.copy(baiduApiKey = key, baiduSecretKey = secret) }
                    showNotice("已保存百度 OCR 密钥")
                }
            },
        )

        DualFieldCredentialDialog(
            show = panel == RootPanel.XunfeiOcr,
            backdrop = activeBackdrop,
            title = "讯飞 OCR API 配置",
            summary = "填入讯飞开放平台印刷文字识别服务的 AppID 与 APIKey",
            firstLabel = "AppID",
            secondLabel = "APIKey",
            firstValue = settings.ocrConfig.xunfeiAppId,
            secondValue = settings.ocrConfig.xunfeiApiKey,
            onDismiss = { closePanel(RootPanel.XunfeiOcr) },
            onDismissFinished = { finishExit(RootPanel.XunfeiOcr) },
            onSave = { appId, apiKey ->
                if (closePanel(RootPanel.XunfeiOcr)) {
                    viewModel.updateOcrConfig { it.copy(xunfeiAppId = appId, xunfeiApiKey = apiKey) }
                    showNotice("已保存讯飞 OCR 密钥")
                }
            },
        )

        ShortcutEditorDialog(
            show = panel == RootPanel.Shortcut && !showIconPickerSheet,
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
            onPickIcon = { pickIcon(RootIconPickTarget.Shortcut) },
            onDismiss = { closePanel(RootPanel.Shortcut) },
            onDismissFinished = {
                finishExit(RootPanel.Shortcut)
                if (panel != RootPanel.Shortcut) {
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
            onSave = { if (closePanel(RootPanel.Shortcut)) viewModel.saveShortcut(it) },
            onDelete = { if (closePanel(RootPanel.Shortcut)) viewModel.deleteShortcut(it) },
            onShowNotice = ::showNotice,
        )

        SearchAppMenu(
            menu = appMenu,
            viewModel = viewModel,
            searchState = searchState,
            settings = settings,
            backdrop = activeBackdrop,
            onLaunchShortcut = { sc ->
                viewModel.launchShortcutAsync(sc) { result -> showShortcutResult(sc, result) }
            },
            onShowNotice = ::showNotice,
        )

        AppManagerSheet(
            show = panel == RootPanel.AppManager,
            allApps = searchState.allAppsIncludingHidden,
            backdrop = activeBackdrop,
            onDismiss = { closePanel(RootPanel.AppManager) },
            onDismissFinished = { finishExit(RootPanel.AppManager) },
            onTogglePinApp = viewModel::togglePinApp,
            onToggleHideApp = viewModel::toggleHideApp,
            onCommitPinnedAppsOrder = viewModel::setPinnedAppOrder,
        )

        // Visual 2-mode Shortcut Creator Sheet (Open Webpage / Root Shell)
        ShortcutCreatorSheet(
            show = panel == RootPanel.CreateShortcut,
            backdrop = activeBackdrop,
            onDismiss = { closePanel(RootPanel.CreateShortcut) },
            onDismissFinished = { finishExit(RootPanel.CreateShortcut) },
            onAddShortcut = { if (closePanel(RootPanel.CreateShortcut)) viewModel.saveShortcut(it) },
            onTestShortcut = { shortcut ->
                viewModel.launchShortcutAsync(shortcut, recordUse = false) { result ->
                    showShortcutResult(shortcut, result)
                }
            },
            onShowNotice = { msg -> showNotice(msg) },
        )

        // Radial Pie Wheel Editor Sheet
        val sortedEnginesForWheel = remember(settings.engines, settings.pinnedEngineIds, settings.engineUsageCounts) {
            settings.sortedEngines()
        }
        val availableShortcutsForWheel = remember(settings.shortcuts, searchState.allAppsIncludingHidden) {
            settings.shortcuts.filter { sc ->
                sc.isShellShortcut || viewModel.repository.isPackageInstalledOrFrozen(sc.packageName)
            }
        }
        WheelEditorSheet(
            show = panel == RootPanel.Wheel && !showIconPickerSheet,
            backdrop = activeBackdrop,
            slots = settings.wheelSlots,
            engines = sortedEnginesForWheel,
            allApps = searchState.allAppsIncludingHidden,
            shortcuts = availableShortcutsForWheel,
            onDismiss = { closePanel(RootPanel.Wheel) },
            onDismissFinished = { finishExit(RootPanel.Wheel) },
            onAddSlot = viewModel::addWheelSlot,
            onRemoveSlot = viewModel::removeWheelSlot,
            onCommitSlotsOrder = viewModel::setWheelSlotsOrder,
            onRequestSlotIcon = { slot ->
                pickIcon(RootIconPickTarget.WheelSlot(slot.id, slot.customIconPath.isNotBlank()))
            },
            onAddChild = viewModel::addWheelChild,
            onRemoveChild = viewModel::removeWheelChild,
            onCommitChildrenOrder = viewModel::setWheelChildrenOrder,
            onRequestChildIcon = { parentId, child ->
                pickIcon(RootIconPickTarget.WheelChild(parentId, child.id, child.customIconPath.isNotBlank()))
            },
            onResetDefault = viewModel::resetDefaultWheelSlots,
            onShowNotice = { msg -> showNotice(msg) },
        )

        WheelCenterPickerSheet(
            show = panel == RootPanel.WheelCenter,
            backdrop = activeBackdrop,
            currentSlot = settings.edgeConfig.effectiveWheelCenterSlot,
            isCustom = settings.edgeConfig.hasCustomWheelCenterSlot,
            engines = sortedEnginesForWheel,
            allApps = searchState.allAppsIncludingHidden,
            shortcuts = availableShortcutsForWheel,
            onDismiss = { closePanel(RootPanel.WheelCenter) },
            onDismissFinished = { finishExit(RootPanel.WheelCenter) },
            onSelectSlot = { slot ->
                if (closePanel(RootPanel.WheelCenter)) {
                    viewModel.updateEdgeConfig { it.copy(wheelCenterSlot = slot.copy(id = "wheel_center", children = emptyList())) }
                }
            },
            onResetDefault = {
                if (closePanel(RootPanel.WheelCenter)) {
                    viewModel.updateEdgeConfig { it.copy(wheelCenterSlot = null) }
                }
            },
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
            iconStorageKey = iconRequest?.key ?: "custom",
            hasCustomIcon = currentIconHasCustom,
            onDismiss = { showIconPickerSheet = false },
            onPickFromGallery = {
                galleryRequest = iconRequest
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

private enum class RootPanel { AppManager, Engine, Shortcut, CreateShortcut, Wheel, WheelCenter, BaiduOcr, XunfeiOcr }

private class IconRequest(val target: RootIconPickTarget, val key: String)

private sealed interface RootIconPickTarget {
    data object Engine : RootIconPickTarget
    data object Shortcut : RootIconPickTarget
    data class WheelSlot(val slotId: String, val hasCustom: Boolean) : RootIconPickTarget
    data class WheelChild(val parentId: String, val childId: String, val hasCustom: Boolean) : RootIconPickTarget
}
