package com.searchevo.miuix

import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.lifecycle.ViewModelProvider
import com.searchevo.miuix.data.SuggestionSourceOption
import com.searchevo.miuix.data.UserSettings
import com.searchevo.miuix.ui.SearchEvoViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = SearchEvoApp::class, qualifiers = "w320dp-h610dp-xhdpi")
@ConscryptMode(ConscryptMode.Mode.OFF)
class AppMenuTest {
    @Test
    fun `both search surfaces open the menu before app details and only the overlay finishes`() {
        val app = SearchEvoApp.instance
        val pkg = "example.bank"
        val pm = shadowOf(app.packageManager)
        val component = ComponentName(pkg, "$pkg.Main")
        pm.addOrUpdateActivity(ActivityInfo().apply {
            packageName = pkg
            name = component.className
            applicationInfo = ApplicationInfo().apply { packageName = pkg }
            nonLocalizedLabel = "中国银行"
        })
        pm.addIntentFilterForActivity(component, IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) })
        runBlocking {
            app.settingsStore.replaceSettings(UserSettings(enableGlassBlur = false, suggestionSource = SuggestionSourceOption.OFF))
        }
        checkMenu(MainActivity::class.java, pkg)
        checkMenu(OverlaySearchActivity::class.java, pkg)
    }

    private fun checkMenu(screen: Class<out ComponentActivity>, pkg: String) {
        val app = SearchEvoApp.instance
        withSearchActivity(screen) {
            ViewModelProvider(this)[SearchEvoViewModel::class.java].setQuery("zgyh")
            val item = awaitSearchItem("中国银行")
            assertTrue(item.config[SemanticsActions.OnLongClick].action!!.invoke())
            val actions = listOf(
                R.string.app_details, R.string.app_open_freeform,
                R.string.app_pin, R.string.app_hide,
                R.string.app_add_wheel, R.string.app_freeze,
            ).map { awaitSearchItem(app.getString(it)) }
            val details = actions.first()
            val rows = actions.chunked(2)
            for ((left, right) in rows) {
                val a = left.boundsInRoot
                val b = right.boundsInRoot
                assertEquals(a.width, b.width, 1f)
                assertEquals(a.top, b.top, 1f)
                assertTrue(a.right <= b.left)
                for (button in listOf(left, right)) {
                    assertNull(button.config.getOrNull(SemanticsProperties.ContentDescription))
                    assertTrue(button.config.contains(SemanticsActions.OnClick))
                }
            }
            rows.zipWithNext { first, second -> assertTrue(first.first().boundsInRoot.bottom <= second.first().boundsInRoot.top) }
            assertNull(shadowOf(app).peekNextStartedActivity())
            assertTrue(details.config[SemanticsActions.OnClick].action!!.invoke())
            val intent = shadowOf(app).nextStartedActivity
            assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, intent.action)
            assertEquals("package:$pkg", intent.dataString)
            assertEquals(screen == OverlaySearchActivity::class.java, isFinishing)
        }
    }
}
