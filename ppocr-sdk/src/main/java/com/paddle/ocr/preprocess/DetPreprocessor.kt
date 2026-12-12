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

// Modified from PaddleOCR: normalize detection input directly into the tensor buffer.
package com.paddle.ocr.preprocess

import android.graphics.Bitmap
import com.paddle.ocr.util.BitmapUtils
import com.paddle.ocr.util.ImageUtils
import org.opencv.core.Mat

data class DetPreprocessResult(
    val tensorData: FloatArray,
    val shape: LongArray,
    val originalH: Int,
    val originalW: Int,
)

object DetPreprocessor {
    private const val INV_255 = 1.0f / 255.0f
    private val mean = floatArrayOf(0.485f, 0.456f, 0.406f)
    private val invStd = floatArrayOf(1.0f / 0.229f, 1.0f / 0.224f, 1.0f / 0.225f)

    fun preprocess(
        bitmap: Bitmap,
        limitSideLen: Int,
        limitType: String,
        maxSideLimit: Int,
        imgMode: String,
    ): DetPreprocessResult {
        val src = BitmapUtils.bitmapToBGRMat(bitmap)
        return try {
            preprocess(src, limitSideLen, limitType, maxSideLimit, imgMode)
        } finally {
            src.release()
        }
    }

    fun preprocess(
        src: Mat,
        limitSideLen: Int,
        limitType: String,
        maxSideLimit: Int,
        imgMode: String,
    ): DetPreprocessResult {
        val originalH = src.rows()
        val originalW = src.cols()
        val resized = ImageUtils.resizeToMultipleOf32(src, limitSideLen, limitType, maxSideLimit)

        val h = resized.rows()
        val w = resized.cols()
        val total = h * w
        // 单次遍历完成 HWC→CHW、(x/255 - mean) / std 归一化与可选 BGR→RGB 重排,
        // 避免原先 convertTo/split/multiply/subtract/divide 的多趟全图操作。
        val bytes = ByteArray(total * 3)
        resized.get(0, 0, bytes)
        resized.release()

        val swap = imgMode.uppercase() == "RGB"
        val tensorData = FloatArray(3 * total)
        var srcIdx = 0
        for (px in 0 until total) {
            val b = (bytes[srcIdx].toInt() and 0xFF) * INV_255
            val g = (bytes[srcIdx + 1].toInt() and 0xFF) * INV_255
            val r = (bytes[srcIdx + 2].toInt() and 0xFF) * INV_255
            srcIdx += 3
            tensorData[px] = ((if (swap) r else b) - mean[0]) * invStd[0]
            tensorData[total + px] = (g - mean[1]) * invStd[1]
            tensorData[2 * total + px] = ((if (swap) b else r) - mean[2]) * invStd[2]
        }

        return DetPreprocessResult(
            tensorData = tensorData,
            shape = longArrayOf(1, 3, h.toLong(), w.toLong()),
            originalH = originalH,
            originalW = originalW,
        )
    }
}
