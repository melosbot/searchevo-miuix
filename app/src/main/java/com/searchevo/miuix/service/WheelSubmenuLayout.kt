package com.searchevo.miuix.service

import com.searchevo.miuix.service.PieWheelOverlayView.OrbLayout
import com.searchevo.miuix.service.PieWheelOverlayView.PiePointerZone
import com.searchevo.miuix.service.PieWheelOverlayView.PointerEvalResult
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

internal data class SubmenuLayoutResult(
    val orbs: List<OrbLayout>,
    val childDiameter: Float,
)

/**
 * Pure radial layout for Level-2 submenu items fanned around the held entry orb.
 * Automatically faces available on-screen space, splits into multi-arc tiers when crowded,
 * and compacts slightly on narrow/large-orb edge cases so 2..8 children always fit on-screen.
 */
internal object WheelSubmenuLayout {

    private data class ArcSpan(val startRad: Double, val sweepRad: Double)

    private data class LayoutTier(
        val orbScale: Float,
        val chordGapDp: Float,
        val radialGapDp: Float,
        val maxRings: Int,
    )

    private val tiers = listOf(
        LayoutTier(orbScale = 1.00f, chordGapDp = 10f, radialGapDp = 14f, maxRings = 2),
        LayoutTier(orbScale = 0.90f, chordGapDp = 8f, radialGapDp = 11f, maxRings = 3),
        LayoutTier(orbScale = 0.80f, chordGapDp = 5f, radialGapDp = 8f, maxRings = 3),
    )

    fun compute(
        screenWidth: Int,
        screenHeight: Int,
        density: Float,
        entryCx: Float,
        entryCy: Float,
        entryDiameter: Float,
        count: Int,
    ): SubmenuLayoutResult {
        if (count <= 0 || screenWidth <= 0 || screenHeight <= 0) {
            return SubmenuLayoutResult(emptyList(), entryDiameter)
        }
        val entryRadius = entryDiameter / 2f
        val edgeMargin = 6f * density
        val capsuleBottom = maxOf(screenHeight * 0.10f, 54f * density) + 46f * density

        for (tier in tiers) {
            val childDiameter = entryDiameter * tier.orbScale
            val childRadius = childDiameter / 2f
            val safeLeft = childRadius + edgeMargin
            val safeRight = (screenWidth - childRadius - edgeMargin).coerceAtLeast(safeLeft)
            val safeBottom = (screenHeight - childRadius - edgeMargin).coerceAtLeast(childRadius)
            val safeTop = minOf(capsuleBottom + childRadius, safeBottom).coerceAtLeast(childRadius + edgeMargin)
            val vcx = entryCx.coerceIn(safeLeft, safeRight)
            val vcy = entryCy.coerceIn(safeTop, safeBottom)

            val placed = tryPlaceInTier(
                count = count,
                vcx = vcx,
                vcy = vcy,
                entryCx = entryCx,
                entryCy = entryCy,
                entryRadius = entryRadius,
                childDiameter = childDiameter,
                childRadius = childRadius,
                safeLeft = safeLeft,
                safeRight = safeRight,
                safeTop = safeTop,
                safeBottom = safeBottom,
                screenWidth = screenWidth,
                screenHeight = screenHeight,
                density = density,
                tier = tier,
            )
            if (placed != null) {
                return SubmenuLayoutResult(placed, childDiameter)
            }
        }

        // Guaranteed on-screen fallback even on extreme synthetic viewport dimensions.
        val childDiameter = entryDiameter * 0.78f
        val childRadius = childDiameter / 2f
        val safeLeft = childRadius + edgeMargin
        val safeRight = (screenWidth - childRadius - edgeMargin).coerceAtLeast(safeLeft)
        val safeTop = (childRadius + edgeMargin).coerceAtMost((screenHeight - childRadius).coerceAtLeast(childRadius))
        val safeBottom = (screenHeight - childRadius - edgeMargin).coerceAtLeast(safeTop)
        val vcx = entryCx.coerceIn(safeLeft, safeRight)
        val vcy = entryCy.coerceIn(safeTop, safeBottom)
        val towardCenter = atan2((screenHeight * 0.5f - vcy).toDouble(), (screenWidth * 0.5f - vcx).toDouble())
        val baseRadius = entryRadius + childRadius + 8f * density
        val orbs = List(count) { idx ->
            val ring = idx / 4
            val posInRing = idx % 4
            val ringTotal = minOf(4, count - ring * 4)
            val r = baseRadius + ring * (childDiameter + 6f * density)
            val span = (ringTotal - 1) * 0.65
            val angle = towardCenter - span / 2.0 + posInRing * 0.65
            val cx = (vcx + (cos(angle) * r).toFloat()).coerceIn(safeLeft, safeRight)
            val cy = (vcy + (sin(angle) * r).toFloat()).coerceIn(safeTop, safeBottom)
            OrbLayout(
                index = idx,
                ring = ring,
                cx = cx,
                cy = cy,
                angleDeg = Math.toDegrees(angle).toFloat(),
                radius = r,
            )
        }
        return SubmenuLayoutResult(orbs, childDiameter)
    }

