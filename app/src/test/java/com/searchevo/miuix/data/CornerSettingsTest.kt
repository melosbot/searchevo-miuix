package com.searchevo.miuix.data

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
@ConscryptMode(ConscryptMode.Mode.OFF)
class CornerSettingsTest {
    @Test
    fun `corner dimensions persist independently and restored values stay inside slider ranges`() = runBlocking {
        val app = RuntimeEnvironment.getApplication()
        val store = SettingsStore(app)
        store.updateEdgeConfig { it.copy(cornerHorizontalWidthDp = 90, cornerHorizontalHeightDp = 13) }
        store.updateEdgeConfig { it.copy(cornerVerticalWidthDp = 7, cornerVerticalHeightDp = 120) }
        store.updateEdgeConfig { it.copy(edgeWidthDp = 17, cornerGestureEnabled = false) }
        val saved = SettingsStore(app).settingsFlow.first().edgeConfig
        assertEquals(90, saved.cornerHorizontalWidthDp)
        assertEquals(13, saved.cornerHorizontalHeightDp)
        assertEquals(7, saved.cornerVerticalWidthDp)
        assertEquals(120, saved.cornerVerticalHeightDp)
        assertEquals(false, saved.cornerGestureEnabled)

        store.replaceSettings(UserSettings(edgeConfig = saved.copy(
            cornerHorizontalWidthDp = -1, cornerHorizontalHeightDp = 999,
            cornerVerticalWidthDp = 999, cornerVerticalHeightDp = -1,
        )))
        val restored = store.settingsFlow.first().edgeConfig
        assertEquals(EdgeConfig.CORNER_HORIZONTAL_WIDTH_DP.first, restored.cornerHorizontalWidthDp)
        assertEquals(EdgeConfig.CORNER_HORIZONTAL_HEIGHT_DP.last, restored.cornerHorizontalHeightDp)
        assertEquals(EdgeConfig.CORNER_VERTICAL_WIDTH_DP.last, restored.cornerVerticalWidthDp)
        assertEquals(EdgeConfig.CORNER_VERTICAL_HEIGHT_DP.first, restored.cornerVerticalHeightDp)
        assertEquals(17, restored.edgeWidthDp)
    }
}
