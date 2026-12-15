package com.searchevo.miuix.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.searchevo.miuix.BuildConfig
import com.searchevo.miuix.R
import com.searchevo.miuix.data.AppUsageStatus
import com.searchevo.miuix.data.EdgeConfig
import com.searchevo.miuix.data.EdgeTriggerAction
import com.searchevo.miuix.data.EdgeTriggerMode
import com.searchevo.miuix.data.ItemDisplayMode
import com.searchevo.miuix.data.OcrConfig
import com.searchevo.miuix.data.OcrEngineOption
import com.searchevo.miuix.data.OcrModeOption
import com.searchevo.miuix.data.OcrModelProfileOption
import com.searchevo.miuix.data.OverlayBackgroundBlurMode
import com.searchevo.miuix.data.OverlayBlurPreset
import com.searchevo.miuix.data.OverlayStrokeStyle
import com.searchevo.miuix.data.SearchSectionType
import com.searchevo.miuix.data.SuggestionSourceOption
import com.searchevo.miuix.data.ThemeModeOption
import com.searchevo.miuix.data.UserSettings
import com.searchevo.miuix.ocr.CopyEvoOcrEngine
import com.searchevo.miuix.ocr.OnlineOcrEngines
import com.searchevo.miuix.service.EdgeOverlayService
import com.searchevo.miuix.service.EvoAccessibilityService
import com.searchevo.miuix.ui.components.EvoIcons
import com.searchevo.miuix.ui.components.EvoSymbolIcon
import com.searchevo.miuix.ui.components.ReorderModeTogglePill
import com.searchevo.miuix.ui.components.SmoothReorderColumn
import top.yukonga.miuix.kmp.anim.folmeSpring
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SliderDefaults
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.glass.GlassMotion
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Link
import top.yukonga.miuix.kmp.icon.symbol.Scan
import top.yukonga.miuix.kmp.icon.symbol.SmallWindow
import top.yukonga.miuix.kmp.icon.symbol.ToggleControlShortcut
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SliderPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Clean, calm HyperOS / MIUIX 0.9.5-rc05 Settings Screen:
 * - Strict 12.dp Card gutter + 16.dp inner content = 28.dp visual rail matching SmallTitle & TopAppBar.
 * - Logical grouping: Appearance -> Quick Search Glass -> Pie Wheel -> Edge Trigger -> Search & Drag Order -> Integrations & Backup -> OCR -> System.
 * - 120fps continuous Drag-to-Reorder (`SmoothReorderColumn`) for Search Sections.
 */
