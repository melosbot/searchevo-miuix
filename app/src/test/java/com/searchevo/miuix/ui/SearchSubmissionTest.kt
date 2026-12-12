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
