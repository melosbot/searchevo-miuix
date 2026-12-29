package com.searchevo.miuix.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

class WheelSubmenuLayoutTest {

    @Test
    fun `two to eight children fit on screen and remain targetable across widths, densities, and orb sizes`() {
        val widths = listOf(280, 320, 400)
        val densities = listOf(1f, 2.75f, 3f)
        val diametersDp = listOf(42f, 54f, 68f)

        for (widthDp in widths) {
            for (density in densities) {
                val widthPx = (widthDp * density).toInt()
                val heightPx = (780 * density).toInt()
                for (diamDp in diametersDp) {
                    val diameterPx = diamDp * density
                    val entryPoints = listOf(
                        // Bottom-left corner inner & outer orbs, bottom-right, mid-left, top-edge side orb
                        (widthDp * 0.25f) * density to (heightPx - 140f * density),
                        (widthDp - diamDp / 2f) * density to (heightPx - 120f * density),
                        (diamDp / 2f) * density to (heightPx * 0.5f),
                        (diamDp / 2f) * density to (-10f * density), // off-screen side-wheel entry orb
                    )
                    for ((entryCx, entryCy) in entryPoints) {
                        for (count in listOf(2, 4, 6, 8)) {
                            val layout = WheelSubmenuLayout.compute(
                                screenWidth = widthPx,
                                screenHeight = heightPx,
                                density = density,
                                entryCx = entryCx,
                                entryCy = entryCy,
                                entryDiameter = diameterPx,
                                count = count,
                            )
                            assertEquals(count, layout.orbs.size)
                            val childHalf = layout.childDiameter / 2f
                            for (orb in layout.orbs) {
                                assertTrue(
                                    "child x out of bounds: w=$widthDp d=$diamDp count=$count cx=${orb.cx}",
                                    orb.cx in (childHalf - 1f)..(widthPx - childHalf + 1f),
                                )
                                assertTrue(
                                    "child y out of bounds: w=$widthDp d=$diamDp count=$count cy=${orb.cy}",
                                    orb.cy in (childHalf - 1f)..(heightPx - childHalf + 1f),
                                )
                                val eval = WheelSubmenuLayout.evaluate(
                                    layout = layout,
                                    entryCx = entryCx,
                                    entryCy = entryCy,
                                    entryRadius = diameterPx / 2f,
                                    originX = entryCx,
                                    originY = entryCy,
                                    armDistancePx = 16f * density,
                                    x = orb.cx,
                                    y = orb.cy,
                                )
                                assertEquals(PieWheelOverlayView.PiePointerZone.SLOT, eval.zone)
                                assertEquals(orb.index, eval.index)
                            }
                        }
                    }
                }
            }
        }
    }

    @Test
    fun `every new corner target can open eight distinct children on a narrow screen`() {
        for (width in listOf(280, 320, 393)) for (size in listOf(42f, 54f, 68f)) {
            val layout = CornerWheelLayout(width, 640, 12, 1f, 156f, size)
            val diameter = layout.left.fittedDiameter(size)
            for (orb in layout.left.drop(8)) {
                val sub = WheelSubmenuLayout.compute(width, 640, 1f, orb.cx, orb.cy, diameter, 8)
                assertEquals(8, sub.orbs.size)
                for (child in sub.orbs) {
                    val hit = WheelSubmenuLayout.evaluate(
                        sub, orb.cx, orb.cy, diameter / 2f, orb.cx, orb.cy, 16f, child.cx, child.cy,
                    )
                    assertEquals(child.index, hit.index)
                }
            }
        }
    }

    @Test
    fun `origin deadzone, entry orb body, and blank areas always cancel and never return center quick search`() {
        val layout = WheelSubmenuLayout.compute(
            screenWidth = 400,
            screenHeight = 800,
            density = 1f,
            entryCx = 160f,
            entryCy = 640f,
            entryDiameter = 54f,
            count = 5,
        )
        // Origin deadzone (< 16dp)
        val atOrigin = WheelSubmenuLayout.evaluate(layout, 160f, 640f, 27f, 165f, 640f, 16f, 175f, 640f)
        assertEquals(PieWheelOverlayView.PiePointerZone.CANCEL_OUT_OF_RANGE, atOrigin.zone)
        assertEquals(-1, atOrigin.index)

        // Entry orb body outside origin deadzone (e.g., origin was near edge of entry orb)
        val onEntry = WheelSubmenuLayout.evaluate(layout, 160f, 640f, 27f, 185f, 640f, 16f, 155f, 640f)
        assertEquals(PieWheelOverlayView.PiePointerZone.CANCEL_OUT_OF_RANGE, onEntry.zone)
        assertEquals(-1, onEntry.index)

        // Blank area (including old corner quick-search hub at (75, 725))
        val atHub = WheelSubmenuLayout.evaluate(layout, 160f, 640f, 27f, 160f, 640f, 16f, 75f, 725f)
        assertEquals(PieWheelOverlayView.PiePointerZone.CANCEL_OUT_OF_RANGE, atHub.zone)
        assertNotEquals(PieWheelOverlayView.PiePointerZone.CENTER_QUICK_SEARCH, atHub.zone)

        // Every child is separated from the entry orb center
        for (orb in layout.orbs) {
            assertTrue(hypot(orb.cx - 160f, orb.cy - 640f) >= 27f + layout.childDiameter / 2f)
        }
    }