@Composable
fun SettingsScreen(
    settings: UserSettings,
    backdrop: Backdrop?,
    isXiaomiScannerInstalled: Boolean,
    totalBrowserCount: Int,
    isSyncingBrowser: Boolean,
    lastBrowserSyncNotice: String,
    isScanningShortcuts: Boolean = false,
    lastShortcutScanNotice: String = "",
    topPadding: Dp,
    bottomPadding: Dp,
    scrollBehavior: ScrollBehavior,
    onSelectTheme: (ThemeModeOption) -> Unit,
    onToggleGlassBlur: (Boolean) -> Unit,
    onSelectOverlayBgBlurMode: (OverlayBackgroundBlurMode) -> Unit,
    onChangeOverlayBlurRadius: (Int) -> Unit,
    onSelectOverlayBlurPreset: (OverlayBlurPreset) -> Unit,
    onSelectOverlayStrokeStyle: (OverlayStrokeStyle) -> Unit,
    onTogglePreferXiaomiScanner: (Boolean) -> Unit,
    onToggleRootBrowserSync: (Boolean) -> Unit,
    onScanLauncherShortcuts: () -> Unit = {},
    onSyncBrowserNow: () -> Unit,
    onClearBrowserCache: () -> Unit,
    onImportBackup: () -> Unit,
    onExportBackup: () -> Unit,
    onToggleSection: (SearchSectionType, Boolean) -> Unit,
    onCommitSectionOrder: (List<SearchSectionType>) -> Unit,
    onToggleCalc: (Boolean) -> Unit,
    onToggleClipboardHint: (Boolean) -> Unit,
    onToggleCustomTabs: (Boolean) -> Unit,
    onToggleEnterOpensFirst: (Boolean) -> Unit,
    onToggleExitAfterCopy: (Boolean) -> Unit,
    onSelectSuggestionSource: (SuggestionSourceOption) -> Unit,
    onSelectEngineDisplayMode: (ItemDisplayMode) -> Unit,
    onSelectWheelDisplayMode: (ItemDisplayMode) -> Unit,
    onChangeGridColumns: (Int) -> Unit,
    onChangeHomeAppCount: (Int) -> Unit,
    onOpenAppManager: () -> Unit,
    appUsageStatus: AppUsageStatus,
    onOpenUsageAccess: () -> Unit,
    onOpenWheelEditor: () -> Unit,
    onUpdateEdge: ((EdgeConfig) -> EdgeConfig) -> Unit,
    onUpdateOcr: ((OcrConfig) -> OcrConfig) -> Unit,
    ocrModelRevision: Int,
    onImportOcrModelZip: () -> Unit,
    onClearImportedOcrModels: () -> Unit,
    onOpenBaiduOcrDialog: () -> Unit,
    onOpenXunfeiOcrDialog: () -> Unit,
    onShowNotice: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val accRunning by EvoAccessibilityService.isRunning.collectAsStateWithLifecycle()
    val overlayRunning by EdgeOverlayService.isRunning.collectAsStateWithLifecycle()
    val canDrawOverlay = Settings.canDrawOverlays(context)
    val shaderSupported = remember { isRuntimeShaderSupported() }

    val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ ->
        if (Settings.canDrawOverlays(context) && !EvoAccessibilityService.isRunning.value) {
            EdgeOverlayService.start(context)
        }
    }

    val lastSyncLabel = remember(settings.lastBrowserSyncTime) {
        if (settings.lastBrowserSyncTime <= 0L) "尚未同步"
        else SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(settings.lastBrowserSyncTime))
    }

    val themeLabels = remember { listOf("跟随系统", "浅色", "深色", "动态取色") }
    val overlayBgBlurLabels = remember { OverlayBackgroundBlurMode.entries.map { it.label } }
    val overlayPresetLabels = remember { OverlayBlurPreset.entries.map { it.label } }
    val overlayStrokeLabels = remember { OverlayStrokeStyle.entries.map { it.label } }
    val suggestionLabels = remember { SuggestionSourceOption.entries.map { it.label } }
    val displayModeLabels = remember { ItemDisplayMode.entries.map { it.label } }
    val triggerModeLabels = remember { EdgeTriggerMode.entries.map { it.label } }
    val actionLabels = remember { EdgeTriggerAction.entries.map { it.label } }
    val availableOcrEngines = remember {
        OcrEngineOption.entries.filter { it != OcrEngineOption.PADDLE_OFFLINE || BuildConfig.HAS_EMBEDDED_PADDLE_OCR }
    }
    val ocrEngineLabels = remember(availableOcrEngines) { availableOcrEngines.map { it.label } }
    val ocrProfileLabels = remember(ocrModelRevision) {
        val tinyTag = if (CopyEvoOcrEngine.hasImportedModel(context, OcrModelProfileOption.LITE)) {
            "外置"
        } else if (BuildConfig.HAS_TINY_MODEL) {
            "内置"
        } else {
            "未导入"
        }
        val smallTag = if (CopyEvoOcrEngine.hasImportedModel(context, OcrModelProfileOption.STANDARD)) {
            "外置"
        } else if (BuildConfig.HAS_SMALL_MODEL) {
            "内置"
        } else {
            "未导入"
        }
        listOf(
            "Tiny ($tinyTag)",
            "Small ($smallTag)",
        )
    }
    val ocrModeLabels = remember { OcrModeOption.entries.map { it.label } }
    val ocrModelSummary = remember(ocrModelRevision) { CopyEvoOcrEngine.modelStatusSummary(context) }
    val hasImportedModelFiles = remember(ocrModelRevision) {
        CopyEvoOcrEngine.hasImportedModel(context, OcrModelProfileOption.LITE) ||
            CopyEvoOcrEngine.hasImportedModel(context, OcrModelProfileOption.STANDARD)
    }
    val copyEvoInstalled = remember { OnlineOcrEngines.isCopyEvoInstalled(context) }
    var isReorderingSections by remember { mutableStateOf(false) }

    val edge = settings.edgeConfig
    val ocr = settings.ocrConfig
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
            // === STATUS OVERVIEW ===
            item(key = "status_dashboard", contentType = "dashboard") {
                Card(modifier = cardModifier) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatusChip(
                            symbol = MiuixIcons.Symbol.ToggleControlShortcut,
                            label = "无障碍",
                            value = if (accRunning) "运行中" else "未开启",
                            active = accRunning,
                            onClick = { EvoAccessibilityService.openAccessibilitySettings(context) },
                            modifier = Modifier.weight(1f),
                        )
                        StatusChip(
                            symbol = MiuixIcons.Symbol.SmallWindow,
                            label = "悬浮边栏",
                            value = if (edge.overlayEnabled) "已启用" else "已关闭",
                            active = edge.overlayEnabled,
                            onClick = { onUpdateEdge { it.copy(overlayEnabled = !it.overlayEnabled) } },
                            modifier = Modifier.weight(1f),
                        )
                        StatusChip(
                            symbol = MiuixIcons.Symbol.Scan,
                            label = "小米扫码",
                            value = if (isXiaomiScannerInstalled && settings.preferXiaomiScanner) "已接入" else "内置",
                            active = isXiaomiScannerInstalled && settings.preferXiaomiScanner,
                            onClick = { onTogglePreferXiaomiScanner(!settings.preferXiaomiScanner) },
                            modifier = Modifier.weight(1f),
                        )
                        StatusChip(
                            symbol = MiuixIcons.Symbol.Link,
                            label = "网页索引",
                            value = if (totalBrowserCount > 0) "${totalBrowserCount}条" else "未同步",
                            active = totalBrowserCount > 0,
                            onClick = onSyncBrowserNow,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // === 1. UNIFIED APPEARANCE & LIQUID GLASS (MAIN + QUICK SEARCH + PIE WHEEL) ===
            item(key = "appearance_title", contentType = "section_header") {
                SmallTitle(text = stringResource(R.string.settings_quick_search_appearance))
            }
            item(key = "appearance_card", contentType = "card") {
                Card(modifier = cardModifier) {
                    GlassDropdownPreference(
                        items = themeLabels,
                        selectedIndex = ThemeModeOption.entries.indexOf(settings.themeMode).coerceAtLeast(0),
                        onSelectedIndexChange = { idx ->
                            ThemeModeOption.entries.getOrNull(idx)?.let(onSelectTheme)
                        },
                        title = "配色主题",
                        backdrop = backdrop,
                    )
                    SwitchPreference(
                        checked = settings.enableGlassBlur,
                        onCheckedChange = onToggleGlassBlur,
                        title = "液态玻璃效果",
                        summary = stringResource(
                            if (shaderSupported) R.string.settings_glass_summary else R.string.settings_glass_fallback_summary,
                        ),
                    )
                    GlassDropdownPreference(
                        items = overlayPresetLabels,
                        selectedIndex = OverlayBlurPreset.entries.indexOf(settings.overlayBlurPreset).coerceAtLeast(0),
                        onSelectedIndexChange = { idx ->
                            OverlayBlurPreset.entries.getOrNull(idx)?.let(onSelectOverlayBlurPreset)
                        },
                        title = "统一玻璃材质",
                        summary = stringResource(R.string.settings_quick_search_material_summary),
                        backdrop = backdrop,
                        enabled = settings.enableGlassBlur,
                    )
                    GlassDropdownPreference(
                        items = overlayStrokeLabels,
                        selectedIndex = OverlayStrokeStyle.entries.indexOf(settings.overlayStrokeStyle).coerceAtLeast(0),
                        onSelectedIndexChange = { idx ->
                            OverlayStrokeStyle.entries.getOrNull(idx)?.let(onSelectOverlayStrokeStyle)
                        },
                        title = "高光描边",
                        summary = stringResource(R.string.settings_quick_search_stroke_summary),
                        backdrop = backdrop,
                        enabled = settings.enableGlassBlur,
                    )
                    GlassDropdownPreference(
                        items = overlayBgBlurLabels,
                        selectedIndex = OverlayBackgroundBlurMode.entries.indexOf(settings.overlayBgBlurMode).coerceAtLeast(0),
                        onSelectedIndexChange = { idx ->
                            OverlayBackgroundBlurMode.entries.getOrNull(idx)?.let(onSelectOverlayBgBlurMode)
                        },
                        title = "浮层背景模糊",
                        summary = stringResource(
                            when (settings.overlayBgBlurMode) {
                                OverlayBackgroundBlurMode.FULL_SCREEN -> R.string.settings_quick_search_blur_full_summary
                                OverlayBackgroundBlurMode.PROGRESSIVE -> R.string.settings_quick_search_blur_progressive_summary
                                OverlayBackgroundBlurMode.NONE -> R.string.settings_quick_search_blur_clear_summary
                            },
                        ),
                        backdrop = backdrop,
                        enabled = settings.enableGlassBlur,
                    )
                    SmoothSliderPreference(
                        value = settings.overlayBlurRadiusDp.toFloat(),
                        onValueCommit = { onChangeOverlayBlurRadius(it.roundToInt()) },
                        title = "模糊半径",
                        summary = stringResource(R.string.settings_quick_search_radius_summary),
                        valueText = { "R=${it.roundToInt()} dp" },
                        valueRange = 10f..80f,
                        enabled = settings.enableGlassBlur,
                    )
                }
            }

            // === 2. EDGE GESTURES & PIE WHEEL ===
            item(key = "edge_wheel_title", contentType = "section_header") {
                SmallTitle(text = "边缘手势与扇形轮盘")
            }
            item(key = "edge_card", contentType = "card") {
                Card(modifier = cardModifier) {
                    SwitchPreference(
                        checked = edge.overlayEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) {
                                if (!canDrawOverlay && !accRunning) {
                                    onShowNotice("请先开启「无障碍服务」或授予悬浮窗权限")
                                    EvoAccessibilityService.openAccessibilitySettings(context)
                                    return@SwitchPreference
                                }
                                onUpdateEdge { it.copy(overlayEnabled = true) }
                                if (canDrawOverlay && !accRunning) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                    ) {
                                        notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        EdgeOverlayService.start(context)
                                    }
                                }
                            } else {
                                onUpdateEdge { it.copy(overlayEnabled = false, previewVisible = false) }
                                EdgeOverlayService.stop(context)
                            }
                        },
                        title = "边缘触发区",
                        summary = when {
                            accRunning && edge.overlayEnabled -> "无障碍运行中"
                            overlayRunning -> "悬浮窗运行中"
                            !canDrawOverlay && !accRunning -> stringResource(R.string.settings_edge_permission_summary)
                            else -> null
                        },
                    )
                    GlassDropdownPreference(
                        items = triggerModeLabels,
                        selectedIndex = EdgeTriggerMode.entries.indexOf(edge.triggerMode).coerceAtLeast(0),
                        onSelectedIndexChange = { idx ->
                            EdgeTriggerMode.entries.getOrNull(idx)?.let { mode ->
                                onUpdateEdge { it.copy(triggerMode = mode) }
                            }
                        },
                        title = "触发模式",
                        summary = stringResource(
                            when (edge.triggerMode) {
                                EdgeTriggerMode.PIE_WHEEL -> R.string.settings_edge_wheel_summary
                                EdgeTriggerMode.DIRECT_SWIPE -> R.string.settings_edge_swipe_summary
                            },
                        ),
                        backdrop = backdrop,
                        enabled = edge.overlayEnabled,
                    )
                    AnimatedVisibility(
                        visible = edge.triggerMode == EdgeTriggerMode.DIRECT_SWIPE,
                        enter = fadeIn(GlassMotion.fadeIn()) + expandVertically(folmeSpring(0.88f, 0.30f)),
                        exit = fadeOut(GlassMotion.fadeOut()) + shrinkVertically(folmeSpring(0.88f, 0.30f)),
                    ) {
                        Column {
                            GlassDropdownPreference(
                                items = actionLabels,
                                selectedIndex = EdgeTriggerAction.entries.indexOf(edge.shortSwipeAction).coerceAtLeast(0),
                                onSelectedIndexChange = { idx ->
                                    EdgeTriggerAction.entries.getOrNull(idx)?.let { act ->
                                        onUpdateEdge { it.copy(shortSwipeAction = act) }
                                    }
                                },
                                title = "短内滑动作",
                                backdrop = backdrop,
                                enabled = edge.overlayEnabled,
                            )
                            GlassDropdownPreference(
                                items = actionLabels,
                                selectedIndex = EdgeTriggerAction.entries.indexOf(edge.longSwipeAction).coerceAtLeast(0),
                                onSelectedIndexChange = { idx ->
                                    EdgeTriggerAction.entries.getOrNull(idx)?.let { act ->
                                        onUpdateEdge { it.copy(longSwipeAction = act) }
                                    }
                                },
                                title = "长内滑动作",
                                backdrop = backdrop,
                                enabled = edge.overlayEnabled,
                            )
                            GlassDropdownPreference(
                                items = actionLabels,
                                selectedIndex = EdgeTriggerAction.entries.indexOf(edge.swipeUpAction).coerceAtLeast(0),
                                onSelectedIndexChange = { idx ->
                                    EdgeTriggerAction.entries.getOrNull(idx)?.let { act ->
                                        onUpdateEdge { it.copy(swipeUpAction = act) }
                                    }
                                },
                                title = "上滑动作",
                                backdrop = backdrop,
                                enabled = edge.overlayEnabled,
                            )
                            GlassDropdownPreference(
                                items = actionLabels,
                                selectedIndex = EdgeTriggerAction.entries.indexOf(edge.swipeDownAction).coerceAtLeast(0),
                                onSelectedIndexChange = { idx ->
                                    EdgeTriggerAction.entries.getOrNull(idx)?.let { act ->
                                        onUpdateEdge { it.copy(swipeDownAction = act) }
                                    }
                                },
                                title = "下滑动作",
                                backdrop = backdrop,
                                enabled = edge.overlayEnabled,
                            )
                            GlassDropdownPreference(
                                items = actionLabels,
                                selectedIndex = EdgeTriggerAction.entries.indexOf(edge.cornerAction).coerceAtLeast(0),
                                onSelectedIndexChange = { idx ->
                                    EdgeTriggerAction.entries.getOrNull(idx)?.let { act ->
                                        onUpdateEdge { it.copy(cornerAction = act) }
                                    }
                                },
                                title = "角落斜滑动作",
                                backdrop = backdrop,
                                enabled = edge.overlayEnabled,
                            )
                        }
                    }
                    SwitchPreference(
                        checked = edge.leftEdgeEnabled,
                        onCheckedChange = { v -> onUpdateEdge { it.copy(leftEdgeEnabled = v) } },
                        title = "左侧边缘",
                        enabled = edge.overlayEnabled,
                    )
                    SwitchPreference(
                        checked = edge.rightEdgeEnabled,
                        onCheckedChange = { v -> onUpdateEdge { it.copy(rightEdgeEnabled = v) } },
                        title = "右侧边缘",
                        enabled = edge.overlayEnabled,
                    )
                    SwitchPreference(
                        checked = edge.cornerGestureEnabled,
                        onCheckedChange = { v -> onUpdateEdge { it.copy(cornerGestureEnabled = v) } },
                        title = stringResource(R.string.settings_edge_corners),
                        summary = stringResource(
                            if (edge.triggerMode == EdgeTriggerMode.PIE_WHEEL) R.string.settings_edge_corner_wheel_summary
                            else R.string.settings_edge_corners_summary,
                        ),
                        enabled = edge.overlayEnabled,
                    )
                    CornerSizePreferences(edge, onUpdateEdge)
                    SwitchPreference(
                        checked = edge.previewVisible,
                        onCheckedChange = { v -> onUpdateEdge { it.copy(previewVisible = v) } },
                        title = "触发区预览",
                        enabled = edge.overlayEnabled,
                    )
                    SwitchPreference(
                        checked = edge.hyperOsAntiConflict,
                        onCheckedChange = { v -> onUpdateEdge { it.copy(hyperOsAntiConflict = v) } },
                        title = "防侧滑冲突",
                        summary = stringResource(R.string.settings_edge_anti_conflict_summary),
                        enabled = edge.overlayEnabled,
                    )
                    SwitchPreference(
                        checked = edge.hideInLandscape,
                        onCheckedChange = { v -> onUpdateEdge { it.copy(hideInLandscape = v) } },
                        title = "横屏隐藏触发区",
                        enabled = edge.overlayEnabled,
                    )
                    SwitchPreference(
                        checked = edge.allowTapTrigger,
                        onCheckedChange = { v -> onUpdateEdge { it.copy(allowTapTrigger = v) } },
                        title = "轻点呼出",
                        summary = stringResource(R.string.settings_edge_tap_summary),
                        enabled = edge.overlayEnabled,
                    )
                    SwitchPreference(
                        checked = edge.hapticFeedback,
                        onCheckedChange = { v -> onUpdateEdge { it.copy(hapticFeedback = v) } },
                        title = "震动反馈",
                        enabled = edge.overlayEnabled,
                    )
                    SmoothSliderPreference(
                        value = edge.edgeWidthDp.toFloat(),
                        onValueCommit = { v -> onUpdateEdge { it.copy(edgeWidthDp = v.roundToInt()) } },
                        title = "触发条宽度",
                        valueText = { "${it.roundToInt()} dp" },
                        valueRange = 12f..40f,
                        enabled = edge.overlayEnabled,
                    )
                    SmoothSliderPreference(
                        value = edge.edgeHeightDp.toFloat(),
                        onValueCommit = { v -> onUpdateEdge { it.copy(edgeHeightDp = v.roundToInt()) } },
                        title = "触发条高度",
                        valueText = { "${it.roundToInt()} dp" },
                        valueRange = 64f..196f,
                        enabled = edge.overlayEnabled,
                    )
                    SmoothSliderPreference(
                        value = edge.edgeVerticalBias,
                        onValueCommit = { v -> onUpdateEdge { it.copy(edgeVerticalBias = v) } },
                        title = "垂直位置",
                        valueText = { "${(it * 100).roundToInt()}%" },
                        valueRange = 0.08f..0.90f,
                        enabled = edge.overlayEnabled,
                    )
                    SmoothSliderPreference(
                        value = edge.handleAlpha,
                        onValueCommit = { v -> onUpdateEdge { it.copy(handleAlpha = v) } },
                        title = "常态透明度",
                        summary = stringResource(R.string.settings_edge_alpha_summary),
                        valueText = { "${(it * 100).roundToInt()}%" },
                        valueRange = 0f..0.5f,
                        enabled = edge.overlayEnabled,
                    )
                }
            }

            item(key = "pie_card", contentType = "card") {
                val pieEnabled = edge.overlayEnabled && edge.triggerMode == EdgeTriggerMode.PIE_WHEEL
                val sideWheelEnabled = pieEnabled && (edge.leftEdgeEnabled || edge.rightEdgeEnabled)
                Card(modifier = cardModifier) {
                    ArrowPreference(
                        title = "扇区配置",
                        summary = "${settings.wheelSlots.size}/8 个扇区",
                        onClick = onOpenWheelEditor,
                    )
                    GlassDropdownPreference(
                        items = displayModeLabels,
                        selectedIndex = ItemDisplayMode.entries.indexOf(settings.wheelDisplayMode).coerceAtLeast(0),
                        onSelectedIndexChange = { idx ->
                            ItemDisplayMode.entries.getOrNull(idx)?.let(onSelectWheelDisplayMode)
                        },
                        title = "轮盘显示样式",
                        backdrop = backdrop,
                    )
                    SmoothSliderPreference(
                        value = edge.wheelCenterZoneDp.toFloat(),
                        onValueCommit = { v -> onUpdateEdge { it.copy(wheelCenterZoneDp = v.roundToInt()) } },
                        title = "中心快搜区半径",
                        summary = stringResource(R.string.settings_wheel_center_radius_summary),
                        valueText = { "${it.roundToInt()} dp" },
                        valueRange = 48f..116f,
                        enabled = sideWheelEnabled,
                    )
                    SmoothSliderPreference(
                        value = edge.wheelRadiusDp.toFloat(),
                        onValueCommit = { v -> onUpdateEdge { it.copy(wheelRadiusDp = v.roundToInt()) } },
                        title = "外圈半径",
                        summary = stringResource(R.string.settings_wheel_outer_radius_summary),
                        valueText = { "${it.roundToInt()} dp" },
                        valueRange = 110f..240f,
                        enabled = pieEnabled,
                    )
                    SmoothSliderPreference(
                        value = edge.wheelOrbSizeDp.toFloat(),
                        onValueCommit = { v -> onUpdateEdge { it.copy(wheelOrbSizeDp = v.roundToInt()) } },
                        title = "图标大小",
                        valueText = { "${it.roundToInt()} dp" },
                        valueRange = 42f..68f,
                        enabled = pieEnabled,
                    )
                    SmoothSliderPreference(
                        value = edge.wheelTriggerSlopDp.toFloat(),
                        onValueCommit = { v -> onUpdateEdge { it.copy(wheelTriggerSlopDp = v.roundToInt()) } },
                        title = "触发滑距",
                        summary = stringResource(R.string.settings_wheel_slop_summary),
                        valueText = { "${it.roundToInt()} dp" },
                        valueRange = 4f..24f,
                        enabled = sideWheelEnabled,
                    )
                    SwitchPreference(
                        checked = edge.wheelTransparentOrbs,
                        onCheckedChange = { v -> onUpdateEdge { it.copy(wheelTransparentOrbs = v) } },
                        title = "无底悬浮图标",
                        summary = stringResource(R.string.settings_wheel_transparent_summary),
                        enabled = pieEnabled,
                    )
                    SwitchPreference(
                        checked = edge.wheelHideCenterHub,
                        onCheckedChange = { v -> onUpdateEdge { it.copy(wheelHideCenterHub = v) } },
                        title = "隐藏中心球",
                        summary = stringResource(R.string.settings_wheel_center_summary),
                        enabled = pieEnabled,
                    )
                    SwitchPreference(
                        checked = edge.wheelSubmenuEnabled,
                        onCheckedChange = { v -> onUpdateEdge { it.copy(wheelSubmenuEnabled = v) } },
                        title = stringResource(R.string.settings_wheel_submenu_title),
                        summary = stringResource(R.string.settings_wheel_submenu_summary),
                        enabled = pieEnabled,
                    )
                    SmoothSliderPreference(
                        value = edge.wheelSubmenuHoldMs.toFloat(),
                        onValueCommit = { v ->
                            val snapped = ((v / 100f).roundToInt() * 100).coerceIn(EdgeConfig.SUBMENU_HOLD_MS_RANGE)
                            onUpdateEdge { it.copy(wheelSubmenuHoldMs = snapped) }
                        },
                        title = stringResource(R.string.settings_wheel_submenu_hold_title),
                        summary = stringResource(R.string.settings_wheel_submenu_hold_summary),
                        valueText = { v ->
                            val tenths = (v / 100f).roundToInt()
                            String.format(java.util.Locale.US, "%.1f 秒", tenths / 10f)
                        },
                        valueRange = EdgeConfig.SUBMENU_HOLD_MS_RANGE.first.toFloat()..EdgeConfig.SUBMENU_HOLD_MS_RANGE.last.toFloat(),
                        steps = 8,
                        enabled = pieEnabled && edge.wheelSubmenuEnabled,
                    )
                }
            }

            // === 3. SEARCH BEHAVIOR & SECTIONS ===
            item(key = "search_behavior_title", contentType = "section_header") { SmallTitle(text = "搜索与显示") }
            item(key = "search_behavior_card", contentType = "card") {
                Card(modifier = cardModifier) {
                    ArrowPreference(
                        title = "置顶与隐藏应用",
                        summary = "置顶 ${settings.pinnedAppOrder.size} · 隐藏 ${settings.hiddenPackages.size}",
                        onClick = onOpenAppManager,
                    )
                    ArrowPreference(
                        title = stringResource(R.string.settings_app_usage),
                        summary = stringResource(
                            when (appUsageStatus) {
                                AppUsageStatus.NOT_GRANTED -> R.string.settings_app_usage_local
                                AppUsageStatus.NO_DATA -> R.string.settings_app_usage_no_data
                                AppUsageStatus.ACTIVE -> R.string.settings_app_usage_global
                            },
                        ),
                        onClick = onOpenUsageAccess,
                    )
                    SmoothSliderPreference(
                        value = settings.appGridColumns.toFloat(),
                        onValueCommit = { onChangeGridColumns(it.roundToInt()) },
                        title = "首页应用列数",
                        valueText = { "${it.roundToInt()} 列" },
                        valueRange = 4f..6f,
                        steps = 1,
                    )
                    SmoothSliderPreference(
                        value = settings.homeAppCount.toFloat(),
                        onValueCommit = { onChangeHomeAppCount(it.roundToInt()) },
                        title = "首页应用数量",
                        valueText = { "${it.roundToInt()} 个" },
                        valueRange = 8f..30f,
                    )
                    GlassDropdownPreference(
                        items = suggestionLabels,
                        selectedIndex = SuggestionSourceOption.entries.indexOf(settings.suggestionSource).coerceAtLeast(0),
                        onSelectedIndexChange = { idx ->
                            SuggestionSourceOption.entries.getOrNull(idx)?.let(onSelectSuggestionSource)
                        },
                        title = "搜索联想",
                        summary = stringResource(
                            if (settings.suggestionSource == SuggestionSourceOption.OFF) R.string.settings_search_suggestion_local_summary
                            else R.string.settings_search_suggestion_online_summary,
                        ),
                        backdrop = backdrop,
                    )
                    GlassDropdownPreference(
                        items = displayModeLabels,
                        selectedIndex = ItemDisplayMode.entries.indexOf(settings.engineDisplayMode).coerceAtLeast(0),
                        onSelectedIndexChange = { idx ->
                            ItemDisplayMode.entries.getOrNull(idx)?.let(onSelectEngineDisplayMode)
                        },
                        title = "引擎栏样式",
                        summary = stringResource(R.string.settings_search_engines_summary),
                        backdrop = backdrop,
                    )
                    SwitchPreference(
                        checked = settings.useCustomTabs,
                        onCheckedChange = onToggleCustomTabs,
                        title = "应用内打开网页",
                        summary = stringResource(R.string.settings_search_custom_tabs_summary),
                    )
                    SwitchPreference(
                        checked = settings.enableClipboardHint,
                        onCheckedChange = onToggleClipboardHint,
                        title = "剪贴板识别",
                        summary = stringResource(R.string.settings_search_clipboard_summary),
                    )
                    SwitchPreference(
                        checked = settings.enableCalculator,
                        onCheckedChange = onToggleCalc,
                        title = "实时计算",
                        summary = stringResource(R.string.settings_search_calc_summary),
                    )
                    SwitchPreference(
                        checked = settings.enterOpensFirstResult,
                        onCheckedChange = onToggleEnterOpensFirst,
                        title = "回车打开首项",
                        summary = stringResource(R.string.settings_search_enter_first_summary),
                    )
                    SwitchPreference(
                        checked = settings.exitAfterCopy,
                        onCheckedChange = onToggleExitAfterCopy,
                        title = "复制后自动退出",
                        summary = stringResource(R.string.settings_exit_after_copy_summary),
                    )
                }
            }

            item(key = "sections_title", contentType = "section_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    SmallTitle(text = stringResource(R.string.settings_search_source_order))
                    ReorderModeTogglePill(
                        isReordering = isReorderingSections,
                        onToggle = { isReorderingSections = !isReorderingSections },
                        modifier = Modifier.padding(end = 16.dp),
                    )
                }
            }
            item(key = "sections_card", contentType = "card") {
                Card(modifier = cardModifier) {
                    Text(
                        text = stringResource(R.string.settings_sections_caption),
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
                    )
                    SmoothReorderColumn(
                        items = settings.sectionOrder,
                        itemKey = { it.name },
                        reorderEnabled = isReorderingSections,
                        onReorderCommit = onCommitSectionOrder,
                        modifier = Modifier.padding(vertical = 4.dp),
                    ) { sec, _, dragHandle ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = sec.title,
                                style = MiuixTheme.textStyles.headline1,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f),
                            )
                            if (isReorderingSections) {
                                dragHandle()
                            } else {
                                Switch(
                                    checked = sec !in settings.disabledSections,
                                    onCheckedChange = { enabled -> onToggleSection(sec, enabled) },
                                )
                            }
                        }
                    }
                }
            }

            // === 4. SCREEN OCR & QR SCANNER ===
            item(key = "ocr_title", contentType = "section_header") { SmallTitle(text = "识屏与扫码") }
            item(key = "ocr_card", contentType = "card") {
                val isPaddle = ocr.engine == OcrEngineOption.PADDLE_OFFLINE && BuildConfig.HAS_EMBEDDED_PADDLE_OCR
                val isBaidu = ocr.engine == OcrEngineOption.BAIDU_GENERAL || ocr.engine == OcrEngineOption.BAIDU_ACCURATE
                val isXunfei = ocr.engine == OcrEngineOption.XUNFEI_ONLINE
                val isCopyEvo = ocr.engine == OcrEngineOption.COPY_EVO_PLUGIN
                val expandOcrSettings = expandVertically(folmeSpring(0.92f, 0.31f)) + fadeIn(GlassMotion.fadeIn())
                val collapseOcrSettings = shrinkVertically(folmeSpring(0.95f, 0.29f)) + fadeOut(GlassMotion.fadeOut())
                Card(modifier = cardModifier) {
                    SwitchPreference(
                        checked = settings.preferXiaomiScanner,
                        onCheckedChange = onTogglePreferXiaomiScanner,
                        title = "优先小米扫码",
                        summary = if (isXiaomiScannerInstalled) "已检测到小米扫一扫" else "未安装，使用内置扫码",
                    )
                    GlassDropdownPreference(
                        items = ocrEngineLabels,
                        selectedIndex = availableOcrEngines.indexOf(ocr.engine).coerceAtLeast(0),
                        onSelectedIndexChange = { idx ->
                            availableOcrEngines.getOrNull(idx)?.let { eng ->
                                onUpdateOcr { it.copy(engine = eng) }
                            }
                        },
                        title = "屏幕识字引擎",
                        backdrop = backdrop,
                    )
                    AnimatedVisibility(
                        visible = isPaddle,
                        enter = expandOcrSettings,
                        exit = collapseOcrSettings,
                    ) {
                        Column {
                            GlassDropdownPreference(
                                items = ocrProfileLabels,
                                selectedIndex = OcrModelProfileOption.entries.indexOf(ocr.modelProfile).coerceAtLeast(0),
                                onSelectedIndexChange = { idx ->
                                    OcrModelProfileOption.entries.getOrNull(idx)?.let { profile ->
                                        if (!CopyEvoOcrEngine.isProfileAvailable(context, profile)) {
                                            onShowNotice("未检测到 Small 模型文件，识字时将自动回退 Tiny；可点击下方导入 .zip")
                                        }
                                        onUpdateOcr { it.copy(modelProfile = profile) }
                                    }
                                },
                                title = "Paddle 模型",
                                summary = stringResource(R.string.settings_ocr_model_auto_release_summary),
                                backdrop = backdrop,
                            )
                            GlassDropdownPreference(
                                items = ocrModeLabels,
                                selectedIndex = OcrModeOption.entries.indexOf(ocr.mode).coerceAtLeast(0),
                                onSelectedIndexChange = { idx ->
                                    OcrModeOption.entries.getOrNull(idx)?.let { mode ->
                                        onUpdateOcr { it.copy(mode = mode) }
                                    }
                                },
                                title = "识别精度",
                                backdrop = backdrop,
                            )
                            ArrowPreference(
                                title = "导入模型 (.zip)",
                                summary = ocrModelSummary,
                                onClick = onImportOcrModelZip,
                            )
                            if (hasImportedModelFiles) {
                                ArrowPreference(
                                    title = "清除外置模型",
                                    onClick = onClearImportedOcrModels,
                                )
                            }
                        }
                    }
                    AnimatedVisibility(
                        visible = isBaidu,
                        enter = expandOcrSettings,
                        exit = collapseOcrSettings,
                    ) {
                        ArrowPreference(
                            title = "百度 OCR API",
                            summary = if (ocr.baiduApiKey.isNotBlank() && ocr.baiduSecretKey.isNotBlank()) "已配置" else "未配置",
                            onClick = onOpenBaiduOcrDialog,
                        )
                    }
                    AnimatedVisibility(
                        visible = isXunfei,
                        enter = expandOcrSettings,
                        exit = collapseOcrSettings,
                    ) {
                        ArrowPreference(
                            title = "讯飞 OCR API",
                            summary = if (ocr.xunfeiAppId.isNotBlank() && ocr.xunfeiApiKey.isNotBlank()) "已配置" else "未配置",
                            onClick = onOpenXunfeiOcrDialog,
                        )
                    }
                    AnimatedVisibility(
                        visible = isCopyEvo,
                        enter = expandOcrSettings,
                        exit = collapseOcrSettings,
                    ) {
                        BasicComponent(
                            title = "CopyEVO 插件",
                            summary = if (copyEvoInstalled) "已安装" else "未安装",
                        )
                    }
                }
            }

            // === 5. ROOT SYNC, SHORTCUT SCAN & BACKUP ===
            item(key = "integrations_title", contentType = "section_header") { SmallTitle(text = "Root 同步与数据备份") }
            item(key = "integrations_card", contentType = "card") {
                Card(modifier = cardModifier) {
                    SwitchPreference(
                        checked = settings.enableRootBrowserSync,
                        onCheckedChange = onToggleRootBrowserSync,
                        title = stringResource(R.string.settings_root_sync_title),
                        summary = stringResource(R.string.settings_root_sync_summary),
                    )
                    ArrowPreference(
                        title = if (isScanningShortcuts) "正在扫描应用捷径…" else stringResource(R.string.settings_shortcut_scan_title),
                        summary = lastShortcutScanNotice.ifBlank {
                            if (settings.shortcuts.isNotEmpty()) {
                                "已收录 ${settings.shortcuts.size} 项捷径"
                            } else {
                                stringResource(R.string.settings_shortcut_scan_default_summary)
                            }
                        },
                        enabled = !isScanningShortcuts,
                        onClick = onScanLauncherShortcuts,
                    )
                    ArrowPreference(
                        title = if (isSyncingBrowser) "正在同步浏览器…" else "立即同步浏览器",
                        summary = lastBrowserSyncNotice.ifBlank {
                            "$totalBrowserCount 条 · $lastSyncLabel"
                        },
                        enabled = !isSyncingBrowser,
                        onClick = onSyncBrowserNow,
                    )
                    AnimatedVisibility(
                        visible = totalBrowserCount > 0,
                        enter = fadeIn(GlassMotion.fadeIn()) + expandVertically(folmeSpring(0.88f, 0.30f)),
                        exit = fadeOut(GlassMotion.fadeOut()) + shrinkVertically(folmeSpring(0.88f, 0.30f)),
                    ) {
                        ArrowPreference(
                            title = "清除浏览器缓存",
                            onClick = onClearBrowserCache,
                        )
                    }
                    ArrowPreference(
                        title = "导入备份",
                        summary = stringResource(R.string.settings_backup_import_summary),
                        onClick = onImportBackup,
                    )
                    ArrowPreference(
                        title = "导出备份",
                        summary = stringResource(R.string.settings_backup_export_summary),
                        onClick = onExportBackup,
                    )
                }
            }

            // === 6. SYSTEM PERMISSIONS & ABOUT ===
            item(key = "perm_title", contentType = "section_header") { SmallTitle(text = "权限与关于") }
            item(key = "perm_card", contentType = "card") {
                Card(modifier = cardModifier) {
                    ArrowPreference(
                        title = "无障碍服务",
                        summary = if (accRunning) "运行中" else "未开启",
                        onClick = { EvoAccessibilityService.openAccessibilitySettings(context) },
                    )
                    ArrowPreference(
                        title = "悬浮窗权限",
                        summary = if (canDrawOverlay) "已授权" else "未授权",
                        onClick = {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${context.packageName}"),
                            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                            runCatching { context.startActivity(intent) }
                        },
                    )
                    ArrowPreference(
                        title = "应用详情",
                        onClick = {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", context.packageName, null)
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            runCatching { context.startActivity(intent) }
                        },
                    )
                    BasicComponent(
                        title = "SearchEVO ${BuildConfig.VERSION_NAME}",
                        summary = "${BuildConfig.OCR_PACK_LABEL} · MIUIX 0.9.5",
                    )
                }
            }
        }
    }
}

