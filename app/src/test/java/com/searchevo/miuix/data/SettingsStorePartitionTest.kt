package com.searchevo.miuix.data

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
@ConscryptMode(ConscryptMode.Mode.OFF)
class SettingsStorePartitionTest {

    private val app get() = RuntimeEnvironment.getApplication()

    @Test
    fun `partitioned config, shortcuts, and usage persist and merge recordSearchAndEngineUse atomically`() = runBlocking {
        val store = SettingsStore(app)
        val engine = SearchEngine("eng_1", "Google", "https://google.com/search?q={query}", customIconPath = "/tmp/e1.png")
        val shortcut = AppShortcutItem("sc_1", "扫码", uri = "https://example.org", customIconPath = "/tmp/s1.png")
        val child = WheelSlotItem("wc_1", "子项", WheelSlotType.BUILTIN, EdgeTriggerAction.QR_SCAN, customIconPath = "/tmp/c1.png")
        val slot = WheelSlotItem(
            "ws_1",
            "主槽",
            WheelSlotType.BUILTIN,
            EdgeTriggerAction.OVERLAY_SEARCH,
            customIconPath = "/tmp/w1.png",
            children = listOf(child),
        )
        store.replaceSettings(
            UserSettings(
                engines = listOf(engine),
                shortcuts = listOf(shortcut),
                wheelSlots = listOf(slot),
                enableGlassBlur = false,
            ),
        )

        store.recordSearchAndEngineUse("kotlin coroutines", "eng_1")
        store.recordAppLaunch("com.example.demo")

        val snap = store.settingsFlow.first()
        assertEquals(false, snap.enableGlassBlur)
        assertEquals(listOf("kotlin coroutines"), snap.searchHistory)
        assertEquals(1, snap.engineUsageCounts["eng_1"])
        assertEquals(1, snap.usageCounts["com.example.demo"])
        assertEquals(1, snap.shortcuts.size)

        val referenced = store.collectReferencedIconPaths(snap)
        assertTrue("/tmp/e1.png" in referenced)
        assertTrue("/tmp/s1.png" in referenced)
        assertTrue("/tmp/w1.png" in referenced)
        assertTrue("/tmp/c1.png" in referenced)
    }
}
