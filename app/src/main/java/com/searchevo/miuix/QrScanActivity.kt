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
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.searchevo.miuix.ui.theme.SearchEvoTheme
import com.searchevo.miuix.ui.components.EvoIcons
import com.searchevo.miuix.ui.components.EvoSymbolIcon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Album1
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.Flashlight
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

class QrScanActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val settings by SearchEvoApp.instance.settingsStore.settingsFlow.collectAsStateWithLifecycle(initialValue = UserSettings())
            SearchEvoTheme(themeMode = settings.themeMode, syncSystemBars = false) {
                QrScannerScreen(
                    enableGlassBlur = settings.enableGlassBlur,
                    onOpenAlipay = { raw ->
                        val ok = QrCodeClassifier.openInAlipay(this, raw)
                        if (!ok) {
                            Toast.makeText(this, "未检测到支付宝或无法直达，已复制内容", Toast.LENGTH_SHORT).show()
                            SearchEvoApp.instance.searchRepository.copyToClipboard("扫码结果", raw)
                        } else {
                            finish()
                        }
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
                    },
                    onOpenUrl = { url ->
                        SearchEvoApp.instance.searchRepository.openUrl(url)
                        finish()
                    },
                    onSearchText = { text ->
                        val engine = settings.engines.firstOrNull { it.enabled } ?: settings.engines.first()
                        lifecycleScope.launch {
                            SearchEvoApp.instance.searchRepository.searchWithEngine(engine, text)
                            finish()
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
    enableGlassBlur: Boolean,
    onOpenAlipay: (String) -> Unit,
    onOpenWeChat: (String) -> Unit,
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

    LaunchedEffect(showSheet) {
        analyzerPaused.set(showSheet)
    }

    val handleDecoded: (String, String) -> Unit = { text, format ->
        if (!showSheet) {
            vibrateOnDecode(context)
            val parsed = QrCodeClassifier.classify(text, format)
            scannedResult = parsed
            if (autoOpenPayApp && parsed.type == QrContentType.ALIPAY && alipayInstalled) {
                onOpenAlipay(parsed.rawText)
            } else if (autoOpenPayApp && parsed.type == QrContentType.WECHAT && wechatInstalled) {
                onOpenWeChat(parsed.rawText)
            } else {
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

    val backdrop = rememberLayerBackdrop(backgroundColor = Color.Black)
    val activeBackdrop = if (enableGlassBlur) backdrop else null

    Scaffold(containerColor = Color.Black) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            // Recorded camera layer for Glass overlays
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(backdrop),
            ) {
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
                } else {
                    Card(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "需要相机权限以使用专业离线扫码",
                                style = MiuixTheme.textStyles.title4,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "支持支付宝、微信、聚合收款码、Wi-Fi 码与商品条码，本地 ZXing 识别，也可以直接从相册选图识别。",
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                TextButton(
                                    text = "授予相机权限",
                                    onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                    colors = ButtonDefaults.textButtonColorsPrimary(),
                                )
                                TextButton(
                                    text = "从相册识码",
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // Animated professional viewfinder frame (paused while result sheet is shown)
            if (hasCameraPermission && !showSheet) {
                ScannerViewfinderOverlay(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(258.dp),
                )
            }

            // Top Glass Action Bar (outside recorded backdrop)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                GlassIconButton(
                    onClick = onBack,
                    backdrop = activeBackdrop,
                    fill = Color.Black.copy(alpha = 0.42f),
                ) {
                    EvoSymbolIcon(
                        symbol = MiuixIcons.Symbol.Back,
                        contentDescription = "返回",
                        tint = Color.White,
                        size = EvoIcons.SizeNav,
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "专业扫码",
                        style = MiuixTheme.textStyles.headline2,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "支持支付宝 / 微信 / 聚合码 · 点击画面对焦",
                        style = MiuixTheme.textStyles.footnote2,
                        color = Color.White.copy(alpha = 0.78f),
                    )
                }

                GlassIconButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    backdrop = activeBackdrop,
                    fill = Color.Black.copy(alpha = 0.42f),
                ) {
                    EvoSymbolIcon(
                        symbol = MiuixIcons.Symbol.Album1,
                        contentDescription = "从相册选图识别",
                        tint = Color.White,
                        size = EvoIcons.SizeNav,
                    )
                }
            }

            // Bottom floating controls: Zoom pills + Auto-open pay toggle + Flashlight
            if (hasCameraPermission) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Zoom ratio selector (great for distant Alipay/WeChat payment QR codes)
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.48f))
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf(1f to "1x", 2f to "2x", 3f to "3x").forEach { (ratio, label) ->
                            val selected = zoomRatio == ratio
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (selected) MiuixTheme.colorScheme.primary else Color.Transparent)
                                    .clickable {
                                        zoomRatio = ratio
                                        cameraRef?.cameraControl?.setZoomRatio(ratio)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = label,
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = Color.White,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GlassIconButton(
                            onClick = {
                                val next = !torchEnabled
                                torchEnabled = next
                                cameraRef?.cameraControl?.enableTorch(next)
                            },
                            backdrop = activeBackdrop,
                            fill = if (torchEnabled) MiuixTheme.colorScheme.primary.copy(alpha = 0.85f) else Color.Black.copy(alpha = 0.45f),
                        ) {
                            EvoSymbolIcon(
                                symbol = MiuixIcons.Symbol.Flashlight,
                                contentDescription = "手电筒",
                                tint = Color.White,
                                size = EvoIcons.SizeNav,
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (autoOpenPayApp) MiuixTheme.colorScheme.primary.copy(alpha = 0.9f)
                                    else Color.Black.copy(alpha = 0.52f)
                                )
                                .clickable { autoOpenPayApp = !autoOpenPayApp }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = if (autoOpenPayApp) "扫到支付码自动直达：开" else "扫到支付码自动直达：关",
                                style = MiuixTheme.textStyles.footnote1,
                                color = Color.White,
                                fontWeight = FontWeight.Medium,
                            )
                        }

                        GlassIconButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            backdrop = activeBackdrop,
                            fill = Color.Black.copy(alpha = 0.45f),
                        ) {
                            EvoSymbolIcon(
                                symbol = MiuixIcons.Symbol.Album1,
                                contentDescription = "相册",
                                tint = Color.White,
                                size = EvoIcons.SizeNav,
                            )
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
                    if (!showSheet) scannedResult = null
                },
                backdrop = activeBackdrop,
                progressiveBlur = false,
                title = result?.type?.badge ?: "识别结果",
            ) { _ ->
                if (result != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .navigationBarsPadding(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = result.type.subtitle,
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = MiuixTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = result.formatName,
                                        style = MiuixTheme.textStyles.footnote2,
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
                                        Text(
                                            text = "密码：${result.wifiInfo.password}",
                                            style = MiuixTheme.textStyles.body2,
                                        )
                                    }
                                } else {
                                    Text(
                                        text = result.rawText,
                                        style = MiuixTheme.textStyles.body2,
                                        maxLines = 5,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }

                        // Primary context-aware actions (Alipay / WeChat / Aggregate Pay / Wi-Fi / URL)
                        when (result.type) {
                            QrContentType.ALIPAY -> {
                                TextButton(
                                    text = if (alipayInstalled) "立即用支付宝打开" else "尝试用支付宝打开",
                                    onClick = { onOpenAlipay(result.rawText) },
                                    colors = ButtonDefaults.textButtonColorsPrimary(),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            QrContentType.WECHAT -> {
                                TextButton(
                                    text = if (wechatInstalled) "立即用微信打开 / 扫一扫" else "尝试用微信打开",
                                    onClick = { onOpenWeChat(result.rawText) },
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
                                        onClick = { onOpenAlipay(result.rawText) },
                                        colors = ButtonDefaults.textButtonColorsPrimary(),
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(
                                        text = "微信打开",
                                        onClick = { onOpenWeChat(result.rawText) },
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
                                            onClick = { onCopy("Wi-Fi 密码", result.wifiInfo?.password.orEmpty()) },
                                            colors = ButtonDefaults.textButtonColorsPrimary(),
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    TextButton(
                                        text = "打开 Wi-Fi 设置",
                                        onClick = onOpenWifiSettings,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                            QrContentType.URL -> {
                                TextButton(
                                    text = "在浏览器中打开链接",
                                    onClick = { onOpenUrl(result.rawText) },
                                    colors = ButtonDefaults.textButtonColorsPrimary(),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            else -> {
                                TextButton(
                                    text = "用默认搜索引擎搜索",
                                    onClick = { onSearchText(result.rawText) },
                                    colors = ButtonDefaults.textButtonColorsPrimary(),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }

                        // Always provide Alipay & WeChat quick handoff for any code (merchant/generic URLs)
                        if (result.type !in setOf(QrContentType.ALIPAY, QrContentType.WECHAT, QrContentType.AGGREGATE_PAY)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                TextButton(
                                    text = "支付宝打开",
                                    onClick = { onOpenAlipay(result.rawText) },
                                    modifier = Modifier.weight(1f),
                                    insideMargin = PaddingValues(vertical = 10.dp),
                                )
                                TextButton(
                                    text = "微信打开",
                                    onClick = { onOpenWeChat(result.rawText) },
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
                                onClick = { onCopy("扫码内容", result.rawText) },
                                modifier = Modifier.weight(1f),
                                insideMargin = PaddingValues(vertical = 10.dp),
                            )
                            TextButton(
                                text = "Jieba 分词",
                                onClick = { onSendToJieba(result.rawText) },
                                modifier = Modifier.weight(1f),
                                insideMargin = PaddingValues(vertical = 10.dp),
                            )
                            TextButton(
                                text = "继续扫码",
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
private fun ScannerViewfinderOverlay(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "scan_line")
    val progress by transition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "scan_y",
    )

    val accent = MiuixTheme.colorScheme.primary
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cornerLen = 28.dp.toPx()
        val stroke = 3.5.dp.toPx()

        // Subtle outer rounded frame
        drawRoundRect(
            color = Color.White.copy(alpha = 0.28f),
            cornerRadius = CornerRadius(24.dp.toPx()),
            style = Stroke(width = 1.dp.toPx()),
        )

        // Four corner brackets
        val corners = listOf(
            Offset(0f, cornerLen) to Offset(0f, 0f),
            Offset(0f, 0f) to Offset(cornerLen, 0f),
            Offset(w - cornerLen, 0f) to Offset(w, 0f),
            Offset(w, 0f) to Offset(w, cornerLen),
            Offset(0f, h - cornerLen) to Offset(0f, h),
            Offset(0f, h) to Offset(cornerLen, h),
            Offset(w - cornerLen, h) to Offset(w, h),
            Offset(w, h) to Offset(w, h - cornerLen),
        )
        for ((start, end) in corners) {
            drawLine(color = accent, start = start, end = end, strokeWidth = stroke, cap = StrokeCap.Round)
        }

        // Smooth scanning laser bar
        val y = h * progress
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, accent, Color.White, accent, Color.Transparent),
            ),
            start = Offset(14.dp.toPx(), y),
            end = Offset(w - 14.dp.toPx(), y),
            strokeWidth = 2.6.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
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
            val data = ByteArray(buffer.remaining())
            buffer.get(data)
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

            // 3) Rotated 90-degree fallback on every 4th frame (vertical barcodes)
            if (frameCount % 4 == 0 && stride == w) {
                reader.reset()
                val rotated = ByteArray(w * h)
                for (y in 0 until h) {
                    for (x in 0 until w) {
                        rotated[x * h + (h - 1 - y)] = data[y * w + x]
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
