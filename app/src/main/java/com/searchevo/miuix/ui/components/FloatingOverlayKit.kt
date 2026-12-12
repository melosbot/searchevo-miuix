package com.searchevo.miuix.ui.components

import android.app.Activity
import android.os.Build
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.searchevo.miuix.data.FloatingGlassStyle
import com.searchevo.miuix.data.OverlayBackgroundBlurMode
import com.searchevo.miuix.data.OverlayBlurPreset
import com.searchevo.miuix.data.OverlayStrokeStyle
import com.searchevo.miuix.ui.HyperGlassHelper
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.ProgressiveBlur
import top.yukonga.miuix.kmp.blur.progressiveTextureBlur
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.material.EdgeStroke
import top.yukonga.miuix.kmp.material.EdgeStrokes
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassEdgeStrokes
import top.yukonga.miuix.kmp.material.GlassMaterials
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.edgeStroke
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

enum class OverlaySurfaceTier {
    /** Hero Liquid Glass capsule/orb: full AGSL `glassPanel` + specular stroke + float shadow. */
    HERO_GLASS,
    /** Unified floating panel: high-clarity `textureBlur` + crisp `EdgeStrokes` container. */
    UNIFIED_PANEL,
}

private data class HyperBlurTag(
    val radiusPx: Float,
    val blurRadiusPx: Int,
    val preset: OverlayBlurPreset,
    val isDark: Boolean,
)

data class OverlayGlassEnv(
    val backdrop: Backdrop? = null,
    val enableGlassBlur: Boolean = true,
    val perComponentFallbackBlur: Boolean = false,
    val blurRadiusDp: Int = 40,
    val blurRadiusPx: Int = 120,
    val blurPreset: OverlayBlurPreset = OverlayBlurPreset.LIQUID_GLASS,
    val strokeStyle: OverlayStrokeStyle = OverlayStrokeStyle.SMALL,
    val isDark: Boolean = false,
    val shaderSupported: Boolean = true,
    val heroFallbackFill: Color = Color(0xE0FFFFFF),
    val panelFallbackFill: Color = Color(0xEDF5F6FA),
    val fallbackRimBrush: Brush = Brush.linearGradient(listOf(Color.White.copy(0.6f), Color.White.copy(0.2f))),
    val panelHairlineColor: Color = Color.White.copy(alpha = 0.55f),
)

val LocalOverlayGlassEnv = compositionLocalOf { OverlayGlassEnv() }

/**
 * Provides unified Miuix Liquid Glass / `textureBlur` / HyperOS compositor styling to all floating
 * overlay Activities (Quick Search, On-Screen OCR, etc.) from the same [FloatingGlassStyle] config.
 */
