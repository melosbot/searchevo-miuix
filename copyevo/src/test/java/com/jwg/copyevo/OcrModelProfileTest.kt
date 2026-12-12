package com.jwg.copyevo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class OcrModelProfileTest {

    @Test
    fun `model profiles resolve defaults and tiny fallback cleanly`() {
        assertEquals(OcrModelProfile.LITE, OcrModelProfile.fromKey(null))
        assertEquals(OcrModelProfile.LITE, OcrModelProfile.fromKey("unknown"))
        assertEquals(OcrModelProfile.STANDARD, OcrModelProfile.fromKey("standard"))

        assertEquals(
            OcrModelProfile.LITE,
            OcrModelProfile.resolveAvailable(OcrModelProfile.STANDARD, hasSmallModel = false),
        )
        assertEquals(
            OcrModelProfile.STANDARD,
            OcrModelProfile.resolveAvailable(OcrModelProfile.STANDARD, hasSmallModel = true),
        )
    }

    @Test
    fun `ocr modes and theme modes resolve with safe fallbacks and low power defaults`() {
        assertEquals(OcrMode.NORMAL, OcrMode.fromKey(null))
        assertEquals(OcrMode.FAST, OcrMode.fromKey("fast"))
        assertEquals(OcrMode.DOCUMENT, OcrMode.fromKey("document"))

        assertEquals(CopyEvoThemeMode.SYSTEM, CopyEvoThemeMode.fromKey(null))
        assertEquals(CopyEvoThemeMode.MONET_SYSTEM, CopyEvoThemeMode.fromKey("monet_system"))

        assertFalse(AppSettings.DEFAULT_EXPERIMENTAL_SPEED)
        assertFalse(AppSettings.DEFAULT_FILE_LOGGING)
    }
}
