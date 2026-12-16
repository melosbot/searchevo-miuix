package com.searchevo.miuix.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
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
    /**
     * Custom toast message emitted by the script via `evo_toast "..."` or `EVO_TOAST:...`.
     * - `null`: no custom directive emitted (fall back to default feedback)
     * - `""` (empty): script explicitly suppressed the default toast
     * - non-blank: display this custom toast message
     */
    val toastMessage: String? = null,
    val toastLong: Boolean = false,
)

internal object ShellToastDirective {
    const val PREFIX_SHORT = "EVO_TOAST:"
    const val PREFIX_LONG = "EVO_TOAST_LONG:"
    const val MAX_TOAST_CHARS = 200

    fun wrapCommand(command: String): String = buildString {
        append(
            "evo_toast() { " +
                "if [ \"\$1\" = \"-l\" ] || [ \"\$1\" = \"--long\" ]; then " +
                "shift; echo \"\"; echo \"${PREFIX_LONG}\$*\"; " +
                "else echo \"\"; echo \"${PREFIX_SHORT}\$*\"; fi; }\n",
        )
        append(command)
    }

    /** Returns `Pair(message, isLong)` if the line is a toast directive, or `null` otherwise. */
    fun parseLine(line: String): Pair<String, Boolean>? {
        val trimmedStart = line.trimStart()
        return when {
            trimmedStart.startsWith(PREFIX_LONG) -> {
                trimmedStart.removePrefix(PREFIX_LONG).trim().take(MAX_TOAST_CHARS) to true
            }
            trimmedStart.startsWith(PREFIX_SHORT) -> {
                trimmedStart.removePrefix(PREFIX_SHORT).trim().take(MAX_TOAST_CHARS) to false
            }
            else -> null
        }
    }
}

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

        val primary = runSuCommand(
            command = ShellToastDirective.wrapCommand(trimmed),
            timeoutMs = timeoutMs,
            parseToastDirectives = true,
        )
        return when (primary.status) {
            RootShellStatus.SUCCESS,
            RootShellStatus.ROOT_UNAVAILABLE,
            RootShellStatus.TIMEOUT,
            -> RootShellResult(
                status = primary.status,
                exitCode = primary.exitCode,
                toastMessage = primary.toastMessage,
                toastLong = primary.toastLong,
            )
            RootShellStatus.FAILED -> {
                // Magisk / KernelSU / APatch return a non-zero exit code when root is denied
                // rather than failing to spawn `su`. Probe `su -c id` to distinguish denial
                // from an error inside the user's command.
                if (isRootAvailable()) {
                    RootShellResult(
                        status = RootShellStatus.FAILED,
                        exitCode = primary.exitCode,
                        toastMessage = primary.toastMessage,
                        toastLong = primary.toastLong,
                    )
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
        val toastMessage: String? = null,
        val toastLong: Boolean = false,
    )

    private suspend fun runSuCommand(
        command: String,
        timeoutMs: Long,
        captureOutput: Boolean = false,
        parseToastDirectives: Boolean = false,
    ): ProcessOutcome = runInterruptible(Dispatchers.IO) {
        var process: Process? = null
        var drainThread: Thread? = null
        val captured = StringBuilder()
        val lastToast = AtomicReference<Pair<String, Boolean>?>(null)

        try {
            process = ProcessBuilder("su", "-c", command)
                .redirectErrorStream(true)
                .start()
            val input = process.inputStream
            drainThread = thread(isDaemon = true, name = "root-shell-drain") {
                var remainingCapture = if (captureOutput) MAX_CAPTURE_BYTES else 0
                try {
                    BufferedReader(InputStreamReader(input, Charsets.UTF_8), 4096).use { reader ->
                        while (true) {
                            val line = reader.readLine() ?: break
                            if (parseToastDirectives) {
                                ShellToastDirective.parseLine(line)?.let { parsed ->
                                    lastToast.set(parsed)
                                }
                            }
                            if (remainingCapture > 0) {
                                val take = minOf(line.length, remainingCapture)
                                captured.append(line, 0, take).append('\n')
                                remainingCapture -= take
                            }
                        }
                    }
                } catch (_: Throwable) {
                    // Stream closed on process termination/cancellation.
                }
            }

            val finished = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
            if (!finished) {
                process.destroyForcibly()
                drainThread.join(150L)
                val toast = lastToast.get()
                return@runInterruptible ProcessOutcome(
                    status = RootShellStatus.TIMEOUT,
                    toastMessage = toast?.first,
                    toastLong = toast?.second ?: false,
                )
            }
            drainThread.join(250L)
            val exitCode = process.exitValue()
            val toast = lastToast.get()
            if (exitCode == 0) {
                ProcessOutcome(
                    status = RootShellStatus.SUCCESS,
                    exitCode = exitCode,
                    output = captured.toString(),
                    toastMessage = toast?.first,
                    toastLong = toast?.second ?: false,
                )
            } else {
                ProcessOutcome(
                    status = RootShellStatus.FAILED,
                    exitCode = exitCode,
                    output = captured.toString(),
                    toastMessage = toast?.first,
                    toastLong = toast?.second ?: false,
                )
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
