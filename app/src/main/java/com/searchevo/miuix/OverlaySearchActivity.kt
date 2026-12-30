package com.searchevo.miuix

import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.view.Choreographer
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.searchevo.miuix.data.AppShortcutItem
import com.searchevo.miuix.data.ContactItem
import com.searchevo.miuix.data.CopyDirectMatch
import com.searchevo.miuix.data.EngineTags
import com.searchevo.miuix.data.InstalledApp
import com.searchevo.miuix.data.ItemDisplayMode
import com.searchevo.miuix.data.LocalFileItem
import com.searchevo.miuix.data.SearchEngine
import com.searchevo.miuix.data.SearchSectionType
import com.searchevo.miuix.data.ShortcutLaunchResult
import com.searchevo.miuix.data.isShellShortcut
import com.searchevo.miuix.data.SuggestionFetcher
import com.searchevo.miuix.data.SuggestionSourceOption
import com.searchevo.miuix.data.SystemSettingItem
import com.searchevo.miuix.data.orderedEnabledSearchSections
import com.searchevo.miuix.data.sortedEngines
import com.searchevo.miuix.service.EvoAccessibilityService
import com.searchevo.miuix.ui.resolveFeedback
import com.searchevo.miuix.ui.HyperGlassHelper
import com.searchevo.miuix.ui.SearchAppMenu
import com.searchevo.miuix.ui.SearchAppMenuState
import com.searchevo.miuix.ui.behindModal
import com.searchevo.miuix.ui.recordScene
import com.searchevo.miuix.ui.SearchEvoViewModel
import com.searchevo.miuix.ui.SearchUiState
import com.searchevo.miuix.ui.components.AppIconView
import com.searchevo.miuix.ui.components.ShortcutIconView
import com.searchevo.miuix.ui.components.BrowserEntryResultRow
import com.searchevo.miuix.ui.components.ClipboardHintContent
import com.searchevo.miuix.ui.components.ContactResultRow
import com.searchevo.miuix.ui.components.EngineItemChip
import com.searchevo.miuix.ui.components.EngineTagHintsRow
import com.searchevo.miuix.ui.components.EvoIcons
import com.searchevo.miuix.ui.components.EvoInsertArrowIcon
import com.searchevo.miuix.ui.components.EvoSymbolIcon
import com.searchevo.miuix.ui.components.FloatingOverlayScene
import com.searchevo.miuix.ui.components.FloatingResultPanel
import com.searchevo.miuix.ui.components.LocalFileResultRow
import com.searchevo.miuix.ui.components.SystemSettingResultRow
import com.searchevo.miuix.ui.components.TaggedEngineResultRow
import com.searchevo.miuix.ui.components.disableOverlayWindowTransition
import com.searchevo.miuix.ui.submitSearch
import com.searchevo.miuix.ui.theme.SearchEvoTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import java.util.concurrent.atomic.AtomicBoolean
import top.yukonga.miuix.kmp.anim.folmeSpring
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassFloatingToolbar
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.utils.overScrollHorizontal
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassMotion
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Clear
import top.yukonga.miuix.kmp.icon.symbol.Copy
import top.yukonga.miuix.kmp.icon.symbol.FreezePanes
import top.yukonga.miuix.kmp.icon.symbol.Link
import top.yukonga.miuix.kmp.icon.symbol.OpenWithOtherApp
import top.yukonga.miuix.kmp.icon.symbol.Scan
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

/** Floating search: a results panel with a fixed engine row, above the search toolbar. */
class OverlaySearchActivity : ComponentActivity() {

    private val viewModel: SearchEvoViewModel by viewModels()
    private val panelVisibility = MutableTransitionState(false)
    internal var backdropBitmap by mutableStateOf<Bitmap?>(null)
        private set
    internal var isBackdropCaptureReady: () -> Boolean = {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            isRuntimeShaderSupported() &&
            EvoAccessibilityService.instance != null
    }
    internal var deferredBackdropCapture: suspend () -> Bitmap? = {
        EvoAccessibilityService.instance?.captureOverlayBackdrop()
    }
    internal var shadeSettleDelayMs = 220L
    private var awaitingBackdropCapture by mutableStateOf(false)
    private val windowFocused = MutableStateFlow(false)
    private var backdropCaptureJob: Job? = null
    private var backdropCaptureGeneration = 0
    private val clipboardTrampolineTemplate = mutableStateOf<String?>(null)
    private var clipboardTrampolineName: String = ""
    private val clipboardDispatched = AtomicBoolean(false)