@Composable
private fun CornerSizePreferences(edge: EdgeConfig, onUpdate: ((EdgeConfig) -> EdgeConfig) -> Unit) {
    @Composable
    fun Dimension(title: Int, value: Int, range: IntRange, update: EdgeConfig.(Int) -> EdgeConfig) {
        SmoothSliderPreference(
            value = value.toFloat(),
            onValueCommit = { v -> onUpdate { it.update(v.roundToInt()) } },
            title = stringResource(title),
            valueText = { "${it.roundToInt()} dp" },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            enabled = edge.overlayEnabled && edge.cornerGestureEnabled,
        )
    }
    Dimension(R.string.settings_corner_horizontal_width, edge.cornerHorizontalWidthDp, EdgeConfig.CORNER_HORIZONTAL_WIDTH_DP) {
        copy(cornerHorizontalWidthDp = it)
    }
    Dimension(R.string.settings_corner_horizontal_height, edge.cornerHorizontalHeightDp, EdgeConfig.CORNER_HORIZONTAL_HEIGHT_DP) {
        copy(cornerHorizontalHeightDp = it)
    }
    Dimension(R.string.settings_corner_vertical_width, edge.cornerVerticalWidthDp, EdgeConfig.CORNER_VERTICAL_WIDTH_DP) {
        copy(cornerVerticalWidthDp = it)
    }
    Dimension(R.string.settings_corner_vertical_height, edge.cornerVerticalHeightDp, EdgeConfig.CORNER_VERTICAL_HEIGHT_DP) {
        copy(cornerVerticalHeightDp = it)
    }
}

