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

// Modified from PaddleOCR: bound recognition width and reduce intermediate image allocations.
package com.paddle.ocr.preprocess

import org.opencv.core.Mat
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc
import kotlin.math.ceil

data class RecPreprocessResult(
    val tensorData: FloatArray,
    val shape: LongArray,
)

object RecPreprocessor {
    private const val FIXED_HEIGHT = 48
    const val DEFAULT_MAX_WIDTH = 3200
    private const val INV_127_5 = 1.0f / 127.5f

    fun preprocessBatch(crops: List<Mat>, recMaxWidth: Int = DEFAULT_MAX_WIDTH): RecPreprocessResult {
        val n = crops.size
        require(n > 0) { "rec batch must not be empty" }

        // 1) 计算每张的缩放宽度:高度固定 48px、等比缩放、封顶 recMaxWidth。
        val widths = IntArray(n)
        var maxW = 1
        for (i in 0 until n) {
            val h = crops[i].rows()
            val w = crops[i].cols()
            val newW = if (h > 0 && w > 0) {
                ceil(FIXED_HEIGHT.toDouble() * w / h).toInt().coerceIn(1, recMaxWidth)
            } else {
                1
            }
            widths[i] = newW
            if (newW > maxW) maxW = newW
        }

        // 2) 逐张 resize 后,单次遍历把 BGR 字节写成 RGB CHW 归一化张量,
        //    右侧补零由 FloatArray 的零初始化保证,不再构造 padded float Mat。
        val channelSize = FIXED_HEIGHT * maxW
        val tensorData = FloatArray(n * 3 * channelSize)
        for (i in 0 until n) {
            val w = widths[i]
            val resized = Mat()
            Imgproc.resize(
                crops[i],
                resized,
                Size(w.toDouble(), FIXED_HEIGHT.toDouble()),
                0.0,
                0.0,
                Imgproc.INTER_LINEAR,
            )
            try {
                val bytes = ByteArray(FIXED_HEIGHT * w * 3)
                resized.get(0, 0, bytes)
                val batchBase = i * 3 * channelSize
                var srcIdx = 0
                for (row in 0 until FIXED_HEIGHT) {
                    val planeBase = batchBase + row * maxW
                    for (col in 0 until w) {
                        val b = (bytes[srcIdx].toInt() and 0xFF) * INV_127_5 - 1f
                        val g = (bytes[srcIdx + 1].toInt() and 0xFF) * INV_127_5 - 1f
                        val r = (bytes[srcIdx + 2].toInt() and 0xFF) * INV_127_5 - 1f
                        srcIdx += 3
                        val idx = planeBase + col
                        tensorData[idx] = r
                        tensorData[channelSize + idx] = g
                        tensorData[2 * channelSize + idx] = b
                    }
                }
            } finally {
                resized.release()
            }
        }

        return RecPreprocessResult(
            tensorData = tensorData,
            shape = longArrayOf(n.toLong(), 3, FIXED_HEIGHT.toLong(), maxW.toLong()),
        )
    }
}
