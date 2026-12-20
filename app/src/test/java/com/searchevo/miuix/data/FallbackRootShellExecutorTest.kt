package com.searchevo.miuix.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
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
    fun `uses Shizuku when su is unavailable`() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val shizuku = RecordingExecutor(RootShellResult(RootShellStatus.SUCCESS, exitCode = 0))
        val executor = FallbackRootShellExecutor(
            context = context,
            root = RecordingExecutor(RootShellResult(RootShellStatus.ROOT_UNAVAILABLE)),
            shizuku = shizuku,
        )

        val result = executor.execute("pm enable --user 0 com.example.app")

        assertEquals(RootShellStatus.SUCCESS, result.status)
        assertEquals(1, shizuku.commands.size)
        assertEquals("pm enable --user 0 com.example.app", shizuku.commands.single())
    }

    private class RecordingExecutor(
        private val result: RootShellResult,
    ) : RootShellExecutor {
        val commands = mutableListOf<String>()

        override suspend fun execute(command: String, timeoutMs: Long): RootShellResult {
            commands += command
            return result
        }
    }
}
