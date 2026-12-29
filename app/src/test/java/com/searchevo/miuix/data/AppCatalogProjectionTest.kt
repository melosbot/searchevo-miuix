package com.searchevo.miuix.data

import org.junit.Assert.assertEquals
import org.junit.Test

class AppCatalogProjectionTest {

    @Test
    fun `projectInstalledApps sorts hidden last pinned first usage descending frozen after normal and pinyin`() {
        val raw = listOf(
            RawInstalledApp("pkg.frozen", "Frozen", "frozen", "f", isFrozen = true),
            RawInstalledApp("pkg.beta", "Beta", "beta", "b", isFrozen = false),
            RawInstalledApp("pkg.alpha", "Alpha", "alpha", "a", isFrozen = false),
            RawInstalledApp("pkg.high", "HighUse", "highuse", "h", isFrozen = false),
            RawInstalledApp("pkg.pin2", "PinSecond", "pinsecond", "ps", isFrozen = false),
            RawInstalledApp("pkg.pin1", "PinFirst", "pinfirst", "pf", isFrozen = false),
            RawInstalledApp("pkg.hidden", "HiddenApp", "hiddenapp", "ha", isFrozen = false),
        )

        val projected = projectInstalledApps(
            raw = raw,
            pinnedOrder = listOf("pkg.pin1", "pkg.pin2"),
            hiddenPackages = setOf("pkg.hidden"),
            usageCounts = mapOf("pkg.high" to 12, "pkg.frozen" to 0, "pkg.beta" to 3, "pkg.pin2" to 99),
        )

        assertEquals(
            listOf(
                "pkg.pin1",
                "pkg.pin2",
                "pkg.high",
                "pkg.beta",
                "pkg.alpha",
                "pkg.frozen",
                "pkg.hidden",
            ),
            projected.map { it.packageName },
        )
    }

    @Test
    fun `instant matching keeps exact name and package ahead of pins and excludes hidden apps`() {
        val raw = listOf(
            RawInstalledApp("pkg.exact", "Bank", "bank", "bank", false),
            RawInstalledApp("pkg.pin", "Banking", "banking", "banking", false),
            RawInstalledApp("pkg.frequent", "Bank 2", "bank2", "bank2", false),
            RawInstalledApp("pkg.hidden", "Bank", "bank", "bank", false),
        )
        val index = AppSearchIndex(raw, listOf("pkg.pin"), setOf("pkg.hidden"), mapOf("pkg.frequent" to 90), AppUsageSnapshot())
        assertEquals(listOf("pkg.exact", "pkg.pin", "pkg.frequent"), index.search(" BANK ").map { it.packageName })
        assertEquals("Bank 2", index.search("PKG.FREQUENT").single().label)
        assertEquals(listOf("pkg.pin", "pkg.frequent", "pkg.exact"), index.search("").map { it.packageName })
        assertEquals(emptyList<InstalledApp>(), index.search("hidden"))
    }

    @Test
    fun `updating usageCounts reprojects cached raw catalog without rescanning`() {
        val raw = listOf(
            RawInstalledApp("pkg.one", "One", "one", "o", isFrozen = false),
            RawInstalledApp("pkg.two", "Two", "two", "t", isFrozen = false),
        )

        val firstProjection = projectInstalledApps(
            raw = raw,
            pinnedOrder = emptyList(),
            hiddenPackages = emptySet(),
            usageCounts = mapOf("pkg.one" to 1, "pkg.two" to 0),
        )
        assertEquals(listOf("pkg.one", "pkg.two"), firstProjection.map { it.packageName })

        val secondProjection = projectInstalledApps(
            raw = raw,
            pinnedOrder = emptyList(),
            hiddenPackages = emptySet(),
            usageCounts = mapOf("pkg.one" to 1, "pkg.two" to 5),
        )
        assertEquals(listOf("pkg.two", "pkg.one"), secondProjection.map { it.packageName })
        assertEquals(5, secondProjection.first().usageCount)
    }
}
