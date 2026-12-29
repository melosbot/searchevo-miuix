package com.searchevo.miuix

import android.app.Instrumentation
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.lifecycle.ViewModelProvider
import com.searchevo.miuix.data.AppShortcutItem
import com.searchevo.miuix.data.BrowserEntry
import com.searchevo.miuix.data.BrowserSource
import com.searchevo.miuix.data.ItemDisplayMode
import com.searchevo.miuix.data.SearchFilterTab
import com.searchevo.miuix.data.SearchSectionType
import com.searchevo.miuix.data.SuggestionSourceOption
import com.searchevo.miuix.data.UserSettings
import com.searchevo.miuix.ui.HyperGlassHelper
import com.searchevo.miuix.ui.SearchEvoViewModel
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import org.robolectric.shadows.ShadowChoreographer
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = SearchEvoApp::class, qualifiers = "w411dp-h526dp-xhdpi")
@ConscryptMode(ConscryptMode.Mode.OFF)
class QuickSearchLayoutTest {
    private fun advanceFrames(count: Int) {
        repeat(count) {
            Snapshot.sendApplyNotifications()
            shadowOf(Looper.getMainLooper()).idleFor(16, TimeUnit.MILLISECONDS)
        }
    }

    private fun withAnimatedOverlay(check: OverlaySearchActivity.() -> Unit) {
        withSearchActivity(OverlaySearchActivity::class.java) {
            awaitSearchItem("扫码")
            advanceFrames(30)
            // Pause after attaching the window, or one idleFor call drains the whole exit.
            ShadowChoreographer.setPaused(true)
            try {
                (this as OverlaySearchActivity).check()
            } finally {
                ShadowChoreographer.setPaused(false)
            }
        }
    }

    @Test
    fun `glass scene survives closing frames but is never reused by the next window`() {
        runBlocking { SearchEvoApp.instance.settingsStore.replaceSettings(UserSettings(enableGlassBlur = true)) }
        val frame = Bitmap.createBitmap(64, 96, Bitmap.Config.ARGB_8888)
        HyperGlassHelper.setPendingOverlayScreenshot(frame)
        lateinit var overlay: OverlaySearchActivity
        withAnimatedOverlay {
            overlay = this
            assertSame(frame, backdropBitmap)
            onBackPressedDispatcher.onBackPressed()
            assertFalse(isFinishing)
            advanceFrames(4)
            assertFalse(isFinishing)
            assertSame(frame, overlay.backdropBitmap)
            onBackPressedDispatcher.onBackPressed()
            assertFalse(isFinishing)
            advanceFrames(24)
            assertTrue(isFinishing)
            assertSame(frame, overlay.backdropBitmap)
        }
        assertNull(overlay.backdropBitmap)
        withSearchActivity(OverlaySearchActivity::class.java) {
            awaitSearchItem("扫码")
            assertNull((this as OverlaySearchActivity).backdropBitmap)
        }
    }

