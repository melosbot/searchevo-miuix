package com.searchevo.miuix.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.font.FontWeight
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
import com.searchevo.miuix.ui.components.SymbolBadge
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.AiScan
import top.yukonga.miuix.kmp.icon.symbol.Clear
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.Scan
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ToolsScreen(
    settings: UserSettings,
    topPadding: Dp,
    bottomPadding: Dp,
    scrollBehavior: ScrollBehavior,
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
    var tokens by remember { mutableStateOf<List<String>>(emptyList()) }
    val selected = remember { mutableStateListOf<Int>() }
    val enabledEngines = remember(settings.engines, settings.pinnedEngineIds, settings.engineUsageCounts) {
        settings.sortedEnabledEngines().take(5)
    }

    LaunchedEffect(quickText, settings.jiebaSingleCharMode) {
        selected.clear()
        tokens = SearchEvoApp.instance.jiebaSegmenter.segment(quickText, settings.jiebaSingleCharMode)
    }

    val chosenText = remember(tokens, selected.toList(), quickText) {
        if (selected.isEmpty()) quickText.trim()
        else selected.sorted().mapNotNull { tokens.getOrNull(it) }.joinToString("")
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
            modifier = Modifier
                .widthIn(max = 780.dp)
                .fillMaxSize()
                .scrollEndHaptic()
                .overScrollVertical(onOffsetChanged = { scrollBehavior.state.overscrollOffset = it })
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            overscrollEffect = null,
            contentPadding = PaddingValues(
                top = topPadding + 4.dp,
                bottom = bottomPadding + 16.dp,
            ),
        ) {
            item(key = "quick_tools_title", contentType = "section_header") {
                SmallTitle(text = stringResource(R.string.tools_common))
            }
            item(key = "quick_tools_grid", contentType = "tool_grid") {
                Row(modifier = cardModifier, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ToolGridCard(
                        symbol = MiuixIcons.Symbol.Scan,
                        title = stringResource(R.string.qr_scan_title),
                        subtitle = stringResource(R.string.tools_scan_summary),
                        onClick = onOpenQrScan,
                        modifier = Modifier.weight(1f),
                    )
                    ToolGridCard(
                        symbol = MiuixIcons.Symbol.AiScan,
                        title = stringResource(R.string.tools_image_ocr),
                        subtitle = stringResource(R.string.tools_image_ocr_summary),
                        onClick = onOpenOcrGallery,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            item(key = "jieba_title", contentType = "section_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    SmallTitle(text = stringResource(R.string.tools_segment_text))
                    if (quickText.isNotBlank()) {
                        IconButton(
                            onClick = {
                                quickTextState.setTextAndPlaceCursorAtEnd("")
                                selected.clear()
                            },
                            modifier = Modifier.padding(end = 12.dp),
                        ) {
                            EvoSymbolIcon(
                                symbol = MiuixIcons.Symbol.Delete,
                                contentDescription = "清空",
                                tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                size = EvoIcons.SizeRow,
                            )
                        }
                    }
                }
            }

            item(key = "jieba_card", contentType = "card") {
                Card(modifier = cardModifier) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        TextField(
                            state = quickTextState,
                            label = "输入或粘贴需要分词的文本…",
                            useLabelAsPlaceholder = true,
                            cornerRadius = 12.dp,
                            lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 2, maxHeightInLines = 4),
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TextButton(
                                text = "粘贴",
                                onClick = {
                                    val clip = onReadClipboard()
                                    if (clip.isNotBlank()) quickTextState.setTextAndPlaceCursorAtEnd(clip)
                                },
                                insideMargin = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            )
                            TextButton(
                                text = if (settings.jiebaSingleCharMode) "单字模式" else "分词模式",
                                onClick = { onToggleSingleChar(!settings.jiebaSingleCharMode) },
                                colors = if (settings.jiebaSingleCharMode) {
                                    ButtonDefaults.textButtonColorsPrimary()
                                } else {
                                    ButtonDefaults.textButtonColors()
                                },
                                insideMargin = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                text = stringResource(R.string.tools_full_screen),
                                onClick = { onOpenFullJieba(quickText) },
                                insideMargin = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }

                        if (tokens.isNotEmpty()) {
                            if (selected.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .squircleBackground(MiuixTheme.colorScheme.tertiaryContainer, 12.dp)
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = chosenText,
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = MiuixTheme.colorScheme.onTertiaryContainer,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(
                                        onClick = { selected.clear() },
                                        minWidth = 30.dp,
                                        minHeight = 30.dp,
                                    ) {
                                        EvoSymbolIcon(
                                            symbol = MiuixIcons.Symbol.Clear,
                                            contentDescription = "清除选择",
                                            tint = MiuixTheme.colorScheme.onTertiaryContainer,
                                            size = EvoIcons.SizeInline,
                                        )
                                    }
                                }
                            }

                            JiebaTokenFlow(
                                tokens = tokens,
                                selectedIndices = selected,
                                onToggleIndex = { idx ->
                                    if (idx in selected) selected.remove(idx) else selected.add(idx)
                                },
                                maxTokens = 64,
                                chipCornerDp = 9.dp,
                                spacingDp = 6.dp,
                            )

                            Spacer(Modifier.height(2.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                TextButton(
                                    text = if (selected.isEmpty()) "复制全文" else "复制选中",
                                    onClick = { if (chosenText.isNotBlank()) onCopyText("分词内容", chosenText) },
                                    insideMargin = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                )
                                LazyRow(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    items(enabledEngines, key = { it.id }) { eng ->
                                        TextButton(
                                            text = eng.name,
                                            onClick = { if (chosenText.isNotBlank()) onSearchEngine(eng, chosenText) },
                                            colors = ButtonDefaults.textButtonColorsPrimary(),
                                            insideMargin = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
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
private fun ToolGridCard(
    symbol: VariableSymbol,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SymbolBadge(symbol = symbol, size = 40.dp, iconSize = EvoIcons.SizeAction)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MiuixTheme.textStyles.headline2,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
