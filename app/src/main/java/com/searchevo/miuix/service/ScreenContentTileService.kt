package com.searchevo.miuix.service

import android.content.Intent
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.searchevo.miuix.ScreenContentActivity

class ScreenContentTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            state = if (EvoAccessibilityService.isRunning.value) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val paragraphs = EvoAccessibilityService.instance?.extractScreenTexts().orEmpty()
        val intent = Intent(this, ScreenContentActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            if (paragraphs.isNotEmpty()) {
                putStringArrayListExtra(ScreenContentActivity.EXTRA_PARAGRAPHS, ArrayList(paragraphs))
            }
        }
        launchFromTile(2002, intent)
    }
}
