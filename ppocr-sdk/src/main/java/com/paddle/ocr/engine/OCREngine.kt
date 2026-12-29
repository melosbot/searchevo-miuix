// Copyright (c) 2026 PaddlePaddle Authors. All Rights Reserved.
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//     http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.

// Modified from PaddleOCR: filter crops, group recognition batches by width and report diagnostics.
package com.paddle.ocr.engine

import android.content.Context
import android.graphics.Bitmap
import com.paddle.ocr.EngineConfig
import com.paddle.ocr.PaddleOCRConfig
import com.paddle.ocr.model.ModelConfig
import com.paddle.ocr.model.OCRError
import com.paddle.ocr.model.OCRResult
import com.paddle.ocr.postprocess.BoxSorter
import com.paddle.ocr.postprocess.QuadTextCrop
import com.paddle.ocr.util.BitmapUtils
import kotlin.math.ceil

class OCREngine(
    context: Context,
    private val config: PaddleOCRConfig,
    engineConfig: EngineConfig,
    detModelAsset: String = "models/det/inference.onnx",
    recModelAsset: String = "models/rec/inference.onnx",
    recConfigAsset: String = "models/rec/inference.yml",
) {
    private data class RecognitionCrop(
        val boxIndex: Int,
        val crop: org.opencv.core.Mat,
        val estimatedRecWidth: Int,
    )

    private val ortManager = ORTSessionManager(context, engineConfig)
    private val detectionEngine: DetectionEngine
    private val recognitionEngine: RecognitionEngine
    val coldLoadTimeMs: Long get() = ortManager.coldLoadTimeMs

    init {
        val configured = try {
            ortManager.loadModels(detModelAsset, recModelAsset)
            val recModelConfig = ModelConfig.parse(context, recConfigAsset)
            recModelConfig
        } catch (t: Throwable) {
            ortManager.release()
            throw t
        }
        detectionEngine = DetectionEngine(ortManager, config)
        recognitionEngine = RecognitionEngine(ortManager, configured.characterList, config.recMaxWidth)
    }

    fun run(bitmap: Bitmap): OCREngineResult {
        val srcMat = BitmapUtils.bitmapToBGRMat(bitmap)
        return runWithOwnedMat(srcMat)
    }

    fun runRgba(rgbaBytes: ByteArray, width: Int, height: Int): OCREngineResult {
        val srcMat = BitmapUtils.rgbaBytesToBGRMat(rgbaBytes, width, height)
        return runWithOwnedMat(srcMat)
    }

    fun run(imageBytes: ByteArray): OCREngineResult {
        val srcMat = BitmapUtils.imdecodeBGR(imageBytes)
        if (srcMat.empty()) {
            srcMat.release()
            throw OCRError.InvalidImage()
        }
        return runWithOwnedMat(srcMat)
    }

    private fun runWithOwnedMat(srcMat: org.opencv.core.Mat): OCREngineResult {
        return try {
            run(srcMat)
        } finally {
            srcMat.release()
        }
    }

    private fun run(srcMat: org.opencv.core.Mat): OCREngineResult {
        val totalStart = System.currentTimeMillis()
        val detResult = detectionEngine.detect(srcMat)
        val boxes = detResult.boxes

        if (boxes.isEmpty()) {
            val elapsed = System.currentTimeMillis() - totalStart
            return OCREngineResult(
                results = emptyList(),
                detectionTimeMs = detResult.timeMs,
                recognitionTimeMs = 0,
                totalTimeMs = elapsed,
                lineCount = 0,
                detPreprocessMs = detResult.preprocessMs,
                detInferenceMs = detResult.inferenceMs,
                detPostprocessMs = detResult.postprocessMs,
                detInputShape = detResult.inputShape,
                detMapMax = detResult.mapMax,
                detMapMean = detResult.mapMean,
                coldLoadTimeMs = ortManager.coldLoadTimeMs,
            )
        }

        // 2. Sort boxes(并按最小尺寸过滤:过小框不送识别,省 rec)
        val sortedBoxes = BoxSorter.sortInReadingOrder(boxes).filter { box ->
            val pts = box.points
            val w = (pts.maxOf { it.x } - pts.minOf { it.x }).toInt()
            val h = (pts.maxOf { it.y } - pts.minOf { it.y }).toInt()
            w >= config.minBoxWidth && h >= config.minBoxHeight
        }

        // 3. Crop and recognize text regions
        var totalRecPreMs = 0L
        var totalRecInfMs = 0L
        var totalRecPostMs = 0L
        var totalRecMs = 0L
        val resultSlots = arrayOfNulls<OCRResult>(sortedBoxes.size)
        val recInputShapes = mutableListOf<List<Int>>()
        val perLineRecMs = mutableListOf<Long>()
        val batchSize = config.recBatchSize.coerceAtLeast(1)
        val recognitionCrops = mutableListOf<RecognitionCrop>()

        try {
            for (index in sortedBoxes.indices) {
                val crop = QuadTextCrop.crop(srcMat, sortedBoxes[index])
                if (crop.rows() > 0 && crop.cols() > 0) {
                    recognitionCrops.add(
                        RecognitionCrop(
                            boxIndex = index,
                            crop = crop,
                            estimatedRecWidth = estimateRecognitionWidth(crop),
                        )
                    )
                } else {
                    crop.release()
                }
            }

            val recognitionOrder = recognitionCrops.sortedWith(
                compareBy<RecognitionCrop> { it.estimatedRecWidth }.thenBy { it.boxIndex }
            )
            for (batch in packRecognitionBatches(recognitionOrder, batchSize)) {
                val batchCrops = batch.map { it.crop }
                if (batchCrops.isNotEmpty()) {
                    val batchResult = recognitionEngine.recognize(batchCrops)
                    totalRecPreMs += batchResult.preprocessMs
                    totalRecInfMs += batchResult.inferenceMs
                    totalRecPostMs += batchResult.postprocessMs
                    totalRecMs += batchResult.timeMs
                    recInputShapes.add(batchResult.inputShape)
                    if (batchSize == 1) {
                        perLineRecMs.add(batchResult.timeMs)
                    }

                    for (j in batchResult.texts.indices) {
                        val boxIdx = batch[j].boxIndex
                        val (text, confidence) = batchResult.texts[j]
                        if (confidence >= config.recScoreThresh) {
                            resultSlots[boxIdx] = OCRResult(
                                box = sortedBoxes[boxIdx],
                                text = text,
                                confidence = confidence,
                            )
                        }
                    }
                }
            }
        } finally {
            recognitionCrops.forEach { it.crop.release() }
        }

        val allResults = resultSlots.filterNotNull()
        val totalElapsed = System.currentTimeMillis() - totalStart
        val pipelineOverhead = totalElapsed - detResult.timeMs - totalRecMs

        return OCREngineResult(
            results = allResults,
            detectionTimeMs = detResult.timeMs,
            recognitionTimeMs = totalRecMs,
            totalTimeMs = totalElapsed,
            lineCount = allResults.size,
            detPreprocessMs = detResult.preprocessMs,
            detInferenceMs = detResult.inferenceMs,
            detPostprocessMs = detResult.postprocessMs,
            recPreprocessMs = totalRecPreMs,
            recInferenceMs = totalRecInfMs,
            recPostprocessMs = totalRecPostMs,
            pipelineOverheadMs = pipelineOverhead,
            coldLoadTimeMs = ortManager.coldLoadTimeMs,
            detInputShape = detResult.inputShape,
            recInputShapes = recInputShapes,
            perLineRecMs = perLineRecMs,
            detMapMax = detResult.mapMax,
            detMapMean = detResult.mapMean,
        )
    }

    fun release() {
        ortManager.release()
    }

    /**
     * 在宽度升序的基础上按 padded 像素预算动态打包:
     * - 预算 = batchSize × recMaxWidth,与原固定批量的最坏 padded 像素量持平,不会放大单批开销;
     * - 窄行(运行最大宽 ≤ recMaxWidth/4)允许合并到 2×batchSize,减少 NNAPI 提交次数;
     * - 宽行批量上限保持 batchSize 不变。
     */
    private fun packRecognitionBatches(
        ordered: List<RecognitionCrop>,
        batchSize: Int,
    ): List<List<RecognitionCrop>> {
        if (ordered.isEmpty()) return emptyList()
        val baseBatch = batchSize.coerceIn(1, 16)
        val budget = baseBatch.toLong() * config.recMaxWidth.coerceAtLeast(1)
        val batches = mutableListOf<List<RecognitionCrop>>()
        var current = mutableListOf<RecognitionCrop>()
        var currentMax = 0L
        for (crop in ordered) {
            val width = crop.estimatedRecWidth.toLong().coerceAtLeast(1)
            val nextMax = maxOf(currentMax, width)
            val cap = if (nextMax * 4 <= budget) baseBatch * 2 else baseBatch
            if (current.isNotEmpty() &&
                (current.size >= cap || nextMax * (current.size + 1) > budget)
            ) {
                batches.add(current)
                current = mutableListOf()
                currentMax = 0L
            }
            current.add(crop)
            currentMax = maxOf(currentMax, width)
        }
        if (current.isNotEmpty()) batches.add(current)
        return batches
    }

    private fun estimateRecognitionWidth(crop: org.opencv.core.Mat): Int {
        val h = crop.rows()
        val w = crop.cols()
        if (h <= 0 || w <= 0) return 1
        return ceil(48.0 * w / h).toInt().coerceAtMost(config.recMaxWidth)
    }
}
