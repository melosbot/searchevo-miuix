package com.searchevo.miuix.data

import android.net.Uri
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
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
}
