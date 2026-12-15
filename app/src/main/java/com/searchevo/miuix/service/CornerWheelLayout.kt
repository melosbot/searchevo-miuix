package com.searchevo.miuix.service

import com.searchevo.miuix.service.PieWheelOverlayView.OrbLayout
import com.searchevo.miuix.service.PieWheelOverlayView.PiePointerZone
import com.searchevo.miuix.service.PieWheelOverlayView.PointerEvalResult
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin

/** Fixed screen targets, independent of where the finger landed on the L. */
internal class CornerWheelLayout(
    width: Int,
    height: Int,
    count: Int,
    density: Float,
    firstRadius: Float,
    diameter: Float,
) {
    private val halfSize = diameter / 2f
    private val revealDistance = 75f * density
    private val minSearchDistance = 30f * density
    private val maxSearchDistance = 175f * density
    val left: List<OrbLayout>
    val right: List<OrbLayout>

    init {
        val slots = ArrayList<OrbLayout>(count)
        val step = diameter + MIN_SAME_RING_GAP_DP * density
        val inset = halfSize + step / 2f
        var radius = firstRadius
        var ring = 0
        while (slots.size < count) {
            val edgeAngle = asin(EDGE_INSET_DP * density / radius)
            val sweep = PI / 2 - 2 * edgeAngle
            val capacity = (radius * sweep / step).toInt().coerceAtLeast(1)
            // Leave unused positions empty instead of re-spacing existing targets after an edit.
            repeat(minOf(capacity, count - slots.size)) { position ->
                val angle = edgeAngle + sweep * (position + 0.5) / capacity
                slots += OrbLayout(
                    index = slots.size,
                    ring = ring,
                    cx = inset + radius * cos(angle).toFloat(),
                    cy = height - inset - radius * sin(angle).toFloat(),
                    angleDeg = -Math.toDegrees(angle).toFloat(),
                    radius = radius,
                )
            }
            radius += diameter + RING_RADIAL_GAP_DP * density
            ring++
        }
        // Keep the whole fan together; compress spacing only when shifting would clip the other end.
        val extent = slots.maxOfOrNull { maxOf(it.cx, height - it.cy) } ?: 0f
        val limit = minOf(width, height) - halfSize
        left = if (extent <= limit) slots else {
            val nearest = slots.minOf { minOf(it.cx, height - it.cy) }
            val scale = ((limit - halfSize) / (extent - nearest)).coerceIn(0f, 1f)
            fun fit(value: Float) = limit - (extent - value) * scale
            slots.map { it.copy(cx = fit(it.cx), cy = height - fit(height - it.cy)) }
        }
        right = left.map { it.copy(cx = width - it.cx) }
    }

    fun opacity(distance: Float): Float = (distance / revealDistance).coerceIn(0f, 1f)

    fun evaluate(orbs: List<OrbLayout>, x: Float, y: Float, distance: Float): PointerEvalResult {
        val hit = orbs.firstOrNull { abs(x - it.cx) <= halfSize && abs(y - it.cy) <= halfSize }
        return when {
            hit != null -> PointerEvalResult(PiePointerZone.SLOT, hit.index)
            distance > minSearchDistance && distance < maxSearchDistance -> PointerEvalResult(PiePointerZone.CENTER_QUICK_SEARCH, -1)
            else -> PointerEvalResult(PiePointerZone.CANCEL_OUT_OF_RANGE, -1)
        }
    }

    companion object {
        /** Keeps 3-5 two-ring split at default 54dp orb / 156dp radius (cliff is 15.51dp). */
        internal const val MIN_SAME_RING_GAP_DP = 12f
        /** Radial clear gap between inner and outer rings so selected orbs and labels do not touch. */
        internal const val RING_RADIAL_GAP_DP = 24f
        private const val EDGE_INSET_DP = 10f
    }
}
