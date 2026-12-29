package com.searchevo.miuix.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
import com.searchevo.miuix.data.EdgeTriggerAction
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.AiScan
import top.yukonga.miuix.kmp.icon.symbol.Compass
import top.yukonga.miuix.kmp.icon.symbol.Extract
import top.yukonga.miuix.kmp.icon.symbol.HomeButton
import top.yukonga.miuix.kmp.icon.symbol.Lock
import top.yukonga.miuix.kmp.icon.symbol.RecentTasks
import top.yukonga.miuix.kmp.icon.symbol.Scan
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.icon.symbol.SmallWindow
import top.yukonga.miuix.kmp.icon.symbol.Translate
import top.yukonga.miuix.kmp.symbol.VariableSymbol

internal data class BuiltinSymbolSpec(
    val symbol: VariableSymbol,
    val style: IconBadgeStyle,
)

/**
 * Provides Miuix Variable Symbol icons and cached anti-aliased rounded Bitmaps for all built-in
 * SearchEVO actions and Shell shortcuts, eliminating hand-drawn XML drawables.
 */
object BuiltinActionIcons {

    private val bitmapCache = LruCache<Pair<EdgeTriggerAction, Int>, Bitmap>(24)
    private val shellBitmapCache = LruCache<Int, Bitmap>(4)

    fun trimMemory() {
        bitmapCache.evictAll()
        shellBitmapCache.evictAll()
    }

    /** Official Lucide 1.92.0 `terminal` glyph (`>_`). */
    internal val SHELL_TERMINAL_PATHS = listOf("M12 19h8", "m4 17 6-6-6-6")

    internal fun specFor(action: EdgeTriggerAction): BuiltinSymbolSpec = when (action) {
        EdgeTriggerAction.OVERLAY_SEARCH -> BuiltinSymbolSpec(MiuixIcons.Symbol.Search, IconBadgeStyle.OCEAN_BLUE)
        EdgeTriggerAction.SCREEN_OCR -> BuiltinSymbolSpec(MiuixIcons.Symbol.AiScan, IconBadgeStyle.CYAN)
        EdgeTriggerAction.SCREEN_CONTENT -> BuiltinSymbolSpec(MiuixIcons.Symbol.Extract, IconBadgeStyle.VIOLET)
        EdgeTriggerAction.QR_SCAN -> BuiltinSymbolSpec(MiuixIcons.Symbol.Scan, IconBadgeStyle.EMERALD)
        EdgeTriggerAction.CLIPBOARD_TRANSLATE -> BuiltinSymbolSpec(MiuixIcons.Symbol.Translate, IconBadgeStyle.AMBER)
        EdgeTriggerAction.MAIN_APP -> BuiltinSymbolSpec(MiuixIcons.Symbol.Compass, IconBadgeStyle.OCEAN_BLUE)
        EdgeTriggerAction.GLOBAL_HOME -> BuiltinSymbolSpec(MiuixIcons.Symbol.HomeButton, IconBadgeStyle.EMERALD)
        EdgeTriggerAction.GLOBAL_RECENTS -> BuiltinSymbolSpec(MiuixIcons.Symbol.RecentTasks, IconBadgeStyle.CYAN)
        EdgeTriggerAction.FREEFORM_FOREGROUND -> BuiltinSymbolSpec(MiuixIcons.Symbol.SmallWindow, IconBadgeStyle.VIOLET)
        EdgeTriggerAction.FREEZE_FOREGROUND -> BuiltinSymbolSpec(MiuixIcons.Symbol.Lock, IconBadgeStyle.ROSE)
        EdgeTriggerAction.NONE -> BuiltinSymbolSpec(MiuixIcons.Symbol.Search, IconBadgeStyle.OBSIDIAN)
    }

    fun loadBitmap(
        @Suppress("UNUSED_PARAMETER") context: Context,
        action: EdgeTriggerAction,
        sizePx: Int = 160,
    ): Bitmap {
        val clamped = sizePx.coerceIn(48, 512)
        val key = action to clamped
        bitmapCache.get(key)?.let { if (!it.isRecycled) return it }
        val spec = specFor(action)
        return IconLibraryRenderer.renderMiuixIconToBitmap(spec.symbol, spec.style, clamped).also {
            bitmapCache.put(key, it)
        }
    }

    fun loadShellShortcutBitmap(
        @Suppress("UNUSED_PARAMETER") context: Context,
        sizePx: Int = 160,
    ): Bitmap {
        val clamped = sizePx.coerceIn(48, 512)
        shellBitmapCache.get(clamped)?.let { if (!it.isRecycled) return it }
        return IconLibraryRenderer.renderLucideIconToBitmap(
            pathStrings = SHELL_TERMINAL_PATHS,
            style = IconBadgeStyle.TERMINAL_DARK,
            sizePx = clamped,
        ).also {
            shellBitmapCache.put(clamped, it)
        }
    }
}
