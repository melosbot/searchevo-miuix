package com.paddle.ocr.ipc

import android.app.Service
import android.content.Intent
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
import com.paddle.ocr.EngineConfig
import com.paddle.ocr.PaddleOCR
import com.paddle.ocr.PaddleOCRConfig
import com.paddle.ocr.util.OpenCVUtils
import kotlinx.coroutines.runBlocking
import org.opencv.core.Core
import java.io.FileInputStream
import java.nio.channels.FileChannel
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

/**
 * Isolated `:ocr` child process service shared by both SearchEVO and CopyEVO.
 * Uses default foreground thread priority so ORT intra-op workers stay eligible for big cores,
 * decodes SharedMemory/FD directly into an OpenCV Mat without an extra Bitmap copy, and tears
 * down native sessions + process on unbind so zero native memory lingers in the main process.
 */
class OcrProcessService : Service() {

    private data class LoadedKey(
        val detPath: String,
        val recPath: String,
        val recConfigPath: String,
        val detLimitSideLen: Int,
        val detThresh: Float,
        val detBoxThresh: Float,
        val detUnclipRatio: Float,
        val recMaxWidth: Int,
        val recBatchSize: Int,
        val minBoxWidth: Int,
        val minBoxHeight: Int,
        val numThreads: Int,
        val useNnapi: Boolean,
        val nnapiUseFp16: Boolean,
    )

    private val mainHandler = Handler(Looper.getMainLooper(), ::handleIncomingMessage)
    private val worker = ThreadPoolExecutor(
        0,
        1,
        5L,
        TimeUnit.SECONDS,
        LinkedBlockingQueue(),
    ) { task ->
        Thread({
            // Keep default priority so ONNX Runtime worker threads are not pinned to little cores.
            Process.setThreadPriority(Process.THREAD_PRIORITY_DEFAULT)
            task.run()
        }, "ppocr-worker")
    }

    @Volatile
    private var stopping = false
    private var ocr: PaddleOCR? = null
    private var loadedKey: LoadedKey? = null

    override fun onBind(intent: Intent?): IBinder = Messenger(mainHandler).binder

