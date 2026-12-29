package com.searchevo.miuix.ui

import com.searchevo.miuix.data.CopyDirectEngine
import com.searchevo.miuix.data.EngineTags
import com.searchevo.miuix.data.InstalledApp
import com.searchevo.miuix.data.SearchEngine
import com.searchevo.miuix.data.SearchFilterTab

private val bareDomain = Regex("""(?i)^(?:[a-z0-9-]+\.)+[a-z]{2,}(?::\d{1,5})?(?:[/?#]\S*)?$""")

internal fun String.isDirectSearchUrl(allowBareDomain: Boolean = true): Boolean {
    if (any(Char::isWhitespace)) return false
    if (startsWith("http://", true) || startsWith("https://", true)) {
        return runCatching { java.net.URI(this).host != null }.getOrDefault(false)
    }
    return allowBareDomain && bareDomain.matches(this)
}

/** Only the clipboard action extracts embedded links. Submitting a query still uses the full input. */
internal fun String.firstClipboardUrl(): String? = CopyDirectEngine.extractUrls(this)
    .firstOrNull { it.isDirectSearchUrl(allowBareDomain = false) }

/** The keyboard and the quick-search submit button must resolve the same target. */
internal fun SearchUiState.submitSearch(
    input: String,
    engines: List<SearchEngine>,
    enterOpensFirstResult: Boolean,
    onLaunchApp: (InstalledApp) -> Unit,
    onOpenUrl: (String) -> Unit,
    onSearchEngine: (SearchEngine, String) -> Unit,
) {
    val text = input.trim()
    if (text.isEmpty()) return
    val tag = EngineTags.resolve(text, engines)
    if (tag == null && EngineTags.suggest(text, engines, limit = 1).isNotEmpty()) return
    val defaultEngine = engines.firstOrNull { it.enabled }
    val topApp = if (query == input && enterOpensFirstResult && (filter == SearchFilterTab.ALL || filter == SearchFilterTab.APPS)) {
        apps.firstOrNull()?.takeUnless { it.isFrozen || it.isHidden }
    } else null
    when {
        tag != null -> onSearchEngine(tag.first, tag.second)
        text.isDirectSearchUrl(allowBareDomain = filter != SearchFilterTab.FILES) -> onOpenUrl(text)
        topApp != null -> onLaunchApp(topApp)
        defaultEngine != null -> onSearchEngine(defaultEngine, text)
    }
}
