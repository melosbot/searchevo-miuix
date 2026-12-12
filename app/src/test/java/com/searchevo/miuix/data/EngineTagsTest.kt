package com.searchevo.miuix.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EngineTagsTest {
    private val engines = DefaultPresets.defaultEngines
    private val google = engines.first { it.id == "google" }
    private val translate = DefaultPresets.googleTranslateEngine

    @Test fun resolvesConfiguredPrefixAndSuffixWithChineseText() {
        assertEquals(google to "安卓 17", EngineTags.resolve(" -GG 安卓 17 ", engines))
        assertEquals(translate to "你好，世界", EngineTags.resolve("你好，世界 -fy", engines))
        assertEquals(translate to "第一行\n第二行", EngineTags.resolve("-fy 第一行\n第二行", engines))
    }

    @Test fun supportsCustomTagsWithoutTreatingDisplayLabelsAsCommands() {
        val custom = SearchEngine("example", "示例", "https://example.org/?q={query}", shortLabel = "EX", tag = "中英")
        assertEquals(custom to "你好", EngineTags.resolve("-中英 你好", listOf(custom)))
        assertNull(EngineTags.resolve("-ex 你好", listOf(custom)))
        assertNull(EngineTags.resolve("-中英 你好", listOf(custom.copy(tag = ""))))
    }

    @Test fun deletedDisabledAndAmbiguousTagsDoNotDispatch() {
        assertNull(EngineTags.resolve("-gg Kotlin", listOf(translate)))
        assertNull(EngineTags.resolve("-gg Kotlin", listOf(google.copy(enabled = false))))
        assertNull(EngineTags.resolve("-gg Kotlin", listOf(google, google.copy(id = "other"))))
        assertNull(EngineTags.resolve("-fy  ", engines))
    }

    @Test fun suggestionsOnlyShowEnabledTagsBeforeKeywords() {
        assertEquals(listOf(google), EngineTags.suggest("-G", listOf(google, translate)))
        assertEquals(emptyList<SearchEngine>(), EngineTags.suggest("-g", listOf(google.copy(enabled = false))))
        assertEquals(emptyList<SearchEngine>(), EngineTags.suggest("-gg Android", engines))
    }

    @Test fun acceptsCompactTagsAndRejectsSpacesAndPunctuation() {
        assertEquals("gg", EngineTags.normalize(" -GG "))
        assertTrue(EngineTags.isValid("中英1"))
        assertFalse(EngineTags.isValid("not valid"))
        assertFalse(EngineTags.isValid("-bad"))
    }

    @Test fun distinguishesCommandShortcutsFromRegularUris() {
        assertTrue("  ShElL\t".isCommandShortcut())
        assertFalse("https://example.org/shell".isCommandShortcut())
        assertFalse("intent:#Intent;end".isCommandShortcut())
    }

    @Test fun supportsUnitConversionAndRejectsOversizedInput() {
        assertEquals("32 °F", MathEvaluator.evaluateOrNull("0℃"))
        assertEquals("2048 KB · 0.00195313 GB", MathEvaluator.evaluateOrNull("2 MB"))
        assertNull(MathEvaluator.evaluateOrNull("9".repeat(513) + " km"))
    }
}
