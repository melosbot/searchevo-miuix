package com.searchevo.miuix

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Size
import android.view.MotionEvent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.currentStateAsState
import androidx.lifecycle.lifecycleScope
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.searchevo.miuix.data.ParsedQrResult
import com.searchevo.miuix.data.QrCodeClassifier
import com.searchevo.miuix.data.QrContentType
import com.searchevo.miuix.data.UserSettings
import com.searchevo.miuix.ui.behindModal
import com.searchevo.miuix.ui.components.EvoBackSymbol
import com.searchevo.miuix.ui.components.EvoIcons
import com.searchevo.miuix.ui.components.EvoSymbolIcon
import com.searchevo.miuix.ui.components.panelScroll
import com.searchevo.miuix.ui.theme.SearchEvoTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Album1
import top.yukonga.miuix.kmp.icon.symbol.Flashlight
import top.yukonga.miuix.kmp.icon.symbol.FlashlightFill
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

class QrScanActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK))

        setContent {
            val store = SearchEvoApp.instance.settingsStore
            val settings by store.settingsFlow.collectAsStateWithLifecycle(initialValue = store.currentSnapshot() ?: UserSettings())
            SearchEvoTheme(themeMode = settings.themeMode, syncSystemBars = false) {
                QrScannerScreen(
                    onOpenAlipay = { raw ->
                        val ok = QrCodeClassifier.openInAlipay(this, raw)
                        if (!ok) {
                            Toast.makeText(this, "未检测到支付宝或无法直达，已复制内容", Toast.LENGTH_SHORT).show()
                            SearchEvoApp.instance.searchRepository.copyToClipboard("扫码结果", raw)
                        } else {
                            finish()
                        }
                        ok
                    },
                    onOpenWeChat = { raw ->
                        val (ok, usedScanner) = QrCodeClassifier.openInWeChat(this, raw)
                        if (!ok) {
                            Toast.makeText(this, "未检测到微信，已将二维码内容复制到剪贴板", Toast.LENGTH_SHORT).show()
                        } else {
                            if (usedScanner) {
                                Toast.makeText(this, "已复制内容并拉起微信扫一扫", Toast.LENGTH_SHORT).show()
                            }
                            finish()
                        }
                        ok
                    },
                    onOpenUrl = { url ->
                        if (SearchEvoApp.instance.searchRepository.openUrl(url, settings.useCustomTabs)) finish()
                        else Toast.makeText(this, R.string.open_url_failed, Toast.LENGTH_SHORT).show()
                    },
                    onSearchText = { text ->
                        val engine = settings.engines.firstOrNull { it.enabled }
                        if (engine == null) {
                            Toast.makeText(this, R.string.window_qr_no_engine, Toast.LENGTH_SHORT).show()
                        } else lifecycleScope.launch {
                            if (SearchEvoApp.instance.searchRepository.searchWithEngine(engine, text)) finish()
                            else Toast.makeText(this@QrScanActivity, R.string.open_url_failed, Toast.LENGTH_SHORT).show()
                        }
                    },
                    onCopy = { label, text ->
                        SearchEvoApp.instance.searchRepository.copyToClipboard(label, text)
                        Toast.makeText(this, "已复制：$label", Toast.LENGTH_SHORT).show()
                    },
                    onSendToJieba = { text ->
                        startActivity(
                            Intent(this, ScreenContentActivity::class.java).apply {
                                putExtra(ScreenContentActivity.EXTRA_TEXT, text)
                            }
                        )
                        finish()
                    },
                    onOpenWifiSettings = {
                        QrCodeClassifier.openWifiSettings(this)
                        finish()
                    },
                    onBack = { finish() },
                )
            }
        }
    }
}