@Composable
fun ProvideOverlayGlassEnv(
    style: FloatingGlassStyle,
    backdrop: Backdrop?,
    hasLiveBackdrop: Boolean,
    forcePerComponentBlur: Boolean = false,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val shaderSupported = remember { isRuntimeShaderSupported() }
    val isDark = MiuixTheme.colorScheme.surface.luminance() < 0.5f
    val clampedRadiusDp = style.blurRadiusDp.coerceIn(10, 80)
    val blurRadiusPx = remember(clampedRadiusDp, density) {
        with(density) { clampedRadiusDp.dp.toPx().toInt() }
    }
    val effectiveBgBlurMode = if (style.enableGlassBlur) style.bgBlurMode else OverlayBackgroundBlurMode.NONE
    val activeBackdrop = if (hasLiveBackdrop && style.enableGlassBlur && shaderSupported) backdrop else null
    val perComponentFallbackBlur = style.enableGlassBlur && !hasLiveBackdrop &&
        (forcePerComponentBlur || effectiveBgBlurMode != OverlayBackgroundBlurMode.FULL_SCREEN)

    val heroFallbackFill = when {
        !style.enableGlassBlur -> MiuixTheme.colorScheme.surfaceContainer.copy(alpha = 0.98f)
        isDark -> when (style.blurPreset) {
            OverlayBlurPreset.LIQUID_GLASS -> Color(0xB81E222B)
            OverlayBlurPreset.COLORED_THICK -> Color(0xC21B212E)
            OverlayBlurPreset.REGULAR -> Color(0xAD1E232E)
            OverlayBlurPreset.THIN -> Color(0x8E1B202A)
            OverlayBlurPreset.CRYSTAL -> Color(0x751E2430)
        }
        else -> when (style.blurPreset) {
            OverlayBlurPreset.LIQUID_GLASS -> Color(0xE6FFFFFF)
            OverlayBlurPreset.COLORED_THICK -> Color(0xEDF6F8FC)
            OverlayBlurPreset.REGULAR -> Color(0xDCFFFFFF)
            OverlayBlurPreset.THIN -> Color(0xC7FFFFFF)
            OverlayBlurPreset.CRYSTAL -> Color(0xB8FFFFFF)
        }
    }
    val panelFallbackFill = if (!style.enableGlassBlur) {
        MiuixTheme.colorScheme.surface.copy(alpha = 0.98f)
    } else if (isDark) {
        Color(0xDC181B22)
    } else {
        Color(0xEBF5F6FA)
    }
    val panelHairlineColor = if (isDark) Color.White.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.78f)
    val fallbackRimBrush = remember(isDark) {
        Brush.linearGradient(
            colors = if (isDark) {
                listOf(Color.White.copy(alpha = 0.34f), Color.White.copy(alpha = 0.08f))
            } else {
                listOf(Color.White.copy(alpha = 0.92f), Color.Black.copy(alpha = 0.06f))
            },
        )
    }

    val env = remember(
        activeBackdrop, style.enableGlassBlur, perComponentFallbackBlur,
        clampedRadiusDp, blurRadiusPx, style.blurPreset, style.strokeStyle, isDark, shaderSupported,
        heroFallbackFill, panelFallbackFill, panelHairlineColor,
    ) {
        OverlayGlassEnv(
            backdrop = activeBackdrop,
            enableGlassBlur = style.enableGlassBlur,
            perComponentFallbackBlur = perComponentFallbackBlur,
            blurRadiusDp = clampedRadiusDp,
            blurRadiusPx = blurRadiusPx,
            blurPreset = style.blurPreset,
            strokeStyle = style.strokeStyle,
            isDark = isDark,
            shaderSupported = shaderSupported,
            heroFallbackFill = heroFallbackFill,
            panelFallbackFill = panelFallbackFill,
            fallbackRimBrush = fallbackRimBrush,
            panelHairlineColor = panelHairlineColor,
        )
    }

    CompositionLocalProvider(LocalOverlayGlassEnv provides env) {
        content()
    }
}

/**
 * Shared two-tier floating glass surface container used across Quick Search and On-Screen OCR overlays.
 */
