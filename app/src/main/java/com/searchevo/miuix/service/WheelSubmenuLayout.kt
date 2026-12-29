package com.searchevo.miuix.service

import com.searchevo.miuix.service.PieWheelOverlayView.OrbLayout
import com.searchevo.miuix.service.PieWheelOverlayView.PiePointerZone
import com.searchevo.miuix.service.PieWheelOverlayView.PointerEvalResult
import kotlin.math.PI
import kotlin.math.abs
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
 * Excludes the inner thumb-approach side (between the wheel origin/corner and the held orb)
 * so children expand outward/laterally away from the finger, never underneath the thumb.
 */
internal object WheelSubmenuLayout {

    internal const val DEFAULT_INNER_EXCLUDE_HALF_DEG = 65.0
    internal const val ENTRY_CANCEL_RADIUS_SCALE = 1.15f
    internal const val CHILD_HIT_RADIUS_SCALE = 1.12f

    private data class ArcSpan(val startRad: Double, val sweepRad: Double)

    private data class LayoutTier(
        val orbScale: Float,
        val chordGapDp: Float,
        val firstRingGapDp: Float,
        val ringGapDp: Float,
        val maxRings: Int,
        val forbidInnerHalfDeg: Double,
    )

    private val tiers = listOf(
        LayoutTier(orbScale = 1.00f, chordGapDp = 12f, firstRingGapDp = 28f, ringGapDp = 14f, maxRings = 2, forbidInnerHalfDeg = DEFAULT_INNER_EXCLUDE_HALF_DEG),
        LayoutTier(orbScale = 0.90f, chordGapDp = 9f, firstRingGapDp = 24f, ringGapDp = 12f, maxRings = 3, forbidInnerHalfDeg = DEFAULT_INNER_EXCLUDE_HALF_DEG),
        LayoutTier(orbScale = 0.80f, chordGapDp = 6f, firstRingGapDp = 18f, ringGapDp = 10f, maxRings = 3, forbidInnerHalfDeg = 45.0),
        LayoutTier(orbScale = 0.80f, chordGapDp = 5f, firstRingGapDp = 16f, ringGapDp = 8f, maxRings = 3, forbidInnerHalfDeg = 0.0),
    )

