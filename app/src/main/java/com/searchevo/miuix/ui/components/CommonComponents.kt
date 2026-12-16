package com.searchevo.miuix.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.searchevo.miuix.R
import com.searchevo.miuix.SearchEvoApp
import com.searchevo.miuix.data.AppShortcutItem
import com.searchevo.miuix.data.EdgeTriggerAction
import com.searchevo.miuix.data.IconStorage
import com.searchevo.miuix.data.ItemDisplayMode
import com.searchevo.miuix.data.SearchEngine
import com.searchevo.miuix.data.WheelSlotItem
import com.searchevo.miuix.data.WheelSlotType
import com.searchevo.miuix.data.isShellShortcut
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.anim.folmeSpring
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.DrawerListHandle
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.icon.symbol.Pin
import top.yukonga.miuix.kmp.icon.symbol.Sort1
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.abs

/** Unified optical stroke weight, size tiers, and semantic badge tints for all MIUIX icons. */
object EvoIcons {
    val Weight: Float = SymbolWeights.Regular
    val BadgeWeight: Float = SymbolWeights.Medium

    val SizeGlassTopBar: Dp = 28.dp
    val SizeNav: Dp = 24.dp
    val SizeAction: Dp = 20.dp
    val SizeRow: Dp = 18.dp
    val SizeInline: Dp = 16.dp
    val SizeMicro: Dp = 10.dp

    val FrozenBadgeTint: Color = Color(0xFF7DD3FC)
}

@Composable
fun EvoSymbolIcon(
    symbol: VariableSymbol,
    contentDescription: String?,
    tint: Color,
    size: Dp = EvoIcons.SizeAction,
    weight: Float = EvoIcons.Weight,
    modifier: Modifier = Modifier,
) {
    Icon(
        painter = rememberSymbolPainter(symbol = symbol, weight = weight, defaultSize = size),
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier.size(size),
    )
}

/** Custom MIUIX-Regular-matched diagonal insert arrow for filling search suggestions. */
@Composable
fun EvoInsertArrowIcon(
    tint: Color,
    size: Dp = EvoIcons.SizeInline,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val strokePx = this.size.minDimension * 0.095f
        val pad = this.size.minDimension * 0.24f
        val start = Offset(this.size.width - pad, this.size.height - pad)
        val tip = Offset(pad, pad)
        val head = this.size.minDimension * 0.34f
        val stroke = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(color = tint, start = start, end = tip, strokeWidth = strokePx, cap = StrokeCap.Round)
        val path = Path().apply {
            moveTo(tip.x, tip.y + head)
            lineTo(tip.x, tip.y)
            lineTo(tip.x + head, tip.y)
        }
        drawPath(path = path, color = tint, style = stroke)
    }
}

internal fun applyReorderBoundaryDamping(
    rawDeltaY: Float,
    startIndex: Int,
    itemCount: Int,
    stepPx: Float,
): Float {
    if (itemCount <= 1 || stepPx <= 0f) return 0f
    val minDelta = -startIndex * stepPx
    val maxDelta = (itemCount - 1 - startIndex) * stepPx
    val maxPull = stepPx * 0.42f
    return when {
        rawDeltaY < minDelta -> {
            val overshoot = minDelta - rawDeltaY
            minDelta - (overshoot * maxPull) / (overshoot + maxPull)
        }
        rawDeltaY > maxDelta -> {
            val overshoot = rawDeltaY - maxDelta
            maxDelta + (overshoot * maxPull) / (overshoot + maxPull)
        }
        else -> rawDeltaY
    }
}

internal fun computeNextReorderIndex(
    curIndex: Int,
    startIndex: Int,
    totalDeltaY: Float,
    stepPx: Float,
    itemCount: Int,
    hysteresisRatio: Float = 0.62f,
): Int {
    if (itemCount <= 1 || stepPx <= 0f) return 0
    val clampedCur = curIndex.coerceIn(0, itemCount - 1)
    val threshold = stepPx * hysteresisRatio.coerceIn(0.51f, 0.95f)
    var idx = clampedCur
    while (idx < itemCount - 1) {
        val center = (idx - startIndex) * stepPx
        if (totalDeltaY >= center + threshold) {
            idx++
        } else {
            break
        }
    }
    while (idx > 0) {
        val center = (idx - startIndex) * stepPx
        if (totalDeltaY <= center - threshold) {
            idx--
        } else {
            break
        }
    }
    return idx
}

