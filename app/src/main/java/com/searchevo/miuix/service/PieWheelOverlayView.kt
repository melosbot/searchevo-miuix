package com.searchevo.miuix.service

import android.animation.ValueAnimator
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.view.View
import android.view.animation.OvershootInterpolator
import com.searchevo.miuix.SearchEvoApp
import com.searchevo.miuix.data.FloatingGlassStyle
import com.searchevo.miuix.data.IconStorage
import com.searchevo.miuix.data.ItemDisplayMode
import com.searchevo.miuix.data.OverlayBlurPreset
import com.searchevo.miuix.data.OverlayStrokeStyle
import com.searchevo.miuix.data.ThemeModeOption
import com.searchevo.miuix.data.WheelSlotItem
import com.searchevo.miuix.data.WheelSlotType
import com.searchevo.miuix.data.isShellShortcut
import com.searchevo.miuix.ui.components.BuiltinActionIcons
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/**
 * Tab-matched HyperOS 3 Liquid Glass Radial Pie Wheel:
 * - Generous Quick Search center safe zone (`centerZoneDp`, default 78dp, adjustable 48..116dp)
 *   with a delicate boundary ring cue so swiping in for Quick Search NEVER accidentally clips an orb.
 * - Concentric 2-ring auto-layout starting comfortably outside the center safe zone (`156dp` default).
 * - Bright luminous `GlassNavigationBar`-matched Light/Dark crystal orbs (zero muddy black scrim or
 *   dark inner shadow bleed!) + optional pure floating icons (`transparentOrbs`).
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
    private val glassStyle: FloatingGlassStyle = FloatingGlassStyle(),
) : View(context) {

    private val density = resources.displayMetrics.density
    private val systemNight = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    private val isDark = when (glassStyle.themeMode) {
        ThemeModeOption.LIGHT -> false
        ThemeModeOption.DARK -> true
        ThemeModeOption.SYSTEM, ThemeModeOption.MONET_SYSTEM -> systemNight
    }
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

    private val orbDiameter = orbSizeDp.coerceIn(42, 68) * density
    private val orbRadius = orbDiameter / 2f
    private val orbSelectedRadius = orbRadius * 1.18f
    private val centerOrbRadius = 28f * density
    // Generous center safe zone dedicated to Quick Search release (default 78dp)
    private val innerZoneRadius = centerZoneDp.coerceIn(48, 116) * density
    private val iconBaseSize = orbDiameter * (if (transparentOrbs) 0.78f else 0.56f)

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

    private val sweepTotalDeg = 156f
    private val desiredRadius = outerRadiusDp.coerceIn(110, 240) * density
    private val primaryOrbitRadius = max(desiredRadius, innerZoneRadius + orbRadius + 22f * density)
    private val secondaryOrbitRadius: Float?
    private val outerActiveRadius: Float
    private val cornerLayout = cornerBounds?.let {
        CornerWheelLayout(it.width(), it.height(), slots.size, density, desiredRadius, orbDiameter)
    }
    private val isCorner = cornerLayout != null
    private var orbLayouts: List<OrbLayout>
    private var hubX = anchorX
    private var hubY = anchorY

    var selectedIndex: Int = -1
        private set

    var pointerZone: PiePointerZone = PiePointerZone.CENTER_QUICK_SEARCH
        private set

    private var popProgress: Float = if (isCorner) 1f else 0f
    private val popAnimator: ValueAnimator?
    private val screenLoc = IntArray(2)
    private val iconDstRect = RectF()
    private val pillRect = RectF()
    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    private var iconJob: Job? = null
    private var iconBitmaps: List<Bitmap?> = if (isCorner) emptyList() else loadIcons()

    private fun loadIcons(): List<Bitmap?> = slots.map { slot ->
        try {
            when {
                slot.customIconPath.isNotBlank() -> IconStorage.loadBitmap(slot.customIconPath)
                slot.type == WheelSlotType.BUILTIN -> BuiltinActionIcons.loadBitmap(
                    context = context,
                    action = slot.action,
                    sizePx = (iconBaseSize * 1.4f).toInt().coerceIn(96, 256),
                )
                slot.isShellShortcut -> BuiltinActionIcons.loadShellShortcutBitmap(
                    context = context,
                    sizePx = (iconBaseSize * 1.4f).toInt().coerceIn(96, 256),
                )
                slot.packageName.isNotBlank() -> SearchEvoApp.instance.searchRepository.getAppIconBitmap(slot.packageName)
                else -> null
            }
        } catch (_: android.content.res.Resources.NotFoundException) {
            null // A missing drawable should leave the label usable.
        }
    }

    // Whisper-light atmospheric veil (matches Quick Search / MIUIX clarity — never muddy!)
    private val scrimAlphaMax = when {
        !glassStyle.enableGlassBlur -> if (isDark) 34 else 18
        glassStyle.blurPreset == OverlayBlurPreset.CRYSTAL -> if (isDark) 14 else 6
        glassStyle.blurPreset == OverlayBlurPreset.THIN -> if (isDark) 18 else 8
        glassStyle.blurPreset == OverlayBlurPreset.COLORED_THICK -> if (isDark) 32 else 16
        else -> if (isDark) 24 else 12
    }
    private val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isDark) Color.argb(scrimAlphaMax, 0, 0, 0) else Color.argb(scrimAlphaMax, 16, 24, 40)
        style = Paint.Style.FILL
    }

    // Outer-only ambient halo (`Blur.OUTER`) — feather-light so icons & glass orbs never look heavy
    private val orbShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isDark) Color.argb(18, 0, 0, 0) else Color.argb(10, 20, 32, 56)
        style = Paint.Style.FILL
        maskFilter = BlurMaskFilter(4.5f * density, BlurMaskFilter.Blur.OUTER)
    }

    private val orbBloomPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(68, accentRed, accentGreen, accentBlue)
        style = Paint.Style.FILL
        maskFilter = BlurMaskFilter(7f * density, BlurMaskFilter.Blur.OUTER)
    }

    private val glassFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val glassSheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val rimStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = when (glassStyle.strokeStyle) {
            OverlayStrokeStyle.SMALL -> 1.0f * density
            OverlayStrokeStyle.MIDDLE -> 1.45f * density
            OverlayStrokeStyle.BIG -> 2.05f * density
            OverlayStrokeStyle.NONE -> 0f
        }
    }

    // Delicate ring marking the Quick Search center safe-zone boundary
    private val safeZoneRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.25f * density
        color = if (isDark) Color.argb(95, 255, 255, 255) else Color.argb(120, 255, 255, 255)
    }

    private val safeZoneFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = if (isDark) Color.argb(24, 255, 255, 255) else Color.argb(38, 255, 255, 255)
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
    private var cachedBannerText: String = ""
    private var cachedBannerWidth: Int = -1
    private var cachedBannerLayout: StaticLayout? = null

    init {
        if (cornerLayout != null) {
            orbLayouts = cornerLayout.left
            secondaryOrbitRadius = null
            visibility = GONE
            alpha = 0f
        } else {
            val startAngle = if (isLeft) -78f else 102f
            val r1 = primaryOrbitRadius
            val ratio = ((orbDiameter + 12f * density) / (2f * r1)).coerceIn(0.05f, 0.95f)
            val angle = Math.toDegrees(2.0 * asin(ratio.toDouble())).toFloat().coerceAtLeast(15f)
            val innerCount = (sweepTotalDeg / angle).toInt().coerceAtLeast(4).coerceAtMost(slots.size)
            val outerCount = slots.size - innerCount
            secondaryOrbitRadius = if (outerCount > 0) {
                val maxRadius = (resources.displayMetrics.widthPixels - 28f * density - orbRadius)
                    .coerceAtLeast(r1 + orbDiameter + 24f * density)
                (r1 + orbDiameter + 36f * density).coerceAtMost(maxRadius)
            } else null
            orbLayouts = List(slots.size) { index ->
                val outer = index >= innerCount
                val fraction = if (outer) (index - innerCount + 0.5f) / outerCount else (index + 0.5f) / innerCount
                val deg = startAngle + sweepTotalDeg * fraction
                val rad = Math.toRadians(deg.toDouble())
                val radius = if (outer) checkNotNull(secondaryOrbitRadius) else r1
                OrbLayout(
                    index = index,
                    ring = if (outer) 1 else 0,
                    cx = anchorX + (cos(rad) * radius).toFloat(),
                    cy = anchorY + (sin(rad) * radius).toFloat(),
                    angleDeg = deg,
                    radius = radius,
                )
            }
        }
        outerActiveRadius = (secondaryOrbitRadius ?: primaryOrbitRadius) + orbSelectedRadius + 28f * density

        popAnimator = if (isCorner) null else ValueAnimator.ofFloat(0.32f, 1f).apply {
            duration = 175L
            interpolator = OvershootInterpolator(1.06f)
            addUpdateListener { anim ->
                popProgress = anim.animatedValue as Float
                invalidate()
            }
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        popAnimator?.start()
        if (isCorner && displayMode != ItemDisplayMode.TEXT_ONLY) {
            iconJob = CoroutineScope(Dispatchers.Main.immediate).launch {
                iconBitmaps = withContext(Dispatchers.IO) { loadIcons() }
                invalidate()
            }
        }
    }

    override fun onDetachedFromWindow() {
        iconJob?.cancel()
        popAnimator?.cancel()
        super.onDetachedFromWindow()
    }

    fun beginCorner(left: Boolean) {
        val layout = checkNotNull(cornerLayout)
        val bounds = checkNotNull(cornerBounds)
        orbLayouts = if (left) layout.left else layout.right
        hubX = if (left) 75f * density else bounds.width() - 75f * density
        hubY = bounds.height() - 75f * density
        pointerZone = PiePointerZone.CANCEL_OUT_OF_RANGE
        selectedIndex = -1
        visibility = VISIBLE
        invalidate()
    }

    fun updatePointer(rawX: Float, rawY: Float, distanceFromDown: Float): Boolean {
        // Only opacity and the main action depend on DOWN. The corner icons stay put.
        val eval = if (cornerLayout != null) {
            alpha = cornerLayout.opacity(distanceFromDown)
            cornerLayout.evaluate(orbLayouts, rawX, rawY, distanceFromDown)
        } else evaluatePointer(
            localX = rawX,
            localY = rawY,
            anchorX = anchorX,
            anchorY = anchorY,
            innerZoneRadius = innerZoneRadius,
            outerActiveRadius = outerActiveRadius,
            primaryOrbitRadius = primaryOrbitRadius,
            secondaryOrbitRadius = secondaryOrbitRadius,
            sweepTotalDeg = sweepTotalDeg,
            orbRadius = orbRadius,
            hysteresisPx = 6f * density,
            currentSelectedIndex = selectedIndex,
            orbs = orbLayouts,
        )

        val changed = eval.index != selectedIndex || eval.zone != pointerZone
        selectedIndex = eval.index
        pointerZone = eval.zone
        if (changed) {
            invalidate()
        }
        return changed
    }

    fun getSelectedSlot(): WheelSlotItem? = slots.getOrNull(selectedIndex)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val p = popProgress.coerceIn(0f, 1.12f)
        scrimPaint.alpha = (scrimAlphaMax * p.coerceAtMost(1f)).toInt()
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), scrimPaint)
        if (orbLayouts.isEmpty()) return

        // Convert the wheel to window coordinates only for drawing. The banner stays window-local.
        val saved = canvas.save()
        getLocationOnScreen(screenLoc)
        canvas.translate(-screenLoc[0].toFloat(), -screenLoc[1].toFloat())
        val centerSelected = pointerZone == PiePointerZone.CENTER_QUICK_SEARCH
        val isCancelZone = pointerZone == PiePointerZone.CANCEL_OUT_OF_RANGE
        if (!isCorner && centerSelected && p > 0.45f) {
            val safeR = innerZoneRadius * p.coerceAtMost(1f)
            canvas.drawCircle(anchorX, anchorY, safeR, safeZoneFillPaint)
            canvas.drawCircle(anchorX, anchorY, safeR, safeZoneRingPaint)
        }

        val orbDimFactor = if (!isCorner && isCancelZone) 0.56f else 1f
        iconPaint.alpha = (255 * orbDimFactor).toInt()
        orbSubLabelPaint.alpha = (255 * orbDimFactor).toInt()

        for (orb in orbLayouts) {
            val i = orb.index
            val isSelected = i == selectedIndex && pointerZone == PiePointerZone.SLOT
            val baseR = if (isSelected) orbSelectedRadius else orbRadius
            val rOrb = baseR * p.coerceAtLeast(0.45f)
            val boost = if (isSelected && !isCorner) 9f * density / orb.radius else 0f
            val cx = anchorX + (orb.cx - anchorX) * (p + boost)
            val cy = anchorY + (orb.cy - anchorY) * (p + boost)

            val bmp = iconBitmaps.getOrNull(i)
            val useIcon = displayMode != ItemDisplayMode.TEXT_ONLY && bmp != null

            if (!transparentOrbs || !useIcon) {
                drawTabGradeLiquidGlassOrb(canvas, cx, cy, rOrb, isSelected, dimAlphaFactor = orbDimFactor)
            } else if (isSelected) {
                canvas.drawCircle(cx, cy, rOrb * 0.96f, orbBloomPaint)
            }

            if (useIcon) {
                val sz = (if (isSelected) iconBaseSize * 1.18f else iconBaseSize) * p.coerceAtMost(1f)
                val half = sz / 2f
                iconDstRect.set(cx - half, cy - half, cx + half, cy + half)
                canvas.drawBitmap(bmp, null, iconDstRect, iconPaint)
                if (displayMode == ItemDisplayMode.ICON_AND_TEXT && p > 0.72f) {
                    canvas.drawText(orbSubLabels[i], cx, cy + rOrb + 12f * density, orbSubLabelPaint)
                }
            } else {
                val baseAlpha = (255 * orbDimFactor).toInt()
                orbTextPaint.color = if (isSelected || isDark) Color.WHITE else 0xFF161920.toInt()
                orbTextPaint.alpha = baseAlpha
                if (isSelected || isDark) {
                    orbTextPaint.setShadowLayer(1.5f * density, 0f, 0.6f * density, Color.argb((55 * orbDimFactor).toInt(), 0, 0, 0))
                } else {
                    orbTextPaint.clearShadowLayer()
                }
                val (line1, line2) = orbInnerLines[i]
                if (line2 == null) {
                    canvas.drawText(line1, cx, cy + 4f * density, orbTextPaint)
                } else {
                    canvas.drawText(line1, cx, cy - 2f * density, orbTextPaint)
                    canvas.drawText(line2, cx, cy + 11f * density, orbTextPaint)
                }
            }
        }

        // Optional Center Hub orb
        if (!hideCenterHub) {
            drawTabGradeLiquidGlassOrb(canvas, hubX, hubY, centerOrbRadius * p.coerceAtMost(1f), centerSelected)
            orbTextPaint.color = if (centerSelected || isDark) Color.WHITE else 0xFF161920.toInt()
            orbTextPaint.alpha = 255
            orbTextPaint.clearShadowLayer()
            val centerText = when (pointerZone) {
                PiePointerZone.CENTER_QUICK_SEARCH -> "快搜"
                PiePointerZone.CANCEL_OUT_OF_RANGE -> "取消"
                PiePointerZone.SLOT -> "松手"
            }
            canvas.drawText(centerText, hubX, hubY + 4f * density, orbTextPaint)
        }

        canvas.restoreToCount(saved)

        // Top Floating Tab-Grade Liquid Glass Status Capsule (full untruncated sector name)
        val activeSlot = slots.getOrNull(selectedIndex)
        val bannerText = when (pointerZone) {
            PiePointerZone.SLOT -> activeSlot?.label ?: "松手取消"
            PiePointerZone.CENTER_QUICK_SEARCH -> "松手呼出快搜 · 滑出扇形取消"
            PiePointerZone.CANCEL_OUT_OF_RANGE -> "松手取消"
        }
        val maxPillW = (width - 28f * density).coerceAtLeast(160f * density)
        val horizPad = 38f * density
        val textW = pillTextPaint.measureText(bannerText)
        val singleLineW = textW + horizPad
        val pillTop = (height * 0.10f).coerceAtLeast(54f * density)

        if (singleLineW <= maxPillW) {
            val pillH = 38f * density
            pillRect.set(
                width / 2f - singleLineW / 2f,
                pillTop,
                width / 2f + singleLineW / 2f,
                pillTop + pillH,
            )
            drawTabGradeLiquidGlassCapsule(canvas, pillRect, pillH / 2f)
            canvas.drawText(bannerText, width / 2f, pillTop + pillH * 0.64f, pillTextPaint)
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
            pillRect.set(
                width / 2f - maxPillW / 2f,
                pillTop,
                width / 2f + maxPillW / 2f,
                pillTop + pillH,
            )
            drawTabGradeLiquidGlassCapsule(canvas, pillRect, 19f * density)
            canvas.save()
            canvas.translate(pillRect.left + horizPad / 2f, pillTop + (pillH - layout.height) / 2f)
            layout.draw(canvas)
            canvas.restore()
        }
    }

    private fun presetGlassColors(highlighted: Boolean, dimAlphaFactor: Float): Pair<Int, Int> {
        fun scaleAlpha(alpha: Int): Int = (alpha * dimAlphaFactor).toInt().coerceIn(0, 255)
        if (highlighted) {
            val top = Color.argb(scaleAlpha(if (glassStyle.enableGlassBlur) 232 else 255), accentRed, accentGreen, accentBlue)
            val botR = (accentRed * 0.72f).toInt().coerceIn(0, 255)
            val botG = (accentGreen * 0.76f).toInt().coerceIn(0, 255)
            val botB = (accentBlue * 0.94f).toInt().coerceIn(0, 255)
            return top to Color.argb(scaleAlpha(if (glassStyle.enableGlassBlur) 210 else 255), botR, botG, botB)
        }
        if (!glassStyle.enableGlassBlur) {
            return if (isDark) {
                Color.argb(scaleAlpha(255), 38, 40, 46) to Color.argb(scaleAlpha(255), 32, 34, 38)
            } else {
                Color.argb(scaleAlpha(255), 255, 255, 255) to Color.argb(scaleAlpha(255), 245, 246, 250)
            }
        }
        return when (glassStyle.blurPreset) {
            OverlayBlurPreset.LIQUID_GLASS -> if (isDark) {
                Color.argb(scaleAlpha(172), 48, 54, 66) to Color.argb(scaleAlpha(132), 26, 30, 38)
            } else {
                Color.argb(scaleAlpha(218), 255, 255, 255) to Color.argb(scaleAlpha(170), 238, 244, 252)
            }
            OverlayBlurPreset.COLORED_THICK -> if (isDark) {
                Color.argb(scaleAlpha(212), 36, 44, 60) to Color.argb(scaleAlpha(186), 28, 36, 52)
            } else {
                Color.argb(scaleAlpha(238), 244, 248, 254) to Color.argb(scaleAlpha(218), 226, 236, 250)
            }
            OverlayBlurPreset.REGULAR -> if (isDark) {
                Color.argb(scaleAlpha(194), 34, 38, 48) to Color.argb(scaleAlpha(168), 24, 28, 36)
            } else {
                Color.argb(scaleAlpha(226), 250, 251, 254) to Color.argb(scaleAlpha(200), 238, 241, 246)
            }
            OverlayBlurPreset.THIN -> if (isDark) {
                Color.argb(scaleAlpha(134), 32, 36, 46) to Color.argb(scaleAlpha(104), 22, 26, 34)
            } else {
                Color.argb(scaleAlpha(182), 255, 255, 255) to Color.argb(scaleAlpha(142), 245, 248, 252)
            }
            OverlayBlurPreset.CRYSTAL -> if (isDark) {
                Color.argb(scaleAlpha(106), 44, 48, 58) to Color.argb(scaleAlpha(78), 30, 34, 42)
            } else {
                Color.argb(scaleAlpha(154), 255, 255, 255) to Color.argb(scaleAlpha(114), 248, 250, 255)
            }
        }
    }

    private fun drawRimStrokeCircle(canvas: Canvas, cx: Float, cy: Float, radius: Float, highlighted: Boolean, dimAlphaFactor: Float) {
        if (glassStyle.strokeStyle == OverlayStrokeStyle.NONE) return
        fun scaleAlpha(alpha: Int): Int = (alpha * dimAlphaFactor).toInt().coerceIn(0, 255)
        val intensity = when (glassStyle.strokeStyle) {
            OverlayStrokeStyle.SMALL -> 0.72f
            OverlayStrokeStyle.MIDDLE -> 0.95f
            OverlayStrokeStyle.BIG -> 1.0f
            OverlayStrokeStyle.NONE -> 0f
        }
        val startA = ((if (highlighted) 245 else if (isDark) 190 else 248) * intensity).toInt()
        val midA = ((if (isDark) 44 else 85) * intensity).toInt()
        val endA = ((if (highlighted) 150 else if (isDark) 110 else 190) * intensity).toInt()
        rimStrokePaint.shader = LinearGradient(
            cx - radius, cy - radius,
            cx + radius, cy + radius,
            intArrayOf(
                Color.argb(scaleAlpha(startA), 255, 255, 255),
                Color.argb(scaleAlpha(midA), 255, 255, 255),
                Color.argb(scaleAlpha(endA), 255, 255, 255),
            ),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(cx, cy, radius - rimStrokePaint.strokeWidth * 0.5f, rimStrokePaint)
        rimStrokePaint.shader = null
    }

    /**
     * Luminous Light/Dark crystal glass matching Quick Search's unified [FloatingGlassStyle].
     */
    private fun drawTabGradeLiquidGlassOrb(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        highlighted: Boolean,
        dimAlphaFactor: Float = 1f,
    ) {
        if (highlighted) {
            canvas.drawCircle(cx, cy, radius + 2f * density, orbBloomPaint)
        } else {
            orbShadowPaint.alpha = ((if (isDark) 18 else 10) * dimAlphaFactor).toInt()
            canvas.drawCircle(cx, cy + 2f * density, radius, orbShadowPaint)
        }

        fun scaleAlpha(alpha: Int): Int = (alpha * dimAlphaFactor).toInt().coerceIn(0, 255)
        val (cTop, cBot) = presetGlassColors(highlighted, dimAlphaFactor)
        glassFillPaint.shader = LinearGradient(
            cx - radius, cy - radius,
            cx + radius, cy + radius,
            cTop,
            cBot,
            Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(cx, cy, radius, glassFillPaint)
        glassFillPaint.shader = null

        if (glassStyle.enableGlassBlur) {
            val sheenMax = when (glassStyle.blurPreset) {
                OverlayBlurPreset.LIQUID_GLASS -> if (highlighted) 128 else if (isDark) 88 else 148
                OverlayBlurPreset.COLORED_THICK -> if (highlighted) 110 else if (isDark) 68 else 118
                OverlayBlurPreset.REGULAR -> if (highlighted) 96 else if (isDark) 56 else 96
                OverlayBlurPreset.THIN -> if (highlighted) 120 else if (isDark) 78 else 132
                OverlayBlurPreset.CRYSTAL -> if (highlighted) 136 else if (isDark) 96 else 160
            }
            glassSheenPaint.shader = RadialGradient(
                cx - radius * 0.34f,
                cy - radius * 0.36f,
                radius * 0.90f,
                intArrayOf(
                    Color.argb(scaleAlpha(sheenMax), 255, 255, 255),
                    Color.argb(0, 255, 255, 255),
                ),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(cx, cy, radius - 1f * density, glassSheenPaint)
            glassSheenPaint.shader = null
        }

        drawRimStrokeCircle(canvas, cx, cy, radius, highlighted, dimAlphaFactor)
    }

    private fun drawTabGradeLiquidGlassCapsule(canvas: Canvas, rect: RectF, cornerRadius: Float) {
        orbShadowPaint.alpha = if (isDark) 18 else 10
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, orbShadowPaint)

        val (cTop, cBot) = presetGlassColors(highlighted = false, dimAlphaFactor = 1f)
        glassFillPaint.shader = LinearGradient(
            rect.left, rect.top,
            rect.right, rect.bottom,
            cTop,
            cBot,
            Shader.TileMode.CLAMP,
        )
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, glassFillPaint)
        glassFillPaint.shader = null

        if (glassStyle.strokeStyle != OverlayStrokeStyle.NONE) {
            val intensity = when (glassStyle.strokeStyle) {
                OverlayStrokeStyle.SMALL -> 0.72f
                OverlayStrokeStyle.MIDDLE -> 0.95f
                OverlayStrokeStyle.BIG -> 1.0f
                OverlayStrokeStyle.NONE -> 0f
            }
            rimStrokePaint.shader = LinearGradient(
                rect.left, rect.top,
                rect.right, rect.bottom,
                intArrayOf(
                    Color.argb(((if (isDark) 185 else 245) * intensity).toInt(), 255, 255, 255),
                    Color.argb(((if (isDark) 40 else 80) * intensity).toInt(), 255, 255, 255),
                    Color.argb(((if (isDark) 105 else 185) * intensity).toInt(), 255, 255, 255),
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP,
            )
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
            val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()

            if (dist < innerZoneRadius) {
                return PointerEvalResult(PiePointerZone.CENTER_QUICK_SEARCH, -1)
            }
            if (dist > outerActiveRadius) {
                return PointerEvalResult(PiePointerZone.CANCEL_OUT_OF_RANGE, -1)
            }

            val targetRing = if (secondaryOrbitRadius != null) {
                val mid = (primaryOrbitRadius + secondaryOrbitRadius) * 0.5f
                val currentRing = orbs.firstOrNull { it.index == currentSelectedIndex }?.ring
                val threshold = when (currentRing) {
                    0 -> mid + hysteresisPx
                    1 -> mid - hysteresisPx
                    else -> mid
                }
                if (dist >= threshold) 1 else 0
            } else {
                0
            }
            val candidates = orbs.filter { it.ring == targetRing }.ifEmpty { orbs }

            val directHit = candidates.minByOrNull { orb ->
                hypot((localX - orb.cx).toDouble(), (localY - orb.cy).toDouble()).toFloat()
            }?.takeIf { orb ->
                hypot((localX - orb.cx).toDouble(), (localY - orb.cy).toDouble()).toFloat() <= orbRadius * 1.15f
            }
            if (directHit != null) {
                return PointerEvalResult(PiePointerZone.SLOT, directHit.index)
            }

            val pointerDeg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
            var bestIdx = -1
            var bestAngleDiff = Float.MAX_VALUE
            for (orb in candidates) {
                val diff = abs(normalizeAngleDeg(pointerDeg - orb.angleDeg))
                if (diff < bestAngleDiff) {
                    bestAngleDiff = diff
                    bestIdx = orb.index
                }
            }
            val maxAngleDiff = (sweepTotalDeg / candidates.size.coerceAtLeast(1) * 0.65f).coerceIn(22f, 38f)
            return if (bestIdx >= 0 && bestAngleDiff <= maxAngleDiff) {
                PointerEvalResult(PiePointerZone.SLOT, bestIdx)
            } else {
                PointerEvalResult(PiePointerZone.CANCEL_OUT_OF_RANGE, -1)
            }
        }
    }
}
