package com.searchevo.miuix

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.searchevo.miuix.data.GoogleTranslateClient
import com.searchevo.miuix.data.TranslateResult
import com.searchevo.miuix.data.TranslateTargetLang
import com.searchevo.miuix.data.UserSettings
import com.searchevo.miuix.ui.components.disableOverlayWindowTransition
import com.searchevo.miuix.ui.components.panelScroll
import com.searchevo.miuix.ui.theme.SearchEvoTheme
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.anim.folmeSpring
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.glass.GlassMotion
import top.yukonga.miuix.kmp.glass.GlassScrollableTabRow
import top.yukonga.miuix.kmp.layout.SheetMotion
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollHorizontal
import top.yukonga.miuix.kmp.window.WindowBottomSheet

/**
 * Zero-residency in-app Google Translate API floating sheet (`WindowBottomSheet` on transparent
 * activity). Replaces opening an external browser for Bing Translate and finishes on dismiss/stop.
 */
class TranslateActivity : ComponentActivity() {

    private val incomingTextState = mutableStateOf("")
    private val triggerRevision = mutableIntStateOf(0)
    private var showSheet by mutableStateOf(true)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        disableOverlayWindowTransition()
        enableEdgeToEdge()
        consumeIntent(intent)

        setContent {
            val store = SearchEvoApp.instance.settingsStore
            val settings by store.settingsFlow
                .collectAsStateWithLifecycle(initialValue = store.currentSnapshot() ?: UserSettings())

            SearchEvoTheme(themeMode = settings.themeMode, syncSystemBars = false) {
                BackHandler(enabled = !showSheet) {}
                WindowBottomSheet(
                    show = showSheet,
                    title = "谷歌翻译",
                    motion = SheetMotion.Glass,
                    insideMargin = DpSize(12.dp, 0.dp),
                    onDismissRequest = { showSheet = false },
                    onDismissFinished = {
                        if (!showSheet && !isFinishing) {
                            finish()
                            disableOverlayWindowTransition()
                        }
                    },
                ) {
                    TranslateSheetContent(
                        show = showSheet,
                        incomingText = incomingTextState.value,
                        triggerRevision = triggerRevision.intValue,
                        onReadClipboard = {
                            SearchEvoApp.instance.searchRepository.readClipboardText()
                        },
                        onCopy = { translated ->
                            if (!showSheet) return@TranslateSheetContent
                            SearchEvoApp.instance.searchRepository.copyToClipboard("译文", translated)
                            Toast.makeText(this, "已复制译文", Toast.LENGTH_SHORT).show()
                            if (settings.exitAfterCopy) {
                                showSheet = false
                            }
                        },
                        onOpenJieba = { text ->
                            if (!showSheet) return@TranslateSheetContent
                            showSheet = false
                            startActivity(
                                Intent(this, ScreenContentActivity::class.java).apply {
                                    putExtra(ScreenContentActivity.EXTRA_TEXT, text)
                                },
                            )
                        },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeIntent(intent)
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations && !isFinishing) {
            finish()
            disableOverlayWindowTransition()
        }
    }

    private fun consumeIntent(intent: Intent?) {
        val text = intent?.getStringExtra(EXTRA_TEXT)?.trim().orEmpty()
        incomingTextState.value = text
        triggerRevision.intValue++
        showSheet = true
    }

    companion object {
        const val EXTRA_TEXT = "extra_translate_text"
    }
}

@Composable
private fun TranslateSheetContent(
    show: Boolean,
    incomingText: String,
    triggerRevision: Int,
    onReadClipboard: () -> String,
    onCopy: (String) -> Unit,
    onOpenJieba: (String) -> Unit,
) {
    val inputState = rememberTextFieldState(initialText = incomingText)
    var syncedRev by remember { mutableIntStateOf(triggerRevision) }
    var targetLang by rememberSaveable { mutableStateOf(TranslateTargetLang.AUTO) }
    var retryTick by remember { mutableIntStateOf(0) }
    var skipNextDebounce by remember { mutableStateOf(true) }

    val currentInput = inputState.text.toString()
    // A pending translation must never leave the previous result available to Copy or Segment.
    var isLoading by remember(currentInput, targetLang) { mutableStateOf(currentInput.isNotBlank()) }
    var result by remember(currentInput, targetLang) { mutableStateOf<TranslateResult?>(null) }
    var errorMessage by remember(currentInput, targetLang) { mutableStateOf<String?>(null) }

    LaunchedEffect(currentInput, targetLang, retryTick) {
        val trimmed = currentInput.trim()
        if (trimmed.isEmpty()) {
            isLoading = false
            result = null
            errorMessage = null
            skipNextDebounce = false
            return@LaunchedEffect
        }
        if (skipNextDebounce) {
            skipNextDebounce = false
        } else {
            delay(280L)
        }
        isLoading = true
        errorMessage = null
        val outcome = GoogleTranslateClient.translate(trimmed, targetLang)
        isLoading = false
        outcome.onSuccess { res ->
            result = res
            errorMessage = null
        }.onFailure { err ->
            result = null
            errorMessage = err.message ?: "无法连接谷歌翻译接口，请检查网络/代理后重试"
        }
    }

    val currentResult = result
    TranslateSheetLayout(body = {
        val inputFocus = remember { FocusRequester() }
        val keyboard = LocalSoftwareKeyboardController.current
        LaunchedEffect(triggerRevision, show) {
            if (!show) {
                keyboard?.hide()
                return@LaunchedEffect
            }
            if (syncedRev != triggerRevision) {
                syncedRev = triggerRevision
                skipNextDebounce = true
                inputState.setTextAndPlaceCursorAtEnd(incomingText)
            }
            if (inputState.text.isBlank()) {
                withFrameNanos { }
                if (show && inputFocus.requestFocus()) keyboard?.show()
            }
        }
        TextField(
            modifier = Modifier.fillMaxWidth().focusRequester(inputFocus),
            state = inputState,
            label = "输入或粘贴要翻译的文本",
            useLabelAsPlaceholder = true,
            lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 1, maxHeightInLines = 4),
        )

        val autoLabel = stringResource(R.string.window_auto_language)
        val langTabs = remember(autoLabel) {
            TranslateTargetLang.entries.map { if (it == TranslateTargetLang.AUTO) autoLabel else it.label }
        }
        CompositionLocalProvider(LocalOverscrollFactory provides null) {
            GlassScrollableTabRow(
                tabs = langTabs,
                selectedIndex = targetLang.ordinal,
                onSelect = { index ->
                    if (show && targetLang.ordinal != index) {
                        skipNextDebounce = true
                        targetLang = TranslateTargetLang.entries[index]
                    }
                },
                // This Window has no in-app background to sample.
                backdrop = null,
                surfaceAlpha = 0f,
                shadow = null,
                height = 48.dp,
                minTabWidth = 60.dp,
                tabGap = 8.dp,
                modifier = Modifier.fillMaxWidth().overScrollHorizontal(),
            )
        }

        val resolvedTargetCode = if (currentInput.isNotBlank()) {
            GoogleTranslateClient.resolveTargetCode(currentInput.trim(), targetLang)
        } else {
            targetLang.code
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(folmeSpring(damping = 0.92f, response = 0.26f)),
            insideMargin = PaddingValues(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val detectedLabel = currentResult?.let {
                        GoogleTranslateClient.formatLangDisplay(it.detectedSourceLang)
                    } ?: "自动检测"
                    val targetLabel = GoogleTranslateClient.formatLangDisplay(
                        currentResult?.targetLang ?: resolvedTargetCode,
                    )
                    Text(
                        text = "$detectedLabel → $targetLabel",
                        modifier = Modifier.weight(1f),
                        style = MiuixTheme.textStyles.footnote1,
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.primary,
                    )
                    Text(
                        text = if (isLoading) "翻译中…" else "Google API",
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }

                val resultStateKey = when {
                    currentInput.isBlank() -> "empty"
                    isLoading && currentResult == null -> "loading"
                    errorMessage != null -> "error"
                    currentResult != null -> "result"
                    else -> "idle"
                }
                AnimatedContent(
                    targetState = resultStateKey,
                    transitionSpec = { fadeIn(GlassMotion.fadeIn()) togetherWith fadeOut(GlassMotion.fadeOut()) },
                    label = "translateResult",
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                ) { phase ->
                    when (phase) {
                        "empty" -> {
                            Text(
                                text = "输入文本或粘贴剪贴板内容即可直出译文，无需打开浏览器。",
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                        "loading" -> {
                            Text(
                                text = "正在请求谷歌翻译接口…",
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                        "error" -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = errorMessage.orEmpty(),
                                    style = MiuixTheme.textStyles.body2,
                                    color = MiuixTheme.colorScheme.error,
                                )
                                TextButton(
                                    text = "重试",
                                    enabled = show,
                                    onClick = {
                                        skipNextDebounce = true
                                        retryTick++
                                    },
                                )
                            }
                        }
                        "result" -> {
                            val translated = currentResult?.translatedText.orEmpty()
                            SelectionContainer {
                                Text(
                                    text = translated,
                                    style = MiuixTheme.textStyles.body1,
                                    color = MiuixTheme.colorScheme.onSurfaceContainer,
                                )
                            }
                        }
                        else -> Box(Modifier.fillMaxWidth())
                    }
                }
            }
        }

    }) {
        if (currentInput.isBlank()) {
            TextButton(
                text = "粘贴剪贴板",
                enabled = show,
                onClick = {
                    val clip = onReadClipboard().trim()
                    if (clip.isNotEmpty()) {
                        skipNextDebounce = true
                        inputState.setTextAndPlaceCursorAtEnd(clip)
                    }
                },
                modifier = Modifier.weight(1f),
            )
        } else {
            TextButton(
                text = stringResource(R.string.window_segment),
                enabled = show,
                onClick = {
                    val targetText = currentResult?.translatedText?.ifBlank { currentInput.trim() }
                        ?: currentInput.trim()
                    if (targetText.isNotEmpty()) onOpenJieba(targetText)
                },
                modifier = Modifier.weight(1f),
            )
        }
        TextButton(
            text = "复制译文",
            enabled = show && !currentResult?.translatedText.isNullOrBlank(),
            onClick = {
                val out = currentResult?.translatedText.orEmpty()
                if (out.isNotBlank()) onCopy(out)
            },
            colors = ButtonDefaults.textButtonColorsPrimary(),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun TranslateSheetLayout(
    body: @Composable ColumnScope.() -> Unit,
    actions: @Composable RowScope.() -> Unit,
) {
    // WindowBottomSheet has already reserved the header and IME. Exclude IME here.
    BoxWithConstraints(
        Modifier.fillMaxWidth()
            .windowInsetsPadding(
                WindowInsets.systemBars.union(WindowInsets.displayCutout)
                    .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
            ),
    ) {
        val pinActions = maxHeight >= 160.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
        val scroll = rememberScrollState()
        Column(
            modifier = if (pinActions) Modifier else Modifier.panelScroll(scroll),
        ) {
            Column(
                modifier = (if (pinActions) Modifier.weight(1f, fill = false).panelScroll(scroll) else Modifier)
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = body,
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                content = actions,
            )
        }
    }
}