    override fun onUnbind(intent: Intent?): Boolean = false

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_BACKGROUND || level >= TRIM_MEMORY_RUNNING_CRITICAL) {
            scheduleRelease()
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        scheduleRelease()
    }

    override fun onDestroy() {
        stopping = true
        runCatching {
            worker.execute {
                releaseOcr()
                Process.killProcess(Process.myPid())
            }
        }.onFailure {
            releaseOcr()
            Process.killProcess(Process.myPid())
        }
        worker.shutdown()
        super.onDestroy()
    }

    private fun scheduleRelease() {
        if (stopping || worker.isShutdown) return
        runCatching { worker.execute(::releaseOcr) }
    }

    private fun handleIncomingMessage(message: Message): Boolean {
        if (message.what != MSG_RECOGNIZE) return false
        val replyTo = message.replyTo
        val requestId = message.arg1
        val data = Bundle(message.data).apply {
            classLoader = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                SharedMemory::class.java.classLoader
            } else {
                ParcelFileDescriptor::class.java.classLoader
            }
        }
        if (stopping || worker.isShutdown) {
            closeFrameDescriptors(data)
            sendReply(replyTo, requestId, Bundle().apply { putString(KEY_ERROR, "OCR 服务正在退出") })
            return true
        }
        val submitted = runCatching {
            worker.execute {
                val replyBundle = Bundle()
                try {
                    runRecognizeTask(data, replyBundle)
                } catch (t: Throwable) {
                    Log.e(TAG, "OCR worker failed", t)
                    replyBundle.putString(KEY_ERROR, t.message ?: t.javaClass.simpleName)
                } finally {
                    closeFrameDescriptors(data)
                }
                sendReply(replyTo, requestId, replyBundle)
            }
        }.isSuccess
        if (!submitted) {
            closeFrameDescriptors(data)
            sendReply(replyTo, requestId, Bundle().apply { putString(KEY_ERROR, "OCR 服务正在退出") })
        }
        return true
    }

    private fun runRecognizeTask(data: Bundle, replyBundle: Bundle) {
        val width = data.getInt(KEY_WIDTH, 0)
        val height = data.getInt(KEY_HEIGHT, 0)
        require(width > 0 && height > 0) { "无效的图像尺寸: ${width}x$height" }
        val expectedBytes = width.toLong() * height.toLong() * 4L
        require(expectedBytes in 1L..MAX_FRAME_BYTES) { "图像尺寸超出限制: $expectedBytes" }

        val detPath = data.getString(KEY_DET_PATH).orEmpty()
        val recPath = data.getString(KEY_REC_PATH).orEmpty()
        val recConfigPath = data.getString(KEY_REC_CONFIG_PATH).orEmpty()
        require(detPath.isNotEmpty() && recPath.isNotEmpty() && recConfigPath.isNotEmpty()) {
            "缺少模型路径参数"
        }

        val key = LoadedKey(
            detPath = detPath,
            recPath = recPath,
            recConfigPath = recConfigPath,
            detLimitSideLen = data.getInt(KEY_DET_LIMIT_SIDE_LEN, 1600),
            detThresh = data.getFloat(KEY_DET_THRESH, 0.2f),
            detBoxThresh = data.getFloat(KEY_DET_BOX_THRESH, 0.4f),
            detUnclipRatio = data.getFloat(KEY_DET_UNCLIP_RATIO, 1.4f),
            recMaxWidth = data.getInt(KEY_REC_MAX_WIDTH, 1344),
            recBatchSize = data.getInt(KEY_REC_BATCH_SIZE, 4),
            minBoxWidth = data.getInt(KEY_MIN_BOX_WIDTH, 10),
            minBoxHeight = data.getInt(KEY_MIN_BOX_HEIGHT, 8),
            numThreads = data.getInt(KEY_NUM_THREADS, 4).coerceAtLeast(1),
            useNnapi = data.getBoolean(KEY_USE_NNAPI, false),
            nnapiUseFp16 = data.getBoolean(KEY_NNAPI_FP16, false),
        )

        val rgbaBytes = readRgbaFrameFromBundle(data, expectedBytes.toInt())
        val engine = getOrCreateEngine(key)
        val result = runBlocking { engine.recognizeRgba(rgbaBytes, width, height) }

        val items = result.results
        val lefts = IntArray(items.size)
        val tops = IntArray(items.size)
        val rights = IntArray(items.size)
        val bottoms = IntArray(items.size)
        val confidences = FloatArray(items.size)
        val texts = ArrayList<String>(items.size)
        var validCount = 0

        for (item in items) {
            val trimmed = item.text.trim()
            if (trimmed.isEmpty()) continue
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
            confidences[validCount] = item.confidence
            texts.add(trimmed)
            validCount++
        }

        replyBundle.putIntArray(KEY_LEFTS, if (validCount == lefts.size) lefts else lefts.copyOf(validCount))
        replyBundle.putIntArray(KEY_TOPS, if (validCount == tops.size) tops else tops.copyOf(validCount))
        replyBundle.putIntArray(KEY_RIGHTS, if (validCount == rights.size) rights else rights.copyOf(validCount))
        replyBundle.putIntArray(KEY_BOTTOMS, if (validCount == bottoms.size) bottoms else bottoms.copyOf(validCount))
        replyBundle.putFloatArray(
            KEY_CONFIDENCES,
            if (validCount == confidences.size) confidences else confidences.copyOf(validCount),
        )
        replyBundle.putStringArrayList(KEY_TEXTS, texts)
        replyBundle.putLong(KEY_TOTAL_MS, result.totalTimeMs)
    }

    private fun readRgbaFrameFromBundle(data: Bundle, expectedBytes: Int): ByteArray {
        val bytes = ByteArray(expectedBytes)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            val shm = readParcelableCompat<SharedMemory>(data, KEY_FRAME_SHM)
            if (shm != null) {
                copySharedMemoryToBytes(shm, bytes)
                return bytes
            }
        }
        val pfd = readParcelableCompat<ParcelFileDescriptor>(data, KEY_FRAME_FD)
            ?: error("缺少共享图像数据")
        pfd.use { descriptor ->
            FileInputStream(descriptor.fileDescriptor).use { fis ->
                val mapped = fis.channel.map(FileChannel.MapMode.READ_ONLY, 0L, expectedBytes.toLong())
                mapped.get(bytes)
            }
        }
        return bytes
    }

    @RequiresApi(Build.VERSION_CODES.O_MR1)
    private fun copySharedMemoryToBytes(shm: SharedMemory, dst: ByteArray) {
        shm.use { mem ->
            require(mem.size >= dst.size) { "共享内存大小不足: ${mem.size} < ${dst.size}" }
            val buffer = mem.mapReadOnly()
            try {
                buffer.get(dst)
            } finally {
                SharedMemory.unmap(buffer)
            }
        }
    }

    private fun getOrCreateEngine(key: LoadedKey): PaddleOCR {
        ocr?.let { existing ->
            if (loadedKey == key) return existing
        }
        releaseOcr()

        runCatching { System.loadLibrary("opencv_java4") }
            .onFailure { Log.w(TAG, "System.loadLibrary(opencv_java4) warning", it) }

        check(OpenCVUtils.init(applicationContext)) { "OpenCV 初始化失败" }
        Core.setNumThreads(1)

        val paddleConfig = PaddleOCRConfig(
            detLimitSideLen = key.detLimitSideLen,
            detLimitType = DET_LIMIT_TYPE,
            detThresh = key.detThresh,
            detBoxThresh = key.detBoxThresh,
            detUnclipRatio = key.detUnclipRatio,
            recScoreThresh = 0.0f,
            recBatchSize = key.recBatchSize,
            recMaxWidth = key.recMaxWidth,
            minBoxWidth = key.minBoxWidth,
            minBoxHeight = key.minBoxHeight,
        )

        val created = if (key.useNnapi) {
            runCatching { createEngine(paddleConfig, key, useNnapi = true) }
                .getOrElse { createEngine(paddleConfig, key, useNnapi = false) }
        } else {
            createEngine(paddleConfig, key, useNnapi = false)
        }
        ocr = created
        loadedKey = key
        return created
    }

    private fun createEngine(
        paddleConfig: PaddleOCRConfig,
        key: LoadedKey,
        useNnapi: Boolean,
    ): PaddleOCR = runBlocking {
        PaddleOCR.create(
            context = applicationContext,
            config = paddleConfig,
            engineConfig = EngineConfig(
                numThreads = key.numThreads,
                useNnapi = useNnapi,
                nnapiCpuDisabled = true,
                nnapiUseFp16 = key.nnapiUseFp16,
            ),
            detModelAssetPath = key.detPath,
            recModelAssetPath = key.recPath,
            recConfigAssetPath = key.recConfigPath,
        )
    }

    private fun releaseOcr() {
        val current = ocr
        ocr = null
        loadedKey = null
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
        val msg = Message.obtain(null, MSG_RECOGNIZE, requestId, 0).apply {
            data = bundle
        }
        runCatching { replyTo.send(msg) }
    }

    companion object {
        private const val TAG = "OcrProcessService"
        private const val DET_LIMIT_TYPE = "max"
        private const val MAX_FRAME_BYTES = 64L * 1024L * 1024L

        const val MSG_RECOGNIZE = 1
        const val KEY_FRAME_SHM = "frameShm"
        const val KEY_FRAME_FD = "frameFd"
        const val KEY_WIDTH = "width"
        const val KEY_HEIGHT = "height"
        const val KEY_DET_PATH = "detPath"
        const val KEY_REC_PATH = "recPath"
        const val KEY_REC_CONFIG_PATH = "recConfigPath"
        const val KEY_DET_LIMIT_SIDE_LEN = "detLimitSideLen"
        const val KEY_DET_THRESH = "detThresh"
        const val KEY_DET_BOX_THRESH = "detBoxThresh"
        const val KEY_DET_UNCLIP_RATIO = "detUnclipRatio"
        const val KEY_REC_MAX_WIDTH = "recMaxWidth"
        const val KEY_REC_BATCH_SIZE = "recBatchSize"
        const val KEY_MIN_BOX_WIDTH = "minBoxWidth"
        const val KEY_MIN_BOX_HEIGHT = "minBoxHeight"
        const val KEY_NUM_THREADS = "numThreads"
        const val KEY_USE_NNAPI = "useNnapi"
        const val KEY_NNAPI_FP16 = "nnapiFp16"

        const val KEY_LEFTS = "lefts"
        const val KEY_TOPS = "tops"
        const val KEY_RIGHTS = "rights"
        const val KEY_BOTTOMS = "bottoms"
        const val KEY_CONFIDENCES = "confidences"
        const val KEY_TEXTS = "texts"
        const val KEY_TOTAL_MS = "totalMs"
        const val KEY_ERROR = "error"
    }
}
