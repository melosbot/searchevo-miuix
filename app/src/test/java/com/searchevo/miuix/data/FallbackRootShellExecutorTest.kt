package com.searchevo.miuix.data

import android.os.Bundle
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
@ConscryptMode(ConscryptMode.Mode.OFF)
class FallbackRootShellExecutorTest {

    @Test
    fun `uses Shizuku when su is unavailable and caches negative root result for 20s`() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        var nowMs = 10_000L
        val root = RecordingExecutor(RootShellResult(RootShellStatus.ROOT_UNAVAILABLE))
        val shizuku = RecordingExecutor(RootShellResult(RootShellStatus.SUCCESS, exitCode = 0))
        val executor = FallbackRootShellExecutor(
            context = context,
            root = root,
            shizuku = shizuku,
            clock = { nowMs },
        )

        val first = executor.execute("pm enable --user 0 com.example.app")
        assertEquals(RootShellStatus.SUCCESS, first.status)
        assertEquals(1, root.commands.size)
        assertEquals(1, shizuku.commands.size)

        // Within 20s cache window: bypass root probe and hit Shizuku directly.
        nowMs += 5_000L
        val second = executor.execute("pm disable-user --user 0 com.example.app")
        assertEquals(RootShellStatus.SUCCESS, second.status)
        assertEquals(1, root.commands.size)
        assertEquals(2, shizuku.commands.size)

        // After 20s window expires: re-probes root once.
        nowMs += 16_000L
        root.nextResult = RootShellResult(RootShellStatus.SUCCESS, exitCode = 0)
        val third = executor.execute("id")
        assertEquals(RootShellStatus.SUCCESS, third.status)
        assertEquals(2, root.commands.size)
        assertEquals(2, shizuku.commands.size)
    }

    @Test
    fun `ShizukuShellExecutor reads dedicated directive bundle keys even when output was truncated`() {
        val context = RuntimeEnvironment.getApplication()
        val executor = ShizukuShellExecutor(context)
        val bundle = Bundle().apply {
            putInt(ShizukuShellProtocol.KEY_STATUS, ShizukuShellProtocol.STATUS_SUCCESS)
            putInt(ShizukuShellProtocol.KEY_EXIT_CODE, 0)
            putString(ShizukuShellProtocol.KEY_OUTPUT, "truncated-stdout-without-directives")
            putString(ShizukuShellProtocol.KEY_TOAST_MESSAGE, "操作完成")
            putBoolean(ShizukuShellProtocol.KEY_TOAST_LONG, true)
            putString(ShizukuShellProtocol.KEY_CUSTOM_TAB_URL, "https://example.org/panel")
        }

        val parsed = executor.fromRemoteBundle(bundle)
        assertEquals(RootShellStatus.SUCCESS, parsed.status)
        assertEquals(0, parsed.exitCode)
        assertEquals("操作完成", parsed.toastMessage)
        assertTrue(parsed.toastLong)
        assertEquals("https://example.org/panel", parsed.customTabUrl)
    }

    private class RecordingExecutor(
        var nextResult: RootShellResult,
    ) : RootShellExecutor {
        val commands = mutableListOf<String>()

        override suspend fun execute(command: String, timeoutMs: Long): RootShellResult {
            commands += command
            return nextResult
        }
    }
}
