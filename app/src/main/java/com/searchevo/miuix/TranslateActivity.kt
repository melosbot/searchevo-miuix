package com.searchevo.miuix

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.searchevo.miuix.data.GoogleTranslateClient
import com.searchevo.miuix.data.TranslateResult
import com.searchevo.miuix.data.TranslateTargetLang
import com.searchevo.miuix.data.UserSettings
import com.searchevo.miuix.ui.components.disableOverlayWindowTransition
import com.searchevo.miuix.ui.theme.SearchEvoTheme
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowBottomSheet

/**
 * Zero-residency in-app Google Translate API floating sheet (`WindowBottomSheet` on transparent
 * activity). Replaces opening an external browser for Bing Translate and finishes on dismiss/stop.
 */
class TranslateActivity : ComponentActivity() {

    private val incomingTextState = mutableStateOf("")
    private val triggerRevision = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        disableOverlayWindowTransition()
        enableEdgeToEdge()
        consumeIntent(intent)

        setContent {
            val settings by SearchEvoApp.instance.settingsStore.settingsFlow
                .collectAsStateWithLifecycle(initialValue = UserSettings())
            var showSheet by remember { mutableStateOf(true) }

            SearchEvoTheme(themeMode = settings.themeMode, syncSystemBars = false) {
                WindowBottomSheet(
                    show = showSheet,
                    title = "谷歌翻译",
                    onDismissRequest = { showSheet = false },
                    onDismissFinished = {
                        if (!isFinishing) {
                            finish()
                            disableOverlayWindowTransition()
                        }
                    },
                ) {
                    TranslateSheetContent(
                        incomingText = incomingTextState.value,
                        triggerRevision = triggerRevision.intValue,
                        onReadClipboard = {
                            SearchEvoApp.instance.searchRepository.readClipboardText()
                        },
                        onCopy = { translated ->
                            SearchEvoApp.instance.searchRepository.copyToClipboard("译文", translated)
                            Toast.makeText(this, "已复制译文", Toast.LENGTH_SHORT).show()
                            if (settings.exitAfterCopy) {
                                showSheet = false
                            }
                        },
                        onOpenJieba = { text ->
                            startActivity(
                                Intent(this, ScreenContentActivity::class.java).apply {
                                    putExtra(ScreenContentActivity.EXTRA_TEXT, text)
                                },
                            )
                            showSheet = false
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
    }

    companion object {
        const val EXTRA_TEXT = "extra_translate_text"
    }
}

@Composable
private fun TranslateSheetContent(
    incomingText: String,
    triggerRevision: Int,
    onReadClipboard: () -> String,
    onCopy: (String) -> Unit,
    onOpenJieba: (String) -> Unit,
) {
    val inputState = rememberTextFieldState(initialText = incomingText)
    var syncedRev by remember { mutableIntStateOf(triggerRevision) }
    var targetLang by remember { mutableStateOf(TranslateTargetLang.AUTO) }
    var retryTick by remember { mutableIntStateOf(0) }
    var skipNextDebounce by remember { mutableStateOf(true) }

    var isLoading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<TranslateResult?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(triggerRevision) {
        if (syncedRev != triggerRevision) {
            syncedRev = triggerRevision
            skipNextDebounce = true
            inputState.setTextAndPlaceCursorAtEnd(incomingText)
        }
    }

    val currentInput = inputState.text.toString()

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

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TextField(
            state = inputState,
            label = "输入或粘贴要翻译的文本",
            useLabelAsPlaceholder = true,
            lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 1, maxHeightInLines = 4),
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items(TranslateTargetLang.entries, key = { it.name }) { lang ->
                val selected = targetLang == lang
                val container = if (selected) {
                    MiuixTheme.colorScheme.tertiaryContainer
                } else {
                    MiuixTheme.colorScheme.surfaceContainer
                }
                val content = if (selected) {
                    MiuixTheme.colorScheme.onTertiaryContainer
                } else {
                    MiuixTheme.colorScheme.onSurfaceVariantSummary
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(container)
                        .clickable {
                            skipNextDebounce = true
                            targetLang = lang
                        }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                ) {
                    Text(
                        text = if (lang == TranslateTargetLang.AUTO) "智能(中↔英)" else lang.label,
                        style = MiuixTheme.textStyles.footnote1,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = content,
                    )
                }
            }
        }

        val currentResult = result
        val resolvedTargetCode = if (currentInput.isNotBlank()) {
            GoogleTranslateClient.resolveTargetCode(currentInput.trim(), targetLang)
        } else {
            targetLang.code
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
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

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp, max = 220.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    when {
                        currentInput.isBlank() -> {
                            Text(
                                text = "输入文本或粘贴剪贴板内容即可直出译文，无需打开浏览器。",
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                        isLoading && currentResult == null -> {
                            Text(
                                text = "正在请求谷歌翻译接口…",
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                        errorMessage != null -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = errorMessage.orEmpty(),
                                    style = MiuixTheme.textStyles.body2,
                                    color = MiuixTheme.colorScheme.error,
                                )
                                TextButton(
                                    text = "重试",
                                    onClick = {
                                        skipNextDebounce = true
                                        retryTick++
                                    },
                                )
                            }
                        }
                        currentResult != null -> {
                            SelectionContainer {
                                Text(
                                    text = currentResult.translatedText,
                                    style = MiuixTheme.textStyles.body1,
                                    color = MiuixTheme.colorScheme.onSurfaceContainer,
                                )
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (currentInput.isBlank()) {
                TextButton(
                    text = "粘贴剪贴板",
                    onClick = {
                        val clip = onReadClipboard().trim()
                        if (clip.isNotEmpty()) {
                            skipNextDebounce = true
                            inputState.setTextAndPlaceCursorAtEnd(clip)
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(),
                    modifier = Modifier.weight(1f),
                )
            } else {
                TextButton(
                    text = "分词",
                    onClick = {
                        val targetText = currentResult?.translatedText?.ifBlank { currentInput.trim() }
                            ?: currentInput.trim()
                        if (targetText.isNotEmpty()) onOpenJieba(targetText)
                    },
                    colors = ButtonDefaults.textButtonColors(),
                    modifier = Modifier.weight(1f),
                )
            }
            TextButton(
                text = "复制译文",
                enabled = !currentResult?.translatedText.isNullOrBlank(),
                onClick = {
                    val out = currentResult?.translatedText.orEmpty()
                    if (out.isNotBlank()) onCopy(out)
                },
                colors = ButtonDefaults.textButtonColorsPrimary(),
                modifier = Modifier.weight(1f),
            )
        }
    }
}
