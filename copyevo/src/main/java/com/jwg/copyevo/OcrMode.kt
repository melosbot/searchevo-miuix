package com.jwg.copyevo

/**
 * OCR mode presets balancing resolution, thread count, and latency.
 */
enum class OcrMode(
    val storageKey: String,
    val detLimitSideLen: Int,
    val recMaxWidth: Int,
    val numThreads: Int,
    val recBatchSize: Int,
    val minBoxWidth: Int,
    val minBoxHeight: Int,
) {
    NORMAL(storageKey = "normal", detLimitSideLen = 1600, recMaxWidth = 1344, numThreads = 4, recBatchSize = 4, minBoxWidth = 10, minBoxHeight = 8),
    FAST(storageKey = "fast", detLimitSideLen = 1280, recMaxWidth = 1024, numThreads = 6, recBatchSize = 6, minBoxWidth = 10, minBoxHeight = 8),
    DOCUMENT(storageKey = "document", detLimitSideLen = 1920, recMaxWidth = 1536, numThreads = 4, recBatchSize = 4, minBoxWidth = 0, minBoxHeight = 0),
    ;

    companion object {
        fun fromKey(key: String?, default: OcrMode = NORMAL): OcrMode =
            entries.firstOrNull { it.storageKey == key } ?: default
    }
}
