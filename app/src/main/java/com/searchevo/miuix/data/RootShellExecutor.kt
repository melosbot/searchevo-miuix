package com.searchevo.miuix.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

enum class RootShellStatus {
    SUCCESS,
    ROOT_UNAVAILABLE,
    FAILED,
    TIMEOUT,
}

data class RootShellResult(
    val status: RootShellStatus,
    val exitCode: Int = -1,
)

interface RootShellExecutor {
    suspend fun execute(
        command: String,
        timeoutMs: Long = DEFAULT_TIMEOUT_MS,
    ): RootShellResult

    companion object {
        const val DEFAULT_TIMEOUT_MS = 10_000L
    }
}

internal class DefaultRootShellExecutor : RootShellExecutor {

    override suspend fun execute(command: String, timeoutMs: Long): RootShellResult {
        val trimmed = command.trim()
        if (trimmed.isEmpty()) return RootShellResult(RootShellStatus.FAILED)

        val primary = runSuCommand(trimmed, timeoutMs)
        return when (primary.status) {
            RootShellStatus.SUCCESS,
            RootShellStatus.ROOT_UNAVAILABLE,
            RootShellStatus.TIMEOUT,
            -> RootShellResult(primary.status, primary.exitCode)
            RootShellStatus.FAILED -> {
                // Magisk / KernelSU / APatch return a non-zero exit code when root is denied
                // rather than failing to spawn `su`. Probe `su -c id` to distinguish denial
                // from an error inside the user's command.
                if (isRootAvailable()) {
                    RootShellResult(RootShellStatus.FAILED, primary.exitCode)
                } else {
                    RootShellResult(RootShellStatus.ROOT_UNAVAILABLE, primary.exitCode)
                }
            }
        }
    }

    private suspend fun isRootAvailable(): Boolean {
        val probe = runSuCommand("id", PROBE_TIMEOUT_MS, captureOutput = true)
        return probe.status == RootShellStatus.SUCCESS && probe.output.contains("uid=0")
    }

    private data class ProcessOutcome(
        val status: RootShellStatus,
        val exitCode: Int = -1,
        val output: String = "",
    )

    private suspend fun runSuCommand(
        command: String,
        timeoutMs: Long,
        captureOutput: Boolean = false,
    ): ProcessOutcome = runInterruptible(Dispatchers.IO) {
        var process: Process? = null
        var drainThread: Thread? = null
        val captured = StringBuilder()
        try {
            process = ProcessBuilder("su", "-c", command)
                .redirectErrorStream(true)
                .start()
            val input = process.inputStream
            drainThread = thread(isDaemon = true, name = "root-shell-drain") {
                val buf = ByteArray(4096)
                var remainingCapture = if (captureOutput) MAX_CAPTURE_BYTES else 0
                try {
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        if (remainingCapture > 0) {
                            val take = minOf(n, remainingCapture)
                            captured.append(String(buf, 0, take, Charsets.UTF_8))
                            remainingCapture -= take
                        }
                    }
                } catch (_: Throwable) {
                    // Stream closed on process termination/cancellation.
                }
            }

            val finished = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
            if (!finished) {
                process.destroyForcibly()
                return@runInterruptible ProcessOutcome(RootShellStatus.TIMEOUT)
            }
            drainThread.join(250L)
            val exitCode = process.exitValue()
            if (exitCode == 0) {
                ProcessOutcome(RootShellStatus.SUCCESS, exitCode, captured.toString())
            } else {
                ProcessOutcome(RootShellStatus.FAILED, exitCode, captured.toString())
            }
        } catch (_: IOException) {
            ProcessOutcome(RootShellStatus.ROOT_UNAVAILABLE)
        } finally {
            process?.let { proc ->
                runCatching { proc.inputStream.close() }
                runCatching { proc.outputStream.close() }
                runCatching { proc.errorStream.close() }
                if (proc.isAlive) {
                    proc.destroyForcibly()
                }
            }
        }
    }

    companion object {
        private const val PROBE_TIMEOUT_MS = 2_500L
        private const val MAX_CAPTURE_BYTES = 4_096
    }
}
