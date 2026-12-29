package com.jwg.copyevo

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jwg.copyevo.logging.FileLog
import com.jwg.copyevo.ocr.PaddleOcrEngine
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SnackbarDuration
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.preference.RadioButtonLocation
import top.yukonga.miuix.kmp.preference.RadioButtonPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val prefs by AppSettings.stateFlow(applicationContext).collectAsStateWithLifecycle()
            val workerActive by PaddleOcrEngine.workerActive.collectAsStateWithLifecycle()

            CopyEvoMiuixTheme(themeMode = prefs.themeMode) {
                val snackbarHostState = remember { SnackbarHostState() }
                // Host menus and snackbars outside the recording of the page and its top bar.
                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets(0),
                    snackbarHost = { SnackbarHost(state = snackbarHostState) },
                ) { _ ->
                    CopyEvoSettingsScreen(
                        prefs = prefs,
                        workerActive = workerActive,
                        snackbarHostState = snackbarHostState,
                        onRunOcr = {
                            startActivity(
                                Intent("com.jwg.copyevo.action.OCR")
                                    .setPackage(packageName)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                            )
                        },
                    )
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun CopyEvoMiuixTheme(
    themeMode: CopyEvoThemeMode,
    content: @Composable () -> Unit,
) {
    val colorSchemeMode = when (themeMode) {
        CopyEvoThemeMode.SYSTEM -> ColorSchemeMode.System
        CopyEvoThemeMode.LIGHT -> ColorSchemeMode.Light
        CopyEvoThemeMode.DARK -> ColorSchemeMode.Dark
        CopyEvoThemeMode.MONET_SYSTEM -> ColorSchemeMode.MonetSystem
    }
    val controller = remember(colorSchemeMode) { ThemeController(colorSchemeMode = colorSchemeMode) }
    MiuixTheme(controller = controller) {
        val view = LocalView.current
        if (!view.isInEditMode) {
            val lightBars = MiuixTheme.colorScheme.surface.luminance() >= 0.5f
            val insetsController = remember(view) {
                view.context.findActivity()?.window?.let { WindowCompat.getInsetsController(it, view) }
            }
            SideEffect {
                insetsController?.isAppearanceLightStatusBars = lightBars
                insetsController?.isAppearanceLightNavigationBars = lightBars
            }
        }
        content()
    }
}

@Composable
private fun CopyEvoSettingsScreen(
    prefs: CopyEvoPrefsSnapshot,
    workerActive: Boolean,
    snackbarHostState: SnackbarHostState,
    onRunOcr: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val scrollBehavior = MiuixScrollBehavior()
    val barState = scrollBehavior.state
    val onOverscroll: (Float) -> Unit = remember(barState) { { barState.overscrollOffset = it } }

    val nextOcrNotice = stringResource(R.string.settings_applies_next_ocr)
    val logOnNotice = stringResource(R.string.settings_file_logging_on)
    val logOffNotice = stringResource(R.string.settings_file_logging_off)

    fun showNotice(message: String) {
        scope.launch {
            snackbarHostState.newestSnackbarData()?.dismiss()
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short,
            )
        }
    }

    val hostSummary = remember(context) {
        val hosts = buildList {
            if (isPackageInstalled(context, "com.searchevo.miuix")) add("搜索进化 MIUIX")
            if (isPackageInstalled(context, "com.jwg.searchEVO")) add("原版搜索进化")
        }
        if (hosts.isEmpty()) "未检测到宿主应用（请安装搜索进化 MIUIX）" else hosts.joinToString(" · ")
    }

    val modeItems = OcrMode.entries.map { mode ->
        DropdownItem(
            text = stringResource(
                when (mode) {
                    OcrMode.NORMAL -> R.string.settings_ocr_mode_normal
                    OcrMode.FAST -> R.string.settings_ocr_mode_fast
                    OcrMode.DOCUMENT -> R.string.settings_ocr_mode_document
                },
            ),
            summary = stringResource(
                if (mode == OcrMode.DOCUMENT) R.string.settings_ocr_document_detail else R.string.settings_ocr_mode_detail,
                mode.detLimitSideLen, mode.numThreads,
            ),
            selected = mode == prefs.ocrMode,
            onClick = {
                if (mode != prefs.ocrMode) {
                    AppSettings.setOcrMode(context, mode)
                    FileLog.i("settings", "OCR mode set to ${mode.name}")
                    showNotice(nextOcrNotice)
                }
            },
        )
    }
    val themeItems = CopyEvoThemeMode.entries.map { mode ->
        if (mode == CopyEvoThemeMode.MONET_SYSTEM) stringResource(R.string.settings_theme_dynamic) else mode.label
    }

    val modelLabel = if (prefs.modelProfile == OcrModelProfile.LITE) {
        "PP-OCRv6 Tiny"
    } else {
        "PP-OCRv6 Small"
    }
    val selectedMode = modeItems.first { it.selected }
    val workerStatusText = stringResource(if (workerActive) R.string.settings_worker_ready else R.string.settings_worker_idle)

    val backdrop = if (isRuntimeShaderSupported()) rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface) else null
    val pageBackdrop = if (backdrop != null) rememberLayerBackdrop() else null
    val groupCard = Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 12.dp)
    val headingModifier = Modifier.semantics { heading() }
    val safeHorizontal = WindowInsets.systemBars.union(WindowInsets.displayCutout).union(WindowInsets.captionBar)
        .only(WindowInsetsSides.Horizontal).asPaddingValues()
    val direction = LocalLayoutDirection.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val usable = maxWidth - safeHorizontal.calculateLeftPadding(direction) - safeHorizontal.calculateRightPadding(direction)
        val wide = usable >= 600.dp && (maxWidth >= 840.dp || maxHeight < maxWidth * 1.2f)
        Scaffold(
            modifier = if (pageBackdrop != null) Modifier.layerBackdrop(pageBackdrop) else Modifier,
            containerColor = MiuixTheme.colorScheme.surface,
            popupHost = {},
            topBar = {
                GlassTopAppBar(
                    title = stringResource(R.string.settings_title),
                    expandable = !wide,
                    isContentScrolled = listState.canScrollBackward,
                    backdrop = backdrop,
                    progressiveBlur = backdrop != null,
                    titleBlurRadius = if (backdrop != null) GlassTopAppBarDefaults.TitleBlurRadius else 0.dp,
                    scrollBehavior = scrollBehavior,
                )
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier),
                contentAlignment = Alignment.TopCenter,
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .widthIn(max = 780.dp)
                        .fillMaxSize()
                        .scrollEndHaptic()
                        .overScrollVertical(onOffsetChanged = onOverscroll)
                        .nestedScroll(scrollBehavior.nestedScrollConnection)
                        .consumeWindowInsets(innerPadding),
                    overscrollEffect = null,
                    contentPadding = innerPadding,
                ) {
            item(key = "overview_card") {
                Card(
                    modifier = groupCard.padding(top = 12.dp),
                    insideMargin = PaddingValues(16.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = BuildConfig.OCR_PACK_LABEL,
                            style = MiuixTheme.textStyles.headline2,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = stringResource(R.string.settings_body),
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                        Text(
                            text = stringResource(R.string.settings_overview, modelLabel, selectedMode.text, workerStatusText, hostSummary),
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceSecondary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            TextButton(
                                text = stringResource(R.string.settings_release_ocr),
                                minHeight = 48.dp,
                                insideMargin = PaddingValues(8.dp),
                                enabled = workerActive,
                                onClick = {
                                    scope.launch {
                                        PaddleOcrEngine.releaseNow()
                                        showNotice("已终止 :ocr 子进程并释放全部模型内存")
                                    }
                                },
                                colors = ButtonDefaults.textButtonColors(),
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                text = stringResource(R.string.settings_run_ocr),
                                onClick = onRunOcr,
                                minHeight = 48.dp,
                                insideMargin = PaddingValues(8.dp),
                                colors = ButtonDefaults.textButtonColorsPrimary(),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            item(key = "model_title") {
                SmallTitle(text = stringResource(R.string.settings_ocr_model), modifier = headingModifier)
            }
            item(key = "model_card") {
                Card(modifier = groupCard.selectableGroup()) {
                    val liteSelected = prefs.modelProfile == OcrModelProfile.LITE
                    val standardSelected = prefs.modelProfile == OcrModelProfile.STANDARD
                    RadioButtonPreference(
                        title = stringResource(R.string.settings_ocr_model_lite),
                        summary = stringResource(R.string.settings_ocr_model_lite_summary),
                        selected = liteSelected,
                        radioButtonLocation = RadioButtonLocation.End,
                        modifier = Modifier.semantics(mergeDescendants = true) { selected = liteSelected },
                        onClick = {
                            if (prefs.modelProfile != OcrModelProfile.LITE) {
                                AppSettings.setOcrModelProfile(context, OcrModelProfile.LITE)
                                FileLog.i("settings", "OCR model profile set to LITE")
                                showNotice(nextOcrNotice)
                            }
                        },
                    )
                    RadioButtonPreference(
                        title = stringResource(R.string.settings_ocr_model_standard),
                        summary = if (BuildConfig.HAS_SMALL_MODEL) {
                            stringResource(R.string.settings_ocr_model_standard_summary)
                        } else {
                            stringResource(R.string.settings_ocr_model_standard_missing)
                        },
                        selected = standardSelected,
                        radioButtonLocation = RadioButtonLocation.End,
                        modifier = Modifier.semantics(mergeDescendants = true) { selected = standardSelected },
                        enabled = BuildConfig.HAS_SMALL_MODEL,
                        onClick = {
                            if (BuildConfig.HAS_SMALL_MODEL && prefs.modelProfile != OcrModelProfile.STANDARD) {
                                AppSettings.setOcrModelProfile(context, OcrModelProfile.STANDARD)
                                FileLog.i("settings", "OCR model profile set to STANDARD")
                                showNotice(nextOcrNotice)
                            }
                        },
                    )
                }
            }

            item(key = "mode_title") {
                SmallTitle(text = stringResource(R.string.settings_mode_group), modifier = headingModifier)
            }
            item(key = "mode_card") {
                Card(modifier = groupCard) {
                    GlassDropdownPreference(
                        entry = DropdownEntry(modeItems),
                        backdrop = pageBackdrop,
                        title = stringResource(R.string.settings_ocr_mode),
                        summary = selectedMode.summary,
                    )
                    SwitchPreference(
                        checked = prefs.experimentalSpeed,
                        onCheckedChange = { checked ->
                            AppSettings.setExperimentalSpeedEnabled(context, checked)
                            FileLog.i("settings", "Experimental speed set to $checked")
                            showNotice(nextOcrNotice)
                        },
                        title = stringResource(R.string.settings_experimental_speed),
                        summary = stringResource(R.string.settings_experimental_speed_summary),
                    )
                }
            }

            item(key = "diag_title") {
                SmallTitle(text = stringResource(R.string.settings_diagnostics_group), modifier = headingModifier)
            }
            item(key = "diag_card") {
                Card(modifier = groupCard) {
                    GlassDropdownPreference(
                        items = themeItems,
                        selectedIndex = CopyEvoThemeMode.entries.indexOf(prefs.themeMode),
                        backdrop = pageBackdrop,
                        title = stringResource(R.string.settings_theme),
                        summary = stringResource(R.string.settings_theme_summary),
                        onSelectedIndexChange = { index ->
                            val mode = CopyEvoThemeMode.entries.getOrNull(index) ?: return@GlassDropdownPreference
                            if (mode != prefs.themeMode) AppSettings.setThemeMode(context, mode)
                        },
                    )
                    SwitchPreference(
                        checked = prefs.fileLogging,
                        onCheckedChange = { checked ->
                            AppSettings.setFileLoggingEnabled(context, checked)
                            FileLog.setEnabled(context, checked)
                            showNotice(if (checked) logOnNotice else logOffNotice)
                        },
                        title = stringResource(R.string.settings_file_logging),
                        summary = stringResource(R.string.settings_file_logging_summary),
                    )
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(4.dp))
            }
        }
        }
        }
    }
}

private fun isPackageInstalled(context: Context, packageName: String): Boolean {
    return runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(packageName, 0)
        }
        true
    }.getOrDefault(false)
}
