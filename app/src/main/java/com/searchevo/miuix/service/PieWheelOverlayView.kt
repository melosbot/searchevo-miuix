package com.searchevo.miuix.service

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.RenderEffect
import android.graphics.RenderNode
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.SystemClock
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.view.Choreographer
import android.view.View
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.toArgb
import com.searchevo.miuix.SearchEvoApp
import com.searchevo.miuix.data.DefaultPresets
import com.searchevo.miuix.data.EdgeTriggerAction
import com.searchevo.miuix.data.FloatingGlassStyle
import com.searchevo.miuix.data.IconStorage
import com.searchevo.miuix.data.ItemDisplayMode
import com.searchevo.miuix.data.ThemeModeOption
import com.searchevo.miuix.data.WheelSlotItem
import com.searchevo.miuix.data.WheelSlotType
import com.searchevo.miuix.data.hasSubmenu
import com.searchevo.miuix.data.isShellShortcut
import com.searchevo.miuix.ui.components.BuiltinActionIcons
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.material.GlassEdgeStrokes
import top.yukonga.miuix.kmp.material.GlassMaterials
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

internal object WheelIconLoader {
    fun loadSlotIcon(context: Context, slot: WheelSlotItem, iconSizePx: Int): Bitmap? = try {
        when {
            slot.customIconPath.isNotBlank() -> IconStorage.loadBitmap(slot.customIconPath)
                ?.let(::roundBitmapToIconCorners)
            slot.type == WheelSlotType.BUILTIN -> BuiltinActionIcons.loadBitmap(
                context = context,
                action = slot.action,
                sizePx = iconSizePx,
            )
            slot.isShellShortcut -> BuiltinActionIcons.loadShellShortcutBitmap(
                context = context,
                sizePx = iconSizePx,
            )
            slot.packageName.isNotBlank() -> SearchEvoApp.instance.searchRepository.getAppIconBitmap(slot.packageName)
            else -> null
        }
    } catch (_: Throwable) {
        null // Missing drawable or uninitialized test environment should leave the label usable.
    }

    /** Anti-aliased 0.24x rounded-corner mask matching BuiltinActionIcons & AppIconView. */
    fun roundBitmapToIconCorners(src: Bitmap): Bitmap {
        val w = src.width.coerceAtLeast(1)
        val h = src.height.coerceAtLeast(1)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            shader = BitmapShader(src, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        val radius = minOf(w, h) * 0.24f
        c.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), radius, radius, paint)
        return out
    }
}

/**
 * Lightweight 1D damped harmonic oscillator for 120Hz VSync UI motion (zero allocations).
 */
internal class Spring1D(
    dampingRatio: Float,
    responseSec: Float,
    initialValue: Float = 0f,
    private val epsilon: Float = 0.0015f,
    private val velocityEpsilon: Float = 0.008f,
) {
    private val omega = (2.0 * PI / responseSec.coerceAtLeast(0.05f)).toFloat()
    private val stiffness = omega * omega
    private val damping = 2f * dampingRatio.coerceAtLeast(0.1f) * omega

    var value: Float = initialValue
        private set
    var target: Float = initialValue
        set(newTarget) {
            field = newTarget
        }
    var velocity: Float = 0f
        private set

    val isActive: Boolean
        get() = abs(value - target) >= epsilon || abs(velocity) >= velocityEpsilon

    fun snapTo(v: Float) {
        value = v
        target = v
        velocity = 0f
    }

    fun step(dtSec: Float): Boolean {
        if (!isActive) {
            value = target
            velocity = 0f
            return false
        }
        val subDt = dtSec * 0.5f
        repeat(2) {
            val accel = -stiffness * (value - target) - damping * velocity
            velocity += accel * subDt
            value += velocity * subDt
        }
        if (!isActive) {
            value = target
            velocity = 0f
            return false
        }
        return true
    }
}

/**
 * Side and corner gesture wheels share the same drawing and submenu logic. Targets are computed
 * once per configuration; drawing and hit testing use the same positions and fitted diameters.
 * All per-frame shaders and paints are pre-allocated and transformed via a reusable Matrix.
 */