    private fun tryPlaceInTier(
        count: Int,
        vcx: Float,
        vcy: Float,
        entryCx: Float,
        entryCy: Float,
        entryRadius: Float,
        childDiameter: Float,
        childRadius: Float,
        safeLeft: Float,
        safeRight: Float,
        safeTop: Float,
        safeBottom: Float,
        screenWidth: Int,
        screenHeight: Int,
        density: Float,
        tier: LayoutTier,
    ): List<OrbLayout>? {
        val minChord = childDiameter + tier.chordGapDp * density
        val minEntryClearance = entryRadius + childRadius + 5f * density
        val baseRadius = entryRadius + childRadius + tier.radialGapDp * density
        val ringStep = childDiameter + tier.radialGapDp * density

        val ringArcs = ArrayList<Triple<Float, ArcSpan, Int>>(tier.maxRings)
        var totalCap = 0
        for (ring in 0 until tier.maxRings) {
            val r = baseRadius + ring * ringStep
            val arc = findLongestValidArc(
                vcx = vcx,
                vcy = vcy,
                entryCx = entryCx,
                entryCy = entryCy,
                radius = r,
                minEntryClearance = minEntryClearance,
                safeLeft = safeLeft,
                safeRight = safeRight,
                safeTop = safeTop,
                safeBottom = safeBottom,
            ) ?: continue
            val cap = arcCapacity(r, arc.sweepRad, minChord)
            if (cap <= 0) continue
            ringArcs += Triple(r, arc, cap)
            totalCap += cap
            if (totalCap >= count) break
        }
        if (totalCap < count) return null

        val result = ArrayList<OrbLayout>(count)
        val towardCenter = atan2((screenHeight * 0.5f - vcy).toDouble(), (screenWidth * 0.5f - vcx).toDouble())
        var remaining = count
        ringArcs.forEachIndexed { ringIdx, (radius, arc, cap) ->
            if (remaining <= 0) return@forEachIndexed
            val take = minOf(cap, remaining)
            val isFullCircle = arc.sweepRad >= 2.0 * PI - 0.04
            val minStepAngle = angularStepForChord(radius, minChord)
            val comfortableStep = maxOf(minStepAngle * 1.12, angularStepForChord(radius, minChord + 4f * density))

            if (isFullCircle) {
                val step = 2.0 * PI / take
                // Center the arc symmetrically around the direction toward screen center.
                val start = towardCenter - step * (take - 1) / 2.0
                repeat(take) { i ->
                    val angle = start + step * i
                    result += OrbLayout(
                        index = result.size,
                        ring = ringIdx,
                        cx = vcx + (cos(angle) * radius).toFloat(),
                        cy = vcy + (sin(angle) * radius).toFloat(),
                        angleDeg = Math.toDegrees(angle).toFloat(),
                        radius = radius,
                    )
                }
            } else {
                val bisector = arc.startRad + arc.sweepRad / 2.0
                val maxSpan = arc.sweepRad
                val desiredStep = if (take <= 1) 0.0 else minOf(comfortableStep, maxSpan / (take - 1))
                val actualSpan = desiredStep * (take - 1)
                val start = bisector - actualSpan / 2.0
                repeat(take) { i ->
                    val angle = start + desiredStep * i
                    result += OrbLayout(
                        index = result.size,
                        ring = ringIdx,
                        cx = vcx + (cos(angle) * radius).toFloat(),
                        cy = vcy + (sin(angle) * radius).toFloat(),
                        angleDeg = Math.toDegrees(angle).toFloat(),
                        radius = radius,
                    )
                }
            }
            remaining -= take
        }
        return result
    }

