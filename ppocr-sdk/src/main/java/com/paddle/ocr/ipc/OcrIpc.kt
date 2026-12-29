package com.paddle.ocr.ipc

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.ParcelFileDescriptor
import android.os.SharedMemory
import android.system.OsConstants
import androidx.annotation.RequiresApi
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * Coordinates automatic native OCR session teardown after [delayMs] of idle time
 * while ensuring overlapping or back-to-back recognitions never release an active session.
 */
class OcrIdleReleaseController(
    private val scope: CoroutineScope,
    private val delayMs: Long = 10_000L,
    private val onIdleRelease: suspend (token: Long) -> Unit,
) {
    private val activeCount = AtomicInteger(0)
    private val seq = AtomicLong(0L)

    @Volatile
    private var pendingJob: Job? = null

    fun beginUse(): Long {
        pendingJob?.cancel()
        pendingJob = null
        activeCount.incrementAndGet()
        return seq.incrementAndGet()
    }

    fun isIdleAt(token: Long): Boolean = activeCount.get() == 0 && seq.get() == token

    fun endUse(token: Long) {
        val remaining = activeCount.updateAndGet { cur -> (cur - 1).coerceAtLeast(0) }
        if (remaining != 0) return
        pendingJob?.cancel()
        pendingJob = scope.launch {
            delay(delayMs)
            if (isIdleAt(token)) {
                onIdleRelease(token)
            }
        }
    }

    fun cancelAndBump() {
        pendingJob?.cancel()
        pendingJob = null
        seq.incrementAndGet()
    }
}

data class OcrProcessRequest(
    val detModelPath: String,
    val recModelPath: String,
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
    val useNnapi: Boolean = false,
    val nnapiUseFp16: Boolean = false,
)

data class OcrProcessBlock(
    val rect: Rect,
    val text: String,
    val confidence: Float,
)

data class OcrProcessResult(
    val blocks: List<OcrProcessBlock>,
    val totalMs: Long,
)

/**
 * Shared client managing binding to [OcrProcessService] in `:ocr`, transferring frames over
 * SharedMemory / FD, and automatically unbinding after [idleReleaseMs] of inactivity.
 */
