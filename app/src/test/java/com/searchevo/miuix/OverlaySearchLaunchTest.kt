package com.searchevo.miuix

import android.graphics.Bitmap
import android.graphics.Color
import android.os.Looper
import android.view.WindowManager
import com.searchevo.miuix.data.SuggestionSourceOption
import com.searchevo.miuix.data.UserSettings
import com.searchevo.miuix.service.MainTileService
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import org.robolectric.shadow.api.Shadow
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [34],
    application = SearchEvoApp::class,
    qualifiers = "w411dp-h526dp-xhdpi",
    shadows = [ScreenProjectionTest.Tile::class],
)
@ConscryptMode(ConscryptMode.Mode.OFF)
class OverlaySearchLaunchTest {

    private fun tileLaunchIntent(): android.content.Intent {
        val tile = Robolectric.buildService(MainTileService::class.java).create()
        try {
            tile.get().onClick()
            shadowOf(Looper.getMainLooper()).idle()
            val pending = Shadow.extract<ScreenProjectionTest.Tile>(tile.get()).target
            assertNotNull(pending)
            assertTrue(pending!!.isImmutable)
            return shadowOf(pending).savedIntent
        } finally {
            tile.destroy()
        }
    }

    @Test
    fun `overlay theme draws transparent system bar backgrounds`() {
        runBlocking {
            SearchEvoApp.instance.settingsStore.replaceSettings(
                UserSettings(enableGlassBlur = false, suggestionSource = SuggestionSourceOption.OFF),
            )
        }
        withSearchActivity(OverlaySearchActivity::class.java) {
            awaitSearchItem("扫码")
            @Suppress("DEPRECATION")
            val attrs = obtainStyledAttributes(
                intArrayOf(
                    android.R.attr.windowDrawsSystemBarBackgrounds,
                    android.R.attr.statusBarColor,
                    android.R.attr.navigationBarColor,
                    android.R.attr.windowIsTranslucent,
                ),
            )
            try {
                assertTrue(attrs.getBoolean(0, false))
                assertEquals(Color.TRANSPARENT, attrs.getColor(1, Color.BLACK))
                assertEquals(Color.TRANSPARENT, attrs.getColor(2, Color.BLACK))
                assertTrue(attrs.getBoolean(3, false))
            } finally {
                attrs.recycle()
            }
            @Suppress("DEPRECATION")
            assertEquals(Color.TRANSPARENT, window.statusBarColor)
            assertTrue(
                (window.attributes.flags and WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS) != 0,
            )
        }
    }

    @Test
    fun `quick settings tile waits for shade collapse then captures glass backdrop`() {
        runBlocking {
            SearchEvoApp.instance.settingsStore.replaceSettings(
                UserSettings(enableGlassBlur = true, suggestionSource = SuggestionSourceOption.OFF),
            )
        }
        val intent = tileLaunchIntent()
        assertEquals(OverlaySearchActivity::class.java.name, intent.component?.className)
        assertTrue(intent.getBooleanExtra(OverlaySearchActivity.EXTRA_WAIT_FOR_SHADE_COLLAPSE, false))
        assertFalse(intent.getBooleanExtra(OverlaySearchActivity.EXTRA_BACKDROP_PREATTEMPTED, false))

        val frame = Bitmap.createBitmap(64, 96, Bitmap.Config.ARGB_8888)
        var calls = 0
        val controller = Robolectric.buildActivity(OverlaySearchActivity::class.java, intent)
        val overlay = controller.get()
        overlay.isBackdropCaptureReady = { true }
        overlay.deferredBackdropCapture = {
            calls++
            frame
        }
        controller.create()
        overlay.bindTestWindowClock()
        controller.start().resume().visible()
        try {
            val main = shadowOf(Looper.getMainLooper())
            main.idle()
            // Control Center still owns focus: keep IME hidden and do not capture yet.
            assertEquals(0, calls)
            assertNull(overlay.backdropBitmap)
            assertEquals(
                WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN,
                overlay.window.attributes.softInputMode and WindowManager.LayoutParams.SOFT_INPUT_MASK_STATE,
            )

            controller.windowFocusChanged(true)
            main.idleFor(overlay.shadeSettleDelayMs / 2, TimeUnit.MILLISECONDS)
            assertEquals(0, calls)

            main.idleFor(overlay.shadeSettleDelayMs + 50L, TimeUnit.MILLISECONDS)
            overlay.awaitSearchItem("扫码")
            assertEquals(1, calls)
            assertSame(frame, overlay.backdropBitmap)
            assertEquals(
                WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE,
                overlay.window.attributes.softInputMode and WindowManager.LayoutParams.SOFT_INPUT_MASK_STATE,
            )
        } finally {
            controller.pause().stop().destroy()
            shadowOf(Looper.getMainLooper()).idle()
        }
    }

