package com.searchevo.miuix.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WheelSubmenuStateTest {

    @Test
    fun `slot without expandable children never starts hold timer`() {
        val state = WheelSubmenuState()
        val t1 = state.onLevel1Pointer(0, canExpand = false, 100f, 100f, nowMs = 0L, enabled = true, holdMs = 600)
        assertEquals(WheelSubmenuState.Transition.None, t1)
        assertFalse(state.isHoldPending)
        assertEquals(WheelSubmenuMode.LEVEL_1, state.mode)
        assertEquals(WheelSubmenuState.Transition.None, state.onTick(nowMs = 1000L, holdMs = 600))
    }

    @Test
    fun `stationary hold shows progress after 120ms and expands exactly once at threshold`() {
        val state = WheelSubmenuState()
        state.onLevel1Pointer(2, canExpand = true, 160f, 640f, nowMs = 1000L, enabled = true, holdMs = 600)
        assertTrue(state.isHoldPending)
        assertFalse(state.showHoldProgress)

        // At 119ms: still hidden to avoid flash during fast sweeps
        state.onTick(nowMs = 1119L, holdMs = 600)
        assertFalse(state.showHoldProgress)
        assertEquals(WheelSubmenuMode.LEVEL_1, state.mode)

        // At 120ms: progress becomes visible
        val t120 = state.onTick(nowMs = 1120L, holdMs = 600)
        assertEquals(WheelSubmenuState.Transition.ProgressChanged, t120)
        assertTrue(state.showHoldProgress)
        assertEquals(0.2f, state.holdProgress, 0.01f)

        // At 599ms: not expanded yet
        state.onTick(nowMs = 1599L, holdMs = 600)
        assertEquals(WheelSubmenuMode.LEVEL_1, state.mode)

        // At 600ms: expands once with origin recorded
        val expanded = state.onTick(nowMs = 1600L, holdMs = 600)
        assertTrue(expanded is WheelSubmenuState.Transition.Expanded)
        val exp = expanded as WheelSubmenuState.Transition.Expanded
        assertEquals(2, exp.parentIndex)
        assertEquals(160f, exp.originX, 0.01f)
        assertEquals(640f, exp.originY, 0.01f)
        assertEquals(WheelSubmenuMode.LEVEL_2, state.mode)
        assertFalse(state.isHoldPending)

        // Further ticks do not re-trigger expansion
        assertEquals(WheelSubmenuState.Transition.None, state.onTick(nowMs = 2500L, holdMs = 600))
    }

    @Test
    fun `dropped frame past holdMs expands immediately on next tick`() {
        val state = WheelSubmenuState()
        state.onLevel1Pointer(1, canExpand = true, 50f, 50f, nowMs = 100L, enabled = true, holdMs = 600)
        val transition = state.onTick(nowMs = 950L, holdMs = 600)
        assertTrue(transition is WheelSubmenuState.Transition.Expanded)
        assertEquals(WheelSubmenuMode.LEVEL_2, state.mode)
    }

    @Test
    fun `switching slot or leaving slot resets hold timer`() {
        val state = WheelSubmenuState()
        state.onLevel1Pointer(0, canExpand = true, 100f, 100f, nowMs = 0L, enabled = true, holdMs = 600)
        state.onTick(nowMs = 500L, holdMs = 600)
        assertTrue(state.showHoldProgress)

        // Switch to slot 1 -> timer resets
        state.onLevel1Pointer(1, canExpand = true, 200f, 100f, nowMs = 500L, enabled = true, holdMs = 600)
        assertEquals(1, state.holdSlotIndex)
        assertFalse(state.showHoldProgress)
        state.onTick(nowMs = 900L, holdMs = 600)
        assertEquals(WheelSubmenuMode.LEVEL_1, state.mode)

        // Leave to cancel zone -> clears hold
        state.onLevel1Pointer(-1, canExpand = false, 20f, 20f, nowMs = 950L, enabled = true, holdMs = 600)
        assertFalse(state.isHoldPending)
        assertEquals(-1, state.holdSlotIndex)
    }

    @Test
    fun `origin deadzone and reset behave cleanly`() {
        val state = WheelSubmenuState()
        state.onLevel1Pointer(0, canExpand = true, 100f, 200f, nowMs = 0L, enabled = true, holdMs = 300)
        state.onTick(nowMs = 300L, holdMs = 300)
        assertEquals(WheelSubmenuMode.LEVEL_2, state.mode)
        assertTrue(state.isInOriginDeadzone(110f, 205f, armDistancePx = 16f))
        assertFalse(state.isInOriginDeadzone(120f, 200f, armDistancePx = 16f))

        state.reset()
        assertEquals(WheelSubmenuMode.LEVEL_1, state.mode)
        assertEquals(-1, state.expandedParentIndex)
        assertFalse(state.isHoldPending)
    }
}