@Composable
fun FloatingGlassSurface(
    shape: Shape,
    cornerRadiusDp: Dp,
    modifier: Modifier = Modifier,
    fillMaxWidth: Boolean = true,
    tier: OverlaySurfaceTier = OverlaySurfaceTier.UNIFIED_PANEL,
    consumeClicks: Boolean = true,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable () -> Unit,
) {
    val env = LocalOverlayGlassEnv.current
    val backdrop = env.backdrop
    val isDark = env.isDark
    val widthMod = if (fillMaxWidth) modifier.fillMaxWidth() else modifier
    val clickMod = if (consumeClicks) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {},
        )
    } else {
        Modifier
    }

    val selectedGlassStroke: EdgeStroke? = when (env.strokeStyle) {
        OverlayStrokeStyle.SMALL -> if (isDark) GlassEdgeStrokes.SmallDark else GlassEdgeStrokes.SmallLight
        OverlayStrokeStyle.MIDDLE -> if (isDark) GlassEdgeStrokes.MiddleDark else GlassEdgeStrokes.MiddleLight
        OverlayStrokeStyle.BIG -> if (isDark) GlassEdgeStrokes.BigDark else GlassEdgeStrokes.BigLight
        OverlayStrokeStyle.NONE -> null
    }
    val selectedTextureStroke: EdgeStroke? = when (env.strokeStyle) {
        OverlayStrokeStyle.SMALL -> if (isDark) EdgeStrokes.SmallDark else EdgeStrokes.SmallLight
        OverlayStrokeStyle.MIDDLE -> if (isDark) EdgeStrokes.MiddleDark else EdgeStrokes.MiddleLight
        OverlayStrokeStyle.BIG -> if (isDark) EdgeStrokes.BigDark else EdgeStrokes.BigLight
        OverlayStrokeStyle.NONE -> null
    }

    if (backdrop != null && env.enableGlassBlur && env.shaderSupported) {
        if (tier == OverlaySurfaceTier.HERO_GLASS && env.blurPreset == OverlayBlurPreset.LIQUID_GLASS) {
            val glassShape = remember(cornerRadiusDp) { GlassShape(cornerRadiusDp) }
            val glassMod = Modifier.glassPanel(
                backdrop = backdrop,
                shape = glassShape,
                style = GlassDefaults.style(isDark),
                material = GlassMaterials.puredThinGlass(isDark),
                stroke = selectedGlassStroke,
                shadow = GlassShadows.Float,
            )
            Box(
                modifier = widthMod
                    .then(glassMod)
                    .clip(shape)
                    .then(clickMod),
                contentAlignment = contentAlignment,
                propagateMinConstraints = !fillMaxWidth,
            ) {
                content()
            }
        } else {
            val blurColors = remember(env.blurPreset, isDark, tier) {
                val blendList = when (tier) {
                    OverlaySurfaceTier.UNIFIED_PANEL -> if (isDark) {
                        listOf(BlendColorEntry(Color(0xD6181B22), BlurBlendMode.SrcOver))
                    } else {
                        listOf(BlendColorEntry(Color(0xE4F5F6FA), BlurBlendMode.SrcOver))
                    }
                    OverlaySurfaceTier.HERO_GLASS -> when (env.blurPreset) {
                        OverlayBlurPreset.COLORED_THICK -> if (isDark) {
                            listOf(
                                BlendColorEntry(Color(0x941F2533), BlurBlendMode.SrcOver),
                                BlendColorEntry(Color(0x286B82A8), BlurBlendMode.LinearLightWithGreyscale),
                            )
                        } else {
                            listOf(
                                BlendColorEntry(Color(0xB8EDF2FA), BlurBlendMode.SrcOver),
                                BlendColorEntry(Color(0x22FFFFFF), BlurBlendMode.LinearLightWithGreyscale),
                            )
                        }
                        OverlayBlurPreset.REGULAR -> if (isDark) {
                            listOf(BlendColorEntry(Color(0x781E222B), BlurBlendMode.SrcOver))
                        } else {
                            listOf(BlendColorEntry(Color(0xA6FFFFFF), BlurBlendMode.SrcOver))
                        }
                        OverlayBlurPreset.THIN -> if (isDark) {
                            listOf(BlendColorEntry(Color(0x581C2029), BlurBlendMode.SrcOver))
                        } else {
                            listOf(BlendColorEntry(Color(0x80FFFFFF), BlurBlendMode.SrcOver))
                        }
                        else -> if (isDark) {
                            listOf(BlendColorEntry(Color(0x42FFFFFF), BlurBlendMode.SrcOver))
                        } else {
                            listOf(BlendColorEntry(Color(0x6EFFFFFF), BlurBlendMode.SrcOver))
                        }
                    }
                }
                BlurColors(blendColors = blendList)
            }
            val strokeMod = when {
                selectedTextureStroke != null -> Modifier.edgeStroke(shape, selectedTextureStroke)
                else -> Modifier.border(0.6.dp, env.panelHairlineColor, shape)
            }
            val effectiveBlurRadius = when (tier) {
                OverlaySurfaceTier.HERO_GLASS -> env.blurRadiusDp.coerceIn(10, 80).toFloat()
                OverlaySurfaceTier.UNIFIED_PANEL -> env.blurRadiusDp.coerceIn(20, 56).toFloat()
            }
            Box(
                modifier = widthMod
                    .textureBlur(
                        backdrop = backdrop,
                        shape = shape,
                        blurRadius = effectiveBlurRadius,
                        colors = blurColors,
                        enabled = true,
                    )
                    .then(strokeMod)
                    .clip(shape)
                    .then(clickMod),
                contentAlignment = contentAlignment,
                propagateMinConstraints = !fillMaxWidth,
            ) {
                content()
            }
        }
    } else {
        val radiusPx = with(LocalDensity.current) { cornerRadiusDp.toPx() }
        val fillColor = when (tier) {
            OverlaySurfaceTier.HERO_GLASS -> env.heroFallbackFill
            OverlaySurfaceTier.UNIFIED_PANEL -> env.panelFallbackFill
        }
        val rimMod = when {
            tier == OverlaySurfaceTier.HERO_GLASS && selectedGlassStroke != null && env.shaderSupported ->
                Modifier.edgeStroke(shape, selectedGlassStroke)
            tier == OverlaySurfaceTier.HERO_GLASS && selectedGlassStroke != null ->
                Modifier.border(0.85.dp, env.fallbackRimBrush, shape)
            selectedTextureStroke != null && env.shaderSupported ->
                Modifier.edgeStroke(shape, selectedTextureStroke)
            else ->
                Modifier.border(0.6.dp, env.panelHairlineColor, shape)
        }
        Box(
            modifier = widthMod
                .clip(shape)
                .then(rimMod)
                .then(clickMod),
            propagateMinConstraints = true,
        ) {
            if (env.perComponentFallbackBlur) {
                val desiredTag = HyperBlurTag(radiusPx, env.blurRadiusPx, env.blurPreset, isDark)
                AndroidView(
                    factory = { ctx ->
                        View(ctx).apply {
                            tag = desiredTag
                            HyperGlassHelper.applyPerComponentHyperBlur(
                                this,
                                radiusPx,
                                blurRadiusPx = env.blurRadiusPx,
                                preset = env.blurPreset,
                                isDark = isDark,
                            )
                        }
                    },
                    update = { v ->
                        if (v.tag != desiredTag) {
                            v.tag = desiredTag
                            HyperGlassHelper.applyPerComponentHyperBlur(
                                v,
                                radiusPx,
                                blurRadiusPx = env.blurRadiusPx,
                                preset = env.blurPreset,
                                isDark = isDark,
                            )
                        }
                    },
                    modifier = Modifier.matchParentSize(),
                )
            }
            Box(
                modifier = (if (fillMaxWidth) Modifier.fillMaxWidth() else Modifier)
                    .background(fillColor),
                contentAlignment = contentAlignment,
            ) {
                content()
            }
        }
    }
}

