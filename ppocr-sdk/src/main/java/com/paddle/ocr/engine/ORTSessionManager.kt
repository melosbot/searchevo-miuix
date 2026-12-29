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

// Modified from PaddleOCR: configure NNAPI, load local model files and request non-spinning ORT workers.
package com.paddle.ocr.engine

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import ai.onnxruntime.providers.NNAPIFlags
import android.content.Context
import android.util.Log
import com.paddle.ocr.EngineConfig
import com.paddle.ocr.model.OCRError
import java.io.File
import java.nio.FloatBuffer
import java.util.EnumSet

class ORTSessionManager(
    private val context: Context,
    private val config: EngineConfig,
) {
    private val tag = "ORTSessionManager"

    private var env: OrtEnvironment? = null
    private var detSession: OrtSession? = null
    private var recSession: OrtSession? = null
    private var detInputName: String = "x"
    private var recInputName: String = "x"
    var coldLoadTimeMs: Long = 0
        private set

    fun loadModels(detAssetPath: String, recAssetPath: String) {
        val loadStart = System.currentTimeMillis()
        env = OrtEnvironment.getEnvironment()
        val opts = OrtSession.SessionOptions().apply {
            setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
            setIntraOpNumThreads(config.numThreads)
            runCatching { addConfigEntry("session.intra_op.allow_spinning", "0") }
            if (config.useNnapi) {
                val flags = EnumSet.noneOf(NNAPIFlags::class.java)
                if (config.nnapiCpuDisabled) flags.add(NNAPIFlags.CPU_DISABLED)
                if (config.nnapiUseFp16) flags.add(NNAPIFlags.USE_FP16)
                addNnapi(flags)
                Log.i(tag, "NNAPI execution provider requested flags=$flags")
            }
        }
        try {
            val ortEnv = env ?: throw OCRError.ModelLoadFailed("OCR", Exception("Environment not initialized"))
            detSession = createModelSession(ortEnv, detAssetPath, opts, "detection")
            try {
                recSession = createModelSession(ortEnv, recAssetPath, opts, "recognition")
            } catch (t: Throwable) {
                detSession?.close()
                detSession = null
                throw t
            }

            detInputName = try {
                detSession!!.inputNames.iterator().next()
            } catch (t: Throwable) {
                throw OCRError.ModelLoadFailed("detection", t)
            }
            recInputName = try {
                recSession!!.inputNames.iterator().next()
            } catch (t: Throwable) {
                throw OCRError.ModelLoadFailed("recognition", t)
            }
            coldLoadTimeMs = System.currentTimeMillis() - loadStart
        } finally {
            opts.close()
        }
    }

    fun runDetection(input: FloatArray, shape: LongArray): Pair<FloatArray, LongArray> {
        val session = detSession
            ?: throw OCRError.ModelLoadFailed("detection", Exception("Session not initialized"))
        val ortEnv = env
            ?: throw OCRError.ModelLoadFailed("detection", Exception("Environment not initialized"))
        return runSession(ortEnv, session, detInputName, input, shape, "detection")
    }

    fun <T> runRecognition(
        input: FloatArray,
        shape: LongArray,
        consumer: (FloatBuffer, LongArray) -> T,
    ): T {
        val session = recSession
            ?: throw OCRError.ModelLoadFailed("recognition", Exception("Session not initialized"))
        val ortEnv = env
            ?: throw OCRError.ModelLoadFailed("recognition", Exception("Environment not initialized"))
        return runSessionWithBuffer(ortEnv, session, recInputName, input, shape, "recognition", consumer)
    }

    fun runRecognition(input: FloatArray, shape: LongArray): Pair<FloatArray, LongArray> {
        return runRecognition(input, shape) { buffer, outShape ->
            Pair(copyFloatBuffer(buffer), outShape)
        }
    }

    fun release() {
        try {
            detSession?.close()
        } finally {
            detSession = null
            try {
                recSession?.close()
            } finally {
                recSession = null
                env = null
            }
        }
    }

    private fun createModelSession(
        ortEnv: OrtEnvironment,
        assetPath: String,
        opts: OrtSession.SessionOptions,
        modelName: String,
    ): OrtSession {
        val file = File(assetPath)
        if (file.isAbsolute) {
            if (!file.exists() || !file.isFile) {
                throw OCRError.ModelNotFound(assetPath, Exception("Model file not found"))
            }
            return try {
                // Native file path lets ONNX Runtime mmap weights directly instead of duplicating on Java heap.
                ortEnv.createSession(file.absolutePath, opts)
            } catch (t: Throwable) {
                throw OCRError.ModelLoadFailed(modelName, t)
            }
        }
        val bytes = try {
            context.assets.open(assetPath).use { it.readBytes() }
        } catch (t: Throwable) {
            throw OCRError.ModelNotFound(assetPath, t)
        }
        return try {
            ortEnv.createSession(bytes, opts)
        } catch (t: Throwable) {
            throw OCRError.ModelLoadFailed(modelName, t)
        }
    }

    private fun runSession(
        ortEnv: OrtEnvironment,
        session: OrtSession,
        inputName: String,
        input: FloatArray,
        shape: LongArray,
        modelName: String,
    ): Pair<FloatArray, LongArray> =
        runSessionWithBuffer(ortEnv, session, inputName, input, shape, modelName) { buffer, outShape ->
            Pair(copyFloatBuffer(buffer), outShape)
        }

    private fun <T> runSessionWithBuffer(
        ortEnv: OrtEnvironment,
        session: OrtSession,
        inputName: String,
        input: FloatArray,
        shape: LongArray,
        modelName: String,
        consumer: (FloatBuffer, LongArray) -> T,
    ): T {
        val tensor = try {
            OnnxTensor.createTensor(ortEnv, FloatBuffer.wrap(input), shape)
        } catch (t: Throwable) {
            throw OCRError.InferenceFailed(modelName, t)
        }
        val result = try {
            try {
                session.run(mapOf(inputName to tensor))
            } catch (t: Throwable) {
                throw OCRError.InferenceFailed(modelName, t)
            }
        } finally {
            tensor.close()
        }

        return try {
            try {
                val outputName = session.outputNames.iterator().next()
                val ortValue = result.get(outputName)
                    .orElseThrow { Exception("No output tensor found") }
                val outputTensor = ortValue as? OnnxTensor
                    ?: throw Exception("Output is not an ONNX tensor")
                consumer(outputTensor.floatBuffer, outputTensor.info.shape)
            } catch (t: Throwable) {
                throw OCRError.InferenceFailed(modelName, t)
            }
        } finally {
            result.close()
        }
    }

    private fun copyFloatBuffer(buffer: FloatBuffer): FloatArray {
        val duplicate = buffer.duplicate()
        duplicate.rewind()
        val output = FloatArray(duplicate.remaining())
        duplicate.get(output)
        return output
    }
}
