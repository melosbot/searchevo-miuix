package com.searchevo.miuix

import android.app.Activity
import android.app.PendingIntent
import android.content.Intent
import android.graphics.Bitmap
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Bundle
import android.os.Looper
import android.service.quicksettings.TileService
import com.searchevo.miuix.data.ActionRouter
import com.searchevo.miuix.data.BackupManager
import com.searchevo.miuix.data.OcrCaptureMode
import com.searchevo.miuix.data.OcrConfig
import com.searchevo.miuix.data.OcrEngineOption
import com.searchevo.miuix.data.UserSettings
import com.searchevo.miuix.ocr.OnlineOcrEngines
import com.searchevo.miuix.service.EvoAccessibilityService
import com.searchevo.miuix.service.OcrTileService
import com.searchevo.miuix.service.RootOcrCapture
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
import org.robolectric.shadows.ShadowService
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = SearchEvoApp::class, shadows = [ScreenProjectionTest.ConsentManager::class, ScreenProjectionTest.Tile::class])
@ConscryptMode(ConscryptMode.Mode.OFF)
class ScreenProjectionTest {
    @Implements(MediaProjectionManager::class)
    class ConsentManager {
        @Implementation
        fun createScreenCaptureIntent() = Intent("test.system.CAPTURE_SCREEN")
    }

    @Implements(TileService::class)
    class Tile : ShadowService() {
        var target: PendingIntent? = null
        @Implementation(minSdk = 34)
        fun startActivityAndCollapse(pending: PendingIntent) { target = pending }
    }

    private fun launchIntent(captureMode: OcrCaptureMode = OcrCaptureMode.MEDIA_PROJECTION): Intent {
        val app = SearchEvoApp.instance
        val engine = if (BuildConfig.HAS_EMBEDDED_PADDLE_OCR) OcrEngineOption.PADDLE_OFFLINE else OcrEngineOption.BAIDU_GENERAL
        runBlocking {
            app.settingsStore.replaceSettings(
                UserSettings(ocrConfig = OcrConfig(engine = engine, captureMode = captureMode)),
            )
        }
        assertNull(EvoAccessibilityService.instance)
        assertTrue(ActionRouter.openScreenOcr(app, engine))
        val launch = shadowOf(app).nextStartedActivityForResult
        assertEquals(-1, launch.requestCode)
        return launch.intent
    }

    @Test
    fun `accessibility mode captures a single frame when ready and guides setup when disabled`() {
        val app = SearchEvoApp.instance
        val intent = launchIntent(OcrCaptureMode.ACCESSIBILITY)
        // Disabled accessibility shows guidance without requesting projection or root.
        val disabled = Robolectric.buildActivity(ScreenOcrActivity::class.java, intent)
        disabled.get().rootCapture = RootOcrCapture { throw AssertionError("unexpected root capture") }
        disabled.get().isAccessibilityReady = { false }
        disabled.create()
        disabled.get().bindTestWindowClock()
        disabled.start().resume().visible().windowFocusChanged(true)
        try {
            disabled.get().awaitSearchItem(app.getString(R.string.window_ocr_open_accessibility))
            assertNull(shadowOf(disabled.get()).nextStartedActivityForResult)
        } finally {
            disabled.pause().stop().destroy()
            shadowOf(Looper.getMainLooper()).idle()
        }

        // Enabled accessibility captures directly without projection consent.
        var calls = 0
        val ready = Robolectric.buildActivity(ScreenOcrActivity::class.java, intent)
        ready.get().rootCapture = RootOcrCapture { throw AssertionError("unexpected root capture") }
        ready.get().isAccessibilityReady = { true }
        ready.get().accessibilityCapture = { calls++; Bitmap.createBitmap(24, 48, Bitmap.Config.ARGB_8888) }
        ready.create()
        ready.get().bindTestWindowClock()
        ready.start().resume().visible().windowFocusChanged(true)
        try {
            ready.get().awaitSearchItem(app.getString(R.string.window_ocr_frame))
            assertEquals(1, calls)
            assertNull(shadowOf(ready.get()).nextStartedActivityForResult)
        } finally {
            ready.pause().stop().destroy()
            shadowOf(Looper.getMainLooper()).idle()
        }
    }

