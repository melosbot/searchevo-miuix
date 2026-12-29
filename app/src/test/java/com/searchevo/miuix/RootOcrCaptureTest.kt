package com.searchevo.miuix

import android.app.KeyguardManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Looper
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.lifecycle.lifecycleScope
import com.searchevo.miuix.data.ActionRouter
import com.searchevo.miuix.data.BackupManager
import com.searchevo.miuix.data.OcrCaptureMode
import com.searchevo.miuix.data.OcrConfig
import com.searchevo.miuix.data.OcrEngineOption
import com.searchevo.miuix.data.SettingsStore
import com.searchevo.miuix.data.UserSettings
import com.searchevo.miuix.service.RootOcrCapture
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = SearchEvoApp::class, shadows = [ScreenProjectionTest.ConsentManager::class])
@ConscryptMode(ConscryptMode.Mode.OFF)
class RootOcrCaptureTest {
    private val app get() = SearchEvoApp.instance
    private val local = OcrConfig(rootScreenshot = true)

    // No test launches su. Simulate the authorization handshake and a binary stdout pipe.
    private class Pipe(bytes: ByteArray = byteArrayOf(), val status: Int = 0, val pending: Boolean = false) : Process() {
        val request = ByteArrayOutputStream()
        val stopped = CountDownLatch(1)
        private val output = bytes.inputStream()
        override fun getOutputStream() = request
        override fun getInputStream() = output
        override fun getErrorStream() = byteArrayOf().inputStream()
        override fun exitValue() = status
        override fun waitFor() = status
        override fun waitFor(timeout: Long, unit: TimeUnit) = !pending || stopped.await(timeout, unit)
        override fun isAlive() = pending && stopped.count != 0L
        override fun destroy() = stopped.countDown()
    }

    private fun optIn() = runBlocking {
        app.settingsStore.replaceSettings(UserSettings(ocrConfig = local, enableGlassBlur = false))
    }

    @Test fun `only the packaged offline engine can opt in and imports cannot enable it`() = runBlocking {
        assertFalse(OcrConfig().useRootScreenshot)
        assertEquals(BuildConfig.HAS_EMBEDDED_PADDLE_OCR, local.useRootScreenshot)
        OcrEngineOption.entries.filterNot { it == OcrEngineOption.PADDLE_OFFLINE }.forEach {
            assertFalse(local.copy(engine = it).useRootScreenshot)
        }
        val file = File.createTempFile("ocr-root", ".json", app.cacheDir)
        try {
            file.writeText("""{"ocrConfig":{"captureMode":"ROOT","rootScreenshot":true},"appGridColumns":6}""")
            val (_, settings) = BackupManager.importBackupFromUri(app, Uri.fromFile(file), UserSettings())
            assertEquals(false, settings?.ocrConfig?.rootScreenshot)
            assertEquals(false, settings?.ocrConfig?.useRootScreenshot)
            assertEquals(6, settings?.appGridColumns)
        } finally {
            file.delete()
        }
    }

    @Test fun `opt-in survives a local restart but never enters portable settings or Android auto backup`() = runBlocking {
        if (!BuildConfig.HAS_EMBEDDED_PADDLE_OCR) return@runBlocking
        val settings = UserSettings(ocrConfig = local, appGridColumns = 6)
        app.settingsStore.replaceSettings(settings)
        suspend fun reload() = withTimeout(5_000) { SettingsStore(app).settingsFlow.first() }
        assertTrue(reload().ocrConfig.useRootScreenshot)
        val portable = Json.encodeToString(UserSettings.serializer(), settings)
        assertFalse(portable.contains("rootScreenshot"))
        // Restore just the regular settings file on a device without this install's opt-in.
        val restored = object : android.content.ContextWrapper(app) {
            override fun getNoBackupFilesDir() = File(app.cacheDir, "new-install").apply { mkdirs() }
        }
        val fresh = withTimeout(5_000) { SettingsStore(restored).settingsFlow.first() }
        assertEquals(6, fresh.appGridColumns)
        assertFalse(fresh.ocrConfig.rootScreenshot)
        app.settingsStore.updateOcrConfig { it.copy(rootScreenshot = false) }
        assertFalse(reload().ocrConfig.rootScreenshot)
    }

    @Test fun `external entry waits for a tap then displays just one local frame`() {
        if (!BuildConfig.HAS_EMBEDDED_PADDLE_OCR) return
        optIn()
        val bytes = ByteArrayOutputStream().apply {
            write('R'.code)
            Bitmap.createBitmap(24, 48, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, this)
        }.toByteArray()
        val pipe = Pipe(bytes)
        withSearchActivity(ScreenOcrActivity::class.java) {
            val screen = this as ScreenOcrActivity
            screen.rootCapture = RootOcrCapture { pipe }
            awaitSearchItem(getString(R.string.window_ocr_root_hint))
            assertNull(shadowOf(this).nextStartedActivityForResult)
            val click = awaitSearchItem(getString(R.string.window_ocr_capture)).config[SemanticsActions.OnClick].action!!
            click()
            click()
            awaitSearchItem(getString(R.string.window_ocr_frame))
            assertEquals("capture\n", pipe.request.toString())
            assertNull(shadowOf(this).nextStartedActivityForResult)
            awaitSearchItem("列表视图")
            runBlocking { app.settingsStore.updateOcrConfig { it.copy(engine = OcrEngineOption.BAIDU_GENERAL) } }
            shadowOf(Looper.getMainLooper()).idleFor(500, TimeUnit.MILLISECONDS)
            // A captured frame stays offline even if the configured engine changes elsewhere.
            val engineLabels = OcrEngineOption.entries.map { it.shortLabel }
            awaitSearchItem("列表视图")
            fun checkOffline(node: SemanticsNode) {
                val text = node.config.getOrNull(SemanticsProperties.Text).orEmpty()
                assertFalse(text.any { it.text in engineLabels })
                node.children.forEach(::checkOffline)
            }
            checkOffline(awaitSearchNode("OCR window") { true })
        }
    }

