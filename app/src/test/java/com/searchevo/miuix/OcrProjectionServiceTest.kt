package com.searchevo.miuix

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Handler
import android.os.Looper
import android.view.Surface
import androidx.compose.ui.semantics.SemanticsActions
import androidx.lifecycle.lifecycleScope
import com.searchevo.miuix.data.ActionRouter
import com.searchevo.miuix.data.OcrCaptureMode
import com.searchevo.miuix.data.OcrConfig
import com.searchevo.miuix.data.OcrEngineOption
import com.searchevo.miuix.data.UserSettings
import com.searchevo.miuix.service.OcrProjectionService
import com.searchevo.miuix.service.captureOcrFrame
import com.searchevo.miuix.service.copyRgbaFrame
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowImageReader
import java.nio.ByteBuffer
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [34], application = SearchEvoApp::class,
    shadows = [OcrProjectionServiceTest.Manager::class, OcrProjectionServiceTest.Projection::class,
        OcrProjectionServiceTest.Display::class, OcrProjectionServiceTest.Frame::class, OcrProjectionServiceTest.Plane::class],
)
@ConscryptMode(ConscryptMode.Mode.OFF)
class OcrProjectionServiceTest {
    private companion object {
        val events = mutableListOf<String>()
        lateinit var service: OcrProjectionService
        lateinit var onStop: MediaProjection.Callback
        lateinit var output: Surface
    }

    @Implements(MediaProjectionManager::class)
    class Manager {
        @Implementation fun createScreenCaptureIntent() = Intent("test.system.CAPTURE_SCREEN")

        @Implementation fun getMediaProjection(resultCode: Int, data: Intent): MediaProjection {
            assertEquals(Activity.RESULT_OK, resultCode)
            assertEquals("test.GRANT", data.action)
            assertNotNull(shadowOf(service).lastForegroundNotification)
            assertFalse(shadowOf(service).isForegroundStopped)
            events += "grant"
            return Shadow.newInstanceOf(MediaProjection::class.java)
        }
    }

    @Implements(MediaProjection::class)
    class Projection {
        @Implementation fun registerCallback(callback: MediaProjection.Callback, handler: Handler) {
            onStop = callback
            events += "register"
        }

        @Suppress("UNUSED_PARAMETER")
        @Implementation fun createVirtualDisplay(
            name: String, width: Int, height: Int, dpi: Int, flags: Int, surface: Surface,
            callback: VirtualDisplay.Callback?, handler: Handler?,
        ): VirtualDisplay {
            assertTrue(width > 0 && height > 0 && dpi > 0)
            output = surface
            events += "display"
            return Shadow.newInstanceOf(VirtualDisplay::class.java)
        }

        @Implementation fun unregisterCallback(callback: MediaProjection.Callback) {
            assertSame(onStop, callback)
            events += "unregister"
        }

        @Implementation fun stop() { events += "stop" }
    }

    @Implements(VirtualDisplay::class)
    class Display {
        @Implementation fun release() { events += "release" }
    }

    // Robolectric posts ImageReader callbacks, but its simulated surface has no RGBA plane.
    @Implements(className = "android.media.ImageReader\$SurfaceImage")
    class Frame : ShadowImageReader.ShadowSurfaceImage() {
        @Implementation override fun getWidth() = 1
        @Implementation override fun getHeight() = 2
        @Implementation fun getPlanes(): Array<Image.Plane> = arrayOf(
            Shadow.newInstanceOf("android.media.ImageReader\$SurfaceImage\$SurfacePlane") as Image.Plane,
        )
    }

    @Implements(className = "android.media.ImageReader\$SurfaceImage\$SurfacePlane")
    class Plane {
        @Implementation fun getPixelStride() = 4
        @Implementation fun getRowStride() = 8
        @Implementation fun getBuffer(): ByteBuffer = ByteBuffer.wrap(byteArrayOf(1, 2, 3, 4, 0, 0, 0, 0, 5, 6, 7, 8))
    }

    private val main get() = shadowOf(Looper.getMainLooper())
    private val app get() = SearchEvoApp.instance

    @Before fun reset() {
        events.clear()
        // No credentials: the engine reports a local validation error without contacting a provider.
        runBlocking {
            app.settingsStore.replaceSettings(
                UserSettings(
                    ocrConfig = OcrConfig(
                        engine = OcrEngineOption.BAIDU_GENERAL,
                        captureMode = OcrCaptureMode.MEDIA_PROJECTION,
                    ),
                ),
            )
        }
    }

    private fun withService(block: () -> Unit) {
        val host = Robolectric.buildService(OcrProjectionService::class.java).create()
        service = host.get()
        val intent = Intent(app, OcrProjectionService::class.java)
        shadowOf(app).setComponentNameAndServiceForBindService(intent.component!!, service.onBind(intent))
        try {
            block()
        } finally {
            host.destroy()
            main.idle()
        }
    }

    private fun withCapture(block: (ScreenOcrActivity) -> Unit) = withService {
        val intent = ActionRouter.buildScreenOcrIntent(app, OcrEngineOption.BAIDU_GENERAL)
        val screen = Robolectric.buildActivity(ScreenOcrActivity::class.java, intent).create().start().resume().visible().windowFocusChanged(true)
        try {
            block(screen.get())
        } finally {
            screen.pause().stop().destroy()
        }
    }