    @Test
    fun `deferred capture failure still reveals fallback search panel`() {
        runBlocking {
            SearchEvoApp.instance.settingsStore.replaceSettings(
                UserSettings(enableGlassBlur = true, suggestionSource = SuggestionSourceOption.OFF),
            )
        }
        val intent = tileLaunchIntent()
        var calls = 0
        val controller = Robolectric.buildActivity(OverlaySearchActivity::class.java, intent)
        val overlay = controller.get()
        overlay.isBackdropCaptureReady = { true }
        overlay.deferredBackdropCapture = {
            calls++
            null
        }
        controller.create()
        overlay.bindTestWindowClock()
        controller.start().resume().visible().windowFocusChanged(true)
        try {
            shadowOf(Looper.getMainLooper()).idleFor(overlay.shadeSettleDelayMs + 50L, TimeUnit.MILLISECONDS)
            overlay.awaitSearchItem("扫码")
            assertEquals(1, calls)
            assertNull(overlay.backdropBitmap)
            assertFalse(overlay.isFinishing)
        } finally {
            controller.pause().stop().destroy()
            shadowOf(Looper.getMainLooper()).idle()
        }
    }

    @Test
    fun `pre-attempted launch never triggers a second deferred capture`() {
        runBlocking {
            SearchEvoApp.instance.settingsStore.replaceSettings(
                UserSettings(enableGlassBlur = true, suggestionSource = SuggestionSourceOption.OFF),
            )
        }
        val intent = android.content.Intent(SearchEvoApp.instance, OverlaySearchActivity::class.java).apply {
            putExtra(OverlaySearchActivity.EXTRA_BACKDROP_PREATTEMPTED, true)
        }
        val controller = Robolectric.buildActivity(OverlaySearchActivity::class.java, intent)
        val overlay = controller.get()
        overlay.isBackdropCaptureReady = { true }
        overlay.deferredBackdropCapture = { throw AssertionError("unexpected second backdrop capture") }
        controller.create()
        overlay.bindTestWindowClock()
        controller.start().resume().visible().windowFocusChanged(true)
        try {
            overlay.awaitSearchItem("扫码")
            assertNull(overlay.backdropBitmap)
            assertFalse(overlay.isFinishing)
        } finally {
            controller.pause().stop().destroy()
            shadowOf(Looper.getMainLooper()).idle()
        }
    }

    @Test
    fun `closing before shade settles cancels deferred capture`() {
        runBlocking {
            SearchEvoApp.instance.settingsStore.replaceSettings(
                UserSettings(enableGlassBlur = true, suggestionSource = SuggestionSourceOption.OFF),
            )
        }
        val intent = tileLaunchIntent()
        var calls = 0
        val controller = Robolectric.buildActivity(OverlaySearchActivity::class.java, intent)
        val overlay = controller.get()
        overlay.isBackdropCaptureReady = { true }
        overlay.deferredBackdropCapture = {
            calls++
            Bitmap.createBitmap(64, 96, Bitmap.Config.ARGB_8888)
        }
        controller.create()
        overlay.bindTestWindowClock()
        controller.start().resume().visible().windowFocusChanged(true)
        try {
            val main = shadowOf(Looper.getMainLooper())
            main.idle()
            overlay.finish()
            main.idleFor(overlay.shadeSettleDelayMs + 100L, TimeUnit.MILLISECONDS)
            assertEquals(0, calls)
            assertNull(overlay.backdropBitmap)
        } finally {
            controller.pause().stop().destroy()
            shadowOf(Looper.getMainLooper()).idle()
        }
    }
}
