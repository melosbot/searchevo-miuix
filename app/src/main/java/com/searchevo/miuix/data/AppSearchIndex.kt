package com.searchevo.miuix.data

/** Rebuilt only for catalog, visibility, pin or usage changes, never for a query. */
internal class AppSearchIndex(
    raw: List<RawInstalledApp>?,
    pinnedOrder: List<String>,
    hiddenPackages: Set<String>,
    localCounts: Map<String, Int>,
    systemUsage: AppUsageSnapshot,
) {
    private val usage = systemUsage.rankingFor(raw.orEmpty(), localCounts)
    val usageStatus = usage.status
    val loading = raw == null
    val all = projectInstalledApps(raw.orEmpty(), pinnedOrder, hiddenPackages, usage.counts)
    private val visible = all.filterNot { it.isHidden }
    private val entries = visible.map { Entry(it, it.label.lowercase(), it.packageName.lowercase()) }

    private class Entry(val app: InstalledApp, val label: String, val pkg: String)
    private class Match(val app: InstalledApp, val exact: Boolean, val score: Int)

    fun search(query: String): List<InstalledApp> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return visible
        val matches = entries.mapNotNull { entry ->
            val app = entry.app
            val score = PinyinMatcher.scoreNormalized(q, entry.label, app.fullPinyin, app.initials, entry.pkg)
            if (score == 0) return@mapNotNull null
            Match(app, entry.label == q || entry.pkg == q, score + app.usageCount.coerceAtMost(30) * 160)
        }
        return matches.sortedWith(matchOrder).map { it.app }
    }

    private companion object {
        val matchOrder = compareByDescending<Match> { it.exact }
            .thenByDescending { it.app.isPinned }
            .thenBy { it.app.pinOrder }
            .thenByDescending { it.score }
            .thenByDescending { it.app.usageCount }
    }
}
