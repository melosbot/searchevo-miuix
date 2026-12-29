package com.searchevo.miuix.ui

import com.searchevo.miuix.data.DefaultPresets
import com.searchevo.miuix.data.InstalledApp
import com.searchevo.miuix.data.SearchFilterTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SearchSubmissionTest {
    private val app = InstalledApp("com.example.demo", "Demo", "demo", "d")
    private val engines = DefaultPresets.defaultEngines

    @Test fun resolvesTagsUsingTheCurrentInputEvenIfResultsAreStale() {
        val old = SearchUiState(query = "Demo", apps = listOf(app))
        assertEquals("gtranslate:你好", submit(old, input = "-fy 你好"))
    }

    @Test fun opensAnExplicitUrlBeforeOpeningAnyApp() {
        val state = SearchUiState(query = "www.example.org", apps = listOf(app))
        assertEquals("url:www.example.org", submit(state))
    }

    @Test fun openingTheFirstAppRequiresOptInAndAVisibleNonFrozenResult() {
        val state = SearchUiState(query = "Demo", apps = listOf(app))
        assertEquals("app:com.example.demo", submit(state))
        assertEquals("baidu:Demo", submit(state, openFirst = false))
        assertEquals("baidu:Demo", submit(state.copy(filter = SearchFilterTab.CONTACTS)))
        assertEquals("baidu:Demo", submit(state.copy(apps = listOf(app.copy(isFrozen = true)))))
        assertEquals("baidu:Different", submit(state, input = "Different"))
    }

    @Test fun doesntOpenAnEngineForBlankInputOrIncompleteTag() {
        assertNull(submit(SearchUiState(query = "  ")))
        assertNull(submit(SearchUiState(query = "-gg ")))
    }

    @Test fun doesntTreatMediaFileNamesAsWebAddressesInFilesTab() {
        val state = SearchUiState(query = "report.pdf", filter = SearchFilterTab.FILES)
        assertEquals("baidu:report.pdf", submit(state))
    }

    @Test fun extractsTheFirstCompleteWebLinkWithoutSubmittingTheSurroundingText() {
        val url = "https://example.org/a(B)?id=Ab%2FC&code=12#part"
        val text = "随机的读音，有些是能够正确，有些就完全不搭边了，$url。"
        assertEquals(url, text.firstClipboardUrl())
        assertEquals(url, "`$url`\nhttps://other.example.org/".firstClipboardUrl())
        assertEquals(url, "看这里（$url）复制打开".firstClipboardUrl())
        assertEquals(url, "坏链接 https:///path，再试 $url".firstClipboardUrl())
        assertEquals("baidu:$text", submit(SearchUiState(query = text)))
    }

    @Test fun preservesWebPathsAndSkipsTruncatedOrNonWebLinks() {
        assertEquals("http://example.org/a(b)", "(http://example.org/a(b)).".firstClipboardUrl())
        assertEquals("https://example.org/中文", "https://example.org/中文".firstClipboardUrl())
        assertEquals("http://[::1]", "访问 http://[::1]".firstClipboardUrl())
        assertEquals("https://example.org/a1", "链接：https://example.org/a1复制打开".firstClipboardUrl())
        assertEquals("https://example.org/x", "https://example.org/x".firstClipboardUrl())
        assertNull("没有链接，report.pdf 和 example.org".firstClipboardUrl())
        assertNull("file:///tmp/a intent://example.org javascript:alert(1)".firstClipboardUrl())
        assertNull("https://example.org/abc... https://example.org/x…".firstClipboardUrl())
        assertNull("https:///missing-host".firstClipboardUrl())
    }

    private fun submit(state: SearchUiState, input: String = state.query, openFirst: Boolean = true): String? {
        var result: String? = null
        state.submitSearch(
            input = input,
            engines = engines,
            enterOpensFirstResult = openFirst,
            onLaunchApp = { result = "app:${it.packageName}" },
            onOpenUrl = { result = "url:$it" },
            onSearchEngine = { engine, text -> result = "${engine.id}:$text" },
        )
        return result
    }
}
