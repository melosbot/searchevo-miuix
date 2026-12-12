package com.jwg.copyevo.ocr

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
import com.jwg.copyevo.AppSettings
import com.jwg.copyevo.logging.FileLog
import com.jwg.copyevo.model.CopyNode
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
 * Low-power OCR client delegating inference to [CopyEvoOcrProcessService] in `:ocr`,
 * automatically unbinding and killing `:ocr` after 10 seconds of inactivity.
 */
object PaddleOcrEngine {
    private const val TAG = "PaddleOcrEngine"
    private const val IDLE_RELEASE_MS = 10_000L
    private const val BIND_TIMEOUT_MS = 10_000L
    private const val DETECT_TIMEOUT_MS = 60_000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private val activeCount = AtomicInteger(0)
    private val seq = AtomicLong(0L)

    @Volatile
    private var idleJob: Job? = null

    @Volatile
    private var client: OcrWorkerClient? = null

    private val _workerActive = MutableStateFlow(false)
    val workerActive: StateFlow<Boolean> = _workerActive.asStateFlow()

    suspend fun detect(context: Context, bitmap: Bitmap): ArrayList<CopyNode> {
        val token = beginUse()
        return withContext(Dispatchers.IO) {
            try {
                val appContext = context.applicationContext
                val profile = AppSettings.getOcrModelProfile(appContext)
                val mode = AppSettings.getOcrMode(appContext)
                val fp16 = AppSettings.isExperimentalSpeedEnabled(appContext)
                FileLog.i(TAG, "detect start bitmap=${bitmap.width}x${bitmap.height}, profile=$profile, mode=$mode")

                val reply = mutex.withLock {
                    val worker = ensureClientLocked(appContext)
                    try {
                        worker.detect(appContext, bitmap, profile.storageKey, mode.storageKey, fp16)
                    } catch (t: Throwable) {
                        closeClientLocked()
                        throw t
                    }
                }
                reply.getString(CopyEvoOcrProcessService.KEY_ERROR)?.let { err ->
                    error(err)
                }

                val lefts = reply.getIntArray(CopyEvoOcrProcessService.KEY_LEFTS) ?: IntArray(0)
                val tops = reply.getIntArray(CopyEvoOcrProcessService.KEY_TOPS) ?: IntArray(0)
                val rights = reply.getIntArray(CopyEvoOcrProcessService.KEY_RIGHTS) ?: IntArray(0)
                val bottoms = reply.getIntArray(CopyEvoOcrProcessService.KEY_BOTTOMS) ?: IntArray(0)
                val texts = reply.getStringArrayList(CopyEvoOcrProcessService.KEY_TEXTS).orEmpty()
                val totalMs = reply.getLong(CopyEvoOcrProcessService.KEY_TOTAL_MS, 0L)

                val count = minOf(texts.size, lefts.size, tops.size, rights.size, bottoms.size)
                val nodes = ArrayList<CopyNode>(count)
                for (i in 0 until count) {
                    val text = texts[i]
                    if (text.isBlank()) continue
                    nodes.add(CopyNode(Rect(lefts[i], tops[i], rights[i], bottoms[i]), text))
                }
                FileLog.i(TAG, "detect done nodes=${nodes.size}, totalMs=$totalMs")
                nodes
            } finally {
                endUse(token)
            }
        }
    }

    suspend fun releaseNow() {
        idleJob?.cancel()
        idleJob = null
        seq.incrementAndGet()
        mutex.withLock {
            closeClientLocked()
        }
    }

    fun trimMemory() {
        scope.launch {
            releaseNow()
        }
    }

    private fun beginUse(): Long {
        idleJob?.cancel()
        idleJob = null
        activeCount.incrementAndGet()
        return seq.incrementAndGet()
    }

    private fun endUse(token: Long) {
        val remaining = activeCount.updateAndGet { cur -> (cur - 1).coerceAtLeast(0) }
        if (remaining != 0) return
        idleJob?.cancel()
        idleJob = scope.launch {
            delay(IDLE_RELEASE_MS)
            if (activeCount.get() == 0 && seq.get() == token) {
                mutex.withLock {
                    if (activeCount.get() == 0 && seq.get() == token) {
                        closeClientLocked()
                    }
                }
            }
        }
    }

    private fun ensureClientLocked(appContext: Context): OcrWorkerClient {
        client?.takeIf { it.isAlive }?.let { return it }
        closeClientLocked()
        return OcrWorkerClient(appContext).also {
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

    private class OcrWorkerClient(private val appContext: Context) {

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
                val deferred = pendingReplies.remove(msg.arg1)
                deferred?.complete(Bundle(msg.data))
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
            val intent = Intent(appContext, CopyEvoOcrProcessService::class.java)
            val ok = appContext.bindService(intent, connection, Context.BIND_AUTO_CREATE)
            bound = ok
            if (!ok) {
                closed = true
                connectedDeferred.completeExceptionally(IllegalStateException("Unable to bind :ocr process"))
            }
        }

        suspend fun detect(
            context: Context,
            bitmap: Bitmap,
            profileKey: String,
            modeKey: String,
            fp16: Boolean,
        ): Bundle {
            val serviceMessenger = withTimeout(BIND_TIMEOUT_MS) { connectedDeferred.await() }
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
                    putInt(CopyEvoOcrProcessService.KEY_WIDTH, bitmap.width)
                    putInt(CopyEvoOcrProcessService.KEY_HEIGHT, bitmap.height)
                    putString(CopyEvoOcrProcessService.KEY_PROFILE, profileKey)
                    putString(CopyEvoOcrProcessService.KEY_MODE, modeKey)
                    putBoolean(CopyEvoOcrProcessService.KEY_FP16, fp16)
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                    val mem = createSharedFrame(argbBitmap)
                    shm = mem
                    payload.putParcelable(CopyEvoOcrProcessService.KEY_FRAME_SHM, mem)
                } else {
                    val (file, fd) = createFdFrame(context, argbBitmap)
                    tempFile = file
                    pfd = fd
                    payload.putParcelable(CopyEvoOcrProcessService.KEY_FRAME_FD, fd)
                }

                val msg = Message.obtain(null, CopyEvoOcrProcessService.MSG_DETECT, requestId, 0).apply {
                    data = payload
                    replyTo = replyMessenger
                }
                serviceMessenger.send(msg)
                return withTimeout(DETECT_TIMEOUT_MS) { replyDeferred.await() }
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
            val shm = SharedMemory.create("copyevo_ocr_frame", bitmap.byteCount)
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
            val tmpFile = File.createTempFile("copyevo_frame_", ".bin", context.cacheDir)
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
            failAll(IllegalStateException("OCR worker unbound"))
            if (bound) {
                bound = false
                runCatching { appContext.unbindService(connection) }
            }
        }
    }
}