    @Test
    fun `internal OCR asks for projection on every launch and cancel does not start capture`() {
        repeat(2) {
            val intent = launchIntent()
            val controller = Robolectric.buildActivity(ScreenOcrActivity::class.java, intent).create().start()
            val screen = controller.get()
            val request = shadowOf(screen).nextStartedActivityForResult
            assertNotNull(request)
            assertEquals("test.system.CAPTURE_SCREEN", request.intent.action)
            assertNull(shadowOf(screen).nextStartedActivityForResult)
            assertFalse(isExported(intent))
            assertFalse(screen.isFinishing)
            shadowOf(screen).receiveResult(request.intent, Activity.RESULT_CANCELED, null)
            assertTrue(screen.isFinishing)
            assertTrue(shadowOf(SearchEvoApp.instance).boundServiceConnections.isEmpty())
            controller.stop().destroy()
        }
    }

    @Test
    fun `a pending consent survives recreation without requesting projection twice`() {
        val intent = launchIntent()
        val first = Robolectric.buildActivity(ScreenOcrActivity::class.java, intent).create().start()
        val request = shadowOf(first.get()).nextStartedActivityForResult
        assertNotNull(request)
        val state = Bundle()
        first.saveInstanceState(state).stop().destroy()
        val restored = Robolectric.buildActivity(ScreenOcrActivity::class.java, intent).create(state).start()
        assertNull(shadowOf(restored.get()).nextStartedActivityForResult)
        restored.get().activityResultRegistry.dispatchResult(request.requestCode, Activity.RESULT_OK, null)
        assertTrue(restored.get().isFinishing)
        restored.stop().destroy()
    }

    @Test
    fun `OCR tile collapses to the same private entry without accessibility`() {
        val app = SearchEvoApp.instance
        val expected = launchIntent()
        val tile = Robolectric.buildService(OcrTileService::class.java).create()
        tile.get().onClick()
        shadowOf(Looper.getMainLooper()).idle()
        val target = Shadow.extract<Tile>(tile.get()).target
        assertNotNull(target)
        assertTrue(target!!.isImmutable)
        assertEquals(expected.component, shadowOf(target).savedIntent.component)
        assertTrue(shadowOf(app).boundServiceConnections.isEmpty())
        tile.destroy()
    }

    @Test
    fun `plugin selection targets CopyEVO only when installed`() {
        val app = SearchEvoApp.instance
        fun target() = ActionRouter.buildScreenOcrIntent(app, OcrEngineOption.COPY_EVO_PLUGIN)
        assertEquals(ScreenOcrActivity.CAPTURE_ENTRY, target().component?.className)
        shadowOf(app.packageManager).installPackage(android.content.pm.PackageInfo().apply {
            packageName = OnlineOcrEngines.COPY_EVO_PACKAGE
        })
        val plugin = target()
        assertEquals(OnlineOcrEngines.COPY_EVO_PACKAGE, plugin.`package`)
        assertEquals(OnlineOcrEngines.COPY_EVO_ACTION_OCR, plugin.action)
        assertEquals(app.packageName, plugin.getStringExtra("callerPackage"))
    }

    @Test
    fun `retired system engine in a backup keeps other settings and never opts in to cloud OCR`() = runBlocking {
        val app = SearchEvoApp.instance
        val file = File.createTempFile("ocr", ".json", app.cacheDir)
        try {
            file.writeText("""{"enableGlassBlur":false,"ocrConfig":{"engine":"ANDROID_SYSTEM"}}""")
            val (_, settings) = BackupManager.importBackupFromUri(app, Uri.fromFile(file), UserSettings())
            assertEquals(false, settings?.enableGlassBlur)
            assertEquals(OcrEngineOption.PADDLE_OFFLINE, settings?.ocrConfig?.engine)
        } finally {
            file.delete()
        }
    }

    @Test
    fun `external OCR links and plugin results cannot start capture automatically`() {
        runBlocking {
            SearchEvoApp.instance.settingsStore.updateOcrConfig { it.copy(rootScreenshot = true) }
        }
        for (uri in listOf("searchevo-miuix://main/ocr", "searchevo://main/screenContent")) {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uri)).setClass(SearchEvoApp.instance, ScreenOcrActivity::class.java)
            val controller = Robolectric.buildActivity(ScreenOcrActivity::class.java, intent)
            controller.get().rootCapture = RootOcrCapture { throw AssertionError("external root request") }
            controller.create().start()
            assertNull(shadowOf(controller.get()).nextStartedActivityForResult)
            controller.stop().destroy()
        }
    }

    @Suppress("DEPRECATION")
    private fun isExported(intent: Intent) = SearchEvoApp.instance.packageManager.getActivityInfo(intent.component!!, 0).exported
}
