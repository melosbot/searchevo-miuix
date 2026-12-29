package com.jwg.copyevo.ocr

import android.content.Context
import android.graphics.Bitmap
import com.jwg.copyevo.AppSettings
import com.jwg.copyevo.OcrModelProfile
import com.jwg.copyevo.logging.FileLog
import com.jwg.copyevo.model.CopyNode
import com.paddle.ocr.ipc.OcrProcessRequest
import com.paddle.ocr.ipc.OcrProcessSession
import kotlinx.coroutines.flow.StateFlow

/**
 * Low-power OCR client delegating inference to the shared [com.paddle.ocr.ipc.OcrProcessService]
 * in `:ppocr-sdk`, automatically unbinding and killing `:ocr` after 10 seconds of inactivity.
 */
object PaddleOcrEngine {
    private const val TAG = "PaddleOcrEngine"

    private val session = OcrProcessSession()
    val workerActive: StateFlow<Boolean> = session.workerActive

    suspend fun detect(context: Context, bitmap: Bitmap): ArrayList<CopyNode> {
        val appContext = context.applicationContext
        val profile = OcrModelProfile.resolveAvailable(AppSettings.getOcrModelProfile(appContext))
        val mode = AppSettings.getOcrMode(appContext)
        val fp16 = AppSettings.isExperimentalSpeedEnabled(appContext)
        FileLog.i(TAG, "detect start bitmap=${bitmap.width}x${bitmap.height}, profile=$profile, mode=$mode")

        val result = session.recognize(
            context = appContext,
            bitmap = bitmap,
            request = OcrProcessRequest(
                detModelPath = profile.detModelAssetPath,
                recModelPath = profile.recModelAssetPath,
                recConfigPath = profile.recConfigAssetPath,
                detLimitSideLen = mode.detLimitSideLen,
                detThresh = profile.detThresh,
                detBoxThresh = profile.detBoxThresh,
                detUnclipRatio = profile.detUnclipRatio,
                recMaxWidth = mode.recMaxWidth,
                recBatchSize = mode.recBatchSize,
                minBoxWidth = mode.minBoxWidth,
                minBoxHeight = mode.minBoxHeight,
                numThreads = mode.numThreads,
                useNnapi = fp16,
                nnapiUseFp16 = fp16,
            ),
        )
        val nodes = ArrayList<CopyNode>(result.blocks.size)
        for (block in result.blocks) {
            nodes.add(CopyNode(block.rect, block.text))
        }
        FileLog.i(TAG, "detect done nodes=${nodes.size}, totalMs=${result.totalMs}")
        return nodes
    }

    suspend fun releaseNow() = session.releaseNow()

    fun trimMemory() = session.trimMemory()
}
