package com.searchevo.miuix.service

import android.app.PendingIntent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.searchevo.miuix.SearchEvoApp
import com.searchevo.miuix.data.ActionRouter

/**
 * Quick Settings Tile matching classic SearchEVO "翻译(剪贴板)":
 * Translates clipboard text (or opens empty quick-translate sheet) in-app via Google Translate API.
 */
class TranslationTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            state = Tile.STATE_ACTIVE
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val clip = SearchEvoApp.instance.searchRepository.readClipboardText()
        val intent = ActionRouter.buildTranslateIntent(this, clip)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pi = PendingIntent.getActivity(
                this,
                2003,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            startActivityAndCollapse(pi)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
