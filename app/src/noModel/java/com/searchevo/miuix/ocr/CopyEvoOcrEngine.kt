package com.searchevo.miuix.ocr

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.searchevo.miuix.data.OcrConfig
import com.searchevo.miuix.data.OcrModelProfileOption

/**
 * Lightweight stub for the `noModel` flavor (~5 MB APK without ONNX Runtime / OpenCV).
 * Offline recognition cleanly reports unavailability so online / CopyEVO / system engines handle OCR.
 */
object CopyEvoOcrEngine {

    fun setPendingScreenshot(bitmap: Bitmap) = OcrHandoff.setPendingScreenshot(bitmap)
    fun consumePendingScreenshot(): Bitmap? = OcrHandoff.consumePendingScreenshot()
    fun setPendingSystemBlocks(blocks: List<OcrTextBlock>) = OcrHandoff.setPendingSystemBlocks(blocks)
    fun consumePendingSystemBlocks(): List<OcrTextBlock>? = OcrHandoff.consumePendingSystemBlocks()

    fun isLocalEnginePackaged(): Boolean = false

    fun trimMemory() = Unit

    fun hasImportedModel(context: Context, profile: OcrModelProfileOption): Boolean = false

    fun isProfileAvailable(context: Context, profile: OcrModelProfileOption): Boolean = false

    fun resolveEffectiveProfile(
        context: Context,
        requested: OcrModelProfileOption,
    ): OcrModelProfileOption? = null

    fun modelStatusSummary(context: Context): String =
        "无模型版不含本地推理库（请用百度/讯飞在线 OCR、外接 CopyEVO 或系统直取）"

    suspend fun clearImportedModels(context: Context): Boolean = false

    suspend fun importModelsFromZip(context: Context, zipUri: Uri): Result<String> =
        Result.failure(IllegalStateException("无模型版不包含本地推理库，请安装 Tiny 版或 Tiny+Small 完整版"))

    suspend fun recognize(
        context: Context,
        bitmap: Bitmap,
        config: OcrConfig,
    ): OcrRecognitionOutput {
        error("当前为无模型精简版，请切换百度/讯飞在线 OCR、外接 CopyEVO 或系统无障碍识屏")
    }
}