class PieWheelOverlayView(
    context: Context,
    private val slots: List<WheelSlotItem>,
    private val anchorX: Float,
    private val anchorY: Float,
    isLeft: Boolean,
    private val cornerBounds: Rect? = null,
    outerRadiusDp: Int = 156,
    centerZoneDp: Int = 78,
    orbSizeDp: Int = 54,
    private val displayMode: ItemDisplayMode = ItemDisplayMode.ICON_AND_TEXT,
    private val transparentOrbs: Boolean = false,
    private val hideCenterHub: Boolean = true,
    private val centerSlot: WheelSlotItem = DefaultPresets.defaultWheelCenterSlot,
    glassStyle: FloatingGlassStyle = FloatingGlassStyle(),
    private val screenBounds: Rect? = null,
    initialIcons: List<Bitmap?>? = null,
    initialSubmenuIcons: Map<Int, List<Bitmap?>>? = null,
    private val clock: () -> Long = SystemClock::uptimeMillis,
) : View(context) {

    private val density = resources.displayMetrics.density
    private val systemNight = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    private val isDark = when (glassStyle.themeMode) {
        ThemeModeOption.LIGHT -> false
        ThemeModeOption.DARK -> true
        ThemeModeOption.SYSTEM, ThemeModeOption.MONET_SYSTEM -> systemNight
    }
    // The wheel is a WindowManager View, not a Compose surface. Use the floating bar's
    // material radius for system blur and its edge colours for the Canvas outline.
    private val glassEnabled = glassStyle.enableGlassBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    internal val windowBlurRadiusPx = if (glassEnabled) {
        (GlassMaterials.puredThinGlass(isDark).blurRadius.value * density).roundToInt()
    } else 0
    private val edgeStroke = GlassEdgeStrokes.forTheme(isDark)
    private val rimColors = intArrayOf(
        edgeStroke.primary.color.toArgb(), edgeStroke.color.toArgb(), edgeStroke.secondary.color.toArgb(),
    )
    private val accentColor: Int = if (
        glassStyle.themeMode == ThemeModeOption.MONET_SYSTEM &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    ) {
        runCatching { context.getColor(android.R.color.system_accent1_500) }
            .getOrElse { if (isDark) 0xFF277AF7.toInt() else 0xFF3482FF.toInt() }
    } else {
        if (isDark) 0xFF277AF7.toInt() else 0xFF3482FF.toInt()
    }
    private val accentRed = Color.red(accentColor)
    private val accentGreen = Color.green(accentColor)
    private val accentBlue = Color.blue(accentColor)
    private val isDefaultCenterQuickSearch =
        centerSlot.type == WheelSlotType.BUILTIN && centerSlot.action == EdgeTriggerAction.OVERLAY_SEARCH
    private val centerBannerText = if (isDefaultCenterQuickSearch) {
        "松手呼出快搜 · 滑出扇形取消"
    } else {
        "松手触发 ${centerSlot.label.trim().ifEmpty { "快搜" }} · 滑出扇形取消"
    }
    private val centerHubLabel = if (isDefaultCenterQuickSearch) {
        "快搜"
    } else {
        val clean = centerSlot.label.trim().ifEmpty { "快搜" }
        if (clean.length <= 3) clean else "${clean.take(2)}…"
    }

    enum class PiePointerZone {
        CENTER_QUICK_SEARCH,
        SLOT,
        CANCEL_OUT_OF_RANGE,
    }

    internal data class OrbLayout(
        val index: Int,
        val ring: Int,
        val cx: Float,
        val cy: Float,
        val angleDeg: Float,
        val radius: Float,
    )

    internal data class PointerEvalResult(
        val zone: PiePointerZone,
        val index: Int,
    )

    private val innerZoneRadius = centerZoneDp.coerceIn(48, 116) * density
    private val desiredRadius = outerRadiusDp.coerceIn(110, 240) * density
    private val requestedDiameter = orbSizeDp.coerceIn(42, 68) * density
    private val resolvedScreenBounds: Rect = cornerBounds
        ?: screenBounds
        ?: Rect(0, 0, resources.displayMetrics.widthPixels, resources.displayMetrics.heightPixels)
    private val cornerLayout = cornerBounds?.let {
        CornerWheelLayout(it.width(), it.height(), slots.size, density, desiredRadius, requestedDiameter)
    }
    private val isCorner = cornerLayout != null
    private val sideLayout = if (isCorner) null else SideWheelLayout(
        resolvedScreenBounds.width(), resolvedScreenBounds.height(), anchorX, anchorY, isLeft,
        slots.size, density, desiredRadius, innerZoneRadius, requestedDiameter,
    )
    private var cornerIsLeft: Boolean = isLeft
    private var orbLayouts = cornerLayout?.left ?: checkNotNull(sideLayout).orbs
    private val orbDiameter = orbLayouts.fittedDiameter(requestedDiameter)
    private val orbRadius = orbDiameter / 2f
    private val orbSelectedRadius = orbRadius * 1.18f
    private val centerOrbRadius = 28f * density
    private val iconBaseSize = orbDiameter * (if (transparentOrbs) 0.78f else 0.56f)
    private val iconLoadSizePx = (iconBaseSize * 1.4f).toInt().coerceIn(96, 256)
    private val outerActiveRadius = (sideLayout?.secondaryRadius ?: sideLayout?.primaryRadius ?: desiredRadius) +
        orbSelectedRadius + 28f * density
    private var hubX = anchorX
    private var hubY = anchorY

    var selectedIndex: Int = -1
        private set

    var pointerZone: PiePointerZone = PiePointerZone.CENTER_QUICK_SEARCH
        private set

    var activeParentIndex: Int = -1
        private set

    val isSubmenuActive: Boolean
        get() = activeParentIndex >= 0

    var submenuSelectedIndex: Int = -1
        private set

    internal var activeSubmenuLayout: SubmenuLayoutResult? = null
        private set

    private var submenuEntryCx: Float = 0f
    private var submenuEntryCy: Float = 0f
    private var submenuOriginX: Float = 0f
    private var submenuOriginY: Float = 0f

    // 120Hz VSync springs (driven by a single self-stopping Choreographer callback)
    private val popInnerSpring = Spring1D(
        dampingRatio = 0.86f,
        responseSec = 0.25f,
        initialValue = if (isCorner) 1f else 0.42f,
    ).apply { target = 1f }
    private val popOuterSpring = Spring1D(
        dampingRatio = 0.86f,
        responseSec = 0.25f,
        initialValue = if (isCorner) 1f else 0.42f,
    ).apply { target = 1f }
    private var popOuterDelayRemainingSec: Float = if (isCorner) 0f else 0.014f

    private val orbSelectSprings = Array(slots.size) { Spring1D(0.88f, 0.17f, 0f) }
    private var submenuSelectSprings: Array<Spring1D> = emptyArray()
    private val submenuExpandSpring = Spring1D(0.88f, 0.24f, 0f)
    private val cancelDimSpring = Spring1D(1.0f, 0.18f, 1f)
    private val centerSafeSpring = Spring1D(0.92f, 0.18f, if (isCorner) 0f else 1f)
    private val centerHubSelectSpring = Spring1D(0.88f, 0.17f, if (isCorner) 0f else 1f)
    private val bannerWidthSpring = Spring1D(0.92f, 0.20f, 0f, epsilon = 0.5f, velocityEpsilon = 2f)
    private var bannerWidthInitialized: Boolean = false

    private var holdSlotIndex: Int = -1
    private var holdProgress: Float = 0f
    private var holdVisible: Boolean = false
    private var holdStartMs: Long = -1L
    private var holdDurationMs: Int = 0
    private var lastHoldClockMs: Long = -1L
    private val holdArcRect = RectF()
    private val holdWakeRunnable = Runnable {
        if (isAttachedToWindow && holdVisible && holdSlotIndex >= 0 && holdProgress < 1f) {
            ensureAnimating()
        }
    }

    private var frameLoopActive: Boolean = false
    private var lastFrameNanos: Long = 0L

    private val screenLoc = IntArray(2)
    private var cachedOffsetX: Float = 0f
    private var cachedOffsetY: Float = 0f
    private val iconDstRect = RectF()
    private val pillRect = RectF()
    private val shadowRect = RectF()
    private val shaderMatrix = Matrix()
    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    private var iconJob: Job? = null
    private var iconBitmaps: List<Bitmap?> = initialIcons ?: emptyList()
    private var submenuIconBitmaps: Map<Int, List<Bitmap?>> = initialSubmenuIcons ?: emptyMap()
    private val hasPrewarmedIcons: Boolean = initialIcons != null
    private val hasPrewarmedSubmenuIcons: Boolean = initialSubmenuIcons != null

    private val desatColorFilter = ColorMatrixColorFilter(
        ColorMatrix().apply { setSaturation(0.22f) },
    )
    private val blurLayerHelper: BlurredLayerHelper? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) BlurredLayerHelper(7f * density) else null
    private var l1BlurNodeDirty: Boolean = true

    // Pre-allocated unit shaders transformed per orb/capsule via shaderMatrix (0 allocations in onDraw)
    private val normalTopColor: Int
    private val normalBotColor: Int
    private val accentTopColor: Int
    private val accentBotColor: Int
    private val normalFillShader: LinearGradient
    private val accentFillShader: LinearGradient
    private val rimShader: LinearGradient
    private val orbShadowShader: RadialGradient
    private val orbBloomShader: RadialGradient

    private val scrimAlphaMax = if (glassEnabled) {
        if (isDark) 24 else 12
    } else {
        if (isDark) 34 else 18
    }
    private val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isDark) Color.argb(scrimAlphaMax, 0, 0, 0) else Color.argb(scrimAlphaMax, 16, 24, 40)
        style = Paint.Style.FILL
    }

    private val orbShadowBaseAlpha = if (isDark) 44 else 24
    private val orbShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val capsuleShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isDark) Color.rgb(0, 0, 0) else Color.rgb(20, 32, 56)
        style = Paint.Style.FILL
    }

    private val orbBloomPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val glassFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val rimStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = edgeStroke.width.value * density
    }

    private val safeZoneRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.25f * density
        color = if (isDark) Color.argb(95, 255, 255, 255) else Color.argb(120, 255, 255, 255)
    }

    private val safeZoneFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = if (isDark) Color.argb(24, 255, 255, 255) else Color.argb(38, 255, 255, 255)
    }

    private val submenuDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = accentColor
    }

    private val submenuDotStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 0.9f * density
        color = if (isDark) Color.argb(190, 255, 255, 255) else Color.argb(215, 255, 255, 255)
    }

    private val holdTrackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f * density
        color = Color.argb(42, 255, 255, 255)
    }

    private val holdProgressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f * density
        strokeCap = Paint.Cap.ROUND
        color = accentColor
    }

    private val entryAnchorRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.0f * density
        color = Color.argb(215, accentRed, accentGreen, accentBlue)
    }

    private val orbTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 11.5f * density
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private val orbSubLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 10.5f * density
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        color = Color.WHITE
        setShadowLayer(2.0f * density, 0f, 0.8f * density, Color.argb(105, 0, 0, 0))
    }

    private val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isDark) Color.WHITE else 0xFF161920.toInt()
        textSize = 14f * density
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private val orbSubTextPaint = TextPaint(orbSubLabelPaint)
    private val orbInnerTextPaint = TextPaint(orbTextPaint)
    private val pillStaticTextPaint = TextPaint(pillTextPaint).apply {
        textAlign = Paint.Align.LEFT
    }
    private val orbSubLabels: List<String> = slots.map { slot ->
        TextUtils.ellipsize(slot.label, orbSubTextPaint, orbDiameter * 1.9f, TextUtils.TruncateAt.END).toString()
    }
    private val orbInnerLines: List<Pair<String, String?>> = slots.map { slot ->
        formatInnerOrbLines(slot.label, orbInnerTextPaint, orbDiameter * 0.82f)
    }
    private val submenuSubLabels: Map<Int, List<String>> = buildMap {
        slots.forEachIndexed { idx, slot ->
            if (slot.hasSubmenu) {
                put(
                    idx,
                    slot.children.map { child ->
                        TextUtils.ellipsize(child.label, orbSubTextPaint, orbDiameter * 1.8f, TextUtils.TruncateAt.END).toString()
                    },
                )
            }
        }
    }
    private val submenuInnerLines: Map<Int, List<Pair<String, String?>>> = buildMap {
        slots.forEachIndexed { idx, slot ->
            if (slot.hasSubmenu) {
                put(
                    idx,
                    slot.children.map { child ->
                        formatInnerOrbLines(child.label, orbInnerTextPaint, orbDiameter * 0.80f)
                    },
                )
            }
        }
    }
    private var cachedBannerText: String = ""
    private var cachedBannerWidth: Int = -1
    private var cachedBannerLayout: StaticLayout? = null

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            frameLoopActive = false
            if (!isAttachedToWindow) return
            val prevNanos = lastFrameNanos
            val dtSec = if (prevNanos == 0L) {
                1f / 120f
            } else {
                ((frameTimeNanos - prevNanos) * 1e-9f).coerceIn(1f / 240f, 1f / 30f)
            }
            lastFrameNanos = frameTimeNanos

            var anyActive = false
            if (!isCorner) {
                if (popInnerSpring.step(dtSec)) anyActive = true
                if (popOuterDelayRemainingSec > 0f) {
                    popOuterDelayRemainingSec = (popOuterDelayRemainingSec - dtSec).coerceAtLeast(0f)
                    anyActive = true
                } else if (popOuterSpring.step(dtSec)) {
                    anyActive = true
                }
            }
            for (i in orbSelectSprings.indices) {
                if (orbSelectSprings[i].step(dtSec)) anyActive = true
            }
            for (i in submenuSelectSprings.indices) {
                if (submenuSelectSprings[i].step(dtSec)) anyActive = true
            }
            if (isSubmenuActive && submenuExpandSpring.step(dtSec)) anyActive = true
            if (cancelDimSpring.step(dtSec)) anyActive = true
            if (centerSafeSpring.step(dtSec)) anyActive = true
            if (centerHubSelectSpring.step(dtSec)) anyActive = true
            if (bannerWidthInitialized && bannerWidthSpring.step(dtSec)) anyActive = true

            var holdNeedsDelayedWake = false
            if (holdVisible && holdSlotIndex >= 0 && holdDurationMs > 0 && holdStartMs >= 0L) {
                val nowMs = clock()
                val elapsed = (nowMs - holdStartMs).coerceAtLeast(0L)
                holdProgress = (elapsed.toFloat() / holdDurationMs.toFloat()).coerceIn(0f, 1f)
                if (holdProgress < 1f) {
                    if (lastHoldClockMs < 0L || nowMs > lastHoldClockMs) {
                        lastHoldClockMs = nowMs
                        anyActive = true
                    } else {
                        // Injected/paused clock did not advance across frames; yield on the View Handler
                        // instead of re-entering a 0ms synthetic Choreographer loop.
                        holdNeedsDelayedWake = true
                    }
                }
            }

            invalidate()
            if (anyActive) {
                scheduleNextFrame()
            } else {
                lastFrameNanos = 0L
                if (holdNeedsDelayedWake) {
                    removeCallbacks(holdWakeRunnable)
                    postDelayed(holdWakeRunnable, 16L)
                }
            }
        }
    }

    init {
        accentTopColor = Color.argb(if (glassEnabled) 232 else 255, accentRed, accentGreen, accentBlue)
        val botR = (accentRed * 0.72f).toInt().coerceIn(0, 255)
        val botG = (accentGreen * 0.76f).toInt().coerceIn(0, 255)
        val botB = (accentBlue * 0.94f).toInt().coerceIn(0, 255)
        accentBotColor = Color.argb(if (glassEnabled) 210 else 255, botR, botG, botB)

        if (!glassEnabled) {
            if (isDark) {
                normalTopColor = Color.argb(255, 38, 40, 46)
                normalBotColor = Color.argb(255, 32, 34, 38)
            } else {
                normalTopColor = Color.argb(255, 255, 255, 255)
                normalBotColor = Color.argb(255, 245, 246, 250)
            }
        } else if (isDark) {
            normalTopColor = Color.argb(172, 48, 54, 66)
            normalBotColor = Color.argb(132, 26, 30, 38)
        } else {
            normalTopColor = Color.argb(218, 255, 255, 255)
            normalBotColor = Color.argb(170, 238, 244, 252)
        }

        normalFillShader = LinearGradient(-1f, -1f, 1f, 1f, normalTopColor, normalBotColor, Shader.TileMode.CLAMP)
        accentFillShader = LinearGradient(-1f, -1f, 1f, 1f, accentTopColor, accentBotColor, Shader.TileMode.CLAMP)
        rimShader = LinearGradient(-1f, -1f, 1f, 1f, rimColors, null, Shader.TileMode.CLAMP)

        val shadowRgb = if (isDark) Color.rgb(0, 0, 0) else Color.rgb(20, 32, 56)
        orbShadowShader = RadialGradient(
            0f,
            0f,
            1f,
            intArrayOf(
                Color.argb(orbShadowBaseAlpha, Color.red(shadowRgb), Color.green(shadowRgb), Color.blue(shadowRgb)),
                Color.argb((orbShadowBaseAlpha * 0.45f).toInt(), Color.red(shadowRgb), Color.green(shadowRgb), Color.blue(shadowRgb)),
                Color.TRANSPARENT,
            ),
            floatArrayOf(0.70f, 0.87f, 1f),
            Shader.TileMode.CLAMP,
        )
        orbShadowPaint.shader = orbShadowShader

        orbBloomShader = RadialGradient(
            0f,
            0f,
            1f,
            intArrayOf(
                Color.argb(104, accentRed, accentGreen, accentBlue),
                Color.argb(46, accentRed, accentGreen, accentBlue),
                Color.TRANSPARENT,
            ),
            floatArrayOf(0.58f, 0.82f, 1f),
            Shader.TileMode.CLAMP,
        )
        orbBloomPaint.shader = orbBloomShader

        if (isCorner) {
            visibility = GONE
            alpha = 0f
        }
    }

    private fun refreshScreenOffset() {
        getLocationOnScreen(screenLoc)
        cachedOffsetX = -screenLoc[0].toFloat()
        cachedOffsetY = -screenLoc[1].toFloat()
    }

    private fun scheduleNextFrame() {
        if (!isAttachedToWindow || frameLoopActive) return
        frameLoopActive = true
        Choreographer.getInstance().postFrameCallback(frameCallback)
    }

    private fun ensureAnimating() {
        if (!isAttachedToWindow) return
        if (!frameLoopActive) {
            lastFrameNanos = 0L
            scheduleNextFrame()
        }
    }

    private fun stopFrameLoop() {
        removeCallbacks(holdWakeRunnable)
        if (frameLoopActive) {
            Choreographer.getInstance().removeFrameCallback(frameCallback)
            frameLoopActive = false
        }
        lastFrameNanos = 0L
        lastHoldClockMs = -1L
    }

    internal fun updateIcons(
        level1: List<Bitmap?>,
        submenu: Map<Int, List<Bitmap?>>? = null,
    ) {
        if (level1.size == slots.size) {
            iconBitmaps = level1
            l1BlurNodeDirty = true
        }
        if (submenu != null) {
            submenuIconBitmaps = submenu
        }
        invalidate()
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        refreshScreenOffset()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        refreshScreenOffset()
        if (!isCorner) {
            ensureAnimating()
        }
        val needL1 = !hasPrewarmedIcons && displayMode != ItemDisplayMode.TEXT_ONLY
        val needL2 = !hasPrewarmedSubmenuIcons && displayMode != ItemDisplayMode.TEXT_ONLY && slots.any { it.hasSubmenu }
        if (needL1 || needL2) {
            iconJob = CoroutineScope(Dispatchers.Main.immediate).launch {
                if (needL1) {
                    iconBitmaps = withContext(Dispatchers.IO) {
                        slots.map { WheelIconLoader.loadSlotIcon(context, it, iconLoadSizePx) }
                    }
                    l1BlurNodeDirty = true
                    invalidate()
                }
                if (needL2) {
                    submenuIconBitmaps = withContext(Dispatchers.IO) {
                        buildMap {
                            slots.forEachIndexed { idx, slot ->
                                if (slot.hasSubmenu) {
                                    put(idx, slot.children.map { WheelIconLoader.loadSlotIcon(context, it, iconLoadSizePx) })
                                }
                            }
                        }
                    }
                    invalidate()
                }
            }
        }
    }

    override fun onDetachedFromWindow() {
        iconJob?.cancel()
        stopFrameLoop()
        super.onDetachedFromWindow()
    }

    fun resetGesture() {
        stopFrameLoop()
        activeParentIndex = -1
        activeSubmenuLayout = null
        submenuSelectedIndex = -1
        submenuSelectSprings = emptyArray()
        submenuExpandSpring.snapTo(0f)
        for (i in orbSelectSprings.indices) {
            orbSelectSprings[i].snapTo(0f)
        }
        cancelDimSpring.snapTo(1f)
        centerSafeSpring.snapTo(0f)
        centerHubSelectSpring.snapTo(0f)
        bannerWidthInitialized = false
        holdSlotIndex = -1
        holdProgress = 0f
        holdVisible = false
        holdStartMs = -1L
        holdDurationMs = 0
        lastHoldClockMs = -1L
        removeCallbacks(holdWakeRunnable)
        selectedIndex = -1
        pointerZone = PiePointerZone.CANCEL_OUT_OF_RANGE
        l1BlurNodeDirty = true
    }

    fun beginCorner(left: Boolean) {
        val layout = checkNotNull(cornerLayout)
        val bounds = checkNotNull(cornerBounds)
        resetGesture()
        cornerIsLeft = left
        orbLayouts = if (left) layout.left else layout.right
        hubX = if (left) 75f * density else bounds.width() - 75f * density
        hubY = bounds.height() - 75f * density
        pointerZone = PiePointerZone.CANCEL_OUT_OF_RANGE
        selectedIndex = -1
        visibility = VISIBLE
        refreshScreenOffset()
        invalidate()
    }

    fun setHoldIndicator(
        slotIndex: Int,
        progress: Float,
        visible: Boolean,
        startMs: Long = -1L,
        durationMs: Int = 0,
    ) {
        val clamped = progress.coerceIn(0f, 1f)
        if (holdSlotIndex == slotIndex && holdProgress == clamped && holdVisible == visible &&
            holdStartMs == startMs && holdDurationMs == durationMs
        ) {
            return
        }
        holdSlotIndex = slotIndex
        holdProgress = clamped
        holdVisible = visible
        holdStartMs = startMs
        holdDurationMs = durationMs
        lastHoldClockMs = -1L
        removeCallbacks(holdWakeRunnable)
        if (visible && startMs >= 0L && durationMs > 0) {
            ensureAnimating()
        }
        invalidate()
    }

    fun isPointerNearOrb(slotIndex: Int, rawX: Float, rawY: Float, radiusFactor: Float = 1.45f): Boolean {
        val orb = orbLayouts.getOrNull(slotIndex) ?: return false
        val dx = rawX - orb.cx
        val dy = rawY - orb.cy
        val limit = orbRadius * radiusFactor
        return dx * dx + dy * dy <= limit * limit
    }

    fun enterSubmenu(parentIndex: Int, originX: Float, originY: Float): Boolean {
        val parent = slots.getOrNull(parentIndex) ?: return false
        if (!parent.hasSubmenu) return false
        val entryOrb = orbLayouts.getOrNull(parentIndex) ?: return false

        val originRefX = if (isCorner) {
            if (cornerIsLeft) 0f else resolvedScreenBounds.width().toFloat()
        } else {
            anchorX
        }
        val originRefY = if (isCorner) {
            resolvedScreenBounds.height().toFloat()
        } else {
            anchorY
        }
        val layout = WheelSubmenuLayout.compute(
            screenWidth = resolvedScreenBounds.width(),
            screenHeight = resolvedScreenBounds.height(),
            density = density,
            entryCx = entryOrb.cx,
            entryCy = entryOrb.cy,
            entryDiameter = orbDiameter,
            count = parent.children.size,
            originRefX = originRefX,
            originRefY = originRefY,
        )
        activeParentIndex = parentIndex
        activeSubmenuLayout = layout
        submenuEntryCx = entryOrb.cx
        submenuEntryCy = entryOrb.cy
        submenuOriginX = originX
        submenuOriginY = originY
        submenuSelectedIndex = -1
        submenuSelectSprings = Array(parent.children.size) { Spring1D(0.88f, 0.17f, 0f) }
        pointerZone = PiePointerZone.CANCEL_OUT_OF_RANGE
        holdSlotIndex = -1
        holdProgress = 0f
        holdVisible = false
        holdStartMs = -1L
        holdDurationMs = 0
        lastHoldClockMs = -1L
        removeCallbacks(holdWakeRunnable)
        l1BlurNodeDirty = true
        if (isCorner) {
            alpha = 1f
        }

        submenuExpandSpring.snapTo(0f)
        submenuExpandSpring.target = 1f
        ensureAnimating()
        invalidate()
        return true
    }

    fun updateSubmenuPointer(rawX: Float, rawY: Float, armDistancePx: Float): Boolean {
        val layout = activeSubmenuLayout ?: return false
        val eval = WheelSubmenuLayout.evaluate(
            layout = layout,
            entryCx = submenuEntryCx,
            entryCy = submenuEntryCy,
            entryRadius = orbRadius,
            originX = submenuOriginX,
            originY = submenuOriginY,
            armDistancePx = armDistancePx,
            x = rawX,
            y = rawY,
        )
        val changed = eval.index != submenuSelectedIndex || eval.zone != pointerZone
        submenuSelectedIndex = eval.index
        pointerZone = eval.zone
        if (changed) {
            for (i in submenuSelectSprings.indices) {
                submenuSelectSprings[i].target = if (i == submenuSelectedIndex && pointerZone == PiePointerZone.SLOT) 1f else 0f
            }
            ensureAnimating()
            invalidate()
        }
        return changed
    }

    fun updatePointer(rawX: Float, rawY: Float, distanceFromDown: Float): Boolean {
        // Only opacity and the main action depend on DOWN. The corner icons stay put.
        var alphaChanged = false
        val eval = if (cornerLayout != null) {
            val nextAlpha = cornerLayout.opacity(distanceFromDown)
            if (alpha != nextAlpha) {
                alpha = nextAlpha
                alphaChanged = true
            }
            cornerLayout.evaluate(orbLayouts, rawX, rawY, distanceFromDown)
        } else evaluatePointer(
            localX = rawX,
            localY = rawY,
            anchorX = anchorX,
            anchorY = anchorY,
            innerZoneRadius = innerZoneRadius,
            outerActiveRadius = outerActiveRadius,
            primaryOrbitRadius = checkNotNull(sideLayout).primaryRadius,
            secondaryOrbitRadius = sideLayout.secondaryRadius,
            sweepTotalDeg = SideWheelLayout.SWEEP_DEG,
            orbRadius = orbRadius,
            hysteresisPx = 6f * density,
            currentSelectedIndex = selectedIndex,
            orbs = orbLayouts,
        )

        val changed = eval.index != selectedIndex || eval.zone != pointerZone
        selectedIndex = eval.index
        pointerZone = eval.zone
        if (changed) {
            for (i in orbSelectSprings.indices) {
                orbSelectSprings[i].target = if (i == selectedIndex && pointerZone == PiePointerZone.SLOT) 1f else 0f
            }
            cancelDimSpring.target = if (!isCorner && pointerZone == PiePointerZone.CANCEL_OUT_OF_RANGE) 0.56f else 1f
            centerSafeSpring.target = if (!isCorner && pointerZone == PiePointerZone.CENTER_QUICK_SEARCH) 1f else 0f
            centerHubSelectSpring.target = if (pointerZone == PiePointerZone.CENTER_QUICK_SEARCH) 1f else 0f
            ensureAnimating()
            invalidate()
        } else if (alphaChanged) {
            invalidate()
        }
        return changed
    }

    fun getSelectedSlot(): WheelSlotItem? = if (isSubmenuActive) {
        slots.getOrNull(activeParentIndex)?.children?.getOrNull(submenuSelectedIndex)
    } else {
        slots.getOrNull(selectedIndex)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val innerP = popInnerSpring.value.coerceIn(0f, 1.12f)
        val outerP = popOuterSpring.value.coerceIn(0f, 1.12f)
        scrimPaint.alpha = (scrimAlphaMax * innerP.coerceAtMost(1f)).toInt()
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), scrimPaint)
        if (orbLayouts.isEmpty()) return

        val offsetX = cachedOffsetX
        val offsetY = cachedOffsetY

        if (isSubmenuActive) {
            drawSubmenuScene(canvas, offsetX, offsetY)
        } else {
            drawLevel1Scene(canvas, innerP, outerP, offsetX, offsetY)
        }

        // The status capsule must not cover a target, including the first slot on a high swipe.
        val bannerText = buildBannerText()
        val landscape = width > height && !isSubmenuActive
        val centerX = if (!landscape) width / 2f else width * (if (cornerIsLeft) .75f else .25f)
        val maxPillW = (if (landscape) width / 2f else width.toFloat()) - 28f * density
        val horizPad = 38f * density
        val textW = pillTextPaint.measureText(bannerText)
        val singleLineW = textW + horizPad
        val inset = (height * .1f).coerceAtLeast(54f * density)
        val pillTop = if (!landscape && !isSubmenuActive && sideLayout?.bannerBelow == true) {
            height - inset - 60f * density
        } else inset

        if (singleLineW <= maxPillW) {
            val pillH = 38f * density
            if (!bannerWidthInitialized) {
                bannerWidthSpring.snapTo(singleLineW)
                bannerWidthInitialized = true
            } else if (abs(bannerWidthSpring.target - singleLineW) > 0.5f) {
                bannerWidthSpring.target = singleLineW
                ensureAnimating()
            }
            val animatedW = bannerWidthSpring.value.coerceIn(pillH, maxPillW)
            pillRect.set(
                centerX - animatedW / 2f,
                pillTop,
                centerX + animatedW / 2f,
                pillTop + pillH,
            )
            drawTabGradeLiquidGlassCapsule(canvas, pillRect, pillH / 2f)
            canvas.drawText(bannerText, centerX, pillTop + pillH * 0.64f, pillTextPaint)
        } else {
            val maxTextWInt = (maxPillW - horizPad).toInt().coerceAtLeast(64)
            val layout = if (bannerText == cachedBannerText && maxTextWInt == cachedBannerWidth && cachedBannerLayout != null) {
                cachedBannerLayout!!
            } else {
                StaticLayout.Builder
                    .obtain(bannerText, 0, bannerText.length, pillStaticTextPaint, maxTextWInt)
                    .setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .setMaxLines(2)
                    .setEllipsize(TextUtils.TruncateAt.END)
                    .build()
                    .also {
                        cachedBannerText = bannerText
                        cachedBannerWidth = maxTextWInt
                        cachedBannerLayout = it
                    }
            }
            val pillH = (layout.height + 18f * density).coerceAtLeast(38f * density)
            bannerWidthSpring.snapTo(maxPillW)
            bannerWidthInitialized = true
            pillRect.set(
                centerX - maxPillW / 2f,
                pillTop,
                centerX + maxPillW / 2f,
                pillTop + pillH,
            )
            drawTabGradeLiquidGlassCapsule(canvas, pillRect, 19f * density)
            canvas.save()
            canvas.translate(pillRect.left + horizPad / 2f, pillTop + (pillH - layout.height) / 2f)
            layout.draw(canvas)
            canvas.restore()
        }
    }

    private fun buildBannerText(): String {
        if (isSubmenuActive) {
            val parent = slots.getOrNull(activeParentIndex)
            val child = parent?.children?.getOrNull(submenuSelectedIndex)
            return when {
                pointerZone == PiePointerZone.SLOT && child != null -> child.label
                parent != null -> "${parent.label} · 选择子项"
                else -> "松手取消"
            }
        }
        val activeSlot = slots.getOrNull(selectedIndex)
        return when (pointerZone) {
            PiePointerZone.SLOT -> when {
                activeSlot == null -> "松手取消"
                holdVisible && holdSlotIndex == selectedIndex -> "${activeSlot.label} · 继续按住"
                else -> activeSlot.label
            }
            PiePointerZone.CENTER_QUICK_SEARCH -> centerBannerText
            PiePointerZone.CANCEL_OUT_OF_RANGE -> "松手取消"
        }
    }

    private fun drawLevel1Scene(canvas: Canvas, innerP: Float, outerP: Float, offsetX: Float, offsetY: Float) {
        val saved = canvas.save()
        canvas.translate(offsetX, offsetY)

        val safeVis = centerSafeSpring.value.coerceIn(0f, 1f)
        if (!isCorner && safeVis > 0.01f && innerP > 0.45f) {
            val safeR = innerZoneRadius * innerP.coerceAtMost(1f)
            safeZoneFillPaint.alpha = ((if (isDark) 24 else 38) * safeVis).roundToInt()
            safeZoneRingPaint.alpha = ((if (isDark) 95 else 120) * safeVis).roundToInt()
            canvas.drawCircle(anchorX, anchorY, safeR, safeZoneFillPaint)
            canvas.drawCircle(anchorX, anchorY, safeR, safeZoneRingPaint)
        }

        val orbDimFactor = cancelDimSpring.value.coerceIn(0.4f, 1f)
        val cornerScale = if (isCorner) {
            val t = alpha.coerceIn(0f, 1f)
            val smooth = t * t * (3f - 2f * t)
            0.90f + 0.10f * smooth
        } else {
            1f
        }
        iconPaint.colorFilter = null
        orbSubLabelPaint.colorFilter = null

        for (i in orbLayouts.indices) {
            val orb = orbLayouts[i]
            val idx = orb.index
            val p = if (isCorner) 1f else if (orb.ring == 0) innerP else outerP
            val posFactor = if (isCorner) 1f else p
            // Unified orb & icon scale (0.80 -> 1.0 on side wheel pop; 0.90 -> 1.0 smoothstep on corner reveal)
            val popScale = if (isCorner) {
                cornerScale
            } else {
                val normP = ((p - 0.42f) / 0.58f).coerceIn(0f, 1.12f)
                0.80f + 0.20f * normP
            }
            val selectT = orbSelectSprings.getOrNull(idx)?.value?.coerceIn(0f, 1.15f) ?: 0f
            val hoverScale = 1f + 0.15f * selectT
            val rOrb = orbRadius * popScale * hoverScale
            val iconSz = iconBaseSize * popScale * hoverScale
            val cx = anchorX + (orb.cx - anchorX) * posFactor
            val cy = anchorY + (orb.cy - anchorY) * posFactor

            drawOrbItem(
                canvas = canvas,
                cx = cx,
                cy = cy,
                rOrb = rOrb,
                iconSize = iconSz,
                bmp = iconBitmaps.getOrNull(idx),
                subLabel = orbSubLabels[idx],
                innerLines = orbInnerLines[idx],
                selectT = selectT.coerceIn(0f, 1f),
                showSubLabel = isCorner || p > 0.72f,
                dimAlphaFactor = orbDimFactor,
                desaturate = false,
            )

            if (slots.getOrNull(idx)?.hasSubmenu == true && (isCorner || p > 0.65f)) {
                drawSubmenuDots(canvas, cx, cy, rOrb, orbDimFactor)
            }

            if (holdVisible && holdSlotIndex == idx && holdProgress > 0f) {
                val ringR = rOrb + 4f * density
                holdArcRect.set(cx - ringR, cy - ringR, cx + ringR, cy + ringR)
                canvas.drawOval(holdArcRect, holdTrackPaint)
                canvas.drawArc(holdArcRect, -90f, 360f * holdProgress, false, holdProgressPaint)
            }
        }

        // Optional Center Hub orb
        if (!hideCenterHub) {
            val hubSelectT = centerHubSelectSpring.value.coerceIn(0f, 1f)
            val hubScale = if (isCorner) cornerScale else (0.80f + 0.20f * ((innerP - 0.42f) / 0.58f).coerceIn(0f, 1f))
            drawTabGradeLiquidGlassOrb(canvas, hubX, hubY, centerOrbRadius * hubScale, hubSelectT)
            orbTextPaint.color = if (hubSelectT > 0.5f || isDark) Color.WHITE else 0xFF161920.toInt()
            orbTextPaint.alpha = 255
            orbTextPaint.clearShadowLayer()
            val centerText = when (pointerZone) {
                PiePointerZone.CENTER_QUICK_SEARCH -> centerHubLabel
                PiePointerZone.CANCEL_OUT_OF_RANGE -> "取消"
                PiePointerZone.SLOT -> "松手"
            }
            canvas.drawText(centerText, hubX, hubY + 4f * density, orbTextPaint)
        }

        canvas.restoreToCount(saved)
    }

    private fun drawSubmenuScene(canvas: Canvas, offsetX: Float, offsetY: Float) {
        val parentIdx = activeParentIndex
        val layout = activeSubmenuLayout ?: return
        val parentSlot = slots.getOrNull(parentIdx) ?: return
        val children = parentSlot.children
        val rawT = submenuExpandSpring.value
        val t = rawT.coerceIn(0f, 1f)
        val springT = rawT.coerceIn(0f, 1.08f)

        // Layer 1: Non-entry Level-1 orbs dimmed & selectively blurred in place via dual RenderNodes (API 31+).
        val helper = blurLayerHelper
        if (
            helper != null &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            canvas.isHardwareAccelerated &&
            glassEnabled &&
            width > 0 &&
            height > 0
        ) {
            if (l1BlurNodeDirty || helper.cachedWidth != width || helper.cachedHeight != height || helper.cachedParentIndex != parentIdx) {
                helper.record(
                    w = width,
                    h = height,
                    parentIndex = parentIdx,
                    drawSharp = { recCanvas ->
                        recCanvas.save()
                        recCanvas.translate(offsetX, offsetY)
                        drawNonEntryLevel1Orbs(recCanvas, parentIdx, dimFactor = 0.85f, desaturate = false)
                        recCanvas.restore()
                    },
                    drawBlurred = { recCanvas ->
                        recCanvas.save()
                        recCanvas.translate(offsetX, offsetY)
                        drawNonEntryLevel1Orbs(recCanvas, parentIdx, dimFactor = 0.42f, desaturate = true)
                        recCanvas.restore()
                    },
                )
                l1BlurNodeDirty = false
            }
            helper.drawCrossfade(canvas, blurProgress = t)
        } else {
            val bgSaved = canvas.save()
            canvas.translate(offsetX, offsetY)
            drawNonEntryLevel1Orbs(
                canvas = canvas,
                entryIndex = parentIdx,
                dimFactor = 1f - 0.68f * t,
                desaturate = true,
            )
            canvas.restoreToCount(bgSaved)
        }

        val saved = canvas.save()
        canvas.translate(offsetX, offsetY)

        // Center hub (if visible) shows "取消" only in Level 2 (never Quick Search).
        if (!hideCenterHub) {
            drawTabGradeLiquidGlassOrb(canvas, hubX, hubY, centerOrbRadius, selectT = 0f, dimAlphaFactor = 0.48f)
            orbTextPaint.color = if (isDark) Color.WHITE else 0xFF161920.toInt()
            orbTextPaint.alpha = (255 * 0.72f).toInt()
            orbTextPaint.clearShadowLayer()
            canvas.drawText("取消", hubX, hubY + 4f * density, orbTextPaint)
        }

        // Layer 2: Held entry orb stays completely sharp and unmoved as the visual anchor.
        val entryOrb = orbLayouts.getOrNull(parentIdx)
        if (entryOrb != null) {
            drawOrbItem(
                canvas = canvas,
                cx = entryOrb.cx,
                cy = entryOrb.cy,
                rOrb = orbRadius,
                iconSize = iconBaseSize,
                bmp = iconBitmaps.getOrNull(parentIdx),
                subLabel = orbSubLabels[parentIdx],
                innerLines = orbInnerLines[parentIdx],
                selectT = 0f,
                showSubLabel = true,
                dimAlphaFactor = 1f,
                desaturate = false,
            )
            canvas.drawCircle(entryOrb.cx, entryOrb.cy, orbRadius + 2f * density, entryAnchorRimPaint)
        }

        // Layer 3: Level-2 children fanning around the entry orb with spring expansion & hover morph.
        val childIcons = submenuIconBitmaps[parentIdx]
        val childSubLabels = submenuSubLabels[parentIdx]
        val childInnerLines = submenuInnerLines[parentIdx]
        val childBaseRadius = layout.childDiameter / 2f
        val childBaseIconSize = layout.childDiameter * (if (transparentOrbs) 0.78f else 0.56f)
        val scaleFactor = 0.64f + 0.36f * springT

        for (i in layout.orbs.indices) {
            val orb = layout.orbs[i]
            val idx = orb.index
            if (idx !in children.indices) continue
            val selectT = submenuSelectSprings.getOrNull(idx)?.value?.coerceIn(0f, 1.15f) ?: 0f
            val hoverScale = 1f + 0.15f * selectT
            val cx = submenuEntryCx + (orb.cx - submenuEntryCx) * springT
            val cy = submenuEntryCy + (orb.cy - submenuEntryCy) * springT
            val rOrb = childBaseRadius * scaleFactor * hoverScale
            val iconSz = childBaseIconSize * scaleFactor * hoverScale

            drawOrbItem(
                canvas = canvas,
                cx = cx,
                cy = cy,
                rOrb = rOrb,
                iconSize = iconSz,
                bmp = childIcons?.getOrNull(idx),
                subLabel = childSubLabels?.getOrNull(idx) ?: children[idx].label,
                innerLines = childInnerLines?.getOrNull(idx) ?: (children[idx].label to null),
                selectT = selectT.coerceIn(0f, 1f),
                showSubLabel = t > 0.62f,
                dimAlphaFactor = t.coerceAtLeast(0.05f),
                desaturate = false,
            )
        }

        canvas.restoreToCount(saved)
    }

    private fun drawNonEntryLevel1Orbs(
        canvas: Canvas,
        entryIndex: Int,
        dimFactor: Float,
        desaturate: Boolean,
    ) {
        for (i in orbLayouts.indices) {
            val orb = orbLayouts[i]
            val idx = orb.index
            if (idx == entryIndex) continue
            drawOrbItem(
                canvas = canvas,
                cx = orb.cx,
                cy = orb.cy,
                rOrb = orbRadius,
                iconSize = iconBaseSize,
                bmp = iconBitmaps.getOrNull(idx),
                subLabel = orbSubLabels[idx],
                innerLines = orbInnerLines[idx],
                selectT = 0f,
                showSubLabel = true,
                dimAlphaFactor = dimFactor,
                desaturate = desaturate,
            )
        }
    }

    private fun drawOrbItem(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        rOrb: Float,
        iconSize: Float,
        bmp: Bitmap?,
        subLabel: String,
        innerLines: Pair<String, String?>,
        selectT: Float,
        showSubLabel: Boolean,
        dimAlphaFactor: Float,
        desaturate: Boolean,
    ) {
        val clampedDim = dimAlphaFactor.coerceIn(0f, 1f)
        val useIcon = displayMode != ItemDisplayMode.TEXT_ONLY && bmp != null
        iconPaint.alpha = (255 * clampedDim).toInt()
        iconPaint.colorFilter = if (desaturate) desatColorFilter else null
        orbSubLabelPaint.alpha = (255 * clampedDim).toInt()
        orbSubLabelPaint.colorFilter = if (desaturate) desatColorFilter else null

        if (!transparentOrbs || !useIcon) {
            drawTabGradeLiquidGlassOrb(canvas, cx, cy, rOrb, selectT, dimAlphaFactor = clampedDim)
        } else if (selectT > 0.01f) {
            drawOrbBloom(canvas, cx, cy, rOrb * 1.18f, selectT * clampedDim)
        }

        if (useIcon) {
            val half = iconSize / 2f
            iconDstRect.set(cx - half, cy - half, cx + half, cy + half)
            canvas.drawBitmap(bmp, null, iconDstRect, iconPaint)
            if (displayMode == ItemDisplayMode.ICON_AND_TEXT && showSubLabel) {
                canvas.drawText(subLabel, cx, cy + rOrb + 12f * density, orbSubLabelPaint)
            }
        } else {
            val baseAlpha = (255 * clampedDim).toInt()
            val highlightText = selectT > 0.45f
            orbTextPaint.color = if (highlightText || isDark) Color.WHITE else 0xFF161920.toInt()
            orbTextPaint.alpha = baseAlpha
            orbTextPaint.colorFilter = if (desaturate) desatColorFilter else null
            if (highlightText || isDark) {
                orbTextPaint.setShadowLayer(1.5f * density, 0f, 0.6f * density, Color.argb((55 * clampedDim).toInt(), 0, 0, 0))
            } else {
                orbTextPaint.clearShadowLayer()
            }
            val (line1, line2) = innerLines
            if (line2 == null) {
                canvas.drawText(line1, cx, cy + 4f * density, orbTextPaint)
            } else {
                canvas.drawText(line1, cx, cy - 2f * density, orbTextPaint)
                canvas.drawText(line2, cx, cy + 11f * density, orbTextPaint)
            }
            orbTextPaint.colorFilter = null
        }

        iconPaint.colorFilter = null
        orbSubLabelPaint.colorFilter = null
    }

    private fun drawSubmenuDots(canvas: Canvas, cx: Float, cy: Float, rOrb: Float, dimFactor: Float) {
        val dotR = 2.3f * density
        val angleRad = Math.toRadians(-40.0)
        val anchorDist = rOrb * 0.84f
        val x1 = cx + (cos(angleRad) * anchorDist).toFloat()
        val y1 = cy + (sin(angleRad) * anchorDist).toFloat()
        val x2 = x1 + 4.8f * density
        val y2 = y1 + 2.4f * density
        submenuDotPaint.alpha = (255 * dimFactor).toInt().coerceIn(0, 255)
        submenuDotStrokePaint.alpha = ((if (isDark) 190 else 215) * dimFactor).toInt().coerceIn(0, 255)
        canvas.drawCircle(x1, y1, dotR, submenuDotPaint)
        canvas.drawCircle(x1, y1, dotR, submenuDotStrokePaint)
        canvas.drawCircle(x2, y2, dotR * 0.85f, submenuDotPaint)
        canvas.drawCircle(x2, y2, dotR * 0.85f, submenuDotStrokePaint)
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private class BlurredLayerHelper(private val blurRadiusPx: Float) {
        private val sharpNode = RenderNode("PieWheelL1Sharp")
        private val blurNode = RenderNode("PieWheelL1Blur")
        var cachedWidth: Int = -1
            private set
        var cachedHeight: Int = -1
            private set
        var cachedParentIndex: Int = -1
            private set

        fun record(
            w: Int,
            h: Int,
            parentIndex: Int,
            drawSharp: (Canvas) -> Unit,
            drawBlurred: (Canvas) -> Unit,
        ) {
            cachedWidth = w
            cachedHeight = h
            cachedParentIndex = parentIndex

            sharpNode.setPosition(0, 0, w, h)
            val sharpCanvas = sharpNode.beginRecording(w, h)
            try {
                drawSharp(sharpCanvas)
            } finally {
                sharpNode.endRecording()
            }

            blurNode.setPosition(0, 0, w, h)
            blurNode.setRenderEffect(
                RenderEffect.createBlurEffect(blurRadiusPx, blurRadiusPx, Shader.TileMode.DECAL),
            )
            val blurCanvas = blurNode.beginRecording(w, h)
            try {
                drawBlurred(blurCanvas)
            } finally {
                blurNode.endRecording()
            }
        }

        fun drawCrossfade(canvas: Canvas, blurProgress: Float) {
            val t = blurProgress.coerceIn(0f, 1f)
            if (t < 0.99f) {
                sharpNode.alpha = 1f - t
                canvas.drawRenderNode(sharpNode)
            }
            if (t > 0.01f) {
                blurNode.alpha = t
                canvas.drawRenderNode(blurNode)
            }
        }
    }

    private fun drawOrbBloom(canvas: Canvas, cx: Float, cy: Float, haloRadius: Float, strength: Float) {
        val a = (255f * strength).roundToInt().coerceIn(0, 255)
        if (a <= 0) return
        shaderMatrix.setScale(haloRadius, haloRadius)
        shaderMatrix.postTranslate(cx, cy)
        orbBloomShader.setLocalMatrix(shaderMatrix)
        orbBloomPaint.alpha = a
        canvas.drawCircle(cx, cy, haloRadius, orbBloomPaint)
    }

    private fun drawOrbShadow(canvas: Canvas, cx: Float, cy: Float, radius: Float, strength: Float) {
        val a = (255f * strength).roundToInt().coerceIn(0, 255)
        if (a <= 0) return
        val shadowR = radius + 6f * density
        val sy = cy + 2f * density
        shaderMatrix.setScale(shadowR, shadowR)
        shaderMatrix.postTranslate(cx, sy)
        orbShadowShader.setLocalMatrix(shaderMatrix)
        orbShadowPaint.alpha = a
        canvas.drawCircle(cx, sy, shadowR, orbShadowPaint)
    }

    private fun drawTabGradeLiquidGlassOrb(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        selectT: Float,
        dimAlphaFactor: Float = 1f,
    ) {
        val clampedSelect = selectT.coerceIn(0f, 1f)
        if (clampedSelect < 0.99f) {
            drawOrbShadow(canvas, cx, cy, radius, (1f - clampedSelect) * dimAlphaFactor)
        }
        if (clampedSelect > 0.01f) {
            drawOrbBloom(canvas, cx, cy, radius + 9f * density, clampedSelect * dimAlphaFactor)
        }

        val safeRadius = radius.coerceAtLeast(1f)
        shaderMatrix.setScale(safeRadius, safeRadius)
        shaderMatrix.postTranslate(cx, cy)

        if (clampedSelect < 0.99f) {
            normalFillShader.setLocalMatrix(shaderMatrix)
            glassFillPaint.shader = normalFillShader
            glassFillPaint.alpha = (255f * dimAlphaFactor).roundToInt().coerceIn(0, 255)
            canvas.drawCircle(cx, cy, radius, glassFillPaint)
        }
        if (clampedSelect > 0.01f) {
            accentFillShader.setLocalMatrix(shaderMatrix)
            glassFillPaint.shader = accentFillShader
            glassFillPaint.alpha = (255f * clampedSelect * dimAlphaFactor).roundToInt().coerceIn(0, 255)
            canvas.drawCircle(cx, cy, radius, glassFillPaint)
        }
        glassFillPaint.shader = null
        glassFillPaint.alpha = 255

        if (glassEnabled) {
            rimShader.setLocalMatrix(shaderMatrix)
            rimStrokePaint.shader = rimShader
            rimStrokePaint.alpha = (255f * dimAlphaFactor).roundToInt().coerceIn(0, 255)
            canvas.drawCircle(cx, cy, radius - rimStrokePaint.strokeWidth * 0.5f, rimStrokePaint)
            rimStrokePaint.shader = null
        }
    }

    private fun drawTabGradeLiquidGlassCapsule(canvas: Canvas, rect: RectF, cornerRadius: Float) {
        // Two feather-light concentric shadow passes (hardware-accelerated, zero BlurMaskFilter churn)
        val baseShadow = if (isDark) 18 else 10
        val padOuter = 3.5f * density
        shadowRect.set(rect.left - padOuter, rect.top - padOuter + 1.5f * density, rect.right + padOuter, rect.bottom + padOuter + 1.5f * density)
        capsuleShadowPaint.alpha = (baseShadow * 0.45f).toInt()
        canvas.drawRoundRect(shadowRect, cornerRadius + padOuter, cornerRadius + padOuter, capsuleShadowPaint)
        val padInner = 1.5f * density
        shadowRect.set(rect.left - padInner, rect.top - padInner + 1.2f * density, rect.right + padInner, rect.bottom + padInner + 1.2f * density)
        capsuleShadowPaint.alpha = (baseShadow * 0.70f).toInt()
        canvas.drawRoundRect(shadowRect, cornerRadius + padInner, cornerRadius + padInner, capsuleShadowPaint)

        val halfW = (rect.width() * 0.5f).coerceAtLeast(1f)
        val halfH = (rect.height() * 0.5f).coerceAtLeast(1f)
        shaderMatrix.setScale(halfW, halfH)
        shaderMatrix.postTranslate(rect.centerX(), rect.centerY())

        normalFillShader.setLocalMatrix(shaderMatrix)
        glassFillPaint.shader = normalFillShader
        glassFillPaint.alpha = 255
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, glassFillPaint)
        glassFillPaint.shader = null

        if (glassEnabled) {
            rimShader.setLocalMatrix(shaderMatrix)
            rimStrokePaint.shader = rimShader
            rimStrokePaint.alpha = 255
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, rimStrokePaint)
            rimStrokePaint.shader = null
        }
    }

    internal companion object {
        private fun formatInnerOrbLines(label: String, paint: TextPaint, maxWidthPx: Float): Pair<String, String?> {
            val clean = label.trim()
            if (clean.isEmpty()) return "" to null
            if (paint.measureText(clean) <= maxWidthPx) return clean to null
            val firstCount = paint.breakText(clean, true, maxWidthPx, null).coerceAtLeast(1)
            val line1 = clean.substring(0, firstCount)
            val rem = clean.substring(firstCount)
            if (rem.isEmpty()) return line1 to null
            val line2 = TextUtils.ellipsize(rem, paint, maxWidthPx, TextUtils.TruncateAt.END).toString()
            return line1 to line2
        }

        private fun normalizeAngleDeg(deg: Float): Float {
            var a = deg % 360f
            if (a > 180f) a -= 360f
            if (a < -180f) a += 360f
            return a
        }

        fun evaluatePointer(
            localX: Float,
            localY: Float,
            anchorX: Float,
            anchorY: Float,
            innerZoneRadius: Float,
            outerActiveRadius: Float,
            primaryOrbitRadius: Float,
            secondaryOrbitRadius: Float?,
            sweepTotalDeg: Float,
            orbRadius: Float,
            hysteresisPx: Float,
            currentSelectedIndex: Int,
            orbs: List<OrbLayout>,
        ): PointerEvalResult {
            if (orbs.isEmpty()) {
                return PointerEvalResult(PiePointerZone.CANCEL_OUT_OF_RANGE, -1)
            }
            val dx = localX - anchorX
            val dy = localY - anchorY
            val distSq = dx * dx + dy * dy

            if (distSq < innerZoneRadius * innerZoneRadius) {
                return PointerEvalResult(PiePointerZone.CENTER_QUICK_SEARCH, -1)
            }
            if (distSq > outerActiveRadius * outerActiveRadius) {
                return PointerEvalResult(PiePointerZone.CANCEL_OUT_OF_RANGE, -1)
            }
            val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()

            val targetRing = if (secondaryOrbitRadius != null) {
                val mid = (primaryOrbitRadius + secondaryOrbitRadius) * 0.5f
                var currentRing = -1
                for (i in orbs.indices) {
                    if (orbs[i].index == currentSelectedIndex) {
                        currentRing = orbs[i].ring
                        break
                    }
                }
                val threshold = when (currentRing) {
                    0 -> mid + hysteresisPx
                    1 -> mid - hysteresisPx
                    else -> mid
                }
                if (dist >= threshold) 1 else 0
            } else {
                0
            }

            var candidateCount = 0
            for (i in orbs.indices) {
                if (orbs[i].ring == targetRing) candidateCount++
            }
            val filterByRing = candidateCount > 0
            if (!filterByRing) candidateCount = orbs.size

            val directHitRadius = orbRadius * 1.15f
            val directHitRadiusSq = directHitRadius * directHitRadius
            var directBestIndex = -1
            var directBestDistSq = Float.POSITIVE_INFINITY
            val pointerDeg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
            var angleBestIdx = -1
            var bestAngleDiff = Float.MAX_VALUE

            for (i in orbs.indices) {
                val orb = orbs[i]
                if (filterByRing && orb.ring != targetRing) continue
                val odx = localX - orb.cx
                val ody = localY - orb.cy
                val oDistSq = odx * odx + ody * ody
                if (oDistSq < directBestDistSq) {
                    directBestDistSq = oDistSq
                    directBestIndex = orb.index
                }
                val diff = abs(normalizeAngleDeg(pointerDeg - orb.angleDeg))
                if (diff < bestAngleDiff) {
                    bestAngleDiff = diff
                    angleBestIdx = orb.index
                }
            }

            if (directBestIndex >= 0 && directBestDistSq <= directHitRadiusSq) {
                return PointerEvalResult(PiePointerZone.SLOT, directBestIndex)
            }

            val maxAngleDiff = (sweepTotalDeg / candidateCount.coerceAtLeast(1) * 0.65f).coerceIn(22f, 38f)
            return if (angleBestIdx >= 0 && bestAngleDiff <= maxAngleDiff) {
                PointerEvalResult(PiePointerZone.SLOT, angleBestIdx)
            } else {
                PointerEvalResult(PiePointerZone.CANCEL_OUT_OF_RANGE, -1)
            }
        }
    }
}
