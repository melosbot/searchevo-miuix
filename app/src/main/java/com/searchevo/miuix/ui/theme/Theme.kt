package com.searchevo.miuix.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.searchevo.miuix.data.ThemeModeOption
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun SearchEvoTheme(
    themeMode: ThemeModeOption = ThemeModeOption.SYSTEM,
    syncSystemBars: Boolean = true,
    content: @Composable () -> Unit,
) {
    val mode = when (themeMode) {
        ThemeModeOption.SYSTEM -> ColorSchemeMode.System
        ThemeModeOption.LIGHT -> ColorSchemeMode.Light
        ThemeModeOption.DARK -> ColorSchemeMode.Dark
        ThemeModeOption.MONET_SYSTEM -> ColorSchemeMode.MonetSystem
    }
    val controller = remember(mode) { ThemeController(colorSchemeMode = mode) }
    MiuixTheme(controller = controller) {
        val view = LocalView.current
        if (syncSystemBars && !view.isInEditMode) {
            val lightBars = MiuixTheme.colorScheme.surface.luminance() >= 0.5f
            val insetsController = remember(view) {
                view.context.findActivity()?.window?.let { WindowCompat.getInsetsController(it, view) }
            }
            SideEffect {
                insetsController?.isAppearanceLightStatusBars = lightBars
                insetsController?.isAppearanceLightNavigationBars = lightBars
            }
        }
        content()
    }
}
