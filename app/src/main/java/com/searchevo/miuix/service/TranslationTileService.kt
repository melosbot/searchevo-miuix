package com.searchevo.miuix.service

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
        launchFromTile(2003, ActionRouter.buildTranslateIntent(this, clip))
    }
}
