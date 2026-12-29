package com.searchevo.miuix

import android.app.KeyguardManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.view.Choreographer
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.searchevo.miuix.data.ActionRouter
import com.searchevo.miuix.data.ItemDisplayMode
import com.searchevo.miuix.data.OcrCaptureMode
import com.searchevo.miuix.data.OcrConfig
import com.searchevo.miuix.data.OcrEngineOption
import com.searchevo.miuix.data.SearchEngine
import com.searchevo.miuix.data.UserSettings
import com.searchevo.miuix.data.sortedEnabledEngines
import com.searchevo.miuix.ocr.CopyEvoOcrEngine
import com.searchevo.miuix.ocr.OcrTextBlock
import com.searchevo.miuix.ocr.OnlineOcrEngines
import com.searchevo.miuix.service.EvoAccessibilityService
import com.searchevo.miuix.service.RootOcrCapture
import com.searchevo.miuix.service.captureOcrFrame
import com.searchevo.miuix.ui.components.EngineItemChip
import com.searchevo.miuix.ui.components.EvoIcons
import com.searchevo.miuix.ui.components.EvoSymbolIcon
import com.searchevo.miuix.ui.components.FloatingOverlayScene
import com.searchevo.miuix.ui.components.FloatingResultPanel
import com.searchevo.miuix.ui.components.JiebaTokenFlow
import com.searchevo.miuix.ui.components.disableOverlayWindowTransition
import com.searchevo.miuix.ui.components.panelScroll
import com.searchevo.miuix.ui.theme.SearchEvoTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import top.yukonga.miuix.kmp.anim.folmeSpring
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassFloatingActionButton
import top.yukonga.miuix.kmp.glass.GlassFloatingToolbar
import top.yukonga.miuix.kmp.glass.GlassMotion
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.AiScan
import top.yukonga.miuix.kmp.icon.symbol.Album1
import top.yukonga.miuix.kmp.icon.symbol.Clear
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Copy
import top.yukonga.miuix.kmp.icon.symbol.Cut
import top.yukonga.miuix.kmp.icon.symbol.Down
import top.yukonga.miuix.kmp.icon.symbol.ListView
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.icon.symbol.SelectAll
import top.yukonga.miuix.kmp.icon.symbol.Share
import top.yukonga.miuix.kmp.icon.symbol.Translate
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollHorizontal
import top.yukonga.miuix.kmp.utils.overScrollVertical
import kotlin.math.min
import kotlin.math.roundToInt

private data class OcrImage(val bitmap: Bitmap, val offlineOnly: Boolean = false)

/** Keep the translucent task empty until capture ends, then draw the static frame. */
class ScreenOcrActivity : ComponentActivity() {

    internal var rootCapture = RootOcrCapture()
    internal var projectionSettleDelayMs = 350L
    internal var accessibilityCapture: suspend () -> Bitmap? = { EvoAccessibilityService.instance?.captureOcrFrame() }
    internal var isAccessibilityReady: () -> Boolean = {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && EvoAccessibilityService.instance != null
    }
    private var image by mutableStateOf<OcrImage?>(null)
    private var pluginBlocks by mutableStateOf<List<OcrTextBlock>?>(null)
    private var errorHint by mutableStateOf<String?>(null)
    private var awaitingConsent by mutableStateOf(false)
    private var capturing by mutableStateOf(false)
    private val windowFocused = MutableStateFlow(false)
    private var inputJob: Job? = null
    private var galleryUri by mutableStateOf<Uri?>(null)
    private var loadingUri by mutableStateOf<Uri?>(null)
    private var galleryError by mutableStateOf<Int?>(null)
    private var awaitingExternalPicker = false
    private var galleryEntry by mutableStateOf(false)

