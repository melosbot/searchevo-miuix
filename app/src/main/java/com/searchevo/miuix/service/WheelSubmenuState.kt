package com.searchevo.miuix.service

import com.searchevo.miuix.data.EdgeConfig
import kotlin.math.hypot

internal enum class WheelSubmenuMode {
    LEVEL_1,
    LEVEL_2,
}

/**
 * Pure, clock-injected state machine for hold-to-expand Level-2 wheel submenus.
 * Keeps timing, hold progress, origin deadzone, and transition semantics isolated from Android Views.
 */
internal class WheelSubmenuState {

    sealed interface Transition {
        data object None : Transition
        data object ProgressChanged : Transition
        data class Expanded(
            val parentIndex: Int,
            val originX: Float,
            val originY: Float,
        ) : Transition
    }

    var mode: WheelSubmenuMode = WheelSubmenuMode.LEVEL_1
        private set

    var holdSlotIndex: Int = -1
        private set

    var holdProgress: Float = 0f
        private set

    var showHoldProgress: Boolean = false
        private set

    var expandedParentIndex: Int = -1
        private set

    var originX: Float = 0f
        private set

    var originY: Float = 0f
        private set

    var selectedChildIndex: Int = -1
        private set

    var holdStartMs: Long = -1L
        private set
    private var lastPointerX: Float = 0f
    private var lastPointerY: Float = 0f

    val isHoldPending: Boolean
        get() = mode == WheelSubmenuMode.LEVEL_1 && holdSlotIndex >= 0 && holdStartMs >= 0L

    fun reset() {
        mode = WheelSubmenuMode.LEVEL_1
        holdSlotIndex = -1
        holdProgress = 0f
        showHoldProgress = false
        expandedParentIndex = -1
        originX = 0f
        originY = 0f
        selectedChildIndex = -1
        holdStartMs = -1L
        lastPointerX = 0f
        lastPointerY = 0f
    }

    fun onLevel1Pointer(
        slotIndex: Int,
        canExpand: Boolean,
        pointerX: Float,
        pointerY: Float,
        nowMs: Long,
        enabled: Boolean,
        holdMs: Int,
    ): Transition {
        if (mode != WheelSubmenuMode.LEVEL_1) return Transition.None
        val clampedHoldMs = holdMs.coerceIn(EdgeConfig.SUBMENU_HOLD_MS_RANGE)

        if (!enabled || slotIndex < 0 || !canExpand) {
            val hadHold = holdSlotIndex >= 0 || showHoldProgress || holdProgress > 0f
            clearHold()
            return if (hadHold) Transition.ProgressChanged else Transition.None
        }

        lastPointerX = pointerX
        lastPointerY = pointerY

        if (slotIndex != holdSlotIndex) {
            val hadVisual = showHoldProgress || holdProgress > 0f
            holdSlotIndex = slotIndex
            holdStartMs = nowMs
            holdProgress = 0f
            showHoldProgress = false
            return if (hadVisual) Transition.ProgressChanged else Transition.None
        }

        return advanceHold(nowMs, clampedHoldMs)
    }

    fun onTick(nowMs: Long, holdMs: Int): Transition {
        if (!isHoldPending) return Transition.None
        val clampedHoldMs = holdMs.coerceIn(EdgeConfig.SUBMENU_HOLD_MS_RANGE)
        return advanceHold(nowMs, clampedHoldMs)
    }

    fun nextTickDelayMs(nowMs: Long, holdMs: Int): Long? {
        if (!isHoldPending) return null
        val clampedHoldMs = holdMs.coerceIn(EdgeConfig.SUBMENU_HOLD_MS_RANGE).toLong()
        val elapsed = (nowMs - holdStartMs).coerceAtLeast(0L)
        val remaining = (clampedHoldMs - elapsed).coerceAtLeast(1L)
        return if (elapsed < EdgeConfig.SUBMENU_HOLD_PROGRESS_DELAY_MS) {
            minOf(EdgeConfig.SUBMENU_HOLD_PROGRESS_DELAY_MS - elapsed, remaining)
        } else {
            // The view animates the progress ring at native VSync; wake only when expansion fires.
            remaining
        }
    }

    fun isInOriginDeadzone(x: Float, y: Float, armDistancePx: Float): Boolean {
        if (mode != WheelSubmenuMode.LEVEL_2) return false
        return hypot((x - originX).toDouble(), (y - originY).toDouble()).toFloat() < armDistancePx
    }

    fun updateLevel2Selection(childIndex: Int) {
        if (mode == WheelSubmenuMode.LEVEL_2) {
            selectedChildIndex = childIndex
        }
    }

    private fun advanceHold(nowMs: Long, holdMs: Int): Transition {
        val elapsed = (nowMs - holdStartMs).coerceAtLeast(0L)
        if (elapsed >= holdMs) {
            val parent = holdSlotIndex
            val ox = lastPointerX
            val oy = lastPointerY
            clearHold()
            mode = WheelSubmenuMode.LEVEL_2
            expandedParentIndex = parent
            originX = ox
            originY = oy
            selectedChildIndex = -1
            return Transition.Expanded(parent, ox, oy)
        }
        val nextProgress = (elapsed.toFloat() / holdMs.toFloat()).coerceIn(0f, 1f)
        val nextShow = elapsed >= EdgeConfig.SUBMENU_HOLD_PROGRESS_DELAY_MS
        val changed = nextShow != showHoldProgress || (nextShow && nextProgress != holdProgress)
        holdProgress = nextProgress
        showHoldProgress = nextShow
        return if (changed) Transition.ProgressChanged else Transition.None
    }

    private fun clearHold() {
        holdSlotIndex = -1
        holdStartMs = -1L
        holdProgress = 0f
        showHoldProgress = false
    }
}