    @Test fun `an online engine still requests consent even when the root preference was saved`() {
        val engine = OcrEngineOption.BAIDU_GENERAL
        runBlocking {
            app.settingsStore.replaceSettings(
                UserSettings(ocrConfig = local.copy(engine = engine, captureMode = OcrCaptureMode.MEDIA_PROJECTION)),
            )
        }
        val controller = Robolectric.buildActivity(ScreenOcrActivity::class.java, ActionRouter.buildScreenOcrIntent(app, engine))
        controller.get().rootCapture = RootOcrCapture { throw AssertionError("online root request") }
        controller.create().start()
        try {
            assertEquals("test.system.CAPTURE_SCREEN", shadowOf(controller.get()).nextStartedActivityForResult.intent.action)
        } finally {
            controller.stop().destroy()
        }
    }

    @Test fun `private entry handles root denial without requesting projection or a second capture`() {
        if (!BuildConfig.HAS_EMBEDDED_PADDLE_OCR) return
        optIn()
        val intent = ActionRouter.buildScreenOcrIntent(app, local.engine)
        val controller = Robolectric.buildActivity(ScreenOcrActivity::class.java, intent)
        val screen = controller.get()
        val denied = Pipe(status = 1)
        var attempts = 0
        screen.rootCapture = RootOcrCapture { attempts++; denied }
        controller.create()
        screen.bindTestWindowClock()
        controller.start().resume().visible().windowFocusChanged(true)
        try {
            screen.awaitSearchItem(screen.getString(R.string.window_ocr_root_failed))
            assertEquals(1, attempts)
            assertEquals(0, denied.request.size())
            assertNull(shadowOf(screen).nextStartedActivityForResult)
            assertTrue(shadowOf(app).boundServiceConnections.isEmpty())
        } finally {
            controller.pause().stop().destroy()
        }
    }

    @Test fun `lock screen never launches a root process`() {
        if (!BuildConfig.HAS_EMBEDDED_PADDLE_OCR) return
        optIn()
        val keyguard = shadowOf(app.getSystemService(KeyguardManager::class.java))
        keyguard.setKeyguardLocked(true)
        val intent = ActionRouter.buildScreenOcrIntent(app, local.engine)
        val controller = Robolectric.buildActivity(ScreenOcrActivity::class.java, intent)
        val screen = controller.get()
        screen.rootCapture = RootOcrCapture { throw AssertionError("unexpected root prompt") }
        try {
            controller.create()
            screen.bindTestWindowClock()
            controller.start().resume().visible().windowFocusChanged(true)
            screen.awaitSearchItem(screen.getString(R.string.window_ocr_root_failed))
            assertNull(shadowOf(screen).nextStartedActivityForResult)
        } finally {
            keyguard.setKeyguardLocked(false)
            controller.pause().stop().destroy()
        }
    }

    @Test fun `closing while waiting for root stops the process without authorizing capture`() {
        val pipe = Pipe(byteArrayOf('R'.code.toByte()), pending = true)
        val waiting = CompletableDeferred<Unit>()
        withSearchActivity(ScreenOcrActivity::class.java) {
            val job = lifecycleScope.launch {
                RootOcrCapture { pipe }.capture { waiting.complete(Unit); kotlinx.coroutines.awaitCancellation() }
            }
            val main = shadowOf(Looper.getMainLooper())
            for (i in 1..200) {
                main.idle()
                if (waiting.isCompleted) break
                Thread.sleep(5)
            }
            assertTrue(waiting.isCompleted)
            job.cancel()
            assertTrue(pipe.stopped.await(2, TimeUnit.SECONDS))
            assertEquals(0, pipe.request.size())
        }
    }

    @Test fun `timeout kills an unresponsive process with no capture request`() = runBlocking {
        val pipe = Pipe(pending = true)
        val result = withTimeout(2_000) { RootOcrCapture(30) { pipe }.capture { error("no ready signal") } }
        assertNull(result)
        assertFalse(pipe.isAlive)
        assertEquals(0, pipe.request.size())
    }

    @Test fun `non-PNG output and unready state are rejected cleanly`() {
        val notPng = Pipe("Rnot-a-png-stream".toByteArray(), status = 0)
        val aborted = Pipe(byteArrayOf('R'.code.toByte()), status = 0)
        withSearchActivity(ScreenOcrActivity::class.java) {
            val done = CompletableDeferred<Pair<Bitmap?, Bitmap?>>()
            lifecycleScope.launch {
                val first = RootOcrCapture { notPng }.capture { true }
                val second = RootOcrCapture { aborted }.capture { false }
                done.complete(first to second)
            }
            val main = shadowOf(Looper.getMainLooper())
            for (i in 1..200) {
                main.idle()
                if (done.isCompleted) break
                Thread.sleep(5)
            }
            assertTrue(done.isCompleted)
            val (first, second) = runBlocking { done.await() }
            assertNull(first)
            assertEquals("capture\n", notPng.request.toString())
            assertNull(second)
            assertEquals(0, aborted.request.size())
        }
    }
}
