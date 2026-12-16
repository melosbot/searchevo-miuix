package com.searchevo.miuix.data

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.browser.customtabs.CustomTabsIntent
import com.searchevo.miuix.service.ShellToastReceiver
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import org.robolectric.shadows.ShadowToast
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
@ConscryptMode(ConscryptMode.Mode.OFF)
class ShellShortcutTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private fun repositoryWith(executor: RootShellExecutor): SearchRepository {
        val context = RuntimeEnvironment.getApplication()
        return SearchRepository(context, SettingsStore(context), executor)
    }

    @Test
    fun `shell shortcut returns Launched on zero exit`() = runBlocking {
        var executedCommand: String? = null
        val repo = repositoryWith(object : RootShellExecutor {
            override suspend fun execute(command: String, timeoutMs: Long): RootShellResult {
                executedCommand = command
                return RootShellResult(RootShellStatus.SUCCESS, exitCode = 0)
            }
        })
        val shortcut = AppShortcutItem(
            id = "sh_1",
            name = "关 Wi-Fi",
            category = "Shell",
            type = ShortcutType.SHELL,
            shellCommand = "  svc wifi disable  ",
        )
        val result = repo.launchShortcut(shortcut)
        assertTrue(result is ShortcutLaunchResult.Launched)
        assertEquals("svc wifi disable", executedCommand)
    }

    @Test
    fun `shell shortcut distinguishes root unavailable, failure, timeout, and blank command`() = runBlocking {
        val sample = AppShortcutItem(
            id = "sh_2",
            name = "测试命令",
            type = ShortcutType.SHELL,
            shellCommand = "echo hi",
        )

        val rootDeniedRepo = repositoryWith(object : RootShellExecutor {
            override suspend fun execute(command: String, timeoutMs: Long) =
                RootShellResult(RootShellStatus.ROOT_UNAVAILABLE, exitCode = 13)
        })
        assertEquals(
            ShortcutLaunchResult.Failed(ShortcutLaunchFailure.ROOT_UNAVAILABLE),
            rootDeniedRepo.launchShortcut(sample),
        )

        val cmdFailedRepo = repositoryWith(object : RootShellExecutor {
            override suspend fun execute(command: String, timeoutMs: Long) =
                RootShellResult(RootShellStatus.FAILED, exitCode = 1)
        })
        assertEquals(
            ShortcutLaunchResult.Failed(ShortcutLaunchFailure.SHELL_FAILED),
            cmdFailedRepo.launchShortcut(sample),
        )

        val timeoutRepo = repositoryWith(object : RootShellExecutor {
            override suspend fun execute(command: String, timeoutMs: Long) =
                RootShellResult(RootShellStatus.TIMEOUT)
        })
        assertEquals(
            ShortcutLaunchResult.Failed(ShortcutLaunchFailure.SHELL_TIMEOUT),
            timeoutRepo.launchShortcut(sample),
        )

        assertEquals(
            ShortcutLaunchResult.Failed(ShortcutLaunchFailure.INVALID_URI),
            cmdFailedRepo.launchShortcut(sample.copy(shellCommand = "   ")),
        )
    }

    @Test
    fun `legacy command URI shortcuts remain blocked and never run shell`() = runBlocking {
        var called = false
        val repo = repositoryWith(object : RootShellExecutor {
            override suspend fun execute(command: String, timeoutMs: Long): RootShellResult {
                called = true
                return RootShellResult(RootShellStatus.SUCCESS, 0)
            }
        })
        val legacy = AppShortcutItem(
            id = "legacy_cmd",
            name = "旧命令",
            uri = "shell svc wifi disable",
        )
        assertEquals(
            ShortcutLaunchResult.Failed(ShortcutLaunchFailure.UNSUPPORTED_COMMAND),
            repo.launchShortcut(legacy),
        )
        assertFalse(called)
    }

    @Test
    fun `old JSON without type or shellCommand deserializes as URI shortcut and toWheelSlot preserves shell`() {
        val oldJson = """{"id":"sc1","name":"扫一扫","category":"支付宝","packageName":"com.eg.android.AlipayGphone","uri":"alipayqr://scan"}"""
        val decoded = json.decodeFromString(AppShortcutItem.serializer(), oldJson)
        assertEquals(ShortcutType.URI, decoded.type)
        assertEquals("", decoded.shellCommand)
        assertFalse(decoded.isShellShortcut)

        val shellItem = AppShortcutItem(
            id = "sh_wheel",
            name = "清理缓存",
            category = "Shell",
            type = ShortcutType.SHELL,
            shellCommand = "pm trim-caches 1G",
        )
        val wheelSlot = shellItem.toWheelSlot()
        assertTrue(wheelSlot.isShellShortcut)
        assertEquals(ShortcutType.SHELL, wheelSlot.shortcutType)
        assertEquals("pm trim-caches 1G", wheelSlot.shellCommand)
        assertEquals("", wheelSlot.uri)
    }

    @Test
    fun `native backup round-trip preserves shell shortcuts and wheel shell slots while filtering legacy command URIs`() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val shellSc = AppShortcutItem(
            id = "sh_bak",
            name = "重启系统UI",
            category = "Shell",
            type = ShortcutType.SHELL,
            shellCommand = "pkill com.android.systemui",
        )
        val blockedUriSc = AppShortcutItem(
            id = "blocked_uri",
            name = "旧命令URI",
            uri = "shell id",
        )
        val shellWheel = shellSc.toWheelSlot().copy(id = "wheel_sh_1")
        val blockedWheel = WheelSlotItem(
            id = "wheel_blocked",
            label = "旧命令槽位",
            type = WheelSlotType.SHORTCUT,
            uri = "shell reboot",
        )
        val original = UserSettings(
            shortcuts = listOf(shellSc, blockedUriSc),
            wheelSlots = listOf(shellWheel, blockedWheel),
        )

        val backupFile = File.createTempFile("shell_backup_", ".evoBak", context.cacheDir)
        try {
            val uri = Uri.fromFile(backupFile)
            val exportResult = BackupManager.exportBackupToUri(context, uri, original)
            assertTrue(exportResult.isSuccess)

            val (summary, restored) = BackupManager.importBackupFromUri(context, uri, UserSettings())
            assertTrue(summary.success)
            assertNotNull(restored)
            val settings = restored!!
            assertEquals(1, settings.shortcuts.size)
            assertEquals("sh_bak", settings.shortcuts.single().id)
            assertEquals(ShortcutType.SHELL, settings.shortcuts.single().type)
            assertEquals("pkill com.android.systemui", settings.shortcuts.single().shellCommand)

            assertEquals(1, settings.wheelSlots.size)
            assertEquals("wheel_sh_1", settings.wheelSlots.single().id)
            assertTrue(settings.wheelSlots.single().isShellShortcut)
            assertEquals("pkill com.android.systemui", settings.wheelSlots.single().shellCommand)
        } finally {
            backupFile.delete()
        }
    }

    @Test
    fun `ShellToastDirective parses short, long, suppress, truncation, and ignores normal output`() {
        assertEquals("Wi-Fi 已关闭" to false, ShellToastDirective.parseLine("EVO_TOAST:Wi-Fi 已关闭"))
        assertEquals("  长提示内容  ".trim() to true, ShellToastDirective.parseLine("  EVO_TOAST_LONG:  长提示内容  "))
        assertEquals("" to false, ShellToastDirective.parseLine("EVO_TOAST:"))
        assertEquals("" to false, ShellToastDirective.parseLine("EVO_TOAST:   "))
        assertNull(ShellToastDirective.parseLine("normal stdout line"))
        assertNull(ShellToastDirective.parseLine("prefix EVO_TOAST:not at start"))

        val oversized = "A".repeat(250)
        val parsedOversized = ShellToastDirective.parseLine("EVO_TOAST:$oversized")
        assertNotNull(parsedOversized)
        assertEquals(ShellToastDirective.MAX_TOAST_CHARS, parsedOversized!!.first.length)
        assertFalse(parsedOversized.second)

        val wrapped = ShellToastDirective.wrapCommand("svc wifi disable && evo_toast \"完成\"")
        assertTrue(wrapped.startsWith("evo_toast() {"))
        assertTrue(wrapped.contains("evo_customtab() {"))
        assertTrue(wrapped.endsWith("svc wifi disable && evo_toast \"完成\""))
    }

    @Test
    fun `ShellCustomTabDirective parses http, https, localhost, bare domains, and rejects unsafe schemes`() {
        assertEquals(
            "http://127.0.0.1:9090/ui",
            ShellCustomTabDirective.parseLine("EVO_CUSTOMTAB:http://127.0.0.1:9090/ui"),
        )
        assertEquals(
            "https://example.com/a?b=1",
            ShellCustomTabDirective.parseLine("  EVO_CUSTOM_TAB: https://example.com/a?b=1  "),
        )
        assertEquals(
            "http://localhost:8080/panel",
            ShellCustomTabDirective.parseLine("EVO_CUSTOMTAB:localhost:8080/panel"),
        )
        assertEquals(
            "https://github.com/google",
            ShellCustomTabDirective.parseLine("EVO_CUSTOMTAB:github.com/google"),
        )
        assertNull(ShellCustomTabDirective.parseLine("EVO_CUSTOMTAB:"))
        assertNull(ShellCustomTabDirective.parseLine("EVO_CUSTOMTAB:javascript:alert(1)"))
        assertNull(ShellCustomTabDirective.parseLine("EVO_CUSTOMTAB:file:///etc/hosts"))
        assertNull(ShellCustomTabDirective.parseLine("EVO_CUSTOMTAB:https://example.com/has space"))
        assertNull(ShellCustomTabDirective.parseLine("normal stdout line"))
    }

    @Test
    fun `launchShortcut opens Custom Tab when EVO_CUSTOMTAB emitted and suppresses generic toast unless overridden`() = runBlocking {
        val app = RuntimeEnvironment.getApplication()
        val shadowApp = Shadows.shadowOf(app)
        while (shadowApp.nextStartedActivity != null) { /* drain */ }

        val silentTabRepo = repositoryWith(object : RootShellExecutor {
            override suspend fun execute(command: String, timeoutMs: Long) = RootShellResult(
                status = RootShellStatus.SUCCESS,
                exitCode = 0,
                customTabUrl = "http://127.0.0.1:9090/ui",
            )
        })
        val sample = AppShortcutItem(
            id = "sh_ct",
            name = "打开面板",
            type = ShortcutType.SHELL,
            shellCommand = "evo_customtab http://127.0.0.1:9090/ui",
        )
        val res1 = silentTabRepo.launchShortcut(sample)
        assertEquals(ShortcutLaunchResult.Launched(toastMessage = "", toastLong = false), res1)
        val started1 = shadowApp.nextStartedActivity
        assertNotNull(started1)
        assertEquals(Intent.ACTION_VIEW, started1.action)
        assertEquals("http://127.0.0.1:9090/ui", started1.dataString)
        assertTrue(started1.hasExtra(CustomTabsIntent.EXTRA_SESSION))
        assertTrue((started1.flags and Intent.FLAG_ACTIVITY_NEW_TASK) != 0)

        val tabAndToastRepo = repositoryWith(object : RootShellExecutor {
            override suspend fun execute(command: String, timeoutMs: Long) = RootShellResult(
                status = RootShellStatus.SUCCESS,
                exitCode = 0,
                toastMessage = "面板已就绪",
                toastLong = true,
                customTabUrl = "https://example.com",
            )
        })
        val res2 = tabAndToastRepo.launchShortcut(sample)
        assertEquals(ShortcutLaunchResult.Launched(toastMessage = "面板已就绪", toastLong = true), res2)
        val started2 = shadowApp.nextStartedActivity
        assertNotNull(started2)
        assertEquals("https://example.com", started2.dataString)
        assertTrue(started2.hasExtra(CustomTabsIntent.EXTRA_SESSION))
    }

    @Test
    fun `ShellToastReceiver opens Custom Tab via ACTION_OPEN_CUSTOM_TAB extras and data URI`() {
        val app = RuntimeEnvironment.getApplication()
        val shadowApp = Shadows.shadowOf(app)
        while (shadowApp.nextStartedActivity != null) { /* drain */ }
        val receiver = ShellToastReceiver()

        // Unsafe / blank URLs are ignored
        receiver.onReceive(
            app,
            Intent(ShellToastReceiver.ACTION_OPEN_CUSTOM_TAB)
                .putExtra(ShellToastReceiver.EXTRA_URL, "javascript:alert(1)"),
        )
        assertNull(shadowApp.nextStartedActivity)

        // url extra
        receiver.onReceive(
            app,
            Intent(ShellToastReceiver.ACTION_OPEN_CUSTOM_TAB)
                .putExtra(ShellToastReceiver.EXTRA_URL, "http://127.0.0.1:8080"),
        )
        val intent1 = shadowApp.nextStartedActivity
        assertNotNull(intent1)
        assertEquals(Intent.ACTION_VIEW, intent1.action)
        assertEquals("http://127.0.0.1:8080", intent1.dataString)
        assertTrue(intent1.hasExtra(CustomTabsIntent.EXTRA_SESSION))

        // data URI + explicit browser package
        receiver.onReceive(
            app,
            Intent(ShellToastReceiver.ACTION_OPEN_CUSTOM_TAB, Uri.parse("https://miuix.dev"))
                .putExtra(ShellToastReceiver.EXTRA_PKG, "com.android.chrome"),
        )
        val intent2 = shadowApp.nextStartedActivity
        assertNotNull(intent2)
        assertEquals("https://miuix.dev", intent2.dataString)
        assertEquals("com.android.chrome", intent2.`package`)
        assertTrue(intent2.hasExtra(CustomTabsIntent.EXTRA_SESSION))
    }

    @Test
    fun `launchShortcut forwards custom toast message and duration on success and failure`() = runBlocking {
        val sample = AppShortcutItem(
            id = "sh_toast",
            name = "切节点",
            type = ShortcutType.SHELL,
            shellCommand = "evo_toast -l \"已切换节点\"",
        )

        val successRepo = repositoryWith(object : RootShellExecutor {
            override suspend fun execute(command: String, timeoutMs: Long) = RootShellResult(
                status = RootShellStatus.SUCCESS,
                exitCode = 0,
                toastMessage = "已切换节点",
                toastLong = true,
            )
        })
        assertEquals(
            ShortcutLaunchResult.Launched(toastMessage = "已切换节点", toastLong = true),
            successRepo.launchShortcut(sample),
        )

        val silentRepo = repositoryWith(object : RootShellExecutor {
            override suspend fun execute(command: String, timeoutMs: Long) = RootShellResult(
                status = RootShellStatus.SUCCESS,
                exitCode = 0,
                toastMessage = "",
                toastLong = false,
            )
        })
        assertEquals(
            ShortcutLaunchResult.Launched(toastMessage = "", toastLong = false),
            silentRepo.launchShortcut(sample),
        )

        val failRepo = repositoryWith(object : RootShellExecutor {
            override suspend fun execute(command: String, timeoutMs: Long) = RootShellResult(
                status = RootShellStatus.FAILED,
                exitCode = 2,
                toastMessage = "端口未就绪",
                toastLong = false,
            )
        })
        assertEquals(
            ShortcutLaunchResult.Failed(
                reason = ShortcutLaunchFailure.SHELL_FAILED,
                toastMessage = "端口未就绪",
                toastLong = false,
            ),
            failRepo.launchShortcut(sample),
        )
    }

    @Test
    fun `ShellToastReceiver shows custom toast and ignores blank or foreign intents`() {
        val context = RuntimeEnvironment.getApplication()
        val receiver = ShellToastReceiver()
        ShadowToast.reset()

        receiver.onReceive(
            context,
            Intent("com.example.OTHER").putExtra(ShellToastReceiver.EXTRA_MSG, "ignored"),
        )
        assertEquals(0, ShadowToast.shownToastCount())

        receiver.onReceive(
            context,
            Intent(ShellToastReceiver.ACTION_TOAST).putExtra(ShellToastReceiver.EXTRA_MSG, "   "),
        )
        assertEquals(0, ShadowToast.shownToastCount())

        receiver.onReceive(
            context,
            Intent(ShellToastReceiver.ACTION_TOAST).putExtra(ShellToastReceiver.EXTRA_MSG, "刷新完成"),
        )
        assertEquals(1, ShadowToast.shownToastCount())
        assertEquals("刷新完成", ShadowToast.getTextOfLatestToast())
        assertEquals(Toast.LENGTH_SHORT, ShadowToast.getLatestToast().duration)

        receiver.onReceive(
            context,
            Intent(ShellToastReceiver.ACTION_TOAST)
                .putExtra(ShellToastReceiver.EXTRA_TEXT, "长提示文案")
                .putExtra(ShellToastReceiver.EXTRA_LONG, true),
        )
        assertEquals(2, ShadowToast.shownToastCount())
        assertEquals("长提示文案", ShadowToast.getTextOfLatestToast())
        assertEquals(Toast.LENGTH_LONG, ShadowToast.getLatestToast().duration)
    }

    @Test
    fun `web bookmark shortcut opens in Custom Tabs by default and respects useCustomTabs setting`() = runBlocking {
        val app = RuntimeEnvironment.getApplication()
        val shadowApp = Shadows.shadowOf(app)
        while (shadowApp.nextStartedActivity != null) { /* drain */ }

        val store = SettingsStore(app)
        val repo = SearchRepository(app, store)
        val webShortcut = AppShortcutItem(
            id = "web_1",
            name = "本地面板",
            category = "网页书签",
            uri = "http://127.0.0.1:9090/ui",
        )

        // Default useCustomTabs = true -> launches Chrome Custom Tabs
        assertEquals(ShortcutLaunchResult.Launched(), repo.launchShortcut(webShortcut))
        val customTabIntent = shadowApp.nextStartedActivity
        assertNotNull(customTabIntent)
        assertEquals(Intent.ACTION_VIEW, customTabIntent.action)
        assertEquals("http://127.0.0.1:9090/ui", customTabIntent.dataString)
        assertTrue(customTabIntent.hasExtra(CustomTabsIntent.EXTRA_SESSION))

        // When user disables useCustomTabs -> falls back to plain browser ACTION_VIEW
        store.replaceSettings(UserSettings(useCustomTabs = false))
        assertEquals(ShortcutLaunchResult.Launched(), repo.launchShortcut(webShortcut))
        val plainIntent = shadowApp.nextStartedActivity
        assertNotNull(plainIntent)
        assertEquals(Intent.ACTION_VIEW, plainIntent.action)
        assertEquals("http://127.0.0.1:9090/ui", plainIntent.dataString)
        assertFalse(plainIntent.hasExtra(CustomTabsIntent.EXTRA_SESSION))
    }
}
