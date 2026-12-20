package com.searchevo.miuix

import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.searchevo.miuix.data.AppShortcutItem
import com.searchevo.miuix.data.ContactItem
import com.searchevo.miuix.data.CopyDirectMatch
import com.searchevo.miuix.data.EngineTags
import com.searchevo.miuix.data.FloatingGlassStyle
import com.searchevo.miuix.data.ItemDisplayMode
import com.searchevo.miuix.data.LocalFileItem
import com.searchevo.miuix.data.OverlayBackgroundBlurMode
import com.searchevo.miuix.data.SearchEngine
import com.searchevo.miuix.data.SearchSectionType
import com.searchevo.miuix.data.ShortcutLaunchResult
import com.searchevo.miuix.data.isShellShortcut
import com.searchevo.miuix.data.SuggestionFetcher
import com.searchevo.miuix.data.SuggestionSourceOption
import com.searchevo.miuix.data.SystemSettingItem
import com.searchevo.miuix.data.orderedEnabledSearchSections
import com.searchevo.miuix.data.sortedEngines
import com.searchevo.miuix.data.toFloatingGlassStyle
import com.searchevo.miuix.ui.shortcutLaunchFailureMessage
import com.searchevo.miuix.ui.HyperGlassHelper
import com.searchevo.miuix.ui.SearchEvoViewModel
import com.searchevo.miuix.ui.SearchUiState
import com.searchevo.miuix.ui.components.AppIconView
import com.searchevo.miuix.ui.components.ShortcutIconView
import com.searchevo.miuix.ui.components.BrowserEntryResultRow
import com.searchevo.miuix.ui.components.ContactResultRow
import com.searchevo.miuix.ui.components.EngineTagHintsRow
import com.searchevo.miuix.ui.components.EvoIcons
import com.searchevo.miuix.ui.components.EvoInsertArrowIcon
import com.searchevo.miuix.ui.components.EvoSymbolIcon
import com.searchevo.miuix.ui.components.FloatingGlassSurface
import com.searchevo.miuix.ui.components.FloatingInnerCard
import com.searchevo.miuix.ui.components.LocalFileResultRow
import com.searchevo.miuix.ui.components.LocalOverlayGlassEnv
import com.searchevo.miuix.ui.components.OverlaySurfaceTier
import com.searchevo.miuix.ui.components.ProgressiveBackdropBlurLayer
import com.searchevo.miuix.ui.components.ProvideOverlayGlassEnv
import com.searchevo.miuix.ui.components.SystemSettingResultRow
import com.searchevo.miuix.ui.components.TaggedEngineResultRow
import com.searchevo.miuix.ui.components.disableOverlayWindowTransition
import com.searchevo.miuix.ui.submitSearch
import com.searchevo.miuix.ui.theme.SearchEvoTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassMotion
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Clear
import top.yukonga.miuix.kmp.icon.symbol.Copy
import top.yukonga.miuix.kmp.icon.symbol.Cut
import top.yukonga.miuix.kmp.icon.symbol.FreezePanes
import top.yukonga.miuix.kmp.icon.symbol.Link
import top.yukonga.miuix.kmp.icon.symbol.OpenWithOtherApp
import top.yukonga.miuix.kmp.icon.symbol.Paste
import top.yukonga.miuix.kmp.icon.symbol.Scan
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

/**
 * Pure MIUIX Unified Floating Panel Quick Search Overlay:
 * - Background: Clear live backdrop with a subtle top-to-bottom gradient scrim (no heavy full-screen blur).
 * - Container 1 (Unified Result Panel): Single 24.dp MIUIX `textureBlur` + `edgeStroke` floating container
 *   housing clean, title-free inner cards (`16.dp`) and an integrated bottom engine bar — zero inter-card gaps.
 * - Container 2 (Hero Search Pill): Genuine MIUIX `glassPanel` liquid glass capsule as the sole focal anchor.
 * - Full `statusBarsPadding()` clearance + horizontal fading edge on scrollable shortcut chips.
 */
class OverlaySearchActivity : ComponentActivity() {

    private val viewModel: SearchEvoViewModel by viewModels()
    private val backdropBitmapState = mutableStateOf<Bitmap?>(null)
    private val clipboardTrampolineTemplate = mutableStateOf<String?>(null)
    private var clipboardTrampolineName: String = ""
    private val clipboardDispatched = AtomicBoolean(false)

