package com.jwg.copyevo

import android.app.ActivityManager
import android.app.Application
import android.content.ComponentCallbacks2
import android.content.Context
import android.os.Build
import android.os.Process
import com.jwg.copyevo.logging.FileLog
import com.jwg.copyevo.ocr.PaddleOcrEngine

/**
 * Intentionally avoids eager model warmup on app creation so zero ONNX Runtime / OpenCV pages
 * allocate unless an OCR capture is explicitly requested.
 */
class CopyEvoApplication : Application() {

    private var isOcrProcess = false

    override fun onCreate() {
        super.onCreate()
        isOcrProcess = resolveProcessName().endsWith(":ocr")
        if (isOcrProcess) return
        FileLog.init(this)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (!isOcrProcess && (level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND ||
                level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL)
        ) {
            PaddleOcrEngine.trimMemory()
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        if (!isOcrProcess) {
            PaddleOcrEngine.trimMemory()
        }
    }

    private fun resolveProcessName(): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return getProcessName()
        }
        val pid = Process.myPid()
        val am = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        return am?.runningAppProcesses?.firstOrNull { it.pid == pid }?.processName ?: packageName
    }
}
