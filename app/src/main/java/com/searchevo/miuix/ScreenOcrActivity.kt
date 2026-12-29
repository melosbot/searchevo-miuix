package com.searchevo.miuix

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.searchevo.miuix.data.ActionRouter
import com.searchevo.miuix.data.ItemDisplayMode
import com.searchevo.miuix.data.OcrConfig
import com.searchevo.miuix.data.OcrEngineOption
import com.searchevo.miuix.data.SearchEngine
import com.searchevo.miuix.data.UserSettings
import com.searchevo.miuix.data.sortedEnabledEngines
import com.searchevo.miuix.ocr.CopyEvoOcrEngine
import com.searchevo.miuix.ocr.OcrTextBlock
import com.searchevo.miuix.ocr.OnlineOcrEngines
import com.searchevo.miuix.service.EvoAccessibilityService
import com.searchevo.miuix.ui.components.EngineItemChip
import com.searchevo.miuix.ui.components.EvoIcons
import com.searchevo.miuix.ui.components.EvoSymbolIcon
import com.searchevo.miuix.ui.components.FloatingOverlayScene
import com.searchevo.miuix.ui.components.FloatingResultPanel
import com.searchevo.miuix.ui.components.JiebaTokenFlow
import com.searchevo.miuix.ui.components.disableOverlayWindowTransition
import com.searchevo.miuix.ui.components.panelScroll
import com.searchevo.miuix.ui.theme.SearchEvoTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassFloatingActionButton
import top.yukonga.miuix.kmp.glass.GlassFloatingToolbar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.AiScan
import top.yukonga.miuix.kmp.icon.symbol.Album1
import top.yukonga.miuix.kmp.icon.symbol.Clear
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Cut
import top.yukonga.miuix.kmp.icon.symbol.ListView
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollHorizontal
import top.yukonga.miuix.kmp.utils.overScrollVertical
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * In-place Direct On-Screen OCR Overlay (`singleInstance` + isolated `taskAffinity=""`)
 * so triggering from any third-party app NEVER pulls SearchEVO's main task to the foreground!
 *
 * The selection canvas stays in full-screen coordinates beneath the floating controls.
 */
class ScreenOcrActivity : ComponentActivity() {

