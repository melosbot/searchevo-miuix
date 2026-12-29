package com.paddle.ocr.ipc

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class OcrIdleReleaserTest {

    @Test
    fun `releases automatically after idle timeout`() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val releases = AtomicInteger(0)
            lateinit var controller: OcrIdleReleaseController
            controller = OcrIdleReleaseController(scope, delayMs = 60L) { token ->
                if (controller.isIdleAt(token)) releases.incrementAndGet()
            }

            val token = controller.beginUse()
            assertFalse(controller.isIdleAt(token))
            controller.endUse(token)
            assertTrue(controller.isIdleAt(token))
            assertEquals(0, releases.get())

            delay(140L)
            assertEquals(1, releases.get())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `resets idle timer when a new recognition starts before timeout`() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val releases = AtomicInteger(0)
            lateinit var controller: OcrIdleReleaseController
            controller = OcrIdleReleaseController(scope, delayMs = 80L) { token ->
                if (controller.isIdleAt(token)) releases.incrementAndGet()
            }

            val t1 = controller.beginUse()
            controller.endUse(t1)
            delay(35L)

            val t2 = controller.beginUse()
            assertFalse(controller.isIdleAt(t1))
            delay(70L)
            assertEquals(0, releases.get())

            controller.endUse(t2)
            delay(35L)
            assertEquals(0, releases.get())

            delay(90L)
            assertEquals(1, releases.get())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `waits until all overlapping recognitions finish before starting idle timer`() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val releases = AtomicInteger(0)
            lateinit var controller: OcrIdleReleaseController
            controller = OcrIdleReleaseController(scope, delayMs = 60L) { token ->
                if (controller.isIdleAt(token)) releases.incrementAndGet()
            }

            val t1 = controller.beginUse()
            val t2 = controller.beginUse()
            controller.endUse(t1)

            delay(110L)
            assertEquals(0, releases.get())

            controller.endUse(t2)
            delay(110L)
            assertEquals(1, releases.get())
        } finally {
            scope.cancel()
        }
    }
}
