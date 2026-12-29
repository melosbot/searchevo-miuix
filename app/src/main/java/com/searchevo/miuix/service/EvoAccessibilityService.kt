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
import com.searchevo.miuix.SearchEvoApp
import com.searchevo.miuix.data.toFloatingGlassStyle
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
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.coroutines.resume
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported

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

    private fun disableWindowTracking() {
        runCatching {
            val info = serviceInfo ?: return
            val updatedFlags = info.flags and AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS.inv()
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
        disableWindowTracking()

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

    suspend fun captureOcrFrame(): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val executor = captureExecutor ?: mainExecutor
        return withTimeoutOrNull(3_000L) {
            suspendCancellableCoroutine { cont ->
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
                                if (cont.isActive) cont.resume(bitmap) else bitmap?.recycle()
                            }

                            override fun onFailure(errorCode: Int) {
                                if (cont.isActive) cont.resume(null)
                            }
                        },
                    )
                }.onFailure {
                    if (cont.isActive) cont.resume(null)
                }
            }
        }
    }

    /**
     * Only capture a frame when the Miuix surfaces can sample it. After 160 ms, open
     * with the components' opaque backgrounds rather than waiting for the screenshot.
     */
    fun captureScreenAndOpenOverlaySearch(delayMs: Long = 24L) {
        val launchIntent = Intent(this, OverlaySearchActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val snap = SearchEvoApp.instance.settingsStore.currentSnapshot()
        val needsScreenshot = isRuntimeShaderSupported() && snap?.enableGlassBlur == true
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
