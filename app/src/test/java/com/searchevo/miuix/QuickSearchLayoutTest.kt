package com.searchevo.miuix

import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.os.Looper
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
import com.searchevo.miuix.ui.SearchEvoViewModel
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = SearchEvoApp::class, qualifiers = "w411dp-h526dp-xhdpi")
@ConscryptMode(ConscryptMode.Mode.OFF)
class QuickSearchLayoutTest {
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