@Composable
fun ReorderModeTogglePill(
    isReordering: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor = if (isReordering) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.secondaryContainer
    val fgColor = if (isReordering) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.onSecondaryContainer
    Row(
        modifier = modifier
            .squircleClip(10.dp)
            .squircleBackground(bgColor, 10.dp)
            .clickable(onClick = onToggle)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        EvoSymbolIcon(
            symbol = if (isReordering) MiuixIcons.Symbol.Ok else MiuixIcons.Symbol.Sort1,
            contentDescription = null,
            tint = fgColor,
            size = 14.dp,
        )
        Text(
            text = if (isReordering) "完成" else "排序",
            style = MiuixTheme.textStyles.footnote2,
            color = fgColor,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/**
 * Silky 120fps damped vertical drag-to-reorder list with explicit sort-mode handle visibility:
 * - When [reorderEnabled] is false, drag handles stay hidden and normal scrolling/tapping is untouched.
 * - Tracks drag in static parent-Column coordinates (`columnCoords.localPositionOf`) synchronously so
 *   dragging never stutters or jumps during swaps, with 62% hysteresis detent and boundary rubber-banding.
 * - Releases cleanly via Miuix `folmeSpring` into the target slot and glides displaced siblings.
 */
@Composable
fun <T> SmoothReorderColumn(
    items: List<T>,
    itemKey: (T) -> Any,
    onReorderCommit: (List<T>) -> Unit,
    modifier: Modifier = Modifier,
    reorderEnabled: Boolean = true,
    itemSpacing: Dp = 0.dp,
    highlightDraggingBg: Boolean = true,
    rowContent: @Composable (item: T, isDragging: Boolean, dragHandle: @Composable () -> Unit) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val uiScope = rememberCoroutineScope()
    val spacingPx = with(density) { itemSpacing.toPx() }
    val latestCommit by rememberUpdatedState(onReorderCommit)
    val dragShape = remember(highlightDraggingBg) {
        RoundedCornerShape(if (highlightDraggingBg) 12.dp else 20.dp)
    }

    var columnCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var localItems by remember { mutableStateOf(items) }
    var draggingKey by remember { mutableStateOf<Any?>(null) }
    var settlingKey by remember { mutableStateOf<Any?>(null) }
    var dragSessionId by remember { mutableIntStateOf(0) }
    var activeDragDeltaY by remember { mutableFloatStateOf(0f) }
    val settleDeltaAnim = remember { Animatable(0f) }
    var dragStartColumnY by remember { mutableFloatStateOf(0f) }
    var dragStartIndex by remember { mutableIntStateOf(-1) }
    var avgStepPx by remember { mutableFloatStateOf(with(density) { 58.dp.toPx() }) }

    LaunchedEffect(reorderEnabled) {
        if (!reorderEnabled) {
            draggingKey = null
            settlingKey = null
            dragStartIndex = -1
            activeDragDeltaY = 0f
            settleDeltaAnim.snapTo(0f)
        }
    }

    // Sync from upstream only when NOT actively dragging or settling
    LaunchedEffect(items, draggingKey, settlingKey) {
        if (draggingKey == null && settlingKey == null) {
            localItems = items
        }
    }

    val latestLocalItems by rememberUpdatedState(localItems)

    Column(
        modifier = modifier.onGloballyPositioned { columnCoords = it },
        verticalArrangement = if (itemSpacing > 0.dp) Arrangement.spacedBy(itemSpacing) else Arrangement.Top,
    ) {
        localItems.forEachIndexed { index, item ->
            val k = itemKey(item)
            key(k) {
                val isDragging = draggingKey == k
                val isSettling = settlingKey == k
                val step = avgStepPx.coerceAtLeast(36f)

                var lastIndex by remember { mutableIntStateOf(index) }
                val siblingOffsetY = remember { Animatable(0f) }
                LaunchedEffect(index) {
                    val prev = lastIndex
                    lastIndex = index
                    if (prev != index && draggingKey != null && draggingKey != k && settlingKey != k) {
                        siblingOffsetY.snapTo(siblingOffsetY.value + (prev - index) * step)
                        siblingOffsetY.animateTo(0f, folmeSpring(damping = 0.86f, response = 0.26f))
                    } else if (draggingKey == null && settlingKey == null && siblingOffsetY.value != 0f) {
                        siblingOffsetY.snapTo(0f)
                    }
                }

                val dragHighlightAlpha by animateFloatAsState(
                    targetValue = if (isDragging) 1f else 0f,
                    animationSpec = folmeSpring(damping = 0.88f, response = 0.22f),
                    label = "reorderHighlight",
                )
                val activeFillColor = if (highlightDraggingBg && dragHighlightAlpha > 0.01f) {
                    MiuixTheme.colorScheme.tertiaryContainer.copy(alpha = 0.42f * dragHighlightAlpha)
                } else {
                    Color.Transparent
                }
                val activeBorderWidth = when {
                    dragHighlightAlpha <= 0.01f -> 0.dp
                    highlightDraggingBg -> 1.dp
                    else -> 1.2.dp
                }
                val activeBorderColor = if (dragHighlightAlpha > 0.01f) {
                    MiuixTheme.colorScheme.primary.copy(alpha = (if (highlightDraggingBg) 0.34f else 0.44f) * dragHighlightAlpha)
                } else {
                    Color.Transparent
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { coords ->
                            val h = coords.size.height.toFloat()
                            if (h > 20f) avgStepPx = h + spacingPx
                        }
                        .zIndex(if (isDragging) 20f else if (isSettling) 10f else 0f)
                        .graphicsLayer {
                            val slotOffset = if (dragStartIndex >= 0) (index - dragStartIndex) * step else 0f
                            translationY = when {
                                isDragging -> activeDragDeltaY - slotOffset
                                isSettling -> settleDeltaAnim.value - slotOffset
                                else -> siblingOffsetY.value
                            }
                        }
                        .background(color = activeFillColor, shape = dragShape)
                        .then(
                            if (activeBorderWidth > 0.dp) {
                                Modifier.border(activeBorderWidth, activeBorderColor, dragShape)
                            } else {
                                Modifier
                            }
                        ),
                ) {
                    val dragHandle: @Composable () -> Unit = {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = reorderEnabled,
                            enter = fadeIn(folmeSpring(0.90f, 0.24f)) + expandHorizontally(expandFrom = Alignment.End),
                            exit = fadeOut(folmeSpring(0.92f, 0.20f)) + shrinkHorizontally(shrinkTowards = Alignment.End),
                        ) {
                            var handleCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
                            val finishDrag: () -> Unit = {
                                if (draggingKey == k) {
                                    val finalList = latestLocalItems
                                    val finalIdx = finalList.indexOfFirst { itemKey(it) == k }
                                    val settleStep = avgStepPx.coerceAtLeast(36f)
                                    val releaseDelta = activeDragDeltaY
                                    val targetDelta = if (finalIdx >= 0 && dragStartIndex >= 0) {
                                        (finalIdx - dragStartIndex) * settleStep
                                    } else {
                                        0f
                                    }
                                    val session = dragSessionId
                                    draggingKey = null
                                    settlingKey = k
                                    latestCommit(finalList)
                                    uiScope.launch {
                                        try {
                                            settleDeltaAnim.snapTo(releaseDelta)
                                            settleDeltaAnim.animateTo(
                                                targetValue = targetDelta,
                                                animationSpec = folmeSpring(damping = 0.86f, response = 0.24f),
                                            )
                                        } finally {
                                            if (dragSessionId == session && settlingKey == k) {
                                                settlingKey = null
                                                dragStartIndex = -1
                                                activeDragDeltaY = 0f
                                                settleDeltaAnim.snapTo(0f)
                                            }
                                        }
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .onGloballyPositioned { handleCoords = it }
                                    .pointerInput(k, reorderEnabled) {
                                        if (!reorderEnabled) return@pointerInput
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            val curListAtDown = latestLocalItems
                                            val idx = curListAtDown.indexOfFirst { itemKey(it) == k }
                                            val col = columnCoords
                                            val hc = handleCoords
                                            if (idx < 0 || col == null || hc == null || !col.isAttached || !hc.isAttached) {
                                                return@awaitEachGesture
                                            }
                                            down.consume()
                                            ++dragSessionId
                                            settlingKey = null
                                            draggingKey = k
                                            dragStartIndex = idx
                                            activeDragDeltaY = 0f
                                            dragStartColumnY = col.localPositionOf(hc, down.position).y
                                            uiScope.launch { settleDeltaAnim.snapTo(0f) }
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)

                                            try {
                                                while (true) {
                                                    val event = awaitPointerEvent()
                                                    val change = event.changes.firstOrNull { it.id == down.id }
                                                        ?: event.changes.firstOrNull()
                                                        ?: break
                                                    if (!change.pressed) {
                                                        change.consume()
                                                        break
                                                    }
                                                    change.consume()
                                                    if (draggingKey != k) continue
                                                    val curList = latestLocalItems
                                                    val curIdx = curList.indexOfFirst { itemKey(it) == k }
                                                    val curCol = columnCoords
                                                    val curHc = handleCoords
                                                    if (curIdx < 0 || curCol == null || curHc == null || !curCol.isAttached || !curHc.isAttached) {
                                                        continue
                                                    }
                                                    val pointerColY = curCol.localPositionOf(curHc, change.position).y
                                                    val rawDeltaY = pointerColY - dragStartColumnY
                                                    val currentStep = avgStepPx.coerceAtLeast(36f)
                                                    val dampedDelta = applyReorderBoundaryDamping(
                                                        rawDeltaY = rawDeltaY,
                                                        startIndex = dragStartIndex,
                                                        itemCount = curList.size,
                                                        stepPx = currentStep,
                                                    )
                                                    activeDragDeltaY = dampedDelta
                                                    val desiredIdx = computeNextReorderIndex(
                                                        curIndex = curIdx,
                                                        startIndex = dragStartIndex,
                                                        totalDeltaY = dampedDelta,
                                                        stepPx = currentStep,
                                                        itemCount = curList.size,
                                                    )
                                                    if (desiredIdx != curIdx) {
                                                        val mutable = curList.toMutableList()
                                                        val moved = mutable.removeAt(curIdx)
                                                        mutable.add(desiredIdx, moved)
                                                        localItems = mutable
                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    }
                                                }
                                            } finally {
                                                finishDrag()
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                EvoSymbolIcon(
                                    symbol = MiuixIcons.Symbol.DrawerListHandle,
                                    contentDescription = "上下拖拽排序",
                                    tint = if (isDragging) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurfaceVariantActions,
                                    size = EvoIcons.SizeRow,
                                )
                            }
                        }
                    }

                    rowContent(item, isDragging, dragHandle)
                }
            }
        }
    }
}

@Composable
fun AppIconView(
    packageName: String,
    fallbackLetter: String,
    size: Dp = 44.dp,
    customIconPath: String = "",
    modifier: Modifier = Modifier,
) {
    val initialBitmap = remember(packageName, customIconPath) {
        when {
            customIconPath.isNotBlank() -> IconStorage.getCachedBitmap(customIconPath)
            packageName.isNotBlank() -> SearchEvoApp.instance.searchRepository.getCachedAppIconBitmap(packageName)
            else -> null
        }
    }
    var bitmap by remember(packageName, customIconPath) { mutableStateOf(initialBitmap) }

    LaunchedEffect(packageName, customIconPath) {
        if (bitmap != null) return@LaunchedEffect
        if (customIconPath.isBlank() && packageName.isBlank()) return@LaunchedEffect
        bitmap = withContext(Dispatchers.IO) {
            if (customIconPath.isNotBlank()) {
                IconStorage.loadBitmap(customIconPath)
            } else {
                SearchEvoApp.instance.searchRepository.getAppIconBitmap(packageName)
            }
        }
    }

    val radius = size * 0.24f
    val imageBitmap = remember(bitmap) { bitmap?.asImageBitmap() }
    if (imageBitmap != null) {
        Image(
            bitmap = imageBitmap,
            contentDescription = null,
            modifier = modifier
                .size(size)
                .squircleClip(radius),
        )
    } else {
        Box(
            modifier = modifier
                .size(size)
                .squircleBackground(MiuixTheme.colorScheme.tertiaryContainer, radius),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = fallbackLetter.take(1).uppercase(),
                style = if (size <= 24.dp) MiuixTheme.textStyles.footnote2 else MiuixTheme.textStyles.title4,
                color = MiuixTheme.colorScheme.onTertiaryContainer,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
fun BuiltinActionIconView(
    action: EdgeTriggerAction,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    Image(
        painter = painterResource(BuiltinActionIcons.drawableResFor(action)),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .squircleClip(size * 0.24f),
    )
}

@Composable
fun ShellShortcutIconView(
    size: Dp = 38.dp,
    modifier: Modifier = Modifier,
) {
    Image(
        painter = painterResource(R.drawable.ic_shortcut_shell),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .squircleClip(size * 0.24f),
    )
}

@Composable
fun ShortcutIconView(
    shortcut: AppShortcutItem,
    size: Dp = 38.dp,
    modifier: Modifier = Modifier,
) {
    when {
        shortcut.customIconPath.isNotBlank() -> AppIconView(
            packageName = "",
            fallbackLetter = shortcut.name,
            customIconPath = shortcut.customIconPath,
            size = size,
            modifier = modifier,
        )
        shortcut.isShellShortcut -> ShellShortcutIconView(
            size = size,
            modifier = modifier,
        )
        else -> AppIconView(
            packageName = shortcut.packageName,
            fallbackLetter = shortcut.name,
            customIconPath = shortcut.customIconPath,
            size = size,
            modifier = modifier,
        )
    }
}

@Composable
fun WheelSlotIconView(
    slot: WheelSlotItem,
    size: Dp = 34.dp,
    modifier: Modifier = Modifier,
) {
    when {
        slot.customIconPath.isNotBlank() -> AppIconView(
            packageName = "",
            fallbackLetter = slot.label,
            customIconPath = slot.customIconPath,
            size = size,
            modifier = modifier,
        )
        slot.type == WheelSlotType.BUILTIN -> BuiltinActionIconView(
            action = slot.action,
            size = size,
            modifier = modifier,
        )
        slot.isShellShortcut -> ShellShortcutIconView(
            size = size,
            modifier = modifier,
        )
        else -> AppIconView(
            packageName = slot.packageName,
            fallbackLetter = slot.label,
            customIconPath = slot.customIconPath,
            size = size,
            modifier = modifier,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JiebaTokenFlow(
    tokens: List<String>,
    selectedIndices: List<Int>,
    onToggleIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
    maxTokens: Int = Int.MAX_VALUE,
    chipCornerDp: Dp = 10.dp,
    spacingDp: Dp = 6.dp,
    horizontalPaddingDp: Dp = 10.dp,
    verticalPaddingDp: Dp = 6.dp,
    showBorder: Boolean = false,
) {
    val visibleTokens = if (tokens.size > maxTokens) tokens.take(maxTokens) else tokens
    val chipBounds = remember(visibleTokens.size) { mutableMapOf<Int, Rect>() }
    val density = LocalDensity.current
    val gapTolerancePx = with(density) { (spacingDp + 4.dp).toPx() }
    val haptics = LocalHapticFeedback.current
    val latestSelected by rememberUpdatedState(selectedIndices.toSet())
    val latestOnToggle by rememberUpdatedState(onToggleIndex)

    fun findChipAt(pos: Offset): Int? {
        for ((idx, r) in chipBounds) {
            if (r.contains(pos)) return idx
        }
        var bestIdx: Int? = null
        var bestDistSq = Float.MAX_VALUE
        for ((idx, r) in chipBounds) {
            if (pos.x < r.left - gapTolerancePx || pos.x > r.right + gapTolerancePx ||
                pos.y < r.top - gapTolerancePx || pos.y > r.bottom + gapTolerancePx
            ) continue
            val dx = when {
                pos.x < r.left -> r.left - pos.x
                pos.x > r.right -> pos.x - r.right
                else -> 0f
            }
            val dy = when {
                pos.y < r.top -> r.top - pos.y
                pos.y > r.bottom -> pos.y - r.bottom
                else -> 0f
            }
            val d2 = dx * dx + dy * dy
            if (d2 < bestDistSq) {
                bestDistSq = d2
                bestIdx = idx
            }
        }
        return bestIdx
    }

    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(visibleTokens, gapTolerancePx, haptics) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val startIdx = findChipAt(down.position) ?: return@awaitEachGesture
                    val baseline = latestSelected
                    val working = baseline.toMutableSet()
                    val desiredState = startIdx !in baseline
                    val touchSlop = viewConfiguration.touchSlop
                    var sweepActive = false
                    var lastRange: IntRange? = null

                    fun applyRange(range: IntRange) {
                        for (idx in 0 until visibleTokens.size) {
                            val target = if (idx in range) desiredState else (idx in baseline)
                            if (working.contains(idx) != target) {
                                if (target) working.add(idx) else working.remove(idx)
                                latestOnToggle(idx)
                            }
                        }
                    }

                    while (true) {
                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (change.isConsumed) break
                        if (!change.pressed) {
                            if (sweepActive) change.consume()
                            break
                        }
                        val dx = change.position.x - down.position.x
                        val dy = change.position.y - down.position.y
                        val curIdx = findChipAt(change.position)

                        if (!sweepActive) {
                            if (abs(dy) > touchSlop && abs(dy) > abs(dx) * 1.25f) {
                                // Yield immediately to parent vertical scroll
                                break
                            }
                            if (abs(dx) > touchSlop && abs(dx) >= abs(dy)) {
                                sweepActive = true
                            }
                        }

                        if (sweepActive) {
                            change.consume()
                            val endIdx = curIdx ?: continue
                            val range = minOf(startIdx, endIdx)..maxOf(startIdx, endIdx)
                            if (range != lastRange) {
                                lastRange = range
                                applyRange(range)
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    }
                }
            },
        horizontalArrangement = Arrangement.spacedBy(spacingDp),
        verticalArrangement = Arrangement.spacedBy(spacingDp),
    ) {
        visibleTokens.forEachIndexed { idx, token ->
            val selected = idx in selectedIndices
            val baseMod = Modifier
                .onGloballyPositioned { coords ->
                    chipBounds[idx] = coords.boundsInParent()
                }
                .squircleClip(chipCornerDp)
                .squircleBackground(
                    if (selected) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.surfaceContainerHigh,
                    chipCornerDp,
                )
            val borderMod = if (showBorder) {
                baseMod.squircleBorder(
                    width = 1.dp,
                    color = if (selected) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.outline.copy(alpha = 0.25f),
                    cornerRadius = chipCornerDp,
                )
            } else {
                baseMod
            }
            Box(
                modifier = borderMod
                    .selectable(selected = selected, onClick = { onToggleIndex(idx) })
                    .padding(horizontal = horizontalPaddingDp, vertical = verticalPaddingDp),
            ) {
                Text(
                    text = token,
                    style = MiuixTheme.textStyles.body2,
                    color = if (selected) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.onSurface,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                )
            }
        }
    }
}

@Composable
fun EngineItemChip(
    engine: SearchEngine,
    displayMode: ItemDisplayMode,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val showIcon = displayMode != ItemDisplayMode.TEXT_ONLY
    val showText = displayMode != ItemDisplayMode.ICON_ONLY

    Box(
        modifier = modifier
            .squircleClip(10.dp)
            .squircleBackground(containerColor, 10.dp)
            .clickable(onClick = onClick)
            .padding(
                horizontal = if (showText) 11.dp else 8.dp,
                vertical = 6.dp,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (showIcon) {
                AppIconView(
                    packageName = "",
                    fallbackLetter = engine.shortLabel.ifBlank { engine.name },
                    customIconPath = engine.customIconPath,
                    size = if (showText) 18.dp else 22.dp,
                )
            }
            if (showIcon && showText) {
                Spacer(Modifier.width(6.dp))
            }
            if (showText) {
                Text(
                    text = engine.name,
                    style = MiuixTheme.textStyles.footnote1,
                    color = contentColor,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
fun PinActionButton(
    isPinned: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier,
        backgroundColor = if (isPinned) MiuixTheme.colorScheme.secondaryContainer else Color.Unspecified,
    ) {
        EvoSymbolIcon(
            symbol = MiuixIcons.Symbol.Pin,
            contentDescription = if (isPinned) "取消置顶" else "置顶",
            tint = if (isPinned) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.onSurfaceVariantActions,
            size = EvoIcons.SizeRow,
        )
    }
}

@Composable
fun GroupedCardItemContainer(
    index: Int,
    totalCount: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val isFirst = index == 0
    val isLast = index == totalCount - 1
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(bottom = if (isLast) 12.dp else 0.dp)
            .squircleSurface(
                color = MiuixTheme.colorScheme.surfaceContainer,
                topStart = if (isFirst) 16.dp else 0.dp,
                topEnd = if (isFirst) 16.dp else 0.dp,
                bottomEnd = if (isLast) 16.dp else 0.dp,
                bottomStart = if (isLast) 16.dp else 0.dp,
            )
            .padding(
                top = if (isFirst) 4.dp else 0.dp,
                bottom = if (isLast) 4.dp else 0.dp,
            ),
    ) {
        content()
    }
}

@Composable
fun SymbolBadge(
    symbol: VariableSymbol,
    containerColor: Color = MiuixTheme.colorScheme.tertiaryContainer,
    iconTint: Color = MiuixTheme.colorScheme.onSurfaceVariantActions,
    size: Dp = 40.dp,
    iconSize: Dp = EvoIcons.SizeAction,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .squircleBackground(containerColor, size * 0.28f),
        contentAlignment = Alignment.Center,
    ) {
        EvoSymbolIcon(
            symbol = symbol,
            contentDescription = null,
            tint = iconTint,
            size = iconSize,
        )
    }
}
