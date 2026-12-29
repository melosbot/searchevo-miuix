package com.searchevo.miuix.service

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit

/** A single, local-only screenshot. The regular shell executor merges stderr into bounded text. */
internal class RootOcrCapture(
    private val timeoutMs: Long = 12_000,
    private val start: () -> Process = {
        // A root prompt may outlive the initiating activity. EOF is cancellation, not approval.
        ProcessBuilder("su", "-c", "printf R && read -r ok && [ \"\$ok\" = capture ] && exec /system/bin/screencap -p")
            .redirectError(File("/dev/null"))
            .start()
    },
) {
    suspend fun capture(ready: suspend () -> Boolean): Bitmap? = withContext(Dispatchers.IO) {
        val process = start()
        try {
            // Drain PNG output while waiting: a screen-sized frame won't fit in the pipe.
            val frame = async {
                process.inputStream.buffered().use { png ->
                    process.outputStream.use { request ->
                        if (png.read() != 'R'.code || !withContext(Dispatchers.Main.immediate) { ready() }) {
                            return@async null
                        }
                        ensureActive()
                        request.write("capture\n".toByteArray())
                    }
                    png.mark(PNG_SIGNATURE.size)
                    val header = ByteArray(PNG_SIGNATURE.size)
                    var read = 0
                    while (read < header.size) {
                        val n = png.read(header, read, header.size - read)
                        if (n <= 0) return@async null
                        read += n
                    }
                    if (!header.contentEquals(PNG_SIGNATURE)) return@async null
                    png.reset()
                    BitmapFactory.decodeStream(png)?.takeIf { it.width > 0 && it.height > 0 }
                }
            }
            if (runInterruptible { process.waitFor(timeoutMs, TimeUnit.MILLISECONDS) } && process.exitValue() == 0) {
                frame.await()
            } else {
                frame.cancel()
                null
            }
        } finally {
            runCatching { process.outputStream.close() }
            if (process.isAlive) process.destroyForcibly()
            runCatching { process.inputStream.close() }
            runCatching { process.errorStream.close() }
        }
    }

    private companion object {
        val PNG_SIGNATURE = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
    }
}
