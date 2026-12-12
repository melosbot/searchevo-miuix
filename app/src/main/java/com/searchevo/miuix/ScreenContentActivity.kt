package com.searchevo.miuix

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.searchevo.miuix.data.ItemDisplayMode
import com.searchevo.miuix.data.SearchEngine
import com.searchevo.miuix.data.UserSettings
import com.searchevo.miuix.data.sortedEnabledEngines
import com.searchevo.miuix.service.EvoAccessibilityService
import com.searchevo.miuix.ui.components.EngineItemChip
import com.searchevo.miuix.ui.components.EvoIcons
import com.searchevo.miuix.ui.components.EvoSymbolIcon
import com.searchevo.miuix.ui.components.JiebaTokenFlow
import com.searchevo.miuix.ui.theme.SearchEvoTheme
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SnackbarDuration
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.Paste
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

class ScreenContentActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val initialParagraphs = intent.getStringArrayListExtra(EXTRA_PARAGRAPHS)?.toList().orEmpty()
        val initialText = intent.getStringExtra(EXTRA_TEXT)
            ?: initialParagraphs.firstOrNull()
            ?: SearchEvoApp.instance.searchRepository.readClipboardText()

        setContent {
            val settings by SearchEvoApp.instance.settingsStore.settingsFlow.collectAsStateWithLifecycle(
                initialValue = UserSettings()
            )
            SearchEvoTheme(themeMode = settings.themeMode) {
                ScreenContentWorkbench(
                    enableGlassBlur = settings.enableGlassBlur,
                    engineDisplayMode = settings.engineDisplayMode,
                    initialParagraphs = initialParagraphs,
                    initialText = initialText,
                    initialSingleChar = settings.jiebaSingleCharMode,
                    engines = settings.sortedEnabledEngines(),
                    onToggleSingleChar = { enabled ->
                        lifecycleScope.launch {
                            SearchEvoApp.instance.settingsStore.setJiebaSingleCharMode(enabled)
                        }
                    },
                    onSearchEngine = { engine, query ->
                        lifecycleScope.launch {
                            SearchEvoApp.instance.searchRepository.searchWithEngine(engine, query)
                        }
                    },
                    onCopy = { text ->
                        SearchEvoApp.instance.searchRepository.copyToClipboard("SearchEVO 分词", text)
                        if (settings.exitAfterCopy) {
                            Toast.makeText(this, "已复制：$text", Toast.LENGTH_SHORT).show()
                            finish()
                        }
                    },
                    exitAfterCopy = settings.exitAfterCopy,
                    onReadClipboard = {
                        SearchEvoApp.instance.searchRepository.readClipboardText()
                    },
                    onOpenAccessibility = {
                        EvoAccessibilityService.openAccessibilitySettings(this)
                    },
                    onBack = { finish() },
                )
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations && !isFinishing) {
            finish()
        }
    }

    companion object {
        const val EXTRA_PARAGRAPHS = "extra_paragraphs"
        const val EXTRA_TEXT = "extra_text"
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScreenContentWorkbench(
    enableGlassBlur: Boolean,
    engineDisplayMode: ItemDisplayMode,
    initialParagraphs: List<String>,
    initialText: String,
    initialSingleChar: Boolean,
    engines: List<SearchEngine>,
    onToggleSingleChar: (Boolean) -> Unit,
    onSearchEngine: (SearchEngine, String) -> Unit,
    onCopy: (String) -> Unit,
    exitAfterCopy: Boolean,
    onReadClipboard: () -> String,
    onOpenAccessibility: () -> Unit,
    onBack: () -> Unit,
) {
    val inputState = rememberTextFieldState(initialText)
    val inputText = inputState.text.toString()
    var singleCharMode by remember(initialSingleChar) { mutableStateOf(initialSingleChar) }
    var tokens by remember { mutableStateOf<List<String>>(emptyList()) }
    val selectedIndices = remember { mutableStateListOf<Int>() }
    val accRunning by EvoAccessibilityService.isRunning.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val uiScope = rememberCoroutineScope()
    val scrollBehavior = MiuixScrollBehavior()
    val backdrop = rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface)
    val activeBackdrop = if (enableGlassBlur) backdrop else null

    LaunchedEffect(inputText, singleCharMode) {
        selectedIndices.clear()
        tokens = SearchEvoApp.instance.jiebaSegmenter.segment(inputText, singleCharMode)
    }

    val selectedText = remember(tokens, selectedIndices.toList(), inputText) {
        if (selectedIndices.isEmpty()) {
            inputText.trim()
        } else {
            selectedIndices.sorted().mapNotNull { tokens.getOrNull(it) }.joinToString("")
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(state = snackbarHostState) },
        topBar = {
            GlassTopAppBar(
                title = "屏幕取词与分词",
                expandable = false,
                progressiveBlur = enableGlassBlur,
                backdrop = activeBackdrop,
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    GlassIconButton(onClick = onBack, modifier = Modifier.padding(start = 12.dp)) {
                        EvoSymbolIcon(
                            symbol = MiuixIcons.Symbol.Back,
                            contentDescription = "返回",
                            tint = MiuixTheme.colorScheme.onBackground,
                            size = EvoIcons.SizeGlassTopBar,
                        )
                    }
                },
                actions = {
                    GlassIconButton(
                        onClick = {
                            val clip = onReadClipboard()
                            if (clip.isNotBlank()) inputState.setTextAndPlaceCursorAtEnd(clip)
                        },
                        modifier = Modifier.padding(end = 12.dp),
                    ) {
                        EvoSymbolIcon(
                            symbol = MiuixIcons.Symbol.Paste,
                            contentDescription = "粘贴剪贴板",
                            tint = MiuixTheme.colorScheme.onBackground,
                            size = EvoIcons.SizeGlassTopBar,
                        )
                    }
                },
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MiuixTheme.colorScheme.surfaceContainer.copy(alpha = 0.95f))
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = if (selectedIndices.isEmpty()) "未选词（默认操作全文）" else "已选：${selectedText.take(28)}",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        text = if (selectedIndices.size == tokens.size && tokens.isNotEmpty()) "清空" else "全选",
                        onClick = {
                            if (selectedIndices.size == tokens.size) {
                                selectedIndices.clear()
                            } else {
                                selectedIndices.clear()
                                selectedIndices.addAll(tokens.indices)
                            }
                        },
                        insideMargin = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    )
                    TextButton(
                        text = "复制",
                        onClick = {
                            if (selectedText.isNotBlank()) {
                                onCopy(selectedText)
                                if (!exitAfterCopy) {
                                    uiScope.launch {
                                        snackbarHostState.newestSnackbarData()?.dismiss()
                                        snackbarHostState.showSnackbar(
                                            message = "已复制：$selectedText",
                                            duration = SnackbarDuration.Short,
                                        )
                                    }
                                }
                            }
                        },
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                        insideMargin = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    )
                }

                Spacer(Modifier.height(8.dp))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(engines, key = { it.id }) { engine ->
                        EngineItemChip(
                            engine = engine,
                            displayMode = engineDisplayMode,
                            containerColor = MiuixTheme.colorScheme.secondaryContainer,
                            contentColor = MiuixTheme.colorScheme.onSecondaryContainer,
                            onClick = {
                                if (selectedText.isNotBlank()) onSearchEngine(engine, selectedText)
                            },
                        )
                    }
                }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(padding)
                .layerBackdrop(backdrop),
            contentAlignment = Alignment.TopCenter,
        ) {
            val cardModifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .padding(bottom = 12.dp)
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .scrollEndHaptic()
                    .overScrollVertical(onOffsetChanged = { scrollBehavior.state.overscrollOffset = it })
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = PaddingValues(
                    top = padding.calculateTopPadding() + 8.dp,
                    bottom = padding.calculateBottomPadding() + 14.dp,
                ),
            ) {
                if (initialParagraphs.isEmpty() && !accRunning) {
                    item {
                        Card(modifier = cardModifier) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "未开启无障碍屏幕取词服务",
                                        style = MiuixTheme.textStyles.body1,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "开启后可通过侧滑或快捷磁贴一键提取任意页面文字，当前可直接输入或粘贴文本分词。",
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                TextButton(
                                    text = "去开启",
                                    onClick = onOpenAccessibility,
                                    colors = ButtonDefaults.textButtonColorsPrimary(),
                                    insideMargin = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }

                if (initialParagraphs.isNotEmpty()) {
                    item {
                        SmallTitle(text = "屏幕提取文本 (${initialParagraphs.size})")
                    }
                    item {
                        Card(modifier = cardModifier) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                initialParagraphs.take(12).forEach { para ->
                                    val active = inputText == para
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (active) MiuixTheme.colorScheme.tertiaryContainer
                                                else MiuixTheme.colorScheme.surfaceContainerHigh
                                            )
                                            .clickable { inputState.setTextAndPlaceCursorAtEnd(para) }
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                    ) {
                                        Text(
                                            text = para,
                                            style = MiuixTheme.textStyles.body2,
                                            color = if (active) MiuixTheme.colorScheme.onTertiaryContainer else MiuixTheme.colorScheme.onSurface,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                if (initialParagraphs.size > 1) {
                                    TextButton(
                                        text = "合并全部提取文本进入分词",
                                        onClick = { inputState.setTextAndPlaceCursorAtEnd(initialParagraphs.joinToString("\n")) },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }
                }

                item { SmallTitle(text = "文本输入与分词模式") }

                item {
                    Card(modifier = cardModifier) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            TextField(
                                state = inputState,
                                label = "输入、粘贴或点选上方屏幕文本…",
                                useLabelAsPlaceholder = true,
                                lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = 5),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                TextButton(
                                    text = if (!singleCharMode) "Jieba 智能分词 ✓" else "Jieba 智能分词",
                                    onClick = {
                                        if (singleCharMode) {
                                            singleCharMode = false
                                            onToggleSingleChar(false)
                                        }
                                    },
                                    colors = if (!singleCharMode) ButtonDefaults.textButtonColorsPrimary() else ButtonDefaults.textButtonColors(),
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(
                                    text = if (singleCharMode) "单字拆分模式 ✓" else "单字拆分模式",
                                    onClick = {
                                        val next = !singleCharMode
                                        singleCharMode = next
                                        onToggleSingleChar(next)
                                    },
                                    colors = if (singleCharMode) ButtonDefaults.textButtonColorsPrimary() else ButtonDefaults.textButtonColors(),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                item { SmallTitle(text = "点选词块拼接 (${tokens.size} 词)") }

                item {
                    Card(modifier = cardModifier) {
                        if (tokens.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "输入或粘贴内容后，词块将在此展示",
                                    style = MiuixTheme.textStyles.body2,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                        } else {
                            JiebaTokenFlow(
                                tokens = tokens,
                                selectedIndices = selectedIndices,
                                onToggleIndex = { index ->
                                    if (index in selectedIndices) selectedIndices.remove(index) else selectedIndices.add(index)
                                },
                                chipCornerDp = 10.dp,
                                spacingDp = 8.dp,
                                horizontalPaddingDp = 11.dp,
                                verticalPaddingDp = 7.dp,
                                showBorder = true,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