    private val consent = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (!awaitingConsent || isFinishing) return@registerForActivityResult
        awaitingConsent = false
        val grant = result.data
        if (result.resultCode != RESULT_OK || grant == null) {
            finish()
            return@registerForActivityResult
        }
        capturing = true
        inputJob = lifecycleScope.launch {
            try {
                // Wait for the system screen-sharing dialog exit animation to clear the screen.
                if (projectionSettleDelayMs > 0L) {
                    withTimeoutOrNull(1_000L) {
                        if (!hasWindowFocus()) windowFocused.first { it }
                    }
                    delay(projectionSettleDelayMs)
                }
                image = captureOcrFrame(grant)?.let { OcrImage(it) }
                if (image == null) errorHint = getString(R.string.window_ocr_capture_failed)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                errorHint = getString(R.string.window_ocr_capture_failed)
            } finally {
                capturing = false
            }
        }
    }

    private fun requestCapture() {
        if (awaitingConsent || capturing || awaitingExternalPicker || isFinishing) return
        val config = SearchEvoApp.instance.settingsStore.currentSnapshot()?.ocrConfig
        if (config?.engine?.canRecognizeBitmap() != true && !CopyEvoOcrEngine.isLocalEnginePackaged()) {
            errorHint = getString(R.string.window_ocr_missing_engine)
            return
        }
        inputJob?.cancel()
        pluginBlocks = null
        errorHint = null
        when (config?.effectiveCaptureMode ?: OcrCaptureMode.ACCESSIBILITY) {
            OcrCaptureMode.ROOT -> {
                requestRootCapture()
                return
            }
            OcrCaptureMode.ACCESSIBILITY -> {
                requestAccessibilityCapture()
                return
            }
            OcrCaptureMode.MEDIA_PROJECTION -> Unit
        }
        awaitingConsent = true
        try {
            val manager = checkNotNull(getSystemService(MediaProjectionManager::class.java))
            consent.launch(manager.createScreenCaptureIntent())
        } catch (_: RuntimeException) {
            awaitingConsent = false
            errorHint = getString(R.string.window_ocr_capture_failed)
        }
    }

    private fun screenUnlocked(): Boolean =
        getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == false &&
            getSystemService(PowerManager::class.java)?.isInteractive == true

    private fun requestAccessibilityCapture() {
        if (!isAccessibilityReady()) {
            errorHint = getString(R.string.window_ocr_accessibility_disabled)
            return
        }
        capturing = true
        inputJob = lifecycleScope.launch {
            try {
                val frame = if (readyForCaptureFrame(requireRoot = false)) accessibilityCapture() else null
                image = frame?.let { OcrImage(it) }
                if (image == null) errorHint = getString(R.string.window_ocr_accessibility_failed)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                errorHint = getString(R.string.window_ocr_accessibility_failed)
            } finally {
                capturing = false
            }
        }
    }

    private fun requestRootCapture() {
        capturing = true
        inputJob = lifecycleScope.launch {
            try {
                val frame = if (screenUnlocked()) rootCapture.capture { readyForCaptureFrame(requireRoot = true) } else null
                image = frame?.let { OcrImage(it, offlineOnly = true) }
                if (image == null) errorHint = getString(R.string.window_ocr_root_failed)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                errorHint = getString(R.string.window_ocr_root_failed)
            } finally {
                capturing = false
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        windowFocused.value = hasFocus
    }

    // Let the tile shade, setup card or superuser prompt leave the screen before the single frame.
    private suspend fun readyForCaptureFrame(requireRoot: Boolean): Boolean = withTimeoutOrNull(1_500) {
        if (!hasWindowFocus()) windowFocused.first { it }
        awaitNextFrame()
        val settings = SearchEvoApp.instance.settingsStore.currentSnapshot()
        !isFinishing && hasWindowFocus() && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) &&
            screenUnlocked() && (!requireRoot || settings?.ocrConfig?.useRootScreenshot == true)
    } == true

    private suspend fun awaitNextFrame() = suspendCancellableCoroutine<Unit> { cont ->
        val choreographer = Choreographer.getInstance()
        val callback = Choreographer.FrameCallback { if (cont.isActive) cont.resume(Unit) }
        choreographer.postFrameCallback(callback)
        cont.invokeOnCancellation { choreographer.removeFrameCallback(callback) }
    }

    // Only the system picker supplies the URI; this activity is also exported for screen OCR.
    private val photoPicker = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (!awaitingExternalPicker) return@registerForActivityResult
        awaitingExternalPicker = false
        if (uri != null) {
            loadGalleryImage(uri)
        } else if (galleryEntry && galleryUri == null && loadingUri == null) {
            finish()
        }
    }

    private fun pickImage() {
        if (awaitingExternalPicker) return
        awaitingExternalPicker = true
        try {
            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        } catch (_: ActivityNotFoundException) {
            awaitingExternalPicker = false
            galleryError = R.string.ocr_picker_unavailable
        }
    }

    private fun loadGalleryImage(uri: Uri) {
        inputJob?.cancel()
        loadingUri = uri
        galleryError = null
        inputJob = lifecycleScope.launch {
            val bitmap = loadBitmapFromUri(this@ScreenOcrActivity, uri)
            if (bitmap != null) {
                galleryUri = uri
                image = OcrImage(bitmap)
                pluginBlocks = null
                errorHint = null
            } else {
                galleryError = R.string.ocr_image_read_failed
            }
            loadingUri = null
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        disableOverlayWindowTransition()
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        window.setBackgroundDrawableResource(android.R.color.transparent)
        consumeIntent(intent, savedInstanceState)

        setContent {
            // Never capture our own setup card or progress indicator.
            if (awaitingConsent || capturing || isFinishing) return@setContent
            val awaitingImage = galleryEntry && galleryUri == null && galleryError == null
            if (awaitingImage && loadingUri == null) return@setContent
            val store = SearchEvoApp.instance.settingsStore
            val settings by store.settingsFlow.collectAsStateWithLifecycle(initialValue = store.currentSnapshot() ?: UserSettings())
            SearchEvoTheme(themeMode = settings.themeMode) {
                if (awaitingImage) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Card { Text(stringResource(R.string.ocr_loading_image), modifier = Modifier.padding(16.dp)) }
                    }
                    return@SearchEvoTheme
                }
                ScreenOcrFullScreenOverlay(
                    input = image,
                    isFromGallery = galleryEntry || galleryUri != null,
                    pluginBlocks = pluginBlocks,
                    initialErrorHint = galleryError?.let { stringResource(it) } ?: errorHint,
                    ocrConfig = settings.ocrConfig,
                    enableGlassBlur = settings.enableGlassBlur,
                    engineDisplayMode = settings.engineDisplayMode,
                    initialSingleCharMode = settings.jiebaSingleCharMode,
                    engines = settings.sortedEnabledEngines(),
                    onCopy = { text ->
                        SearchEvoApp.instance.searchRepository.copyToClipboard("OCR 识别结果", text)
                        Toast.makeText(this, "已复制识别文字", Toast.LENGTH_SHORT).show()
                        if (settings.exitAfterCopy) finish()
                    },
                    onSearch = { engine, text ->
                        lifecycleScope.launch {
                            SearchEvoApp.instance.searchRepository.searchWithEngine(engine, text)
                        }
                    },
                    onTranslate = { text ->
                        ActionRouter.openTranslate(this, text)
                    },
                    onShare = { text ->
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, text)
                        }
                        runCatching { startActivity(Intent.createChooser(shareIntent, "分享 OCR 文字")) }
                    },
                    onCapture = ::requestCapture,
                    onPickImage = ::pickImage,
                    onOpenAccessibility = { EvoAccessibilityService.openAccessibilitySettings(this) },
                    isAccessibilityReady = isAccessibilityReady(),
                    onBack = { finish() },
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean(STATE_CONSENT, awaitingConsent)
        outState.putBoolean(STATE_PICKING, awaitingExternalPicker)
        outState.putString(STATE_IMAGE, (loadingUri ?: galleryUri)?.toString())
        super.onSaveInstanceState(outState)
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations && !awaitingConsent && !awaitingExternalPicker && !isFinishing) finish()
    }

    override fun onDestroy() {
        inputJob?.cancel()
        super.onDestroy()
        image = null
        pluginBlocks = null
    }

    override fun finish() {
        inputJob?.cancel()
        super.finish()
        disableOverlayWindowTransition()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (awaitingConsent || capturing || awaitingExternalPicker || isFinishing) return
        setIntent(intent)
        consumeIntent(intent)
    }

    private fun consumeIntent(intent: Intent?, savedState: Bundle? = null) {
        inputJob?.cancel()
        galleryUri = null
        loadingUri = null
        galleryError = null
        image = null
        pluginBlocks = null
        errorHint = null
        awaitingConsent = savedState?.getBoolean(STATE_CONSENT) == true
        awaitingExternalPicker = savedState?.getBoolean(STATE_PICKING) == true
        if (awaitingConsent) return
        val restoredImage = savedState?.getString(STATE_IMAGE)?.let(Uri::parse)
        galleryEntry = intent?.action == ACTION_PICK_IMAGE || restoredImage != null
        if (galleryEntry) {
            if (restoredImage != null) loadGalleryImage(restoredImage) else pickImage()
        } else if (intent != null && OnlineOcrEngines.isCopyEvoResult(intent)) {
            inputJob = lifecycleScope.launch {
                pluginBlocks = OnlineOcrEngines.parseCopyEvoIntent(this@ScreenOcrActivity, intent).orEmpty()
                if (pluginBlocks.isNullOrEmpty()) errorHint = "CopyEVO 插件未返回文字"
            }
        } else if (savedState == null && intent?.component?.className == CAPTURE_ENTRY) {
            requestCapture()
        }
    }

    companion object {
        internal const val ACTION_PICK_IMAGE = "com.searchevo.miuix.action.PICK_IMAGE_FOR_OCR"
        internal const val CAPTURE_ENTRY = "com.searchevo.miuix.ScreenCapture"
        private const val STATE_CONSENT = "awaiting_ocr_consent"
        private const val STATE_PICKING = "picking_image"
        private const val STATE_IMAGE = "gallery_image"
    }
}