    @Test
    fun `children never expand onto the inner thumb side toward the corner or side anchor`() {
        val width = 393
        val height = 850
        val cornerLayout = CornerWheelLayout(width, height, 8, 1f, 156f, 54f)
        val cases = listOf(
            Triple(cornerLayout.left, 0f, height.toFloat()),
            Triple(cornerLayout.right, width.toFloat(), height.toFloat()),
        )
        val minClearDeg = 60.0
        for ((orbs, originX, originY) in cases) {
            for (entry in orbs) {
                val approach = WheelSubmenuLayout.computeApproachAngle(entry.cx, entry.cy, originX, originY, width, height)
                val backAngle = approach + PI
                for (count in listOf(2, 4, 6, 8)) {
                    val sub = WheelSubmenuLayout.compute(
                        screenWidth = width,
                        screenHeight = height,
                        density = 1f,
                        entryCx = entry.cx,
                        entryCy = entry.cy,
                        entryDiameter = 54f,
                        count = count,
                        originRefX = originX,
                        originRefY = originY,
                    )
                    assertEquals(count, sub.orbs.size)
                    for (child in sub.orbs) {
                        val childAngle = atan2((child.cy - entry.cy).toDouble(), (child.cx - entry.cx).toDouble())
                        val degFromInner = Math.toDegrees(abs(WheelSubmenuLayout.normalizedAngleDiff(childAngle, backAngle)))
                        assertTrue(
                            "child ${child.index} landed on inner thumb side ($degFromInner deg from back) for entry=${entry.index} count=$count",
                            degFromInner >= minClearDeg,
                        )
                    }
                }
            }
        }
    }

    @Test
    fun `children maintain generous edge clearance from parent orb and neutral anti-misclick buffer`() {
        val width = 393
        val height = 850
        val entryDiameter = 54f
        val entryRadius = entryDiameter / 2f
        val cornerLayout = CornerWheelLayout(width, height, 8, 1f, 156f, entryDiameter)
        for (entry in cornerLayout.left) {
            val sub = WheelSubmenuLayout.compute(
                screenWidth = width,
                screenHeight = height,
                density = 1f,
                entryCx = entry.cx,
                entryCy = entry.cy,
                entryDiameter = entryDiameter,
                count = 5,
                originRefX = 0f,
                originRefY = height.toFloat(),
            )
            val childRadius = sub.childDiameter / 2f
            for (child in sub.orbs) {
                val dist = hypot(child.cx - entry.cx, child.cy - entry.cy)
                val edgeGap = dist - entryRadius - childRadius
                assertTrue(
                    "edgeGap too tight ($edgeGap dp) for entry=${entry.index} child=${child.index}",
                    edgeGap >= 24f,
                )
            }
            // Midpoint between parent edge and nearest child edge must remain a safe neutral cancel zone.
            val nearest = sub.orbs.minBy { hypot(it.cx - entry.cx, it.cy - entry.cy) }
            val dx = nearest.cx - entry.cx
            val dy = nearest.cy - entry.cy
            val dist = hypot(dx, dy)
            val probeDist = entryRadius + (dist - entryRadius - childRadius) * 0.45f
            val probeX = entry.cx + dx / dist * probeDist
            val probeY = entry.cy + dy / dist * probeDist
            val eval = WheelSubmenuLayout.evaluate(
                layout = sub,
                entryCx = entry.cx,
                entryCy = entry.cy,
                entryRadius = entryRadius,
                originX = entry.cx,
                originY = entry.cy,
                armDistancePx = 22f,
                x = probeX,
                y = probeY,
            )
            assertEquals(PieWheelOverlayView.PiePointerZone.CANCEL_OUT_OF_RANGE, eval.zone)
        }
    }
}
