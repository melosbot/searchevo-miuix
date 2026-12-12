package com.searchevo.miuix.ocr

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.graphics.Bitmap
import android.graphics.Rect
import android.net.Uri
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
import com.searchevo.miuix.BuildConfig
import com.searchevo.miuix.data.OcrConfig
import com.searchevo.miuix.data.OcrModeOption
import com.searchevo.miuix.data.OcrModelProfileOption
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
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
import java.util.zip.ZipInputStream

/**
 * Integrated PP-OCRv6 offline engine (ONNX Runtime + OpenCV) for tiny / full flavors.
 *
 * Uses pure CPU NEON multi-threading (NNAPI FP16 overflows dynamic DBNet/CRNN tensors on many SoCs),
 * supports external `.zip` model import to `filesDir/ocr_models/`, and releases native sessions
 * automatically after 10s of inactivity.
 */
object CopyEvoOcrEngine {

    private const val TAG = "CopyEvoOcrEngine"
    private const val IDLE_RELEASE_MS = 10_000L
    private const val IPC_BIND_TIMEOUT_MS = 10_000L
    private const val IPC_RECOGNIZE_TIMEOUT_MS = 60_000L

    private data class ResolvedModelPaths(
        val effectiveProfile: OcrModelProfileOption,
        val detPath: String,
        val recPath: String,
        val recConfigPath: String,
        val fromExternalImport: Boolean,
    )

    private val mutex = Mutex()
    private val idleScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var appContextRef: Context? = null

    @Volatile
    private var processClient: OcrProcessClient? = null

    private val idleController = OcrIdleReleaseController(
        scope = idleScope,
        delayMs = IDLE_RELEASE_MS,
    ) {
        mutex.withLock {
            closeClientLocked()
        }
    }

    fun trimMemory() {
        idleScope.launch {
            releaseSessionNow()
        }
    }

    fun setPendingScreenshot(bitmap: Bitmap) = OcrHandoff.setPendingScreenshot(bitmap)
    fun consumePendingScreenshot(): Bitmap? = OcrHandoff.consumePendingScreenshot()
    fun setPendingSystemBlocks(blocks: List<OcrTextBlock>) = OcrHandoff.setPendingSystemBlocks(blocks)
    fun consumePendingSystemBlocks(): List<OcrTextBlock>? = OcrHandoff.consumePendingSystemBlocks()

    fun isLocalEnginePackaged(): Boolean = true

    fun hasImportedModel(context: Context, profile: OcrModelProfileOption): Boolean {
        val dir = importedDir(context, profile)
        return listOf("det/inference.onnx", "rec/inference.onnx", "rec/inference.yml")
            .all { File(dir, it).let { f -> f.isFile && f.length() > 0L } }
    }

    fun isProfileAvailable(context: Context, profile: OcrModelProfileOption): Boolean {
        if (hasImportedModel(context, profile)) return true
        return when (profile) {
            OcrModelProfileOption.LITE -> BuildConfig.HAS_TINY_MODEL
            OcrModelProfileOption.STANDARD -> BuildConfig.HAS_SMALL_MODEL
        }
    }

    fun resolveEffectiveProfile(
        context: Context,
        requested: OcrModelProfileOption,
    ): OcrModelProfileOption? = when {
        isProfileAvailable(context, requested) -> requested
        requested == OcrModelProfileOption.STANDARD && isProfileAvailable(context, OcrModelProfileOption.LITE) ->
            OcrModelProfileOption.LITE
        else -> null
    }

    fun modelStatusSummary(context: Context): String {
        val tinyState = when {
            hasImportedModel(context, OcrModelProfileOption.LITE) -> "Tiny(外置)"
            BuildConfig.HAS_TINY_MODEL -> "Tiny(内置)"
            else -> null
        }
        val smallState = when {
            hasImportedModel(context, OcrModelProfileOption.STANDARD) -> "Small(外置)"
            BuildConfig.HAS_SMALL_MODEL -> "Small(内置)"
            else -> "Small(未导入，可导入 .zip)"
        }
        return listOfNotNull(tinyState, smallState).joinToString(" · ")
    }

