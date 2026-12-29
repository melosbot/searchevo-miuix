package com.searchevo.miuix.ui.components

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassPopupDefaults
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme

fun Activity.disableOverlayWindowTransition() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        overrideActivityTransition(Activity.OVERRIDE_TRANSITION_OPEN, 0, 0)
        overrideActivityTransition(Activity.OVERRIDE_TRANSITION_CLOSE, 0, 0)
    } else {
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }
}

/** Only capture a real scene drawn by this window, never the floating controls or scrim. */
@Composable
internal fun FloatingOverlayScene(
    enabled: Boolean,
    backgroundColor: Color = MiuixTheme.colorScheme.surface,
    content: @Composable (LayerBackdrop?) -> Unit,
) {
    val backdrop = if (enabled && isRuntimeShaderSupported()) {
        rememberLayerBackdrop(backgroundColor = backgroundColor)
    } else null
    content(backdrop)
}

/** In-flow results use Miuix's popup visuals without a second popup host or dismiss gesture. */
@Composable
internal fun FloatingResultPanel(
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val visuals = GlassPopupDefaults.visuals()
    Box(
        modifier = modifier.fillMaxWidth()
            .glassPanel(
                backdrop = backdrop,
                shape = GlassPopupDefaults.shape(),
                style = visuals.style,
                alpha = visuals.alpha,
                material = visuals.material,
                stroke = visuals.stroke,
                shadow = visuals.shadow,
                shading = false,
                fallback = Modifier.background(visuals.containerColor),
            )
            .pointerInput(Unit) { detectTapGestures { /* Do not dismiss on panel whitespace. */ } },
    ) {
        content()
    }
}