    private fun grant(screen: ScreenOcrActivity) {
        val request = shadowOf(screen).nextStartedActivityForResult
        assertTrue(events.isEmpty())
        shadowOf(screen).receiveResult(request.intent, Activity.RESULT_OK, Intent("test.GRANT"))
        main.idle()
        assertTrue(events.isEmpty())
        main.idleFor(screen.projectionSettleDelayMs + 50L, TimeUnit.MILLISECONDS)
        assertEquals(listOf("grant", "register", "display"), events)
    }

    private fun assertReleased() {
        assertEquals(listOf("grant", "register", "display", "release", "unregister", "stop"), events)
        assertTrue(shadowOf(service).isForegroundStopped)
        assertFalse(shadowOf(service).isLastForegroundNotificationAttached)
        assertTrue(shadowOf(app).boundServiceConnections.isEmpty())
        assertEquals(1, shadowOf(app).unboundServiceConnections.size)
    }

    @Test fun `consent from OCR page renders the captured frame after stopping sharing`() = withService {
        withSearchActivity(ScreenOcrActivity::class.java) {
            val capture = awaitSearchItem(getString(R.string.window_ocr_capture))
            capture.config[SemanticsActions.OnClick].action!!.invoke()
            grant(this as ScreenOcrActivity)
            output.unlockCanvasAndPost(output.lockCanvas(null))
            awaitSearchItem(getString(R.string.window_ocr_frame))
            assertReleased()
            awaitSearchItem("列表视图")
        }
    }

    @Test fun `stopping sharing ends the service before retry`() = withCapture { screen ->
        grant(screen)
        onStop.onStop()
        main.idle()
        assertReleased()
        assertFalse(screen.isFinishing)
        main.idleFor(6, TimeUnit.SECONDS)
        assertReleased()
    }

    @Test fun `no frame times out and unbinds`() = withCapture { screen ->
        grant(screen)
        main.idleFor(6, TimeUnit.SECONDS)
        assertReleased()
    }

    @Test fun `closing during projection cancels and ignores a late stop`() = withCapture { screen ->
        grant(screen)
        screen.finish()
        main.idle()
        assertReleased()
        onStop.onStop()
        assertReleased()
    }

    @Test fun `foreground denial does not consume grant or keep a binding`() = withCapture { screen ->
        shadowOf(service).setThrowInStartForeground(SecurityException("denied"))
        val request = shadowOf(screen).nextStartedActivityForResult
        shadowOf(screen).receiveResult(request.intent, Activity.RESULT_OK, Intent("test.GRANT"))
        main.idleFor(screen.projectionSettleDelayMs + 50L, TimeUnit.MILLISECONDS)
        assertTrue(events.isEmpty())
        assertTrue(shadowOf(app).boundServiceConnections.isEmpty())
        assertTrue(shadowOf(service).isForegroundStopped)
    }

    @Test fun `closing before the consent dialog settles never consumes grant or binds service`() = withCapture { screen ->
        val request = shadowOf(screen).nextStartedActivityForResult
        shadowOf(screen).receiveResult(request.intent, Activity.RESULT_OK, Intent("test.GRANT"))
        main.idle()
        assertTrue(events.isEmpty())
        screen.finish()
        main.idleFor(screen.projectionSettleDelayMs + 100L, TimeUnit.MILLISECONDS)
        assertTrue(events.isEmpty())
        assertTrue(shadowOf(app).boundServiceConnections.isEmpty())
    }

    @Test fun `single padded frame stops sharing before the bitmap is delivered`() = withCapture { screen ->
        var result: Bitmap? = null
        val task = screen.lifecycleScope.launch {
            result = screen.captureOcrFrame(Intent("test.GRANT"))
            assertReleased()
        }
        main.idle()
        assertEquals(listOf("grant", "register", "display"), events)
        output.unlockCanvasAndPost(output.lockCanvas(null))
        for (i in 1..200) {
            main.idle()
            if (task.isCompleted) break
            Thread.sleep(5)
        }
        assertNotNull(result)
        val frame = checkNotNull(result)
        assertEquals(1, frame.width)
        assertEquals(2, frame.height)
        val pixels = ByteBuffer.allocate(8)
        frame.copyPixelsToBuffer(pixels)
        assertArrayEquals(byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8), pixels.array())
        assertReleased()
    }

    @Test fun `tightly packed frames are not cropped`() {
        val pixels = byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8)
        val bitmap = copyRgbaFrame(ByteBuffer.wrap(pixels), 2, 1, 8)
        val result = ByteBuffer.allocate(8)
        bitmap.copyPixelsToBuffer(result)
        assertArrayEquals(pixels, result.array())
    }

    @Test fun `short and truncated row strides are rejected`() {
        assertThrows(IllegalArgumentException::class.java) { copyRgbaFrame(ByteBuffer.allocate(32), 2, 2, 4) }
        assertThrows(IllegalArgumentException::class.java) { copyRgbaFrame(ByteBuffer.allocate(19), 2, 2, 12) }
    }
}