private fun OcrEngineOption.canRecognizeBitmap(): Boolean = when (this) {
    OcrEngineOption.PADDLE_OFFLINE -> CopyEvoOcrEngine.isLocalEnginePackaged()
    OcrEngineOption.COPY_EVO_PLUGIN -> false
    else -> true
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScreenOcrFullScreenOverlay(
    input: OcrImage?,
    isFromGallery: Boolean,
    pluginBlocks: List<OcrTextBlock>?,
    initialErrorHint: String?,
    ocrConfig: OcrConfig,
    enableGlassBlur: Boolean,
    engineDisplayMode: ItemDisplayMode,
    initialSingleCharMode: Boolean,
    engines: List<SearchEngine>,
    onCopy: (String) -> Unit,
    onSearch: (SearchEngine, String) -> Unit,
    onTranslate: (String) -> Unit,
    onShare: (String) -> Unit,
    onCapture: () -> Unit,
    onPickImage: () -> Unit,
    onOpenAccessibility: () -> Unit,
    isAccessibilityReady: Boolean,
    onBack: () -> Unit,
) {
    val context = LocalContext.current

    // The local-only constraint belongs to the frame, not to a mutable user preference.
    val currentBitmap = input?.bitmap
    val offlineOnly = input?.offlineOnly == true
    var selectedEngine by remember(ocrConfig.engine, input) {
        mutableStateOf(ocrConfig.engine.takeUnless { it == OcrEngineOption.COPY_EVO_PLUGIN } ?: OcrEngineOption.PADDLE_OFFLINE)
    }
    val activeEngine = if (offlineOnly) OcrEngineOption.PADDLE_OFFLINE else selectedEngine
    var blocks by remember { mutableStateOf<List<OcrTextBlock>>(emptyList()) }
    var isRecognizing by remember { mutableStateOf(false) }
    var statusLabel by remember { mutableStateOf("正在准备识别…") }
    var listMode by remember { mutableStateOf(false) }
    var showEngineRow by remember { mutableStateOf(false) }
    val selectedIndices = remember { mutableStateListOf<Int>() }

    // Inline Jieba segmentation panel state (never jumps out of ScreenOcrActivity!)
    var showInlineJieba by remember { mutableStateOf(false) }
    var singleCharMode by remember(initialSingleCharMode) { mutableStateOf(initialSingleCharMode) }
    var jiebaTokens by remember { mutableStateOf<List<String>>(emptyList()) }
    val selectedTokenIndices = remember { mutableStateListOf<Int>() }
    // Expanded by default so status, engine switch, and OCR actions are immediately reachable.
    var panelExpanded by remember { mutableStateOf(true) }
    val marqueeStartState = remember { mutableStateOf<Offset?>(null) }
    val marqueeCurrentState = remember { mutableStateOf<Offset?>(null) }
    val fabOffsetX = remember { Animatable(-1f) }
    val fabOffsetY = remember { Animatable(-1f) }
    val fabScope = rememberCoroutineScope()

    LaunchedEffect(currentBitmap, activeEngine, ocrConfig, pluginBlocks) {
        val bmp = currentBitmap
        selectedIndices.clear()
        selectedTokenIndices.clear()
        showInlineJieba = false

        if (bmp == null) {
            isRecognizing = false
            blocks = pluginBlocks.orEmpty()
            listMode = blocks.isNotEmpty()
            statusLabel = "CopyEVO 插件 · ${blocks.size} 段"
            return@LaunchedEffect
        }

        isRecognizing = true
        blocks = emptyList()
        statusLabel = when (activeEngine) {
            OcrEngineOption.PADDLE_OFFLINE -> "PP-OCRv6 离线识别中…"
            OcrEngineOption.BAIDU_GENERAL -> "百度 OCR（标准版）识别中…"
            OcrEngineOption.BAIDU_ACCURATE -> "百度 OCR（高精度）识别中…"
            OcrEngineOption.XUNFEI_ONLINE -> "讯飞 OCR 在线识别中…"
            OcrEngineOption.COPY_EVO_PLUGIN -> "识别中…"
        }
        val res = runCatching {
            when (activeEngine) {
                OcrEngineOption.PADDLE_OFFLINE -> CopyEvoOcrEngine.recognize(context, bmp, ocrConfig)
                OcrEngineOption.BAIDU_GENERAL -> OnlineOcrEngines.recognizeBaidu(bmp, ocrConfig, highPrecision = false)
                OcrEngineOption.BAIDU_ACCURATE -> OnlineOcrEngines.recognizeBaidu(bmp, ocrConfig, highPrecision = true)
                OcrEngineOption.XUNFEI_ONLINE -> OnlineOcrEngines.recognizeXunfei(bmp, ocrConfig)
                OcrEngineOption.COPY_EVO_PLUGIN -> error("CopyEVO 插件不接收图片")
            }
        }
        ensureActive()
        isRecognizing = false
        res.onSuccess { out ->
            blocks = out.blocks
            statusLabel = if (out.blocks.isEmpty()) {
                "${out.backendLabel} · 未识别到文字 · ${out.totalMs}ms"
            } else {
                "${out.backendLabel} · ${out.blocks.size} 段 · ${out.totalMs}ms"
            }
        }.onFailure { err ->
            statusLabel = err.message ?: "OCR 出错：${err.javaClass.simpleName}"
        }
    }

    // O(1) lookup for selection order badges (eliminates O(N^2) indexOf in overlay & list)
    val selectedOrderMap = remember(selectedIndices.toList()) {
        buildMap(selectedIndices.size) {
            selectedIndices.forEachIndexed { pos, blockIdx -> put(blockIdx, pos + 1) }
        }
    }

    // Preserve exact selection order (1, 2, 3...) when joining selected blocks
    val selectedBlockText = remember(blocks, selectedIndices.toList()) {
        val target = if (selectedIndices.isEmpty()) blocks else selectedIndices.mapNotNull { blocks.getOrNull(it) }
        target.joinToString("\n") { it.text }
    }

    LaunchedEffect(showInlineJieba, selectedBlockText, singleCharMode) {
        if (showInlineJieba) {
            selectedTokenIndices.clear()
            jiebaTokens = SearchEvoApp.instance.jiebaSegmenter.segment(selectedBlockText, singleCharMode)
        }
    }

    val activeActionText = remember(showInlineJieba, selectedBlockText, jiebaTokens, selectedTokenIndices.toList()) {
        if (showInlineJieba && selectedTokenIndices.isNotEmpty()) {
            selectedTokenIndices.mapNotNull { jiebaTokens.getOrNull(it) }.joinToString("")
        } else {
            selectedBlockText
        }
    }

    val showList = if (currentBitmap == null) blocks.isNotEmpty() else listMode
    val hasScene = showList || currentBitmap != null
    var headerHeightPx by remember { mutableIntStateOf(0) }
    var dockHeightPx by remember { mutableIntStateOf(0) }
    val miuixPrimary = MiuixTheme.colorScheme.primary
    val miuixOnSurface = MiuixTheme.colorScheme.onSurface
    val miuixSummary = MiuixTheme.colorScheme.onSurfaceVariantSummary

    FloatingOverlayScene(
        enabled = hasScene && enableGlassBlur,
        backgroundColor = if (showList) MiuixTheme.colorScheme.surface else Color.Black,
    ) { backdrop ->
        val recordScene = if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (currentBitmap != null) Color.Black else Color.Transparent),
        ) {
            val bmp = currentBitmap
            if (bmp == null && blocks.isEmpty()) {
                Card(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .safeDrawingPadding()
                        .padding(12.dp)
                        .widthIn(max = 520.dp),
                ) {
                    Column(
                        modifier = Modifier.panelScroll().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = stringResource(if (isFromGallery) R.string.tools_image_ocr else R.string.screen_ocr_title),
                            style = MiuixTheme.textStyles.title4,
                            fontWeight = FontWeight.SemiBold,
                        )
                        val activeCaptureMode = ocrConfig.effectiveCaptureMode
                        val needsAccessibility = !isFromGallery && activeCaptureMode == OcrCaptureMode.ACCESSIBILITY && !isAccessibilityReady
                        Text(
                            text = initialErrorHint ?: stringResource(
                                when {
                                    needsAccessibility -> R.string.window_ocr_accessibility_disabled
                                    activeCaptureMode == OcrCaptureMode.ACCESSIBILITY -> R.string.window_ocr_accessibility_hint
                                    activeCaptureMode == OcrCaptureMode.ROOT -> R.string.window_ocr_root_hint
                                    else -> R.string.window_ocr_consent
                                },
                            ),
                            style = MiuixTheme.textStyles.body2,
                            color = miuixSummary,
                        )
                        BoxWithConstraints(Modifier.fillMaxWidth()) {
                            val style = MiuixTheme.textStyles.body1
                            val buttonWidth = with(LocalDensity.current) { style.fontSize.toDp() * 5 } + 16.dp
                            val margin = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                maxItemsInEachRow = if (maxWidth >= buttonWidth * 2 + 12.dp) 2 else 1,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val canCapture = !isFromGallery && (ocrConfig.engine.canRecognizeBitmap() || CopyEvoOcrEngine.isLocalEnginePackaged())
                                TextButton(
                                    text = stringResource(R.string.window_ocr_pick),
                                    onClick = onPickImage,
                                    colors = if (canCapture) ButtonDefaults.textButtonColors() else ButtonDefaults.textButtonColorsPrimary(),
                                    textStyle = style,
                                    insideMargin = margin,
                                    minHeight = 48.dp,
                                    modifier = Modifier.weight(1f),
                                )
                                if (canCapture) {
                                    if (needsAccessibility) {
                                        TextButton(
                                            text = stringResource(R.string.window_ocr_open_accessibility),
                                            onClick = onOpenAccessibility,
                                            colors = ButtonDefaults.textButtonColorsPrimary(),
                                            textStyle = style,
                                            insideMargin = margin,
                                            minHeight = 48.dp,
                                            modifier = Modifier.weight(1f),
                                        )
                                    } else {
                                        TextButton(
                                            text = stringResource(R.string.window_ocr_capture),
                                            onClick = onCapture,
                                            colors = ButtonDefaults.textButtonColorsPrimary(),
                                            textStyle = style,
                                            insideMargin = margin,
                                            minHeight = 48.dp,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }
                        TextButton(
                            text = "返回",
                            onClick = onBack,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            } else if (showList || bmp == null) {
                val density = LocalDensity.current
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MiuixTheme.colorScheme.surface)
                        .then(recordScene)
                        .safeDrawingPadding()
                        .wrapContentWidth()
                        .widthIn(max = 760.dp)
                        .fillMaxWidth().overScrollVertical(),
                    overscrollEffect = null,
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = 16.dp + with(density) { if (panelExpanded) headerHeightPx.toDp() else 0.dp },
                        bottom = 16.dp + with(density) { if (panelExpanded) dockHeightPx.toDp() else 0.dp },
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(blocks, key = { idx, _ -> idx }, contentType = { _, _ -> "ocr_block" }) { idx, block ->
                        val orderNum = selectedOrderMap[idx]
                        val active = orderNum != null
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        if (active) MiuixTheme.colorScheme.tertiaryContainer else Color.Transparent
                                    )
                                    .selectable(selected = active) {
                                        if (active) selectedIndices.remove(idx) else selectedIndices.add(idx)
                                    }
                                    .heightIn(min = 48.dp)
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (orderNum != null) {
                                    Box(
                                        modifier = Modifier
                                            .widthIn(min = 24.dp)
                                            .heightIn(min = 24.dp)
                                            .clip(CircleShape)
                                            .background(miuixPrimary)
                                            .padding(horizontal = 4.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "$orderNum",
                                            style = MiuixTheme.textStyles.footnote2,
                                            color = MiuixTheme.colorScheme.onPrimary,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                                Text(
                                    text = block.text,
                                    style = MiuixTheme.textStyles.body1,
                                    color = if (active) MiuixTheme.colorScheme.onTertiaryContainer else miuixOnSurface,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            } else {
                // === TRUE IN-PLACE SEAMLESS ON-SCREEN OCR OVERLAY ===
                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    val density = LocalDensity.current
                    val containerW = with(density) { maxWidth.toPx() }
                    val containerH = with(density) { maxHeight.toPx() }
                    val scale = min(containerW / bmp.width, containerH / bmp.height)
                    val offsetX = (containerW - bmp.width * scale) / 2f
                    val offsetY = (containerH - bmp.height * scale) / 2f
                    val imageBitmap = remember(bmp) { bmp.asImageBitmap() }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(blocks, offsetX, offsetY, scale) {
                                detectDragGestures(
                                    onDragStart = { start ->
                                        marqueeStartState.value = start
                                        marqueeCurrentState.value = start
                                    },
                                    onDragCancel = {
                                        marqueeStartState.value = null
                                        marqueeCurrentState.value = null
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        marqueeCurrentState.value = change.position
                                    },
                                    onDragEnd = {
                                        val s = marqueeStartState.value
                                        val e = marqueeCurrentState.value
                                        marqueeStartState.value = null
                                        marqueeCurrentState.value = null
                                        if (s != null && e != null) {
                                            val ml = min(s.x, e.x)
                                            val mt = min(s.y, e.y)
                                            val mr = maxOf(s.x, e.x)
                                            val mb = maxOf(s.y, e.y)
                                            if (mr - ml < 18f && mb - mt < 18f) return@detectDragGestures

                                            val matched = blocks.mapIndexedNotNull { idx, block ->
                                                val bl = offsetX + block.rect.left * scale
                                                val bt = offsetY + block.rect.top * scale
                                                val br = offsetX + block.rect.right * scale
                                                val bb = offsetY + block.rect.bottom * scale
                                                val intersects = br >= ml && bl <= mr && bb >= mt && bt <= mb
                                                if (intersects) idx to block else null
                                            }.sortedWith(compareBy({ it.second.rect.top / 24 }, { it.second.rect.left }))

                                            matched.forEach { (idx, _) ->
                                                if (idx in selectedIndices) {
                                                    selectedIndices.remove(idx)
                                                } else {
                                                    selectedIndices.add(idx)
                                                }
                                            }
                                        }
                                    },
                                )
                            },
                    ) {
                        Image(
                            bitmap = imageBitmap,
                            contentDescription = if (isFromGallery) "相册识别画面" else stringResource(R.string.window_ocr_frame),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize().then(recordScene),
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = if (isFromGallery) 0.16f else 0.08f)),
                        )

                        blocks.forEachIndexed { idx, block ->
                            key(idx) {
                                val orderNum = selectedOrderMap[idx]
                                val active = orderNum != null
                                val bl = offsetX + block.rect.left * scale
                                val bt = offsetY + block.rect.top * scale

                                val bx = bl.roundToInt()
                                val by = bt.roundToInt()
                                val bw = with(density) { (block.rect.width() * scale).coerceAtLeast(18f).toDp() }
                                val bh = with(density) { (block.rect.height() * scale).coerceAtLeast(16f).toDp() }

                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .offset { IntOffset(bx, by) }
                                        .size(width = bw, height = bh)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(
                                            if (active) miuixPrimary.copy(alpha = 0.44f)
                                            else Color.White.copy(alpha = 0.14f)
                                        )
                                        .border(
                                            width = if (active) 1.5.dp else 0.85.dp,
                                            color = if (active) Color.White else miuixPrimary.copy(alpha = 0.82f),
                                            shape = RoundedCornerShape(5.dp),
                                        )
                                        .semantics { contentDescription = block.text }
                                        .selectable(selected = active) {
                                            if (active) selectedIndices.remove(idx) else selectedIndices.add(idx)
                                        },
                                )

                                if (orderNum != null) {
                                    val badgePx = with(density) { 16.dp.toPx() }
                                    val badgeX = (bx - badgePx * 0.42f).roundToInt().coerceAtLeast(2)
                                    val badgeY = (by - badgePx * 0.55f).roundToInt().coerceAtLeast(2)
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .offset { IntOffset(badgeX, badgeY) }
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(miuixPrimary)
                                            .border(1.dp, Color.White, CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "$orderNum",
                                            style = MiuixTheme.textStyles.footnote2,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                        }

                        // Draw-phase marquee preview + box (0 recompositions per frame while dragging).
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val mStart = marqueeStartState.value ?: return@Canvas
                            val mEnd = marqueeCurrentState.value ?: return@Canvas
                            val ml = min(mStart.x, mEnd.x)
                            val mt = min(mStart.y, mEnd.y)
                            val mr = maxOf(mStart.x, mEnd.x)
                            val mb = maxOf(mStart.y, mEnd.y)
                            val boxRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                            val previewFill = miuixPrimary.copy(alpha = 0.28f)
                            val previewStroke = Stroke(width = 1.5.dp.toPx())
                            for (i in blocks.indices) {
                                if (i in selectedOrderMap) continue
                                val r = blocks[i].rect
                                val bl = offsetX + r.left * scale
                                val bt = offsetY + r.top * scale
                                val br = offsetX + r.right * scale
                                val bb = offsetY + r.bottom * scale
                                if (br >= ml && bl <= mr && bb >= mt && bt <= mb) {
                                    val rw = (br - bl).coerceAtLeast(18f)
                                    val rh = (bb - bt).coerceAtLeast(16f)
                                    drawRoundRect(
                                        color = previewFill,
                                        topLeft = Offset(bl, bt),
                                        size = Size(rw, rh),
                                        cornerRadius = boxRadius,
                                    )
                                    drawRoundRect(
                                        color = miuixPrimary,
                                        topLeft = Offset(bl, bt),
                                        size = Size(rw, rh),
                                        cornerRadius = boxRadius,
                                        style = previewStroke,
                                    )
                                }
                            }
                            val marqueeRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                            val marqueeSize = Size((mr - ml).coerceAtLeast(2f), (mb - mt).coerceAtLeast(2f))
                            drawRoundRect(
                                color = miuixPrimary.copy(alpha = 0.16f),
                                topLeft = Offset(ml, mt),
                                size = marqueeSize,
                                cornerRadius = marqueeRadius,
                            )
                            drawRoundRect(
                                color = miuixPrimary,
                                topLeft = Offset(ml, mt),
                                size = marqueeSize,
                                cornerRadius = marqueeRadius,
                                style = Stroke(width = 1.6.dp.toPx()),
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = isRecognizing,
                enter = fadeIn(GlassMotion.fadeIn()) + scaleIn(folmeSpring(0.90f, 0.24f), initialScale = 0.92f),
                exit = fadeOut(GlassMotion.fadeOut()) + scaleOut(folmeSpring(0.95f, 0.18f), targetScale = 0.94f),
                modifier = Modifier.align(Alignment.Center),
            ) {
                GlassFloatingToolbar(
                    backdrop = backdrop,
                    outSidePadding = PaddingValues(0.dp),
                ) {
                    Text(
                        text = statusLabel,
                        style = MiuixTheme.textStyles.body2,
                        color = miuixOnSurface,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                    )
                }
            }

            // Keep the canvas full-size. The tools share only the safe viewport, reserving
            // a strip for selection even when both auxiliary panels are open.
            Column(
                modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                AnimatedVisibility(
                    visible = panelExpanded && (bmp != null || blocks.isNotEmpty()),
                    enter = fadeIn(GlassMotion.fadeIn()) + slideInVertically(folmeSpring(0.92f, 0.24f)) { -it },
                    exit = fadeOut(GlassMotion.fadeOut()) + slideOutVertically(folmeSpring(0.95f, 0.20f)) { -it },
                    modifier = Modifier.widthIn(max = 580.dp).onSizeChanged { headerHeightPx = it.height },
                ) {
                    GlassFloatingToolbar(
                        modifier = Modifier.fillMaxWidth(),
                        backdrop = backdrop,
                        cornerRadius = 24.dp,
                        outSidePadding = PaddingValues(0.dp),
                    ) {
                        val cycleEngines = remember(bmp != null, offlineOnly) {
                            if (bmp == null || offlineOnly) emptyList() else OcrEngineOption.entries.filter { it.canRecognizeBitmap() }
                        }
                        Row(
                            modifier = Modifier.padding(start = 12.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = initialErrorHint ?: statusLabel,
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = miuixOnSurface,
                                    maxLines = if (cycleEngines.size > 1) 1 else 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (cycleEngines.size > 1) {
                                TextButton(
                                    text = activeEngine.shortLabel,
                                    textStyle = MiuixTheme.textStyles.footnote1,
                                    insideMargin = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                    colors = ButtonDefaults.textButtonColors(color = Color.Transparent, textColor = miuixPrimary),
                                    onClick = {
                                        val cur = cycleEngines.indexOf(activeEngine)
                                        selectedEngine = cycleEngines[(cur + 1) % cycleEngines.size]
                                    },
                                )
                            }
                            if (bmp != null) {
                                IconButton(
                                    onClick = { listMode = !listMode },
                                    modifier = Modifier.size(48.dp).semantics { selected = showList },
                                ) {
                                    EvoSymbolIcon(
                                        symbol = MiuixIcons.Symbol.ListView,
                                        contentDescription = if (listMode) "原屏视图" else "列表视图",
                                        tint = if (showList) miuixPrimary else miuixOnSurface,
                                        size = EvoIcons.SizeNav,
                                    )
                                }
                            }
                            IconButton(onClick = onPickImage, modifier = Modifier.size(48.dp)) {
                                EvoSymbolIcon(
                                    symbol = MiuixIcons.Symbol.Album1,
                                    contentDescription = "换图",
                                    tint = miuixOnSurface,
                                    size = EvoIcons.SizeNav,
                                )
                            }
                            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                                EvoSymbolIcon(
                                    symbol = MiuixIcons.Symbol.Close1,
                                    contentDescription = "关闭",
                                    tint = miuixOnSurface,
                                    size = EvoIcons.SizeNav,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(48.dp))
                AnimatedVisibility(
                    visible = panelExpanded && blocks.isNotEmpty(),
                    enter = fadeIn(GlassMotion.fadeIn()) + slideInVertically(folmeSpring(0.92f, 0.24f)) { it },
                    exit = fadeOut(GlassMotion.fadeOut()) + slideOutVertically(folmeSpring(0.95f, 0.20f)) { it },
                    modifier = Modifier.weight(1f, fill = false).widthIn(max = 580.dp)
                        .onSizeChanged { dockHeightPx = it.height },
                ) {
                    OcrDockLayout { pinActions ->
                        AnimatedVisibility(
                            visible = showInlineJieba || showEngineRow,
                            modifier = if (pinActions) Modifier.weight(1f, fill = false) else Modifier,
                            enter = expandVertically(folmeSpring(0.92f, 0.24f), expandFrom = Alignment.Bottom) + fadeIn(GlassMotion.fadeIn()),
                            exit = shrinkVertically(folmeSpring(0.95f, 0.20f), shrinkTowards = Alignment.Bottom) + fadeOut(GlassMotion.fadeOut()),
                        ) {
                            FloatingResultPanel(backdrop) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().then(
                                        if (pinActions) Modifier.heightIn(max = 300.dp).panelScroll()
                                        else Modifier,
                                    ).padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (showEngineRow) {
                                        LazyRow(
                                            modifier = Modifier.overScrollHorizontal(),
                                            overscrollEffect = null,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            items(engines, key = { it.id }) { engine ->
                                                EngineItemChip(
                                                    engine = engine,
                                                    displayMode = engineDisplayMode,
                                                    containerColor = MiuixTheme.colorScheme.secondaryContainer,
                                                    contentColor = MiuixTheme.colorScheme.onSecondaryContainer,
                                                    onClick = {
                                                        if (activeActionText.isNotBlank()) onSearch(engine, activeActionText)
                                                    },
                                                )
                                            }
                                        }
                                    }
                                    if (showInlineJieba) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "分词选词",
                                                style = MiuixTheme.textStyles.headline2,
                                                modifier = Modifier.weight(1f),
                                            )
                                            TextButton(
                                                text = if (singleCharMode) "单字" else "词组",
                                                onClick = { singleCharMode = !singleCharMode },
                                                textStyle = MiuixTheme.textStyles.body2,
                                                insideMargin = PaddingValues(8.dp),
                                            )
                                            if (selectedTokenIndices.isNotEmpty()) {
                                                IconButton(onClick = { selectedTokenIndices.clear() }, modifier = Modifier.size(48.dp)) {
                                                    EvoSymbolIcon(
                                                        symbol = MiuixIcons.Symbol.Clear,
                                                        contentDescription = "重置",
                                                        tint = miuixPrimary,
                                                        size = EvoIcons.SizeInline,
                                                    )
                                                }
                                            }
                                            IconButton(onClick = { showInlineJieba = false }, modifier = Modifier.size(48.dp)) {
                                                EvoSymbolIcon(
                                                    symbol = MiuixIcons.Symbol.Close1,
                                                    contentDescription = "收起分词",
                                                    tint = miuixOnSurface,
                                                    size = EvoIcons.SizeRow,
                                                )
                                            }
                                        }
                                        JiebaTokenFlow(
                                            tokens = jiebaTokens,
                                            selectedIndices = selectedTokenIndices,
                                            onToggleIndex = { idx ->
                                                if (idx in selectedTokenIndices) selectedTokenIndices.remove(idx) else selectedTokenIndices.add(idx)
                                            },
                                            maxTokens = 140,
                                            chipCornerDp = 10.dp,
                                            spacingDp = 6.dp,
                                        )
                                    }
                                }
                            }
                        }

                        FloatingResultPanel(backdrop) {
                            Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val preview = when {
                                        showInlineJieba && selectedTokenIndices.isNotEmpty() -> stringResource(
                                            R.string.window_tokens_selected, selectedTokenIndices.size, activeActionText.take(28).replace('\n', ' '),
                                        )
                                        selectedIndices.isEmpty() -> stringResource(R.string.window_ocr_all, blocks.size)
                                        else -> stringResource(
                                            R.string.window_ocr_selected, selectedIndices.size, selectedBlockText.take(26).replace('\n', ' '),
                                        )
                                    }
                                    Text(
                                        text = preview,
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = miuixSummary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f).padding(start = 8.dp),
                                    )
                                    val allSelected = blocks.isNotEmpty() && selectedIndices.size == blocks.size
                                    OcrIconAction(
                                        symbol = MiuixIcons.Symbol.SelectAll,
                                        label = stringResource(if (allSelected) R.string.window_clear_selection else R.string.window_select_all),
                                        active = allSelected,
                                    ) {
                                        selectedIndices.clear()
                                        if (!allSelected) selectedIndices.addAll(blocks.indices)
                                    }
                                    OcrIconAction(
                                        symbol = MiuixIcons.Symbol.Down,
                                        label = stringResource(R.string.window_collapse),
                                    ) { panelExpanded = false }
                                }
                                HorizontalDivider(color = MiuixTheme.colorScheme.dividerLine)
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    OcrIconAction(MiuixIcons.Symbol.Copy, stringResource(R.string.window_copy), Modifier.weight(1f)) {
                                        if (activeActionText.isNotBlank()) onCopy(activeActionText)
                                    }
                                    OcrIconAction(MiuixIcons.Symbol.Cut, stringResource(R.string.window_segment), Modifier.weight(1f), showInlineJieba) {
                                        showInlineJieba = !showInlineJieba
                                    }
                                    OcrIconAction(MiuixIcons.Symbol.Search, stringResource(R.string.window_search), Modifier.weight(1f), showEngineRow) {
                                        showEngineRow = !showEngineRow
                                    }
                                    OcrIconAction(MiuixIcons.Symbol.Translate, stringResource(R.string.window_translate), Modifier.weight(1f)) {
                                        if (activeActionText.isNotBlank()) onTranslate(activeActionText)
                                    }
                                    OcrIconAction(MiuixIcons.Symbol.Share, stringResource(R.string.window_share), Modifier.weight(1f)) {
                                        if (activeActionText.isNotBlank()) onShare(activeActionText)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // === COMPACT DRAGGABLE FLOATING OCR ORB (WITH EDGE SNAP SPRING) ===
            BoxWithConstraints(modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp)) {
                val density = LocalDensity.current
                val maxX = with(density) { (maxWidth - 52.dp).toPx().coerceAtLeast(0f) }
                val maxY = with(density) { (maxHeight - 52.dp).toPx().coerceAtLeast(0f) }
                fun resolvedPos(offset: Float, limit: Float) = if (offset < 0f) limit else offset.coerceIn(0f, limit)

                AnimatedVisibility(
                    visible = !panelExpanded && (bmp != null || blocks.isNotEmpty()),
                    enter = fadeIn(GlassMotion.fadeIn()) + scaleIn(folmeSpring(0.86f, 0.24f), initialScale = 0.72f),
                    exit = fadeOut(GlassMotion.fadeOut()) + scaleOut(folmeSpring(0.95f, 0.18f), targetScale = 0.75f),
                    modifier = Modifier
                        .graphicsLayer {
                            translationX = resolvedPos(fabOffsetX.value, maxX)
                            translationY = resolvedPos(fabOffsetY.value, maxY)
                        },
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .pointerInput(maxX, maxY) {
                                detectDragGestures(
                                    onDragEnd = {
                                        val curX = resolvedPos(fabOffsetX.value, maxX)
                                        val snapX = if (curX < maxX * 0.5f) 0f else maxX
                                        fabScope.launch {
                                            fabOffsetX.animateTo(snapX, folmeSpring(damping = 0.84f, response = 0.26f))
                                        }
                                    },
                                ) { change, dragAmount ->
                                    change.consume()
                                    val nextX = (resolvedPos(fabOffsetX.value, maxX) + dragAmount.x).coerceIn(0f, maxX)
                                    val nextY = (resolvedPos(fabOffsetY.value, maxY) + dragAmount.y).coerceIn(0f, maxY)
                                    fabScope.launch {
                                        fabOffsetX.snapTo(nextX)
                                        fabOffsetY.snapTo(nextY)
                                    }
                                }
                            },
                    ) {
                        GlassFloatingActionButton(
                            onClick = { panelExpanded = true },
                            backdrop = backdrop,
                            size = 52.dp,
                        ) {
                            EvoSymbolIcon(
                                symbol = if (selectedIndices.isNotEmpty()) MiuixIcons.Symbol.Cut else MiuixIcons.Symbol.AiScan,
                                contentDescription = "展开 OCR 工具栏",
                                tint = MiuixTheme.colorScheme.onPrimary,
                                size = EvoIcons.SizeNav,
                            )
                        }
                        if (selectedIndices.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(miuixPrimary)
                                    .border(1.2.dp, Color.White, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${selectedIndices.size}",
                                    style = MiuixTheme.textStyles.footnote2,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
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
private fun OcrDockLayout(content: @Composable ColumnScope.(pinActions: Boolean) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // The header and selection strip are already reserved. If the tools would squeeze the
        // engine or token panel below one usable row, scroll both panels together instead.
        val pinActions = maxHeight >= 184.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
        Column(
            modifier = if (pinActions) Modifier else Modifier.panelScroll(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            content(pinActions)
        }
    }
}

@Composable
private fun OcrIconAction(
    symbol: VariableSymbol,
    label: String,
    modifier: Modifier = Modifier,
    active: Boolean? = null,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = if (active == null) modifier else modifier.semantics { selected = active },
        minWidth = 48.dp,
        minHeight = 48.dp,
    ) {
        EvoSymbolIcon(
            symbol = symbol,
            contentDescription = label,
            tint = if (active == true) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface,
            size = EvoIcons.SizeNav,
        )
    }
}

private suspend fun loadBitmapFromUri(context: android.content.Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
    runCatching {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        val maxDim = maxOf(opts.outWidth, opts.outHeight).coerceAtLeast(1)
        val sample = (maxDim / 2400).coerceAtLeast(1)
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return@withContext null

        val mime = opts.outMimeType.orEmpty().lowercase()
        if (mime == "image/jpeg" || mime == "image/heif" || mime == "image/heic" || mime == "image/webp") {
            val orientation = runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL,
                    )
                } ?: ExifInterface.ORIENTATION_NORMAL
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
            applyExifOrientation(decoded, orientation)
        } else {
            decoded
        }
    }.getOrNull()
}

private fun applyExifOrientation(src: Bitmap, orientation: Int): Bitmap {
    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> {
            matrix.postRotate(90f)
            matrix.postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_TRANSVERSE -> {
            matrix.postRotate(270f)
            matrix.postScale(-1f, 1f)
        }
        else -> return src
    }
    return runCatching {
        val transformed = Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
        if (transformed !== src) src.recycle()
        transformed
    }.getOrDefault(src)
}
