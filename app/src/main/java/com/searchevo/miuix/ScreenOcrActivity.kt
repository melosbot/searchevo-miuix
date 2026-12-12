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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.searchevo.miuix.data.ActionRouter
import com.searchevo.miuix.data.FloatingGlassStyle
import com.searchevo.miuix.data.ItemDisplayMode
import com.searchevo.miuix.data.OcrConfig
import com.searchevo.miuix.data.OcrEngineOption
import com.searchevo.miuix.data.SearchEngine
import com.searchevo.miuix.data.UserSettings
import com.searchevo.miuix.data.sortedEnabledEngines
import com.searchevo.miuix.data.toFloatingGlassStyle
import com.searchevo.miuix.ocr.CopyEvoOcrEngine
import com.searchevo.miuix.ocr.OcrTextBlock
import com.searchevo.miuix.ocr.OnlineOcrEngines
import com.searchevo.miuix.service.EvoAccessibilityService
import com.searchevo.miuix.ui.components.EngineItemChip
import com.searchevo.miuix.ui.components.EvoIcons
import com.searchevo.miuix.ui.components.EvoSymbolIcon
import com.searchevo.miuix.ui.components.FloatingGlassSurface
import com.searchevo.miuix.ui.components.JiebaTokenFlow
import com.searchevo.miuix.ui.components.OverlaySurfaceTier
import com.searchevo.miuix.ui.components.ProvideOverlayGlassEnv
import com.searchevo.miuix.ui.components.disableOverlayWindowTransition
import com.searchevo.miuix.ui.theme.SearchEvoTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.AiScan
import top.yukonga.miuix.kmp.icon.symbol.Album1
import top.yukonga.miuix.kmp.icon.symbol.Clear
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Copy
import top.yukonga.miuix.kmp.icon.symbol.Cut
import top.yukonga.miuix.kmp.icon.symbol.ListView
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.icon.symbol.SelectAll
import top.yukonga.miuix.kmp.icon.symbol.Share
import top.yukonga.miuix.kmp.icon.symbol.Translate
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * In-place Direct On-Screen OCR Overlay (`singleInstance` + isolated `taskAffinity=""`)
 * so triggering from any third-party app NEVER pulls SearchEVO's main task to the foreground!
 *
 * Designed strictly with MIUIX 0.9.5-rc05 adaptive theme colors, squircle geometry,
 * borderless MIUIX Symbol bottom toolbar, and inline Jieba word-cut sheet.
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
                    glassStyle = settings.toFloatingGlassStyle(),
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
    glassStyle: FloatingGlassStyle,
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
    val accRunning by EvoAccessibilityService.isRunning.collectAsStateWithLifecycle()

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

    val backdrop = rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface)
    val miuixPrimary = MiuixTheme.colorScheme.primary
    val miuixOnSurface = MiuixTheme.colorScheme.onSurface
    val miuixSummary = MiuixTheme.colorScheme.onSurfaceVariantSummary

    ProvideOverlayGlassEnv(
        style = glassStyle,
        backdrop = backdrop,
        hasLiveBackdrop = isFromGallery && currentBitmap != null,
        forcePerComponentBlur = glassStyle.enableGlassBlur,
    ) {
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
                        .padding(22.dp)
                        .widthIn(max = 520.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = if (isFromGallery) stringResource(R.string.tools_image_ocr) else "屏幕文字识别 (PaddleOCR / 系统直取)",
                            style = MiuixTheme.textStyles.title4,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = initialErrorHint
                                ?: "开启无障碍服务后，从侧边轮盘或通知栏磁贴触发即可透明覆盖在当前屏幕上框选文字，并直接展开分词、复制、搜索与翻译。",
                            style = MiuixTheme.textStyles.body2,
                            color = miuixSummary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            TextButton(
                                text = "相册选图识字",
                                onClick = onPickImage,
                                colors = ButtonDefaults.textButtonColorsPrimary(),
                                modifier = Modifier.weight(1f),
                            )
                            if (!isFromGallery) {
                                TextButton(
                                    text = if (accRunning) "重开无障碍授权" else "开启无障碍服务",
                                    onClick = onOpenAccessibility,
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
            } else if (listMode || bmp == null) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MiuixTheme.colorScheme.surface)
                        .then(if (isFromGallery) Modifier.layerBackdrop(backdrop) else Modifier)
                        .statusBarsPadding(),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 66.dp, bottom = 220.dp),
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
                                    .clickable {
                                        if (active) selectedIndices.remove(idx) else selectedIndices.add(idx)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (active) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(miuixPrimary),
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
                                    .layerBackdrop(backdrop),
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
                                    .clickable {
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

            // === TOP STATUS & ACTION CAPSULE (UNIFIED HERO GLASS, EXPANDED BY DEFAULT) ===
            AnimatedVisibility(
                visible = panelExpanded && (bmp != null || blocks.isNotEmpty()),
                enter = fadeIn() + slideInVertically(initialOffsetY = { -it }),
                exit = fadeOut() + slideOutVertically(targetOffsetY = { -it }),
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                FloatingGlassSurface(
                    shape = CircleShape,
                    cornerRadiusDp = 24.dp,
                    tier = OverlaySurfaceTier.HERO_GLASS,
                    fillMaxWidth = false,
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = initialErrorHint ?: statusLabel,
                            style = MiuixTheme.textStyles.footnote1,
                            color = miuixOnSurface,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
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
                        if (cycleEngines.size > 1) {
                            Text(
                                text = activeEngine.shortLabel,
                                style = MiuixTheme.textStyles.footnote2,
                                color = miuixPrimary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .squircleClip(8.dp)
                                    .squircleBackground(MiuixTheme.colorScheme.tertiaryContainer, 8.dp)
                                    .clickable {
                                        val cur = cycleEngines.indexOf(activeEngine)
                                        activeEngine = cycleEngines[(cur + 1) % cycleEngines.size]
                                    }
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable { listMode = !listMode },
                            contentAlignment = Alignment.Center,
                        ) {
                            EvoSymbolIcon(
                                symbol = MiuixIcons.Symbol.ListView,
                                contentDescription = if (listMode) "原屏视图" else "列表视图",
                                tint = if (listMode) miuixPrimary else miuixOnSurface,
                                size = EvoIcons.SizeNav,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onPickImage),
                            contentAlignment = Alignment.Center,
                        ) {
                            EvoSymbolIcon(
                                symbol = MiuixIcons.Symbol.Album1,
                                contentDescription = "换图",
                                tint = miuixOnSurface,
                                size = EvoIcons.SizeNav,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onBack),
                            contentAlignment = Alignment.Center,
                        ) {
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

            if (isRecognizing) {
                FloatingGlassSurface(
                    shape = RoundedCornerShape(20.dp),
                    cornerRadiusDp = 20.dp,
                    tier = OverlaySurfaceTier.HERO_GLASS,
                    fillMaxWidth = false,
                    modifier = Modifier.align(Alignment.Center),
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

            // === BOTTOM MIUIX FLOATING DOCK (UNIFIED PANEL GLASS, EXPANDED BY DEFAULT) ===
            AnimatedVisibility(
                visible = panelExpanded && blocks.isNotEmpty(),
                enter = fadeIn() + slideInVertically(initialOffsetY = { it }),
                exit = fadeOut() + slideOutVertically(targetOffsetY = { it }),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .widthIn(max = 580.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // 1) Inline MIUIX Jieba Panel
                    AnimatedVisibility(
                        visible = showInlineJieba,
                        enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
                    ) {
                        FloatingGlassSurface(
                            shape = RoundedCornerShape(22.dp),
                            cornerRadiusDp = 22.dp,
                            tier = OverlaySurfaceTier.UNIFIED_PANEL,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = "分词选词",
                                            style = MiuixTheme.textStyles.headline2,
                                            color = miuixOnSurface,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            text = if (singleCharMode) "单字" else "词组",
                                            style = MiuixTheme.textStyles.footnote2,
                                            color = miuixPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier
                                                .squircleClip(8.dp)
                                                .squircleBackground(MiuixTheme.colorScheme.tertiaryContainer, 8.dp)
                                                .clickable { singleCharMode = !singleCharMode }
                                                .padding(horizontal = 9.dp, vertical = 3.dp),
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        if (selectedTokenIndices.isNotEmpty()) {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .clickable { selectedTokenIndices.clear() },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                EvoSymbolIcon(
                                                    symbol = MiuixIcons.Symbol.Clear,
                                                    contentDescription = "重置",
                                                    tint = miuixPrimary,
                                                    size = EvoIcons.SizeInline,
                                                )
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .clickable { showInlineJieba = false },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            EvoSymbolIcon(
                                                symbol = MiuixIcons.Symbol.Close1,
                                                contentDescription = "收起分词",
                                                tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                                size = EvoIcons.SizeRow,
                                            )
                                        }
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 210.dp)
                                        .verticalScroll(rememberScrollState()),
                                ) {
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

                    // 2) Inline Search Engine Strip (reusing EngineItemChip!)
                    if (showEngineRow) {
                        FloatingGlassSurface(
                            shape = RoundedCornerShape(18.dp),
                            cornerRadiusDp = 18.dp,
                            tier = OverlaySurfaceTier.UNIFIED_PANEL,
                        ) {
                            LazyRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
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
                    }

                    // 3) Unified Glass Floating Toolbar with Borderless Symbol Actions
                    FloatingGlassSurface(
                        shape = RoundedCornerShape(22.dp),
                        cornerRadiusDp = 22.dp,
                        tier = OverlaySurfaceTier.UNIFIED_PANEL,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 11.dp),
                            verticalArrangement = Arrangement.spacedBy(9.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                val preview = when {
                                    showInlineJieba && selectedTokenIndices.isNotEmpty() ->
                                        "已拼词：${activeActionText.replace('\n', ' ').take(28)}"
                                    selectedIndices.isEmpty() ->
                                        "点选或划选文字（未选时默认操作全部 ${blocks.size} 段）"
                                    else ->
                                        "已选 ${selectedIndices.size} 段：${selectedBlockText.replace('\n', ' ').take(26)}"
                                }
                                Text(
                                    text = preview,
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = miuixSummary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(Modifier.width(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier
                                            .squircleClip(8.dp)
                                            .clickable {
                                                if (selectedIndices.size == blocks.size) {
                                                    selectedIndices.clear()
                                                } else {
                                                    selectedIndices.clear()
                                                    selectedIndices.addAll(blocks.indices)
                                                }
                                            }
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    ) {
                                        EvoSymbolIcon(
                                            symbol = MiuixIcons.Symbol.SelectAll,
                                            contentDescription = null,
                                            tint = miuixPrimary,
                                            size = EvoIcons.SizeInline,
                                        )
                                        Text(
                                            text = if (selectedIndices.size == blocks.size) "清空" else "全选",
                                            style = MiuixTheme.textStyles.footnote1,
                                            color = miuixPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                    Text(
                                        text = "收起",
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = miuixSummary,
                                        modifier = Modifier
                                            .squircleClip(8.dp)
                                            .clickable { panelExpanded = false }
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }

                            HorizontalDivider(color = MiuixTheme.colorScheme.dividerLine)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                MiuixBorderlessAction(
                                    symbol = MiuixIcons.Symbol.Copy,
                                    label = "复制",
                                    highlighted = false,
                                    onClick = { if (activeActionText.isNotBlank()) onCopy(activeActionText) },
                                    modifier = Modifier.weight(1f),
                                )
                                MiuixBorderlessAction(
                                    symbol = MiuixIcons.Symbol.Cut,
                                    label = "分词",
                                    highlighted = showInlineJieba,
                                    onClick = { showInlineJieba = !showInlineJieba },
                                    modifier = Modifier.weight(1f),
                                )
                                MiuixBorderlessAction(
                                    symbol = MiuixIcons.Symbol.Search,
                                    label = "搜索",
                                    highlighted = showEngineRow,
                                    onClick = { showEngineRow = !showEngineRow },
                                    modifier = Modifier.weight(1f),
                                )
                                MiuixBorderlessAction(
                                    symbol = MiuixIcons.Symbol.Translate,
                                    label = "翻译",
                                    highlighted = false,
                                    onClick = { if (activeActionText.isNotBlank()) onTranslate(activeActionText) },
                                    modifier = Modifier.weight(1f),
                                )
                                MiuixBorderlessAction(
                                    symbol = MiuixIcons.Symbol.Share,
                                    label = "分享",
                                    highlighted = false,
                                    onClick = { if (activeActionText.isNotBlank()) onShare(activeActionText) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }

            // === COMPACT DRAGGABLE FLOATING OCR ORB (SHOWN ONLY WHEN COLLAPSED) ===
            if (!panelExpanded && (bmp != null || blocks.isNotEmpty())) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val density = LocalDensity.current
                    val fabSizePx = with(density) { 52.dp.toPx() }
                    val marginPx = with(density) { 16.dp.toPx() }
                    val topSafePx = with(density) { 56.dp.toPx() }
                    val bottomSafePx = with(density) { 92.dp.toPx() }
                    val maxX = (with(density) { maxWidth.toPx() } - fabSizePx - marginPx).coerceAtLeast(marginPx)
                    val maxY = (with(density) { maxHeight.toPx() } - fabSizePx - bottomSafePx).coerceAtLeast(topSafePx)

                    if (fabOffsetX < 0f || fabOffsetY < 0f) {
                        fabOffsetX = maxX
                        fabOffsetY = maxY
                    }
                    val clampedX = fabOffsetX.coerceIn(marginPx, maxX)
                    val clampedY = fabOffsetY.coerceIn(topSafePx, maxY)

                    Box(
                        modifier = Modifier
                            .offset { IntOffset(clampedX.roundToInt(), clampedY.roundToInt()) }
                            .size(52.dp)
                            .pointerInput(maxX, maxY) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    fabOffsetX = (fabOffsetX + dragAmount.x).coerceIn(marginPx, maxX)
                                    fabOffsetY = (fabOffsetY + dragAmount.y).coerceIn(topSafePx, maxY)
                                }
                            },
                    ) {
                        FloatingGlassSurface(
                            shape = CircleShape,
                            cornerRadiusDp = 26.dp,
                            tier = OverlaySurfaceTier.HERO_GLASS,
                            fillMaxWidth = false,
                            consumeClicks = false,
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable { panelExpanded = true },
                        ) {
                            EvoSymbolIcon(
                                symbol = if (selectedIndices.isNotEmpty()) MiuixIcons.Symbol.Cut else MiuixIcons.Symbol.AiScan,
                                contentDescription = "展开 OCR 工具栏",
                                tint = miuixPrimary,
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
private fun MiuixBorderlessAction(
    symbol: VariableSymbol,
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint = if (highlighted) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        EvoSymbolIcon(
            symbol = symbol,
            contentDescription = label,
            tint = tint,
            size = EvoIcons.SizeNav,
        )
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote2,
            color = tint,
            fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Normal,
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
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        }
    }.getOrNull()
}
