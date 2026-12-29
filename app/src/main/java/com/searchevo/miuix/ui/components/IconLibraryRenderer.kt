package com.searchevo.miuix.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.util.LruCache
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser as ComposePathParser
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.toPath
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.PathParser as AndroidPathParser
import com.searchevo.miuix.data.IconStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.symbol.toImageVector

/**
 * HyperOS-tuned icon badge styles for rasterizing Miuix / Lucide vector icons into
 * crisp 256x256 PNG icons compatible with Compose screens, PieWheelOverlayView, and .evoBak backups.
 */
enum class IconBadgeStyle(
    val label: String,
    val startArgb: Int,
    val endArgb: Int,
    val glyphArgb: Int,
    val transparentBg: Boolean = false,
) {
    OCEAN_BLUE("海蓝", 0xFF3B82F6.toInt(), 0xFF1D4ED8.toInt(), 0xFFFFFFFF.toInt()),
    TERMINAL_DARK("暗夜绿", 0xFF334155.toInt(), 0xFF0F172A.toInt(), 0xFF34D399.toInt()),
    OBSIDIAN("曜石黑", 0xFF27272A.toInt(), 0xFF09090B.toInt(), 0xFFF8FAFC.toInt()),
    EMERALD("翡翠绿", 0xFF10B981.toInt(), 0xFF047857.toInt(), 0xFFFFFFFF.toInt()),
    AMBER("暖橙", 0xFFF59E0B.toInt(), 0xFFD97706.toInt(), 0xFFFFFFFF.toInt()),
    ROSE("珊瑚红", 0xFFF43F5E.toInt(), 0xFFBE123C.toInt(), 0xFFFFFFFF.toInt()),
    VIOLET("星紫", 0xFF8B5CF6.toInt(), 0xFF6D28D9.toInt(), 0xFFFFFFFF.toInt()),
    CYAN("天青", 0xFF06B6D4.toInt(), 0xFF0E7490.toInt(), 0xFFFFFFFF.toInt()),
    PURE_WHITE("纯白", 0xFFFFFFFF.toInt(), 0xFFE2E8F0.toInt(), 0xFF0F172A.toInt()),
    TRANSPARENT_WHITE("无底白", 0x00000000, 0x00000000, 0xFFFFFFFF.toInt(), transparentBg = true),
    TRANSPARENT_DARK("无底深", 0x00000000, 0x00000000, 0xFF111827.toInt(), transparentBg = true),
}

internal object IconLibraryRenderer {
    private const val DEFAULT_ICON_SIZE_PX = 256
    /** Keep Miuix icons at native HyperOS Medium (430f), and refine Lucide stroke to 1.65f/24 to match. */
    internal val MIUIX_LIBRARY_WEIGHT = SymbolWeights.Medium
    internal const val LUCIDE_STROKE_WIDTH = 1.65f
    private val composePathCache = LruCache<String, List<androidx.compose.ui.graphics.Path>>(512)
    internal val lucideStroke = Stroke(
        width = LUCIDE_STROKE_WIDTH,
        cap = StrokeCap.Round,
        join = StrokeJoin.Round,
    )
    internal val styleBrushes: Map<IconBadgeStyle, Brush> = IconBadgeStyle.entries
        .filterNot { it.transparentBg }
        .associateWith { style ->
            Brush.linearGradient(
                colors = listOf(Color(style.startArgb), Color(style.endArgb)),
                start = Offset.Zero,
                end = Offset.Infinite,
            )
        }

    fun trimMemory() {
        composePathCache.evictAll()
    }

    fun peekComposePaths(id: String): List<androidx.compose.ui.graphics.Path>? = composePathCache.get(id)

    fun composePathsFor(entry: LucideIconEntry): List<androidx.compose.ui.graphics.Path> {
        composePathCache.get(entry.id)?.let { return it }
        val built = entry.paths.mapNotNull { d ->
            runCatching { ComposePathParser().parsePathString(d).toPath() }.getOrNull()
        }
        if (built.isNotEmpty()) {
            composePathCache.put(entry.id, built)
        }
        return built
    }

    suspend fun saveMiuixIcon(
        context: Context,
        entry: MiuixIconEntry,
        style: IconBadgeStyle,
        key: String,
    ): String? = withContext(Dispatchers.IO) {
        val bmp = renderMiuixIconToBitmap(entry.symbol, style, DEFAULT_ICON_SIZE_PX)
        IconStorage.saveCustomBitmap(context, bmp, "${key}_miuix_${entry.id}")
    }

