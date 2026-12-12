package com.searchevo.miuix.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Shared live search suggestion fetcher using native UTF-8 endpoints
 * (Google Firefox Suggest / Bing OpenSearch / Baidu PC Sugrec) so Chinese
 * characters never suffer GBK garbling.
 */
object SuggestionFetcher {

    suspend fun fetch(query: String, source: SuggestionSourceOption, limit: Int = 6): List<String> =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            if (trimmed.isEmpty() || source == SuggestionSourceOption.OFF) {
                return@withContext emptyList()
            }
            when (source) {
                SuggestionSourceOption.OFF -> emptyList()
                SuggestionSourceOption.GOOGLE -> fetchGoogle(trimmed, limit).ifEmpty { fetchBaidu(trimmed, limit) }
                SuggestionSourceOption.BING -> fetchBing(trimmed, limit).ifEmpty { fetchBaidu(trimmed, limit) }
                SuggestionSourceOption.BAIDU -> fetchBaidu(trimmed, limit)
            }
        }

    private fun fetchGoogle(query: String, limit: Int): List<String> {
        return runCatching {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val conn = (URL("https://suggestqueries.google.com/complete/search?client=firefox&hl=zh-CN&q=$encoded").openConnection() as HttpURLConnection).apply {
                connectTimeout = 1200
                readTimeout = 1500
                requestMethod = "GET"
                setRequestProperty("User-Agent", "Mozilla/5.0")
            }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            conn.disconnect()
            val arr = JSONArray(body).optJSONArray(1) ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until minOf(arr.length(), limit)) {
                    val s = arr.optString(i).trim()
                    if (s.isNotEmpty() && !s.equals(query, ignoreCase = true)) add(s)
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun fetchBing(query: String, limit: Int): List<String> {
        return runCatching {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val conn = (URL("https://api.bing.com/osjson.aspx?query=$encoded&language=zh-CN").openConnection() as HttpURLConnection).apply {
                connectTimeout = 1200
                readTimeout = 1500
                requestMethod = "GET"
                setRequestProperty("User-Agent", "Mozilla/5.0")
            }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            conn.disconnect()
            val arr = JSONArray(body).optJSONArray(1) ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until minOf(arr.length(), limit)) {
                    val s = arr.optString(i).trim()
                    if (s.isNotEmpty() && !s.equals(query, ignoreCase = true)) add(s)
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun fetchBaidu(query: String, limit: Int): List<String> {
        return runCatching {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val conn = (URL("https://www.baidu.com/sugrec?prod=pc&wd=$encoded").openConnection() as HttpURLConnection).apply {
                connectTimeout = 1200
                readTimeout = 1500
                requestMethod = "GET"
                setRequestProperty("User-Agent", "Mozilla/5.0")
            }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            conn.disconnect()
            val arr = JSONObject(body).optJSONArray("g") ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until minOf(arr.length(), limit)) {
                    val s = arr.optJSONObject(i)?.optString("q")?.trim().orEmpty()
                    if (s.isNotEmpty() && !s.equals(query, ignoreCase = true)) add(s)
                }
            }
        }.getOrDefault(emptyList())
    }
}
