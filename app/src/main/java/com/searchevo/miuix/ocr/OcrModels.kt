package com.searchevo.miuix.ocr

import android.graphics.Rect

data class OcrTextBlock(
    val rect: Rect,
    val text: String,
    val confidence: Float,
)

data class OcrRecognitionOutput(
    val blocks: List<OcrTextBlock>,
    val totalMs: Long,
    val backendLabel: String,
)
