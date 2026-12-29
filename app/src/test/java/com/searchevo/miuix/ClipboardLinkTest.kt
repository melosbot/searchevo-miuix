package com.searchevo.miuix

import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import androidx.compose.ui.semantics.SemanticsActions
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
@Config(sdk = [34], application = SearchEvoApp::class, qualifiers = "w360dp-h780dp-xhdpi")
@ConscryptMode(ConscryptMode.Mode.OFF)
class ClipboardLinkTest {
    @Test
    fun `tapping the text fills the query but only the link action opens the current URL on both surfaces`() {
        val app = SearchEvoApp.instance
        val options = UserSettings(enableGlassBlur = false, suggestionSource = SuggestionSourceOption.OFF)
        val url = "https://example.org/iRrUh4l423rc?x=1&y=2#part"
        val text = "随机的读音，有些是能够正确，有些就完全不搭边了，$url。"
        for (screen in listOf(MainActivity::class.java, OverlaySearchActivity::class.java)) {
            val overlay = screen == OverlaySearchActivity::class.java
            runBlocking { app.settingsStore.replaceSettings(options.copy(useCustomTabs = overlay)) }
            app.searchRepository.copyToClipboard("test", "https://old.example.org/")
            withSearchActivity(screen) {
                val vm = ViewModelProvider(this)[SearchEvoViewModel::class.java]
                awaitSearchItem(getString(R.string.clipboard_open_link))
                app.searchRepository.copyToClipboard("test", text)
                vm.refreshClipboard()
                val row = awaitSearchItem(text)
                assertTrue(row.config[SemanticsActions.OnClick].action!!.invoke())
                assertEquals(text, vm.queryField.text.toString())
                vm.setQuery("")
                val open = awaitSearchItem(getString(R.string.clipboard_open_link))
                assertTrue(open.boundsInRoot.left > awaitSearchItem(text).boundsInRoot.center.x)
                assertNull(shadowOf(app).peekNextStartedActivity())
                assertTrue(open.config[SemanticsActions.OnClick].action!!.invoke())
                val intent = shadowOf(app).nextStartedActivity
                assertEquals(Intent.ACTION_VIEW, intent.action)
                assertEquals(url, intent.dataString)
                assertEquals(overlay, intent.hasExtra("android.support.customtabs.extra.SESSION"))
                assertEquals(overlay, isFinishing)
            }
        }
    }

    @Test
    fun `an installed app keeps its own action beside the web link and both clear on clipboard changes`() {
        val app = SearchEvoApp.instance
        val pm = shadowOf(app.packageManager)
        val pkg = "tv.danmaku.bili"
        val component = ComponentName(pkg, "$pkg.VideoActivity")
        pm.addOrUpdateActivity(ActivityInfo().apply {
            packageName = pkg
            name = component.className
            applicationInfo = ApplicationInfo().apply { packageName = pkg }
            exported = true
        })
        pm.addIntentFilterForActivity(component, IntentFilter(Intent.ACTION_VIEW).apply {
            addCategory(Intent.CATEGORY_DEFAULT)
            addDataScheme("bilibili")
            addDataAuthority("video", null)
        })
        val url = "https://www.bilibili.com/video/BV1xx411c7mD/"
        app.searchRepository.copyToClipboard("test", "快看 $url")
        withSearchActivity(MainActivity::class.java) {
            val vm = ViewModelProvider(this)[SearchEvoViewModel::class.java]
            val direct = awaitSearchItem("哔哩哔哩")
            val link = awaitSearchItem(getString(R.string.clipboard_open_link))
            assertTrue(link.boundsInRoot.left >= direct.boundsInRoot.right)
            assertTrue(link.config[SemanticsActions.OnClick].action!!.invoke())
            assertEquals(url, shadowOf(app).nextStartedActivity.dataString)
            assertTrue(direct.config[SemanticsActions.OnClick].action!!.invoke())
            assertEquals("bilibili://video/BV1xx411c7mD", shadowOf(app).nextStartedActivity.dataString)
            app.searchRepository.copyToClipboard("test", "普通文字")
            vm.refreshClipboard()
            awaitSearchItem("普通文字")
            awaitSearchItem(getString(R.string.tools_segment_text))
            assertNull(vm.searchState.value.clipboard?.url)
            assertNull(vm.searchState.value.clipboard?.directMatch)
        }
    }
}
