package com.jwg.copyevo.ocr

import android.app.Service
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.ParcelFileDescriptor
import android.os.Process
import android.os.SharedMemory
import android.util.Log
import androidx.annotation.RequiresApi
import com.jwg.copyevo.OcrMode
import com.jwg.copyevo.OcrModelProfile
import com.jwg.copyevo.logging.FileLog
import com.paddle.ocr.EngineConfig
import com.paddle.ocr.PaddleOCR
import com.paddle.ocr.PaddleOCRConfig
import com.paddle.ocr.util.OpenCVUtils
import kotlinx.coroutines.runBlocking
import org.opencv.core.Core
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

/**
 * Isolated `:ocr` process running PP-OCRv6 detection/recognition via SharedMemory / FD IPC.
 * Releases ONNX Runtime / OpenCV sessions and kills this process when unbound so zero background
 * memory or CPU usage remains.
 */
class CopyEvoOcrProcessService : Service() {

    private data class EngineSettings(
        val modelProfile: OcrModelProfile,
        val ocrMode: OcrMode,
        val fp16: Boolean,
    )

    private val mainHandler = Handler(Looper.getMainLooper(), ::handleMessage)
    private val worker = ThreadPoolExecutor(
        0,
        1,
        5L,
        TimeUnit.SECONDS,
        LinkedBlockingQueue(),
    ) { task ->
        Thread({
            Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND)
            task.run()
        }, "copyevo-ocr-worker")
    }

    @Volatile
    private var stopping = false
    private var ocr: PaddleOCR? = null
    private var loadedSettings: EngineSettings? = null

    override fun onBind(intent: Intent?): IBinder = Messenger(mainHandler).binder

    override fun onUnbind(intent: Intent?): Boolean = false

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_BACKGROUND || level >= TRIM_MEMORY_RUNNING_CRITICAL) {
            worker.execute(::releaseOcr)
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        worker.execute(::releaseOcr)
    }

    override fun onDestroy() {
        stopping = true
        worker.execute {
            releaseOcr()
            Process.killProcess(Process.myPid())
        }
        worker.shutdown()
        super.onDestroy()
    }

    private fun handleMessage(message: Message): Boolean {
        if (message.what != MSG_DETECT) return false
        val replyTo = message.replyTo
        val requestId = message.arg1
        val data = Bundle(message.data).apply {
            classLoader = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                SharedMemory::class.java.classLoader
            } else {
                ParcelFileDescriptor::class.java.classLoader
            }
        }
        if (stopping) {
            closeFrameDescriptors(data)
            sendReply(replyTo, requestId, Bundle().apply { putString(KEY_ERROR, "OCR process stopping") })
            return true
        }
        worker.execute {
            val reply = Bundle()
            try {
                executeDetect(data, reply)
            } catch (t: Throwable) {
                Log.e(TAG, "OCR worker failed", t)
                FileLog.e(TAG, "OCR worker failed", t)
                reply.putString(KEY_ERROR, t.message ?: t.javaClass.simpleName)
            } finally {
                closeFrameDescriptors(data)
            }
            sendReply(replyTo, requestId, reply)
        }
        return true
    }

    private fun executeDetect(data: Bundle, reply: Bundle) {
        val width = data.getInt(KEY_WIDTH, 0)
        val height = data.getInt(KEY_HEIGHT, 0)
        require(width > 0 && height > 0) { "Invalid frame dimensions: ${width}x$height" }
        val expectedBytes = width.toLong() * height.toLong() * 4L
        require(expectedBytes in 1L..MAX_FRAME_BYTES) { "Frame too large: $expectedBytes" }

        val profile = OcrModelProfile.resolveAvailable(
            OcrModelProfile.fromKey(data.getString(KEY_PROFILE)),
        )
        val mode = OcrMode.fromKey(data.getString(KEY_MODE))
        val fp16 = data.getBoolean(KEY_FP16, false)
        val settings = EngineSettings(profile, mode, fp16)

        val bitmap = decodeBitmapFromBundle(data, width, height, expectedBytes)
        val result = try {
            val engine = getOrCreateEngine(settings)
            runBlocking { engine.recognize(bitmap) }
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
        }

        val items = result.results
        val lefts = IntArray(items.size)
        val tops = IntArray(items.size)
        val rights = IntArray(items.size)
        val bottoms = IntArray(items.size)
        val texts = ArrayList<String>(items.size)
        var validCount = 0

        for (item in items) {
            if (item.text.isBlank()) continue
            val points = item.box.points
            if (points.isEmpty()) continue
            val left = points.minOf { it.x }.toInt().coerceIn(0, width)
            val top = points.minOf { it.y }.toInt().coerceIn(0, height)
            val right = points.maxOf { it.x }.toInt().coerceIn(0, width)
            val bottom = points.maxOf { it.y }.toInt().coerceIn(0, height)
            if (right <= left || bottom <= top) continue
            lefts[validCount] = left
            tops[validCount] = top
            rights[validCount] = right
            bottoms[validCount] = bottom
            texts.add(item.text.trim())
            validCount++
        }

        reply.putIntArray(KEY_LEFTS, if (validCount == lefts.size) lefts else lefts.copyOf(validCount))
        reply.putIntArray(KEY_TOPS, if (validCount == tops.size) tops else tops.copyOf(validCount))
        reply.putIntArray(KEY_RIGHTS, if (validCount == rights.size) rights else rights.copyOf(validCount))
        reply.putIntArray(KEY_BOTTOMS, if (validCount == bottoms.size) bottoms else bottoms.copyOf(validCount))
        reply.putStringArrayList(KEY_TEXTS, texts)
        reply.putLong(KEY_TOTAL_MS, result.totalTimeMs)
    }

    @Suppress("DEPRECATION")
    private fun decodeBitmapFromBundle(
        data: Bundle,
        width: Int,
        height: Int,
        expectedBytes: Long,
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            val shm = readParcelableCompat<SharedMemory>(data, KEY_FRAME_SHM)
            if (shm != null) {
                copySharedMemoryToBitmap(shm, expectedBytes, bitmap)
                return bitmap
            }
        }
        val pfd = readParcelableCompat<ParcelFileDescriptor>(data, KEY_FRAME_FD)
            ?: error("Missing shared frame descriptor")
        pfd.use { descriptor ->
            FileInputStream(descriptor.fileDescriptor).use { fis ->
                val mapped: ByteBuffer = fis.channel.map(FileChannel.MapMode.READ_ONLY, 0L, expectedBytes)
                bitmap.copyPixelsFromBuffer(mapped)
            }
        }
        return bitmap
    }

    @RequiresApi(Build.VERSION_CODES.O_MR1)
    private fun copySharedMemoryToBitmap(shm: SharedMemory, expectedBytes: Long, bitmap: Bitmap) {
        shm.use { mem ->
            require(mem.size >= expectedBytes) { "SharedMemory too small: ${mem.size} < $expectedBytes" }
            val buffer = mem.mapReadOnly()
            try {
                bitmap.copyPixelsFromBuffer(buffer)
            } finally {
                SharedMemory.unmap(buffer)
            }
        }
    }

    private fun getOrCreateEngine(settings: EngineSettings): PaddleOCR {
        ocr?.let { existing ->
            if (loadedSettings == settings) return existing
        }
        releaseOcr()

        runCatching { System.loadLibrary("opencv_java4") }
            .onFailure { Log.w(TAG, "System.loadLibrary(opencv_java4) warning", it) }

        check(OpenCVUtils.init(applicationContext)) { "Failed to initialize OpenCV" }
        Core.setNumThreads(1)

        val mode = settings.ocrMode
        val config = PaddleOCRConfig(
            detLimitSideLen = mode.detLimitSideLen,
            detLimitType = DET_LIMIT_TYPE,
            detThresh = settings.modelProfile.detThresh,
            detBoxThresh = settings.modelProfile.detBoxThresh,
            detUnclipRatio = settings.modelProfile.detUnclipRatio,
            recScoreThresh = 0.0f,
            recBatchSize = mode.recBatchSize,
            recMaxWidth = mode.recMaxWidth,
            minBoxWidth = mode.minBoxWidth,
            minBoxHeight = mode.minBoxHeight,
        )

        val created = if (settings.fp16) {
            runCatching { createEngine(config, useNnapi = true, settings = settings) }
                .getOrElse { createEngine(config, useNnapi = false, settings = settings) }
        } else {
            createEngine(config, useNnapi = false, settings = settings)
        }
        ocr = created
        loadedSettings = settings
        return created
    }

    private fun createEngine(
        config: PaddleOCRConfig,
        useNnapi: Boolean,
        settings: EngineSettings,
    ): PaddleOCR = runBlocking {
        PaddleOCR.create(
            context = applicationContext,
            config = config,
            engineConfig = EngineConfig(
                numThreads = settings.ocrMode.numThreads,
                useNnapi = useNnapi,
                nnapiCpuDisabled = true,
                nnapiUseFp16 = settings.fp16,
            ),
            detModelAssetPath = settings.modelProfile.detModelAssetPath,
            recModelAssetPath = settings.modelProfile.recModelAssetPath,
            recConfigAssetPath = settings.modelProfile.recConfigAssetPath,
        )
    }

    private fun releaseOcr() {
        val current = ocr
        ocr = null
        loadedSettings = null
        runCatching { runBlocking { current?.release() } }
    }

    private fun closeFrameDescriptors(data: Bundle) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            runCatching { readParcelableCompat<SharedMemory>(data, KEY_FRAME_SHM)?.close() }
        }
        runCatching { readParcelableCompat<ParcelFileDescriptor>(data, KEY_FRAME_FD)?.close() }
    }

    @Suppress("DEPRECATION")
    private inline fun <reified T> readParcelableCompat(bundle: Bundle, key: String): T? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            bundle.getParcelable(key, T::class.java)
        } else {
            bundle.getParcelable(key) as? T
        }
    }

    private fun sendReply(replyTo: Messenger?, requestId: Int, bundle: Bundle) {
        if (replyTo == null) return
        val msg = Message.obtain(null, MSG_DETECT, requestId, 0).apply {
            data = bundle
        }
        runCatching { replyTo.send(msg) }
    }

    companion object {
        private const val TAG = "CopyEvoOcrProcess"
        private const val DET_LIMIT_TYPE = "max"
        private const val MAX_FRAME_BYTES = 64L * 1024L * 1024L

        const val MSG_DETECT = 1
        const val KEY_FRAME_SHM = "frameShm"
        const val KEY_FRAME_FD = "frameFd"
        const val KEY_WIDTH = "width"
        const val KEY_HEIGHT = "height"
        const val KEY_PROFILE = "profile"
        const val KEY_MODE = "mode"
        const val KEY_FP16 = "fp16"

        const val KEY_LEFTS = "lefts"
        const val KEY_TOPS = "tops"
        const val KEY_RIGHTS = "rights"
        const val KEY_BOTTOMS = "bottoms"
        const val KEY_TEXTS = "texts"
        const val KEY_TOTAL_MS = "totalMs"
        const val KEY_ERROR = "error"
    }
}
