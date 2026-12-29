package com.searchevo.miuix.service

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.searchevo.miuix.SearchEvoApp
import com.searchevo.miuix.data.ActionRouter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Launch consent from a visible activity, after System UI has collapsed the shade. */
class OcrTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            state = Tile.STATE_ACTIVE
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val app = SearchEvoApp.instance
        app.appScope.launch(Dispatchers.Main.immediate) {
            val engine = app.settingsStore.settingsFlow.first().ocrConfig.engine
            val intent = ActionRouter.buildScreenOcrIntent(this@OcrTileService, engine)
            runCatching { launchFromTile(2004, intent) }
                .onFailure { ActionRouter.openScreenOcr(this@OcrTileService, engine) }
        }
    }
}