@Composable
private fun SmoothSliderPreference(
    value: Float,
    onValueCommit: (Float) -> Unit,
    title: String,
    valueText: (Float) -> String,
    valueRange: ClosedFloatingPointRange<Float>,
    summary: String? = null,
    steps: Int = 0,
    enabled: Boolean = true,
    showKeyPoints: Boolean = steps > 0,
    hapticEffect: SliderDefaults.SliderHapticEffect = if (steps > 0) {
        SliderDefaults.SliderHapticEffect.Step
    } else {
        SliderDefaults.SliderHapticEffect.Edge
    },
) {
    var draft by remember { mutableFloatStateOf(value) }
    var isDragging by remember { mutableStateOf(false) }
    val latestOnCommit by rememberUpdatedState(onValueCommit)

    LaunchedEffect(value) {
        if (!isDragging) {
            draft = value
        }
    }

    SliderPreference(
        value = draft,
        onValueChange = { next ->
            isDragging = true
            draft = next
        },
        onValueChangeFinished = {
            val committed = draft
            isDragging = false
            latestOnCommit(committed)
        },
        title = title,
        summary = summary,
        valueText = valueText(draft),
        valueRange = valueRange,
        steps = steps,
        enabled = enabled,
        showKeyPoints = showKeyPoints,
        hapticEffect = hapticEffect,
    )
}

@Composable
private fun StatusChip(
    symbol: VariableSymbol,
    label: String,
    value: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .squircleClip(12.dp)
            .squircleBackground(
                if (active) MiuixTheme.colorScheme.tertiaryContainer else MiuixTheme.colorScheme.surfaceContainerHigh,
                12.dp,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            EvoSymbolIcon(
                symbol = symbol,
                contentDescription = null,
                tint = if (active) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurfaceVariantActions,
                size = EvoIcons.SizeInline,
            )
            Text(
                text = label,
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = 1,
            )
        }
        Text(
            text = value,
            style = MiuixTheme.textStyles.footnote1,
            color = if (active) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}
