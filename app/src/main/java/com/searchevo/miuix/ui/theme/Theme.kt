package com.searchevo.miuix.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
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
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        ThemeModeOption.LIGHT -> false
        ThemeModeOption.DARK -> true
        ThemeModeOption.SYSTEM, ThemeModeOption.MONET_SYSTEM -> systemDark
    }
    val view = LocalView.current
    if (syncSystemBars && !view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !isDark
            controller.isAppearanceLightNavigationBars = !isDark
        }
    }
    val controller = remember(mode) { ThemeController(colorSchemeMode = mode) }
    MiuixTheme(controller = controller, content = content)
}