/**
 * Quiet Miuix tonal inner card housed inside a [FloatingGlassSurface].
 */
@Composable
fun FloatingInnerCard(
    bgColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgColor)
            .border(0.5.dp, borderColor, shape),
    ) {
        content()
    }
}

@Composable
fun ProgressiveBackdropBlurLayer(
    backdrop: Backdrop,
    rootHeightPx: Int,
    blurRadiusDp: Int,
    isDark: Boolean,
    contentTopPxState: State<Float>,
) {
    val density = LocalDensity.current
    val rawTop = contentTopPxState.value
    val topEdgePx = if (rawTop >= 0f) {
        rawTop.coerceIn(0f, (rootHeightPx - 2).coerceAtLeast(0).toFloat())
    } else {
        rootHeightPx * 0.48f
    }
    val topPadDp = with(density) { topEdgePx.toDp() }
    val progColors = remember(isDark) {
        val tint = if (isDark) Color.Black.copy(alpha = 0.20f) else Color.Black.copy(alpha = 0.10f)
        BlurColors(blendColors = listOf(BlendColorEntry(tint, BlurBlendMode.SrcOver)))
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = topPadDp)
            .progressiveTextureBlur(
                backdrop = backdrop,
                shape = RectangleShape,
                blurRadius = (blurRadiusDp.coerceIn(10, 80) * 0.65f).coerceIn(10f, 56f),
                gradient = ProgressiveBlur.Bottom,
                colors = progColors,
                enabled = true,
            ),
    )
}
