package com.searchevo.miuix.data

import java.util.Locale

/** Command tags are separate from an engine's display name and short label. */
internal object EngineTags {
    private val syntax = Regex("[\\p{L}\\p{N}]{1,12}")
    private val prefix = Regex("^-([^\\s]+)\\s+(.+)$", RegexOption.DOT_MATCHES_ALL)
    private val suffix = Regex("^(.+?)\\s+-([^\\s]+)$", RegexOption.DOT_MATCHES_ALL)

    fun normalize(tag: String): String = tag.trim().removePrefix("-").lowercase(Locale.ROOT)

    fun isValid(tag: String): Boolean = syntax.matches(tag)

    fun standardTag(engineId: String): String = when (engineId) {
        "baidu" -> "bd"
        "bing" -> "by"
        "google" -> "gg"
        "gtranslate" -> "fy"
        "translate" -> "bfy"
        "zhihu" -> "zh"
        "bilibili" -> "bl"
        "xiaohongshu" -> "xhs"
        "taobao" -> "tb"
        "jd" -> "jd"
        "github" -> "gh"
        "douban" -> "db"
        else -> ""
    }

    fun resolve(input: String, engines: List<SearchEngine>): Pair<SearchEngine, String>? {
        val text = input.trim()
        if ('-' !in text) return null
        fun match(engineTag: String, keyword: String): Pair<SearchEngine, String>? {
            val tag = normalize(engineTag)
            val query = keyword.trim()
            if (query.isEmpty() || !isValid(tag)) return null
            return engines.singleOrNull { it.enabled && it.tag == tag }?.let { it to query }
        }
        prefix.matchEntire(text)?.destructured?.let { (tag, keyword) ->
            match(tag, keyword)?.let { return it }
        }
        suffix.matchEntire(text)?.destructured?.let { (keyword, tag) ->
            return match(tag, keyword)
        }
        return null
    }

    fun suggest(input: String, engines: List<SearchEngine>, limit: Int = 8): List<SearchEngine> {
        val text = input.trim()
        if (!text.startsWith('-') || text.any(Char::isWhitespace)) return emptyList()
        val typed = normalize(text)
        return engines.asSequence()
            .filter { it.enabled && isValid(it.tag) && it.tag.startsWith(typed) }
            .distinctBy { it.tag }
            .take(limit)
            .toList()
    }
}