@Composable
private fun QrScannerScreen(
    onOpenAlipay: (String) -> Boolean,
    onOpenWeChat: (String) -> Boolean,
    onOpenUrl: (String) -> Unit,
    onSearchText: (String) -> Unit,
    onCopy: (String, String) -> Unit,
    onSendToJieba: (String) -> Unit,
    onOpenWifiSettings: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val alipayInstalled = remember { QrCodeClassifier.isAlipayInstalled(context) }
    val wechatInstalled = remember { QrCodeClassifier.isWeChatInstalled(context) }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    var scannedResult by remember { mutableStateOf<ParsedQrResult?>(null) }
    var showSheet by remember { mutableStateOf(false) }
    var autoOpenPayApp by remember { mutableStateOf(false) }
    var torchEnabled by remember { mutableStateOf(false) }
    var zoomRatio by remember { mutableFloatStateOf(1f) }
    var cameraRef by remember { mutableStateOf<Camera?>(null) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val analyzerPaused = remember { AtomicBoolean(false) }
    val focusManager = LocalFocusManager.current

    BackHandler(enabled = scannedResult != null && !showSheet) {}
    val handleDecoded: (String, String) -> Unit = { text, format ->
        // Claim the result before an external launch: frames already posted can otherwise open it twice.
        if (analyzerPaused.compareAndSet(false, true)) {
            vibrateOnDecode(context)
            val parsed = QrCodeClassifier.classify(text, format)
            val launched = autoOpenPayApp && when (parsed.type) {
                QrContentType.ALIPAY -> alipayInstalled && onOpenAlipay(parsed.rawText)
                QrContentType.WECHAT -> wechatInstalled && onOpenWeChat(parsed.rawText)
                else -> false
            }
            if (!launched) {
                focusManager.clearFocus()
                scannedResult = parsed
                showSheet = true
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val decoded = decodeQrFromUri(context, uri)
                if (decoded != null) {
                    handleDecoded(decoded.first, decoded.second)
                } else {
                    Toast.makeText(context, "未在图片中识别到二维码或条形码", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { cameraRef?.cameraControl?.enableTorch(false) }
            analysisExecutor.shutdown()
        }
    }

    Scaffold(containerColor = Color.Black) { _ ->
        Box(
            modifier = Modifier.fillMaxSize().behindModal(scannedResult != null),
        ) {
            // PreviewView can render to a separate SurfaceView. Never sample it as a Compose backdrop.
            Box(Modifier.matchParentSize()) {
                if (hasCameraPermission) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            val previewView = PreviewView(ctx).apply {
                                scaleType = PreviewView.ScaleType.FILL_CENTER
                                setOnTouchListener { view, event ->
                                    if (event.action == MotionEvent.ACTION_UP) {
                                        val factory = meteringPointFactory
                                        val point = factory.createPoint(event.x, event.y)
                                        val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE)
                                            .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                            .build()
                                        cameraRef?.cameraControl?.startFocusAndMetering(action)
                                        view.performClick()
                                    }
                                    true
                                }
                            }
                            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                            cameraProviderFuture.addListener({
                                val provider = runCatching { cameraProviderFuture.get() }.getOrNull() ?: return@addListener
                                val preview = Preview.Builder().build().also {
                                    it.surfaceProvider = previewView.surfaceProvider
                                }
                                val resolutionSelector = ResolutionSelector.Builder()
                                    .setResolutionStrategy(
                                        ResolutionStrategy(
                                            Size(1280, 720),
                                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
                                        )
                                    )
                                    .build()
                                val analyzer = ImageAnalysis.Builder()
                                    .setResolutionSelector(resolutionSelector)
                                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                    .build()
                                    .also { analysis ->
                                        analysis.setAnalyzer(
                                            analysisExecutor,
                                            ProZxingAnalyzer(isPaused = { analyzerPaused.get() }) { text, fmt ->
                                                previewView.post { handleDecoded(text, fmt) }
                                            },
                                        )
                                    }
                                runCatching {
                                    provider.unbindAll()
                                    cameraRef = provider.bindToLifecycle(
                                        lifecycleOwner,
                                        CameraSelector.DEFAULT_BACK_CAMERA,
                                        preview,
                                        analyzer,
                                    )
                                }
                            }, ContextCompat.getMainExecutor(ctx))
                            previewView
                        },
                    )
                }
            }

            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    modifier = Modifier.fillMaxWidth().background(Color.Black)
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlassIconButton(onClick = onBack, fill = Color.Black, size = 48.dp, shadow = null) {
                        EvoBackSymbol(
                            contentDescription = "返回",
                            tint = Color.White,
                            size = EvoIcons.SizeGlassTopBar,
                        )
                    }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.qr_scan_title),
                            style = MiuixTheme.textStyles.headline2,
                            color = Color.White,
                        )
                        if (hasCameraPermission) {
                            Text(
                                text = stringResource(R.string.window_qr_focus),
                                style = MiuixTheme.textStyles.footnote1,
                                color = Color.White,
                            )
                        }
                    }
                    GlassIconButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        fill = Color.Black,
                        size = 48.dp,
                        shadow = null,
                    ) {
                        EvoSymbolIcon(
                            symbol = MiuixIcons.Symbol.Album1,
                            contentDescription = "从相册选图识别",
                            tint = Color.White,
                            size = EvoIcons.SizeGlassTopBar,
                        )
                    }
                }

                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                        .padding(12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (!hasCameraPermission) {
                        Card(
                            modifier = Modifier.widthIn(max = 480.dp)
                                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)),
                        ) {
                            Column(
                                modifier = Modifier.panelScroll().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.window_qr_camera),
                                    style = MiuixTheme.textStyles.title4,
                                )
                                Text(
                                    text = stringResource(R.string.window_qr_camera_hint),
                                    style = MiuixTheme.textStyles.body2,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                                TextButton(
                                    text = "授予相机权限",
                                    onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                    colors = ButtonDefaults.textButtonColorsPrimary(),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    } else if (scannedResult == null) {
                        val lifecycleState by lifecycleOwner.lifecycle.currentStateAsState()
                        ScannerViewfinderOverlay(
                            animate = lifecycleState.isAtLeast(Lifecycle.State.RESUMED),
                            modifier = Modifier.sizeIn(maxWidth = 258.dp, maxHeight = 258.dp).aspectRatio(1f),
                        )
                    }
                }

                if (hasCameraPermission) {
                    Column(
                        modifier = Modifier
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.background(Color.Black, CircleShape).padding(4.dp).selectableGroup(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(1f to "1x", 2f to "2x", 3f to "3x").forEach { (ratio, label) ->
                                ScannerToggle(label, zoomRatio == ratio) {
                                    zoomRatio = ratio
                                    cameraRef?.cameraControl?.setZoomRatio(ratio)
                                }
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            GlassIconButton(
                                onClick = {
                                    val next = !torchEnabled
                                    torchEnabled = next
                                    cameraRef?.cameraControl?.enableTorch(next)
                                },
                                modifier = Modifier.semantics { selected = torchEnabled },
                                fill = if (torchEnabled) Color.White else Color.Black,
                                size = 48.dp,
                            ) {
                                EvoSymbolIcon(
                                    symbol = if (torchEnabled) MiuixIcons.Symbol.FlashlightFill else MiuixIcons.Symbol.Flashlight,
                                    contentDescription = "手电筒",
                                    tint = if (torchEnabled) Color.Black else Color.White,
                                    size = EvoIcons.SizeNav,
                                )
                            }
                            ScannerToggle(
                                label = stringResource(if (autoOpenPayApp) R.string.window_qr_auto_on else R.string.window_qr_auto_off),
                                active = autoOpenPayApp,
                            ) { autoOpenPayApp = !autoOpenPayApp }
                        }
                    }
                }
            }

            // GlassBottomSheet ALWAYS composed per MIUIX skill lifecycle rules
            val result = scannedResult
            GlassBottomSheet(
                show = showSheet && result != null,
                onDismissRequest = { showSheet = false },
                onDismissFinished = {
                    if (!showSheet) {
                        scannedResult = null
                        analyzerPaused.set(false)
                    }
                },
                backdrop = null,
                progressiveBlur = false,
                title = result?.type?.badge ?: "识别结果",
            ) { _ ->
                if (result != null) {
                    ScannerResultPanel(result) {
                        // Primary context-aware actions (Alipay / WeChat / Aggregate Pay / Wi-Fi / URL)
                        when (result.type) {
                            QrContentType.ALIPAY -> {
                                TextButton(
                                    text = if (alipayInstalled) "立即用支付宝打开" else "尝试用支付宝打开",
                                    enabled = showSheet,
                                    onClick = { if (showSheet) onOpenAlipay(result.rawText) },
                                    colors = ButtonDefaults.textButtonColorsPrimary(),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            QrContentType.WECHAT -> {
                                TextButton(
                                    text = if (wechatInstalled) "立即用微信打开 / 扫一扫" else "尝试用微信打开",
                                    enabled = showSheet,
                                    onClick = { if (showSheet) onOpenWeChat(result.rawText) },
                                    colors = ButtonDefaults.textButtonColorsPrimary(),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            QrContentType.AGGREGATE_PAY -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    TextButton(
                                        text = "支付宝打开",
                                        enabled = showSheet,
                                        onClick = { if (showSheet) onOpenAlipay(result.rawText) },
                                        colors = ButtonDefaults.textButtonColorsPrimary(),
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(
                                        text = "微信打开",
                                        enabled = showSheet,
                                        onClick = { if (showSheet) onOpenWeChat(result.rawText) },
                                        colors = ButtonDefaults.textButtonColorsPrimary(),
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                            QrContentType.WIFI -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    if (!result.wifiInfo?.password.isNullOrEmpty()) {
                                        TextButton(
                                            text = "复制密码",
                                            enabled = showSheet,
                                            onClick = { if (showSheet) onCopy("Wi-Fi 密码", result.wifiInfo.password) },
                                            colors = ButtonDefaults.textButtonColorsPrimary(),
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    TextButton(
                                        text = "打开 Wi-Fi 设置",
                                        enabled = showSheet,
                                        onClick = { if (showSheet) onOpenWifiSettings() },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                            QrContentType.URL -> {
                                TextButton(
                                    text = "在浏览器中打开链接",
                                    enabled = showSheet,
                                    onClick = { if (showSheet) onOpenUrl(result.rawText) },
                                    colors = ButtonDefaults.textButtonColorsPrimary(),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            else -> {
                                TextButton(
                                    text = "用默认搜索引擎搜索",
                                    enabled = showSheet,
                                    onClick = { if (showSheet) onSearchText(result.rawText) },
                                    colors = ButtonDefaults.textButtonColorsPrimary(),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }

                        // Never offer to pass network credentials to a payment app.
                        if (result.type == QrContentType.URL || result.type == QrContentType.BARCODE || result.type == QrContentType.TEXT) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                TextButton(
                                    text = "支付宝打开",
                                    enabled = showSheet,
                                    onClick = { if (showSheet) onOpenAlipay(result.rawText) },
                                    modifier = Modifier.weight(1f),
                                    insideMargin = PaddingValues(vertical = 10.dp),
                                )
                                TextButton(
                                    text = "微信打开",
                                    enabled = showSheet,
                                    onClick = { if (showSheet) onOpenWeChat(result.rawText) },
                                    modifier = Modifier.weight(1f),
                                    insideMargin = PaddingValues(vertical = 10.dp),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TextButton(
                                text = "复制内容",
                                enabled = showSheet,
                                onClick = { if (showSheet) onCopy("扫码内容", result.rawText) },
                                modifier = Modifier.weight(1f),
                                insideMargin = PaddingValues(vertical = 10.dp),
                            )
                            TextButton(
                                text = "分词",
                                enabled = showSheet,
                                onClick = { if (showSheet) onSendToJieba(result.rawText) },
                                modifier = Modifier.weight(1f),
                                insideMargin = PaddingValues(vertical = 10.dp),
                            )
                            TextButton(
                                text = "继续扫码",
                                enabled = showSheet,
                                onClick = { showSheet = false },
                                modifier = Modifier.weight(1f),
                                insideMargin = PaddingValues(vertical = 10.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScannerToggle(label: String, active: Boolean, onClick: () -> Unit) {
    TextButton(
        text = label,
        onClick = onClick,
        modifier = Modifier.semantics { selected = active },
        colors = ButtonDefaults.textButtonColors(
            color = if (active) Color.White else Color.Black,
            textColor = if (active) Color.Black else Color.White,
        ),
        textStyle = if (active) MiuixTheme.textStyles.subtitle else MiuixTheme.textStyles.body2,
        minHeight = 48.dp,
        minWidth = 48.dp,
        cornerRadius = 24.dp,
        insideMargin = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
    )
}

@Composable
private fun ScannerResultPanel(result: ParsedQrResult, actions: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(
        Modifier.fillMaxWidth()
            .windowInsetsPadding(
                WindowInsets.systemBars.union(WindowInsets.displayCutout)
                    .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
            )
            .padding(bottom = 12.dp),
    ) {
        // Let short windows scroll as one unit instead of squeezing the payload behind several action rows.
        val pinActions = maxHeight >= 360.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
        val scroll = rememberScrollState()
        Column(
            modifier = if (pinActions) Modifier else Modifier.panelScroll(scroll),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GlassCard(modifier = if (pinActions) Modifier.weight(1f, fill = false) else Modifier) {
                Column(
                    modifier = (if (pinActions) Modifier.panelScroll(scroll) else Modifier)
                        .fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = result.type.subtitle,
                            style = MiuixTheme.textStyles.subtitle,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = result.formatName,
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                    if (result.wifiInfo != null) {
                        Text(
                            text = "Wi-Fi：${result.wifiInfo.ssid}（${result.wifiInfo.security}）",
                            style = MiuixTheme.textStyles.body1,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (result.wifiInfo.password.isNotEmpty()) {
                            var revealed by remember(result) { mutableStateOf(false) }
                            if (revealed) Text(text = result.wifiInfo.password, style = MiuixTheme.textStyles.body2)
                            TextButton(
                                text = stringResource(if (revealed) R.string.window_qr_hide_password else R.string.window_qr_show_password),
                                onClick = { revealed = !revealed },
                            )
                        }
                    } else {
                        Text(text = result.rawText, style = MiuixTheme.textStyles.body1)
                    }
                }
            }
            actions()
        }
    }
}

@Composable
private fun ScannerViewfinderOverlay(
    animate: Boolean,
    modifier: Modifier = Modifier,
) {
    val scanEasing = remember { CubicBezierEasing(0.45f, 0f, 0.55f, 1f) }
    val progressState = if (animate) {
        val transition = rememberInfiniteTransition(label = "scan_line")
        transition.animateFloat(
            initialValue = 0.08f,
            targetValue = 0.92f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1900, easing = scanEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "scan_y",
        )
    } else {
        null
    }

    val accent = MiuixTheme.colorScheme.primary
    Box(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val cornerLen = 28.dp.toPx()
            val stroke = 3.5.dp.toPx()
            val frameStroke = Stroke(width = 1.dp.toPx())
            val frameRadius = CornerRadius(24.dp.toPx())
            val frameColor = Color.White.copy(alpha = 0.28f)
            val laserInset = 14.dp.toPx()
            val laserStroke = 2.6.dp.toPx()
            val laserBrush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, accent, Color.White, accent, Color.Transparent),
                startX = laserInset,
                endX = (w - laserInset).coerceAtLeast(laserInset + 1f),
            )
            val cornerSegments = arrayOf(
                Offset(0f, cornerLen), Offset(0f, 0f),
                Offset(0f, 0f), Offset(cornerLen, 0f),
                Offset(w - cornerLen, 0f), Offset(w, 0f),
                Offset(w, 0f), Offset(w, cornerLen),
                Offset(0f, h - cornerLen), Offset(0f, h),
                Offset(0f, h), Offset(cornerLen, h),
                Offset(w - cornerLen, h), Offset(w, h),
                Offset(w, h), Offset(w, h - cornerLen),
            )

            onDrawBehind {
                drawRoundRect(
                    color = frameColor,
                    cornerRadius = frameRadius,
                    style = frameStroke,
                )
                var i = 0
                while (i < cornerSegments.size) {
                    drawLine(
                        color = accent,
                        start = cornerSegments[i],
                        end = cornerSegments[i + 1],
                        strokeWidth = stroke,
                        cap = StrokeCap.Round,
                    )
                    i += 2
                }
                val p = progressState?.value
                if (p != null) {
                    val y = h * p
                    drawLine(
                        brush = laserBrush,
                        start = Offset(laserInset, y),
                        end = Offset(w - laserInset, y),
                        strokeWidth = laserStroke,
                        cap = StrokeCap.Round,
                    )
                }
            }
        },
    )
}

private fun vibrateOnDecode(context: Context) {
    runCatching {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK))
        } else {
            vibrator.vibrate(VibrationEffect.createOneShot(25L, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }
}

private suspend fun decodeQrFromUri(context: Context, uri: Uri): Pair<String, String>? = withContext(Dispatchers.IO) {
    runCatching {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        val maxDim = maxOf(opts.outWidth, opts.outHeight).coerceAtLeast(1)
        val sample = (maxDim / 1280).coerceAtLeast(1)
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp: Bitmap = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return@withContext null

        val width = bmp.width
        val height = bmp.height
        val pixels = IntArray(width * height)
        bmp.getPixels(pixels, 0, width, 0, 0, width, height)
        bmp.recycle()

        val source = RGBLuminanceSource(width, height, pixels)
        val reader = createProReader()
        val res = reader.decodeWithState(BinaryBitmap(HybridBinarizer(source)))
        res.text to res.barcodeFormat.name
    }.getOrNull()
}

private fun createProReader(): MultiFormatReader = MultiFormatReader().apply {
    setHints(
        mapOf(
            DecodeHintType.POSSIBLE_FORMATS to listOf(
                BarcodeFormat.QR_CODE,
                BarcodeFormat.EAN_13,
                BarcodeFormat.EAN_8,
                BarcodeFormat.CODE_128,
                BarcodeFormat.CODE_39,
                BarcodeFormat.UPC_A,
                BarcodeFormat.UPC_E,
                BarcodeFormat.DATA_MATRIX,
                BarcodeFormat.AZTEC,
                BarcodeFormat.PDF_417,
            ),
            DecodeHintType.TRY_HARDER to true,
            DecodeHintType.CHARACTER_SET to "UTF-8",
        )
    )
}

/**
 * Multi-strategy ZXing analyzer: tries center crop first (fast for payment QR codes),
 * then full frame, then 90-degree rotated Y-plane for vertical 1D barcodes.
 */
private class ProZxingAnalyzer(
    private val isPaused: () -> Boolean,
    private val onDecoded: (String, String) -> Unit,
) : ImageAnalysis.Analyzer {

    private val reader = createProReader()
    private var lastAnalyzeMs = 0L
    private var frameCount = 0
    private var yBuffer = ByteArray(0)
    private var rotBuffer = ByteArray(0)

    override fun analyze(image: ImageProxy) {
        if (isPaused()) {
            image.close()
            return
        }
        val now = System.currentTimeMillis()
        if (now - lastAnalyzeMs < 110L) {
            image.close()
            return
        }
        lastAnalyzeMs = now
        frameCount++
        try {
            val plane = image.planes.firstOrNull() ?: return
            val buffer = plane.buffer
            val remaining = buffer.remaining()
            if (yBuffer.size < remaining) yBuffer = ByteArray(remaining)
            val data = yBuffer
            buffer.get(data, 0, remaining)
            val w = image.width
            val h = image.height
            val stride = plane.rowStride

            // 1) Center crop ROI (fast and handles busy backgrounds)
            val cropW = (w * 0.65f).toInt().coerceAtLeast(1)
            val cropH = (h * 0.65f).toInt().coerceAtLeast(1)
            val left = (w - cropW) / 2
            val top = (h - cropH) / 2
            val centerSource = PlanarYUVLuminanceSource(data, stride, h, left, top, cropW, cropH, false)
            val centerHit = runCatching { reader.decodeWithState(BinaryBitmap(HybridBinarizer(centerSource))) }.getOrNull()
            if (centerHit != null && !centerHit.text.isNullOrBlank()) {
                onDecoded(centerHit.text, centerHit.barcodeFormat.name)
                return
            }

            // 2) Full frame fallback on every 2nd frame
            if (frameCount % 2 == 0) {
                reader.reset()
                val fullSource = PlanarYUVLuminanceSource(data, stride, h, 0, 0, w, h, false)
                val fullHit = runCatching { reader.decodeWithState(BinaryBitmap(HybridBinarizer(fullSource))) }.getOrNull()
                if (fullHit != null && !fullHit.text.isNullOrBlank()) {
                    onDecoded(fullHit.text, fullHit.barcodeFormat.name)
                    return
                }
            }

            // 3) Rotated 90-degree fallback on every 4th frame (vertical 1D barcodes, stride-safe)
            if (frameCount % 4 == 0 && stride >= w && remaining >= (h - 1) * stride + w) {
                reader.reset()
                val needed = w * h
                if (rotBuffer.size < needed) rotBuffer = ByteArray(needed)
                val rotated = rotBuffer
                for (y in 0 until h) {
                    val rowOff = y * stride
                    val dstCol = h - 1 - y
                    for (x in 0 until w) {
                        rotated[x * h + dstCol] = data[rowOff + x]
                    }
                }
                val rotSource = PlanarYUVLuminanceSource(rotated, h, w, 0, 0, h, w, false)
                val rotHit = runCatching { reader.decodeWithState(BinaryBitmap(HybridBinarizer(rotSource))) }.getOrNull()
                if (rotHit != null && !rotHit.text.isNullOrBlank()) {
                    onDecoded(rotHit.text, rotHit.barcodeFormat.name)
                }
            }
        } finally {
            reader.reset()
            image.close()
        }
    }
}
