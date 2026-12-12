package com.searchevo.miuix

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Rect
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import com.searchevo.miuix.ocr.OcrHandoff
import com.searchevo.miuix.ocr.OcrTextBlock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import java.io.ByteArrayOutputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
@ConscryptMode(ConscryptMode.Mode.OFF)
class GalleryOcrTest {
    private val pick = Intent(ScreenOcrActivity.ACTION_PICK_IMAGE)

    @Test
    fun `gallery opens the image picker directly and cancel finishes without consuming screen capture`() {
        val pending = listOf(OcrTextBlock(Rect(), "screen", 1f))
        OcrHandoff.setPendingSystemBlocks(pending)
        val controller = Robolectric.buildActivity(ScreenOcrActivity::class.java, pick).create().start()
        val activity = controller.get()
        val shadow = shadowOf(activity)
        val request = shadow.nextStartedActivityForResult
        assertNotNull(request)
        assertEquals(MediaStore.ACTION_PICK_IMAGES, request.intent.action)
        assertEquals("image/*", request.intent.type)
        assertEquals(pending, OcrHandoff.consumePendingSystemBlocks())
        assertFalse(activity.isFinishing)
        shadow.receiveResult(request.intent, Activity.RESULT_CANCELED, null)
        assertTrue(activity.isFinishing)
        controller.stop().destroy()
    }

    @Test
    fun `restoring an outstanding picker does not open a second one`() {
        val first = Robolectric.buildActivity(ScreenOcrActivity::class.java, pick).create().start()
        assertNotNull(shadowOf(first.get()).nextStartedActivityForResult)
        val state = Bundle()
        first.saveInstanceState(state).stop().destroy()
        val restored = Robolectric.buildActivity(ScreenOcrActivity::class.java, pick).create(state).start()
        assertNull(shadowOf(restored.get()).nextStartedActivityForResult)
        assertFalse(restored.get().isFinishing)
        restored.stop().destroy()
    }

    @Test
    fun `selected photo is decoded and restored without asking the user to pick twice`() {
        val first = Robolectric.buildActivity(ScreenOcrActivity::class.java, pick).create().start()
        val photo = Uri.parse("content://picker/images/1")
        val png = ByteArrayOutputStream().apply {
            Bitmap.createBitmap(24, 12, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, this)
        }.toByteArray()
        val resolver = shadowOf(first.get().contentResolver)
        val reads = CountDownLatch(2) // Bounds, then pixels.
        resolver.registerInputStreamSupplier(photo) { reads.countDown(); png.inputStream() }
        val shadow = shadowOf(first.get())
        shadow.receiveResult(shadow.nextStartedActivityForResult.intent, Activity.RESULT_OK, Intent().setData(photo))
        assertTrue(reads.await(5, TimeUnit.SECONDS))
        val state = Bundle()
        first.saveInstanceState(state).stop().destroy()

        val restoredReads = CountDownLatch(2)
        resolver.registerInputStreamSupplier(photo) { restoredReads.countDown(); png.inputStream() }
        val restored = Robolectric.buildActivity(ScreenOcrActivity::class.java, pick).create(state).start()
        assertTrue(restoredReads.await(5, TimeUnit.SECONDS))
        assertNull(shadowOf(restored.get()).nextStartedActivityForResult)
        restored.stop().destroy()
    }

    @Test
    fun `ordinary screen OCR entry never opens a gallery picker`() {
        val screen = Robolectric.buildActivity(ScreenOcrActivity::class.java).create().start()
        assertNull(shadowOf(screen.get()).nextStartedActivityForResult)
        screen.stop().destroy()
    }
}
