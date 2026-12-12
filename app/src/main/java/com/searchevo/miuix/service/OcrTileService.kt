package com.searchevo.miuix.service

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.searchevo.miuix.ScreenOcrActivity
import com.searchevo.miuix.SearchEvoApp
import com.searchevo.miuix.data.OcrEngineOption
import com.searchevo.miuix.ocr.OnlineOcrEngines
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Quick Settings Tile for integrated CopyEVO PaddleOCR screen capture.
 */
class OcrTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            state = if (EvoAccessibilityService.isRunning.value) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        SearchEvoApp.instance.appScope.launch {
            val engine = runCatching {
                SearchEvoApp.instance.settingsStore.settingsFlow.first().ocrConfig.engine
            }.getOrDefault(OcrEngineOption.ANDROID_SYSTEM)

            Handler(Looper.getMainLooper()).post {
                val acc = EvoAccessibilityService.instance
                if (engine == OcrEngineOption.COPY_EVO_PLUGIN && OnlineOcrEngines.isCopyEvoInstalled(this@OcrTileService)) {
                    if (acc != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        acc.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE)
                        Handler(Looper.getMainLooper()).postDelayed({
                            OnlineOcrEngines.launchCopyEvoPlugin(this@OcrTileService)
                        }, 320L)
                    } else {
                        val copyEvoIntent = Intent(OnlineOcrEngines.COPY_EVO_ACTION_OCR).apply {
                            setPackage(OnlineOcrEngines.COPY_EVO_PACKAGE)
                            putExtra("callerPackage", packageName)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                            val pi = PendingIntent.getActivity(
                                this@OcrTileService,
                                2005,
                                copyEvoIntent,
                                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                            )
                            runCatching { startActivityAndCollapse(pi) }
                                .onFailure { OnlineOcrEngines.launchCopyEvoPlugin(this@OcrTileService) }
                        } else {
                            @Suppress("DEPRECATION")
                            runCatching { startActivityAndCollapse(copyEvoIntent) }
                                .onFailure { OnlineOcrEngines.launchCopyEvoPlugin(this@OcrTileService) }
                        }
                    }
                    return@post
                }

                if (acc != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    // Collapse shade via quick intent/delay or wait for shade close then take silent screenshot
                    val collapseIntent = Intent(this@OcrTileService, ScreenOcrActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    // Wait briefly for QS panel collapse if user tapped tile, or trigger immediately via Accessibility
                    Handler(Looper.getMainLooper()).postDelayed({
                        acc.captureScreenForOcr()
                    }, 420L)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        // Use Accessibility global action to dismiss notification shade cleanly before screenshot!
                        acc.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE)
                    } else {
                        @Suppress("DEPRECATION")
                        startActivityAndCollapse(collapseIntent)
                    }
                } else {
                    val intent = Intent(this@OcrTileService, ScreenOcrActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        val pi = PendingIntent.getActivity(
                            this@OcrTileService,
                            2004,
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
        }
    }
}
