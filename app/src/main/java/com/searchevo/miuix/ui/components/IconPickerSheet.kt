package com.searchevo.miuix.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.searchevo.miuix.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollHorizontal
import top.yukonga.miuix.kmp.utils.overScrollVertical

private val IconCellShape = RoundedCornerShape(12.dp)

/** Gallery or built-in Miuix Icons Symbol (920) and Lucide (2,197), with selectable badge styles. */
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
    var packTab by remember { mutableIntStateOf(0) }
    var selectedStyle by remember { mutableStateOf(IconBadgeStyle.OCEAN_BLUE) }
    var save by remember(show, iconStorageKey) { mutableStateOf<(suspend () -> String?)?>(null) }
    val searchState = rememberTextFieldState()
    val saving = save != null
    val controlsEnabled = show && !saving
    GlassBottomSheet(
        show = show,
        onDismissRequest = onDismiss,
        onDismissFinished = {
            if (!show) {
                searchState.setTextAndPlaceCursorAtEnd("")
                IconLibraryRenderer.trimMemory()
            }
        },
        allowDismiss = !saving,
        backdrop = backdrop,
        title = stringResource(R.string.editor_icon_title),
    ) { innerPadding ->
        val focus = LocalFocusManager.current
        val miuixGrid = rememberLazyGridState()
        val lucideGrid = rememberLazyGridState()
        val stylesList = rememberLazyListState(initialFirstVisibleItemIndex = selectedStyle.ordinal)
        val isMiuix = packTab == 0
        val packName = if (isMiuix) "Miuix" else "Lucide"
        val key = iconStorageKey.ifBlank { "custom" }
        // Saving or resetting changes the owner's draft before the closing animation is over.
        var showReset by remember { mutableStateOf(hasCustomIcon) }
        LaunchedEffect(show, iconStorageKey) { if (show) showReset = hasCustomIcon }
        var saveFailed by remember { mutableStateOf(false) }
        var miuix by remember { mutableStateOf(MiuixIconsCatalog.peekCached()) }
        var lucide by remember { mutableStateOf(LucideIconsCatalog.peekCached()) }
        var retry by remember { mutableIntStateOf(0) }

        // Null means not loaded, empty means failed. Cancellation never leaves a busy latch set.
        LaunchedEffect(show, packTab, retry) {
            if (!show) return@LaunchedEffect
            if (isMiuix && miuix == null) {
                miuix = loadIconCatalog { MiuixIconsCatalog.load() }
            } else if (!isMiuix && lucide == null) {
                lucide = loadIconCatalog { LucideIconsCatalog.load(context) }
            }
        }
        LaunchedEffect(save) {
            val write = save ?: return@LaunchedEffect
            saveFailed = false
            val path = try {
                write()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
            save = null
            if (path == null) {
                saveFailed = true
            } else {
                onIconSaved(path)
                onDismiss()
            }
        }

        val query = searchState.text.toString().trim().lowercase()
        val miuixMatches = if (isMiuix) filteredIcons(miuix, query, show) { it.searchBlob } else null
        val lucideMatches = if (!isMiuix) filteredIcons(lucide, query, show) { it.searchBlob } else null
        val loaded = if (isMiuix) miuix else lucide
        val matches = if (isMiuix) miuixMatches else lucideMatches
        val gallery: @Composable () -> Unit = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                EditorActionButton(
                    text = stringResource(R.string.editor_icon_gallery),
                    onClick = {
                        if (!controlsEnabled) return@EditorActionButton
                        focus.clearFocus()
                        onDismiss()
                        onPickFromGallery()
                    },
                    role = GlassDialogButtonRole.Primary,
                    enabled = controlsEnabled,
                    modifier = Modifier.weight(1f),
                )
                if (showReset && onResetDefault != null) {
                    EditorActionButton(
                        text = stringResource(R.string.editor_reset),
                        onClick = {
                            if (!controlsEnabled) return@EditorActionButton
                            focus.clearFocus()
                            onResetDefault()
                            onDismiss()
                        },
                        enabled = controlsEnabled,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        val tabs: @Composable () -> Unit = {
            SheetGlassTabRow(
                tabs = listOf(
                    stringResource(R.string.editor_icon_pack, "Miuix", MiuixIconsCatalog.TOTAL_COUNT),
                    stringResource(R.string.editor_icon_pack, "Lucide", LucideIconsCatalog.TOTAL_COUNT),
                ),
                selectedIndex = packTab,
                onSelect = { if (controlsEnabled) packTab = it },
                backdrop = backdrop,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        val swatches: @Composable () -> Unit = {
            LazyRow(
                state = stylesList,
                modifier = Modifier.fillMaxWidth().selectableGroup().overScrollHorizontal(),
                overscrollEffect = null,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items(IconBadgeStyle.entries, key = { it.name }) { style ->
                    val selected = selectedStyle == style
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier
                            .widthIn(min = 50.dp)
                            .clip(IconCellShape)
                            .selectable(selected, enabled = controlsEnabled, role = Role.RadioButton) { selectedStyle = style }
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                    ) {
                        val ring = if (selected) Modifier.border(2.dp, MiuixTheme.colorScheme.primary, IconCellShape) else Modifier
                        Box(ring.padding(4.dp)) {
                            IconBadgePreviewBox(style = style, size = 28.dp) { _, glyph ->
                                Box(Modifier.size(8.dp).background(glyph, CircleShape))
                            }
                        }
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
        }
        BoxWithConstraints(Modifier.editorSheetBody(innerPadding).heightIn(max = 640.dp)) {
            val labelSize = MiuixTheme.textStyles.footnote2.fontSize
            val labelDp = with(LocalDensity.current) { labelSize.toDp() }
            // With the IME open, move optional controls into the grid rather than crushing the results.
            val compact = maxHeight < 300.dp + labelDp * 6
            val short = maxHeight < 138.dp + labelDp * 4
            LaunchedEffect(query) {
                val first = if (compact && query.isNotEmpty()) 1 else 0
                miuixGrid.requestScrollToItem(first)
                lucideGrid.requestScrollToItem(first)
            }
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (!compact) gallery()
                if (!short) tabs()
                SheetFilterField(searchState, stringResource(R.string.editor_icon_search))
                if (!compact) swatches()
                if (saving) EditorNote(stringResource(R.string.editor_icon_saving))
                if (saveFailed) EditorNote(stringResource(R.string.editor_icon_save_failed), isError = true)
                LazyVerticalGrid(
                    state = if (isMiuix) miuixGrid else lucideGrid,
                    columns = GridCells.Adaptive(minSize = maxOf(66.dp, labelDp * 4 + 10.dp)),
                    modifier = Modifier.fillMaxWidth().weight(1f).overScrollVertical(),
                    overscrollEffect = null,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                ) {
                    if (compact) {
                        item(key = "controls", span = { GridItemSpan(maxLineSpan) }, contentType = "controls") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                if (short) tabs()
                                gallery()
                                swatches()
                            }
                        }
                    }
                    when {
                        loaded != null && loaded.isEmpty() -> item(key = "failed", span = { GridItemSpan(maxLineSpan) }) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                EditorNote(stringResource(R.string.editor_icon_load_failed, packName), isError = true)
                                SheetTextAction(stringResource(R.string.editor_icon_retry), {
                                    if (isMiuix) miuix = null else lucide = null
                                    retry++
                                })
                            }
                        }
                        matches == null -> item(key = "loading", span = { GridItemSpan(maxLineSpan) }) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            ) {
                                InfiniteProgressIndicator(color = MiuixTheme.colorScheme.primary, size = 20.dp)
                                EditorNote(stringResource(R.string.editor_icon_loading, packName))
                            }
                        }
                        matches.isEmpty() -> item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                            EditorNote(stringResource(R.string.editor_icon_empty))
                        }
                        isMiuix -> items(
                            miuixMatches.orEmpty(), key = { "miuix_${it.id}" }, contentType = { "miuix" },
                        ) { entry ->
                            IconLibraryGridCell(
                                label = entry.label,
                                enabled = show && !saving,
                                onClick = {
                                    if (save == null) {
                                        val style = selectedStyle
                                        save = { IconLibraryRenderer.saveMiuixIcon(context, entry, style, key) }
                                    }
                                },
                            ) {
                                MiuixLibraryIconPreview(entry, selectedStyle, size = 42.dp)
                            }
                        }
                        else -> items(
                            lucideMatches.orEmpty(), key = { "lucide_${it.id}" }, contentType = { "lucide" },
                        ) { entry ->
                            IconLibraryGridCell(
                                label = entry.label,
                                enabled = show && !saving,
                                onClick = {
                                    if (save == null) {
                                        val style = selectedStyle
                                        save = { IconLibraryRenderer.saveLucideIcon(context, entry, style, key) }
                                    }
                                },
                            ) {
                                LucideLibraryIconPreview(entry, selectedStyle, size = 42.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}

private suspend fun <T> loadIconCatalog(load: suspend () -> List<T>): List<T> = try {
    load()
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (_: Exception) {
    emptyList()
}

@Composable
private fun <T> filteredIcons(entries: List<T>?, query: String, show: Boolean, searchBlob: (T) -> String): List<T>? {
    if (entries.isNullOrEmpty() || query.isBlank()) return entries
    var result by remember(entries) { mutableStateOf<List<T>?>(null) }
    LaunchedEffect(entries, query, show) {
        if (!show) return@LaunchedEffect
        delay(80)
        result = withContext(Dispatchers.Default) {
            val tokens = query.split(' ').filter { it.isNotBlank() }
            entries.filter { entry -> tokens.all { it in searchBlob(entry) } }
        }
    }
    return result
}

@Composable
private fun IconLibraryGridCell(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    preview: @Composable () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(IconCellShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
    ) {
        Box(Modifier.clearAndSetSemantics {}) { preview() }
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