    companion object {
        const val EXTRA_CLIPBOARD_SEARCH_TEMPLATE = "extra_clipboard_search_template"
        const val EXTRA_CLIPBOARD_SEARCH_NAME = "extra_clipboard_search_name"
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val tpl = intent?.getStringExtra(EXTRA_CLIPBOARD_SEARCH_TEMPLATE)?.trim().orEmpty()
        if (tpl.isNotEmpty()) {
            clipboardTrampolineTemplate.value = tpl
            clipboardTrampolineName = intent?.getStringExtra(EXTRA_CLIPBOARD_SEARCH_NAME)?.trim().orEmpty().ifBlank { "搜索" }
            clipboardDispatched.set(false)
            backdropBitmapState.value = null
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN)
        } else {
            clipboardTrampolineTemplate.value = null
            clipboardDispatched.set(false)
            backdropBitmapState.value = HyperGlassHelper.consumePendingOverlayScreenshot()
            window.setSoftInputMode(
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or
                    WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE
            )
        }
    }

    private fun dispatchPendingClipboardSearch() {
        val tpl = clipboardTrampolineTemplate.value ?: return
        if (!clipboardDispatched.compareAndSet(false, true)) return
        val engineName = clipboardTrampolineName
        val clip = viewModel.repository.readClipboardText().trim()
        lifecycleScope.launch {
            val message = when {
                clip.isEmpty() -> "剪贴板为空"
                !viewModel.repository.searchWithEngine(SearchEngine("pie_clip", engineName, tpl), clip) -> "无法打开「$engineName」"
                else -> null
            }
            message?.let { Toast.makeText(this@OverlaySearchActivity, it, Toast.LENGTH_SHORT).show() }
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        if (clipboardTrampolineTemplate.value == null) {
            viewModel.refreshAppUsage()
            window.decorView.post {
                viewModel.refreshClipboard()
                WindowCompat.getInsetsController(window, window.decorView).show(WindowInsetsCompat.Type.ime())
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            if (clipboardTrampolineTemplate.value != null) {
                window.decorView.post { dispatchPendingClipboardSearch() }
            } else {
                window.decorView.post {
                    viewModel.refreshClipboard()
                    WindowCompat.getInsetsController(window, window.decorView).show(WindowInsetsCompat.Type.ime())
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        disableOverlayWindowTransition()
        enableEdgeToEdge()
        handleIntent(intent)

        setContent {
            val pendingClipTemplate = clipboardTrampolineTemplate.value
            if (pendingClipTemplate != null) {
                LaunchedEffect(pendingClipTemplate) {
                    HyperGlassHelper.applyLiquidGlassWindowBlur(
                        window = window,
                        enableGlassBlur = false,
                        bgBlurMode = OverlayBackgroundBlurMode.NONE,
                        hasLiveBackdropBitmap = false,
                    )
                    delay(650)
                    dispatchPendingClipboardSearch()
                }
                Box(modifier = Modifier.fillMaxSize())
                return@setContent
            }

            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val state by viewModel.searchState.collectAsStateWithLifecycle()
            val bgBitmap = backdropBitmapState.value
            val density = LocalDensity.current
            val blurRadiusPx = remember(settings.overlayBlurRadiusDp, density) {
                with(density) { settings.overlayBlurRadiusDp.coerceIn(10, 80).dp.toPx().toInt() }
            }

            LaunchedEffect(
                settings.overlayBgBlurMode,
                settings.enableGlassBlur,
                blurRadiusPx,
                settings.overlayBlurPreset,
                bgBitmap,
            ) {
                HyperGlassHelper.applyLiquidGlassWindowBlur(
                    window = window,
                    enableGlassBlur = settings.enableGlassBlur,
                    bgBlurMode = settings.overlayBgBlurMode,
                    blurRadiusPx = blurRadiusPx,
                    preset = settings.overlayBlurPreset,
                    hasLiveBackdropBitmap = bgBitmap != null,
                )
            }

            SearchEvoTheme(themeMode = settings.themeMode) {
                val prioritizedEngines = remember(
                    settings.engines,
                    settings.pinnedEngineIds,
                    settings.engineUsageCounts,
                ) {
                    settings.sortedEngines()
                }
                val orderedSections = remember(
                    settings.sectionOrder,
                    settings.disabledSections,
                    settings.enableContactsSearch,
                    settings.enableSmsSearch,
                ) {
                    settings.orderedEnabledSearchSections()
                }
                OverlayQuickSearchPanel(
                    state = state,
                    queryField = viewModel.queryField,
                    bgBitmap = bgBitmap,
                    searchHistory = settings.searchHistory,
                    glassStyle = settings.toFloatingGlassStyle(),
                    orderedSections = orderedSections,
                    enableClipboardHint = settings.enableClipboardHint,
                    engineDisplayMode = settings.engineDisplayMode,
                    suggestionSource = settings.suggestionSource,
                    engines = prioritizedEngines,
                    enterOpensFirstResult = settings.enterOpensFirstResult && SearchSectionType.APPS !in settings.disabledSections,
                    onQueryChange = viewModel::setQuery,
                    onLaunchApp = { pkg ->
                        viewModel.launchApp(pkg) { launched, wasFrozen ->
                            if (wasFrozen) {
                                Toast.makeText(
                                    this,
                                    if (launched) "已解冻并启动" else "解冻失败：请授权 Root 或 Shizuku",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                            if (launched) finish()
                        }
                    },
                    onLaunchShortcut = { sc ->
                        if (sc.isShellShortcut) {
                            val appContext = applicationContext
                            SearchEvoApp.instance.appScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                                val result = SearchEvoApp.instance.searchRepository.launchShortcut(sc)
                                if (result is ShortcutLaunchResult.Launched) {
                                    SearchEvoApp.instance.settingsStore.recordShortcutUse(sc.id)
                                }
                                val customToast = when (result) {
                                    is ShortcutLaunchResult.Launched -> result.toastMessage
                                    is ShortcutLaunchResult.Failed -> result.toastMessage
                                }
                                val toastLong = when (result) {
                                    is ShortcutLaunchResult.Launched -> result.toastLong
                                    is ShortcutLaunchResult.Failed -> result.toastLong
                                }
                                val msg = when {
                                    customToast != null -> customToast.ifEmpty { null }
                                    result is ShortcutLaunchResult.Launched -> "已执行「${sc.name}」"
                                    result is ShortcutLaunchResult.Failed -> shortcutLaunchFailureMessage(result.reason)
                                    else -> null
                                }
                                if (msg != null) {
                                    val duration = if (toastLong) Toast.LENGTH_LONG else Toast.LENGTH_SHORT
                                    android.os.Handler(android.os.Looper.getMainLooper()).post {
                                        Toast.makeText(appContext, msg, duration).show()
                                    }
                                }
                            }
                            finish()
                        } else {
                            viewModel.launchShortcutAsync(sc) { result ->
                                when (result) {
                                    is ShortcutLaunchResult.Launched -> {
                                        if (result.unfrozenPackage != null) {
                                            Toast.makeText(this, "已解冻并启动「${sc.name}」", Toast.LENGTH_SHORT).show()
                                        }
                                        finish()
                                    }
                                    is ShortcutLaunchResult.Failed -> Toast.makeText(
                                        this,
                                        shortcutLaunchFailureMessage(result.reason),
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            }
                        }
                    },
                    onOpenUrl = { url -> finishOnOpen(viewModel.repository.openUrl(url, settings.useCustomTabs), "无法打开网址") },
                    onLaunchCopyDirect = { match -> finishOnOpen(viewModel.launchCopyDirect(match), "无法打开「${match.appName}」") },
                    onSearchEngine = { engine, query ->
                        lifecycleScope.launch {
                            val effectiveQuery = query.trim().ifEmpty { viewModel.repository.readClipboardText() }
                            if (effectiveQuery.isBlank()) {
                                Toast.makeText(this@OverlaySearchActivity, "剪贴板为空", Toast.LENGTH_SHORT).show()
                            } else {
                                finishOnOpen(
                                    viewModel.repository.searchWithEngine(engine, effectiveQuery),
                                    "无法打开「${engine.name}」",
                                )
                            }
                        }
                    },
                    onOpenSystemSetting = { finishOnOpen(viewModel.openSystemSetting(it), "此设备不支持此设置入口") },
                    onOpenLocalFile = { finishOnOpen(viewModel.openLocalFile(it), "无法打开文件") },
                    onDialContact = { c ->
                        viewModel.recordContactUse(c.id)
                        viewModel.repository.dialPhone(c.phone)
                        finish()
                    },
                    onCopyContact = { c ->
                        viewModel.recordContactUse(c.id)
                        viewModel.repository.copyToClipboard(c.name, c.phone.ifBlank { c.name })
                        Toast.makeText(this, "已复制：${c.name}", Toast.LENGTH_SHORT).show()
                    },
                    onCopy = { label, text ->
                        viewModel.repository.copyToClipboard(label, text)
                        Toast.makeText(this, "已复制：$label", Toast.LENGTH_SHORT).show()
                    },
                    onOpenQr = {
                        viewModel.launchScanner()
                        finish()
                    },
                    onOpenJieba = { text ->
                        startActivity(
                            Intent(this, ScreenContentActivity::class.java).apply {
                                putExtra(ScreenContentActivity.EXTRA_TEXT, text)
                            }
                        )
                        finish()
                    },
                    onDismiss = {
                        finish()
                    },
                )
            }
        }
    }

    private fun finishOnOpen(opened: Boolean, error: String) {
        if (opened) finish() else Toast.makeText(this, error, Toast.LENGTH_SHORT).show()
    }

    override fun finish() {
        backdropBitmapState.value = null
        super.finish()
        disableOverlayWindowTransition()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            backdropBitmapState.value = null
            HyperGlassHelper.applyLiquidGlassWindowBlur(
                window = window,
                enableGlassBlur = false,
                bgBlurMode = OverlayBackgroundBlurMode.NONE,
                hasLiveBackdropBitmap = false,
            )
            if (!isFinishing) {
                finish()
            }
        }
    }

    override fun onDestroy() {
        backdropBitmapState.value = null
        super.onDestroy()
    }
}

@Composable
private fun OverlayQuickSearchPanel(
    state: SearchUiState,
    queryField: TextFieldState,
    bgBitmap: Bitmap?,
    searchHistory: List<String>,
    glassStyle: FloatingGlassStyle,
    orderedSections: List<SearchSectionType>,
    enableClipboardHint: Boolean,
    engineDisplayMode: ItemDisplayMode,
    suggestionSource: SuggestionSourceOption,
    engines: List<SearchEngine>,
    enterOpensFirstResult: Boolean,
    onQueryChange: (String) -> Unit,
    onLaunchApp: (String) -> Unit,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onOpenUrl: (String) -> Unit,
    onLaunchCopyDirect: (CopyDirectMatch) -> Unit,
    onSearchEngine: (SearchEngine, String) -> Unit,
    onOpenSystemSetting: (SystemSettingItem) -> Unit,
    onOpenLocalFile: (LocalFileItem) -> Unit,
    onDialContact: (ContactItem) -> Unit,
    onCopyContact: (ContactItem) -> Unit,
    onCopy: (String, String) -> Unit,
    onOpenQr: () -> Unit,
    onOpenJieba: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val windowInfo = LocalWindowInfo.current
    var visible by remember { mutableStateOf(false) }
    var webSuggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    val isDark = MiuixTheme.colorScheme.surface.luminance() < 0.5f
    val enabledEngines = remember(engines) { engines.filter { it.enabled } }
    val taggedEngine = state.taggedEngine
    val tagHints = remember(state.query, engines) { EngineTags.suggest(state.query, engines) }

    LaunchedEffect(Unit) {
        visible = true
        runCatching { focusRequester.requestFocus() }
        keyboardController?.show()
    }

    LaunchedEffect(windowInfo.isWindowFocused) {
        if (windowInfo.isWindowFocused) {
            runCatching { focusRequester.requestFocus() }
            keyboardController?.show()
            delay(80)
            runCatching { focusRequester.requestFocus() }
            keyboardController?.show()
        }
    }

    LaunchedEffect(state.query, taggedEngine, state.isUrlQuery, suggestionSource) {
        webSuggestions = emptyList()
        val q = state.query.trim()
        if (q.isEmpty() || q.startsWith('-') || taggedEngine != null || state.isUrlQuery ||
            suggestionSource == SuggestionSourceOption.OFF
        ) return@LaunchedEffect
        delay(150)
        webSuggestions = SuggestionFetcher.fetch(q, suggestionSource, limit = 5)
    }

    val backdrop = rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface)
    val hasLiveBackdrop = bgBitmap != null
    val effectiveBgBlurMode = if (glassStyle.enableGlassBlur) glassStyle.bgBlurMode else OverlayBackgroundBlurMode.NONE

    var rootHeightPx by remember { mutableIntStateOf(0) }
    val contentTopPxState = remember { mutableFloatStateOf(-1f) }
    val listState = rememberLazyListState()
    val listCanScrollForward by remember { derivedStateOf { listState.canScrollForward } }
    val topFadeStrength by animateFloatAsState(
        targetValue = if (listCanScrollForward) 1f else 0f,
        animationSpec = tween(160),
        label = "topEdgeFade",
    )

    // Native Miuix-aligned ink & inner card tokens
    val fgPrimary = if (isDark) Color(0xFFF5F7FA) else Color(0xFF14171F)
    val fgSecondary = if (isDark) Color.White.copy(alpha = 0.66f) else Color(0xFF565E70)
    val fgHint = if (isDark) Color.White.copy(alpha = 0.48f) else Color(0xFF7B8396)
    val fgAccent = MiuixTheme.colorScheme.primary
    val fgChipBg = if (isDark) Color.White.copy(alpha = 0.11f) else Color.Black.copy(alpha = 0.055f)

    // Inner card tokens inside the unified panel (quiet tonal layering, no outer glare)
    val innerCardBg = if (isDark) Color.White.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.84f)
    val innerCardBorder = if (isDark) Color.White.copy(alpha = 0.055f) else Color.Black.copy(alpha = 0.035f)
    val footerDividerColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
    val footerTintBg = if (isDark) Color.Black.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.34f)

    val panelCorner = 22.dp
    val panelShape = RoundedCornerShape(panelCorner)
    val hasQuery = state.query.isNotBlank()
    val defaultEngine = enabledEngines.firstOrNull()
    val combinedSuggestions = if (hasQuery && taggedEngine == null && tagHints.isEmpty() && !state.isUrlQuery) {
        val hist = searchHistory.filter { it.contains(state.query.trim(), ignoreCase = true) && it != state.query.trim() }
        (hist + webSuggestions).distinct().take(5)
    } else {
        emptyList()
    }

    val sectionHasQueryMatches = hasQuery && orderedSections.any { sec ->
        when (sec) {
            SearchSectionType.APPS -> state.apps.isNotEmpty()
            SearchSectionType.SHORTCUTS -> state.shortcuts.isNotEmpty()
            SearchSectionType.BROWSER -> state.browserEntries.isNotEmpty()
            SearchSectionType.CONTACTS -> state.contacts.isNotEmpty()
            SearchSectionType.SMS -> state.smsList.isNotEmpty()
            SearchSectionType.SETTINGS -> state.systemSettings.isNotEmpty()
            SearchSectionType.FILES -> state.localFiles.isNotEmpty()
        }
    }
    val hasIdleClip = !hasQuery && enableClipboardHint && state.clipboardText.isNotBlank()
    val hasIdleApps = !hasQuery && SearchSectionType.APPS in orderedSections && state.apps.isNotEmpty()
    val hasListItems = (taggedEngine != null) ||
        tagHints.isNotEmpty() ||
        (state.calcResult != null) ||
        (state.isUrlQuery && hasQuery) ||
        sectionHasQueryMatches ||
        combinedSuggestions.isNotEmpty() ||
        hasIdleClip ||
        hasIdleApps

    val submitQuery = {
        state.submitSearch(
            input = queryField.text.toString(),
            engines = engines,
            enterOpensFirstResult = enterOpensFirstResult,
            onLaunchApp = { onLaunchApp(it.packageName) },
            onOpenUrl = onOpenUrl,
            onSearchEngine = onSearchEngine,
        )
    }

    ProvideOverlayGlassEnv(
        style = glassStyle,
        backdrop = backdrop,
        hasLiveBackdrop = hasLiveBackdrop,
    ) {
        val env = LocalOverlayGlassEnv.current
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { rootHeightPx = it.height },
        ) {
            // === LAYER 0: LIVE SCREEN BACKDROP (KEPT SHARP UNLESS FULL_SCREEN BLUR EXPLICITLY CHOSEN) ===
            if (bgBitmap != null) {
                val img = remember(bgBitmap) { bgBitmap.asImageBitmap() }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .layerBackdrop(backdrop),
                ) {
                    Image(
                        bitmap = img,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (effectiveBgBlurMode == OverlayBackgroundBlurMode.FULL_SCREEN) {
                                    Modifier.blur((env.blurRadiusDp * 0.42f).dp)
                                } else {
                                    Modifier
                                }
                            ),
                    )
                }
            }

            // === LAYER 0.5: OPTIONAL PROGRESSIVE BLUR ===
            val activeBackdrop = env.backdrop
            if (effectiveBgBlurMode == OverlayBackgroundBlurMode.PROGRESSIVE && rootHeightPx > 0 && activeBackdrop != null) {
                ProgressiveBackdropBlurLayer(
                    backdrop = activeBackdrop,
                    rootHeightPx = rootHeightPx,
                    blurRadiusDp = env.blurRadiusDp,
                    isDark = isDark,
                    contentTopPxState = contentTopPxState,
                )
            }

            // === LAYER 1: SUBTLE GRADIENT SCRIM + TWO-CONTAINER MIUIX OVERLAY ===
            val scrimBrush = remember(isDark) {
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = if (isDark) 0.16f else 0.10f),
                    0.45f to Color.Black.copy(alpha = if (isDark) 0.30f else 0.22f),
                    1f to Color.Black.copy(alpha = if (isDark) 0.46f else 0.34f),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(scrimBrush)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    )
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.BottomCenter,
            ) {
                AnimatedVisibility(
                    visible = visible,
                    enter = slideInVertically(
                        initialOffsetY = { it / 5 },
                        animationSpec = GlassMotion.popupEnter(),
                    ) + fadeIn(GlassMotion.fadeIn()),
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 620.dp)
                            .fillMaxWidth()
                            .onGloballyPositioned { coords ->
                                if (effectiveBgBlurMode == OverlayBackgroundBlurMode.PROGRESSIVE) {
                                    val y = coords.positionInRoot().y
                                    if (kotlin.math.abs(y - contentTopPxState.floatValue) > 2f) {
                                        contentTopPxState.floatValue = y
                                    }
                                }
                            },
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // === CONTAINER 1: UNIFIED MIUIX FLOATING PANEL (ZERO INTER-CARD GAPS, CONSTANT 22dp CORNERS) ===
                        if (hasListItems || enabledEngines.isNotEmpty()) {
                            FloatingGlassSurface(
                                shape = panelShape,
                                cornerRadiusDp = panelCorner,
                                tier = OverlaySurfaceTier.UNIFIED_PANEL,
                                modifier = Modifier.weight(1f, fill = false),
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    // Animate ONLY the results container above the engine bar so the engine footer stays stationary!
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f, fill = false)
                                            .animateContentSize(
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                                    stiffness = Spring.StiffnessMediumLow,
                                                ),
                                            ),
                                    ) {
                                        if (hasListItems) {
                                            LazyColumn(
                                                state = listState,
                                                contentPadding = PaddingValues(10.dp),
                                                modifier = Modifier
                                                    .weight(1f, fill = false)
                                                    .fillMaxWidth()
                                                    .heightIn(max = 396.dp)
                                                    .scrollEndHaptic()
                                                    .overScrollVertical()
                                                    .graphicsLayer {
                                                        compositingStrategy = if (topFadeStrength > 0.005f) {
                                                            CompositingStrategy.Offscreen
                                                        } else CompositingStrategy.Auto
                                                    }
                                                    .drawWithContent {
                                                        drawContent()
                                                        if (topFadeStrength > 0.005f && size.height > 1f) {
                                                            val stop = (30.dp.toPx() / size.height).coerceIn(0.01f, 0.22f)
                                                            drawRect(
                                                                brush = Brush.verticalGradient(
                                                                    0f to Color.Black.copy(alpha = 1f - topFadeStrength),
                                                                    stop to Color.Black,
                                                                    1f to Color.Black,
                                                                ),
                                                                blendMode = BlendMode.DstIn,
                                                            )
                                                        }
                                                    },
                                                reverseLayout = true,
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                if (taggedEngine != null) {
                                                    item(key = "ov_tagged") {
                                                        val (engine, query) = taggedEngine
                                                        FloatingInnerCard(innerCardBg, innerCardBorder) {
                                                            TaggedEngineResultRow(
                                                                engine = engine,
                                                                query = query,
                                                                onClick = { onSearchEngine(engine, query) },
                                                                primaryColor = fgPrimary,
                                                                accentColor = fgSecondary,
                                                            )
                                                        }
                                                    }
                                                } else if (tagHints.isNotEmpty()) {
                                                    item(key = "ov_tag_hints") {
                                                        EngineTagHintsRow(tagHints, onSelect = { onQueryChange("-${it.tag} ") })
                                                    }
                                                }

                                                // Instant Calculator
                                                if (state.calcResult != null) {
                                                    item(key = "ov_calc") {
                                                        FloatingInnerCard(
                                                            bgColor = innerCardBg,
                                                            borderColor = innerCardBorder,
                                                        ) {
                                                            Row(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .clickable { onCopy("计算结果", state.calcResult) }
                                                                    .padding(horizontal = 15.dp, vertical = 12.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                            ) {
                                                                Text(
                                                                    text = "= ${state.calcResult}",
                                                                    style = MiuixTheme.textStyles.title3,
                                                                    color = fgPrimary,
                                                                    fontWeight = FontWeight.Bold,
                                                                )
                                                                EvoSymbolIcon(MiuixIcons.Symbol.Copy, contentDescription = "复制结果", tint = fgSecondary)
                                                            }
                                                        }
                                                    }
                                                }

                                                // Direct URL
                                                if (state.isUrlQuery && hasQuery) {
                                                    item(key = "ov_url") {
                                                        FloatingInnerCard(
                                                            bgColor = innerCardBg,
                                                            borderColor = innerCardBorder,
                                                        ) {
                                                            Row(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .clickable { onOpenUrl(state.query.trim()) }
                                                                    .padding(horizontal = 15.dp, vertical = 11.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                            ) {
                                                                EvoSymbolIcon(MiuixIcons.Symbol.Link, contentDescription = null, tint = fgSecondary)
                                                                Spacer(Modifier.width(10.dp))
                                                                Text(
                                                                    text = state.query.trim(),
                                                                    style = MiuixTheme.textStyles.body2,
                                                                    color = fgPrimary,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis,
                                                                    modifier = Modifier.weight(1f),
                                                                )
                                                                Spacer(Modifier.width(8.dp))
                                                                EvoSymbolIcon(
                                                                    MiuixIcons.Symbol.OpenWithOtherApp,
                                                                    contentDescription = "打开网址",
                                                                    tint = fgSecondary,
                                                                    size = EvoIcons.SizeRow,
                                                                )
                                                            }
                                                        }
                                                    }
                                                }

                                                // Dynamic user-ordered sections (rank #1 sits closest to bottom search pill)
                                                if (hasQuery) {
                                                    for (section in orderedSections) {
                                                        when (section) {
                                                            SearchSectionType.APPS -> if (state.apps.isNotEmpty()) {
                                                                item(key = "ov_apps") {
                                                                    FloatingInnerCard(
                                                                        bgColor = innerCardBg,
                                                                        borderColor = innerCardBorder,
                                                                    ) {
                                                                        val appsToShow = state.apps.take(8)
                                                                        if (appsToShow.size <= 5) {
                                                                            Row(
                                                                                modifier = Modifier
                                                                                    .fillMaxWidth()
                                                                                    .padding(horizontal = 10.dp, vertical = 11.dp),
                                                                                horizontalArrangement = Arrangement.SpaceEvenly,
                                                                            ) {
                                                                                appsToShow.forEach { app ->
                                                                                    GlassAppTile(
                                                                                        packageName = app.packageName,
                                                                                        label = app.label,
                                                                                        isFrozen = app.isFrozen,
                                                                                        labelColor = fgPrimary,
                                                                                        onClick = { onLaunchApp(app.packageName) },
                                                                                        modifier = Modifier.weight(1f),
                                                                                    )
                                                                                }
                                                                                repeat(5 - appsToShow.size) {
                                                                                    Spacer(Modifier.weight(1f))
                                                                                }
                                                                            }
                                                                        } else {
                                                                            LazyRow(
                                                                                modifier = Modifier
                                                                                    .fillMaxWidth()
                                                                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                                            ) {
                                                                                items(appsToShow, key = { it.packageName }) { app ->
                                                                                    GlassAppTile(
                                                                                        packageName = app.packageName,
                                                                                        label = app.label,
                                                                                        isFrozen = app.isFrozen,
                                                                                        labelColor = fgPrimary,
                                                                                        onClick = { onLaunchApp(app.packageName) },
                                                                                        modifier = Modifier.width(56.dp),
                                                                                    )
                                                                                }
                                                                            }
                                                                        }
                                                                    }
                                                                }
                                                            }

                                                            SearchSectionType.SETTINGS -> if (state.systemSettings.isNotEmpty()) {
                                                                item(key = "ov_settings") {
                                                                    FloatingInnerCard(innerCardBg, innerCardBorder) {
                                                                        Column(modifier = Modifier.padding(vertical = 3.dp)) {
                                                                            state.systemSettings.take(3).forEach { item ->
                                                                                SystemSettingResultRow(item, { onOpenSystemSetting(item) }, fgPrimary, fgSecondary)
                                                                            }
                                                                        }
                                                                    }
                                                                }
                                                            }

                                                            SearchSectionType.FILES -> if (state.localFiles.isNotEmpty()) {
                                                                item(key = "ov_files") {
                                                                    FloatingInnerCard(innerCardBg, innerCardBorder) {
                                                                        Column(modifier = Modifier.padding(vertical = 3.dp)) {
                                                                            state.localFiles.take(3).forEach { item ->
                                                                                LocalFileResultRow(item, { onOpenLocalFile(item) }, fgPrimary, fgSecondary)
                                                                            }
                                                                        }
                                                                    }
                                                                }
                                                            }

                                                            SearchSectionType.SHORTCUTS -> if (state.shortcuts.isNotEmpty()) {
                                                                item(key = "ov_shortcuts") {
                                                                    val shortcutRowState = rememberLazyListState()
                                                                    val shortcutCanScroll by remember { derivedStateOf { shortcutRowState.canScrollForward } }
                                                                    val rightFadeStrength by animateFloatAsState(
                                                                        targetValue = if (shortcutCanScroll) 1f else 0f,
                                                                        animationSpec = tween(140),
                                                                        label = "shortcutRightFade",
                                                                    )
                                                                    FloatingInnerCard(
                                                                        bgColor = innerCardBg,
                                                                        borderColor = innerCardBorder,
                                                                    ) {
                                                                        LazyRow(
                                                                            state = shortcutRowState,
                                                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp),
                                                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                                            modifier = Modifier
                                                                                .fillMaxWidth()
                                                                                .graphicsLayer {
                                                                                    compositingStrategy = if (rightFadeStrength > 0.005f) {
                                                                                        CompositingStrategy.Offscreen
                                                                                    } else CompositingStrategy.Auto
                                                                                }
                                                                                .drawWithContent {
                                                                                    drawContent()
                                                                                    if (rightFadeStrength > 0.005f && size.width > 1f) {
                                                                                        val start = (1f - 26.dp.toPx() / size.width).coerceIn(0.75f, 0.99f)
                                                                                        drawRect(
                                                                                            brush = Brush.horizontalGradient(
                                                                                                0f to Color.Black,
                                                                                                start to Color.Black,
                                                                                                1f to Color.Black.copy(alpha = 1f - rightFadeStrength),
                                                                                            ),
                                                                                            blendMode = BlendMode.DstIn,
                                                                                        )
                                                                                    }
                                                                                },
                                                                        ) {
                                                                            items(state.shortcuts.take(8), key = { it.id }) { sc ->
                                                                                Row(
                                                                                    modifier = Modifier
                                                                                        .clip(CircleShape)
                                                                                        .background(fgChipBg)
                                                                                        .clickable { onLaunchShortcut(sc) }
                                                                                        .padding(horizontal = 11.dp, vertical = 6.dp),
                                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                                ) {
                                                                                    ShortcutIconView(
                                                                                        shortcut = sc,
                                                                                        size = 18.dp,
                                                                                    )
                                                                                    Spacer(Modifier.width(6.dp))
                                                                                    Text(
                                                                                        text = sc.name,
                                                                                        style = MiuixTheme.textStyles.footnote1,
                                                                                        color = fgPrimary,
                                                                                        fontWeight = FontWeight.Medium,
                                                                                        maxLines = 1,
                                                                                    )
                                                                                }
                                                                            }
                                                                        }
                                                                    }
                                                                }
                                                            }

                                                            SearchSectionType.BROWSER -> if (state.browserEntries.isNotEmpty()) {
                                                                item(key = "ov_browser") {
                                                                    FloatingInnerCard(
                                                                        bgColor = innerCardBg,
                                                                        borderColor = innerCardBorder,
                                                                    ) {
                                                                        Column(modifier = Modifier.padding(vertical = 3.dp)) {
                                                                            state.browserEntries.take(4).forEach { entry ->
                                                                                BrowserEntryResultRow(
                                                                                    entry = entry,
                                                                                    onClick = { onOpenUrl(entry.url) },
                                                                                    iconSize = 22.dp,
                                                                                    primaryColor = fgPrimary,
                                                                                    secondaryColor = fgSecondary,
                                                                                    accentColor = fgSecondary,
                                                                                    showPillBadge = false,
                                                                                )
                                                                            }
                                                                        }
                                                                    }
                                                                }
                                                            }

                                                            SearchSectionType.CONTACTS -> if (state.contacts.isNotEmpty()) {
                                                                item(key = "ov_contacts") {
                                                                    FloatingInnerCard(
                                                                        bgColor = innerCardBg,
                                                                        borderColor = innerCardBorder,
                                                                    ) {
                                                                        Column(modifier = Modifier.padding(vertical = 3.dp)) {
                                                                            state.contacts.take(3).forEach { c ->
                                                                                ContactResultRow(
                                                                                    item = c,
                                                                                    onOpenCard = { onCopyContact(c) },
                                                                                    onDial = { onDialContact(c) },
                                                                                    onCopy = { onCopyContact(c) },
                                                                                    compact = true,
                                                                                    primaryColor = fgPrimary,
                                                                                    secondaryColor = fgSecondary,
                                                                                    accentColor = fgSecondary,
                                                                                    chipBgColor = fgChipBg,
                                                                                )
                                                                            }
                                                                        }
                                                                    }
                                                                }
                                                            }

                                                            SearchSectionType.SMS -> if (state.smsList.isNotEmpty()) {
                                                                item(key = "ov_sms") {
                                                                    FloatingInnerCard(
                                                                        bgColor = innerCardBg,
                                                                        borderColor = innerCardBorder,
                                                                    ) {
                                                                        Column(modifier = Modifier.padding(vertical = 3.dp)) {
                                                                            state.smsList.take(3).forEach { sms ->
                                                                                Row(
                                                                                    modifier = Modifier
                                                                                        .fillMaxWidth()
                                                                                        .clickable {
                                                                                            val otp = sms.otpCode?.takeIf { it.isNotBlank() }
                                                                                            onCopy(if (otp != null) "验证码" else "短信正文", otp ?: sms.body)
                                                                                        }
                                                                                        .padding(horizontal = 14.dp, vertical = 9.dp),
                                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                                ) {
                                                                                    Column(modifier = Modifier.weight(1f)) {
                                                                                        Text(
                                                                                            text = sms.address,
                                                                                            style = MiuixTheme.textStyles.footnote1,
                                                                                            color = fgPrimary,
                                                                                            fontWeight = FontWeight.SemiBold,
                                                                                            maxLines = 1,
                                                                                            overflow = TextOverflow.Ellipsis,
                                                                                        )
                                                                                        Text(
                                                                                            text = sms.body,
                                                                                            style = MiuixTheme.textStyles.footnote2,
                                                                                            color = fgSecondary,
                                                                                            maxLines = 1,
                                                                                            overflow = TextOverflow.Ellipsis,
                                                                                        )
                                                                                    }
                                                                                    val otp = sms.otpCode
                                                                                    if (!otp.isNullOrBlank()) {
                                                                                        Spacer(Modifier.width(8.dp))
                                                                                        Box(
                                                                                            modifier = Modifier
                                                                                                .clip(CircleShape)
                                                                                                .background(fgChipBg)
                                                                                                .padding(horizontal = 9.dp, vertical = 4.dp),
                                                                                        ) {
                                                                                            Text(
                                                                                                text = otp,
                                                                                                style = MiuixTheme.textStyles.footnote2,
                                                                                                color = fgAccent,
                                                                                                fontWeight = FontWeight.SemiBold,
                                                                                            )
                                                                                        }
                                                                                    }
                                                                                }
                                                                            }
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }

                                                // Live Search Suggestions
                                                if (combinedSuggestions.isNotEmpty()) {
                                                    item(key = "ov_suggestions") {
                                                        FloatingInnerCard(
                                                            bgColor = innerCardBg,
                                                            borderColor = innerCardBorder,
                                                        ) {
                                                            Column(modifier = Modifier.padding(vertical = 3.dp)) {
                                                                combinedSuggestions.forEach { sug ->
                                                                    Row(
                                                                        modifier = Modifier
                                                                            .fillMaxWidth()
                                                                            .clickable {
                                                                                if (defaultEngine != null) onSearchEngine(defaultEngine, sug)
                                                                                else onQueryChange(sug)
                                                                            }
                                                                            .padding(horizontal = 14.dp, vertical = 9.dp),
                                                                        verticalAlignment = Alignment.CenterVertically,
                                                                    ) {
                                                                        EvoSymbolIcon(MiuixIcons.Symbol.Search, contentDescription = null, tint = fgSecondary, size = EvoIcons.SizeInline)
                                                                        Spacer(Modifier.width(10.dp))
                                                                        Text(
                                                                            text = sug,
                                                                            style = MiuixTheme.textStyles.body2,
                                                                            color = fgPrimary,
                                                                            maxLines = 1,
                                                                            overflow = TextOverflow.Ellipsis,
                                                                            modifier = Modifier.weight(1f),
                                                                        )
                                                                        Box(
                                                                            modifier = Modifier
                                                                                .size(32.dp)
                                                                                .clip(CircleShape)
                                                                                .clickable(onClickLabel = "填入搜索词") { onQueryChange(sug) },
                                                                            contentAlignment = Alignment.Center,
                                                                        ) {
                                                                            EvoInsertArrowIcon(tint = fgSecondary)
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }

                                                // Idle Compact Clipboard Strip
                                                if (hasIdleClip) {
                                                    item(key = "ov_clip") {
                                                        val directMatch = state.clipboardDirectMatch?.takeIf {
                                                            it.sourceText == state.clipboardText
                                                        }
                                                        FloatingInnerCard(
                                                            bgColor = innerCardBg,
                                                            borderColor = innerCardBorder,
                                                            cornerRadius = 14.dp,
                                                        ) {
                                                            Row(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .clickable { onQueryChange(state.clipboardText) }
                                                                    .padding(start = 12.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                            ) {
                                                                EvoSymbolIcon(MiuixIcons.Symbol.Paste, contentDescription = null, tint = fgSecondary, size = EvoIcons.SizeInline)
                                                                Spacer(Modifier.width(8.dp))
                                                                Text(
                                                                    text = state.clipboardText,
                                                                    style = MiuixTheme.textStyles.footnote1,
                                                                    color = fgSecondary,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis,
                                                                    modifier = Modifier.weight(1f),
                                                                )
                                                                if (directMatch != null) {
                                                                    Row(
                                                                        modifier = Modifier
                                                                            .clip(CircleShape)
                                                                            .background(MiuixTheme.colorScheme.primaryContainer, CircleShape)
                                                                            .clickable { onLaunchCopyDirect(directMatch) }
                                                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                                                        verticalAlignment = Alignment.CenterVertically,
                                                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                                    ) {
                                                                        EvoSymbolIcon(
                                                                            MiuixIcons.Symbol.OpenWithOtherApp,
                                                                            contentDescription = null,
                                                                            tint = MiuixTheme.colorScheme.onPrimaryContainer,
                                                                            size = 14.dp,
                                                                        )
                                                                        Text(
                                                                            text = directMatch.appName,
                                                                            style = MiuixTheme.textStyles.footnote2,
                                                                            color = MiuixTheme.colorScheme.onPrimaryContainer,
                                                                            fontWeight = FontWeight.Medium,
                                                                            maxLines = 1,
                                                                        )
                                                                    }
                                                                } else {
                                                                    Box(
                                                                        modifier = Modifier
                                                                            .size(30.dp)
                                                                            .clip(CircleShape)
                                                                            .clickable { onOpenJieba(state.clipboardText) },
                                                                        contentAlignment = Alignment.Center,
                                                                    ) {
                                                                        EvoSymbolIcon(MiuixIcons.Symbol.Cut, contentDescription = "分词", tint = fgSecondary, size = EvoIcons.SizeInline)
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }

                                                // Idle Frequent Apps (5-icon grid)
                                                if (hasIdleApps) {
                                                    item(key = "ov_idle_apps") {
                                                        val topFive = state.apps.take(5)
                                                        FloatingInnerCard(
                                                            bgColor = innerCardBg,
                                                            borderColor = innerCardBorder,
                                                        ) {
                                                            Row(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .padding(horizontal = 8.dp, vertical = 11.dp),
                                                                horizontalArrangement = Arrangement.SpaceEvenly,
                                                            ) {
                                                                topFive.forEach { app ->
                                                                    GlassAppTile(
                                                                        packageName = app.packageName,
                                                                        label = app.label,
                                                                        isFrozen = app.isFrozen,
                                                                        labelColor = fgPrimary,
                                                                        onClick = { onLaunchApp(app.packageName) },
                                                                        modifier = Modifier.weight(1f),
                                                                    )
                                                                }
                                                                repeat(5 - topFive.size) {
                                                                    Spacer(Modifier.weight(1f))
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            if (enabledEngines.isNotEmpty()) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(0.5.dp)
                                                        .background(footerDividerColor),
                                                )
                                            }
                                        }
                                    }

                                    // === STATIONARY INTEGRATED ENGINE FOOTER INSIDE THE UNIFIED PANEL ===
                                    if (enabledEngines.isNotEmpty()) {
                                        val showIcon = engineDisplayMode != ItemDisplayMode.TEXT_ONLY
                                        val showText = engineDisplayMode != ItemDisplayMode.ICON_ONLY
                                        LazyRow(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .background(footerTintBg),
                                            horizontalArrangement = Arrangement.spacedBy(if (showText) 6.dp else 4.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            items(enabledEngines, key = { it.id }) { engine ->
                                                val onEngineClick = {
                                                    val input = queryField.text.toString()
                                                    val query = EngineTags.resolve(input, engines)?.second ?: input.trim()
                                                    onSearchEngine(engine, query)
                                                }
                                                if (showText) {
                                                    Row(
                                                        modifier = Modifier
                                                            .clip(CircleShape)
                                                            .background(fgChipBg)
                                                            .clickable(onClick = onEngineClick)
                                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        if (showIcon) {
                                                            AppIconView(
                                                                packageName = "",
                                                                fallbackLetter = engine.shortLabel.ifBlank { engine.name },
                                                                customIconPath = engine.customIconPath,
                                                                size = 16.dp,
                                                            )
                                                            Spacer(Modifier.width(5.dp))
                                                        }
                                                        Text(
                                                            text = engine.name,
                                                            style = MiuixTheme.textStyles.footnote1,
                                                            color = fgPrimary,
                                                            fontWeight = FontWeight.Medium,
                                                        )
                                                    }
                                                } else {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(34.dp)
                                                            .clip(CircleShape)
                                                            .clickable(onClick = onEngineClick),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        AppIconView(
                                                            packageName = "",
                                                            fallbackLetter = engine.shortLabel.ifBlank { engine.name },
                                                            customIconPath = engine.customIconPath,
                                                            size = 22.dp,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // === CONTAINER 2: SOLE HERO LIQUID GLASS SEARCH PILL ===
                        FloatingGlassSurface(
                            shape = CircleShape,
                            cornerRadiusDp = 26.dp,
                            tier = OverlaySurfaceTier.HERO_GLASS,
                            modifier = Modifier.height(52.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = {},
                                    )
                                    .padding(start = 18.dp, end = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                EvoSymbolIcon(
                                    MiuixIcons.Symbol.Search,
                                    contentDescription = null,
                                    tint = fgPrimary.copy(alpha = 0.85f),
                                    size = 20.dp,
                                )
                                Spacer(Modifier.width(11.dp))

                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    if (queryField.text.isEmpty()) {
                                        Text(
                                            text = "全局搜索",
                                            style = MiuixTheme.textStyles.body1,
                                            color = fgHint,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    BasicTextField(
                                        state = queryField,
                                        lineLimits = TextFieldLineLimits.SingleLine,
                                        textStyle = MiuixTheme.textStyles.body1.copy(
                                            color = fgPrimary,
                                            fontWeight = FontWeight.Normal,
                                        ),
                                        cursorBrush = SolidColor(fgAccent),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                        onKeyboardAction = { submitQuery() },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(focusRequester),
                                    )
                                }

                                if (queryField.text.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .clickable { onQueryChange("") },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        EvoSymbolIcon(MiuixIcons.Symbol.Clear, contentDescription = "清除", tint = fgSecondary, size = EvoIcons.SizeRow)
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .clickable(onClick = onOpenQr),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    EvoSymbolIcon(
                                        MiuixIcons.Symbol.Scan,
                                        contentDescription = "扫码",
                                        tint = fgPrimary.copy(alpha = 0.88f),
                                        size = 20.dp,
                                    )
                                }

                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "搜索",
                                    style = MiuixTheme.textStyles.headline2,
                                    color = fgPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { if (queryField.text.isNotBlank()) submitQuery() else onDismiss() }
                                        .padding(horizontal = 4.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassAppTile(
    packageName: String,
    label: String,
    isFrozen: Boolean,
    labelColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            AppIconView(
                packageName = packageName,
                fallbackLetter = label,
                size = 46.dp,
                modifier = if (isFrozen) Modifier.alpha(0.58f) else Modifier,
            )
            if (isFrozen) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(Color(0xD91E293B)),
                    contentAlignment = Alignment.Center,
                ) {
                    EvoSymbolIcon(
                        MiuixIcons.Symbol.FreezePanes,
                        contentDescription = "已冻结",
                        tint = EvoIcons.FrozenBadgeTint,
                        size = EvoIcons.SizeMicro,
                    )
                }
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote2,
            color = if (isFrozen) labelColor.copy(alpha = 0.65f) else labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}