package com.searchevo.miuix.ui

import android.graphics.Bitmap
import android.graphics.Outline
import android.os.Build
import android.view.View
import android.view.ViewOutlineProvider
import android.view.Window
import android.view.WindowManager
import com.searchevo.miuix.data.OverlayBackgroundBlurMode
import com.searchevo.miuix.data.OverlayBlurPreset

/**
 * Bridges live Accessibility screenshot bitmaps into [OverlaySearchActivity] so MIUIX's real
 * AGSL `Modifier.glassPanel` / `Modifier.textureBlur` shaders can sample the actual desktop/app
 * behind Quick Search (producing the exact same Liquid Glass look as `GlassNavigationBar`),
 * while keeping a graceful compositor blur fallback when no screenshot is available.
 */
object HyperGlassHelper {

    @Volatile
    private var pendingOverlayScreenshot: Bitmap? = null

    fun setPendingOverlayScreenshot(bitmap: Bitmap?) {
        pendingOverlayScreenshot = bitmap
    }

    fun consumePendingOverlayScreenshot(): Bitmap? {
        val bmp = pendingOverlayScreenshot
        pendingOverlayScreenshot = null
        return bmp
    }

    fun applyLiquidGlassWindowBlur(
        window: Window,
        enableGlassBlur: Boolean,
        bgBlurMode: OverlayBackgroundBlurMode,
        blurRadiusPx: Int = 120,
        preset: OverlayBlurPreset = OverlayBlurPreset.LIQUID_GLASS,
        hasLiveBackdropBitmap: Boolean = false,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                // When live LayerBackdrop bitmap is active, Compose renders sharp / progressive / full-screen
                // blur and genuine MIUIX AGSL `Modifier.glassPanel` / `Modifier.textureBlur` directly.
                val shouldWindowBlurBehind = enableGlassBlur &&
                    bgBlurMode == OverlayBackgroundBlurMode.FULL_SCREEN &&
                    !hasLiveBackdropBitmap
                if (shouldWindowBlurBehind) {
                    val dim = when (preset) {
                        OverlayBlurPreset.LIQUID_GLASS -> 0.10f
                        OverlayBlurPreset.COLORED_THICK -> 0.18f
                        OverlayBlurPreset.REGULAR -> 0.14f
                        OverlayBlurPreset.THIN -> 0.10f
                        OverlayBlurPreset.CRYSTAL -> 0.12f
                    }
                    window.addFlags(
                        WindowManager.LayoutParams.FLAG_BLUR_BEHIND or
                            WindowManager.LayoutParams.FLAG_DIM_BEHIND,
                    )
                    window.attributes = window.attributes.apply {
                        blurBehindRadius = blurRadiusPx.coerceIn(1, 240)
                        dimAmount = dim
                    }
                } else {
                    window.clearFlags(
                        WindowManager.LayoutParams.FLAG_BLUR_BEHIND or
                            WindowManager.LayoutParams.FLAG_DIM_BEHIND,
                    )
                    window.attributes = window.attributes.apply {
                        blurBehindRadius = 0
                        dimAmount = 0f
                    }
                }
            }
        }
    }

    /**
     * Fallback per-component HyperOS compositor blur when no live screenshot backdrop is present.
     */
    fun applyPerComponentHyperBlur(
        view: View,
        cornerRadiusPx: Float,
        blurRadiusPx: Int = 120,
        preset: OverlayBlurPreset = OverlayBlurPreset.LIQUID_GLASS,
        isDark: Boolean = false,
    ) {
        view.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(v: View, outline: Outline) {
                val r = cornerRadiusPx.coerceAtMost(minOf(v.width, v.height) / 2f)
                outline.setRoundRect(0, 0, v.width, v.height, r)
            }
        }
        view.clipToOutline = true
        runCatching {
            val setMode = View::class.java.getMethod("setMiBackgroundBlurMode", Int::class.javaPrimitiveType)
            val setRadius = View::class.java.getMethod("setMiBackgroundBlurRadius", Int::class.javaPrimitiveType)
            setMode.invoke(view, 1)
            setRadius.invoke(view, blurRadiusPx.coerceIn(1, 240))

            val blendPairs: IntArray = if (isDark) {
                when (preset) {
                    OverlayBlurPreset.LIQUID_GLASS -> intArrayOf(0x66222630, 100, 0x1AFFFFFF, 103)
                    OverlayBlurPreset.COLORED_THICK -> intArrayOf(0x731C2230, 100, 0x246B82A8, 103)
                    OverlayBlurPreset.REGULAR -> intArrayOf(0x5A1E2430, 100, 0x16FFFFFF, 103)
                    OverlayBlurPreset.THIN -> intArrayOf(0x381A202C, 100, 0x14FFFFFF, 103)
                    OverlayBlurPreset.CRYSTAL -> intArrayOf(0x2AFFFFFF, 100)
                }
            } else {
                when (preset) {
                    OverlayBlurPreset.LIQUID_GLASS -> intArrayOf(0x8CFFFFFF.toInt(), 100, 0x1AFFFFFF, 103)
                    OverlayBlurPreset.COLORED_THICK -> intArrayOf(0x9EF4F7FC.toInt(), 100, 0x1E8FB0E8, 103)
                    OverlayBlurPreset.REGULAR -> intArrayOf(0x80F8FAFD.toInt(), 100)
                    OverlayBlurPreset.THIN -> intArrayOf(0x66FFFFFF, 100)
                    OverlayBlurPreset.CRYSTAL -> intArrayOf(0x52FFFFFF, 100)
                }
            }
            runCatching {
                val setBlend = View::class.java.getMethod("setMiBackgroundBlendColors", IntArray::class.java)
                setBlend.invoke(view, blendPairs)
            }
        }
    }
}
