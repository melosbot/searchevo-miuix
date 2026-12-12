package com.searchevo.miuix.ocr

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
import com.paddle.ocr.EngineConfig
import com.paddle.ocr.PaddleOCR
import com.paddle.ocr.PaddleOCRConfig
import com.paddle.ocr.util.OpenCVUtils
import com.searchevo.miuix.data.OcrModeOption
import com.searchevo.miuix.data.OcrModelProfileOption
import kotlinx.coroutines.runBlocking
import org.opencv.core.Core
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

/**
 * Isolated `:ocr` child process service hosting ONNX Runtime + OpenCV for local PP-OCRv6.
 * When unbound after idle timeout or low memory, releases native sessions and kills the `:ocr`
 * process so zero native memory pages linger in the main accessibility process.
 */
class PaddleOcrProcessService : Service() {

    private data class LoadedKey(
        val profile: OcrModelProfileOption,
        val mode: OcrModeOption,
        val detPath: String,
        val recPath: String,
        val recConfigPath: String,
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
            Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND)
            task.run()
        }, "searchevo-ocr-worker")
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
        if (stopping) {
            closeFrameDescriptors(data)
            sendReply(replyTo, requestId, Bundle().apply { putString(KEY_ERROR, "OCR 服务正在退出") })
            return true
        }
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
        return true
    }

    private fun runRecognizeTask(data: Bundle, replyBundle: Bundle) {
        val width = data.getInt(KEY_WIDTH, 0)
        val height = data.getInt(KEY_HEIGHT, 0)
        require(width > 0 && height > 0) { "无效的图像尺寸: ${width}x$height" }
        val expectedBytes = width.toLong() * height.toLong() * 4L
        require(expectedBytes in 1L..MAX_FRAME_BYTES) { "图像尺寸超出限制: $expectedBytes" }

        val profile = data.getString(KEY_PROFILE)
            ?.let { runCatching { OcrModelProfileOption.valueOf(it) }.getOrNull() }
            ?: OcrModelProfileOption.LITE
        val mode = data.getString(KEY_MODE)
            ?.let { runCatching { OcrModeOption.valueOf(it) }.getOrNull() }
            ?: OcrModeOption.NORMAL
        val detPath = data.getString(KEY_DET_PATH).orEmpty()
        val recPath = data.getString(KEY_REC_PATH).orEmpty()
        val recConfigPath = data.getString(KEY_REC_CONFIG_PATH).orEmpty()
        require(detPath.isNotEmpty() && recPath.isNotEmpty() && recConfigPath.isNotEmpty()) {
            "缺少模型路径参数"
        }

        val bitmap = decodeBitmapFromBundle(data, width, height, expectedBytes)
        val result = try {
            val engine = getOrCreateEngine(profile, mode, detPath, recPath, recConfigPath)
            runBlocking { engine.recognize(bitmap) }
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
        }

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
            ?: error("缺少共享图像数据")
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
            require(mem.size >= expectedBytes) { "共享内存大小不足: ${mem.size} < $expectedBytes" }
            val buffer = mem.mapReadOnly()
            try {
                bitmap.copyPixelsFromBuffer(buffer)
            } finally {
                SharedMemory.unmap(buffer)
            }
        }
    }

    private fun getOrCreateEngine(
        profile: OcrModelProfileOption,
        mode: OcrModeOption,
        detPath: String,
        recPath: String,
        recConfigPath: String,
    ): PaddleOCR {
        val wantKey = LoadedKey(profile, mode, detPath, recPath, recConfigPath)
        ocr?.let { existing ->
            if (loadedKey == wantKey) return existing
        }
        releaseOcr()

        runCatching { System.loadLibrary("opencv_java4") }
            .onFailure { Log.w(TAG, "System.loadLibrary(opencv_java4) warning", it) }

        check(OpenCVUtils.init(applicationContext)) { "OpenCV 初始化失败" }
        Core.setNumThreads(1)

        val paddleConfig = PaddleOCRConfig(
            detLimitSideLen = mode.detLimitSideLen,
            detLimitType = DET_LIMIT_TYPE,
            detThresh = profile.detThresh,
            detBoxThresh = profile.detBoxThresh,
            detUnclipRatio = profile.detUnclipRatio,
            recScoreThresh = 0.0f,
            recBatchSize = mode.recBatchSize,
            recMaxWidth = mode.recMaxWidth,
            minBoxWidth = mode.minBoxWidth,
            minBoxHeight = mode.minBoxHeight,
        )

        val created = runBlocking {
            PaddleOCR.create(
                context = applicationContext,
                config = paddleConfig,
                engineConfig = EngineConfig(
                    numThreads = mode.numThreads,
                    useNnapi = false,
                    nnapiCpuDisabled = true,
                    nnapiUseFp16 = false,
                ),
                detModelAssetPath = detPath,
                recModelAssetPath = recPath,
                recConfigAssetPath = recConfigPath,
            )
        }
        ocr = created
        loadedKey = wantKey
        return created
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
        private const val TAG = "PaddleOcrProcess"
        private const val DET_LIMIT_TYPE = "max"
        private const val MAX_FRAME_BYTES = 64L * 1024L * 1024L

        const val MSG_RECOGNIZE = 1
        const val KEY_FRAME_SHM = "frameShm"
        const val KEY_FRAME_FD = "frameFd"
        const val KEY_WIDTH = "width"
        const val KEY_HEIGHT = "height"
        const val KEY_PROFILE = "profile"
        const val KEY_MODE = "mode"
        const val KEY_DET_PATH = "detPath"
        const val KEY_REC_PATH = "recPath"
        const val KEY_REC_CONFIG_PATH = "recConfigPath"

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
