package com.searchevo.miuix.service

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.graphics.Point
import android.hardware.display.DisplayManager
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Binder
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.ServiceCompat
import com.searchevo.miuix.R
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.nio.ByteBuffer

/** Bound only while a user-approved OCR request is waiting for its first frame. */
class OcrProjectionService : Service() {
    private var capturing = false

    override fun onBind(intent: Intent): IBinder = CaptureBinder()

    inner class CaptureBinder : Binder() {
        suspend fun capture(grant: Intent, size: Point): Bitmap {
            check(!capturing)
            capturing = true
            try {
                // The foreground type must be active *before* consuming the single-use grant.
                val type = if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION else 0
                ServiceCompat.startForeground(this@OcrProjectionService, 1204, notification(), type)
                val manager = checkNotNull(getSystemService(MediaProjectionManager::class.java))
                val projection = checkNotNull(manager.getMediaProjection(Activity.RESULT_OK, grant))
                try {
                    return projection.readFrame(size)
                } finally {
                    runCatching { projection.stop() }
                }
            } finally {
                capturing = false
                ServiceCompat.stopForeground(this@OcrProjectionService, ServiceCompat.STOP_FOREGROUND_REMOVE)
            }
        }
    }

    private suspend fun MediaProjection.readFrame(size: Point): Bitmap {
        val handler = Handler(Looper.getMainLooper())
        val ready = CompletableDeferred<Unit>()
        val callback = object : MediaProjection.Callback() {
            override fun onStop() {
                ready.completeExceptionally(IllegalStateException("Screen sharing stopped"))
            }
        }
        registerCallback(callback, handler)
        try {
            ImageReader.newInstance(size.x, size.y, PixelFormat.RGBA_8888, 2).use { reader ->
                reader.setOnImageAvailableListener({ ready.complete(Unit) }, handler)
                val display = checkNotNull(
                    createVirtualDisplay(
                        "SearchEVO OCR", size.x, size.y, resources.configuration.densityDpi,
                        DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, reader.surface, null, handler,
                    ),
                )
                try {
                    ready.await()
                    return withContext(Dispatchers.Default) {
                        checkNotNull(reader.acquireLatestImage()).use { image ->
                            val plane = image.planes.first()
                            check(plane.pixelStride == 4)
                            copyRgbaFrame(plane.buffer, image.width, image.height, plane.rowStride)
                        }
                    }
                } finally {
                    display.release()
                }
            }
        } finally {
            unregisterCallback(callback)
        }
    }

    private fun notification(): Notification {
        val id = "ocr_projection"
        val channel = NotificationChannel(id, getString(R.string.tile_ocr_label), NotificationManager.IMPORTANCE_LOW)
        channel.setShowBadge(false)
        getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        return Notification.Builder(this, id)
            .setSmallIcon(R.drawable.ic_tile_screen)
            .setContentTitle(getString(R.string.ocr_capturing))
            .setOngoing(true)
            .build()
    }
}

/** Bind in-process; neither the grant nor the frame is put in a service intent or saved state. */
internal suspend fun Activity.captureOcrFrame(grant: Intent): Bitmap? = withTimeoutOrNull(5_000L) {
    val size = if (Build.VERSION.SDK_INT >= 30) {
        val bounds = windowManager.maximumWindowMetrics.bounds
        Point(bounds.width(), bounds.height())
    } else {
        @Suppress("DEPRECATION")
        Point().also { windowManager.defaultDisplay.getRealSize(it) }
    }
    val service = CompletableDeferred<OcrProjectionService.CaptureBinder>()
    val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName, binder: IBinder) {
            if (binder is OcrProjectionService.CaptureBinder) service.complete(binder) else onNullBinding(name)
        }

        override fun onServiceDisconnected(name: ComponentName) {
            service.completeExceptionally(IllegalStateException("Capture service disconnected"))
        }

        override fun onNullBinding(name: ComponentName) = onServiceDisconnected(name)
        override fun onBindingDied(name: ComponentName) = onServiceDisconnected(name)
    }
    val intent = Intent(this@captureOcrFrame, OcrProjectionService::class.java)
    try {
        check(bindService(intent, connection, Context.BIND_AUTO_CREATE))
        service.await().capture(grant, size)
    } finally {
        runCatching { unbindService(connection) }
    }
}

/** Android may omit the trailing padding of the last row of the image plane. */
internal fun copyRgbaFrame(pixels: ByteBuffer, width: Int, height: Int, rowStride: Int): Bitmap {
    val rowBytes = width * 4
    require(rowStride >= rowBytes && pixels.remaining() >= (height - 1L) * rowStride + rowBytes)
    val packed = if (rowStride == rowBytes) pixels else {
        val data = ByteBuffer.allocateDirect(rowBytes * height)
        val start = pixels.position()
        repeat(height) { row ->
            val offset = start + row * rowStride
            pixels.limit(offset + rowBytes).position(offset)
            data.put(pixels)
        }
        data.rewind()
        data
    }
    return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply { copyPixelsFromBuffer(packed) }
}
