package com.searchevo.miuix.service

import com.searchevo.miuix.data.WheelSlotItem
import com.searchevo.miuix.service.PieWheelOverlayView.OrbLayout
import com.searchevo.miuix.service.PieWheelOverlayView.PiePointerZone
import com.searchevo.miuix.service.PieWheelOverlayView.PointerEvalResult
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.max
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
        val sameGap = MIN_SAME_RING_GAP_DP * density
        val radialGap = RING_RADIAL_GAP_DP * density
        val edgeInset = EDGE_INSET_DP * density
        val inset = halfSize + (diameter + INSET_EXTRA_GAP_DP * density) / 2f

        // Reserve fixed angles for future entries, so adding a slot doesn't move its neighbours.
        val firstTwo = INNER_RING_CAPACITY + OUTER_RING_CAPACITY
        val ringCapacities = buildList {
            if (count > 0) add(minOf(count, INNER_RING_CAPACITY))
            if (count > INNER_RING_CAPACITY) add(OUTER_RING_CAPACITY)
            if (count > firstTwo) add(WheelSlotItem.MAX_WHEEL_SLOTS - firstTwo)
        }

        fun minRadiusFor(capacity: Int, base: Float): Float {
            if (capacity <= 1) return base
            var r = max(base, diameter)
            repeat(8) {
                val edgeAngle = asin((edgeInset / r).coerceIn(0f, 0.45f).toDouble())
                val sweep = PI / 2.0 - 2.0 * edgeAngle
                val sinHalfStep = sin(sweep / (2.0 * capacity)).coerceAtLeast(0.05)
                val needed = ((diameter + sameGap) / (2.0 * sinHalfStep)).toFloat()
                if (needed > r) r = needed
            }
            return r
        }

        var radius = firstRadius
        ringCapacities.forEachIndexed { ring, capacity ->
            radius = when (ring) {
                0 -> minRadiusFor(capacity, firstRadius)
                1 -> minRadiusFor(capacity, radius + diameter + radialGap)
                else -> radius + diameter + sameGap
            }
            // Keep the third ring around the diagonal, away from the far edges of a phone.
            val edgeAngle = if (ring == 2) Math.toRadians(17.0)
            else asin((edgeInset / radius).coerceIn(0f, 0.45f).toDouble())
            val sweep = PI / 2.0 - 2.0 * edgeAngle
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
        // On a narrow screen two touch boxes can overlap. Resolve by distance, never by slot order.
        var hit: OrbLayout? = null
        var best = Float.POSITIVE_INFINITY
        for (orb in orbs) {
            val dx = x - orb.cx
            val dy = y - orb.cy
            if (abs(dx) > halfSize || abs(dy) > halfSize) continue
            val distanceSquared = dx * dx + dy * dy
            if (distanceSquared < best) {
                best = distanceSquared
                hit = orb
            }
        }
        return when {
            hit != null -> PointerEvalResult(PiePointerZone.SLOT, hit.index)
            distance > minSearchDistance && distance < maxSearchDistance -> PointerEvalResult(PiePointerZone.CENTER_QUICK_SEARCH, -1)
            else -> PointerEvalResult(PiePointerZone.CANCEL_OUT_OF_RANGE, -1)
        }
    }

    companion object {
        internal const val INNER_RING_CAPACITY = 3
        internal const val OUTER_RING_CAPACITY = 5
        internal const val MIN_SAME_RING_GAP_DP = 12f
        internal const val RING_RADIAL_GAP_DP = 24f
        private const val INSET_EXTRA_GAP_DP = 6f
        private const val EDGE_INSET_DP = 10f
    }
}
