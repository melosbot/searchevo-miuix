package com.searchevo.miuix

import android.app.SearchManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.searchevo.miuix.ui.SearchEvoRoot
import com.searchevo.miuix.ui.SearchEvoViewModel
import com.searchevo.miuix.ui.theme.SearchEvoTheme

class MainActivity : ComponentActivity() {

    private val viewModel: SearchEvoViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            handleIncomingIntent(intent)
            viewModel.scheduleStartupShortcutScan()
        }

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            SearchEvoTheme(themeMode = settings.themeMode) {
                SearchEvoRoot(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshAppUsage()
        window.decorView.post { viewModel.refreshClipboard() }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            window.decorView.post { viewModel.refreshClipboard() }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val incomingText = when (intent.action) {
            Intent.ACTION_PROCESS_TEXT -> intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()
            Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT)
            Intent.ACTION_WEB_SEARCH, Intent.ACTION_SEARCH, SearchManager.INTENT_ACTION_GLOBAL_SEARCH -> intent.getStringExtra(SearchManager.QUERY)
            Intent.ACTION_VIEW -> intent.data?.takeIf { it.isHierarchical }?.getQueryParameter("q")
            else -> null
        }?.trim()

        if (!incomingText.isNullOrEmpty()) {
            viewModel.setQuery(incomingText)
        }
    }
}
