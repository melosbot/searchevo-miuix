package com.searchevo.miuix

import android.os.Bundle
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.AnnotatedString
import com.searchevo.miuix.data.SuggestionSourceOption
import com.searchevo.miuix.data.UserSettings
import com.searchevo.miuix.ui.components.DualFieldCredentialDialog
import com.searchevo.miuix.ui.theme.SearchEvoTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import top.yukonga.miuix.kmp.basic.Scaffold
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = SearchEvoApp::class, qualifiers = "w320dp-h610dp-xhdpi")
@ConscryptMode(ConscryptMode.Mode.OFF)
class EditorFlowTest {
    private fun ComponentActivity.click(id: Int) {
        assertTrue(awaitSearchItem(getString(id)).config[SemanticsActions.OnClick].action!!.invoke())
    }

    private fun ComponentActivity.selectPage(id: Int) {
        val label = getString(id)
        val tab = awaitSearchNode(label) {
            it.config.contains(SemanticsProperties.Selected) &&
                it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains(label) == true
        }
        assertTrue(tab.config[SemanticsActions.OnClick].action!!.invoke())
    }

    @Test
    fun `glass is a single switch that preserves other preferences and stays on settings`() {
        val store = SearchEvoApp.instance.settingsStore
        runBlocking { store.replaceSettings(UserSettings(enableGlassBlur = true, appGridColumns = 6)) }
        withSearchActivity(MainActivity::class.java) {
            selectPage(R.string.nav_settings)
            shadowOf(Looper.getMainLooper()).idleFor(1, TimeUnit.SECONDS)
            fun checkAppearance(enabled: Boolean) {
                val header = awaitSearchNode("glass enabled: $enabled") {
                    store.currentSnapshot()?.enableGlassBlur == enabled &&
                        it.config.getOrNull(SemanticsProperties.Text)?.any { line -> line.text == getString(R.string.page_glass) } == true
                }
                val next = awaitSearchItem(getString(R.string.page_edge_service))
                assertTrue(next.boundsInRoot.top - header.boundsInRoot.bottom < 60 * resources.displayMetrics.density)
            }
            checkAppearance(true)
            click(R.string.page_glass)
            checkAppearance(false)
            click(R.string.page_glass)
            checkAppearance(true)
            assertEquals(6, store.currentSnapshot()?.appGridColumns)
            onBackPressedDispatcher.onBackPressed()
            awaitSearchItem(getString(R.string.title_home))
        }
    }

    @Test
    fun `draft survives recreation but cancel and immediate back cannot save or leave shortcuts`() {
        val store = SearchEvoApp.instance.settingsStore
        runBlocking { store.replaceSettings(UserSettings(enableGlassBlur = false, suggestionSource = SuggestionSourceOption.OFF)) }
        val original = checkNotNull(store.currentSnapshot()).engines
        val controller = Robolectric.buildActivity(MainActivity::class.java).create(Bundle()).start().resume().visible().windowFocusChanged(true)
        val draft = "未保存的搜索引擎"
        try {
            with(controller.get()) {
                selectPage(R.string.nav_shortcuts)
                click(R.string.page_add_engine)
                click(R.string.editor_save)
                awaitSearchItem(getString(R.string.editor_engine_name_required))
                val name = awaitSearchNode("empty name") {
                    it.config.contains(SemanticsActions.SetText) && it.config.getOrNull(SemanticsProperties.EditableText)?.text == ""
                }
                assertTrue(name.config[SemanticsActions.SetText].action!!.invoke(AnnotatedString(draft)))
            }
            controller.recreate().windowFocusChanged(true)
            with(controller.get()) {
                awaitSearchNode("restored draft") { it.config.getOrNull(SemanticsProperties.EditableText)?.text == draft }
                // Start from a fully open sheet: an interrupted entrance can finish its exit in a single frame.
                shadowOf(Looper.getMainLooper()).idleFor(1, TimeUnit.SECONDS)
                awaitSearchItem(getString(R.string.editor_engine_add))
                val staleSubmit = awaitSearchItem(getString(R.string.editor_save)).config[SemanticsActions.OnClick].action!!
                click(R.string.editor_cancel)
                staleSubmit()
                check(onBackPressedDispatcher.hasEnabledCallbacks())
                onBackPressedDispatcher.onBackPressed()
                val selected = awaitSearchNode("restored navigation") {
                    it.config.getOrNull(SemanticsProperties.Selected) == true && it.config.contains(SemanticsProperties.ContentDescription)
                }
                assertEquals(listOf(getString(R.string.nav_shortcuts)), selected.config[SemanticsProperties.ContentDescription])
                awaitSearchItem(getString(R.string.page_add_engine))
                assertFalse(isFinishing)
                assertEquals(original, checkNotNull(store.currentSnapshot()).engines)
                click(R.string.page_add_engine)
                click(R.string.editor_save)
                awaitSearchItem(getString(R.string.editor_engine_name_required))
            }
        } finally {
            controller.pause().stop().destroy()
            shadowOf(Looper.getMainLooper()).idle()
        }
    }

    @Test
    fun `OCR credentials use secure fields and cannot save an incomplete pair`() {
        withSearchActivity(ComponentActivity::class.java) {
            var saves = 0
            setContent {
                SearchEvoTheme {
                    Scaffold { _ ->
                        DualFieldCredentialDialog(
                            show = true, backdrop = null, title = "OCR", summary = "填写两项",
                            firstLabel = "Key", secondLabel = "Secret", firstValue = "sample", secondValue = "",
                            onDismiss = {}, onDismissFinished = {}, onSave = { _, _ -> saves++ },
                        )
                    }
                }
            }
            fun field(label: String) = awaitSearchNode(label) {
                it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains(label) == true
            }
            val first = field("Key")
            assertTrue(first.config.contains(SemanticsProperties.Password))
            assertFalse(first.config.contains(SemanticsActions.CopyText))
            click(R.string.editor_save)
            awaitSearchItem(getString(R.string.editor_credentials_incomplete))
            assertEquals(0, saves)
            val second = field("Secret")
            assertTrue(second.config.contains(SemanticsProperties.Password))
            assertTrue(second.config[SemanticsActions.SetText].action!!.invoke(AnnotatedString("example")))
            click(R.string.editor_save)
            assertEquals(1, saves)
        }
    }
}
