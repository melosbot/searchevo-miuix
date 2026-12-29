package com.searchevo.miuix.service

import com.searchevo.miuix.service.PieWheelOverlayView.OrbLayout
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Keep quick search centred on the gesture. Shorten each arc at the screen edges instead of
 * clamping individual icons (which would land several targets on top of each other). */
internal class SideWheelLayout(
    width: Int,
    height: Int,
    anchorX: Float,
    anchorY: Float,
    left: Boolean,
    count: Int,
    density: Float,
    desiredRadius: Float,
    centerRadius: Float,
    diameter: Float,
) {
    val orbs: List<OrbLayout>
    val primaryRadius: Float
    val secondaryRadius: Float?
    val bannerBelow = anchorY < height / 2f

    init {
        val margin = diameter * .59f + 16f * density
        val farEdge = (if (left) width - anchorX else anchorX) - margin
        val minRadius = centerRadius + diameter / 2f + 8f * density
        val preferred = maxOf(desiredRadius, minRadius + 14f * density).coerceAtMost(farEdge)
        val spacing = diameter + 12f * density
        // On portrait screens leave the status capsule at the end opposite the gesture.
        val bannerSpace = if (height >= width) maxOf(height * .1f, 54f * density) + 60f * density else 0f
        val top = margin + if (bannerBelow) 0f else bannerSpace
        val bottom = height - margin - if (bannerBelow) bannerSpace else 0f

        fun arc(radius: Float): Arc {
            fun limit(distance: Float) = asin((distance / radius).coerceIn(-1f, 1f).toDouble())
                .coerceIn(-HALF_SWEEP, HALF_SWEEP)
            val start = -limit(anchorY - top)
            return Arc(radius, start, limit(bottom - anchorY) - start)
        }

        val single = arc(preferred)
        val inner: Arc
        val outer: Arc?
        var innerCount = count
        if (count <= 1 || single.spacing(count) >= spacing) {
            inner = single
            outer = null
        } else {
            inner = arc(minOf(preferred, farEdge - spacing).coerceAtLeast(minRadius))
            outer = arc(minOf(farEdge, inner.radius + diameter + 36f * density))
            // Prefer the usual inner ring capacity. In a short arc balance both rings by chord length.
            var bestSpacing = 0f
            for (n in count - 1 downTo 1) {
                val gap = minOf(inner.spacing(n), outer.spacing(count - n))
                if (gap > bestSpacing) {
                    bestSpacing = gap
                    innerCount = n
                }
                if (gap >= spacing) break
            }
        }
        primaryRadius = inner.radius
        secondaryRadius = outer?.radius
        orbs = List(count) { index ->
            val isOuter = index >= innerCount
            val track = if (isOuter) checkNotNull(outer) else inner
            val fraction = if (isOuter) (index - innerCount + .5) / (count - innerCount) else (index + .5) / innerCount
            val angle = track.start + track.sweep * (if (left) fraction else 1.0 - fraction)
            val rad = if (left) angle else Math.PI - angle
            OrbLayout(
                index = index,
                ring = if (isOuter) 1 else 0,
                cx = anchorX + cos(rad).toFloat() * track.radius,
                cy = anchorY + sin(rad).toFloat() * track.radius,
                angleDeg = Math.toDegrees(rad).toFloat(),
                radius = track.radius,
            )
        }
    }

    private class Arc(val radius: Float, val start: Double, val sweep: Double) {
        fun spacing(count: Int) = if (count == 1) Float.MAX_VALUE else 2f * radius * sin(sweep / (2 * count)).toFloat()
    }

    companion object {
        const val SWEEP_DEG = 156f
        private val HALF_SWEEP = Math.toRadians(SWEEP_DEG / 2.0)
    }
}

/** Match the painted and selected size to the available gap, including the 18% selection zoom. */
internal fun List<OrbLayout>.fittedDiameter(requested: Float): Float {
    var size = requested
    for (i in indices) for (j in 0 until i) {
        val distance = hypot(this[i].cx - this[j].cx, this[i].cy - this[j].cy)
        size = minOf(size, distance / 1.12f)
    }
    return size
}