    fun compute(
        screenWidth: Int,
        screenHeight: Int,
        density: Float,
        entryCx: Float,
        entryCy: Float,
        entryDiameter: Float,
        count: Int,
        originRefX: Float = 0f,
        originRefY: Float = screenHeight.toFloat(),
    ): SubmenuLayoutResult {
        if (count <= 0 || screenWidth <= 0 || screenHeight <= 0) {
            return SubmenuLayoutResult(emptyList(), entryDiameter)
        }
        val entryRadius = entryDiameter / 2f
        val edgeMargin = 6f * density
        val capsuleBottom = maxOf(screenHeight * 0.10f, 54f * density) + 46f * density
        val approachAngle = computeApproachAngle(entryCx, entryCy, originRefX, originRefY, screenWidth, screenHeight)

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
                approachAngle = approachAngle,
                density = density,
                tier = tier,
            )
            if (placed != null) {
                return SubmenuLayoutResult(placed, childDiameter)
            }
        }

        // Guaranteed on-screen fallback biased outward along approachAngle.
        val childDiameter = entryDiameter * 0.78f
        val childRadius = childDiameter / 2f
        val safeLeft = childRadius + edgeMargin
        val safeRight = (screenWidth - childRadius - edgeMargin).coerceAtLeast(safeLeft)
        val safeTop = (childRadius + edgeMargin).coerceAtMost((screenHeight - childRadius).coerceAtLeast(childRadius))
        val safeBottom = (screenHeight - childRadius - edgeMargin).coerceAtLeast(safeTop)
        val vcx = entryCx.coerceIn(safeLeft, safeRight)
        val vcy = entryCy.coerceIn(safeTop, safeBottom)
        val baseRadius = entryRadius + childRadius + 16f * density
        val orbs = List(count) { idx ->
            val ring = idx / 4
            val posInRing = idx % 4
            val ringTotal = minOf(4, count - ring * 4)
            val r = baseRadius + ring * (childDiameter + 8f * density)
            val span = (ringTotal - 1) * 0.60
            val angle = approachAngle - span / 2.0 + posInRing * 0.60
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

    internal fun computeApproachAngle(
        entryCx: Float,
        entryCy: Float,
        originRefX: Float,
        originRefY: Float,
        screenWidth: Int,
        screenHeight: Int,
    ): Double {
        val dx = (entryCx - originRefX).toDouble()
        val dy = (entryCy - originRefY).toDouble()
        return if (hypot(dx, dy) > 1.0) {
            atan2(dy, dx)
        } else {
            atan2((screenHeight * 0.5f - entryCy).toDouble(), (screenWidth * 0.5f - entryCx).toDouble())
        }
    }

    internal fun normalizedAngleDiff(a: Double, b: Double): Double {
        var d = (a - b) % (2.0 * PI)
        if (d > PI) d -= 2.0 * PI
        if (d < -PI) d += 2.0 * PI
        return d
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
        approachAngle: Double,
        density: Float,
        tier: LayoutTier,
    ): List<OrbLayout>? {
        val minChord = childDiameter + tier.chordGapDp * density
        val minEntryClearance = entryRadius + childRadius + (tier.firstRingGapDp * 0.65f).coerceAtLeast(10f) * density
        val baseRadius = entryRadius + childRadius + tier.firstRingGapDp * density
        val ringStep = childDiameter + tier.ringGapDp * density
        val forbidBackAngle = approachAngle + PI
        val forbidHalfRad = Math.toRadians(tier.forbidInnerHalfDeg)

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
                forbidBackAngle = forbidBackAngle,
                forbidHalfRad = forbidHalfRad,
            ) ?: continue
            val cap = arcCapacity(r, arc.sweepRad, minChord)
            if (cap <= 0) continue
            ringArcs += Triple(r, arc, cap)
            totalCap += cap
            if (totalCap >= count) break
        }
        if (totalCap < count) return null

        val result = ArrayList<OrbLayout>(count)
        var remaining = count
        ringArcs.forEachIndexed { ringIdx, (radius, arc, cap) ->
            if (remaining <= 0) return@forEachIndexed
            val take = minOf(cap, remaining)
            val minStepAngle = angularStepForChord(radius, minChord)
            val comfortableStep = maxOf(minStepAngle * 1.12, angularStepForChord(radius, minChord + 4f * density))
            val maxSpan = arc.sweepRad
            val desiredStep = if (take <= 1) 0.0 else minOf(comfortableStep, maxSpan / (take - 1))
            val actualSpan = desiredStep * (take - 1)

            // Prefer centering along the outward approach direction, clamped cleanly inside the valid arc.
            val arcMid = arc.startRad + arc.sweepRad / 2.0
            // A full arc has zero slack. Subtract once to avoid inverting the bounds by one ULP.
            val slack = (arc.sweepRad - actualSpan).coerceAtLeast(0.0) / 2.0
            val clampedCenter = arcMid + normalizedAngleDiff(approachAngle, arcMid).coerceIn(-slack, slack)
            val start = clampedCenter - actualSpan / 2.0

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
        forbidBackAngle: Double,
        forbidHalfRad: Double,
    ): ArcSpan? {
        val samples = 180
        val stepRad = 2.0 * PI / samples
        val valid = BooleanArray(samples)
        var validCount = 0
        for (i in 0 until samples) {
            val angle = -PI + i * stepRad
            // Exclude the inner cone pointing back toward the corner / edge under the user's thumb.
            if (abs(normalizedAngleDiff(angle, forbidBackAngle)) < forbidHalfRad) continue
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
        return (sweepRad / stepAngle).toInt() + 1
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
        val odx = x - originX
        val ody = y - originY
        if (odx * odx + ody * ody < armDistancePx * armDistancePx) {
            return PointerEvalResult(PiePointerZone.CANCEL_OUT_OF_RANGE, -1)
        }

        // 2. Entry orb body + slight buffer ring acts strictly as a visual anchor and cancel zone in Level 2.
        val edx = x - entryCx
        val edy = y - entryCy
        val entryCancelR = entryRadius * ENTRY_CANCEL_RADIUS_SCALE
        if (edx * edx + edy * edy <= entryCancelR * entryCancelR) {
            return PointerEvalResult(PiePointerZone.CANCEL_OUT_OF_RANGE, -1)
        }

        // 3. Direct orb hit on child slots (no center quick search in Level 2, zero-alloc loop).
        val hitRadius = (layout.childDiameter / 2f) * CHILD_HIT_RADIUS_SCALE
        val hitRadiusSq = hitRadius * hitRadius
        var bestIndex = -1
        var bestDistSq = Float.POSITIVE_INFINITY
        val orbs = layout.orbs
        for (i in orbs.indices) {
            val orb = orbs[i]
            val dx = x - orb.cx
            val dy = y - orb.cy
            val distSq = dx * dx + dy * dy
            if (distSq < bestDistSq) {
                bestDistSq = distSq
                bestIndex = orb.index
            }
        }

        return if (bestIndex >= 0 && bestDistSq <= hitRadiusSq) {
            PointerEvalResult(PiePointerZone.SLOT, bestIndex)
        } else {
            PointerEvalResult(PiePointerZone.CANCEL_OUT_OF_RANGE, -1)
        }
    }
}
