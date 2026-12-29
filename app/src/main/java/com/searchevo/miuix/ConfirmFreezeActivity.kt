package com.searchevo.miuix

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.searchevo.miuix.data.UserSettings
import com.searchevo.miuix.ui.components.disableOverlayWindowTransition
import com.searchevo.miuix.ui.components.panelScroll
import com.searchevo.miuix.ui.theme.SearchEvoTheme
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.layout.DialogDefaults
import top.yukonga.miuix.kmp.layout.DialogMotion
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

class ConfirmFreezeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        disableOverlayWindowTransition()
        enableEdgeToEdge()
        val repo = SearchEvoApp.instance.searchRepository
        val target = intent.getStringExtra(EXTRA_PACKAGE).orEmpty()
        val label = repo.freezableAppLabel(target)
        if (label == null) {
            Toast.makeText(this, "当前应用不支持冻结", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        setContent {
            val store = SearchEvoApp.instance.settingsStore
            val settings by store.settingsFlow.collectAsStateWithLifecycle(
                initialValue = store.currentSnapshot() ?: UserSettings(),
            )
            var show by remember { mutableStateOf(true) }
            var busy by remember { mutableStateOf(false) }
            BackHandler(enabled = !show || busy) {}
            SearchEvoTheme(themeMode = settings.themeMode, syncSystemBars = false) {
                val dismiss: () -> Unit = { if (!busy) show = false }
                WindowDialog(
                    show = show,
                    motion = DialogMotion.Glass,
                    onDismissRequest = dismiss,
                    onDismissFinished = ::finish,
                ) {
                    // Stock title/summary slots are outside the scrollable body. Long app names
                    // and package IDs must not push the confirmation row out of a short window.
                    Column(
                        modifier = Modifier.panelScroll(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.window_freeze_title, label),
                            modifier = Modifier.fillMaxWidth(),
                            style = MiuixTheme.textStyles.title4,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            color = DialogDefaults.titleColor(),
                        )
                        Text(
                            text = stringResource(R.string.window_freeze_summary, target),
                            modifier = Modifier.fillMaxWidth(),
                            style = MiuixTheme.textStyles.body1,
                            textAlign = TextAlign.Center,
                            color = DialogDefaults.summaryColor(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                            TextButton(
                                text = stringResource(android.R.string.cancel),
                                onClick = dismiss,
                                enabled = show && !busy,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                text = stringResource(R.string.window_freeze),
                                enabled = show && !busy,
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.textButtonColorsPrimary(),
                                onClick = {
                                    if (!show || busy) return@TextButton
                                    busy = true
                                    lifecycleScope.launch {
                                        val ok = repo.freezeAppWithRoot(target)
                                        if (ok) {
                                            repo.refreshSinglePackage(target)
                                        }
                                        val notice = if (ok) "已冻结「$label」" else "冻结失败：请检查 Root 或 Shizuku 权限"
                                        Toast.makeText(this@ConfirmFreezeActivity, notice, Toast.LENGTH_SHORT).show()
                                        show = false
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    override fun finish() {
        super.finish()
        disableOverlayWindowTransition()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations && !isFinishing) {
            finish()
        }
    }

    companion object {
        const val EXTRA_PACKAGE = "com.searchevo.miuix.extra.FREEZE_PACKAGE"
    }
}
