package com.searchevo.miuix

import android.content.Intent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.lifecycle.ViewModelProvider
import com.searchevo.miuix.data.SuggestionSourceOption
import com.searchevo.miuix.data.UserSettings
import com.searchevo.miuix.data.singleClipboardPhone
import com.searchevo.miuix.ui.SearchEvoViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
class ClipboardPhoneTest {
    @Test
    fun `offline recognition accepts common phone formats without forwarding surrounding text`() {
        mapOf(
            "13800138000" to "13800138000",
            "联系人：张三，手机 138 0013 8000。" to "13800138000",
            "请联系：+86 139-1234-5678，明天见" to "+8613912345678",
            "电话：００８６ １３８００１３８０００" to "+8613800138000",
            "（010）1234-5678" to "01012345678",
            "服务电话 400-123-4567" to "4001234567",
            "+1 (202) 555-0123" to "+12025550123",
            "https://example.org/13912345678，联系 13800138000" to "13800138000",
        ).forEach { (input, expected) -> assertEquals(input, expected, input.singleClipboardPhone()?.number) }
        assertTrue(checkNotNull("138 0013 8000".singleClipboardPhone()).standalone)
        assertFalse(checkNotNull("联系 13800138000".singleClipboardPhone()).standalone)
    }

    @Test
    fun `short codes tracking numbers links service strings and ambiguous contacts are not phone actions`() {
        listOf(
            "123456", "验证码为 123456，请勿转发", "2026-12-29", "10086", "10000000000",
            "订单号：13800138000", "SF13800138000", "6222138001380001234", "13800138000@example.org",
            "https://example.org/user/13800138000", "https://example.org/?q=+8613800138000",
            "*21*13800138000#", "13800138000，13912345678", "a".repeat(4096) + " 13800138000",
        ).forEach { assertNull(it.take(60), it.singleClipboardPhone()) }
    }

    @Test
    fun `changing to an OTP or switching hints off clears the previous phone`() {
        val app = SearchEvoApp.instance
        val repo = app.searchRepository
        repo.copyToClipboard("test", "13800138000")
        withSearchActivity(MainActivity::class.java) {
            val vm = ViewModelProvider(this)[SearchEvoViewModel::class.java]
            awaitSearchItem("拨号")
            vm.setEnableClipboardHint(false)
            awaitSearchNode("clipboard disabled") { vm.searchState.value.clipboard == null }
            vm.setEnableClipboardHint(true)
            awaitSearchItem("发短信")
            repo.copyToClipboard("test", "123456")
            vm.refreshClipboard()
            awaitSearchItem("123456")
            awaitSearchItem(getString(R.string.tools_segment_text))
            assertNull(vm.searchState.value.clipboard?.phone)
            assertNull(shadowOf(app).peekNextStartedActivity())
        }
    }

    @Test
    fun `a phone beside a web link keeps the link and a missing SMS app leaves quick search open`() {
        val app = SearchEvoApp.instance
        val url = "https://example.org/?id=13912345678"
        app.searchRepository.copyToClipboard("test", "电话：13800138000，详情：$url")
        withSearchActivity(OverlaySearchActivity::class.java) {
            awaitSearchItem("拨号")
            val sms = awaitSearchItem("发短信")
            val link = awaitSearchItem(getString(R.string.clipboard_open_link))
            assertTrue(link.boundsInRoot.left >= sms.boundsInRoot.right)
            shadowOf(app).checkActivities(true)
            try {
                assertTrue(sms.config[SemanticsActions.OnClick].action!!.invoke())
                awaitSearchItem(getString(R.string.sms_unavailable))
                assertFalse(isFinishing)
            } finally {
                shadowOf(app).checkActivities(false)
            }
            assertTrue(link.config[SemanticsActions.OnClick].action!!.invoke())
            assertEquals(url, shadowOf(app).nextStartedActivity.dataString)
            assertTrue(isFinishing)
        }
    }

    @Test
    fun `both surfaces open only the selected composer with the current number and no message body`() {
        val app = SearchEvoApp.instance
        val options = UserSettings(enableGlassBlur = false, suggestionSource = SuggestionSourceOption.OFF)
        runBlocking { app.settingsStore.replaceSettings(options) }
        val shadow = shadowOf(app)
        for (screen in listOf(MainActivity::class.java, OverlaySearchActivity::class.java)) {
            for (sms in listOf(false, true)) {
                app.searchRepository.copyToClipboard("test", "13800138000")
                withSearchActivity(screen) {
                    val vm = ViewModelProvider(this)[SearchEvoViewModel::class.java]
                    awaitSearchItem("拨号")
                    val text = "请联系：+86 139-1234-5678，明天见"
                    app.searchRepository.copyToClipboard("test", text)
                    vm.refreshClipboard()
                    awaitSearchItem("+8613912345678")
                    val row = awaitSearchItem(text)
                    assertTrue(row.config[SemanticsActions.OnClick].action!!.invoke())
                    assertEquals(text, vm.queryField.text.toString())
                    vm.setQuery("")
                    val dial = awaitSearchItem("拨号")
                    val message = awaitSearchItem("发短信")
                    assertTrue(dial.boundsInRoot.right <= message.boundsInRoot.left)
                    for (button in listOf(dial, message)) {
                        assertEquals(Role.Button, button.config.getOrNull(SemanticsProperties.Role))
                        assertTrue(button.boundsInRoot.width >= 40 * resources.displayMetrics.density)
                    }
                    assertNull(shadow.peekNextStartedActivity())
                    assertFalse(isFinishing)
                    val action = if (sms) message else dial
                    assertTrue(action.config[SemanticsActions.OnClick].action!!.invoke())
                    val intent = shadow.nextStartedActivity
                    assertEquals(if (sms) Intent.ACTION_SENDTO else Intent.ACTION_DIAL, intent.action)
                    assertEquals(if (sms) "smsto" else "tel", intent.scheme)
                    assertEquals("+8613912345678", intent.data!!.schemeSpecificPart)
                    assertNull(intent.extras)
                    assertEquals(screen == OverlaySearchActivity::class.java, isFinishing)
                }
            }
        }
    }
}
