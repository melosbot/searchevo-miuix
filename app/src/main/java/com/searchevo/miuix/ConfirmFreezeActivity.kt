package com.searchevo.miuix

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.searchevo.miuix.data.UserSettings
import com.searchevo.miuix.ui.theme.SearchEvoTheme
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.window.WindowDialog

class ConfirmFreezeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repo = SearchEvoApp.instance.searchRepository
        val target = intent.getStringExtra(EXTRA_PACKAGE).orEmpty()
        val label = repo.freezableAppLabel(target)
        if (label == null) {
            Toast.makeText(this, "当前应用不支持冻结", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        setContent {
            val settings by SearchEvoApp.instance.settingsStore.settingsFlow.collectAsStateWithLifecycle(
                initialValue = UserSettings(),
            )
            var show by remember { mutableStateOf(true) }
            var busy by remember { mutableStateOf(false) }
            SearchEvoTheme(themeMode = settings.themeMode) {
                WindowDialog(
                    show = show,
                    title = "冻结「$label」？",
                    summary = "将停止此应用（$target），之后可从应用列表解冻。",
                    onDismissRequest = { if (!busy) show = false },
                    onDismissFinished = ::finish,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        TextButton("取消", onClick = { show = false }, enabled = !busy, modifier = Modifier.weight(1f))
                        TextButton(
                            text = "冻结",
                            enabled = !busy,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                            onClick = {
                                busy = true
                                lifecycleScope.launch {
                                    val ok = repo.freezeAppWithRoot(target)
                                    if (ok) {
                                        repo.refreshSinglePackage(target)
                                    }
                                    val notice = if (ok) "已冻结「$label」" else "冻结失败：请检查 Root 权限"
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
