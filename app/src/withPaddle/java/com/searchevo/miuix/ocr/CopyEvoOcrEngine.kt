package com.searchevo.miuix.ocr

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.paddle.ocr.ipc.OcrProcessRequest
import com.paddle.ocr.ipc.OcrProcessSession
import com.searchevo.miuix.BuildConfig
import com.searchevo.miuix.data.OcrConfig
import com.searchevo.miuix.data.OcrModelProfileOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipInputStream

/**
 * Integrated PP-OCRv6 offline engine (ONNX Runtime + OpenCV) for tiny / full flavors.
 * Delegates `:ocr` process lifecycle and SharedMemory/FD IPC to [OcrProcessSession] in `:ppocr-sdk`.
 */
object CopyEvoOcrEngine {

    private data class ResolvedModelPaths(
        val effectiveProfile: OcrModelProfileOption,
        val detPath: String,
        val recPath: String,
        val recConfigPath: String,
        val fromExternalImport: Boolean,
    )

    private val session = OcrProcessSession()

    fun trimMemory() = session.trimMemory()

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
        session.releaseNow()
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
                session.releaseNow()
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
        val appContext = context.applicationContext
        val resolved = resolveModelPaths(appContext, config.modelProfile)
        val profile = resolved.effectiveProfile
        val mode = config.mode
        val result = session.recognize(
            context = appContext,
            bitmap = bitmap,
            request = OcrProcessRequest(
                detModelPath = resolved.detPath,
                recModelPath = resolved.recPath,
                recConfigPath = resolved.recConfigPath,
                detLimitSideLen = mode.detLimitSideLen,
                detThresh = profile.detThresh,
                detBoxThresh = profile.detBoxThresh,
                detUnclipRatio = profile.detUnclipRatio,
                recMaxWidth = mode.recMaxWidth,
                recBatchSize = mode.recBatchSize,
                minBoxWidth = mode.minBoxWidth,
                minBoxHeight = mode.minBoxHeight,
                numThreads = mode.numThreads,
            ),
        )
        val blocks = result.blocks.map { OcrTextBlock(it.rect, it.text, it.confidence) }
        val profileTag = if (profile == OcrModelProfileOption.LITE) "Tiny" else "Small"
        val srcTag = if (resolved.fromExternalImport) "外置" else "内置"
        return OcrRecognitionOutput(
            blocks = blocks,
            totalMs = result.totalMs,
            backendLabel = "独立进程 :ocr · ${mode.numThreads}线程 · $profileTag($srcTag)",
        )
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
}