    suspend fun saveLucideIcon(
        context: Context,
        entry: LucideIconEntry,
        style: IconBadgeStyle,
        key: String,
    ): String? = withContext(Dispatchers.IO) {
        val bmp = renderLucideIconToBitmap(entry.paths, style, DEFAULT_ICON_SIZE_PX)
        IconStorage.saveCustomBitmap(context, bmp, "${key}_lucide_${entry.id}")
    }

    internal fun renderMiuixIconToBitmap(
        symbol: VariableSymbol,
        style: IconBadgeStyle,
        sizePx: Int = DEFAULT_ICON_SIZE_PX,
    ): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawBadgeBackground(canvas, sizePx, style)

        val vector = symbol.toImageVector(weight = MIUIX_LIBRARY_WEIGHT, defaultSize = 24.dp)
        val vw = vector.viewportWidth.coerceAtLeast(1f)
        val vh = vector.viewportHeight.coerceAtLeast(1f)
        // Slightly larger box ratio compensates for Miuix font ascent/descent padding vs Lucide 24x24.
        val glyphRatio = if (style.transparentBg) 0.80f else 0.62f
        val targetMax = sizePx * glyphRatio
        val scaleFactor = targetMax / maxOf(vw, vh)
        val offsetX = (sizePx - vw * scaleFactor) / 2f
        val offsetY = (sizePx - vh * scaleFactor) / 2f
        val matrix = Matrix().apply {
            postScale(scaleFactor, scaleFactor)
            postTranslate(offsetX, offsetY)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.FILL
            color = style.glyphArgb
        }
        drawVectorGroup(canvas, vector.root, matrix, paint)
        return bmp
    }

    internal fun renderLucideIconToBitmap(
        pathStrings: List<String>,
        style: IconBadgeStyle,
        sizePx: Int = DEFAULT_ICON_SIZE_PX,
    ): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawBadgeBackground(canvas, sizePx, style)

        val glyphRatio = if (style.transparentBg) 0.74f else 0.56f
        val targetSize = sizePx * glyphRatio
        val scaleFactor = targetSize / 24f
        val offset = (sizePx - targetSize) / 2f
        val matrix = Matrix().apply {
            postScale(scaleFactor, scaleFactor)
            postTranslate(offset, offset)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            color = style.glyphArgb
            strokeWidth = LUCIDE_STROKE_WIDTH * scaleFactor
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        for (d in pathStrings) {
            val androidPath = runCatching { AndroidPathParser.createPathFromPathData(d) }.getOrNull() ?: continue
            androidPath.transform(matrix)
            canvas.drawPath(androidPath, paint)
        }
        return bmp
    }

    private fun drawBadgeBackground(canvas: Canvas, sizePx: Int, style: IconBadgeStyle) {
        if (style.transparentBg) return
        val sizeF = sizePx.toFloat()
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.startArgb
            shader = LinearGradient(
                sizeF * 0.08f,
                sizeF * 0.08f,
                sizeF * 0.92f,
                sizeF * 0.92f,
                style.startArgb,
                style.endArgb,
                Shader.TileMode.CLAMP,
            )
        }
        val cornerRadius = sizeF * 0.24f
        canvas.drawRoundRect(
            RectF(0f, 0f, sizeF, sizeF),
            cornerRadius,
            cornerRadius,
            bgPaint,
        )
    }

    private fun drawVectorGroup(
        canvas: Canvas,
        group: VectorGroup,
        matrix: Matrix,
        paint: Paint,
    ) {
        for (node in group) {
            when (node) {
                is VectorGroup -> drawVectorGroup(canvas, node, matrix, paint)
                is VectorPath -> {
                    val composePath = node.pathData.toPath()
                    val androidPath = Path(composePath.asAndroidPath()).apply {
                        fillType = if (node.pathFillType == PathFillType.EvenOdd) {
                            Path.FillType.EVEN_ODD
                        } else {
                            Path.FillType.WINDING
                        }
                        transform(matrix)
                    }
                    canvas.drawPath(androidPath, paint)
                }
            }
        }
    }
}

