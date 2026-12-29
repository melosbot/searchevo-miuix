package com.searchevo.miuix

import android.os.Bundle
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.AnnotatedString
import com.searchevo.miuix.data.AppShortcutItem
import com.searchevo.miuix.data.OcrCaptureMode
import com.searchevo.miuix.data.ShortcutType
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
    fun `engine and wheel sort icons toggle to done and back on a narrow screen`() {
        runBlocking { SearchEvoApp.instance.settingsStore.replaceSettings(UserSettings(enableGlassBlur = false)) }
        withSearchActivity(MainActivity::class.java) {
            fun toggle(id: Int) {
                val label = getString(id)
                val button = awaitSearchItem(label)
                assertEquals(listOf(label), button.config.getOrNull(SemanticsProperties.ContentDescription))
                assertTrue(button.boundsInRoot.width >= 40 * resources.displayMetrics.density)
                assertTrue(button.config[SemanticsActions.OnClick].action!!.invoke())
            }
            selectPage(R.string.nav_shortcuts)
            click(R.string.page_engine_expand)
            toggle(R.string.sort_items)
            toggle(R.string.finish_sorting)
            click(R.string.page_engine_collapse)
            click(R.string.page_wheel_edit)
            awaitSearchItem(getString(R.string.editor_wheel_title))
            shadowOf(Looper.getMainLooper()).idleFor(1, TimeUnit.SECONDS)
            toggle(R.string.sort_items)
            toggle(R.string.finish_sorting)
            awaitSearchItem(getString(R.string.sort_items))
        }
    }

    @Test
    @Config(qualifiers = "w360dp-h1190dp-xhdpi")
    fun `shortcuts fold by package while pins singletons and matches stay directly accessible`() {
        val app = SearchEvoApp.instance
        val pm = shadowOf(app.packageManager)
        listOf("example.wallet", "example.other").forEach { pkg ->
            pm.installPackage(android.content.pm.PackageInfo().apply {
                packageName = pkg
                applicationInfo = android.content.pm.ApplicationInfo().apply { packageName = pkg }
            })
        }
        app.searchRepository.invalidatePackageCache()
        val store = app.settingsStore
        val shortcuts = listOf(
            AppShortcutItem("pin", "付款码", "钱包", "example.wallet"),
            AppShortcutItem("transit", "乘车码", "钱包", "example.wallet"),
            AppShortcutItem("single", "另一应用的捷径", "钱包", "example.other"),
            AppShortcutItem("gone", "已卸载应用捷径", "旧应用", "example.removed"),
            AppShortcutItem("scan", "扫一扫", "工具", "example.wallet"),
            AppShortcutItem("web1", "个人网站", uri = "https://example.org"),
            AppShortcutItem("web2", "常用网页", uri = "https://example.com"),
            AppShortcutItem("shell1", "本地脚本", type = ShortcutType.SHELL, shellCommand = "echo hi"),
        )
        runBlocking { store.replaceSettings(UserSettings(shortcuts = shortcuts, pinnedShortcutIds = listOf("pin"))) }
        withSearchActivity(MainActivity::class.java) {
            selectPage(R.string.nav_shortcuts)
            fun group(label: String) = awaitSearchNode(label) { node ->
                node.config.getOrNull(SemanticsActions.OnClick)?.label == label &&
                    node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == "钱包" } == true
            }
            fun checkDirect(title: String) {
                awaitSearchItem(getString(R.string.page_more_actions, title))
            }
            fun search(text: String) {
                val input = awaitSearchNode("shortcut input") { it.config.contains(SemanticsActions.SetText) }
                assertTrue(input.config[SemanticsActions.SetText].action!!.invoke(AnnotatedString(text)))
            }
            val collapsed = group("展开捷径")
            assertTrue(collapsed.config[SemanticsProperties.Text].any { it.text == "2 项" })
            listOf("付款码", "另一应用的捷径", "个人网站", "常用网页", "本地脚本").forEach(::checkDirect)
            // Uninstalled app shortcuts stay hidden in UI while preserved in storage.
            assertTrue(store.currentSnapshot()!!.shortcuts.any { it.id == "gone" })
            search("已卸载")
            shadowOf(Looper.getMainLooper()).idleFor(200, TimeUnit.MILLISECONDS)
            assertFalse(
                awaitSearchNode("shortcuts root") { true }.let { root ->
                    fun hasGone(node: androidx.compose.ui.semantics.SemanticsNode): Boolean =
                        node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == "已卸载应用捷径" } ||
                            node.children.any(::hasGone)
                    hasGone(root)
                },
            )
            search("乘车")
            checkDirect("乘车码")
            search("")
            assertTrue(group("展开捷径").config[SemanticsActions.OnClick].action!!.invoke())
            checkDirect("扫一扫")
            checkDirect("乘车码")
            search("常用网页")
            checkDirect("常用网页")
            search("")
            assertTrue(group("收起捷径").config[SemanticsActions.OnClick].action!!.invoke())
            group("展开捷径")
        }
    }

    @Test
    fun `local OCR capture mode switches between accessibility, projection, and root without launching capture`() {
        if (!BuildConfig.HAS_EMBEDDED_PADDLE_OCR) return
        val store = SearchEvoApp.instance.settingsStore
        runBlocking { store.replaceSettings(UserSettings(enableGlassBlur = false)) }
        withSearchActivity(MainActivity::class.java) {
            selectPage(R.string.nav_settings)
            val list = awaitSearchNode("settings list") {
                (it.config.getOrNull(SemanticsProperties.IndexForKey)?.invoke("ocr_card") ?: -1) >= 0
            }
            val index = list.config[SemanticsProperties.IndexForKey]("ocr_card")
            assertTrue(list.config[SemanticsActions.ScrollToIndex].action!!.invoke(index))
            fun checkMode(mode: OcrCaptureMode) {
                awaitSearchNode("OCR capture mode ${mode.label}") { node ->
                    val text = node.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
                    store.currentSnapshot()?.ocrConfig?.effectiveCaptureMode == mode &&
                        getString(R.string.settings_ocr_capture_mode) in text && mode.label in text
                }
            }
            fun choose(mode: OcrCaptureMode) {
                click(R.string.settings_ocr_capture_mode)
                val option = awaitSearchNode("option ${mode.label}") { node ->
                    node.config.contains(SemanticsActions.OnClick) &&
                        node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == mode.label } &&
                        node.config.getOrNull(SemanticsProperties.Text).orEmpty().none { it.text == getString(R.string.settings_ocr_capture_mode) }
                }
                assertTrue(option.config[SemanticsActions.OnClick].action!!.invoke())
                checkMode(mode)
            }
            checkMode(OcrCaptureMode.ACCESSIBILITY)
            choose(OcrCaptureMode.MEDIA_PROJECTION)
            choose(OcrCaptureMode.ROOT)
            choose(OcrCaptureMode.ACCESSIBILITY)
            assertFalse(isFinishing)
            assertTrue(shadowOf(this).nextStartedActivityForResult == null)
        }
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
        fun start(state: Bundle) = Robolectric.buildActivity(MainActivity::class.java).create(state).apply {
            get().bindTestWindowClock()
            start().resume().visible().windowFocusChanged(true)
        }
        val state = Bundle()
        val draft = "未保存的搜索引擎"
        val first = start(Bundle())
        try {
            with(first.get()) {
                selectPage(R.string.nav_shortcuts)
                click(R.string.page_add_engine)
                click(R.string.editor_save)
                awaitSearchItem(getString(R.string.editor_engine_name_required))
                val name = awaitSearchNode("empty name") {
                    it.config.contains(SemanticsActions.SetText) && it.config.getOrNull(SemanticsProperties.EditableText)?.text == ""
                }
                assertTrue(name.config[SemanticsActions.SetText].action!!.invoke(AnnotatedString(draft)))
            }
            first.pause().saveInstanceState(state)
        } finally {
            first.stop().destroy()
        }
        // Restore into a fresh window with its own frame clock and no retained ViewModel.
        val controller = start(state)
        try {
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
