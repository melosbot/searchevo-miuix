package com.searchevo.miuix.service

import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CornerWheelLayoutTest {
    @Test
    fun `original icon centers select the same action from either corner at multiple densities`() {
        // Centers measured inward and upward in dp, using the reference 150/210 dp rings and 50 dp icons.
        val targets = listOf(195 to 97, 158 to 158, 97 to 195, 258 to 93, 237 to 151, 200 to 200, 151 to 237, 93 to 258)
        for (density in listOf(1f, 2.75f, 3f)) {
            val width = (400 * density).toInt()
            val height = (800 * density).toInt()
            val layout = CornerWheelLayout(width, height, 8, density, 156 * density, 54 * density)
            for ((index, point) in targets.withIndex()) {
                val x = point.first * density
                val up = point.second * density
                val distance = hypot(x, up)
                assertEquals(index, layout.evaluate(layout.left, x, height - up, distance).index)
                assertEquals(index, layout.evaluate(layout.right, width - x, height - up, distance).index)
            }
            assertEquals(0.5f, layout.opacity(37.5f * density), 0.0001f)
            assertEquals(1f, layout.opacity(75f * density), 0f)
        }
    }

    @Test
    fun `narrow displays and extreme configured sizes keep every icon center targetable`() {
        for (width in listOf(280, 320, 400)) for (diameter in listOf(42f, 54f, 68f)) {
            for (radius in listOf(110f, 156f, 198f, 240f)) {
                val layout = CornerWheelLayout(width, 640, 8, 1f, radius, diameter)
                for (orbs in listOf(layout.left, layout.right)) {
                    assertEquals(8, orbs.size)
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
