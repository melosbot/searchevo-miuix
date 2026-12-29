package com.jwg.copyevo.logging

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import com.jwg.copyevo.AppSettings
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object FileLog {
    private const val TAG = "FileLog"
    private const val MIME_TYPE = "text/plain"

    private val lock = Any()
    private val timestampFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)
    private val fileNameFormat = DateTimeFormatter.ofPattern("'CopyEVO-MIUIX-'yyyyMMdd-HHmmss'.log'", Locale.US)

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var logUri: Uri? = null

    @Volatile
    private var fallbackFile: File? = null

    @Volatile
    private var enabled: Boolean = false

    @Volatile
    private var uncaughtHandlerInstalled = false

    fun init(context: Context) {
        synchronized(lock) {
            if (appContext != null) return
            appContext = context.applicationContext
            enabled = AppSettings.isFileLoggingEnabled(context)
            installUncaughtExceptionHandler()
            if (enabled) {
                createLogTarget(context.applicationContext)
                i(
                    "init",
                    "Log started. sdk=${Build.VERSION.SDK_INT}, model=${Build.MODEL}, manufacturer=${Build.MANUFACTURER}",
                )
            }
        }
    }

    fun setEnabled(context: Context, value: Boolean) {
        synchronized(lock) {
            appContext = context.applicationContext
            if (!value && enabled) {
                write("I", "settings", "File logging disabled", null)
            }
            enabled = value
            if (value && logUri == null && fallbackFile == null) {
                createLogTarget(context.applicationContext)
                write("I", "settings", "File logging enabled", null)
            }
        }
    }

    fun d(tag: String, message: String) {
        if (enabled) {
            Log.d(tag, message)
            write("D", tag, message, null)
        }
    }

    fun i(tag: String, message: String) {
        if (enabled) {
            Log.i(tag, message)
            write("I", tag, message, null)
        }
    }

    fun w(tag: String, message: String, error: Throwable? = null) {
        Log.w(tag, message, error)
        if (enabled) write("W", tag, message, error)
    }

    fun e(tag: String, message: String, error: Throwable? = null) {
        Log.e(tag, message, error)
        if (enabled) write("E", tag, message, error)
    }

    private fun createLogTarget(context: Context) {
        val fileName = fileNameFormat.format(LocalDateTime.now())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, MIME_TYPE)
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            runCatching {
                logUri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            }.onFailure {
                Log.e(TAG, "Failed to create MediaStore log file", it)
            }
        }

        if (logUri == null) {
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
            fallbackFile = File(dir, fileName)
        }
    }

    private fun installUncaughtExceptionHandler() {
        if (uncaughtHandlerInstalled) return
        uncaughtHandlerInstalled = true
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            e("Uncaught", "thread=${thread.name}", error)
            previous?.uncaughtException(thread, error)
        }
    }

    private fun write(level: String, tag: String, message: String, error: Throwable?) {
        val context = appContext ?: return
        if (!enabled) return
        val line = buildString {
            append(timestampFormat.format(LocalDateTime.now()))
            append(' ')
            append(level)
            append('/')
            append(tag)
            append(": ")
            append(message)
            append('\n')
            if (error != null) {
                append(error.stackTraceString())
                append('\n')
            }
        }

        synchronized(lock) {
            val uri = logUri
            if (uri != null) {
                runCatching {
                    context.contentResolver.openOutputStream(uri, "wa")?.use { stream ->
                        stream.write(line.toByteArray(Charsets.UTF_8))
                    }
                }.onFailure {
                    Log.e(TAG, "Failed to append MediaStore log", it)
                    appendFallback(context, line)
                }
            } else {
                appendFallback(context, line)
            }
        }
    }

    private fun appendFallback(context: Context, line: String) {
        if (fallbackFile == null) {
            val fileName = fileNameFormat.format(LocalDateTime.now())
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
            fallbackFile = File(dir, fileName)
        }
        runCatching {
            fallbackFile?.appendText(line, Charsets.UTF_8)
        }.onFailure {
            Log.e(TAG, "Failed to append fallback log", it)
        }
    }

    private fun Throwable.stackTraceString(): String {
        val writer = StringWriter()
        PrintWriter(writer).use { printWriter -> printStackTrace(printWriter) }
        return writer.toString()
    }
}
