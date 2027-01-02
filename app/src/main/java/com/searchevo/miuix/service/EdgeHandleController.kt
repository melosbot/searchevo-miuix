package com.searchevo.miuix.service

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.searchevo.miuix.ConfirmFreezeActivity
import com.searchevo.miuix.ForegroundFreeformActivity
import com.searchevo.miuix.MainActivity
import com.searchevo.miuix.OverlaySearchActivity
import com.searchevo.miuix.R
import com.searchevo.miuix.SearchEvoApp
import com.searchevo.miuix.data.ActionRouter
import com.searchevo.miuix.data.AppShortcutItem
import com.searchevo.miuix.data.EdgeConfig
import com.searchevo.miuix.data.EdgeTriggerAction
import com.searchevo.miuix.data.EdgeTriggerMode
import com.searchevo.miuix.data.FloatingGlassStyle
import com.searchevo.miuix.data.ItemDisplayMode
import com.searchevo.miuix.data.OcrEngineOption
import com.searchevo.miuix.data.SearchEngine
import com.searchevo.miuix.data.ShortcutLaunchResult
import com.searchevo.miuix.data.ShortcutType
import com.searchevo.miuix.data.WheelSlotItem
import com.searchevo.miuix.data.WheelSlotType
import com.searchevo.miuix.data.hasSubmenu
import com.searchevo.miuix.data.isPublishedDynamicShortcut
import com.searchevo.miuix.data.isShellShortcut
import com.searchevo.miuix.ui.resolveFeedback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.round
import kotlin.math.roundToInt

/**
 * Manages invisible (or preview-highlighted) edge bars and bottom-corner gesture triggers,
 * including SearchEVO's signature one-finger press-slide-release Radial Pie Wheel.
 */
