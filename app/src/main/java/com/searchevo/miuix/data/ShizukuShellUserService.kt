package com.searchevo.miuix.data

import android.os.Bundle
import androidx.annotation.Keep
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread

internal object ShizukuShellProtocol {
    const val KEY_STATUS = "status"
    const val KEY_EXIT_CODE = "exit_code"
    const val KEY_OUTPUT = "output"
    const val KEY_TOAST_MESSAGE = "toast_message"
    const val KEY_TOAST_LONG = "toast_long"
    const val KEY_CUSTOM_TAB_URL = "custom_tab_url"

    const val STATUS_SUCCESS = 0
    const val STATUS_FAILED = 1
    const val STATUS_TIMEOUT = 2
}

/**
 * Runs the small set of privileged shell commands requested by the app through Shizuku.
 * This is a Shizuku UserService rather than the deprecated Shizuku.newProcess API.
 */
@Keep
class ShizukuShellUserService : IShizukuShellService.Stub() {

    override fun execute(command: String, timeoutMs: Long): Bundle {
        val result = Bundle()
        val trimmed = command.trim()
        if (trimmed.isEmpty()) {
            result.putInt(ShizukuShellProtocol.KEY_STATUS, ShizukuShellProtocol.STATUS_FAILED)
            result.putInt(ShizukuShellProtocol.KEY_EXIT_CODE, -1)
            result.putString(ShizukuShellProtocol.KEY_OUTPUT, "")
            return result
        }

        var process: Process? = null
        var drainThread: Thread? = null
        val output = StringBuffer()
        val lastToast = AtomicReference<Pair<String, Boolean>?>(null)
        val lastCustomTab = AtomicReference<String?>(null)
        try {
            process = ProcessBuilder("sh", "-c", trimmed)
                .redirectErrorStream(true)
                .start()
            val input = process.inputStream
            drainThread = thread(isDaemon = true, name = "shizuku-shell-drain") {
                var remaining = MAX_OUTPUT_CHARS
                try {
                    BufferedReader(InputStreamReader(input, Charsets.UTF_8), 4096).use { reader ->
                        while (true) {
                            val line = reader.readLine() ?: break
                            // Parse directives across the full stream even after bounded output capture fills up.
                            ShellToastDirective.parseLine(line)?.let(lastToast::set)
                            ShellCustomTabDirective.parseLine(line)?.let(lastCustomTab::set)
                            if (remaining > 0) {
                                val take = minOf(line.length, remaining)
                                output.append(line, 0, take).append('\n')
                                remaining -= take + 1
                            }
                        }
                    }
                } catch (_: Throwable) {
                    // The process may close the stream while it is being destroyed.
                }
            }

            val boundedTimeout = timeoutMs.coerceIn(1_000L, MAX_TIMEOUT_MS)
            val finished = process.waitFor(boundedTimeout, TimeUnit.MILLISECONDS)
            if (!finished) {
                process.destroyForcibly()
                drainThread.join(150L)
                result.putInt(ShizukuShellProtocol.KEY_STATUS, ShizukuShellProtocol.STATUS_TIMEOUT)
                result.putInt(ShizukuShellProtocol.KEY_EXIT_CODE, -1)
            } else {
                drainThread.join(250L)
                val exitCode = process.exitValue()
                result.putInt(
                    ShizukuShellProtocol.KEY_STATUS,
                    if (exitCode == 0) ShizukuShellProtocol.STATUS_SUCCESS else ShizukuShellProtocol.STATUS_FAILED,
                )
                result.putInt(ShizukuShellProtocol.KEY_EXIT_CODE, exitCode)
            }
        } catch (_: Throwable) {
            process?.destroyForcibly()
            result.putInt(ShizukuShellProtocol.KEY_STATUS, ShizukuShellProtocol.STATUS_FAILED)
            result.putInt(ShizukuShellProtocol.KEY_EXIT_CODE, -1)
        } finally {
            if (process?.isAlive == true) process.destroyForcibly()
            drainThread?.join(150L)
        }
        result.putString(ShizukuShellProtocol.KEY_OUTPUT, output.toString())
        lastToast.get()?.let { (msg, isLong) ->
            result.putString(ShizukuShellProtocol.KEY_TOAST_MESSAGE, msg)
            result.putBoolean(ShizukuShellProtocol.KEY_TOAST_LONG, isLong)
        }
        lastCustomTab.get()?.let { url ->
            result.putString(ShizukuShellProtocol.KEY_CUSTOM_TAB_URL, url)
        }
        return result
    }

    override fun destroy() {
        System.exit(0)
    }

    private companion object {
        const val MAX_OUTPUT_CHARS = 64 * 1024
        const val MAX_TIMEOUT_MS = 60_000L
    }
}
