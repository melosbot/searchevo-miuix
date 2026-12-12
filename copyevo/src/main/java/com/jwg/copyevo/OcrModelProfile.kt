package com.jwg.copyevo

/**
 * Selects the detector/recognizer asset bundle independently from the OCR mode.
 * [LITE] uses PP-OCRv6 Tiny by default for lower memory and battery consumption.
 */
enum class OcrModelProfile(
    val storageKey: String,
    val detModelAssetPath: String,
    val recModelAssetPath: String,
    val recConfigAssetPath: String,
    val detThresh: Float,
    val detBoxThresh: Float,
    val detUnclipRatio: Float,
) {
    STANDARD(
        storageKey = "standard",
        detModelAssetPath = "models/det/inference.onnx",
        recModelAssetPath = "models/rec/inference.onnx",
        recConfigAssetPath = "models/rec/inference.yml",
        detThresh = 0.3f,
        detBoxThresh = 0.6f,
        detUnclipRatio = 1.5f,
    ),
    LITE(
        storageKey = "lite",
        detModelAssetPath = "models/lite/det/inference.onnx",
        recModelAssetPath = "models/lite/rec/inference.onnx",
        recConfigAssetPath = "models/lite/rec/inference.yml",
        detThresh = 0.2f,
        detBoxThresh = 0.4f,
        detUnclipRatio = 1.4f,
    ),
    ;

    companion object {
        fun fromKey(key: String?, default: OcrModelProfile = LITE): OcrModelProfile =
            entries.firstOrNull { it.storageKey == key } ?: default

        fun resolveAvailable(
            requested: OcrModelProfile,
            hasSmallModel: Boolean = BuildConfig.HAS_SMALL_MODEL,
        ): OcrModelProfile = when {
            requested == STANDARD && !hasSmallModel -> LITE
            else -> requested
        }
    }
}
