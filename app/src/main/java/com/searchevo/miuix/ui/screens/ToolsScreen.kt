package com.searchevo.miuix.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.searchevo.miuix.R
import com.searchevo.miuix.SearchEvoApp
import com.searchevo.miuix.data.SearchEngine
import com.searchevo.miuix.data.UserSettings
import com.searchevo.miuix.data.sortedEnabledEngines
import com.searchevo.miuix.ui.components.EvoIcons
import com.searchevo.miuix.ui.components.EvoSymbolIcon
import com.searchevo.miuix.ui.components.JiebaTokenFlow
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Clear
import top.yukonga.miuix.kmp.icon.symbol.FullScreen
import top.yukonga.miuix.kmp.icon.symbol.Paste
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private const val QuickTokenLimit = 64

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ToolsScreen(
    settings: UserSettings,
    topPadding: Dp,
    bottomPadding: Dp,
    scrollBehavior: ScrollBehavior,
    listState: LazyListState,
    onOpenQrScan: () -> Unit,
    onOpenOcrGallery: () -> Unit,
    onOpenFullJieba: (String) -> Unit,
    onToggleSingleChar: (Boolean) -> Unit,
    onSearchEngine: (SearchEngine, String) -> Unit,
    onCopyText: (String, String) -> Unit,
    onReadClipboard: () -> String,
) {
    val quickTextState = rememberTextFieldState()
    val quickText = quickTextState.text.toString()
    val singleChar = settings.jiebaSingleCharMode
    var tokens by remember(quickText, singleChar) { mutableStateOf<List<String>>(emptyList()) }
    val selectedIndices = remember(quickText, singleChar) { mutableStateListOf<Int>() }
    val enabledEngines = remember(settings.engines, settings.pinnedEngineIds, settings.engineUsageCounts) {
        settings.sortedEnabledEngines().take(5)
    }

    LaunchedEffect(quickText, singleChar) {
        tokens = SearchEvoApp.instance.jiebaSegmenter.segment(quickText, singleChar)
    }

    val chosenText = remember(tokens, selectedIndices.toList(), quickText) {
        if (selectedIndices.isEmpty()) quickText.trim()
        else selectedIndices.sorted().mapNotNull { tokens.getOrNull(it) }.joinToString("")
    }

    val cardModifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp)
        .padding(bottom = 12.dp)

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 780.dp)
                .fillMaxSize()
                .scrollEndHaptic()
                .overScrollVertical(onOffsetChanged = { scrollBehavior.state.overscrollOffset = it })
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            overscrollEffect = null,
            contentPadding = PaddingValues(
                top = topPadding,
                bottom = bottomPadding + 16.dp,
            ),
        ) {
            item(key = "quick_tools", contentType = "card") {
                SmallTitle(text = stringResource(R.string.tools_common), modifier = Modifier.semantics { heading() })
                Card(modifier = cardModifier) {
                    ArrowPreference(
                        title = stringResource(R.string.qr_scan_title),
                        summary = stringResource(R.string.tools_scan_summary),
                        onClick = onOpenQrScan,
                    )
                    ArrowPreference(
                        title = stringResource(R.string.tools_image_ocr),
                        summary = stringResource(R.string.tools_image_ocr_summary),
                        onClick = onOpenOcrGallery,
                    )
                }
            }

            item(key = "jieba_title", contentType = "section_header") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SmallTitle(
                        text = stringResource(R.string.tools_segment_text),
                        modifier = Modifier.weight(1f).semantics { heading() },
                        insideMargin = PaddingValues(start = 28.dp, top = 8.dp, bottom = 8.dp),
                    )
                    IconButton(
                        onClick = {
                            val clip = onReadClipboard()
                            if (clip.isNotBlank()) quickTextState.setTextAndPlaceCursorAtEnd(clip)
                        },
                        minWidth = 48.dp,
                        minHeight = 48.dp,
                    ) {
                        EvoSymbolIcon(
                            symbol = MiuixIcons.Symbol.Paste,
                            contentDescription = stringResource(R.string.page_paste),
                            tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                            size = EvoIcons.SizeRow,
                        )
                    }
                    IconButton(
                        onClick = { onOpenFullJieba(quickText) },
                        minWidth = 48.dp,
                        minHeight = 48.dp,
                    ) {
                        EvoSymbolIcon(
                            symbol = MiuixIcons.Symbol.FullScreen,
                            contentDescription = stringResource(R.string.tools_full_screen),
                            tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                            size = EvoIcons.SizeRow,
                        )
                    }
                }
            }

            item(key = "jieba_card", contentType = "card") {
                Card(modifier = cardModifier) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        TextField(
                            state = quickTextState,
                            label = stringResource(R.string.page_segment_hint),
                            useLabelAsPlaceholder = true,
                            cornerRadius = 12.dp,
                            lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 2, maxHeightInLines = 4),
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = if (quickText.isNotEmpty()) {
                                {
                                    ClearAction(stringResource(R.string.page_clear_input)) {
                                        quickTextState.setTextAndPlaceCursorAtEnd("")
                                    }
                                }
                            } else null,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth().selectableGroup(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(false, true).forEach { byCharacter ->
                                val active = byCharacter == singleChar
                                TextButton(
                                    text = stringResource(if (byCharacter) R.string.window_split_characters else R.string.window_smart_segment),
                                    onClick = { if (!active) onToggleSingleChar(byCharacter) },
                                    modifier = Modifier.weight(1f).semantics { selected = active },
                                    colors = if (active) ButtonDefaults.textButtonColorsPrimary() else ButtonDefaults.textButtonColors(),
                                    textStyle = if (active) MiuixTheme.textStyles.headline2 else MiuixTheme.textStyles.body1,
                                    minHeight = 48.dp,
                                    insideMargin = PaddingValues(8.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (tokens.isNotEmpty()) {
                item(key = "jieba_results", contentType = "card") {
                    SmallTitle(
                        text = stringResource(R.string.page_tokens, tokens.size),
                        modifier = Modifier.semantics { heading() },
                    )
                    Card(modifier = cardModifier) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            JiebaTokenFlow(
                                tokens = tokens,
                                selectedIndices = selectedIndices,
                                onToggleIndex = { idx ->
                                    if (idx in selectedIndices) selectedIndices.remove(idx) else selectedIndices.add(idx)
                                },
                                maxTokens = QuickTokenLimit,
                                spacingDp = 8.dp,
                                horizontalPaddingDp = 12.dp,
                                verticalPaddingDp = 10.dp,
                            )
                            if (tokens.size > QuickTokenLimit) {
                                Text(
                                    text = stringResource(R.string.page_token_limit, QuickTokenLimit),
                                    style = MiuixTheme.textStyles.body2,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                            val hasSelection = selectedIndices.isNotEmpty()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (hasSelection) {
                                        stringResource(R.string.window_tokens_selected, selectedIndices.size, chosenText)
                                    } else {
                                        stringResource(R.string.page_select_tokens)
                                    },
                                    style = MiuixTheme.textStyles.body2,
                                    color = if (hasSelection) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    maxLines = if (hasSelection) 2 else Int.MAX_VALUE,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (hasSelection) {
                                    ClearAction(stringResource(R.string.page_clear_selection)) { selectedIndices.clear() }
                                }
                            }
                            val clipboardLabel = stringResource(R.string.page_segment_clip)
                            TextButton(
                                text = stringResource(if (hasSelection) R.string.page_copy_selection else R.string.page_copy_all),
                                onClick = { onCopyText(clipboardLabel, chosenText) },
                                enabled = chosenText.isNotBlank(),
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.textButtonColorsPrimary(),
                                minHeight = 48.dp,
                            )
                            if (enabledEngines.isNotEmpty()) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    enabledEngines.forEach { engine ->
                                        TextButton(
                                            text = engine.name,
                                            onClick = { onSearchEngine(engine, chosenText) },
                                            enabled = chosenText.isNotBlank(),
                                            minHeight = 48.dp,
                                            insideMargin = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                            textStyle = MiuixTheme.textStyles.body1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClearAction(label: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, minWidth = 48.dp, minHeight = 48.dp) {
        EvoSymbolIcon(
            symbol = MiuixIcons.Symbol.Clear,
            contentDescription = label,
            tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
            size = EvoIcons.SizeAction,
        )
    }
}
