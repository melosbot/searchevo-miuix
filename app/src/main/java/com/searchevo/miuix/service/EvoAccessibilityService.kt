package com.searchevo.miuix.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.view.Display
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import androidx.core.content.ContextCompat
import com.searchevo.miuix.OverlaySearchActivity
import com.searchevo.miuix.ScreenContentActivity
import com.searchevo.miuix.ScreenOcrActivity
import com.searchevo.miuix.SearchEvoApp
import com.searchevo.miuix.data.OverlayBackgroundBlurMode
import com.searchevo.miuix.data.toFloatingGlassStyle
import com.searchevo.miuix.ocr.CopyEvoOcrEngine
import com.searchevo.miuix.ocr.OcrTextBlock
import com.searchevo.miuix.ui.HyperGlassHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class EvoAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var captureExecutor: ExecutorService? = null
    private var handleController: EdgeHandleController? = null
    private var screenReceiverRegistered = false

    private val screenStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
            when (action) {
                Intent.ACTION_SCREEN_OFF -> {
                    if (pm?.isInteractive == true) return
                    handleController?.setScreenInteractive(false)
                }
                Intent.ACTION_USER_PRESENT -> {
                    handleController?.setScreenInteractive(true)
                }
                Intent.ACTION_SCREEN_ON -> {
                    val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                    if (pm?.isInteractive != false && km?.isKeyguardLocked != true) {
                        handleController?.setScreenInteractive(true)
                    }
                }
            }
        }
    }

    private fun setRetrieveInteractiveWindowsFlag(enabled: Boolean) {
        runCatching {
            val info = serviceInfo ?: return
            val updatedFlags = if (enabled) {
                info.flags or AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
            } else {
                info.flags and AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS.inv()
            }
            if (info.flags != updatedFlags || info.eventTypes != 0 || info.notificationTimeout != 0L) {
                info.flags = updatedFlags
                info.eventTypes = 0
                info.notificationTimeout = 0
                serviceInfo = info
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        _isRunning.value = true
        captureExecutor = Executors.newSingleThreadExecutor()

        // Enforce zero background event wakeups and zero persistent interactive-window tracking
        setRetrieveInteractiveWindowsFlag(false)

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(this, screenStateReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        screenReceiverRegistered = true

        // TYPE_ACCESSIBILITY_OVERLAY sits at higher z-order on HyperOS & requires zero notification!
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
        val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val unlockedInteractive = (pm?.isInteractive != false) && (km?.isKeyguardLocked != true)
        handleController = EdgeHandleController(this, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY).apply {
            setScreenInteractive(unlockedInteractive)
        }
        serviceScope.launch {
            SearchEvoApp.instance.settingsStore.settingsFlow
                .map { Triple(it.edgeConfig, it.wheelSlots, it.wheelDisplayMode) to it.toFloatingGlassStyle() }
                .distinctUntilChanged()
                .collect { (triple, glassStyle) ->
                    val (config, wheelSlots, displayMode) = triple
                    handleController?.applyConfig(config, wheelSlots, displayMode, glassStyle)
                }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        handleController?.onConfigurationChanged()
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        if (screenReceiverRegistered) {
            runCatching { unregisterReceiver(screenStateReceiver) }
            screenReceiverRegistered = false
        }
        handleController?.clear()
        handleController = null
        captureExecutor?.shutdownNow()
        captureExecutor = null
        serviceScope.cancel()
        if (instance === this) {
            instance = null
        }
        _isRunning.value = false
        super.onDestroy()
    }

    fun getForegroundPackageName(): String? {
        val activePkg = runCatching { rootInActiveWindow?.packageName?.toString() }.getOrNull()
        if (!activePkg.isNullOrBlank() && activePkg != packageName && activePkg != "com.android.systemui") {
            return activePkg
        }
        val currentWindows = runCatching { windows }.getOrNull().orEmpty()
        val active = currentWindows.filter { it.isActive }
        val target = if (active.isEmpty()) currentWindows.singleOrNull { it.isFocused } else active.singleOrNull()
        if (target?.type != AccessibilityWindowInfo.TYPE_APPLICATION) return null
        val pkg = runCatching { target.root?.packageName?.toString() }.getOrNull()
        return pkg?.takeIf { it.isNotBlank() && it != packageName && it != "com.android.systemui" }
    }

    fun extractScreenTexts(): List<String> {
        val collected = LinkedHashSet<String>()
        val activeWindows = runCatching { windows }.getOrNull().orEmpty()
        var visitedAny = false
        for (window in activeWindows) {
            val root = runCatching { window.root }.getOrNull() ?: continue
            val pkg = root.packageName?.toString().orEmpty()
            if (pkg == packageName || pkg == "com.android.systemui") continue
            visitedAny = true
            traverseNode(root, collected, 0)
        }
        if (!visitedAny) {
            rootInActiveWindow?.let { root ->
                if (root.packageName?.toString() != packageName) {
                    traverseNode(root, collected, 0)
                }
            }
        }
        return collected.toList()
    }

    fun captureAndOpenScreenContent() {
        val texts = extractScreenTexts()
        val intent = Intent(this, ScreenContentActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putStringArrayListExtra(ScreenContentActivity.EXTRA_PARAGRAPHS, ArrayList(texts))
        }
        runCatching { startActivity(intent) }
    }

    /**
     * Extracts screen text blocks WITH their exact screen-space bounding boxes via Android
     * AccessibilityNodeInfo (used for zero-latency Android System Screen Recognition mode).
     */
    fun extractScreenTextBlocks(): List<OcrTextBlock> {
        val blocks = ArrayList<OcrTextBlock>()
        val seenKeys = HashSet<String>()
        val activeWindows = runCatching { windows }.getOrNull().orEmpty()
        var visitedAny = false
        for (window in activeWindows) {
            val root = runCatching { window.root }.getOrNull() ?: continue
            val pkg = root.packageName?.toString().orEmpty()
            if (pkg == packageName || pkg == "com.android.systemui") continue
            visitedAny = true
            traverseNodeWithBounds(root, blocks, seenKeys, 0)
        }
        if (!visitedAny) {
            rootInActiveWindow?.let { root ->
                if (root.packageName?.toString() != packageName) {
                    traverseNodeWithBounds(root, blocks, seenKeys, 0)
                }
            }
        }
        return blocks.sortedWith(compareBy<OcrTextBlock> { it.rect.top / 24 }.thenBy { it.rect.left })
    }

    /**
     * Silent screenshot via Android 11-17 AccessibilityService.takeScreenshot -> ScreenOcrActivity!
     * Captures BOTH the screen bitmap AND Android Accessibility text bounds so the user can
     * seamlessly use either PaddleOCR (PP-OCRv6) or Android System Screen Recognition.
     */
    fun captureScreenForOcr() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            setRetrieveInteractiveWindowsFlag(true)
            val executor = captureExecutor ?: mainExecutor
            mainHandler.postDelayed({
                val systemBlocks = try {
                    runCatching { extractScreenTextBlocks() }.getOrDefault(emptyList())
                } finally {
                    setRetrieveInteractiveWindowsFlag(false)
                }
                CopyEvoOcrEngine.setPendingSystemBlocks(systemBlocks)
                runCatching {
                    takeScreenshot(
                        Display.DEFAULT_DISPLAY,
                        executor,
                        object : TakeScreenshotCallback {
                            override fun onSuccess(screenshot: ScreenshotResult) {
                                val hwBuffer = screenshot.hardwareBuffer
                                var hardwareBitmap: Bitmap? = null
                                val bitmap = try {
                                    hardwareBitmap = Bitmap.wrapHardwareBuffer(hwBuffer, screenshot.colorSpace)
                                    hardwareBitmap?.copy(Bitmap.Config.ARGB_8888, false)
                                } finally {
                                    hardwareBitmap?.recycle()
                                    hwBuffer.close()
                                }
                                if (bitmap != null) {
                                    CopyEvoOcrEngine.setPendingScreenshot(bitmap)
                                }
                                val intent = Intent(this@EvoAccessibilityService, ScreenOcrActivity::class.java).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                                }
                                runCatching { startActivity(intent) }
                            }

                            override fun onFailure(errorCode: Int) {
                                val intent = Intent(this@EvoAccessibilityService, ScreenOcrActivity::class.java).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                                    putExtra(
                                        ScreenOcrActivity.EXTRA_ERROR_HINT,
                                        "无障碍截屏未授权 (code=$errorCode)：覆盖更新后请在系统无障碍设置中关闭再重新开启「搜索进化 MIUIX」即可启用静默截屏 OCR。",
                                    )
                                }
                                runCatching { startActivity(intent) }
                            }
                        },
                    )
                }.onFailure { err ->
                    val intent = Intent(this@EvoAccessibilityService, ScreenOcrActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                        putExtra(ScreenOcrActivity.EXTRA_ERROR_HINT, "截屏失败：${err.message}")
                    }
                    runCatching { startActivity(intent) }
                }
            }, 140L)
        } else {
            val systemBlocks = runCatching { extractScreenTextBlocks() }.getOrDefault(emptyList())
            CopyEvoOcrEngine.setPendingSystemBlocks(systemBlocks)
            val intent = Intent(this, ScreenOcrActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            runCatching { startActivity(intent) }
        }
    }

    /**
     * Captures a single live screen frame so [OverlaySearchActivity] can render genuine MIUIX
     * `Modifier.glassPanel` / `Modifier.textureBlur` AGSL Liquid Glass identical to `GlassNavigationBar`.
     * Bounded by a 160ms fallback so Quick Search always opens instantaneously even if rate-limited.
     * Skips screenshot capture completely when glass blur is disabled or background blur mode is NONE.
     */
    fun captureScreenAndOpenOverlaySearch(delayMs: Long = 24L) {
        val launchIntent = Intent(this, OverlaySearchActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val snap = SearchEvoApp.instance.settingsStore.currentSnapshot()
        val needsScreenshot = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            (snap == null || (snap.enableGlassBlur && snap.overlayBgBlurMode != OverlayBackgroundBlurMode.NONE))
        if (!needsScreenshot) {
            HyperGlassHelper.setPendingOverlayScreenshot(null)
            runCatching { startActivity(launchIntent) }
            return
        }
        val executor = captureExecutor ?: mainExecutor
        val launched = java.util.concurrent.atomic.AtomicBoolean(false)
        fun launchOnce(bitmap: Bitmap?) {
            if (launched.compareAndSet(false, true)) {
                HyperGlassHelper.setPendingOverlayScreenshot(bitmap)
                runCatching { startActivity(launchIntent) }
            } else {
                bitmap?.recycle()
            }
        }
        mainHandler.postDelayed({
            // Safety fallback so Quick Search never waits more than 160ms
            mainHandler.postDelayed({ launchOnce(null) }, 160L)
            runCatching {
                takeScreenshot(
                    Display.DEFAULT_DISPLAY,
                    executor,
                    object : TakeScreenshotCallback {
                        override fun onSuccess(screenshot: ScreenshotResult) {
                            val hwBuffer = screenshot.hardwareBuffer
                            var hardwareBitmap: Bitmap? = null
                            val bmp = try {
                                hardwareBitmap = Bitmap.wrapHardwareBuffer(hwBuffer, screenshot.colorSpace)
                                hardwareBitmap?.copy(Bitmap.Config.ARGB_8888, false)
                            } finally {
                                hardwareBitmap?.recycle()
                                hwBuffer.close()
                            }
                            launchOnce(bmp)
                        }

                        override fun onFailure(errorCode: Int) {
                            launchOnce(null)
                        }
                    },
                )
            }.onFailure {
                launchOnce(null)
            }
        }, delayMs)
    }

    private fun traverseNodeWithBounds(
        node: AccessibilityNodeInfo?,
        out: MutableList<OcrTextBlock>,
        seen: MutableSet<String>,
        depth: Int,
    ) {
        if (node == null || depth > 42 || out.size >= 180) return
        val visible = runCatching { node.isVisibleToUser }.getOrDefault(true)
        if (visible) {
            val rawText = node.text?.toString()?.trim().takeUnless { it.isNullOrEmpty() }
                ?: node.contentDescription?.toString()?.trim().takeUnless { it.isNullOrEmpty() }
            if (!rawText.isNullOrEmpty()) {
                val rect = Rect()
                node.getBoundsInScreen(rect)
                if (rect.width() >= 12 && rect.height() >= 12 && rect.left >= 0 && rect.top >= 0) {
                    val key = "${rawText}_${rect.left / 8}_${rect.top / 8}"
                    if (seen.add(key)) {
                        out.add(OcrTextBlock(rect = rect, text = rawText, confidence = 1.0f))
                    }
                }
            }
        }
        val count = node.childCount
        for (i in 0 until count) {
            traverseNodeWithBounds(node.getChild(i), out, seen, depth + 1)
        }
    }

    private fun traverseNode(node: AccessibilityNodeInfo?, out: LinkedHashSet<String>, depth: Int) {
        if (node == null || depth > 40 || out.size >= 160) return
        val text = node.text?.toString()?.trim()
        if (!text.isNullOrEmpty() && text.length >= 2) {
            out.add(text)
        }
        val desc = node.contentDescription?.toString()?.trim()
        if (!desc.isNullOrEmpty() && desc.length >= 2 && desc != text) {
            out.add(desc)
        }
        val count = node.childCount
        for (i in 0 until count) {
            traverseNode(node.getChild(i), out, depth + 1)
        }
    }

    companion object {
        @Volatile
        var instance: EvoAccessibilityService? = null
            private set

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun openAccessibilitySettings(context: android.content.Context) {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }
    }
}
