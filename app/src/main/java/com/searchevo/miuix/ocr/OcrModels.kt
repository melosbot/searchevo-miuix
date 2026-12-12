package com.searchevo.miuix.ocr

import android.graphics.Bitmap
import android.graphics.Rect
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * Coordinates automatic native OCR session teardown after [delayMs] of idle time
 * while ensuring overlapping or back-to-back recognitions never release an active session.
 */
internal class OcrIdleReleaseController(
    private val scope: CoroutineScope,
    private val delayMs: Long = 10_000L,
    private val onIdleRelease: suspend () -> Unit,
) {
    private val activeCount = AtomicInteger(0)
    private val seq = AtomicLong(0L)

    @Volatile
    private var pendingJob: Job? = null

    fun beginUse(): Long {
        pendingJob?.cancel()
        pendingJob = null
        activeCount.incrementAndGet()
        return seq.incrementAndGet()
    }

    fun endUse(token: Long) {
        val remaining = activeCount.updateAndGet { cur -> (cur - 1).coerceAtLeast(0) }
        if (remaining != 0) return
        pendingJob?.cancel()
        pendingJob = scope.launch {
            delay(delayMs)
            if (activeCount.get() == 0 && seq.get() == token) {
                onIdleRelease()
            }
        }
    }

    fun cancelAndBump() {
        pendingJob?.cancel()
        pendingJob = null
        seq.incrementAndGet()
    }
}

data class OcrTextBlock(
    val rect: Rect,
    val text: String,
    val confidence: Float,
)

data class OcrRecognitionOutput(
    val blocks: List<OcrTextBlock>,
    val totalMs: Long,
    val backendLabel: String,
)

/**
 * Shared in-memory screenshot and pre-extracted block handoff used across
 * all build flavors (noModel / tiny / full) without pulling native OCR deps.
 */
object OcrHandoff {
    @Volatile
    private var pendingBitmap: Bitmap? = null

    @Volatile
    private var pendingSystemBlocks: List<OcrTextBlock>? = null

    fun setPendingScreenshot(bitmap: Bitmap) {
        pendingBitmap = bitmap
    }

    fun consumePendingScreenshot(): Bitmap? {
        val bmp = pendingBitmap
        pendingBitmap = null
        return bmp
    }

    fun setPendingSystemBlocks(blocks: List<OcrTextBlock>) {
        pendingSystemBlocks = blocks
    }

    fun consumePendingSystemBlocks(): List<OcrTextBlock>? {
        val out = pendingSystemBlocks
        pendingSystemBlocks = null
        return out
    }
}
