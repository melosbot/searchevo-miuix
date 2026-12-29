package com.searchevo.miuix.ui

import android.graphics.Bitmap
import java.util.concurrent.atomic.AtomicReference

/** One-shot handoff from the accessibility service to the floating search window. */
object HyperGlassHelper {
    private val pendingScreenshot = AtomicReference<Bitmap?>()

    fun setPendingOverlayScreenshot(bitmap: Bitmap?) {
        val previous = pendingScreenshot.getAndSet(bitmap)
        if (previous != null && previous !== bitmap && !previous.isRecycled) {
            previous.recycle()
        }
    }

    fun consumePendingOverlayScreenshot(): Bitmap? = pendingScreenshot.getAndSet(null)
}
