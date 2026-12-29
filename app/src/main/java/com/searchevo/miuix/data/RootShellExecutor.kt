package com.searchevo.miuix.data

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import com.searchevo.miuix.BuildConfig
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku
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
    /**
     * Custom Tabs URL emitted by the script via `evo_customtab "https://..."` or `EVO_CUSTOMTAB:...`.
     */
    val customTabUrl: String? = null,
    /** Bounded combined stdout/stderr, used by foreground-package detection. */
    val output: String = "",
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
        append(
            "evo_customtab() { echo \"\"; echo \"${ShellCustomTabDirective.PREFIX}\$*\"; }\n",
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

internal object ShellCustomTabDirective {
    const val PREFIX = "EVO_CUSTOMTAB:"
    const val PREFIX_ALT = "EVO_CUSTOM_TAB:"
    const val MAX_URL_CHARS = 2_048

    /** Returns a normalized http(s) URL if the line is a Custom Tab directive, or `null` otherwise. */
    fun parseLine(line: String): String? {
        val trimmedStart = line.trimStart()
        val raw = when {
            trimmedStart.startsWith(PREFIX) -> trimmedStart.removePrefix(PREFIX)
            trimmedStart.startsWith(PREFIX_ALT) -> trimmedStart.removePrefix(PREFIX_ALT)
            else -> return null
        }
        return normalizeUrl(raw)
    }

    /** Normalizes and validates an http(s) URL; returns `null` if blank or non-http(s). */
    fun normalizeUrl(raw: String?): String? {
        val trimmed = raw?.trim()?.take(MAX_URL_CHARS).orEmpty()
        if (trimmed.isEmpty()) return null
        if (trimmed.any { it.isWhitespace() || it.isISOControl() }) return null
        return when {
            trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.contains("://") -> null
            else -> {
                val authority = trimmed.substringBefore('/').substringBefore('?').substringBefore('#')
                val colonIdx = authority.indexOf(':')
                if (colonIdx > 0) {
                    val afterColon = authority.substring(colonIdx + 1)
                    if (afterColon.isEmpty() || !afterColon.all { it.isDigit() }) return null
                } else if (colonIdx == 0) {
                    return null
                }
                val host = authority.substringBefore(':').lowercase()
                val defaultScheme = if (host == "localhost" || host == "127.0.0.1" || host == "::1") {
                    "http://"
                } else {
                    "https://"
                }
                "$defaultScheme$trimmed"
            }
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
            captureOutput = true,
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
                customTabUrl = primary.customTabUrl,
                output = primary.output,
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
                        customTabUrl = primary.customTabUrl,
                        output = primary.output,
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
        val customTabUrl: String? = null,
    )

    private suspend fun runSuCommand(
        command: String,
        timeoutMs: Long,
        captureOutput: Boolean = false,
        parseToastDirectives: Boolean = false,
    ): ProcessOutcome = runInterruptible(Dispatchers.IO) {
        var process: Process? = null
        var drainThread: Thread? = null
        val captured = StringBuffer()
        val lastToast = AtomicReference<Pair<String, Boolean>?>(null)
        val lastCustomTabUrl = AtomicReference<String?>(null)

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
                                ShellCustomTabDirective.parseLine(line)?.let { url ->
                                    lastCustomTabUrl.set(url)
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
                    customTabUrl = lastCustomTabUrl.get(),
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
                    customTabUrl = lastCustomTabUrl.get(),
                )
            } else {
                ProcessOutcome(
                    status = RootShellStatus.FAILED,
                    exitCode = exitCode,
                    output = captured.toString(),
                    toastMessage = toast?.first,
                    toastLong = toast?.second ?: false,
                    customTabUrl = lastCustomTabUrl.get(),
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

/** Root first, then Shizuku when the device has no usable su binary. */
internal class FallbackRootShellExecutor(
    context: Context,
    private val root: RootShellExecutor = DefaultRootShellExecutor(),
    private val shizuku: RootShellExecutor = ShizukuShellExecutor(context.applicationContext),
    private val clock: () -> Long = System::currentTimeMillis,
) : RootShellExecutor {

    @Volatile
    private var rootUnavailableUntilMs: Long = 0L

    override suspend fun execute(command: String, timeoutMs: Long): RootShellResult {
        val now = clock()
        if (now < rootUnavailableUntilMs) {
            return shizuku.execute(command, timeoutMs)
        }
        val rootResult = root.execute(command, timeoutMs)
        return if (rootResult.status == RootShellStatus.ROOT_UNAVAILABLE) {
            rootUnavailableUntilMs = clock() + ROOT_UNAVAILABLE_CACHE_MS
            shizuku.execute(command, timeoutMs)
        } else {
            rootUnavailableUntilMs = 0L
            rootResult
        }
    }

    private companion object {
        const val ROOT_UNAVAILABLE_CACHE_MS = 20_000L
    }
}

/** Executes shell commands through a Shizuku UserService when the user has granted access. */
internal class ShizukuShellExecutor(
    private val context: Context,
) : RootShellExecutor {

    private val bindMutex = Mutex()
    private val userServiceArgs = Shizuku.UserServiceArgs(
        ComponentName(context, ShizukuShellUserService::class.java),
    )
        .daemon(false)
        .processNameSuffix("shell")
        .debuggable(BuildConfig.DEBUG)
        .version(BuildConfig.VERSION_CODE)

    @Volatile
    private var service: IShizukuShellService? = null

    @Volatile
    private var connection: ServiceConnection? = null

    override suspend fun execute(command: String, timeoutMs: Long): RootShellResult = withContext(Dispatchers.IO) {
        val trimmed = command.trim()
        if (trimmed.isEmpty()) return@withContext RootShellResult(RootShellStatus.FAILED)
        if (!ensurePermission()) return@withContext RootShellResult(RootShellStatus.ROOT_UNAVAILABLE)

        val remote = obtainService() ?: return@withContext RootShellResult(RootShellStatus.ROOT_UNAVAILABLE)
        val wrapped = ShellToastDirective.wrapCommand(trimmed)
        val bundle = runCatching { remote.execute(wrapped, timeoutMs) }.getOrElse {
            clearDisconnectedService()
            return@withContext RootShellResult(RootShellStatus.ROOT_UNAVAILABLE)
        }
        fromRemoteBundle(bundle)
    }

    private suspend fun ensurePermission(): Boolean {
        if (!Shizuku.pingBinder() || Shizuku.isPreV11()) return false
        return runCatching {
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                true
            } else if (Shizuku.shouldShowRequestPermissionRationale()) {
                false
            } else {
                val result = CompletableDeferred<Boolean>()
                val listener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
                    if (requestCode == REQUEST_CODE) {
                        result.complete(grantResult == PackageManager.PERMISSION_GRANTED)
                    }
                }
                Shizuku.addRequestPermissionResultListener(listener)
                try {
                    Shizuku.requestPermission(REQUEST_CODE)
                    withTimeoutOrNull(PERMISSION_REQUEST_TIMEOUT_MS) { result.await() } == true
                } finally {
                    Shizuku.removeRequestPermissionResultListener(listener)
                }
            }
        }.getOrDefault(false)
    }

    private suspend fun obtainService(): IShizukuShellService? = bindMutex.withLock {
        service?.takeIf { it.asBinder().pingBinder() }?.let { return@withLock it }

        val ready = CompletableDeferred<IShizukuShellService?>()
        val newConnection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName, binder: IBinder) {
                val remote = IShizukuShellService.Stub.asInterface(binder)
                service = remote
                ready.complete(remote)
            }

            override fun onServiceDisconnected(name: ComponentName) {
                service = null
                if (!ready.isCompleted) ready.complete(null)
            }
        }
        connection = newConnection
        try {
            Shizuku.bindUserService(userServiceArgs, newConnection)
        } catch (_: Throwable) {
            connection = null
            ready.complete(null)
        }
        val remote = withTimeoutOrNull(SERVICE_BIND_TIMEOUT_MS) { ready.await() }
        if (remote == null) {
            connection = null
            runCatching { Shizuku.unbindUserService(userServiceArgs, newConnection, false) }
        }
        remote
    }

    private fun clearDisconnectedService() {
        service = null
        val oldConnection = connection ?: return
        connection = null
        runCatching { Shizuku.unbindUserService(userServiceArgs, oldConnection, false) }
    }

    internal fun fromRemoteBundle(bundle: android.os.Bundle): RootShellResult {
        val output = bundle.getString(ShizukuShellProtocol.KEY_OUTPUT).orEmpty()
        val hasDirectToast = bundle.containsKey(ShizukuShellProtocol.KEY_TOAST_MESSAGE)
        val toastMessage = if (hasDirectToast) {
            bundle.getString(ShizukuShellProtocol.KEY_TOAST_MESSAGE)
        } else {
            output.lineSequence().mapNotNull(ShellToastDirective::parseLine).lastOrNull()?.first
        }
        val toastLong = if (hasDirectToast) {
            bundle.getBoolean(ShizukuShellProtocol.KEY_TOAST_LONG, false)
        } else {
            output.lineSequence().mapNotNull(ShellToastDirective::parseLine).lastOrNull()?.second ?: false
        }
        val customTab = bundle.getString(ShizukuShellProtocol.KEY_CUSTOM_TAB_URL)
            ?: output.lineSequence().mapNotNull(ShellCustomTabDirective::parseLine).lastOrNull()
        val status = when (bundle.getInt(ShizukuShellProtocol.KEY_STATUS, ShizukuShellProtocol.STATUS_FAILED)) {
            ShizukuShellProtocol.STATUS_SUCCESS -> RootShellStatus.SUCCESS
            ShizukuShellProtocol.STATUS_TIMEOUT -> RootShellStatus.TIMEOUT
            else -> RootShellStatus.FAILED
        }
        return RootShellResult(
            status = status,
            exitCode = bundle.getInt(ShizukuShellProtocol.KEY_EXIT_CODE, -1),
            toastMessage = toastMessage,
            toastLong = toastLong,
            customTabUrl = customTab,
            output = output,
        )
    }

    private companion object {
        const val REQUEST_CODE = 1907
        const val PERMISSION_REQUEST_TIMEOUT_MS = 30_000L
        const val SERVICE_BIND_TIMEOUT_MS = 10_000L
    }
}
