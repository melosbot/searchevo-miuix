package com.searchevo.miuix.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.searchevo.miuix.SearchEvoApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        SearchEvoApp.instance.appScope.launch(Dispatchers.IO) {
            try {
                val settings = SearchEvoApp.instance.settingsStore.settingsFlow.first()
                if (settings.edgeConfig.overlayEnabled &&
                    Settings.canDrawOverlays(context) &&
                    !EvoAccessibilityService.isRunning.value
                ) {
                    runCatching { EdgeOverlayService.start(context) }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