@Composable
internal fun IconBadgePreviewBox(
    style: IconBadgeStyle,
    size: Dp = 42.dp,
    modifier: Modifier = Modifier,
    content: @Composable (glyphSize: Dp, glyphColor: Color) -> Unit,
) {
    // Hardware RoundedCornerShape keeps 2,777-item LazyVerticalGrid flinging at 120fps without offscreen squircle layers.
    val shape = remember(size) { RoundedCornerShape(size * 0.24f) }
    val glyphColor = Color(style.glyphArgb)
    val glyphSize = if (style.transparentBg) size * 0.72f else size * 0.56f
    val bgModifier = if (style.transparentBg) {
        val previewSurface = if (style == IconBadgeStyle.TRANSPARENT_WHITE) {
            Color(0xFF1F2937)
        } else {
            Color(0xFFE5E7EB)
        }
        modifier
            .size(size)
            .clip(shape)
            .background(previewSurface, shape)
            .border(0.75.dp, Color.Gray.copy(alpha = 0.28f), shape)
    } else {
        val brush = IconLibraryRenderer.styleBrushes.getValue(style)
        modifier
            .size(size)
            .clip(shape)
            .background(brush, shape)
            .let { base ->
                if (style == IconBadgeStyle.PURE_WHITE) {
                    base.border(0.75.dp, Color(0x220F172A), shape)
                } else {
                    base
                }
            }
    }
    Box(modifier = bgModifier, contentAlignment = Alignment.Center) {
        content(glyphSize, glyphColor)
    }
}

@Composable
internal fun MiuixLibraryIconPreview(
    entry: MiuixIconEntry,
    style: IconBadgeStyle,
    size: Dp = 42.dp,
    modifier: Modifier = Modifier,
) {
    IconBadgePreviewBox(style = style, size = size, modifier = modifier) { glyphSize, glyphColor ->
        val opticalSize = glyphSize * 1.08f
        Symbol(
            symbol = entry.symbol,
            contentDescription = entry.label,
            weight = IconLibraryRenderer.MIUIX_LIBRARY_WEIGHT,
            tint = glyphColor,
            modifier = Modifier.size(opticalSize),
        )
    }
}

@Composable
internal fun MiuixSymbolBadgeIcon(
    symbol: VariableSymbol,
    style: IconBadgeStyle,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    val radius = size * 0.24f
    val glyphSize = size * 0.62f
    val brush = IconLibraryRenderer.styleBrushes.getValue(style)
    Box(
        modifier = modifier
            .size(size)
            .squircleClip(radius)
            .background(brush),
        contentAlignment = Alignment.Center,
    ) {
        Symbol(
            symbol = symbol,
            contentDescription = null,
            weight = IconLibraryRenderer.MIUIX_LIBRARY_WEIGHT,
            tint = Color(style.glyphArgb),
            modifier = Modifier.size(glyphSize),
        )
    }
}

@Composable
internal fun LucideBadgeIcon(
    cacheKey: String,
    pathStrings: List<String>,
    style: IconBadgeStyle,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    val radius = size * 0.24f
    val glyphSize = size * 0.56f
    val brush = IconLibraryRenderer.styleBrushes.getValue(style)
    val paths = remember(cacheKey) {
        IconLibraryRenderer.composePathsFor(
            LucideIconEntry(cacheKey, cacheKey, cacheKey, pathStrings, cacheKey),
        )
    }
    Box(
        modifier = modifier
            .size(size)
            .squircleClip(radius)
            .background(brush),
        contentAlignment = Alignment.Center,
    ) {
        ComposeCanvas(modifier = Modifier.size(glyphSize)) {
            val sx = this.size.width / 24f
            val sy = this.size.height / 24f
            scale(scaleX = sx, scaleY = sy, pivot = Offset.Zero) {
                val tint = Color(style.glyphArgb)
                for (path in paths) {
                    drawPath(
                        path = path,
                        color = tint,
                        style = IconLibraryRenderer.lucideStroke,
                    )
                }
            }
        }
    }
}

@Composable
internal fun LucideLibraryIconPreview(
    entry: LucideIconEntry,
    style: IconBadgeStyle,
    size: Dp = 42.dp,
    modifier: Modifier = Modifier,
) {
    val cached = remember(entry.id) { IconLibraryRenderer.peekComposePaths(entry.id) }
    val paths by produceState(initialValue = cached, key1 = entry.id) {
        if (value == null) {
            value = withContext(Dispatchers.Default) { IconLibraryRenderer.composePathsFor(entry) }
        }
    }
    IconBadgePreviewBox(style = style, size = size, modifier = modifier) { glyphSize, glyphColor ->
        val ready = paths
        if (ready != null) {
            ComposeCanvas(modifier = Modifier.size(glyphSize)) {
                val sx = this.size.width / 24f
                val sy = this.size.height / 24f
                scale(scaleX = sx, scaleY = sy, pivot = Offset.Zero) {
                    for (path in ready) {
                        drawPath(
                            path = path,
                            color = glyphColor,
                            style = IconLibraryRenderer.lucideStroke,
                        )
                    }
                }
            }
        }
    }
}
