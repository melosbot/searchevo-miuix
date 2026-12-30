package com.searchevo.miuix.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.searchevo.miuix.MainActivity
import com.searchevo.miuix.OverlaySearchActivity
import com.searchevo.miuix.R
import com.searchevo.miuix.SearchEvoApp
import com.searchevo.miuix.data.toFloatingGlassStyle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class EdgeOverlayService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controller: EdgeHandleController? = null

    override fun onCreate() {
        super.onCreate()
        _isRunning.value = true
        ensureNotificationChannel()
        startForegroundSafe()

        controller = EdgeHandleController(this, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY).apply {
            startScreenStateTracking()
        }
        serviceScope.launch {
            combine(
                SearchEvoApp.instance.settingsStore.settingsFlow
                    .map { Triple(it.edgeConfig, it.wheelSlots, it.wheelDisplayMode) to it.toFloatingGlassStyle() }
                    .distinctUntilChanged(),
                EvoAccessibilityService.isRunning,
            ) { pair, accRunning -> pair to accRunning }
                .collect { (pair, accRunning) ->
                    val (triple, glassStyle) = pair
                    val (config, wheelSlots, displayMode) = triple
                    when {
                        !config.overlayEnabled || !Settings.canDrawOverlays(this@EdgeOverlayService) -> {
                            controller?.clear()
                            stopSelf()
                        }
                        accRunning -> {
                            controller?.clear()
                            stopSelf()
                        }
                        else -> {
                            controller?.applyConfig(config, wheelSlots, displayMode, glassStyle)
                        }
                    }
                }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Settings.canDrawOverlays(this) || EvoAccessibilityService.isRunning.value) {
            controller?.clear()
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        controller?.onConfigurationChanged()
    }

    override fun onDestroy() {
        controller?.release()
        controller = null
        serviceScope.cancel()
        _isRunning.value = false
        super.onDestroy()
    }

    private fun startForegroundSafe() {
        val notification = buildNotification()
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
    }

    private fun ensureNotificationChannel() {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "侧边悬浮手势服务",
            NotificationManager.IMPORTANCE_MIN,
        ).apply {
            description = "保持侧边与角落快搜触发区正常运行"
            setShowBadge(false)
        }
        nm.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val openSearchPending = PendingIntent.getActivity(
            this,
            101,
            Intent(this, OverlaySearchActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra(OverlaySearchActivity.EXTRA_WAIT_FOR_SHADE_COLLAPSE, true)
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val openMainPending = PendingIntent.getActivity(
            this,
            102,
            Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_tile_search)
            .setContentTitle("搜索进化 MIUIX 手势已就绪")
            .setContentText("点击呼出悬浮快搜，从屏幕边缘上滑/下滑/内滑即可触发")
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setContentIntent(openSearchPending)
            .addAction(0, "设置", openMainPending)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "edge_overlay_channel"
        private const val NOTIFICATION_ID = 1701

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun start(context: Context) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = Intent(context, EdgeOverlayService::class.java)
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, EdgeOverlayService::class.java))
        }
    }
}
