package com.searchevo.miuix.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Photos
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val IconCellShape = RoundedCornerShape(12.dp)
private val SwatchShape = RoundedCornerShape(8.dp)
private val SwatchDotShape = RoundedCornerShape(4.dp)

/**
 * Unified icon chooser supporting two modes:
 * 1) Direct image picking from system gallery (+ optional reset to default).
 * 2) Built-in vector icon library: full Miuix Icons Symbol (580) + full Lucide 1.92.0 (2,197),
 *    loaded asynchronously off the main thread with debounced background filtering and
 *    11 badge/transparent color styles.
 *
 * Always kept composed per Miuix GlassBottomSheet lifecycle rules.
 */
@Composable
fun IconPickerSheet(
    show: Boolean,
    backdrop: Backdrop?,
    iconStorageKey: String,
    hasCustomIcon: Boolean = false,
    onDismiss: () -> Unit,
    onPickFromGallery: () -> Unit,
    onResetDefault: (() -> Unit)? = null,
    onIconSaved: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isMounted by remember { mutableStateOf(false) }
    var packTab by remember { mutableIntStateOf(0) } // 0 = Miuix Icons, 1 = Lucide
    var selectedStyle by remember { mutableStateOf(IconBadgeStyle.OCEAN_BLUE) }
    var isSaving by remember { mutableStateOf(false) }
    val searchState = rememberTextFieldState()

    var miuixEntries by remember { mutableStateOf(MiuixIconsCatalog.peekCached().orEmpty()) }
    var lucideEntries by remember { mutableStateOf(LucideIconsCatalog.peekCached().orEmpty()) }
    var filteredMiuix by remember { mutableStateOf(miuixEntries) }
    var filteredLucide by remember { mutableStateOf(lucideEntries) }
    var miuixLoading by remember { mutableStateOf(false) }
    var lucideLoading by remember { mutableStateOf(false) }

    val miuixGridState = rememberLazyGridState()
    val lucideGridState = rememberLazyGridState()

    LaunchedEffect(show) {
        if (show) {
            isMounted = true
            isSaving = false
        }
    }

    // Load Miuix catalog off the main thread on first open so opening spring animation never drops frames.
    LaunchedEffect(isMounted) {
        if (isMounted && miuixEntries.isEmpty() && !miuixLoading) {
            miuixLoading = true
            miuixEntries = MiuixIconsCatalog.load()
            miuixLoading = false
        }
    }

    // Load full Lucide 1.92.0 catalog lazily on Dispatchers.IO when switching to Lucide tab (or after Miuix settles).
    LaunchedEffect(isMounted, packTab) {
        if (isMounted && packTab == 1 && lucideEntries.isEmpty() && !lucideLoading) {
            lucideLoading = true
            lucideEntries = LucideIconsCatalog.load(context)
            lucideLoading = false
        }
    }

    // Debounced off-main-thread filtering against pre-lowercased searchBlob so typing stays 120fps.
    val rawQuery = searchState.text.toString()
    LaunchedEffect(isMounted, packTab, rawQuery, miuixEntries, lucideEntries) {
        if (!isMounted) return@LaunchedEffect
        val q = rawQuery.trim().lowercase()
        if (q.isNotEmpty()) delay(80L)
        if (packTab == 0) {
            val next = if (q.isEmpty()) {
                miuixEntries
            } else {
                withContext(Dispatchers.Default) {
                    val tokens = q.split(' ').filter { it.isNotEmpty() }
                    miuixEntries.filter { entry -> tokens.all { it in entry.searchBlob } }
                }
            }
            filteredMiuix = next
            if (q.isNotEmpty()) miuixGridState.scrollToItem(0)
        } else {
            val next = if (q.isEmpty()) {
                lucideEntries
            } else {
                withContext(Dispatchers.Default) {
                    val tokens = q.split(' ').filter { it.isNotEmpty() }
                    lucideEntries.filter { entry -> tokens.all { it in entry.searchBlob } }
                }
            }
            filteredLucide = next
            if (q.isNotEmpty()) lucideGridState.scrollToItem(0)
        }
    }

    GlassBottomSheet(
        show = show,
        onDismissRequest = onDismiss,
        onDismissFinished = {
            if (!show) {
                isMounted = false
                isSaving = false
                searchState.setTextAndPlaceCursorAtEnd("")
            }
        },
        backdrop = backdrop,
        progressiveBlur = false,
        title = "更换图标",
    ) { _ ->
        if (!isMounted) return@GlassBottomSheet
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(600.dp)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Section 1: Direct photo pick (+ optional reset)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassDialogButton(
                    onClick = {
                        onDismiss()
                        onPickFromGallery()
                    },
                    role = GlassDialogButtonRole.Primary,
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        EvoSymbolIcon(
                            symbol = MiuixIcons.Symbol.Photos,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onPrimary,
                            size = 18.dp,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "直接取图（相册）",
                            style = MiuixTheme.textStyles.button,
                            color = MiuixTheme.colorScheme.onPrimary,
                        )
                    }
                }
                if (hasCustomIcon && onResetDefault != null) {
                    GlassDialogButton(
                        onClick = {
                            onResetDefault()
                            onDismiss()
                        },
                        role = GlassDialogButtonRole.Normal,
                    ) {
                        Text(
                            text = "恢复默认",
                            style = MiuixTheme.textStyles.button,
                            color = MiuixTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // Section 2: Icon library (full Miuix Icons + full Lucide)
            SheetGlassTabRow(
                tabs = listOf(
                    "Miuix (${if (miuixEntries.isNotEmpty()) miuixEntries.size else MiuixIconsCatalog.TOTAL_COUNT})",
                    "Lucide (${if (lucideEntries.isNotEmpty()) lucideEntries.size else LucideIconsCatalog.TOTAL_COUNT})",
                ),
                selectedIndex = packTab,
                onSelect = { packTab = it },
                backdrop = backdrop,
                modifier = Modifier.fillMaxWidth(),
            )

            GlassTextField(
                state = searchState,
                label = "搜索图标（中文 / 英文，如：终端、wifi、设置）…",
                useLabelAsPlaceholder = true,
                lineLimits = TextFieldLineLimits.SingleLine,
                modifier = Modifier.fillMaxWidth(),
            )

            // Badge style swatches
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items(IconBadgeStyle.entries, key = { it.name }) { style ->
                    val selected = style == selectedStyle
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(SwatchShape)
                            .clickable { selectedStyle = style }
                            .padding(horizontal = 3.dp, vertical = 2.dp),
                    ) {
                        val swatchBg = if (style.transparentBg) {
                            Modifier
                                .size(28.dp)
                                .clip(SwatchShape)
                                .background(
                                    if (style == IconBadgeStyle.TRANSPARENT_WHITE) Color(0xFF1F2937)
                                    else Color(0xFFE5E7EB),
                                    SwatchShape,
                                )
                        } else {
                            Modifier
                                .size(28.dp)
                                .clip(SwatchShape)
                                .background(IconLibraryRenderer.styleBrushes.getValue(style), SwatchShape)
                        }
                        Box(
                            modifier = swatchBg.border(
                                width = if (selected) 2.dp else 0.75.dp,
                                color = if (selected) MiuixTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.28f),
                                shape = SwatchShape,
                            ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(SwatchDotShape)
                                    .background(Color(style.glyphArgb), SwatchDotShape),
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = style.label,
                            style = MiuixTheme.textStyles.footnote2,
                            color = if (selected) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Virtualized icon grid with separate scroll state per pack
            val isLoading = (packTab == 0 && miuixLoading) || (packTab == 1 && lucideLoading)
            val isEmptyResult = !isLoading && (
                (packTab == 0 && filteredMiuix.isEmpty()) ||
                    (packTab == 1 && filteredLucide.isEmpty())
                )

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (packTab == 0) "正在加载 Miuix 图标库…" else "正在加载 Lucide 全量图标库…",
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            } else if (isEmptyResult) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "未找到匹配的图标，试试换个关键词",
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            } else if (packTab == 0) {
                LazyVerticalGrid(
                    state = miuixGridState,
                    columns = GridCells.Adaptive(minSize = 68.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                ) {
                    items(
                        items = filteredMiuix,
                        key = { "miuix_${it.id}" },
                        contentType = { "miuix_icon" },
                    ) { entry ->
                        IconLibraryGridCell(
                            label = entry.label,
                            onClick = {
                                if (isSaving) return@IconLibraryGridCell
                                isSaving = true
                                scope.launch {
                                    val saved = IconLibraryRenderer.saveMiuixIcon(
                                        context = context,
                                        entry = entry,
                                        style = selectedStyle,
                                        key = iconStorageKey.ifBlank { "custom" },
                                    )
                                    isSaving = false
                                    if (saved != null) {
                                        onIconSaved(saved)
                                        onDismiss()
                                    }
                                }
                            },
                        ) {
                            MiuixLibraryIconPreview(
                                entry = entry,
                                style = selectedStyle,
                                size = 42.dp,
                            )
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    state = lucideGridState,
                    columns = GridCells.Adaptive(minSize = 68.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                ) {
                    items(
                        items = filteredLucide,
                        key = { "lucide_${it.id}" },
                        contentType = { "lucide_icon" },
                    ) { entry ->
                        IconLibraryGridCell(
                            label = entry.label,
                            onClick = {
                                if (isSaving) return@IconLibraryGridCell
                                isSaving = true
                                scope.launch {
                                    val saved = IconLibraryRenderer.saveLucideIcon(
                                        context = context,
                                        entry = entry,
                                        style = selectedStyle,
                                        key = iconStorageKey.ifBlank { "custom" },
                                    )
                                    isSaving = false
                                    if (saved != null) {
                                        onIconSaved(saved)
                                        onDismiss()
                                    }
                                }
                            },
                        ) {
                            LucideLibraryIconPreview(
                                entry = entry,
                                style = selectedStyle,
                                size = 42.dp,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IconLibraryGridCell(
    label: String,
    onClick: () -> Unit,
    preview: @Composable () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .clip(IconCellShape)
            .background(MiuixTheme.colorScheme.surfaceContainer, IconCellShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 7.dp),
    ) {
        preview()
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
