package com.searchevo.miuix.ui.components

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader

/**
 * Full Lucide 1.92.0 icon entry (ISC License, 24x24 viewBox, strokeWidth = 2, round cap/join).
 * Loaded lazily from `assets/lucide_icons.tsv` to avoid DEX bloat while shipping all 2,197 icons.
 */
internal data class LucideIconEntry(
    val id: String,
    val label: String,
    val keywords: String,
    val paths: List<String>,
    val searchBlob: String = "$id $label $keywords".lowercase(),
)

internal object LucideIconsCatalog {
    private const val ASSET_NAME = "lucide_icons.tsv"
    const val TOTAL_COUNT = 2197

    @Volatile
    private var cached: List<LucideIconEntry>? = null

    fun peekCached(): List<LucideIconEntry>? = cached

    fun trimMemory() {
        cached = null
    }

    suspend fun load(context: Context): List<LucideIconEntry> {
        cached?.let { return it }
        return withContext(Dispatchers.IO) {
            cached?.let { return@withContext it }
            val loaded = runCatching {
                context.assets.open(ASSET_NAME).use { input ->
                    BufferedReader(InputStreamReader(input, Charsets.UTF_8)).useLines { lines ->
                        parseLines(lines)
                    }
                }
            }.getOrDefault(emptyList())
            if (loaded.isNotEmpty()) {
                cached = loaded
            }
            loaded
        }
    }

    internal fun parseLines(lines: Sequence<String>): List<LucideIconEntry> {
        val result = ArrayList<LucideIconEntry>(2200)
        for (line in lines) {
            if (line.isBlank()) continue
            val parts = line.split('\t')
            if (parts.size < 4) continue
            val id = parts[0].trim()
            val label = parts[1].trim()
            val keywords = parts[2].trim()
            val paths = parts[3].split('|').map { it.trim() }.filter { it.isNotEmpty() }
            if (id.isNotEmpty() && paths.isNotEmpty()) {
                val displayLabel = label.ifEmpty { id }
                result += LucideIconEntry(
                    id = id,
                    label = displayLabel,
                    keywords = keywords,
                    paths = paths,
                    searchBlob = "$id $displayLabel $keywords".lowercase(),
                )
            }
        }
        return result
    }
}
