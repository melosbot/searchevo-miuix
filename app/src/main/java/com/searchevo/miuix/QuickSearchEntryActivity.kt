package com.searchevo.miuix

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import com.searchevo.miuix.ui.components.disableOverlayWindowTransition

/** Public assistant/shortcut entry can only open the panel, never trigger internal clipboard actions. */
class QuickSearchEntryActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        disableOverlayWindowTransition()
        val uri = intent.data
        val opensOverlay = intent.action == Intent.ACTION_VIEW &&
            uri?.scheme == "searchevo-miuix" && uri.host == "main" && uri.path == "/overlay"
        if (intent.action == Intent.ACTION_ASSIST || opensOverlay) {
            startActivity(Intent(this, OverlaySearchActivity::class.java))
        }
        finish()
        disableOverlayWindowTransition()
    }
}
