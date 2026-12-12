package com.searchevo.miuix.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReorderDampingTest {

    @Test
    fun computeNextReorderIndex_requires_past_hysteresis_before_swapping() {
        val step = 100f
        // Moving down < 62% threshold should NOT trigger swap yet
        assertEquals(1, computeNextReorderIndex(curIndex = 1, startIndex = 1, totalDeltaY = 50f, stepPx = step, itemCount = 5))
        assertEquals(1, computeNextReorderIndex(curIndex = 1, startIndex = 1, totalDeltaY = 61.5f, stepPx = step, itemCount = 5))

        // Crossing 62% threshold swaps into index 2
        assertEquals(2, computeNextReorderIndex(curIndex = 1, startIndex = 1, totalDeltaY = 62f, stepPx = step, itemCount = 5))
    }

    @Test
    fun computeNextReorderIndex_prevents_oscillation_after_swap() {
        val step = 100f
        // Just after swapping from 1 -> 2 at +62px, holding at 62px (or pulling slightly back to +39px)
        // must stay at index 2 rather than bouncing back to index 1
        assertEquals(2, computeNextReorderIndex(curIndex = 2, startIndex = 1, totalDeltaY = 62f, stepPx = step, itemCount = 5))
        assertEquals(2, computeNextReorderIndex(curIndex = 2, startIndex = 1, totalDeltaY = 39f, stepPx = step, itemCount = 5))

        // Only drops back to 1 when pulled past index 2's backward threshold (100 - 62 = 38px)
        assertEquals(1, computeNextReorderIndex(curIndex = 2, startIndex = 1, totalDeltaY = 38f, stepPx = step, itemCount = 5))
    }

    @Test
    fun computeNextReorderIndex_handles_fast_multi_row_drag_and_bounds() {
        val step = 100f
        assertEquals(3, computeNextReorderIndex(curIndex = 1, startIndex = 1, totalDeltaY = 250f, stepPx = step, itemCount = 5))
        assertEquals(4, computeNextReorderIndex(curIndex = 1, startIndex = 1, totalDeltaY = 900f, stepPx = step, itemCount = 5))
        assertEquals(0, computeNextReorderIndex(curIndex = 2, startIndex = 2, totalDeltaY = -900f, stepPx = step, itemCount = 5))
    }

    @Test
    fun applyReorderBoundaryDamping_linear_inside_bounds_and_compressed_outside() {
        val step = 100f
        // startIndex = 1 out of 4 items -> minDelta = -100, maxDelta = +200
        assertEquals(50f, applyReorderBoundaryDamping(50f, startIndex = 1, itemCount = 4, stepPx = step), 0.001f)
        assertEquals(-100f, applyReorderBoundaryDamping(-100f, startIndex = 1, itemCount = 4, stepPx = step), 0.001f)
        assertEquals(200f, applyReorderBoundaryDamping(200f, startIndex = 1, itemCount = 4, stepPx = step), 0.001f)

        val topOvershoot = applyReorderBoundaryDamping(-300f, startIndex = 1, itemCount = 4, stepPx = step)
        assertTrue(topOvershoot < -100f)
        assertTrue(topOvershoot > -142f) // bounded by maxPull = 42f

        val bottomOvershoot = applyReorderBoundaryDamping(500f, startIndex = 1, itemCount = 4, stepPx = step)
        assertTrue(bottomOvershoot > 200f)
        assertTrue(bottomOvershoot < 242f)
    }
}
