package com.searchevo.miuix.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.searchevo.miuix.BuildConfig
import com.searchevo.miuix.R
import com.searchevo.miuix.data.AppUsageStatus
import com.searchevo.miuix.data.EdgeConfig
import com.searchevo.miuix.data.EdgeTriggerAction
import com.searchevo.miuix.data.EdgeTriggerMode
import com.searchevo.miuix.data.ItemDisplayMode
import com.searchevo.miuix.data.OcrCaptureMode
import com.searchevo.miuix.data.OcrConfig
import com.searchevo.miuix.data.OcrEngineOption
import com.searchevo.miuix.data.OcrModeOption
import com.searchevo.miuix.data.OcrModelProfileOption
import com.searchevo.miuix.data.SearchSectionType
import com.searchevo.miuix.data.SuggestionSourceOption
import com.searchevo.miuix.data.ThemeModeOption
import com.searchevo.miuix.data.UserSettings
import com.searchevo.miuix.data.WheelSlotItem
import com.searchevo.miuix.ocr.CopyEvoOcrEngine
import com.searchevo.miuix.ocr.OnlineOcrEngines
import com.searchevo.miuix.service.EdgeOverlayService
import com.searchevo.miuix.service.EvoAccessibilityService
import com.searchevo.miuix.ui.components.ReorderModeButton
import com.searchevo.miuix.ui.components.SmoothReorderColumn
import com.searchevo.miuix.ui.components.wheelSlotTypeSubtitle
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
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SliderPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private val SyncTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MM-dd HH:mm")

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
    listState: LazyListState,
    onSelectTheme: (ThemeModeOption) -> Unit,
    onToggleGlassBlur: (Boolean) -> Unit,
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
    onOpenWheelCenterPicker: () -> Unit = {},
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
    var canDrawOverlay by remember(context) { mutableStateOf(Settings.canDrawOverlays(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        canDrawOverlay = Settings.canDrawOverlays(context)
    }
    val shaderSupported = isRuntimeShaderSupported()
    // Android 12 supports window blur for the native wheel, but not Miuix's glass shader.
    val glassSupported = shaderSupported || Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val glassEnabled = glassSupported && settings.enableGlassBlur

    val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ ->
        if (Settings.canDrawOverlays(context) && !EvoAccessibilityService.isRunning.value) {
            EdgeOverlayService.start(context)
        }
    }

    val lastSyncLabel = if (settings.lastBrowserSyncTime <= 0L) {
        stringResource(R.string.page_sync_never)
    } else {
        remember(settings.lastBrowserSyncTime) {
            Instant.ofEpochMilli(settings.lastBrowserSyncTime).atZone(ZoneId.systemDefault()).format(SyncTimeFormatter)
        }
    }

    val themeLabels = remember { listOf("跟随系统", "浅色", "深色", "动态取色") }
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
    val pieEnabled = edge.overlayEnabled && edge.triggerMode == EdgeTriggerMode.PIE_WHEEL
    val sidesEnabled = edge.overlayEnabled && (edge.leftEdgeEnabled || edge.rightEdgeEnabled)
    val sideWheelEnabled = pieEnabled && sidesEnabled
    val ocr = settings.ocrConfig
    val barState = scrollBehavior.state
    val onOverscroll: (Float) -> Unit = remember(barState) { { barState.overscrollOffset = it } }
    val rowExpandSpec = remember { fadeIn(GlassMotion.fadeIn()) + expandVertically(folmeSpring(0.90f, 0.28f)) }
    val rowCollapseSpec = remember { fadeOut(GlassMotion.fadeOut()) + shrinkVertically(folmeSpring(0.92f, 0.24f)) }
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
            item(key = "appearance_card", contentType = "card") {
                SettingsGroupTitle(R.string.page_appearance)
                Card(modifier = cardModifier) {
                    GlassDropdownPreference(
                        items = themeLabels,
                        selectedIndex = ThemeModeOption.entries.indexOf(settings.themeMode).coerceAtLeast(0),
                        onSelectedIndexChange = { idx ->
                            ThemeModeOption.entries.getOrNull(idx)?.let(onSelectTheme)
                        },
                        title = stringResource(R.string.page_theme),
                        backdrop = backdrop,
                    )
                    SwitchPreference(
                        checked = glassEnabled,
                        enabled = glassSupported,
                        onCheckedChange = onToggleGlassBlur,
                        title = stringResource(R.string.page_glass),
                        summary = stringResource(
                            when {
                                shaderSupported -> R.string.settings_glass_summary
                                glassSupported -> R.string.settings_glass_fallback_summary
                                else -> R.string.page_glass_unavailable
                            },
                        ),
                    )
                }
            }

            item(key = "edge_card", contentType = "card") {
                SettingsGroupTitle(R.string.page_edge_service)
                Card(modifier = cardModifier) {
                    SwitchPreference(
                        checked = edge.overlayEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) {
                                canDrawOverlay = Settings.canDrawOverlays(context)
                                if (!canDrawOverlay && !accRunning) {
                                    onShowNotice(context.getString(R.string.page_edge_permission_required))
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
                        title = stringResource(R.string.page_edge_toggle),
                        summary = when {
                            accRunning && edge.overlayEnabled -> stringResource(R.string.page_edge_using_accessibility)
                            overlayRunning -> stringResource(R.string.page_edge_using_overlay)
                            !canDrawOverlay && !accRunning -> stringResource(R.string.settings_edge_permission_summary)
                            else -> null
                        },
                    )
                    ArrowPreference(
                        title = stringResource(R.string.page_accessibility),
                        summary = stringResource(if (accRunning) R.string.page_running else R.string.page_not_running),
                        onClick = { EvoAccessibilityService.openAccessibilitySettings(context) },
                    )
                    ArrowPreference(
                        title = stringResource(R.string.page_overlay_permission),
                        summary = stringResource(if (canDrawOverlay) R.string.page_granted else R.string.page_not_granted),
                        onClick = {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${context.packageName}"),
                            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                            runCatching { context.startActivity(intent) }
                        },
                    )
                }
            }
            if (edge.overlayEnabled) item(key = "edge_gestures", contentType = "card") {
                Column(
                    Modifier.animateItem(GlassMotion.fadeIn(), folmeSpring(0.92f, 0.26f), GlassMotion.fadeOut()),
                ) {
                    SettingsGroupTitle(R.string.page_edge_gestures)
                    Card(modifier = cardModifier) {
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
                            )
                        }
                    }
                }
                }
            }
            if (edge.overlayEnabled) item(key = "edge_sides", contentType = "card") {
                Column(
                    Modifier.animateItem(GlassMotion.fadeIn(), folmeSpring(0.92f, 0.26f), GlassMotion.fadeOut()),
                ) {
                    SettingsGroupTitle(R.string.page_edge_sides)
                    Card(modifier = cardModifier) {
                    SwitchPreference(
                        checked = edge.leftEdgeEnabled,
                        onCheckedChange = { v -> onUpdateEdge { it.copy(leftEdgeEnabled = v) } },
                        title = "左侧边缘",
                    )
                    SwitchPreference(
                        checked = edge.rightEdgeEnabled,
                        onCheckedChange = { v -> onUpdateEdge { it.copy(rightEdgeEnabled = v) } },
                        title = "右侧边缘",
                    )
                    SwitchPreference(
                        checked = edge.previewVisible,
                        onCheckedChange = { v -> onUpdateEdge { it.copy(previewVisible = v) } },
                        title = "触发区预览",
                    )
                    SwitchPreference(
                        checked = edge.hyperOsAntiConflict,
                        onCheckedChange = { v -> onUpdateEdge { it.copy(hyperOsAntiConflict = v) } },
                        title = "防侧滑冲突",
                        summary = stringResource(R.string.settings_edge_anti_conflict_summary),
                    )
                    SwitchPreference(
                        checked = edge.hideInLandscape,
                        onCheckedChange = { v -> onUpdateEdge { it.copy(hideInLandscape = v) } },
                        title = "横屏隐藏触发区",
                    )
                    SwitchPreference(
                        checked = edge.allowTapTrigger,
                        onCheckedChange = { v -> onUpdateEdge { it.copy(allowTapTrigger = v) } },
                        title = "轻点呼出",
                        summary = stringResource(R.string.settings_edge_tap_summary),
                    )
                    SwitchPreference(
                        checked = edge.hapticFeedback,
                        onCheckedChange = { v -> onUpdateEdge { it.copy(hapticFeedback = v) } },
                        title = "震动反馈",
                    )
                }
                }
            }
            if (sidesEnabled) item(key = "edge_dimensions", contentType = "card") {
                Column(
                    Modifier.animateItem(GlassMotion.fadeIn(), folmeSpring(0.92f, 0.26f), GlassMotion.fadeOut()),
                ) {
                    SettingsGroupTitle(R.string.page_edge_dimensions)
                    Card(modifier = cardModifier) {
                    SmoothSliderPreference(
                        value = edge.edgeWidthDp.toFloat(),
                        onValueCommit = { v -> onUpdateEdge { it.copy(edgeWidthDp = v.roundToInt()) } },
                        title = "触发条宽度",
                        valueText = { "${it.roundToInt()} dp" },
                        valueRange = 12f..40f,
                    )
                    SmoothSliderPreference(
                        value = edge.edgeHeightDp.toFloat(),
                        onValueCommit = { v -> onUpdateEdge { it.copy(edgeHeightDp = v.roundToInt()) } },
                        title = "触发条高度",
                        valueText = { "${it.roundToInt()} dp" },
                        valueRange = 64f..196f,
                    )
                    SmoothSliderPreference(
                        value = edge.edgeVerticalBias,
                        onValueCommit = { v -> onUpdateEdge { it.copy(edgeVerticalBias = v) } },
                        title = "垂直位置",
                        valueText = { "${(it * 100).roundToInt()}%" },
                        valueRange = 0.08f..0.90f,
                    )
                    SmoothSliderPreference(
                        value = edge.handleAlpha,
                        onValueCommit = { v -> onUpdateEdge { it.copy(handleAlpha = v) } },
                        title = "常态透明度",
                        summary = stringResource(R.string.settings_edge_alpha_summary),
                        valueText = { "${(it * 100).roundToInt()}%" },
                        valueRange = 0f..0.5f,
                    )
                }
                }
            }

            if (edge.overlayEnabled) item(key = "edge_corners", contentType = "card") {
                Column(
                    Modifier.animateItem(GlassMotion.fadeIn(), folmeSpring(0.92f, 0.26f), GlassMotion.fadeOut()),
                ) {
                    SettingsGroupTitle(R.string.page_edge_corners)
                    Card(modifier = cardModifier) {
                        SwitchPreference(
                            checked = edge.cornerGestureEnabled,
                            onCheckedChange = { v -> onUpdateEdge { it.copy(cornerGestureEnabled = v) } },
                            title = stringResource(R.string.settings_edge_corners),
                            summary = stringResource(
                                if (edge.triggerMode == EdgeTriggerMode.PIE_WHEEL) R.string.settings_edge_corner_wheel_summary
                                else R.string.settings_edge_corners_summary,
                            ),
                        )
                        AnimatedVisibility(
                            visible = edge.cornerGestureEnabled,
                            enter = rowExpandSpec,
                            exit = rowCollapseSpec,
                        ) {
                            Column { CornerSizePreferences(edge, onUpdateEdge) }
                        }
                    }
                }
            }

            item(key = "pie_card", contentType = "card") {
                SettingsGroupTitle(R.string.editor_wheel_title)
                Card(modifier = cardModifier) {
                    ArrowPreference(
                        title = stringResource(R.string.page_wheel_edit),
                        summary = stringResource(R.string.page_wheel_slots, settings.wheelSlots.size, WheelSlotItem.MAX_WHEEL_SLOTS),
                        onClick = onOpenWheelEditor,
                    )
                    val centerSlot = edge.effectiveWheelCenterSlot
                    val centerSummary = if (edge.hasCustomWheelCenterSlot) {
                        stringResource(
                            R.string.page_wheel_center_summary,
                            wheelSlotTypeSubtitle(centerSlot),
                            centerSlot.label,
                        )
                    } else {
                        stringResource(R.string.page_wheel_center_default)
                    }
                    ArrowPreference(
                        title = stringResource(R.string.page_wheel_center_trigger),
                        summary = centerSummary,
                        onClick = onOpenWheelCenterPicker,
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
                    AnimatedVisibility(visible = sideWheelEnabled, enter = rowExpandSpec, exit = rowCollapseSpec) {
                        SmoothSliderPreference(
                            value = edge.wheelCenterZoneDp.toFloat(),
                            onValueCommit = { v -> onUpdateEdge { it.copy(wheelCenterZoneDp = v.roundToInt()) } },
                            title = "中心触发区半径",
                            summary = stringResource(R.string.settings_wheel_center_radius_summary),
                            valueText = { "${it.roundToInt()} dp" },
                            valueRange = 48f..116f,
                        )
                    }
                    AnimatedVisibility(visible = pieEnabled, enter = rowExpandSpec, exit = rowCollapseSpec) {
                        Column {
                            SmoothSliderPreference(
                                value = edge.wheelRadiusDp.toFloat(),
                                onValueCommit = { v -> onUpdateEdge { it.copy(wheelRadiusDp = v.roundToInt()) } },
                                title = "外圈半径",
                                summary = stringResource(R.string.settings_wheel_outer_radius_summary),
                                valueText = { "${it.roundToInt()} dp" },
                                valueRange = 110f..240f,
                            )
                            SmoothSliderPreference(
                                value = edge.wheelOrbSizeDp.toFloat(),
                                onValueCommit = { v -> onUpdateEdge { it.copy(wheelOrbSizeDp = v.roundToInt()) } },
                                title = "图标大小",
                                valueText = { "${it.roundToInt()} dp" },
                                valueRange = 42f..68f,
                            )
                        }
                    }
                    AnimatedVisibility(visible = sideWheelEnabled, enter = rowExpandSpec, exit = rowCollapseSpec) {
                        SmoothSliderPreference(
                            value = edge.wheelTriggerSlopDp.toFloat(),
                            onValueCommit = { v -> onUpdateEdge { it.copy(wheelTriggerSlopDp = v.roundToInt()) } },
                            title = "触发滑距",
                            summary = stringResource(R.string.settings_wheel_slop_summary),
                            valueText = { "${it.roundToInt()} dp" },
                            valueRange = 4f..24f,
                        )
                    }
                }
            }
            if (pieEnabled) item(key = "pie_icons", contentType = "card") {
                Column(
                    Modifier.animateItem(GlassMotion.fadeIn(), folmeSpring(0.92f, 0.26f), GlassMotion.fadeOut()),
                ) {
                    SettingsGroupTitle(R.string.page_wheel_icons)
                    Card(modifier = cardModifier) {
                        SwitchPreference(
                            checked = edge.wheelTransparentOrbs,
                            onCheckedChange = { v -> onUpdateEdge { it.copy(wheelTransparentOrbs = v) } },
                            title = "无底悬浮图标",
                            summary = stringResource(R.string.settings_wheel_transparent_summary),
                        )
                        SwitchPreference(
                            checked = edge.wheelHideCenterHub,
                            onCheckedChange = { v -> onUpdateEdge { it.copy(wheelHideCenterHub = v) } },
                            title = "隐藏中心球",
                            summary = stringResource(R.string.settings_wheel_center_summary),
                        )
                        SwitchPreference(
                            checked = edge.wheelSubmenuEnabled,
                            onCheckedChange = { v -> onUpdateEdge { it.copy(wheelSubmenuEnabled = v) } },
                            title = stringResource(R.string.settings_wheel_submenu_title),
                            summary = stringResource(R.string.settings_wheel_submenu_summary),
                        )
                        AnimatedVisibility(
                            visible = edge.wheelSubmenuEnabled,
                            enter = rowExpandSpec,
                            exit = rowCollapseSpec,
                        ) {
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
                            )
                        }
                    }
                }
            }

            item(key = "home_apps_card", contentType = "card") {
                SettingsGroupTitle(R.string.page_home_apps)
                Card(modifier = cardModifier) {
                    ArrowPreference(
                        title = stringResource(R.string.editor_app_manager),
                        summary = stringResource(R.string.page_app_counts, settings.pinnedAppOrder.size, settings.hiddenPackages.size),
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
                }
            }
            item(key = "search_behavior_card", contentType = "card") {
                SettingsGroupTitle(R.string.page_search_behavior)
                Card(modifier = cardModifier) {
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
                }
            }
            item(key = "search_input_card", contentType = "card") {
                SettingsGroupTitle(R.string.page_search_input)
                Card(modifier = cardModifier) {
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
                ) {
                    SmallTitle(
                        text = stringResource(R.string.settings_search_source_order),
                        modifier = Modifier.weight(1f).semantics { heading() },
                        insideMargin = PaddingValues(start = 28.dp, top = 8.dp, end = 4.dp, bottom = 8.dp),
                    )
                    ReorderModeButton(
                        isReordering = isReorderingSections,
                        onToggle = { isReorderingSections = !isReorderingSections },
                        modifier = Modifier.padding(end = 12.dp),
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
                        val rowMargin = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                        val enabled = sec !in settings.disabledSections
                        BasicComponent(
                            title = sec.title,
                            insideMargin = rowMargin,
                            onClick = if (!isReorderingSections) {
                                { onToggleSection(sec, !enabled) }
                            } else null,
                            endActions = {
                                AnimatedVisibility(
                                    visible = !isReorderingSections,
                                    enter = fadeIn(GlassMotion.fadeIn()),
                                    exit = fadeOut(GlassMotion.fadeOut()),
                                ) {
                                    Switch(
                                        checked = enabled,
                                        onCheckedChange = { onToggleSection(sec, it) },
                                    )
                                }
                                dragHandle()
                            },
                        )
                    }
                }
            }

            item(key = "ocr_card", contentType = "card") {
                SettingsGroupTitle(R.string.page_ocr)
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
                    AnimatedVisibility(visible = !isCopyEvo, enter = expandOcrSettings, exit = collapseOcrSettings) {
                        val captureModes = remember(isPaddle) {
                            if (isPaddle) {
                                listOf(OcrCaptureMode.ACCESSIBILITY, OcrCaptureMode.MEDIA_PROJECTION, OcrCaptureMode.ROOT)
                            } else {
                                listOf(OcrCaptureMode.ACCESSIBILITY, OcrCaptureMode.MEDIA_PROJECTION)
                            }
                        }
                        val captureModeLabels = remember(captureModes) { captureModes.map { it.label } }
                        val activeCaptureMode = ocr.effectiveCaptureMode
                        val captureModeSummary = when (activeCaptureMode) {
                            OcrCaptureMode.ACCESSIBILITY -> stringResource(
                                if (accRunning) R.string.ocr_accessibility_summary else R.string.ocr_accessibility_disabled_summary,
                            )
                            OcrCaptureMode.MEDIA_PROJECTION -> stringResource(R.string.ocr_projection_summary)
                            OcrCaptureMode.ROOT -> stringResource(R.string.settings_ocr_root_summary)
                        }
                        GlassDropdownPreference(
                            items = captureModeLabels,
                            selectedIndex = captureModes.indexOf(activeCaptureMode).coerceAtLeast(0),
                            onSelectedIndexChange = { idx ->
                                captureModes.getOrNull(idx)?.let { mode ->
                                    onUpdateOcr {
                                        if (mode == OcrCaptureMode.ROOT) {
                                            it.copy(rootScreenshot = true)
                                        } else {
                                            it.copy(captureMode = mode, rootScreenshot = false)
                                        }
                                    }
                                }
                            },
                            title = stringResource(R.string.settings_ocr_capture_mode),
                            summary = captureModeSummary,
                            backdrop = backdrop,
                        )
                    }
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
                            AnimatedVisibility(visible = hasImportedModelFiles, enter = rowExpandSpec, exit = rowCollapseSpec) {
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

            item(key = "integrations_card", contentType = "card") {
                SettingsGroupTitle(R.string.page_index_sync)
                Card(modifier = cardModifier) {
                    SwitchPreference(
                        checked = settings.enableRootBrowserSync,
                        onCheckedChange = onToggleRootBrowserSync,
                        title = stringResource(R.string.settings_root_sync_title),
                        summary = stringResource(R.string.settings_root_sync_summary),
                    )
                    ArrowPreference(
                        title = stringResource(if (isScanningShortcuts) R.string.page_scanning else R.string.settings_shortcut_scan_title),
                        summary = lastShortcutScanNotice.ifBlank {
                            if (settings.shortcuts.isNotEmpty()) {
                                stringResource(R.string.page_indexed_shortcuts, settings.shortcuts.size)
                            } else {
                                stringResource(R.string.settings_shortcut_scan_default_summary)
                            }
                        },
                        enabled = !isScanningShortcuts,
                        onClick = onScanLauncherShortcuts,
                    )
                    ArrowPreference(
                        title = stringResource(if (isSyncingBrowser) R.string.page_browser_syncing else R.string.page_browser_sync),
                        summary = stringResource(R.string.page_browser_index, totalBrowserCount, lastSyncLabel) +
                            if (lastBrowserSyncNotice.isBlank()) "" else "\n$lastBrowserSyncNotice",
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
                }
            }
            item(key = "backup_card", contentType = "card") {
                SettingsGroupTitle(R.string.page_backup)
                Card(modifier = cardModifier) {
                    ArrowPreference(
                        title = stringResource(R.string.page_import),
                        summary = stringResource(R.string.settings_backup_import_summary),
                        onClick = onImportBackup,
                    )
                    ArrowPreference(
                        title = stringResource(R.string.page_export),
                        summary = stringResource(R.string.settings_backup_export_summary),
                        onClick = onExportBackup,
                    )
                }
            }

            item(key = "about_card", contentType = "card") {
                SettingsGroupTitle(R.string.page_about)
                Card(modifier = cardModifier) {
                    ArrowPreference(
                        title = stringResource(R.string.app_details),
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
private fun SettingsGroupTitle(@StringRes title: Int) {
    SmallTitle(text = stringResource(title), modifier = Modifier.semantics { heading() })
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
    showKeyPoints: Boolean = steps > 0,
    hapticEffect: SliderDefaults.SliderHapticEffect = if (steps > 0) {
        SliderDefaults.SliderHapticEffect.Step
    } else {
        SliderDefaults.SliderHapticEffect.Edge
    },
) {
    var draft by remember(value) { mutableFloatStateOf(value) }
    val latestOnCommit by rememberUpdatedState(onValueCommit)

    SliderPreference(
        value = draft,
        onValueChange = { draft = it },
        onValueChangeFinished = {
            if (draft != value) latestOnCommit(draft)
        },
        title = title,
        summary = summary,
        valueText = valueText(draft),
        valueRange = valueRange,
        steps = steps,
        showKeyPoints = showKeyPoints,
        hapticEffect = hapticEffect,
    )
}
