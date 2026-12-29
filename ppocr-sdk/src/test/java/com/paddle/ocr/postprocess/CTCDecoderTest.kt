package com.paddle.ocr.postprocess

import org.junit.Assert.assertEquals
import org.junit.Test
import java.nio.FloatBuffer

class CTCDecoderTest {

    @Test
    fun `FloatBuffer decode matches FloatArray decode with duplicate collapse and blank skip`() {
        val chars = listOf("你", "好", "A")
        // batch = 2, timeSteps = 4, numClasses = 4 (0 = blank, 1 = 你, 2 = 好, 3 = A)
        val raw = floatArrayOf(
            // batch 0: [你(0.9), 你(0.8), blank(0.95), 好(0.7)] -> "你好", avg(0.9, 0.7) = 0.8
            0.05f, 0.90f, 0.03f, 0.02f,
            0.10f, 0.80f, 0.05f, 0.05f,
            0.95f, 0.02f, 0.02f, 0.01f,
            0.10f, 0.10f, 0.70f, 0.10f,
            // batch 1: [blank, A(0.6), blank, A(0.8)] -> "AA", avg(0.6, 0.8) = 0.7
            0.90f, 0.05f, 0.03f, 0.02f,
            0.10f, 0.20f, 0.10f, 0.60f,
            0.85f, 0.05f, 0.05f, 0.05f,
            0.05f, 0.05f, 0.10f, 0.80f,
        )
        val shape = longArrayOf(2L, 4L, 4L)
        val fromArray = CTCDecoder.decode(raw, shape, chars)
        val direct = FloatBuffer.allocate(raw.size).apply {
            put(raw)
            flip()
        }
        val fromBuffer = CTCDecoder.decode(direct, shape, chars)

        assertEquals(2, fromBuffer.size)
        assertEquals("你好", fromBuffer[0].first)
        assertEquals(0.8f, fromBuffer[0].second, 1e-5f)
        assertEquals("AA", fromBuffer[1].first)
        assertEquals(0.7f, fromBuffer[1].second, 1e-5f)
        assertEquals(fromArray, fromBuffer)
    }
}
