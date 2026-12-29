package com.searchevo.miuix.service

import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CornerWheelLayoutTest {
    @Test
    fun `default eight-slot fan keeps 3-5 split with comfortable gaps and mirrored corners`() {
        for (density in listOf(1f, 2.75f, 3f)) {
            val width = (400 * density).toInt()
            val height = (800 * density).toInt()
            val diameter = 54f * density
            val firstRadius = 156f * density
            val layout = CornerWheelLayout(width, height, 8, density, firstRadius, diameter)

            val inner = layout.left.filter { it.ring == 0 }
            val outer = layout.left.filter { it.ring == 1 }
            assertEquals("inner ring should hold 3 slots", 3, inner.size)
            assertEquals("outer ring should hold 5 slots", 5, outer.size)

            // Radial gap between rings is diameter + 24dp.
            val radialGapDp = (outer.first().radius - inner.first().radius - diameter) / density
            assertEquals(CornerWheelLayout.RING_RADIAL_GAP_DP, radialGapDp, 0.01f)

            // Adjacent orbs on both rings maintain clear spacing even when one orb scales to 1.18x.
            for (ringOrbs in listOf(inner, outer)) {
                for (i in 0 until ringOrbs.lastIndex) {
                    val centerDistDp = hypot(
                        ringOrbs[i + 1].cx - ringOrbs[i].cx,
                        ringOrbs[i + 1].cy - ringOrbs[i].cy,
                    ) / density
                    assertTrue(
                        "adjacent gap too tight at density=$density: $centerDistDp dp",
                        centerDistDp >= 54f + 14f,
                    )
                }
            }

            // Every slot center targets itself symmetrically from left and right corners.
            for (index in 0 until 8) {
                val leftOrb = layout.left[index]
                val rightOrb = layout.right[index]
                assertEquals(width - leftOrb.cx, rightOrb.cx, 0.01f)
                assertEquals(leftOrb.cy, rightOrb.cy, 0.01f)
                val dist = hypot(leftOrb.cx, height - leftOrb.cy)
                assertEquals(index, layout.evaluate(layout.left, leftOrb.cx, leftOrb.cy, dist).index)
                assertEquals(index, layout.evaluate(layout.right, rightOrb.cx, rightOrb.cy, dist).index)
            }

            assertEquals(0.5f, layout.opacity(37.5f * density), 0.0001f)
            assertEquals(1f, layout.opacity(75f * density), 0f)
        }
    }

    @Test
    fun `third ring keeps existing positions on a phone and all twelve targets work on both corners`() {
        val eight = CornerWheelLayout(393, 850, 8, 1f, 156f, 54f)
        val full = CornerWheelLayout(393, 850, 12, 1f, 156f, 54f)
        for (count in 9..12) {
            val layout = CornerWheelLayout(393, 850, count, 1f, 156f, 54f)
            assertEquals(eight.left, layout.left.take(8))
            assertEquals(full.left.take(count), layout.left)
            assertEquals(count - 8, layout.left.count { it.ring == 2 })
        }
        for (width in listOf(280, 320, 360, 393)) for (diameter in listOf(42f, 54f, 68f)) {
            for (radius in listOf(110f, 156f, 240f)) {
                val layout = CornerWheelLayout(width, 640, 12, 1f, radius, diameter)
                for (orbs in listOf(layout.left, layout.right)) {
                    assertEquals(listOf(3, 5, 4), orbs.groupingBy { it.ring }.eachCount().values.toList())
                    for (orb in orbs) {
                        assertTrue(orb.cx in diameter / 2f..width - diameter / 2f)
                        assertTrue(orb.cy in diameter / 2f..640 - diameter / 2f)
                        assertEquals(orb.index, layout.evaluate(orbs, orb.cx, orb.cy, 200f).index)
                        val near = orbs.filterNot { it == orb }.minBy { hypot(it.cx - orb.cx, it.cy - orb.cy) }
                        val fraction = minOf(.30f, diameter * .49f / hypot(near.cx - orb.cx, near.cy - orb.cy))
                        val x = orb.cx + (near.cx - orb.cx) * fraction
                        val y = orb.cy + (near.cy - orb.cy) * fraction
                        assertEquals(orb.index, layout.evaluate(orbs, x, y, 200f).index)
                    }
                }
            }
        }
    }

    @Test
    fun `narrow displays and extreme configured sizes always keep 3-5 two-ring split and targetable centers`() {
        for (width in listOf(280, 320, 360, 400)) for (diameter in listOf(42f, 54f, 60f, 68f)) {
            for (radius in listOf(110f, 130f, 156f, 198f, 240f)) {
                val layout = CornerWheelLayout(width, 640, 8, 1f, radius, diameter)
                for (orbs in listOf(layout.left, layout.right)) {
                    assertEquals(8, orbs.size)
                    assertEquals("must stay 3 inner orbs at w=$width d=$diameter r=$radius", 3, orbs.count { it.ring == 0 })
                    assertEquals("must stay 5 outer orbs at w=$width d=$diameter r=$radius", 5, orbs.count { it.ring == 1 })
                    assertEquals("must never spill to a 3rd ring at w=$width d=$diameter r=$radius", 0, orbs.count { it.ring >= 2 })
                    for (orb in orbs) {
                        assertTrue(orb.cx in diameter / 2f..width - diameter / 2f)
                        assertTrue(orb.cy in diameter / 2f..640 - diameter / 2f)
                        assertEquals(orb.index, layout.evaluate(orbs, orb.cx, orb.cy, 200f).index)
                    }
                }
            }
        }
    }
}
