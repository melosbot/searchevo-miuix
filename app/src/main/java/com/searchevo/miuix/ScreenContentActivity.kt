package com.searchevo.miuix

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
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
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SnackbarDuration
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.Copy
import top.yukonga.miuix.kmp.icon.symbol.Paste
import top.yukonga.miuix.kmp.icon.symbol.SelectAll
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollHorizontal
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
    var tokens by remember(inputText, singleCharMode) { mutableStateOf<List<String>>(emptyList()) }
    val selectedIndices = remember(inputText, singleCharMode) { mutableStateListOf<Int>() }
    val accRunning by EvoAccessibilityService.isRunning.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val uiScope = rememberCoroutineScope()
    val scrollBehavior = MiuixScrollBehavior()
    val listState = rememberLazyListState()
    val surface = MiuixTheme.colorScheme.surface
    val backdrop = if (enableGlassBlur && isRuntimeShaderSupported()) {
        rememberLayerBackdrop(backgroundColor = surface)
    } else null

    LaunchedEffect(inputText, singleCharMode) {
        tokens = SearchEvoApp.instance.jiebaSegmenter.segment(inputText, singleCharMode)
    }

    val selectedText = remember(tokens, selectedIndices.toList(), inputText) {
        if (selectedIndices.isEmpty()) {
            inputText.trim()
        } else {
            selectedIndices.sorted().mapNotNull { tokens.getOrNull(it) }.joinToString("")
        }
    }

    // Leave room for the editor when the IME and both bars would occupy almost the whole window.
    val window = LocalWindowInfo.current
    val safe = WindowInsets.safeDrawing.asPaddingValues()
    val pinActions by remember(window, safe) {
        derivedStateOf {
            window.containerDpSize.height - safe.calculateTopPadding() - safe.calculateBottomPadding() >= 240.dp
        }
    }
    val actions: @Composable () -> Unit =
        {
            WorkbenchBottomBar(if (pinActions) backdrop else null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = if (selectedIndices.isEmpty()) {
                            stringResource(R.string.window_tokens_all)
                        } else {
                            stringResource(R.string.window_tokens_selected, selectedIndices.size, selectedText.take(28))
                        },
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    val allTokensSelected = selectedIndices.size == tokens.size && tokens.isNotEmpty()
                    IconButton(
                        enabled = tokens.isNotEmpty(),
                        minWidth = 48.dp,
                        minHeight = 48.dp,
                        modifier = Modifier.semantics { selected = allTokensSelected },
                        onClick = {
                            if (selectedIndices.size == tokens.size) {
                                selectedIndices.clear()
                            } else {
                                selectedIndices.clear()
                                selectedIndices.addAll(tokens.indices)
                            }
                        },
                    ) {
                        EvoSymbolIcon(
                            symbol = MiuixIcons.Symbol.SelectAll,
                            contentDescription = stringResource(
                                if (allTokensSelected) R.string.window_clear_selection else R.string.window_select_all,
                            ),
                            tint = when {
                                tokens.isEmpty() -> MiuixTheme.colorScheme.disabledOnSecondaryVariant
                                allTokensSelected -> MiuixTheme.colorScheme.primary
                                else -> MiuixTheme.colorScheme.onSurface
                            },
                            size = EvoIcons.SizeNav,
                        )
                    }
                    IconButton(
                        enabled = selectedText.isNotBlank(),
                        minWidth = 48.dp,
                        minHeight = 48.dp,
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
                    ) {
                        EvoSymbolIcon(
                            symbol = MiuixIcons.Symbol.Copy,
                            contentDescription = stringResource(R.string.window_copy),
                            tint = if (selectedText.isNotBlank()) MiuixTheme.colorScheme.primary
                            else MiuixTheme.colorScheme.disabledOnSecondaryVariant,
                            size = EvoIcons.SizeNav,
                        )
                    }
                }

                LazyRow(
                    modifier = Modifier.overScrollHorizontal(),
                    overscrollEffect = null,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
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
        }

    Scaffold(
        modifier = Modifier.imePadding(),
        containerColor = surface,
        snackbarHost = { SnackbarHost(state = snackbarHostState) },
        topBar = {
            GlassTopAppBar(
                title = "屏幕取词与分词",
                isContentScrolled = listState.canScrollBackward,
                expandable = false,
                modifier = if (backdrop == null) Modifier.background(surface) else Modifier,
                progressiveBlur = backdrop != null,
                backdrop = backdrop,
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    GlassIconButton(onClick = onBack) {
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
        bottomBar = { if (pinActions) actions() },
    ) { padding ->
        val direction = LocalLayoutDirection.current
        Box(
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(padding)
                .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
                .padding(
                    start = padding.calculateStartPadding(direction),
                    end = padding.calculateEndPadding(direction),
                ),
            contentAlignment = Alignment.TopCenter,
        ) {
            val cardModifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .padding(bottom = 12.dp)
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
                    .scrollEndHaptic()
                    .overScrollVertical(onOffsetChanged = { scrollBehavior.state.overscrollOffset = it })
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                overscrollEffect = null,
                contentPadding = PaddingValues(
                    top = padding.calculateTopPadding() + 8.dp,
                    bottom = padding.calculateBottomPadding() + 16.dp,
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
                                        text = stringResource(R.string.window_content_disabled),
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
                                            .selectable(selected = active) { inputState.setTextAndPlaceCursorAtEnd(para) }
                                            .heightIn(min = 48.dp)
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.CenterStart,
                                    ) {
                                        Text(
                                            text = para,
                                            style = MiuixTheme.textStyles.body2,
                                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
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
                                modifier = Modifier.fillMaxWidth().selectableGroup(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                TextButton(
                                    text = stringResource(R.string.window_smart_segment),
                                    onClick = {
                                        if (singleCharMode) {
                                            singleCharMode = false
                                            onToggleSingleChar(false)
                                        }
                                    },
                                    colors = if (!singleCharMode) ButtonDefaults.textButtonColorsPrimary() else ButtonDefaults.textButtonColors(),
                                    textStyle = if (!singleCharMode) MiuixTheme.textStyles.headline2 else MiuixTheme.textStyles.body1,
                                    insideMargin = PaddingValues(8.dp),
                                    minHeight = 48.dp,
                                    modifier = Modifier.weight(1f).semantics { selected = !singleCharMode },
                                )
                                TextButton(
                                    text = stringResource(R.string.window_split_characters),
                                    onClick = {
                                        if (!singleCharMode) {
                                            singleCharMode = true
                                            onToggleSingleChar(true)
                                        }
                                    },
                                    colors = if (singleCharMode) ButtonDefaults.textButtonColorsPrimary() else ButtonDefaults.textButtonColors(),
                                    textStyle = if (singleCharMode) MiuixTheme.textStyles.headline2 else MiuixTheme.textStyles.body1,
                                    insideMargin = PaddingValues(8.dp),
                                    minHeight = 48.dp,
                                    modifier = Modifier.weight(1f).semantics { selected = singleCharMode },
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
                if (!pinActions) item { actions() }
            }
        }
    }
}

@Composable
private fun WorkbenchBottomBar(backdrop: Backdrop?, content: @Composable ColumnScope.() -> Unit) {
    val surface = MiuixTheme.colorScheme.surface
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
        // Both bars sample only the workbench. Keep the controls out of the blur layer.
        Box(
            if (backdrop == null) Modifier.matchParentSize().background(surface)
            else Modifier.matchParentSize()
                .textureBlur(backdrop, RectangleShape, blurRadius = 25f)
                .background(surface.copy(alpha = 0.8f)),
        )
        Column(
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
    }
}
