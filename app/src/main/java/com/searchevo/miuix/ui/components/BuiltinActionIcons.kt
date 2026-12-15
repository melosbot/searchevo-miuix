package com.searchevo.miuix.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Path
import android.graphics.RectF
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import com.searchevo.miuix.R
import com.searchevo.miuix.data.EdgeTriggerAction
import java.util.concurrent.ConcurrentHashMap

/**
 * Provides HyperOS 3 Liquid Glass vector drawables and rounded-squircle cached Bitmaps
 * for all built-in SearchEVO actions so Wheel orbs, Wheel Editor, and Tool strips render
 * rich vector icons instead of single-character fallback boxes.
 */
object BuiltinActionIcons {

    private val bitmapCache = ConcurrentHashMap<Pair<EdgeTriggerAction, Int>, Bitmap>()
    private val shellBitmapCache = ConcurrentHashMap<Int, Bitmap>()

    @DrawableRes
    fun drawableResFor(action: EdgeTriggerAction): Int = when (action) {
        EdgeTriggerAction.OVERLAY_SEARCH -> R.drawable.ic_builtin_quick_search
        EdgeTriggerAction.SCREEN_OCR -> R.drawable.ic_builtin_screen_ocr
        EdgeTriggerAction.SCREEN_CONTENT -> R.drawable.ic_builtin_screen_content
        EdgeTriggerAction.QR_SCAN -> R.drawable.ic_builtin_qr_scan
        EdgeTriggerAction.CLIPBOARD_TRANSLATE -> R.drawable.ic_builtin_translate
        EdgeTriggerAction.MAIN_APP -> R.drawable.ic_builtin_main_app
        EdgeTriggerAction.GLOBAL_HOME -> R.drawable.ic_builtin_home
        EdgeTriggerAction.GLOBAL_RECENTS -> R.drawable.ic_builtin_recents
        EdgeTriggerAction.FREEFORM_FOREGROUND -> R.drawable.ic_builtin_freeform
        EdgeTriggerAction.FREEZE_FOREGROUND -> R.drawable.ic_builtin_freeze
        EdgeTriggerAction.NONE -> R.drawable.ic_builtin_quick_search
    }

    fun loadBitmap(
        context: Context,
        action: EdgeTriggerAction,
        sizePx: Int = 160,
    ): Bitmap? {
        val clamped = sizePx.coerceIn(48, 512)
        val key = action to clamped
        bitmapCache[key]?.let { if (!it.isRecycled) return it }
        return renderRoundedDrawable(context, drawableResFor(action), clamped)?.also {
            bitmapCache[key] = it
        }
    }

    fun loadShellShortcutBitmap(
        context: Context,
        sizePx: Int = 160,
    ): Bitmap? {
        val clamped = sizePx.coerceIn(48, 512)
        shellBitmapCache[clamped]?.let { if (!it.isRecycled) return it }
        return renderRoundedDrawable(context, R.drawable.ic_shortcut_shell, clamped)?.also {
            shellBitmapCache[clamped] = it
        }
    }

    private fun renderRoundedDrawable(
        context: Context,
        @DrawableRes resId: Int,
        clamped: Int,
    ): Bitmap? {
        val drawable = ContextCompat.getDrawable(context, resId) ?: return null
        val bmp = Bitmap.createBitmap(clamped, clamped, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val radius = clamped * 0.24f
        val clipPath = Path().apply {
            addRoundRect(RectF(0f, 0f, clamped.toFloat(), clamped.toFloat()), radius, radius, Path.Direction.CW)
        }
        canvas.clipPath(clipPath)
        drawable.setBounds(0, 0, clamped, clamped)
        drawable.draw(canvas)
        return bmp
    }
}