    @Test
    fun `back can reverse into a new request and an outside tap then closes the reopened panel`() {
        val app = SearchEvoApp.instance
        runBlocking { app.settingsStore.replaceSettings(UserSettings(enableGlassBlur = true, suggestionSource = SuggestionSourceOption.OFF)) }
        withAnimatedOverlay {
            val vm = ViewModelProvider(this)[SearchEvoViewModel::class.java]
            vm.setQuery("test")
            awaitSearchItem("清除")
            advanceFrames(30)
            onBackPressedDispatcher.onBackPressed()
            advanceFrames(4)
            assertFalse(isFinishing)
            val newFrame = Bitmap.createBitmap(64, 96, Bitmap.Config.ARGB_8888)
            HyperGlassHelper.setPendingOverlayScreenshot(newFrame)
            Instrumentation().callActivityOnNewIntent(this, Intent(this, OverlaySearchActivity::class.java))
            advanceFrames(30)
            assertFalse(isFinishing)
            assertSame(newFrame, backdropBitmap)
            assertEquals("test", vm.queryField.text.toString())
            awaitSearchItem("清除")
            val down = SystemClock.uptimeMillis()
            for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
                val event = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, 4f, 80f, 0)
                try { dispatchTouchEvent(event) } finally { event.recycle() }
                advanceFrames(1)
            }
            assertFalse(isFinishing)
            advanceFrames(24)
            assertTrue(isFinishing)
        }
    }

    @Test
    fun `left search and right scan stay anchored without a cancel button`() {
        val app = SearchEvoApp.instance
        val options = UserSettings(enableGlassBlur = false, suggestionSource = SuggestionSourceOption.OFF)
        runBlocking { app.settingsStore.replaceSettings(options) }
        val url = "https://example.org/test"
        for (submit in listOf(false, true)) {
            withSearchActivity(OverlaySearchActivity::class.java) {
                val vm = ViewModelProvider(this)[SearchEvoViewModel::class.java]
                fun icon(label: String) = awaitSearchItem(label).also {
                    assertEquals(Role.Button, it.config.getOrNull(SemanticsProperties.Role))
                    assertEquals(listOf(label), it.config.getOrNull(SemanticsProperties.ContentDescription))
                    assertTrue(it.boundsInRoot.width >= 40 * resources.displayMetrics.density)
                    assertTrue(it.boundsInRoot.height >= 40 * resources.displayMetrics.density)
                }
                val initialSearch = icon("搜索")
                val scan = icon("扫码")
                assertTrue(initialSearch.boundsInRoot.right <= scan.boundsInRoot.left)
                vm.setQuery(url)
                val clear = icon("清除")
                val search = icon("搜索")
                assertTrue(search.boundsInRoot.right <= clear.boundsInRoot.left)
                assertTrue(clear.boundsInRoot.right <= scan.boundsInRoot.left)
                if (submit) {
                    assertTrue(search.config[SemanticsActions.OnClick].action!!.invoke())
                    assertEquals(url, shadowOf(app).nextStartedActivity.dataString)
                    assertTrue(isFinishing)
                } else {
                    assertTrue(clear.config[SemanticsActions.OnClick].action!!.invoke())
                    assertTrue(vm.queryField.text.isEmpty())
                    assertTrue(shadowOf(app).peekNextStartedActivity() == null)
                    assertFalse(isFinishing)
                }
            }
        }
    }

    @Test
    fun `icon engines retain button semantics and category pills switch the results`() {
        val settings = UserSettings(engineDisplayMode = ItemDisplayMode.ICON_ONLY)
        runBlocking { SearchEvoApp.instance.settingsStore.replaceSettings(settings) }
        withSearchActivity(MainActivity::class.java) {
            val engine = awaitSearchItem(settings.engines.first().name)
            assertEquals(Role.Button, engine.config.getOrNull(SemanticsProperties.Role))
            assertTrue(engine.boundsInRoot.width >= 40 * resources.displayMetrics.density)
            val appTab = awaitSearchItem(SearchFilterTab.APPS.title)
            assertEquals(Role.Tab, appTab.config.getOrNull(SemanticsProperties.Role))
            assertTrue(appTab.config[SemanticsActions.OnClick].action!!.invoke())
            awaitSearchNode("selected apps") { node ->
                node.config.getOrNull(SemanticsProperties.Selected) == true &&
                    node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == SearchFilterTab.APPS.title } == true
            }
        }
    }

    @Test
    fun `late first section stays fully above the engine bar in a short viewport`() {
        val app = SearchEvoApp.instance
        val pm = shadowOf(app.packageManager)
        val component = ComponentName("example.health", "example.health.Main")
        pm.addOrUpdateActivity(ActivityInfo().apply {
            packageName = component.packageName
            name = component.className
            applicationInfo = ApplicationInfo().apply { packageName = component.packageName }
            nonLocalizedLabel = "小米运动健康"
        })
        pm.addIntentFilterForActivity(component, IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) })
        val history = List(4) { BrowserEntry("$it", "小米账号 $it", "https://example.org/$it", "example.org", BrowserSource.EDGE, false) }
        app.filesDir.resolve("browser_entries_cache.json").writeText(Json.encodeToString(history))
        val settings = UserSettings(
            sectionOrder = listOf(SearchSectionType.SHORTCUTS, SearchSectionType.APPS, SearchSectionType.BROWSER),
            engineDisplayMode = ItemDisplayMode.ICON_ONLY,
            suggestionSource = SuggestionSourceOption.OFF,
        )
        runBlocking { app.settingsStore.replaceSettings(settings) }
        withSearchActivity(OverlaySearchActivity::class.java) {
            val vm = ViewModelProvider(this)[SearchEvoViewModel::class.java]
            vm.setQuery("小米")
            awaitSearchItem("小米运动健康")
            awaitSearchItem("小米账号 2")
            shadowOf(Looper.getMainLooper()).idleFor(1, TimeUnit.SECONDS)
            // Apps publish before slower local results. Reproduce the later insertion deterministically.
            val shortcut = AppShortcutItem("start", "小米运动健康 · 开始运动", packageName = component.packageName)
            runBlocking { app.settingsStore.addOrUpdateShortcut(shortcut) }
            awaitSearchNode("loaded shortcut") { vm.searchState.value.shortcuts.contains(shortcut) }
            shadowOf(Looper.getMainLooper()).idleFor(1, TimeUnit.SECONDS)
            val list = awaitSearchNode("results") { it.config.contains(SemanticsProperties.VerticalScrollAxisRange) }
            val range = list.config[SemanticsProperties.VerticalScrollAxisRange]
            assertTrue(range.maxValue() > 0f)
            assertEquals(0f, range.value(), 0.01f)
            val action = awaitSearchItem(shortcut.name)
            val engine = awaitSearchItem(settings.engines.first().name)
            assertTrue(action.config.contains(SemanticsActions.OnClick))
            assertTrue(engine.config.contains(SemanticsActions.OnClick))
            assertEquals(Role.Button, engine.config.getOrNull(SemanticsProperties.Role))
            assertTrue(engine.boundsInRoot.height >= 40 * resources.displayMetrics.density)
            assertTrue(action.boundsInRoot.bottom + 10 * resources.displayMetrics.density <= engine.boundsInRoot.top)
            assertEquals(action.size.height.toFloat(), action.boundsInRoot.height, 1f)
        }
    }
}