    private var initialBitmapState = mutableStateOf<Bitmap?>(null)
    private var initialSystemBlocksState = mutableStateOf<List<OcrTextBlock>>(emptyList())
    private var isExternalCopyEvoState = mutableStateOf(false)
    private var errorHintState = mutableStateOf<String?>(null)
    private var inputJob: Job? = null
    private var galleryUri by mutableStateOf<Uri?>(null)
    private var loadingUri by mutableStateOf<Uri?>(null)
    private var galleryError by mutableStateOf<Int?>(null)
    private var awaitingExternalPicker = false
    private var galleryEntry by mutableStateOf(false)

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
                initialBitmapState.value = bitmap
                initialSystemBlocksState.value = emptyList()
                isExternalCopyEvoState.value = false
                errorHintState.value = null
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
            // Leave the tools page visible behind the picker, without the screen OCR setup card.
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
                    currentBitmap = initialBitmapState.value,
                    isFromGallery = galleryEntry || galleryUri != null,
                    initialSystemBlocks = initialSystemBlocksState.value,
                    isExternalCopyEvo = isExternalCopyEvoState.value,
                    initialErrorHint = galleryError?.let { stringResource(it) } ?: errorHintState.value,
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
                    onOpenAccessibility = {
                        EvoAccessibilityService.openAccessibilitySettings(this)
                    },
                    onPickImage = ::pickImage,
                    onBack = { finish() },
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean(STATE_PICKING, awaitingExternalPicker)
        outState.putString(STATE_IMAGE, (loadingUri ?: galleryUri)?.toString())
        super.onSaveInstanceState(outState)
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations && !awaitingExternalPicker && !isFinishing) {
            inputJob?.cancel()
            initialBitmapState.value = null
            initialSystemBlocksState.value = emptyList()
            finish()
        }
    }

    override fun onDestroy() {
        inputJob?.cancel()
        initialBitmapState.value = null
        initialSystemBlocksState.value = emptyList()
        super.onDestroy()
    }

    override fun finish() {
        super.finish()
        disableOverlayWindowTransition()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeIntent(intent)
    }

    private fun consumeIntent(intent: Intent?, savedState: Bundle? = null) {
        inputJob?.cancel()
        galleryUri = null
        loadingUri = null
        galleryError = null
        initialBitmapState.value = null
        initialSystemBlocksState.value = emptyList()
        isExternalCopyEvoState.value = false
        errorHintState.value = null
        awaitingExternalPicker = savedState?.getBoolean(STATE_PICKING) == true
        val restoredImage = savedState?.getString(STATE_IMAGE)?.let(Uri::parse)
        galleryEntry = intent?.action == ACTION_PICK_IMAGE || restoredImage != null
        if (galleryEntry) {
            if (restoredImage != null) loadGalleryImage(restoredImage) else pickImage()
        } else if (intent != null && OnlineOcrEngines.isCopyEvoResult(intent)) {
            isExternalCopyEvoState.value = true
            inputJob = lifecycleScope.launch {
                val blocks = OnlineOcrEngines.parseCopyEvoIntent(this@ScreenOcrActivity, intent)
                initialSystemBlocksState.value = blocks.orEmpty()
                if (blocks == null) errorHintState.value = "无法读取 CopyEVO 返回的识别结果"
            }
        } else {
            initialBitmapState.value = CopyEvoOcrEngine.consumePendingScreenshot()
            initialSystemBlocksState.value = CopyEvoOcrEngine.consumePendingSystemBlocks().orEmpty()
            errorHintState.value = intent?.getStringExtra(EXTRA_ERROR_HINT)
        }
    }

    companion object {
        internal const val ACTION_PICK_IMAGE = "com.searchevo.miuix.action.PICK_IMAGE_FOR_OCR"
        private const val STATE_PICKING = "picking_image"
        private const val STATE_IMAGE = "gallery_image"
        const val EXTRA_ERROR_HINT = "extra_error_hint"
    }
}

