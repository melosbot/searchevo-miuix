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

package com.paddle.ocr.postprocess

import java.nio.FloatBuffer

object CTCDecoder {
    private const val BLANK_IDX = 0

    fun decode(output: FloatArray, shape: LongArray, characterList: List<String>): List<Pair<String, Float>> {
        return decode(FloatBuffer.wrap(output), shape, characterList)
    }

    fun decode(output: FloatBuffer, shape: LongArray, characterList: List<String>): List<Pair<String, Float>> {
        val batchSize = shape[0].toInt()
        val timeSteps = shape[1].toInt()
        val numClasses = shape[2].toInt()
        val basePos = output.position()

        val results = ArrayList<Pair<String, Float>>(batchSize)
        val sb = StringBuilder()
        for (b in 0 until batchSize) {
            sb.setLength(0)
            val baseOffset = basePos + b * timeSteps * numClasses
            var prevIdx = -1
            var probSum = 0.0
            var probCount = 0

            for (t in 0 until timeSteps) {
                val offset = baseOffset + t * numClasses
                var maxIdx = 0
                var maxVal = output.get(offset)
                for (c in 1 until numClasses) {
                    val v = output.get(offset + c)
                    if (v > maxVal) {
                        maxVal = v
                        maxIdx = c
                    }
                }
                if (maxIdx != BLANK_IDX && maxIdx != prevIdx) {
                    val charIdx = maxIdx - 1
                    if (charIdx >= 0 && charIdx < characterList.size) {
                        sb.append(characterList[charIdx])
                        probSum += maxVal
                        probCount++
                    }
                }
                prevIdx = maxIdx
            }

            val confidence = if (probCount > 0) (probSum / probCount).toFloat() else 0f
            results.add(Pair(sb.toString(), confidence))
        }
        return results
    }
}
