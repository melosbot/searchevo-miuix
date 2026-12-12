package com.jwg.copyevo.screenContent.screenshot

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.graphics.Point
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Binder
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.DisplayMetrics
import android.view.WindowManager
import androidx.core.app.ServiceCompat
import com.jwg.copyevo.R
import com.jwg.copyevo.logging.FileLog

class CaptureScreenService : Service() {
    interface Callback {
        fun onCaptured(bitmap: Bitmap)
        fun onError(error: Throwable)
    }

    inner class CaptureBinder : Binder() {
        fun capture(callback: Callback) {
            FileLog.i(TAG, "binder capture requested")
            startCapture(callback)
        }
    }

    private val binder = CaptureBinder()
    private val handler = Handler(Looper.getMainLooper())

    private var bindIntent: Intent? = null
    private var mediaProjection: MediaProjection? = null
    private var projectionCallback: MediaProjection.Callback? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null

    override fun onBind(intent: Intent): IBinder {
        bindIntent = intent
        FileLog.i(TAG, "onBind hasCode=${intent.hasExtra(EXTRA_RESULT_CODE)} hasData=${intent.hasExtra(EXTRA_RESULT_DATA)}")
        startForegroundSafe()
        return binder
    }

    override fun onDestroy() {
        cleanupProjection()
        handler.removeCallbacksAndMessages(null)
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    private fun startForegroundSafe() {
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, createNotification(), fgsType)
    }

    private fun startCapture(callback: Callback) {
        val intent = bindIntent
        if (intent == null) {
            FileLog.e(TAG, "Missing bind intent")
            callback.onError(IllegalStateException("Missing bind intent"))
            stopSelf()
            return
        }

        try {
            val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, -1)
            val resultData = intent.parcelableExtraCompat<Intent>(EXTRA_RESULT_DATA)
                ?: error("Missing media projection data")
            val manager = getSystemService(MediaProjectionManager::class.java)
            val projection = manager?.getMediaProjection(resultCode, resultData)
                ?: error("Unable to obtain MediaProjection")
            mediaProjection = projection

            val display = displayInfo()
            FileLog.i(TAG, "startCapture display=${display.width}x${display.height}, densityDpi=${display.densityDpi}")
            val reader = ImageReader.newInstance(display.width, display.height, PixelFormat.RGBA_8888, 2)
            imageReader = reader

            val callbackImpl = object : MediaProjection.Callback() {
                override fun onStop() {
                    cleanupProjection()
                }
            }
            projectionCallback = callbackImpl
            projection.registerCallback(callbackImpl, handler)

            virtualDisplay = projection.createVirtualDisplay(
                "CopyEVOCapture",
                display.width,
                display.height,
                display.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                reader.surface,
                null,
                null,
            )

            acquireImageWithRetry(display.width, display.height, callback, attemptsLeft = 8)
        } catch (t: Throwable) {
            FileLog.e(TAG, "startCapture failed", t)
            cleanupProjection()
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            callback.onError(t)
            stopSelf()
        }
    }

    private fun acquireImageWithRetry(width: Int, height: Int, callback: Callback, attemptsLeft: Int) {
        handler.postDelayed({
            val image = imageReader?.acquireLatestImage()
            if (image == null) {
                FileLog.w(TAG, "No image yet attemptsLeft=$attemptsLeft")
                if (attemptsLeft > 0) {
                    acquireImageWithRetry(width, height, callback, attemptsLeft - 1)
                } else {
                    cleanupProjection()
                    ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
                    callback.onError(IllegalStateException("No screen image available"))
                    stopSelf()
                }
                return@postDelayed
            }

            try {
                FileLog.i(TAG, "image acquired format=${image.format}, width=${image.width}, height=${image.height}")
                callback.onCaptured(image.toBitmap(width, height))
            } catch (t: Throwable) {
                FileLog.e(TAG, "Failed converting captured image", t)
                callback.onError(t)
            } finally {
                image.close()
                cleanupProjection()
                ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }, CAPTURE_RETRY_DELAY_MS)
    }

    private fun Image.toBitmap(width: Int, height: Int): Bitmap {
        val plane = planes.first()
        val buffer = plane.buffer
        val pixelStride = plane.pixelStride
        val rowStride = plane.rowStride
        val rowPadding = rowStride - pixelStride * width
        val bitmapWidth = width + rowPadding / pixelStride
        FileLog.i(TAG, "toBitmap pixelStride=$pixelStride rowStride=$rowStride rowPadding=$rowPadding bitmapWidth=$bitmapWidth")
        val padded = Bitmap.createBitmap(bitmapWidth, height, Bitmap.Config.ARGB_8888)
        padded.copyPixelsFromBuffer(buffer)
        if (bitmapWidth == width) return padded

        val cropped = Bitmap.createBitmap(padded, 0, 0, width, height)
        padded.recycle()
        return cropped
    }

    private fun displayInfo(): DisplayInfo {
        val windowManager = getSystemService(WindowManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.currentWindowMetrics.bounds
            return DisplayInfo(
                width = bounds.width(),
                height = bounds.height(),
                densityDpi = resources.displayMetrics.densityDpi,
            )
        }
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay.getMetrics(metrics)
        val point = Point()
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay.getRealSize(point)
        return DisplayInfo(
            width = point.x,
            height = point.y,
            densityDpi = metrics.densityDpi,
        )
    }

    private fun cleanupProjection() {
        FileLog.i(TAG, "cleanupProjection")
        virtualDisplay?.release()
        virtualDisplay = null
        imageReader?.close()
        imageReader = null
        projectionCallback?.let { callback ->
            runCatching { mediaProjection?.unregisterCallback(callback) }
        }
        projectionCallback = null
        val projection = mediaProjection
        mediaProjection = null
        projection?.stop()
    }

    private fun createNotification(): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_MIN,
            ).apply {
                setShowBadge(false)
            },
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.notification_capture_title))
            .setOngoing(true)
            .build()
    }

    private inline fun <reified T> Intent.parcelableExtraCompat(key: String): T? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getParcelableExtra(key, T::class.java)
        } else {
            @Suppress("DEPRECATION")
            getParcelableExtra(key) as? T
        }
    }

    private data class DisplayInfo(
        val width: Int,
        val height: Int,
        val densityDpi: Int,
    )

    companion object {
        private const val TAG = "CaptureScreenService"
        const val EXTRA_RESULT_CODE = "code"
        const val EXTRA_RESULT_DATA = "data"

        private const val CHANNEL_ID = "copyevo_capture"
        private const val NOTIFICATION_ID = 110
        private const val CAPTURE_RETRY_DELAY_MS = 120L
    }
}