class OcrProcessSession(
    private val idleReleaseMs: Long = 10_000L,
    private val bindTimeoutMs: Long = 10_000L,
    private val recognizeTimeoutMs: Long = 60_000L,
) {
    private val mutex = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var client: WorkerClient? = null

    private val _workerActive = MutableStateFlow(false)
    val workerActive: StateFlow<Boolean> = _workerActive.asStateFlow()

    private val idleController: OcrIdleReleaseController = OcrIdleReleaseController(
        scope = scope,
        delayMs = idleReleaseMs,
    ) { token ->
        mutex.withLock {
            // Re-check inside lock so a concurrent recognition that just began is never torn down.
            if (idleController.isIdleAt(token)) {
                closeClientLocked()
            }
        }
    }

    suspend fun recognize(
        context: Context,
        bitmap: Bitmap,
        request: OcrProcessRequest,
    ): OcrProcessResult {
        val token = idleController.beginUse()
        return withContext(Dispatchers.IO) {
            try {
                val appContext = context.applicationContext
                val reply = mutex.withLock {
                    val worker = ensureClientLocked(appContext)
                    try {
                        worker.recognize(appContext, bitmap, request)
                    } catch (t: Throwable) {
                        closeClientLocked()
                        throw t
                    }
                }
                reply.getString(OcrProcessService.KEY_ERROR)?.let { err -> error(err) }

                val lefts = reply.getIntArray(OcrProcessService.KEY_LEFTS) ?: IntArray(0)
                val tops = reply.getIntArray(OcrProcessService.KEY_TOPS) ?: IntArray(0)
                val rights = reply.getIntArray(OcrProcessService.KEY_RIGHTS) ?: IntArray(0)
                val bottoms = reply.getIntArray(OcrProcessService.KEY_BOTTOMS) ?: IntArray(0)
                val confidences = reply.getFloatArray(OcrProcessService.KEY_CONFIDENCES) ?: FloatArray(0)
                val texts = reply.getStringArrayList(OcrProcessService.KEY_TEXTS).orEmpty()
                val totalMs = reply.getLong(OcrProcessService.KEY_TOTAL_MS, 0L)

                val count = minOf(texts.size, lefts.size, tops.size, rights.size, bottoms.size)
                val blocks = ArrayList<OcrProcessBlock>(count)
                for (i in 0 until count) {
                    val text = texts[i]
                    if (text.isBlank()) continue
                    val conf = if (i < confidences.size) confidences[i] else 1.0f
                    blocks.add(
                        OcrProcessBlock(
                            rect = Rect(lefts[i], tops[i], rights[i], bottoms[i]),
                            text = text,
                            confidence = conf,
                        ),
                    )
                }
                OcrProcessResult(blocks = blocks, totalMs = totalMs)
            } finally {
                idleController.endUse(token)
            }
        }
    }

    suspend fun releaseNow() {
        idleController.cancelAndBump()
        mutex.withLock {
            closeClientLocked()
        }
    }

    fun trimMemory() {
        scope.launch {
            releaseNow()
        }
    }

    private fun ensureClientLocked(appContext: Context): WorkerClient {
        client?.takeIf { it.isAlive }?.let { return it }
        closeClientLocked()
        return WorkerClient(appContext).also {
            client = it
            _workerActive.value = true
        }
    }

    private fun closeClientLocked() {
        val current = client
        client = null
        current?.close()
        _workerActive.value = false
    }

    private inner class WorkerClient(private val appContext: Context) {

        private val nextRequestId = AtomicInteger(1)
        private val pendingReplies = ConcurrentHashMap<Int, CompletableDeferred<Bundle>>()
        private val connectedDeferred = CompletableDeferred<Messenger>()

        @Volatile
        private var closed = false

        @Volatile
        private var bound = false

        val isAlive: Boolean
            get() = !closed

        private val replyMessenger = Messenger(
            Handler(Looper.getMainLooper()) { msg ->
                pendingReplies.remove(msg.arg1)?.complete(Bundle(msg.data))
                true
            },
        )

        private val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                if (closed || service == null) {
                    connectedDeferred.completeExceptionally(IllegalStateException("OCR service cancelled"))
                    return
                }
                connectedDeferred.complete(Messenger(service))
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                failAll(IllegalStateException("OCR process disconnected"))
                _workerActive.value = false
            }

            override fun onBindingDied(name: ComponentName?) {
                failAll(IllegalStateException("OCR process terminated"))
                _workerActive.value = false
            }
        }

        init {
            val intent = Intent(appContext, OcrProcessService::class.java)
            val ok = appContext.bindService(intent, connection, Context.BIND_AUTO_CREATE)
            bound = ok
            if (!ok) {
                closed = true
                connectedDeferred.completeExceptionally(IllegalStateException("Unable to bind :ocr process"))
            }
        }

        suspend fun recognize(
            context: Context,
            bitmap: Bitmap,
            request: OcrProcessRequest,
        ): Bundle {
            val serviceMessenger = withTimeout(bindTimeoutMs) { connectedDeferred.await() }
            val width = bitmap.width
            val height = bitmap.height
            val argbBitmap = if (bitmap.config == Bitmap.Config.ARGB_8888) {
                bitmap
            } else {
                bitmap.copy(Bitmap.Config.ARGB_8888, false)
            }

            var shm: SharedMemory? = null
            var pfd: ParcelFileDescriptor? = null
            var tempFile: File? = null
            val requestId = nextRequestId.getAndIncrement()
            val replyDeferred = CompletableDeferred<Bundle>()
            pendingReplies[requestId] = replyDeferred

            try {
                val payload = Bundle().apply {
                    putInt(OcrProcessService.KEY_WIDTH, width)
                    putInt(OcrProcessService.KEY_HEIGHT, height)
                    putString(OcrProcessService.KEY_DET_PATH, request.detModelPath)
                    putString(OcrProcessService.KEY_REC_PATH, request.recModelPath)
                    putString(OcrProcessService.KEY_REC_CONFIG_PATH, request.recConfigPath)
                    putInt(OcrProcessService.KEY_DET_LIMIT_SIDE_LEN, request.detLimitSideLen)
                    putFloat(OcrProcessService.KEY_DET_THRESH, request.detThresh)
                    putFloat(OcrProcessService.KEY_DET_BOX_THRESH, request.detBoxThresh)
                    putFloat(OcrProcessService.KEY_DET_UNCLIP_RATIO, request.detUnclipRatio)
                    putInt(OcrProcessService.KEY_REC_MAX_WIDTH, request.recMaxWidth)
                    putInt(OcrProcessService.KEY_REC_BATCH_SIZE, request.recBatchSize)
                    putInt(OcrProcessService.KEY_MIN_BOX_WIDTH, request.minBoxWidth)
                    putInt(OcrProcessService.KEY_MIN_BOX_HEIGHT, request.minBoxHeight)
                    putInt(OcrProcessService.KEY_NUM_THREADS, request.numThreads)
                    putBoolean(OcrProcessService.KEY_USE_NNAPI, request.useNnapi)
                    putBoolean(OcrProcessService.KEY_NNAPI_FP16, request.nnapiUseFp16)
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                    val created = createSharedFrame(argbBitmap)
                    shm = created
                    payload.putParcelable(OcrProcessService.KEY_FRAME_SHM, created)
                } else {
                    val (file, descriptor) = createFdFrame(context, argbBitmap)
                    tempFile = file
                    pfd = descriptor
                    payload.putParcelable(OcrProcessService.KEY_FRAME_FD, descriptor)
                }

                val msg = Message.obtain(null, OcrProcessService.MSG_RECOGNIZE, requestId, 0).apply {
                    data = payload
                    replyTo = replyMessenger
                }
                serviceMessenger.send(msg)
                return withTimeout(recognizeTimeoutMs) { replyDeferred.await() }
            } catch (t: Throwable) {
                pendingReplies.remove(requestId)
                throw t
            } finally {
                if (argbBitmap !== bitmap && !argbBitmap.isRecycled) {
                    argbBitmap.recycle()
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                    runCatching { shm?.close() }
                }
                runCatching { pfd?.close() }
                runCatching { tempFile?.delete() }
            }
        }

        @RequiresApi(Build.VERSION_CODES.O_MR1)
        private fun createSharedFrame(bitmap: Bitmap): SharedMemory {
            val shm = SharedMemory.create("ppocr_frame", bitmap.byteCount)
            val buffer = shm.mapReadWrite()
            try {
                bitmap.copyPixelsToBuffer(buffer)
            } finally {
                SharedMemory.unmap(buffer)
            }
            shm.setProtect(OsConstants.PROT_READ)
            return shm
        }

        private fun createFdFrame(context: Context, bitmap: Bitmap): Pair<File, ParcelFileDescriptor> {
            val bytes = ByteArray(bitmap.byteCount)
            bitmap.copyPixelsToBuffer(ByteBuffer.wrap(bytes))
            val tmpFile = File.createTempFile("ppocr_frame_", ".bin", context.cacheDir)
            FileOutputStream(tmpFile).use { it.write(bytes) }
            val pfd = ParcelFileDescriptor.open(tmpFile, ParcelFileDescriptor.MODE_READ_ONLY)
            return tmpFile to pfd
        }

        private fun failAll(error: Throwable) {
            closed = true
            connectedDeferred.completeExceptionally(error)
            val iter = pendingReplies.entries.iterator()
            while (iter.hasNext()) {
                val entry = iter.next()
                iter.remove()
                entry.value.completeExceptionally(error)
            }
        }

        fun close() {
            failAll(IllegalStateException("OCR session released"))
            if (bound) {
                bound = false
                runCatching { appContext.unbindService(connection) }
            }
        }
    }
}