    private fun findLongestValidArc(
        vcx: Float,
        vcy: Float,
        entryCx: Float,
        entryCy: Float,
        radius: Float,
        minEntryClearance: Float,
        safeLeft: Float,
        safeRight: Float,
        safeTop: Float,
        safeBottom: Float,
    ): ArcSpan? {
        val samples = 180
        val stepRad = 2.0 * PI / samples
        val valid = BooleanArray(samples)
        var validCount = 0
        for (i in 0 until samples) {
            val angle = -PI + i * stepRad
            val x = vcx + (cos(angle) * radius).toFloat()
            val y = vcy + (sin(angle) * radius).toFloat()
            val inBounds = x in safeLeft..safeRight && y in safeTop..safeBottom
            val clearOfEntry = hypot((x - entryCx).toDouble(), (y - entryCy).toDouble()).toFloat() >= minEntryClearance
            if (inBounds && clearOfEntry) {
                valid[i] = true
                validCount++
            }
        }
        if (validCount == 0) return null
        if (validCount == samples) return ArcSpan(startRad = -PI, sweepRad = 2.0 * PI)

        // Find longest contiguous run across the circular sample array.
        var bestStart = -1
        var bestLen = 0
        var runStart = -1
        var runLen = 0
        for (k in 0 until samples * 2) {
            val idx = k % samples
            if (valid[idx]) {
                if (runStart == -1) runStart = k
                runLen++
                if (runLen > bestLen) {
                    bestLen = runLen.coerceAtMost(samples)
                    bestStart = runStart
                }
            } else {
                runStart = -1
                runLen = 0
            }
        }
        if (bestStart < 0 || bestLen <= 0) return null
        val startAngle = -PI + (bestStart % samples) * stepRad
        val sweep = ((bestLen - 1).coerceAtLeast(0)) * stepRad
        return ArcSpan(startRad = startAngle, sweepRad = sweep)
    }

    private fun angularStepForChord(radius: Float, chord: Float): Double {
        val ratio = (chord / (2.0 * radius)).coerceIn(0.02, 0.99)
        return 2.0 * asin(ratio)
    }

    private fun arcCapacity(radius: Float, sweepRad: Double, minChord: Float): Int {
        if (radius <= 0f) return 0
        val stepAngle = angularStepForChord(radius, minChord)
        if (stepAngle <= 0.0) return 0
        return if (sweepRad >= 2.0 * PI - 0.04) {
            (2.0 * PI / stepAngle).toInt().coerceAtLeast(1)
        } else {
            (sweepRad / stepAngle).toInt() + 1
        }
    }

    fun evaluate(
        layout: SubmenuLayoutResult,
        entryCx: Float,
        entryCy: Float,
        entryRadius: Float,
        originX: Float,
        originY: Float,
        armDistancePx: Float,
        x: Float,
        y: Float,
    ): PointerEvalResult {
        if (layout.orbs.isEmpty()) return PointerEvalResult(PiePointerZone.CANCEL_OUT_OF_RANGE, -1)

        // 1. Origin deadzone prevents accidental instant trigger right after expansion.
        if (hypot((x - originX).toDouble(), (y - originY).toDouble()).toFloat() < armDistancePx) {
            return PointerEvalResult(PiePointerZone.CANCEL_OUT_OF_RANGE, -1)
        }

        // 2. Entry orb body acts strictly as a visual anchor and cancel zone in Level 2.
        if (hypot((x - entryCx).toDouble(), (y - entryCy).toDouble()).toFloat() <= entryRadius) {
            return PointerEvalResult(PiePointerZone.CANCEL_OUT_OF_RANGE, -1)
        }

        // 3. Direct orb hit on child slots (no center quick search in Level 2).
        val hitRadius = (layout.childDiameter / 2f) * 1.22f
        val best = layout.orbs.minByOrNull { orb ->
            hypot((x - orb.cx).toDouble(), (y - orb.cy).toDouble()).toFloat()
        }?.takeIf { orb ->
            hypot((x - orb.cx).toDouble(), (y - orb.cy).toDouble()).toFloat() <= hitRadius
        }

        return if (best != null) {
            PointerEvalResult(PiePointerZone.SLOT, best.index)
        } else {
            PointerEvalResult(PiePointerZone.CANCEL_OUT_OF_RANGE, -1)
        }
    }
}
