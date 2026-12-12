package com.searchevo.miuix.data

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
class PrioritySortingTest {

    @Test
    fun `pinned engines always rank ahead of higher-usage unpinned engines`() {
        val engines = listOf(
            SearchEngine("baidu", "百度", "https://www.baidu.com/s?wd={query}"),
            SearchEngine("bing", "必应", "https://www.bing.com/search?q={query}"),
            SearchEngine("google", "Google", "https://www.google.com/search?q={query}"),
            SearchEngine("github", "GitHub", "https://github.com/search?q={query}"),
        )
        val sorted = sortEnginesByPriority(
            engines = engines,
            pinnedIds = listOf("github", "baidu"),
            usageCounts = mapOf("bing" to 500, "google" to 120, "baidu" to 2),
        )
        assertEquals(listOf("github", "baidu", "bing", "google"), sorted.map { it.id })
    }

    @Test
    fun `pinned shortcuts always rank ahead of higher-usage unpinned shortcuts`() {
        val shortcuts = listOf(
            AppShortcutItem("s1", "微信扫一扫", "微信", "com.tencent.mm", "weixin://scan"),
            AppShortcutItem("s2", "支付宝扫一扫", "支付宝", "com.eg.android.AlipayGphone", "alipay://scan"),
            AppShortcutItem("s3", "淘宝订单", "购物", "com.taobao.taobao", "taobao://order"),
            AppShortcutItem("s4", "高德地图", "出行", "com.autonavi.minimap", "amap://map"),
        )
        val sorted = sortShortcutsByPriority(
            shortcuts = shortcuts,
            pinnedIds = listOf("s4", "s1"),
            usageCounts = mapOf("s2" to 99, "s3" to 40, "s1" to 1),
        )
        assertEquals(listOf("s4", "s1", "s2", "s3"), sorted.map { it.id })
    }

    @Test
    fun `SettingsStore pins record usage and cleans up deleted items`() = runBlocking {
        val store = SettingsStore(RuntimeEnvironment.getApplication())
        val engA = SearchEngine("eng_a", "A", "https://a.test/?q={query}")
        val engB = SearchEngine("eng_b", "B", "https://b.test/?q={query}")
        val scA = AppShortcutItem("sc_a", "捷径A", "分类", "com.pkg.a", "pkg://a")
        val scB = AppShortcutItem("sc_b", "捷径B", "分类", "com.pkg.b", "pkg://b")
        store.replaceSettings(
            UserSettings(
                engines = listOf(engA, engB),
                shortcuts = listOf(scA, scB),
            )
        )

        store.togglePinEngine("eng_b")
        store.recordEngineUse("eng_a")
        store.recordEngineUse("eng_a")
        store.togglePinShortcut("sc_b")

        val afterPin = store.settingsFlow.first()
        assertEquals(listOf("eng_b"), afterPin.pinnedEngineIds)
        assertEquals(2, afterPin.engineUsageCounts["eng_a"])
        assertEquals(listOf("eng_b", "eng_a"), afterPin.sortedEngines().map { it.id })
        assertEquals(listOf("sc_b"), afterPin.pinnedShortcutIds)

        store.deleteEngine("eng_b")
        store.deleteShortcut("sc_b")

        val afterDelete = store.settingsFlow.first()
        assertFalse("eng_b" in afterDelete.pinnedEngineIds)
        assertFalse("sc_b" in afterDelete.pinnedShortcutIds)
        assertTrue(afterDelete.engines.map { it.id } == listOf("eng_a"))
    }
}