    companion object {
        const val EXTRA_CLIPBOARD_SEARCH_TEMPLATE = "extra_clipboard_search_template"
        const val EXTRA_CLIPBOARD_SEARCH_NAME = "extra_clipboard_search_name"
        const val EXTRA_BACKDROP_PREATTEMPTED = "extra_backdrop_preattempted"
        const val EXTRA_WAIT_FOR_SHADE_COLLAPSE = "extra_wait_for_shade_collapse"
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun setSoftInputState(stateFlag: Int) {
        // Change the initial IME state without overriding the manifest's resize policy.
        val flags = window.attributes.softInputMode and WindowManager.LayoutParams.SOFT_INPUT_MASK_STATE.inv()
        window.setSoftInputMode(flags or stateFlag)
    }

    private fun cancelDeferredBackdropCapture() {
        backdropCaptureGeneration++
        backdropCaptureJob?.cancel()
        backdropCaptureJob = null
    }

    private fun revealPanel(captured: Bitmap?) {
        backdropBitmap = captured
        panelVisibility.targetState = true
        awaitingBackdropCapture = false
        setSoftInputState(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE)
    }

    private fun handleIntent(intent: Intent?) {
        val tpl = intent?.getStringExtra(EXTRA_CLIPBOARD_SEARCH_TEMPLATE)?.trim().orEmpty()
        if (tpl.isNotEmpty()) {
            cancelDeferredBackdropCapture()
            awaitingBackdropCapture = false
            clipboardTrampolineTemplate.value = tpl
            clipboardTrampolineName = intent?.getStringExtra(EXTRA_CLIPBOARD_SEARCH_NAME)?.trim().orEmpty().ifBlank { "搜索" }
            clipboardDispatched.set(false)
            backdropBitmap = null
            setSoftInputState(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN)
        } else {
            clipboardTrampolineTemplate.value = null
            clipboardDispatched.set(false)
            // A second invocation can reverse an unfinished dismissal in this singleInstance window.
            val panelAlreadyDrawn = panelVisibility.currentState || panelVisibility.targetState || !panelVisibility.isIdle
            val pending = HyperGlassHelper.consumePendingOverlayScreenshot()
            val preAttempted = intent?.getBooleanExtra(EXTRA_BACKDROP_PREATTEMPTED, false) == true
            val waitForShadeCollapse = intent?.getBooleanExtra(EXTRA_WAIT_FOR_SHADE_COLLAPSE, false) == true
            val glassBlurWanted = SearchEvoApp.instance.settingsStore.currentSnapshot()?.enableGlassBlur ?: true
            if (pending != null || panelAlreadyDrawn || preAttempted || !glassBlurWanted || !isBackdropCaptureReady()) {
                cancelDeferredBackdropCapture()
                revealPanel(pending ?: backdropBitmap.takeIf { panelAlreadyDrawn })
            } else {
                startDeferredBackdropCapture(waitForShadeCollapse)
            }
        }
    }

    private fun startDeferredBackdropCapture(waitForShadeCollapse: Boolean) {
        val generation = ++backdropCaptureGeneration
        backdropCaptureJob?.cancel()
        backdropBitmap = null
        awaitingBackdropCapture = true
        setSoftInputState(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN)
        backdropCaptureJob = lifecycleScope.launch {
            var captured: Bitmap? = null
            try {
                val enableGlassBlur = withTimeoutOrNull(300L) {
                    SearchEvoApp.instance.settingsStore.settingsFlow.first().enableGlassBlur
                } ?: (SearchEvoApp.instance.settingsStore.currentSnapshot()?.enableGlassBlur ?: true)
                if (enableGlassBlur && isBackdropCaptureReady() && awaitCleanFrameForBackdrop(waitForShadeCollapse)) {
                    captured = deferredBackdropCapture()
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                captured = null
            } finally {
                if (generation == backdropCaptureGeneration) {
                    backdropCaptureJob = null
                    if (!isFinishing && !isDestroyed && clipboardTrampolineTemplate.value == null && awaitingBackdropCapture) {
                        revealPanel(captured)
                    } else {
                        captured?.recycle()
                    }
                } else {
                    captured?.recycle()
                }
            }
        }
    }

    private suspend fun awaitCleanFrameForBackdrop(waitForShadeCollapse: Boolean): Boolean {
        val focused = withTimeoutOrNull(1_000L) {
            if (!hasWindowFocus()) windowFocused.first { it }
            true
        } == true
        if (!focused || isFinishing) return false
        if (waitForShadeCollapse && shadeSettleDelayMs > 0L) {
            delay(shadeSettleDelayMs)
        }
        if (isFinishing || !hasWindowFocus()) return false
        withTimeoutOrNull(250L) { awaitNextFrame() }
        return !isFinishing && hasWindowFocus() && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
    }

    private suspend fun awaitNextFrame() = suspendCancellableCoroutine<Unit> { cont ->
        val choreographer = Choreographer.getInstance()
        val callback = Choreographer.FrameCallback { if (cont.isActive) cont.resume(Unit) }
        choreographer.postFrameCallback(callback)
        cont.invokeOnCancellation { choreographer.removeFrameCallback(callback) }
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
            window.decorView.post { viewModel.refreshClipboard() }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        windowFocused.value = hasFocus
        if (hasFocus) {
            if (clipboardTrampolineTemplate.value != null) {
                window.decorView.post { dispatchPendingClipboardSearch() }
            } else {
                window.decorView.post { viewModel.refreshClipboard() }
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
                    delay(650)
                    dispatchPendingClipboardSearch()
                }
                Box(modifier = Modifier.fillMaxSize())
                return@setContent
            }
            if (awaitingBackdropCapture) {
                Box(modifier = Modifier.fillMaxSize())
                return@setContent
            }

            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val state by viewModel.searchState.collectAsStateWithLifecycle()
            val bgBitmap = backdropBitmap.takeIf { settings.enableGlassBlur }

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
                val menu = remember { SearchAppMenuState() }
                val notices = remember { SnackbarHostState() }
                val scope = rememberCoroutineScope()
                fun showNotice(message: String) {
                    scope.launch {
                        notices.newestSnackbarData()?.dismiss()
                        notices.showSnackbar(message)
                    }
                }
                fun finishOrNotice(opened: Boolean, error: String) {
                    if (opened) finish() else showNotice(error)
                }
                fun dialPhone(number: String) {
                    if (viewModel.repository.dialPhone(number)) finish()
                    else showNotice(getString(R.string.dial_unavailable))
                }
                OverlayQuickSearchPanel(
                    state = state,
                    notices = notices,
                    menu = menu,
                    appMenu = { backdrop, launchShortcut ->
                        SearchAppMenu(
                            menu = menu,
                            viewModel = viewModel,
                            searchState = state,
                            settings = settings,
                            backdrop = backdrop,
                            onLaunchShortcut = launchShortcut,
                            onShowNotice = ::showNotice,
                            onExternalLaunch = ::finish,
                        )
                    },
                    queryField = viewModel.queryField,
                    bgBitmap = bgBitmap,
                    enableGlassBlur = settings.enableGlassBlur,
                    searchHistory = settings.searchHistory,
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
                                val feedback = result.resolveFeedback(label = sc.name, isShell = true)
                                if (feedback != null) {
                                    val duration = if (feedback.isLong) Toast.LENGTH_LONG else Toast.LENGTH_SHORT
                                    android.os.Handler(android.os.Looper.getMainLooper()).post {
                                        Toast.makeText(appContext, feedback.message, duration).show()
                                    }
                                }
                            }
                            finish()
                        } else {
                            viewModel.launchShortcutAsync(sc) { result ->
                                val feedback = result.resolveFeedback(label = sc.name, isShell = false)
                                when (result) {
                                    is ShortcutLaunchResult.Launched -> {
                                        if (feedback != null) {
                                            val duration = if (feedback.isLong) Toast.LENGTH_LONG else Toast.LENGTH_SHORT
                                            Toast.makeText(this, feedback.message, duration).show()
                                        }
                                        finish()
                                    }
                                    is ShortcutLaunchResult.Failed -> {
                                        if (feedback != null) showNotice(feedback.message)
                                    }
                                }
                            }
                        }
                    },
                    onOpenUrl = { url ->
                        finishOrNotice(viewModel.repository.openUrl(url, settings.useCustomTabs), getString(R.string.open_url_failed))
                    },
                    onLaunchCopyDirect = { match -> finishOrNotice(viewModel.launchCopyDirect(match), "无法打开「${match.appName}」") },
                    onSearchEngine = { engine, query ->
                        lifecycleScope.launch {
                            val effectiveQuery = query.trim().ifEmpty { viewModel.repository.readClipboardText() }
                            if (effectiveQuery.isBlank()) {
                                showNotice("剪贴板为空")
                            } else {
                                finishOrNotice(
                                    viewModel.repository.searchWithEngine(engine, effectiveQuery),
                                    "无法打开「${engine.name}」",
                                )
                            }
                        }
                    },
                    onOpenSystemSetting = { finishOrNotice(viewModel.openSystemSetting(it), "此设备不支持此设置入口") },
                    onOpenLocalFile = { finishOrNotice(viewModel.openLocalFile(it), "无法打开文件") },
                    onDialPhone = ::dialPhone,
                    onComposeSms = { phone ->
                        finishOrNotice(viewModel.repository.composeSms(phone), getString(R.string.sms_unavailable))
                    },
                    onDialContact = { c ->
                        viewModel.recordContactUse(c.id)
                        dialPhone(c.phone)
                    },
                    onCopyContact = { c ->
                        viewModel.recordContactUse(c.id)
                        viewModel.repository.copyToClipboard(c.name, c.phone.ifBlank { c.name })
                        showNotice("已复制：${c.name}")
                    },
                    onCopy = { label, text ->
                        viewModel.repository.copyToClipboard(label, text)
                        showNotice("已复制：$label")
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
                    visibility = panelVisibility,
                    onDismissFinished = ::finish,
                )
            }
        }
    }

    override fun finish() {
        cancelDeferredBackdropCapture()
        // Android can still draw the finishing window. Don't recompose it with opaque surfaces.
        super.finish()
        disableOverlayWindowTransition()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations && !isFinishing) finish()
    }

    override fun onDestroy() {
        cancelDeferredBackdropCapture()
        super.onDestroy()
        backdropBitmap = null
    }
}

