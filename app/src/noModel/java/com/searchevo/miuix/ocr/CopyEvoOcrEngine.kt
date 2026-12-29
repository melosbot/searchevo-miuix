package com.searchevo.miuix.ocr

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.searchevo.miuix.data.OcrConfig
import com.searchevo.miuix.data.OcrModelProfileOption

/**
 * Lightweight stub for the `noModel` flavor (~5 MB APK without ONNX Runtime / OpenCV).
 * Offline recognition cleanly reports unavailability so online / CopyEVO engines handle OCR.
 */
object CopyEvoOcrEngine {

    fun isLocalEnginePackaged(): Boolean = false

    fun trimMemory() = Unit

    fun hasImportedModel(context: Context, profile: OcrModelProfileOption): Boolean = false

    fun isProfileAvailable(context: Context, profile: OcrModelProfileOption): Boolean = false

    fun resolveEffectiveProfile(
        context: Context,
        requested: OcrModelProfileOption,
    ): OcrModelProfileOption? = null

    fun modelStatusSummary(context: Context): String =
        "无模型版不含本地推理库（请选择在线 OCR 或 CopyEVO 插件）"

    suspend fun clearImportedModels(context: Context): Boolean = false

    suspend fun importModelsFromZip(context: Context, zipUri: Uri): Result<String> =
        Result.failure(IllegalStateException("无模型版不包含本地推理库，请安装 Tiny 版或 Tiny+Small 完整版"))

    suspend fun recognize(
        context: Context,
        bitmap: Bitmap,
        config: OcrConfig,
    ): OcrRecognitionOutput {
        error("无模型版不支持离线识字，请选择并配置在线 OCR 引擎")
    }
}
