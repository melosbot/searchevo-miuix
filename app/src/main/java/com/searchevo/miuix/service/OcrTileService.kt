package com.searchevo.miuix.service

import android.app.PendingIntent
import android.os.Build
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
            runCatching {
                if (Build.VERSION.SDK_INT >= 34) {
                    val pending = PendingIntent.getActivity(
                        this@OcrTileService, 2004, intent,
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                    )
                    startActivityAndCollapse(pending)
                } else {
                    @Suppress("DEPRECATION")
                    startActivityAndCollapse(intent)
                }
            }.onFailure { ActionRouter.openScreenOcr(this@OcrTileService, engine) }
        }
    }
}