class EdgeHandleController(
    private val context: Context,
    private val windowType: Int,
    private val clock: () -> Long = SystemClock::uptimeMillis,
) {
    private enum class HapticStrength { LIGHT, MEDIUM, STRONG }

    private data class IconPrewarmKey(
        val displayMode: ItemDisplayMode,
        val iconSizePx: Int,
        val slotSpecs: List<String>,
    )

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val attachedViews = mutableListOf<View>()
    private var activeHandle: View? = null
    private var activeWheelView: PieWheelOverlayView? = null
    private var cornerWheel: PieWheelOverlayView? = null
    private var currentWheelSlots: List<WheelSlotItem> = emptyList()
    private var currentWheelDisplayMode: ItemDisplayMode = ItemDisplayMode.ICON_AND_TEXT
    private var lastConfig: EdgeConfig? = null
    private var lastOrientation: Int = android.content.res.Configuration.ORIENTATION_UNDEFINED
    private var lastGlassStyle: FloatingGlassStyle = FloatingGlassStyle()
    private val submenuState = WheelSubmenuState()
    private val holdHandler = Handler(Looper.getMainLooper())
    private var holdRunnable: Runnable? = null

    private val prewarmScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var prewarmJob: Job? = null
    @Volatile
    private var prewarmedKey: IconPrewarmKey? = null
    @Volatile
    private var prewarmedLevel1Icons: List<Bitmap?>? = null
    @Volatile
    private var prewarmedSubmenuIcons: Map<Int, List<Bitmap?>>? = null

    private var screenReceiverRegistered: Boolean = false
    private val screenStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            when (action) {
                Intent.ACTION_SCREEN_OFF -> {
                    if (pm?.isInteractive == true) return
                    setScreenInteractive(false)
                }
                Intent.ACTION_USER_PRESENT -> {
                    setScreenInteractive(true)
                }
                Intent.ACTION_SCREEN_ON -> {
                    val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                    if (pm?.isInteractive != false && km?.isKeyguardLocked != true) {
                        setScreenInteractive(true)
                    }
                }
            }
        }
    }

    internal val hasPendingHoldTimer: Boolean
        get() = holdRunnable != null

    @Volatile
    private var screenInteractive: Boolean = true

    fun startScreenStateTracking() {
        if (!screenReceiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
            }
            ContextCompat.registerReceiver(context, screenStateReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            screenReceiverRegistered = true
        }
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val unlockedInteractive = (pm?.isInteractive != false) && (km?.isKeyguardLocked != true)
        setScreenInteractive(unlockedInteractive)
    }

    fun release() {
        if (screenReceiverRegistered) {
            runCatching { context.unregisterReceiver(screenStateReceiver) }
            screenReceiverRegistered = false
        }
        prewarmJob?.cancel()
        prewarmJob = null
        prewarmedKey = null
        prewarmedLevel1Icons = null
        prewarmedSubmenuIcons = null
        prewarmScope.cancel()
        clear()
    }

    fun setScreenInteractive(interactive: Boolean) {
        if (screenInteractive == interactive) return
        screenInteractive = interactive
        if (!interactive) {
            clear()
        } else if (attachedViews.isEmpty()) {
            lastConfig?.let {
                applyConfig(
                    config = it,
                    wheelSlots = currentWheelSlots,
                    wheelDisplayMode = currentWheelDisplayMode,
                    glassStyle = lastGlassStyle,
                    forceRebuild = true,
                )
            }
        }
    }

    fun applyConfig(
        config: EdgeConfig,
        wheelSlots: List<WheelSlotItem>,
        wheelDisplayMode: ItemDisplayMode = ItemDisplayMode.ICON_AND_TEXT,
        glassStyle: FloatingGlassStyle = FloatingGlassStyle(),
        forceRebuild: Boolean = false,
    ) {
        val currentOrientation = context.resources.configuration.orientation
        if (!forceRebuild &&
            screenInteractive &&
            config.overlayEnabled &&
            attachedViews.isNotEmpty() &&
            lastConfig == config &&
            currentWheelSlots == wheelSlots &&
            currentWheelDisplayMode == wheelDisplayMode &&
            lastGlassStyle == glassStyle &&
            lastOrientation == currentOrientation
        ) {
            return
        }

        clear()
        currentWheelSlots = wheelSlots
        currentWheelDisplayMode = wheelDisplayMode
        lastGlassStyle = glassStyle
        lastConfig = config
        lastOrientation = currentOrientation
        if (!config.overlayEnabled || !screenInteractive) return
        val isLandscape = currentOrientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        if (config.hideInLandscape && isLandscape) return

        scheduleIconPrewarm(config, wheelSlots, wheelDisplayMode)

        val (screenW, screenH) = getScreenSize()
        val density = context.resources.displayMetrics.density
        val corner = config.normalizedCornerSize()
        val cornerHeight = if (config.cornerGestureEnabled) {
            (corner.cornerVerticalHeightDp * density).roundToInt().coerceAtMost(screenH)
        } else 0

        // Preserve the side position unless it would intrude into the corner on a short screen.
        val sideBottom = screenH - cornerHeight
        val sideHeight = (config.edgeHeightDp.coerceIn(64, 196) * density).toInt().coerceAtMost(sideBottom)
        if (sideHeight > 0) {
            val sideWidth = (config.edgeWidthDp.coerceIn(12, 44) * density).toInt()
            val y = ((screenH - sideHeight) * config.edgeVerticalBias.coerceIn(0.06f, 0.92f)).toInt()
                .coerceAtMost(sideBottom - sideHeight)
            if (config.leftEdgeEnabled) {
                addHandleView(config, sideWidth, sideHeight, isLeft = true, y = y)
            }
            if (config.rightEdgeEnabled) {
                addHandleView(config, sideWidth, sideHeight, isLeft = false, y = y)
            }
        }
        if (cornerHeight > 0 && screenW >= 2) {
            if (config.triggerMode == EdgeTriggerMode.PIE_WHEEL && wheelSlots.isNotEmpty()) {
                // One hidden, non-touchable window for both corners. Never attach it during MOVE.
                cornerWheel = attachWheel(config, cornerBounds = Rect(0, 0, screenW, screenH))
                cornerWheel?.let(attachedViews::add)
            }
            val bottomWidth = (corner.cornerHorizontalWidthDp * density).roundToInt().coerceAtMost(screenW / 2)
            val bottomHeight = (corner.cornerHorizontalHeightDp * density).roundToInt().coerceAtMost(cornerHeight)
            val uprightWidth = (corner.cornerVerticalWidthDp * density).roundToInt().coerceAtMost(bottomWidth)
            for (left in listOf(true, false)) {
                val listener = gestureListener(config, left, isCorner = true)
                // Both lengths include the elbow. Give it to the bottom strip exactly once.
                addHandleView(config, bottomWidth, bottomHeight, left, y = 0, cornerListener = listener)
                if (cornerHeight > bottomHeight) {
                    addHandleView(config, uprightWidth, cornerHeight - bottomHeight, left, y = bottomHeight, cornerListener = listener)
                }
            }
        }
    }

    private fun buildIconPrewarmKey(
        config: EdgeConfig,
        wheelSlots: List<WheelSlotItem>,
        displayMode: ItemDisplayMode,
    ): IconPrewarmKey {
        val density = context.resources.displayMetrics.density
        val orbPx = config.wheelOrbSizeDp.coerceIn(42, 68) * density
        val iconRatio = if (config.wheelTransparentOrbs) 0.78f else 0.56f
        val iconSizePx = (orbPx * iconRatio * 1.4f).toInt().coerceIn(96, 256)
        val specs = wheelSlots.map { slot ->
            val childSpecs = if (slot.hasSubmenu) {
                slot.children.joinToString(",") { c ->
                    "${c.type.ordinal}:${c.action.ordinal}:${c.packageName}:${c.customIconPath}:${c.isShellShortcut}"
                }
            } else ""
            "${slot.type.ordinal}:${slot.action.ordinal}:${slot.packageName}:${slot.customIconPath}:${slot.isShellShortcut}|$childSpecs"
        }
        return IconPrewarmKey(displayMode, iconSizePx, specs)
    }

    private fun scheduleIconPrewarm(
        config: EdgeConfig,
        wheelSlots: List<WheelSlotItem>,
        displayMode: ItemDisplayMode,
    ) {
        if (config.triggerMode != EdgeTriggerMode.PIE_WHEEL ||
            displayMode == ItemDisplayMode.TEXT_ONLY ||
            wheelSlots.isEmpty()
        ) {
            prewarmJob?.cancel()
            prewarmJob = null
            prewarmedKey = null
            prewarmedLevel1Icons = null
            prewarmedSubmenuIcons = null
            return
        }
        val key = buildIconPrewarmKey(config, wheelSlots, displayMode)
        if (key == prewarmedKey && prewarmedLevel1Icons != null) return

        prewarmJob?.cancel()
        prewarmedKey = key
        prewarmedLevel1Icons = null
        prewarmedSubmenuIcons = null
        val slotsSnapshot = wheelSlots.toList()
        prewarmJob = prewarmScope.launch {
            val l1 = withContext(Dispatchers.IO) {
                slotsSnapshot.map { WheelIconLoader.loadSlotIcon(context, it, key.iconSizePx) }
            }
            if (prewarmedKey != key) return@launch
            prewarmedLevel1Icons = l1
            cornerWheel?.updateIcons(l1)
            activeWheelView?.takeIf { it !== cornerWheel }?.updateIcons(l1)

            if (slotsSnapshot.any { it.hasSubmenu }) {
                val l2 = withContext(Dispatchers.IO) {
                    buildMap {
                        slotsSnapshot.forEachIndexed { idx, slot ->
                            if (slot.hasSubmenu) {
                                put(idx, slot.children.map { WheelIconLoader.loadSlotIcon(context, it, key.iconSizePx) })
                            }
                        }
                    }
                }
                if (prewarmedKey != key) return@launch
                prewarmedSubmenuIcons = l2
                cornerWheel?.updateIcons(l1, l2)
                activeWheelView?.takeIf { it !== cornerWheel }?.updateIcons(l1, l2)
            }
        }
    }

    fun onConfigurationChanged() {
        lastConfig?.let {
            applyConfig(it, currentWheelSlots, currentWheelDisplayMode, lastGlassStyle, forceRebuild = true)
        }
    }

    fun clear() {
        activeHandle = null
        dismissWheel()
        cornerWheel = null
        for (view in attachedViews) {
            runCatching { windowManager.removeViewImmediate(view) }
        }
        attachedViews.clear()
    }

    private fun showSideWheel(config: EdgeConfig, isLeft: Boolean, downY: Float) {
        if (currentWheelSlots.isEmpty()) return
        val (screenW, screenH) = getScreenSize()
        val inset = 10f * context.resources.displayMetrics.density
        activeWheelView = attachWheel(
            config = config,
            isLeft = isLeft,
            anchorX = if (isLeft) inset else screenW - inset,
            anchorY = downY.coerceIn(screenH * 0.16f, screenH * 0.88f),
            screenBounds = Rect(0, 0, screenW, screenH),
        )
    }

    private fun attachWheel(
        config: EdgeConfig,
        isLeft: Boolean = true,
        anchorX: Float = 0f,
        anchorY: Float = 0f,
        cornerBounds: Rect? = null,
        screenBounds: Rect? = cornerBounds,
    ): PieWheelOverlayView? {
        val cachedL1 = prewarmedLevel1Icons?.takeIf { it.size == currentWheelSlots.size }
        val cachedL2 = prewarmedSubmenuIcons
        val wheel = PieWheelOverlayView(
            context = context,
            slots = currentWheelSlots,
            anchorX = anchorX,
            anchorY = anchorY,
            isLeft = isLeft,
            cornerBounds = cornerBounds,
            outerRadiusDp = config.wheelRadiusDp,
            centerZoneDp = config.wheelCenterZoneDp,
            orbSizeDp = config.wheelOrbSizeDp,
            displayMode = currentWheelDisplayMode,
            transparentOrbs = config.wheelTransparentOrbs,
            hideCenterHub = config.wheelHideCenterHub,
            centerSlot = config.effectiveWheelCenterSlot,
            glassStyle = lastGlassStyle,
            screenBounds = screenBounds,
            initialIcons = cachedL1,
            initialSubmenuIcons = cachedL2,
            clock = clock,
        )
        val useBlur = lastGlassStyle.enableGlassBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        val wheelFlags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED else 0) or
            (if (useBlur) WindowManager.LayoutParams.FLAG_BLUR_BEHIND else 0)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            windowType,
            wheelFlags,
            PixelFormat.TRANSLUCENT,
        ).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                setFitInsetsTypes(0)
            }
            if (useBlur && cornerBounds == null) blurBehindRadius = wheel.windowBlurRadiusPx
        }
        return runCatching {
            windowManager.addView(wheel, params)
            wheel
        }.getOrNull()
    }

    private fun syncCornerBlur(wheel: PieWheelOverlayView) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val params = wheel.layoutParams as WindowManager.LayoutParams
        if (params.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND == 0) return
        val maxRadius = wheel.windowBlurRadiusPx
        val alpha = wheel.alpha
        // Quantize blur into 6 discrete steps + 0.14 deadzone to avoid 40-50 WMS IPCs per swipe.
        val radius = when {
            maxRadius <= 0 || alpha < 0.14f -> 0
            alpha >= 0.99f -> maxRadius
            else -> {
                val step = (maxRadius / 6f).coerceAtLeast(1f)
                (round((maxRadius * alpha) / step) * step).roundToInt().coerceIn(1, maxRadius)
            }
        }
        if (radius == params.blurBehindRadius) return
        params.blurBehindRadius = radius
        runCatching { windowManager.updateViewLayout(wheel, params) }
    }

    private data class WheelDismissResult(
        val zone: PieWheelOverlayView.PiePointerZone,
        val slot: WheelSlotItem?,
        val wasSubmenu: Boolean,
    )

    private fun cancelHoldTimer() {
        holdRunnable?.let(holdHandler::removeCallbacks)
        holdRunnable = null
    }

    private fun scheduleHoldTick(
        wheel: PieWheelOverlayView,
        config: EdgeConfig,
        isCorner: Boolean,
    ) {
        cancelHoldTimer()
        if (!submenuState.isHoldPending) return
        val delay = submenuState.nextTickDelayMs(clock(), config.wheelSubmenuHoldMs) ?: return
        val runnable = object : Runnable {
            override fun run() {
                holdRunnable = null
                if (activeWheelView !== wheel || submenuState.mode != WheelSubmenuMode.LEVEL_1) return
                val transition = submenuState.onTick(clock(), config.wheelSubmenuHoldMs)
                applySubmenuTransition(wheel, config, isCorner, transition)
            }
        }
        holdRunnable = runnable
        holdHandler.postDelayed(runnable, delay)
    }

    private fun applySubmenuTransition(
        wheel: PieWheelOverlayView,
        config: EdgeConfig,
        isCorner: Boolean,
        transition: WheelSubmenuState.Transition,
    ) {
        when (transition) {
            is WheelSubmenuState.Transition.Expanded -> {
                cancelHoldTimer()
                if (wheel.enterSubmenu(transition.parentIndex, transition.originX, transition.originY)) {
                    if (isCorner) syncCornerBlur(wheel)
                    vibrate(config.hapticFeedback, HapticStrength.MEDIUM)
                }
            }
            WheelSubmenuState.Transition.ProgressChanged -> {
                val clampedHoldMs = config.wheelSubmenuHoldMs.coerceIn(EdgeConfig.SUBMENU_HOLD_MS_RANGE)
                wheel.setHoldIndicator(
                    slotIndex = submenuState.holdSlotIndex,
                    progress = submenuState.holdProgress,
                    visible = submenuState.showHoldProgress,
                    startMs = submenuState.holdStartMs,
                    durationMs = clampedHoldMs,
                )
                scheduleHoldTick(wheel, config, isCorner)
            }
            WheelSubmenuState.Transition.None -> {
                if (submenuState.isHoldPending) {
                    scheduleHoldTick(wheel, config, isCorner)
                } else {
                    cancelHoldTimer()
                }
            }
        }
    }

    private fun dismissWheel(): WheelDismissResult? {
        cancelHoldTimer()
        val wheel = activeWheelView ?: run {
            submenuState.reset()
            return null
        }
        val wasSubmenu = wheel.isSubmenuActive
        val zone = wheel.pointerZone
        val chosen = wheel.getSelectedSlot()
        activeWheelView = null
        submenuState.reset()
        wheel.resetGesture()
        if (wheel === cornerWheel) {
            wheel.visibility = View.GONE
            wheel.alpha = 0f
            syncCornerBlur(wheel)
        } else {
            runCatching { windowManager.removeViewImmediate(wheel) }
        }
        return WheelDismissResult(zone, chosen, wasSubmenu)
    }

    private fun addHandleView(
        config: EdgeConfig,
        width: Int,
        height: Int,
        isLeft: Boolean,
        y: Int,
        cornerListener: View.OnTouchListener? = null,
    ) {
        val isCorner = cornerListener != null
        val density = context.resources.displayMetrics.density
        val effectiveAlpha = if (config.previewVisible) {
            0.34f
        } else {
            config.handleAlpha.coerceIn(0f, 0.75f)
        }

        val view = View(context).apply {
            if (effectiveAlpha <= 0.005f) {
                setBackgroundColor(Color.TRANSPARENT)
            } else {
                val alphaInt = (effectiveAlpha * 255).toInt()
                background = GradientDrawable().apply {
                    setColor(Color.argb(alphaInt, 52, 130, 255))
                    val r = 12f * density
                    cornerRadii = when {
                        isCorner && y > 0 -> floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
                        isLeft -> floatArrayOf(0f, 0f, r, r, r, r, 0f, 0f)
                        else -> floatArrayOf(r, r, 0f, 0f, 0f, 0f, r, r)
                    }
                    if (config.previewVisible) {
                        setStroke((1.5f * density).toInt(), Color.argb(180, 52, 130, 255))
                    }
                }
            }
            contentDescription = if (isCorner) "角落轮盘触发区" else "侧边轮盘触发条"
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            var lastW = -1
            var lastH = -1
            view.addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
                if (v.width == lastW && v.height == lastH) return@addOnLayoutChangeListener
                lastW = v.width
                lastH = v.height
                if (config.hyperOsAntiConflict && v.width > 0 && v.height > 0) {
                    v.systemGestureExclusionRects = listOf(Rect(0, 0, v.width, v.height))
                } else {
                    v.systemGestureExclusionRects = emptyList()
                }
            }
        }

        view.setOnTouchListener(cornerListener ?: gestureListener(config, isLeft, isCorner = false))
        val params = WindowManager.LayoutParams(
            width,
            height,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            // Directions are physical (rawX), independent of the UI's layout direction.
            gravity = (if (isLeft) Gravity.LEFT else Gravity.RIGHT) or (if (isCorner) Gravity.BOTTOM else Gravity.TOP)
            this.y = y
            if (isCorner && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                // Align to the display edge. Mandatory navigation gestures can still take over.
                setFitInsetsTypes(0)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        runCatching {
            windowManager.addView(view, params)
            attachedViews.add(view)
        }
    }

    private fun gestureListener(config: EdgeConfig, isLeft: Boolean, isCorner: Boolean): View.OnTouchListener {
        val density = context.resources.displayMetrics.density
        val wheelActivateSlop = if (isCorner) 0f else config.wheelTriggerSlopDp.coerceIn(4, 24) * density
        val submenuArmDistancePx = EdgeConfig.SUBMENU_ARM_DISTANCE_DP * density
        val shortThreshold = 22f * density
        val verticalThreshold = 26f * density
        val longThreshold = 90f * density
        val tapSlop = 12f * density

        var downX = 0f
        var downY = 0f
        var triggered = false
        var wheelShown = false
        var tapCandidate = false

        return View.OnTouchListener { handle, event ->
            // A second contact on another arm must not replace the first finger's origin or release it.
            if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                if (activeHandle != null && activeHandle !== handle) return@OnTouchListener true
                activeHandle = handle
            } else if (activeHandle !== handle) return@OnTouchListener true

            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    cancelHoldTimer()
                    submenuState.reset()
                    downX = event.rawX
                    downY = event.rawY
                    triggered = false
                    wheelShown = false
                    tapCandidate = config.allowTapTrigger
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downX
                    val dy = event.rawY - downY

                    if (config.triggerMode == EdgeTriggerMode.PIE_WHEEL) {
                        val distance = hypot(dx, dy)
                        if (isCorner && distance >= tapSlop) tapCandidate = false
                        if (!wheelShown && distance > wheelActivateSlop) {
                            wheelShown = true
                            if (isCorner) {
                                activeWheelView = cornerWheel?.apply { beginCorner(isLeft) }
                            } else {
                                vibrate(config.hapticFeedback, HapticStrength.LIGHT)
                                showSideWheel(config, isLeft, downY)
                            }
                        }
                        activeWheelView?.let { wheel ->
                            if (submenuState.mode == WheelSubmenuMode.LEVEL_2 && wheel.isSubmenuActive) {
                                val changed = wheel.updateSubmenuPointer(event.rawX, event.rawY, submenuArmDistancePx)
                                submenuState.updateLevel2Selection(wheel.submenuSelectedIndex)
                                if (changed) vibrate(config.hapticFeedback, HapticStrength.LIGHT)
                            } else {
                                val changed = wheel.updatePointer(event.rawX, event.rawY, distance)
                                if (isCorner) syncCornerBlur(wheel)
                                if (changed) vibrate(config.hapticFeedback, HapticStrength.LIGHT)

                                val slotIndex = if (wheel.pointerZone == PieWheelOverlayView.PiePointerZone.SLOT) {
                                    wheel.selectedIndex
                                } else {
                                    -1
                                }
                                val slot = currentWheelSlots.getOrNull(slotIndex)
                                val nearEnough = isCorner || wheel.isPointerNearOrb(slotIndex, event.rawX, event.rawY)
                                val canExpand = slot?.hasSubmenu == true && nearEnough
                                val transition = submenuState.onLevel1Pointer(
                                    slotIndex = slotIndex,
                                    canExpand = canExpand,
                                    pointerX = event.rawX,
                                    pointerY = event.rawY,
                                    nowMs = clock(),
                                    enabled = config.wheelSubmenuEnabled,
                                    holdMs = config.wheelSubmenuHoldMs,
                                )
                                applySubmenuTransition(wheel, config, isCorner, transition)
                            }
                        }
                    } else if (!triggered && !isCorner) {
                        val inwardDx = if (isLeft) dx else -dx
                        if (inwardDx > longThreshold && abs(dy) < inwardDx * 1.4f && config.longSwipeAction != EdgeTriggerAction.NONE) {
                            triggered = true
                            vibrate(config.hapticFeedback, HapticStrength.STRONG)
                            dispatchAction(context, config.longSwipeAction)
                        }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    activeHandle = null
                    cancelHoldTimer()
                    if (config.triggerMode == EdgeTriggerMode.PIE_WHEEL) {
                        val distance = hypot(event.rawX - downX, event.rawY - downY)
                        if (tapCandidate && submenuState.mode == WheelSubmenuMode.LEVEL_1 && (isCorner || !wheelShown) && distance < tapSlop) {
                            dismissWheel()
                            vibrate(config.hapticFeedback, HapticStrength.LIGHT)
                            dispatchAction(context, config.shortSwipeAction)
                        } else if (wheelShown) {
                            val wheel = activeWheelView
                            if (wheel != null) {
                                if (submenuState.mode == WheelSubmenuMode.LEVEL_2 && wheel.isSubmenuActive) {
                                    wheel.updateSubmenuPointer(event.rawX, event.rawY, submenuArmDistancePx)
                                } else {
                                    // Never expand into Level 2 on UP; finalize Level 1 directly.
                                    wheel.updatePointer(event.rawX, event.rawY, distance)
                                }
                            }
                            val result = dismissWheel()
                            when {
                                result == null -> Unit
                                result.wasSubmenu -> {
                                    // Level 2 disables center quick search; only valid child slots execute.
                                    if (result.zone == PieWheelOverlayView.PiePointerZone.SLOT) {
                                        result.slot?.let { childSlot ->
                                            vibrate(config.hapticFeedback, HapticStrength.STRONG)
                                            dispatchWheelSlot(context, childSlot)
                                        }
                                    }
                                }
                                result.zone == PieWheelOverlayView.PiePointerZone.SLOT -> {
                                    result.slot?.let { slot ->
                                        vibrate(config.hapticFeedback, HapticStrength.STRONG)
                                        dispatchWheelSlot(context, slot)
                                    }
                                }
                                result.zone == PieWheelOverlayView.PiePointerZone.CENTER_QUICK_SEARCH -> {
                                    vibrate(config.hapticFeedback, HapticStrength.STRONG)
                                    dispatchWheelSlot(context, config.effectiveWheelCenterSlot)
                                }
                                else -> Unit
                            }
                        } else {
                            submenuState.reset()
                        }
                    } else if (!triggered) {
                        val dx = event.rawX - downX
                        val dy = event.rawY - downY
                        val inwardDx = if (isLeft) dx else -dx
                        val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()

                        if (isCorner) {
                            val isCornerSwipe = inwardDx >= 14f * density && -dy >= 12f * density && inwardDx >= -dy * 0.45f
                            if ((isCornerSwipe || (config.allowTapTrigger && dist < tapSlop)) && config.cornerAction != EdgeTriggerAction.NONE) {
                                vibrate(config.hapticFeedback, HapticStrength.LIGHT)
                                dispatchAction(context, config.cornerAction)
                            }
                        } else {
                            when {
                                dy < -verticalThreshold && abs(dy) > abs(dx) * 1.1f && config.swipeUpAction != EdgeTriggerAction.NONE -> {
                                    vibrate(config.hapticFeedback, HapticStrength.LIGHT)
                                    dispatchAction(context, config.swipeUpAction)
                                }
                                dy > verticalThreshold && abs(dy) > abs(dx) * 1.1f && config.swipeDownAction != EdgeTriggerAction.NONE -> {
                                    vibrate(config.hapticFeedback, HapticStrength.LIGHT)
                                    dispatchAction(context, config.swipeDownAction)
                                }
                                inwardDx > shortThreshold && config.shortSwipeAction != EdgeTriggerAction.NONE -> {
                                    vibrate(config.hapticFeedback, HapticStrength.LIGHT)
                                    dispatchAction(context, config.shortSwipeAction)
                                }
                                config.allowTapTrigger && dist < tapSlop && config.shortSwipeAction != EdgeTriggerAction.NONE -> {
                                    vibrate(config.hapticFeedback, HapticStrength.LIGHT)
                                    dispatchAction(context, config.shortSwipeAction)
                                }
                            }
                        }
                    }
                    wheelShown = false
                    true
                }
                MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_POINTER_DOWN -> {
                    activeHandle = null
                    dismissWheel()
                    wheelShown = false
                    true
                }
                else -> false
            }
        }
    }

    private fun getScreenSize(): Pair<Int, Int> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.currentWindowMetrics.bounds
            bounds.width() to bounds.height()
        } else {
            @Suppress("DEPRECATION")
            val dm = DisplayMetrics().also { windowManager.defaultDisplay.getMetrics(it) }
            dm.widthPixels to dm.heightPixels
        }
    }

    private fun vibrate(enabled: Boolean, strength: HapticStrength) {
        if (!enabled) return
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val effect = when (strength) {
                    HapticStrength.LIGHT -> VibrationEffect.EFFECT_TICK
                    HapticStrength.MEDIUM -> VibrationEffect.EFFECT_CLICK
                    HapticStrength.STRONG -> VibrationEffect.EFFECT_HEAVY_CLICK
                }
                vibrator.vibrate(VibrationEffect.createPredefined(effect))
            } else {
                val durationMs = when (strength) {
                    HapticStrength.LIGHT -> 12L
                    HapticStrength.MEDIUM -> 16L
                    HapticStrength.STRONG -> 24L
                }
                vibrator.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        }
    }

    companion object {
        private fun resolveEngineTemplate(slot: WheelSlotItem, engines: List<SearchEngine>): String? {
            val uri = slot.uri.trim()
            if (slot.type == WheelSlotType.ENGINE) {
                return uri.takeIf { it.isNotEmpty() }
            }
            if (uri.contains("{query}") || uri.contains("%s")) {
                return uri
            }
            val matched = engines.firstOrNull { eng ->
                val stripped = eng.urlTemplate.replace("%s", "").replace("{query}", "").trim()
                stripped.isNotEmpty() && stripped.equals(uri, ignoreCase = true)
            }
            if (matched != null) {
                return matched.urlTemplate.trim()
            }
            if ((uri.startsWith("http://", ignoreCase = true) || uri.startsWith("https://", ignoreCase = true)) && uri.endsWith("=")) {
                return "${uri}{query}"
            }
            return null
        }

        private suspend fun resolveForegroundPackage(context: Context): String? {
            val repo = SearchEvoApp.instance.searchRepository
            val launchers = repo.homeLauncherPackages()
            val a11yPkg = EvoAccessibilityService.instance?.getForegroundPackageName()
                ?.takeIf { it != context.packageName && it !in launchers }
            return a11yPkg ?: repo.detectForegroundPackageWithRoot()
        }

        private fun postToast(context: Context, message: CharSequence, duration: Int = Toast.LENGTH_SHORT) {
            Handler(Looper.getMainLooper()).post {
                Toast.makeText(context.applicationContext, message, duration).show()
            }
        }

        fun dispatchWheelSlot(context: Context, slot: WheelSlotItem) {
            when (slot.type) {
                WheelSlotType.BUILTIN -> dispatchAction(context, slot.action)
                WheelSlotType.APP -> {
                    if (slot.packageName.isNotBlank()) {
                        SearchEvoApp.instance.appScope.launch {
                            SearchEvoApp.instance.searchRepository.launchApp(slot.packageName)
                        }
                    }
                }
                WheelSlotType.ENGINE, WheelSlotType.SHORTCUT -> {
                    SearchEvoApp.instance.appScope.launch(Dispatchers.IO) {
                        val settings = runCatching {
                            SearchEvoApp.instance.settingsStore.settingsFlow.first()
                        }.getOrNull()
                        if (slot.isShellShortcut) {
                            val result = SearchEvoApp.instance.searchRepository.launchShortcut(
                                AppShortcutItem(
                                    id = slot.id,
                                    name = slot.label,
                                    type = ShortcutType.SHELL,
                                    shellCommand = slot.shellCommand,
                                    customIconPath = slot.customIconPath,
                                ),
                            )
                            handleWheelShortcutResult(context, slot.label, isShell = true, result = result)
                            return@launch
                        }
                        if (slot.type == WheelSlotType.SHORTCUT && slot.publishedShortcutId.isNotEmpty()) {
                            settings?.shortcuts?.firstOrNull {
                                it.id == slot.publishedShortcutId && it.packageName == slot.packageName &&
                                    it.isPublishedDynamicShortcut
                            }?.let {
                                val result = SearchEvoApp.instance.searchRepository.launchShortcut(it)
                                handleWheelShortcutResult(context, slot.label, isShell = false, result = result)
                            }
                            return@launch
                        }
                        val engineTemplate = resolveEngineTemplate(slot, settings?.engines.orEmpty())
                        if (engineTemplate != null) {
                            val clip = SearchEvoApp.instance.searchRepository.readClipboardText().trim()
                            if (clip.isNotEmpty()) {
                                SearchEvoApp.instance.searchRepository.searchWithEngine(
                                    SearchEngine(
                                        id = slot.id,
                                        name = slot.label,
                                        urlTemplate = engineTemplate,
                                    ),
                                    clip,
                                )
                            } else {
                                // Android 10-17 background clipboard restriction or empty clipboard:
                                // use OverlaySearchActivity as a transparent focus trampoline without screenshot.
                                val intent = Intent(context, OverlaySearchActivity::class.java).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                                    putExtra(OverlaySearchActivity.EXTRA_CLIPBOARD_SEARCH_TEMPLATE, engineTemplate)
                                    putExtra(OverlaySearchActivity.EXTRA_CLIPBOARD_SEARCH_NAME, slot.label)
                                }
                                runCatching { context.startActivity(intent) }
                            }
                        } else if (slot.uri.isNotBlank()) {
                            val result = SearchEvoApp.instance.searchRepository.launchShortcut(
                                AppShortcutItem(
                                    id = slot.id,
                                    name = slot.label,
                                    packageName = slot.packageName,
                                    uri = slot.uri,
                                    customIconPath = slot.customIconPath,
                                ),
                            )
                            handleWheelShortcutResult(context, slot.label, isShell = false, result = result)
                        } else if (slot.packageName.isNotBlank()) {
                            SearchEvoApp.instance.searchRepository.launchApp(slot.packageName)
                        }
                    }
                }
            }
        }

        private suspend fun handleWheelShortcutResult(
            context: Context,
            label: String,
            isShell: Boolean,
            result: ShortcutLaunchResult,
        ) {
            if (result is ShortcutLaunchResult.Launched && result.unfrozenPackage != null) {
                SearchEvoApp.instance.searchRepository.refreshSinglePackage(result.unfrozenPackage)
            }
            val feedback = result.resolveFeedback(label = label, isShell = isShell) ?: return
            val duration = if (feedback.isLong) Toast.LENGTH_LONG else Toast.LENGTH_SHORT
            postToast(context, feedback.message, duration)
        }

        fun dispatchAction(context: Context, action: EdgeTriggerAction) {
            when (action) {
                EdgeTriggerAction.NONE -> Unit
                EdgeTriggerAction.OVERLAY_SEARCH -> ActionRouter.openOverlaySearch(context, delayMs = 24L)
                EdgeTriggerAction.SCREEN_OCR -> {
                    SearchEvoApp.instance.appScope.launch {
                        val engine = runCatching {
                            SearchEvoApp.instance.settingsStore.settingsFlow.first().ocrConfig.engine
                        }.getOrDefault(OcrEngineOption.PADDLE_OFFLINE)
                        ActionRouter.openScreenOcr(context, engine)
                    }
                }
                EdgeTriggerAction.SCREEN_CONTENT -> ActionRouter.openScreenContent(context)
                EdgeTriggerAction.QR_SCAN -> {
                    SearchEvoApp.instance.appScope.launch {
                        val preferXiaomi = runCatching {
                            SearchEvoApp.instance.settingsStore.settingsFlow.first().preferXiaomiScanner
                        }.getOrDefault(true)
                        SearchEvoApp.instance.searchRepository.launchScanner(preferXiaomi)
                    }
                }
                EdgeTriggerAction.CLIPBOARD_TRANSLATE -> {
                    val clip = SearchEvoApp.instance.searchRepository.readClipboardText()
                    ActionRouter.openTranslate(context, clip)
                }
                EdgeTriggerAction.MAIN_APP -> {
                    val intent = Intent(context, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    }
                    runCatching { context.startActivity(intent) }
                }
                EdgeTriggerAction.GLOBAL_HOME -> {
                    EvoAccessibilityService.instance?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
                }
                EdgeTriggerAction.GLOBAL_RECENTS -> {
                    EvoAccessibilityService.instance?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS)
                }
                EdgeTriggerAction.FREEFORM_FOREGROUND -> {
                    SearchEvoApp.instance.appScope.launch {
                        val pkg = resolveForegroundPackage(context)
                        if (pkg.isNullOrBlank()) {
                            postToast(context, "未检测到可小窗的前台应用")
                            return@launch
                        }
                        if (!ForegroundFreeformActivity.open(context, pkg)) {
                            postToast(context, context.getString(R.string.foreground_freeform_failed))
                        }
                    }
                }
                EdgeTriggerAction.FREEZE_FOREGROUND -> {
                    SearchEvoApp.instance.appScope.launch {
                        val pkg = resolveForegroundPackage(context)
                        if (pkg.isNullOrBlank()) {
                            postToast(context, "未找到可冻结的前台应用")
                        } else {
                            val confirmation = Intent(context, ConfirmFreezeActivity::class.java).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                putExtra(ConfirmFreezeActivity.EXTRA_PACKAGE, pkg)
                            }
                            runCatching { context.startActivity(confirmation) }
                        }
                    }
                }
            }
        }
    }
}