    suspend fun clearImportedModels(context: Context): Boolean = withContext(Dispatchers.IO) {
        releaseSessionNow()
        File(context.filesDir, "ocr_models").deleteRecursively()
    }

    suspend fun importModelsFromZip(context: Context, zipUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val tmpRoot = File(context.cacheDir, "ocr_zip_import_${System.currentTimeMillis()}").apply {
                deleteRecursively()
                mkdirs()
            }
            try {
                val importedNames = extractTriplets(context, zipUri, tmpRoot)
                if (importedNames.isEmpty()) {
                    error("压缩包中未检测到完整模型（需包含 det/inference.onnx、rec/inference.onnx、rec/inference.yml 或 lite/ 子目录）")
                }
                releaseSessionNow()
                "已导入 ${importedNames.joinToString(" + ")} 模型"
            } finally {
                tmpRoot.deleteRecursively()
            }
        }
    }

    suspend fun recognize(
        context: Context,
        bitmap: Bitmap,
        config: OcrConfig,
    ): OcrRecognitionOutput {
        val token = idleController.beginUse()
        return withContext(Dispatchers.IO) {
            try {
                val appContext = context.applicationContext.also { appContextRef = it }
                val resolved = resolveModelPaths(appContext, config.modelProfile)
                val reply = mutex.withLock {
                    val client = ensureClientLocked(appContext)
                    try {
                        client.recognize(appContext, bitmap, resolved, config.mode)
                    } catch (t: Throwable) {
                        closeClientLocked()
                        throw t
                    }
                }
                reply.getString(PaddleOcrProcessService.KEY_ERROR)?.let { err ->
                    error(err)
                }

                val lefts = reply.getIntArray(PaddleOcrProcessService.KEY_LEFTS) ?: IntArray(0)
                val tops = reply.getIntArray(PaddleOcrProcessService.KEY_TOPS) ?: IntArray(0)
                val rights = reply.getIntArray(PaddleOcrProcessService.KEY_RIGHTS) ?: IntArray(0)
                val bottoms = reply.getIntArray(PaddleOcrProcessService.KEY_BOTTOMS) ?: IntArray(0)
                val confidences = reply.getFloatArray(PaddleOcrProcessService.KEY_CONFIDENCES) ?: FloatArray(0)
                val texts = reply.getStringArrayList(PaddleOcrProcessService.KEY_TEXTS).orEmpty()
                val totalMs = reply.getLong(PaddleOcrProcessService.KEY_TOTAL_MS, 0L)

                val count = minOf(texts.size, lefts.size, tops.size, rights.size, bottoms.size)
                val blocks = ArrayList<OcrTextBlock>(count)
                for (i in 0 until count) {
                    val conf = if (i < confidences.size) confidences[i] else 1.0f
                    blocks.add(
                        OcrTextBlock(
                            rect = Rect(lefts[i], tops[i], rights[i], bottoms[i]),
                            text = texts[i],
                            confidence = conf,
                        ),
                    )
                }
                val profileTag = if (resolved.effectiveProfile == OcrModelProfileOption.LITE) "Tiny" else "Small"
                val srcTag = if (resolved.fromExternalImport) "外置" else "内置"
                OcrRecognitionOutput(
                    blocks = blocks,
                    totalMs = totalMs,
                    backendLabel = "独立进程 :ocr · ${config.mode.numThreads}线程 · $profileTag($srcTag)",
                )
            } finally {
                idleController.endUse(token)
            }
        }
    }

    private suspend fun releaseSessionNow() {
        idleController.cancelAndBump()
        mutex.withLock {
            closeClientLocked()
        }
    }

    private fun ensureClientLocked(appContext: Context): OcrProcessClient {
        processClient?.takeIf { it.isAlive }?.let { return it }
        closeClientLocked()
        return OcrProcessClient(appContext).also { processClient = it }
    }

    private fun closeClientLocked() {
        val current = processClient
        processClient = null
        current?.close()
    }

    private fun importedDir(context: Context, profile: OcrModelProfileOption): File {
        val sub = if (profile == OcrModelProfileOption.LITE) "lite" else "small"
        return File(File(context.filesDir, "ocr_models"), sub)
    }

    private fun resolveModelPaths(
        context: Context,
        requested: OcrModelProfileOption,
    ): ResolvedModelPaths {
        val effective = resolveEffectiveProfile(context, requested)
            ?: error("未找到可用的本地 PP-OCRv6 模型，请在设置中导入模型或切换在线 OCR")
        if (hasImportedModel(context, effective)) {
            val dir = importedDir(context, effective)
            return ResolvedModelPaths(
                effectiveProfile = effective,
                detPath = File(dir, "det/inference.onnx").absolutePath,
                recPath = File(dir, "rec/inference.onnx").absolutePath,
                recConfigPath = File(dir, "rec/inference.yml").absolutePath,
                fromExternalImport = true,
            )
        }
        return ResolvedModelPaths(
            effectiveProfile = effective,
            detPath = effective.detModelAssetPath,
            recPath = effective.recModelAssetPath,
            recConfigPath = effective.recConfigAssetPath,
            fromExternalImport = false,
        )
    }

    private fun extractTriplets(context: Context, zipUri: Uri, tmpRoot: File): List<String> {
        val liteMap = HashMap<String, File>()
        val smallMap = HashMap<String, File>()
        context.contentResolver.openInputStream(zipUri)?.use { raw ->
            ZipInputStream(raw.buffered()).use { zis ->
                val buf = ByteArray(16 * 1024)
                while (true) {
                    val entry = zis.nextEntry ?: break
                    if (entry.isDirectory) {
                        zis.closeEntry()
                        continue
                    }
                    val norm = entry.name.replace('\\', '/').trimStart('/')
                    if (norm.contains("..") || norm.startsWith("__MACOSX/", ignoreCase = true)) {
                        zis.closeEntry()
                        continue
                    }
                    val lower = norm.lowercase()
                    val (targetMap, relPath, bucket) = when {
                        lower == "lite/det/inference.onnx" || lower.endsWith("/lite/det/inference.onnx") ->
                            Triple(liteMap, "det/inference.onnx", "lite")
                        lower == "lite/rec/inference.onnx" || lower.endsWith("/lite/rec/inference.onnx") ->
                            Triple(liteMap, "rec/inference.onnx", "lite")
                        lower == "lite/rec/inference.yml" || lower.endsWith("/lite/rec/inference.yml") ->
                            Triple(liteMap, "rec/inference.yml", "lite")
                        lower == "det/inference.onnx" || (lower.endsWith("/det/inference.onnx") && !lower.contains("/lite/")) ->
                            Triple(smallMap, "det/inference.onnx", "small")
                        lower == "rec/inference.onnx" || (lower.endsWith("/rec/inference.onnx") && !lower.contains("/lite/")) ->
                            Triple(smallMap, "rec/inference.onnx", "small")
                        lower == "rec/inference.yml" || (lower.endsWith("/rec/inference.yml") && !lower.contains("/lite/")) ->
                            Triple(smallMap, "rec/inference.yml", "small")
                        else -> Triple(null, "", "")
                    }
                    if (targetMap != null) {
                        val outFile = File(File(tmpRoot, bucket), relPath).apply { parentFile?.mkdirs() }
                        outFile.outputStream().use { out ->
                            while (true) {
                                val read = zis.read(buf)
                                if (read <= 0) break
                                out.write(buf, 0, read)
                            }
                        }
                        if (outFile.length() > 0L) {
                            targetMap[relPath] = outFile
                        }
                    }
                    zis.closeEntry()
                }
            }
        } ?: error("无法读取选中的压缩包文件")

        val imported = mutableListOf<String>()
        val required = listOf("det/inference.onnx", "rec/inference.onnx", "rec/inference.yml")
        if (required.all { it in liteMap }) {
            commitTriplet(liteMap, importedDir(context, OcrModelProfileOption.LITE))
            imported += "PP-OCRv6 Tiny"
        }
        if (required.all { it in smallMap }) {
            commitTriplet(smallMap, importedDir(context, OcrModelProfileOption.STANDARD))
            imported += "PP-OCRv6 Small"
        }
        return imported
    }

    private fun commitTriplet(files: Map<String, File>, destDir: File) {
        destDir.deleteRecursively()
        destDir.mkdirs()
        for ((rel, src) in files) {
            val dst = File(destDir, rel).apply { parentFile?.mkdirs() }
            src.copyTo(dst, overwrite = true)
        }
    }

    private class OcrProcessClient(private val appContext: Context) {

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
                    connectedDeferred.completeExceptionally(IllegalStateException("OCR 服务连接已取消"))
                    return
                }
                connectedDeferred.complete(Messenger(service))
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                failAll(IllegalStateException("OCR 进程已断开"))
            }

            override fun onBindingDied(name: ComponentName?) {
                failAll(IllegalStateException("OCR 进程已终止"))
            }
        }

        init {
            val intent = Intent(appContext, PaddleOcrProcessService::class.java)
            val ok = appContext.bindService(intent, connection, Context.BIND_AUTO_CREATE)
            bound = ok
            if (!ok) {
                closed = true
                connectedDeferred.completeExceptionally(IllegalStateException("无法启动 :ocr 识别进程"))
            }
        }

        suspend fun recognize(
            context: Context,
            bitmap: Bitmap,
            resolved: ResolvedModelPaths,
            mode: OcrModeOption,
        ): Bundle {
            val serviceMessenger = withTimeout(IPC_BIND_TIMEOUT_MS) { connectedDeferred.await() }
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
                    putInt(PaddleOcrProcessService.KEY_WIDTH, width)
                    putInt(PaddleOcrProcessService.KEY_HEIGHT, height)
                    putString(PaddleOcrProcessService.KEY_PROFILE, resolved.effectiveProfile.name)
                    putString(PaddleOcrProcessService.KEY_MODE, mode.name)
                    putString(PaddleOcrProcessService.KEY_DET_PATH, resolved.detPath)
                    putString(PaddleOcrProcessService.KEY_REC_PATH, resolved.recPath)
                    putString(PaddleOcrProcessService.KEY_REC_CONFIG_PATH, resolved.recConfigPath)
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                    val created = createSharedFrame(argbBitmap)
                    shm = created
                    payload.putParcelable(PaddleOcrProcessService.KEY_FRAME_SHM, created)
                } else {
                    val (file, descriptor) = createFdFrame(context, argbBitmap)
                    tempFile = file
                    pfd = descriptor
                    payload.putParcelable(PaddleOcrProcessService.KEY_FRAME_FD, descriptor)
                }

                val msg = Message.obtain(null, PaddleOcrProcessService.MSG_RECOGNIZE, requestId, 0).apply {
                    data = payload
                    replyTo = replyMessenger
                }
                serviceMessenger.send(msg)
                return withTimeout(IPC_RECOGNIZE_TIMEOUT_MS) { replyDeferred.await() }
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
            val byteCount = bitmap.byteCount
            val shm = SharedMemory.create("evo_ocr_frame", byteCount)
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
            val tmpFile = File.createTempFile("evo_ocr_frame_", ".bin", context.cacheDir)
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
            failAll(IllegalStateException("OCR 会话已释放"))
            if (bound) {
                bound = false
                runCatching { appContext.unbindService(connection) }
            }
        }
    }
}