@Composable
private fun OverlayQuickSearchPanel(
    state: SearchUiState,
    queryField: TextFieldState,
    bgBitmap: Bitmap?,
    enableGlassBlur: Boolean,
    searchHistory: List<String>,
    orderedSections: List<SearchSectionType>,
    enableClipboardHint: Boolean,
    engineDisplayMode: ItemDisplayMode,
    suggestionSource: SuggestionSourceOption,
    engines: List<SearchEngine>,
    enterOpensFirstResult: Boolean,
    onQueryChange: (String) -> Unit,
    onLaunchApp: (String) -> Unit,
    menu: SearchAppMenuState,
    notices: SnackbarHostState,
    appMenu: @Composable (Backdrop?, (AppShortcutItem) -> Unit) -> Unit,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onOpenUrl: (String) -> Unit,
    onLaunchCopyDirect: (CopyDirectMatch) -> Unit,
    onSearchEngine: (SearchEngine, String) -> Unit,
    onOpenSystemSetting: (SystemSettingItem) -> Unit,
    onOpenLocalFile: (LocalFileItem) -> Unit,
    onDialPhone: (String) -> Unit,
    onComposeSms: (String) -> Unit,
    onDialContact: (ContactItem) -> Unit,
    onCopyContact: (ContactItem) -> Unit,
    onCopy: (String, String) -> Unit,
    onOpenQr: () -> Unit,
    onOpenJieba: (String) -> Unit,
    visibility: MutableTransitionState<Boolean>,
    onDismissFinished: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val windowInfo = LocalWindowInfo.current
    val showing = visibility.targetState
    val onDismiss = { visibility.targetState = false }
    BackHandler(enabled = menu.selected == null, onBack = onDismiss)

    // Keep the glass scene, scrim and results mounted until the same transition settles.
    // Hold State<Float> without `by` so 120Hz frames update graphicsLayer only (0 recompositions).
    val motion = rememberTransition(visibility, label = "quickSearch")
    val opacityState = motion.animateFloat(
        transitionSpec = { if (targetState) GlassMotion.fadeIn() else GlassMotion.fadeOut() },
        label = "quickSearchOpacity",
    ) { if (it) 1f else 0f }
    val enterProgressState = motion.animateFloat(
        transitionSpec = {
            if (targetState) folmeSpring(damping = 0.90f, response = 0.26f)
            else folmeSpring(damping = 0.98f, response = 0.18f)
        },
        label = "quickSearchProgress",
    ) { if (it) 1f else 0f }
    if (!showing && visibility.isIdle) {
        LaunchedEffect(visibility) {
            if (!visibility.targetState) onDismissFinished()
        }
    }

    // Don't let the panel follow the keyboard all the way down as it retracts.
    val ime = WindowInsets.ime
    val density = LocalDensity.current
    val enterShiftPx = with(density) { 18.dp.toPx() }
    val keyboardInsets = remember(showing, ime, density) {
        if (showing) ime else WindowInsets(bottom = ime.getBottom(density))
    }
    var webSuggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    val isDark = MiuixTheme.colorScheme.surface.luminance() < 0.5f
    val enabledEngines = remember(engines) { engines.filter { it.enabled } }
    val taggedEngine = state.taggedEngine
    val tagHints = remember(state.query, engines) { EngineTags.suggest(state.query, engines) }

    val onLongPressApp = menu::open
    // Wait for the field to be placed, and never steal focus back from the sheet.
    LaunchedEffect(showing, windowInfo.isWindowFocused) {
        if (!windowInfo.isWindowFocused) return@LaunchedEffect
        if (!showing) {
            keyboardController?.hide()
            return@LaunchedEffect
        }
        androidx.compose.runtime.withFrameNanos { }
        if (visibility.targetState && menu.selected == null && focusRequester.requestFocus()) keyboardController?.show()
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

    val listState = rememberLazyListState()
    LaunchedEffect(state.query) { listState.requestScrollToItem(0) }
    val listCanScrollForward by remember { derivedStateOf { listState.canScrollForward } }
    val topFadeStrengthState = animateFloatAsState(
        targetValue = if (listCanScrollForward) 1f else 0f,
        animationSpec = tween(160),
        label = "topEdgeFade",
    )

    val colors = MiuixTheme.colorScheme
    val fgPrimary = colors.onSurface
    val fgSecondary = colors.onSurfaceVariantSummary
    val fgHint = colors.onSurfaceVariantActions
    val fgAccent = colors.primary
    val fgChipBg = colors.onSurface.copy(alpha = if (isDark) 0.11f else 0.055f)
    val footerDividerColor = colors.onSurface.copy(alpha = 0.07f)
    val footerTintBg = colors.surfaceContainer.copy(alpha = 0.34f)

    val hasQuery = state.query.isNotBlank()
    val defaultEngine = enabledEngines.firstOrNull()
    val combinedSuggestions = remember(hasQuery, taggedEngine, tagHints, state.isUrlQuery, state.query, searchHistory, webSuggestions) {
        if (hasQuery && taggedEngine == null && tagHints.isEmpty() && !state.isUrlQuery) {
            val trimmed = state.query.trim()
            val hist = searchHistory.filter { it.contains(trimmed, ignoreCase = true) && it != trimmed }
            (hist + webSuggestions).distinct().take(5)
        } else {
            emptyList()
        }
    }

    val firstMatch = remember(hasQuery, orderedSections, state) {
        if (!hasQuery) null else orderedSections.firstOrNull { sec ->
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
    }
    // Index 0 is next to the fixed engine bar. Don't let LazyColumn anchor on the previous
    // section's key when a higher-priority result arrives late. Respect manual scrolling.
    val pinnedToEngines = !listState.canScrollBackward && !listState.isScrollInProgress
    LaunchedEffect(firstMatch) {
        if (firstMatch != null && pinnedToEngines) listState.requestScrollToItem(0)
    }
    val idleClip = state.clipboard?.takeIf { !hasQuery && enableClipboardHint }
    val hasIdleApps = !hasQuery && SearchSectionType.APPS in orderedSections && state.apps.isNotEmpty()
    val hasListItems = (taggedEngine != null) ||
        tagHints.isNotEmpty() ||
        (state.calcResult != null) ||
        (state.isUrlQuery && hasQuery) ||
        firstMatch != null ||
        combinedSuggestions.isNotEmpty() ||
        idleClip != null ||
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

    val panelItemModifier = Modifier
    FloatingOverlayScene(enabled = bgBitmap != null) { backdrop ->
        OverlayPanelHost(
            modifier = Modifier.fillMaxSize()
                .graphicsLayer { alpha = opacityState.value }
                .onPreviewKeyEvent {
                    when {
                        !visibility.targetState -> true
                        it.key == Key.Escape && menu.selected == null -> { onDismiss(); true }
                        else -> false
                    }
                }
                .pointerInput(visibility) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (!visibility.targetState) event.changes.forEach { it.consume() }
                        }
                    }
                },
            menuActive = menu.selected != null || !showing,
            // Record the panel backdrop only while the app action sheet is alive (saves a full-screen FBO during search).
            recordPanel = enableGlassBlur && isRuntimeShaderSupported() && menu.selected != null,
            notices = notices,
            menu = { page -> appMenu(page, onLaunchShortcut) },
        ) {
            if (bgBitmap != null) {
                val img = remember(bgBitmap) { bgBitmap.asImageBitmap() }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .recordScene(backdrop),
                ) {
                    Image(
                        bitmap = img,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            // The scrim is outside the scene sampled by both surfaces.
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
                    .pointerInput(onDismiss) { detectTapGestures { onDismiss() } }
                    .windowInsetsPadding(
                        WindowInsets.systemBars
                            .union(WindowInsets.displayCutout)
                            .union(WindowInsets.captionBar)
                            .union(keyboardInsets),
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Box(
                    Modifier.graphicsLayer {
                        val p = enterProgressState.value
                        transformOrigin = TransformOrigin(0.5f, 1f)
                        val s = 0.95f + 0.05f * p
                        scaleX = s
                        scaleY = s
                        translationY = (1f - p) * enterShiftPx
                    },
                ) {
                    Column(
                        modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (hasListItems || enabledEngines.isNotEmpty()) {
                            FloatingResultPanel(backdrop, Modifier.weight(1f, fill = false)) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    // Resize towards the top without moving the engine row.
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f, fill = false)
                                            .animateContentSize(
                                                alignment = Alignment.BottomCenter,
                                                animationSpec = folmeSpring(damping = 0.94f, response = 0.24f),
                                            ),
                                    ) {
                                        if (hasListItems) {
                                            LazyColumn(
                                                state = listState,
                                                overscrollEffect = null,
                                                contentPadding = PaddingValues(10.dp),
                                                modifier = Modifier
                                                    .weight(1f, fill = false)
                                                    .fillMaxWidth()
                                                    .heightIn(max = 396.dp)
                                                    .scrollEndHaptic()
                                                    .overScrollVertical()
                                                    .graphicsLayer {
                                                        compositingStrategy = if (topFadeStrengthState.value > 0.005f) {
                                                            CompositingStrategy.Offscreen
                                                        } else CompositingStrategy.Auto
                                                    }
                                                    .drawWithContent {
                                                        drawContent()
                                                        val fade = topFadeStrengthState.value
                                                        if (fade > 0.005f && size.height > 1f) {
                                                            val stop = (30.dp.toPx() / size.height).coerceIn(0.01f, 0.22f)
                                                            drawRect(
                                                                brush = Brush.verticalGradient(
                                                                    0f to Color.Black.copy(alpha = 1f - fade),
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
                                                    item(key = "ov_tagged", contentType = "tagged") {
                                                        val (engine, query) = taggedEngine
                                                        GlassCard(
                                                            panelItemModifier
                                                                .fillMaxWidth()
                                                                .animateItem(GlassMotion.fadeIn(), folmeSpring(0.92f, 0.24f), GlassMotion.fadeOut()),
                                                        ) {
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
                                                    item(key = "ov_tag_hints", contentType = "tag_hints") {
                                                        EngineTagHintsRow(
                                                            tagHints,
                                                            onSelect = { onQueryChange("-${it.tag} ") },
                                                            modifier = Modifier.animateItem(GlassMotion.fadeIn(), folmeSpring(0.92f, 0.24f), GlassMotion.fadeOut()),
                                                        )
                                                    }
                                                }

                                                // Instant Calculator
                                                if (state.calcResult != null) {
                                                    item(key = "ov_calc", contentType = "calc") {
                                                        GlassCard(
                                                            Modifier
                                                                .fillMaxWidth()
                                                                .animateItem(GlassMotion.fadeIn(), folmeSpring(0.92f, 0.24f), GlassMotion.fadeOut()),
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
                                                    item(key = "ov_url", contentType = "url") {
                                                        GlassCard(
                                                            Modifier
                                                                .fillMaxWidth()
                                                                .animateItem(GlassMotion.fadeIn(), folmeSpring(0.92f, 0.24f), GlassMotion.fadeOut()),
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
                                                                item(key = "ov_apps", contentType = "apps") {
                                                                    GlassCard(
                                                                        Modifier
                                                                            .fillMaxWidth()
                                                                            .animateItem(GlassMotion.fadeIn(), folmeSpring(0.92f, 0.24f), GlassMotion.fadeOut()),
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
                                                                                    key(app.packageName) {
                                                                                        GlassAppTile(app, fgPrimary, onLaunchApp, onLongPressApp, Modifier.weight(1f))
                                                                                    }
                                                                                }
                                                                                repeat(5 - appsToShow.size) {
                                                                                    Spacer(Modifier.weight(1f))
                                                                                }
                                                                            }
                                                                        } else {
                                                                            LazyRow(
                                                                                overscrollEffect = null,
                                                                                modifier = Modifier
                                                                                    .overScrollHorizontal()
                                                                                    .fillMaxWidth()
                                                                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                                            ) {
                                                                                items(appsToShow, key = { it.packageName }) { app ->
                                                                                    GlassAppTile(app, fgPrimary, onLaunchApp, onLongPressApp, Modifier.width(56.dp))
                                                                                }
                                                                            }
                                                                        }
                                                                    }
                                                                }
                                                            }

                                                            SearchSectionType.SETTINGS -> if (state.systemSettings.isNotEmpty()) {
                                                                item(key = "ov_settings", contentType = "settings") {
                                                                    GlassCard(
                                                                        Modifier
                                                                            .fillMaxWidth()
                                                                            .animateItem(GlassMotion.fadeIn(), folmeSpring(0.92f, 0.24f), GlassMotion.fadeOut()),
                                                                    ) {
                                                                        Column(modifier = Modifier.padding(vertical = 3.dp)) {
                                                                            state.systemSettings.take(3).forEach { item ->
                                                                                SystemSettingResultRow(item, { onOpenSystemSetting(item) }, fgPrimary, fgSecondary)
                                                                            }
                                                                        }
                                                                    }
                                                                }
                                                            }

                                                            SearchSectionType.FILES -> if (state.localFiles.isNotEmpty()) {
                                                                item(key = "ov_files", contentType = "files") {
                                                                    GlassCard(
                                                                        Modifier
                                                                            .fillMaxWidth()
                                                                            .animateItem(GlassMotion.fadeIn(), folmeSpring(0.92f, 0.24f), GlassMotion.fadeOut()),
                                                                    ) {
                                                                        Column(modifier = Modifier.padding(vertical = 3.dp)) {
                                                                            state.localFiles.take(3).forEach { item ->
                                                                                LocalFileResultRow(item, { onOpenLocalFile(item) }, fgPrimary, fgSecondary)
                                                                            }
                                                                        }
                                                                    }
                                                                }
                                                            }

                                                            SearchSectionType.SHORTCUTS -> if (state.shortcuts.isNotEmpty()) {
                                                                item(key = "ov_shortcuts", contentType = "shortcuts") {
                                                                    val shortcutRowState = rememberLazyListState()
                                                                    val shortcutCanScroll by remember { derivedStateOf { shortcutRowState.canScrollForward } }
                                                                    val rightFadeStrengthState = animateFloatAsState(
                                                                        targetValue = if (shortcutCanScroll) 1f else 0f,
                                                                        animationSpec = tween(140),
                                                                        label = "shortcutRightFade",
                                                                    )
                                                                    GlassCard(
                                                                        Modifier
                                                                            .fillMaxWidth()
                                                                            .animateItem(GlassMotion.fadeIn(), folmeSpring(0.92f, 0.24f), GlassMotion.fadeOut()),
                                                                    ) {
                                                                        LazyRow(
                                                                            state = shortcutRowState,
                                                                            overscrollEffect = null,
                                                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp),
                                                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                                            modifier = Modifier.overScrollHorizontal()
                                                                                .fillMaxWidth()
                                                                                .graphicsLayer {
                                                                                    compositingStrategy = if (rightFadeStrengthState.value > 0.005f) {
                                                                                        CompositingStrategy.Offscreen
                                                                                    } else CompositingStrategy.Auto
                                                                                }
                                                                                .drawWithContent {
                                                                                    drawContent()
                                                                                    val fade = rightFadeStrengthState.value
                                                                                    if (fade > 0.005f && size.width > 1f) {
                                                                                        val start = (1f - 26.dp.toPx() / size.width).coerceIn(0.75f, 0.99f)
                                                                                        drawRect(
                                                                                            brush = Brush.horizontalGradient(
                                                                                                0f to Color.Black,
                                                                                                start to Color.Black,
                                                                                                1f to Color.Black.copy(alpha = 1f - fade),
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
                                                                item(key = "ov_browser", contentType = "browser") {
                                                                    GlassCard(
                                                                        Modifier
                                                                            .fillMaxWidth()
                                                                            .animateItem(GlassMotion.fadeIn(), folmeSpring(0.92f, 0.24f), GlassMotion.fadeOut()),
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
                                                                item(key = "ov_contacts", contentType = "contacts") {
                                                                    GlassCard(
                                                                        Modifier
                                                                            .fillMaxWidth()
                                                                            .animateItem(GlassMotion.fadeIn(), folmeSpring(0.92f, 0.24f), GlassMotion.fadeOut()),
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
                                                                item(key = "ov_sms", contentType = "sms") {
                                                                    GlassCard(
                                                                        Modifier
                                                                            .fillMaxWidth()
                                                                            .animateItem(GlassMotion.fadeIn(), folmeSpring(0.92f, 0.24f), GlassMotion.fadeOut()),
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
                                                    item(key = "ov_suggestions", contentType = "suggestions") {
                                                        GlassCard(
                                                            Modifier
                                                                .fillMaxWidth()
                                                                .animateItem(GlassMotion.fadeIn(), folmeSpring(0.92f, 0.24f), GlassMotion.fadeOut()),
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
                                                                            .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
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
                                                                        IconButton(onClick = { onQueryChange(sug) }) {
                                                                            EvoInsertArrowIcon(tint = fgSecondary)
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }

                                                // Idle Compact Clipboard Strip
                                                if (idleClip != null) {
                                                    item(key = "ov_clip", contentType = "clip") {
                                                        GlassCard(
                                                            Modifier
                                                                .fillMaxWidth()
                                                                .animateItem(GlassMotion.fadeIn(), folmeSpring(0.92f, 0.24f), GlassMotion.fadeOut()),
                                                        ) {
                                                            Row(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .clickable { onQueryChange(idleClip.text) }
                                                                    .padding(start = 12.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                            ) {
                                                                ClipboardHintContent(
                                                                    idleClip, onOpenUrl, onLaunchCopyDirect, onOpenJieba,
                                                                    onDialPhone, onComposeSms, compact = true,
                                                                )
                                                            }
                                                        }
                                                    }
                                                }

                                                // Idle Frequent Apps (5-icon grid)
                                                if (hasIdleApps) {
                                                    item(key = "ov_idle_apps", contentType = "idle_apps") {
                                                        val topFive = state.apps.take(5)
                                                        GlassCard(
                                                            Modifier
                                                                .fillMaxWidth()
                                                                .animateItem(GlassMotion.fadeIn(), folmeSpring(0.92f, 0.24f), GlassMotion.fadeOut()),
                                                        ) {
                                                            Row(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .padding(horizontal = 8.dp, vertical = 11.dp),
                                                                horizontalArrangement = Arrangement.SpaceEvenly,
                                                            ) {
                                                                topFive.forEach { app ->
                                                                    key(app.packageName) {
                                                                        GlassAppTile(app, fgPrimary, onLaunchApp, onLongPressApp, Modifier.weight(1f))
                                                                    }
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

                                    if (enabledEngines.isNotEmpty()) {
                                        LazyRow(
                                            modifier = Modifier.fillMaxWidth().background(footerTintBg).overScrollHorizontal(),
                                            overscrollEffect = null,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            items(enabledEngines, key = { it.id }) { engine ->
                                                EngineItemChip(
                                                    engine = engine,
                                                    displayMode = engineDisplayMode,
                                                    containerColor = fgChipBg,
                                                    contentColor = fgPrimary,
                                                    onClick = {
                                                        val input = queryField.text.toString()
                                                        val query = EngineTags.resolve(input, engines)?.second ?: input.trim()
                                                        onSearchEngine(engine, query)
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        GlassFloatingToolbar(
                            modifier = Modifier.fillMaxWidth(),
                            backdrop = backdrop,
                            outSidePadding = PaddingValues(0.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val canSearch = queryField.text.isNotBlank()
                                IconButton(
                                    onClick = {
                                        if (canSearch) submitQuery()
                                        else if (focusRequester.requestFocus()) keyboardController?.show()
                                    },
                                ) {
                                    EvoSymbolIcon(
                                        symbol = MiuixIcons.Symbol.Search,
                                        contentDescription = stringResource(R.string.nav_search),
                                        tint = if (canSearch) fgAccent else fgPrimary,
                                    )
                                }
                                Spacer(Modifier.width(4.dp))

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
                                        readOnly = !showing,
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
                                    IconButton(onClick = { onQueryChange("") }) {
                                        EvoSymbolIcon(MiuixIcons.Symbol.Clear, stringResource(R.string.editor_clear), tint = fgSecondary, size = EvoIcons.SizeRow)
                                    }
                                }

                                IconButton(onClick = onOpenQr) {
                                    EvoSymbolIcon(
                                        MiuixIcons.Symbol.Scan,
                                        contentDescription = stringResource(R.string.qr_scan_title),
                                        tint = fgPrimary,
                                        size = 20.dp,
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

/** The panel samples the screen image. The action sheet samples the panel, never its own scrim. */
@Composable
private fun OverlayPanelHost(
    modifier: Modifier,
    menuActive: Boolean,
    recordPanel: Boolean,
    notices: SnackbarHostState,
    menu: @Composable (Backdrop?) -> Unit,
    content: @Composable () -> Unit,
) {
    val page = if (recordPanel) rememberLayerBackdrop() else null
    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(state = notices) },
    ) { _ ->
        Box(Modifier.fillMaxSize().behindModal(menuActive).recordScene(page)) { content() }
        menu(page)
    }
}

@Composable
private fun GlassAppTile(
    app: InstalledApp,
    labelColor: Color,
    onLaunchApp: (String) -> Unit,
    onLongPressApp: (InstalledApp) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .squircleClip(14.dp)
            .combinedClickable(
                onClick = { onLaunchApp(app.packageName) },
                onLongClickLabel = stringResource(R.string.app_actions),
                onLongClick = { onLongPressApp(app) },
            )
            .padding(horizontal = 2.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            AppIconView(
                packageName = app.packageName,
                fallbackLetter = app.label,
                size = 46.dp,
                modifier = if (app.isFrozen) Modifier.alpha(0.58f) else Modifier,
            )
            if (app.isFrozen) {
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
            text = app.label,
            style = MiuixTheme.textStyles.footnote2,
            color = if (app.isFrozen) labelColor.copy(alpha = 0.65f) else labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}