private fun firstImageCapableEngine(config: OcrConfig): OcrEngineOption = when {
    CopyEvoOcrEngine.isLocalEnginePackaged() -> OcrEngineOption.PADDLE_OFFLINE
    config.baiduApiKey.isNotBlank() && config.baiduSecretKey.isNotBlank() -> OcrEngineOption.BAIDU_ACCURATE
    config.xunfeiAppId.isNotBlank() && config.xunfeiApiKey.isNotBlank() -> OcrEngineOption.XUNFEI_ONLINE
    else -> OcrEngineOption.BAIDU_GENERAL
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScreenOcrFullScreenOverlay(
    currentBitmap: Bitmap?,
    isFromGallery: Boolean,
    initialSystemBlocks: List<OcrTextBlock>,
    isExternalCopyEvo: Boolean,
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
    onOpenAccessibility: () -> Unit,
    onPickImage: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current

    var activeEngine by remember(ocrConfig.engine, isFromGallery, isExternalCopyEvo, currentBitmap != null) {
        mutableStateOf(
            when {
                isExternalCopyEvo -> OcrEngineOption.COPY_EVO_PLUGIN
                isFromGallery && ocrConfig.engine == OcrEngineOption.ANDROID_SYSTEM -> firstImageCapableEngine(ocrConfig)
                ocrConfig.engine == OcrEngineOption.PADDLE_OFFLINE && !CopyEvoOcrEngine.isLocalEnginePackaged() ->
                    firstImageCapableEngine(ocrConfig)
                ocrConfig.engine == OcrEngineOption.COPY_EVO_PLUGIN && currentBitmap != null ->
                    firstImageCapableEngine(ocrConfig)
                else -> ocrConfig.engine
            },
        )
    }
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
    var marqueeStart by remember { mutableStateOf<Offset?>(null) }
    var marqueeCurrent by remember { mutableStateOf<Offset?>(null) }
    var fabOffsetX by remember { mutableFloatStateOf(-1f) }
    var fabOffsetY by remember { mutableFloatStateOf(-1f) }

    LaunchedEffect(currentBitmap, activeEngine, ocrConfig, initialSystemBlocks, isFromGallery, isExternalCopyEvo) {
        val bmp = currentBitmap
        selectedIndices.clear()
        selectedTokenIndices.clear()
        showInlineJieba = false

        if (isExternalCopyEvo && !isFromGallery && bmp == null) {
            isRecognizing = false
            blocks = initialSystemBlocks
            listMode = true
            statusLabel = if (initialSystemBlocks.isEmpty()) {
                "CopyEVO 插件未返回文字"
            } else {
                "CopyEVO 插件 · ${initialSystemBlocks.size} 段"
            }
            return@LaunchedEffect
        }

        if (activeEngine == OcrEngineOption.ANDROID_SYSTEM && !isFromGallery && initialSystemBlocks.isNotEmpty()) {
            isRecognizing = false
            blocks = initialSystemBlocks
            statusLabel = "系统识别 · ${initialSystemBlocks.size} 段"
            return@LaunchedEffect
        }

        if (bmp == null) {
            isRecognizing = false
            if (initialSystemBlocks.isNotEmpty()) {
                blocks = initialSystemBlocks
                listMode = true
                statusLabel = "系统识别 · ${initialSystemBlocks.size} 段"
            } else {
                blocks = emptyList()
                statusLabel = initialErrorHint ?: "请选择图片进行识字"
            }
            return@LaunchedEffect
        }

        if (activeEngine == OcrEngineOption.ANDROID_SYSTEM) {
            isRecognizing = false
            blocks = emptyList()
            statusLabel = "当前图片来源不支持系统无障碍直取，请切换在线或离线引擎"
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
            OcrEngineOption.ANDROID_SYSTEM -> "识别中…"
        }
        val res = runCatching {
            when (activeEngine) {
                OcrEngineOption.PADDLE_OFFLINE -> CopyEvoOcrEngine.recognize(context, bmp, ocrConfig)
                OcrEngineOption.BAIDU_GENERAL -> OnlineOcrEngines.recognizeBaidu(bmp, ocrConfig, highPrecision = false)
                OcrEngineOption.BAIDU_ACCURATE -> OnlineOcrEngines.recognizeBaidu(bmp, ocrConfig, highPrecision = true)
                OcrEngineOption.XUNFEI_ONLINE -> OnlineOcrEngines.recognizeXunfei(bmp, ocrConfig)
                OcrEngineOption.COPY_EVO_PLUGIN,
                OcrEngineOption.ANDROID_SYSTEM, -> {
                    val fallback = firstImageCapableEngine(ocrConfig)
                    when (fallback) {
                        OcrEngineOption.PADDLE_OFFLINE -> CopyEvoOcrEngine.recognize(context, bmp, ocrConfig)
                        OcrEngineOption.BAIDU_ACCURATE -> OnlineOcrEngines.recognizeBaidu(bmp, ocrConfig, highPrecision = true)
                        OcrEngineOption.XUNFEI_ONLINE -> OnlineOcrEngines.recognizeXunfei(bmp, ocrConfig)
                        else -> OnlineOcrEngines.recognizeBaidu(bmp, ocrConfig, highPrecision = false)
                    }
                }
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

    // The original screen belongs to another window. Only our list or gallery image can be recorded.
    val showList = if (currentBitmap == null) blocks.isNotEmpty() else listMode
    val hasScene = showList || (isFromGallery && currentBitmap != null)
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
                .background(if (isFromGallery) Color.Black else Color.Transparent),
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
                            text = stringResource(if (isFromGallery) R.string.tools_image_ocr else R.string.window_ocr_title),
                            style = MiuixTheme.textStyles.title4,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = initialErrorHint
                                ?: "开启无障碍服务后，从侧边轮盘或通知栏磁贴触发即可透明覆盖在当前屏幕上框选文字，并直接展开分词、复制、搜索与翻译。",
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
                                if (!isFromGallery) {
                                    TextButton(
                                        text = stringResource(R.string.window_ocr_accessibility),
                                        onClick = onOpenAccessibility,
                                        textStyle = style,
                                        insideMargin = margin,
                                        minHeight = 48.dp,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                TextButton(
                                    text = stringResource(R.string.window_ocr_pick),
                                    onClick = onPickImage,
                                    colors = ButtonDefaults.textButtonColorsPrimary(),
                                    textStyle = style,
                                    insideMargin = margin,
                                    minHeight = 48.dp,
                                    modifier = Modifier.weight(1f),
                                )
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
                    itemsIndexed(blocks) { idx, block ->
                        val orderPos = selectedIndices.indexOf(idx)
                        val active = orderPos >= 0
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
                                if (active) {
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
                                            text = "${orderPos + 1}",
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
                    val scaleX: Float
                    val scaleY: Float
                    val offsetX: Float
                    val offsetY: Float
                    if (isFromGallery) {
                        val s = min(containerW / bmp.width.toFloat(), containerH / bmp.height.toFloat())
                        scaleX = s
                        scaleY = s
                        offsetX = (containerW - bmp.width * s) / 2f
                        offsetY = (containerH - bmp.height * s) / 2f
                    } else {
                        scaleX = containerW / bmp.width.toFloat()
                        scaleY = containerH / bmp.height.toFloat()
                        offsetX = 0f
                        offsetY = 0f
                    }

                    val imageBitmap = remember(bmp, isFromGallery) {
                        if (isFromGallery) bmp.asImageBitmap() else null
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(blocks, offsetX, offsetY, scaleX, scaleY) {
                                detectDragGestures(
                                    onDragStart = { start ->
                                        marqueeStart = start
                                        marqueeCurrent = start
                                    },
                                    onDragCancel = {
                                        marqueeStart = null
                                        marqueeCurrent = null
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        marqueeCurrent = change.position
                                    },
                                    onDragEnd = {
                                        val s = marqueeStart
                                        val e = marqueeCurrent
                                        marqueeStart = null
                                        marqueeCurrent = null
                                        if (s != null && e != null) {
                                            val ml = min(s.x, e.x)
                                            val mt = min(s.y, e.y)
                                            val mr = maxOf(s.x, e.x)
                                            val mb = maxOf(s.y, e.y)
                                            if (mr - ml < 18f && mb - mt < 18f) return@detectDragGestures

                                            val matched = blocks.mapIndexedNotNull { idx, block ->
                                                val bl = offsetX + block.rect.left * scaleX
                                                val bt = offsetY + block.rect.top * scaleY
                                                val br = offsetX + block.rect.right * scaleX
                                                val bb = offsetY + block.rect.bottom * scaleY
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
                        if (isFromGallery && imageBitmap != null) {
                            Image(
                                bitmap = imageBitmap,
                                contentDescription = "相册识别画面",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(recordScene),
                            )
                        }

                        // Feather-light dim veil so highlight frames pop right on the live app
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = if (isFromGallery) 0.16f else 0.08f)),
                        )

                        val mStart = marqueeStart
                        val mEnd = marqueeCurrent
                        val marqueeL = if (mStart != null && mEnd != null) min(mStart.x, mEnd.x) else null
                        val marqueeT = if (mStart != null && mEnd != null) min(mStart.y, mEnd.y) else null
                        val marqueeR = if (mStart != null && mEnd != null) maxOf(mStart.x, mEnd.x) else null
                        val marqueeB = if (mStart != null && mEnd != null) maxOf(mStart.y, mEnd.y) else null

                        blocks.forEachIndexed { idx, block ->
                            val orderPos = selectedIndices.indexOf(idx)
                            val active = orderPos >= 0
                            val bl = offsetX + block.rect.left * scaleX
                            val bt = offsetY + block.rect.top * scaleY
                            val br = offsetX + block.rect.right * scaleX
                            val bb = offsetY + block.rect.bottom * scaleY
                            val previewInBox = marqueeL != null && marqueeT != null && marqueeR != null && marqueeB != null &&
                                br >= marqueeL && bl <= marqueeR && bb >= marqueeT && bt <= marqueeB

                            val bx = bl.roundToInt()
                            val by = bt.roundToInt()
                            val bw = with(density) { ((block.rect.width() * scaleX).coerceAtLeast(18f)).toDp() }
                            val bh = with(density) { ((block.rect.height() * scaleY).coerceAtLeast(16f)).toDp() }

                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .offset { IntOffset(bx, by) }
                                    .size(width = bw, height = bh)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(
                                        when {
                                            active -> miuixPrimary.copy(alpha = 0.44f)
                                            previewInBox -> miuixPrimary.copy(alpha = 0.28f)
                                            else -> Color.White.copy(alpha = 0.14f)
                                        }
                                    )
                                    .border(
                                        width = if (active || previewInBox) 1.5.dp else 0.85.dp,
                                        color = if (active) Color.White else miuixPrimary.copy(alpha = 0.82f),
                                        shape = RoundedCornerShape(5.dp),
                                    )
                                    .semantics { contentDescription = block.text }
                                    .selectable(selected = active) {
                                        if (active) selectedIndices.remove(idx) else selectedIndices.add(idx)
                                    },
                            )

                            if (active) {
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
                                        text = "${orderPos + 1}",
                                        style = MiuixTheme.textStyles.footnote2,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }

                        if (marqueeL != null && marqueeT != null && marqueeR != null && marqueeB != null) {
                            val mw = with(density) { (marqueeR - marqueeL).coerceAtLeast(2f).toDp() }
                            val mh = with(density) { (marqueeB - marqueeT).coerceAtLeast(2f).toDp() }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .offset { IntOffset(marqueeL.roundToInt(), marqueeT.roundToInt()) }
                                    .size(width = mw, height = mh)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(miuixPrimary.copy(alpha = 0.16f))
                                    .border(1.6.dp, miuixPrimary, RoundedCornerShape(8.dp)),
                            )
                        }
                    }
                }
            }

            if (isRecognizing) {
                GlassFloatingToolbar(
                    modifier = Modifier.align(Alignment.Center),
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
                    enter = fadeIn() + slideInVertically(initialOffsetY = { -it }),
                    exit = fadeOut() + slideOutVertically(targetOffsetY = { -it }),
                    modifier = Modifier.widthIn(max = 580.dp).onSizeChanged { headerHeightPx = it.height },
                ) {
                    GlassFloatingToolbar(
                        modifier = Modifier.fillMaxWidth(),
                        backdrop = backdrop,
                        cornerRadius = 24.dp,
                        outSidePadding = PaddingValues(0.dp),
                    ) {
                        val cycleEngines = remember(isFromGallery, bmp, initialSystemBlocks) {
                            buildList {
                                if (bmp != null && CopyEvoOcrEngine.isLocalEnginePackaged()) {
                                    add(OcrEngineOption.PADDLE_OFFLINE)
                                }
                                if (bmp != null) {
                                    add(OcrEngineOption.BAIDU_GENERAL)
                                    add(OcrEngineOption.BAIDU_ACCURATE)
                                    add(OcrEngineOption.XUNFEI_ONLINE)
                                }
                                if (!isFromGallery && initialSystemBlocks.isNotEmpty()) {
                                    add(OcrEngineOption.ANDROID_SYSTEM)
                                }
                            }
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
                                        activeEngine = cycleEngines[(cur + 1) % cycleEngines.size]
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
                    enter = fadeIn() + slideInVertically(initialOffsetY = { it }),
                    exit = fadeOut() + slideOutVertically(targetOffsetY = { it }),
                    modifier = Modifier.weight(1f, fill = false).widthIn(max = 580.dp)
                        .onSizeChanged { dockHeightPx = it.height },
                ) {
                    OcrDockLayout { pinActions ->
                        AnimatedVisibility(
                            visible = showInlineJieba || showEngineRow,
                            modifier = if (pinActions) Modifier.weight(1f, fill = false) else Modifier,
                            enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                            exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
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
                                    OcrTextAction(
                                        label = stringResource(if (allSelected) R.string.window_clear_selection else R.string.window_select_all),
                                        active = allSelected,
                                    ) {
                                        selectedIndices.clear()
                                        if (!allSelected) selectedIndices.addAll(blocks.indices)
                                    }
                                    OcrTextAction(stringResource(R.string.window_collapse)) { panelExpanded = false }
                                }
                                HorizontalDivider(color = MiuixTheme.colorScheme.dividerLine)
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    OcrTextAction(stringResource(R.string.window_copy), Modifier.weight(1f)) {
                                        if (activeActionText.isNotBlank()) onCopy(activeActionText)
                                    }
                                    OcrTextAction(stringResource(R.string.window_segment), Modifier.weight(1f), showInlineJieba) {
                                        showInlineJieba = !showInlineJieba
                                    }
                                    OcrTextAction(stringResource(R.string.window_search), Modifier.weight(1f), showEngineRow) {
                                        showEngineRow = !showEngineRow
                                    }
                                    OcrTextAction(stringResource(R.string.window_translate), Modifier.weight(1f)) {
                                        if (activeActionText.isNotBlank()) onTranslate(activeActionText)
                                    }
                                    OcrTextAction(stringResource(R.string.window_share), Modifier.weight(1f)) {
                                        if (activeActionText.isNotBlank()) onShare(activeActionText)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // === COMPACT DRAGGABLE FLOATING OCR ORB (SHOWN ONLY WHEN COLLAPSED) ===
            if (!panelExpanded && (bmp != null || blocks.isNotEmpty())) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp)) {
                    val density = LocalDensity.current
                    val maxX = with(density) { (maxWidth - 52.dp).toPx().coerceAtLeast(0f) }
                    val maxY = with(density) { (maxHeight - 52.dp).toPx().coerceAtLeast(0f) }
                    fun position(offset: Float, limit: Float) = if (offset < 0f) limit else offset.coerceAtMost(limit)

                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(position(fabOffsetX, maxX).roundToInt(), position(fabOffsetY, maxY).roundToInt())
                            }
                            .size(52.dp)
                            .pointerInput(maxX, maxY) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    fabOffsetX = (position(fabOffsetX, maxX) + dragAmount.x).coerceIn(0f, maxX)
                                    fabOffsetY = (position(fabOffsetY, maxY) + dragAmount.y).coerceIn(0f, maxY)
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
private fun OcrTextAction(
    label: String,
    modifier: Modifier = Modifier,
    active: Boolean? = null,
    onClick: () -> Unit,
) {
    TextButton(
        text = label,
        onClick = onClick,
        modifier = if (active == null) modifier else modifier.semantics { selected = active },
        minWidth = 48.dp,
        minHeight = 48.dp,
        insideMargin = PaddingValues(0.dp),
        textStyle = if (active == true) MiuixTheme.textStyles.subtitle else MiuixTheme.textStyles.body2,
        colors = if (active == true) ButtonDefaults.textButtonColorsPrimary()
        else ButtonDefaults.textButtonColors(color = Color.Transparent, textColor = MiuixTheme.colorScheme.onSurface),
    )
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
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        }
    }.getOrNull()
}
