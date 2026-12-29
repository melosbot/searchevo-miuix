package com.searchevo.miuix.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.job
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

/**
 * Shared live search suggestion fetcher using native UTF-8 endpoints
 * (Google Firefox Suggest / Bing OpenSearch / Baidu PC Sugrec) with short failure backoff
 * so unreachable primary endpoints fall back to Baidu without blocking every keystroke.
 */
object SuggestionFetcher {

    private const val CONNECT_TIMEOUT_MS = 1_000
    private const val READ_TIMEOUT_MS = 1_400
    private const val FAILURE_BACKOFF_MS = 120_000L

    private val backoffUntilMs = ConcurrentHashMap<SuggestionSourceOption, Long>()

    fun resetBackoff() {
        backoffUntilMs.clear()
    }

    suspend fun fetch(query: String, source: SuggestionSourceOption, limit: Int = 6): List<String> =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            if (trimmed.isEmpty() || source == SuggestionSourceOption.OFF) {
                return@withContext emptyList()
            }
            when (source) {
                SuggestionSourceOption.OFF -> emptyList()
                SuggestionSourceOption.GOOGLE -> fetchWithFallback(SuggestionSourceOption.GOOGLE, trimmed, limit)
                SuggestionSourceOption.BING -> fetchWithFallback(SuggestionSourceOption.BING, trimmed, limit)
                SuggestionSourceOption.BAIDU -> fetchBaidu(trimmed, limit)
            }
        }

    private suspend fun fetchWithFallback(
        primary: SuggestionSourceOption,
        query: String,
        limit: Int,
    ): List<String> {
        val now = System.currentTimeMillis()
        val backedOff = (backoffUntilMs[primary] ?: 0L) > now
        if (!backedOff) {
            val result = when (primary) {
                SuggestionSourceOption.GOOGLE -> fetchGoogle(query, limit)
                SuggestionSourceOption.BING -> fetchBing(query, limit)
                else -> null
            }
            if (result != null) {
                backoffUntilMs.remove(primary)
                if (result.isNotEmpty()) return result
            } else {
                backoffUntilMs[primary] = System.currentTimeMillis() + FAILURE_BACKOFF_MS
            }
        }
        return fetchBaidu(query, limit)
    }

    private suspend fun fetchGoogle(query: String, limit: Int): List<String>? {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val body = httpGetUtf8("https://suggestqueries.google.com/complete/search?client=firefox&hl=zh-CN&q=$encoded")
            ?: return null
        return runCatching {
            val arr = JSONArray(body).optJSONArray(1) ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until minOf(arr.length(), limit)) {
                    val s = arr.optString(i).trim()
                    if (s.isNotEmpty() && !s.equals(query, ignoreCase = true)) add(s)
                }
            }
        }.getOrDefault(emptyList())
    }

    private suspend fun fetchBing(query: String, limit: Int): List<String>? {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val body = httpGetUtf8("https://api.bing.com/osjson.aspx?query=$encoded&language=zh-CN")
            ?: return null
        return runCatching {
            val arr = JSONArray(body).optJSONArray(1) ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until minOf(arr.length(), limit)) {
                    val s = arr.optString(i).trim()
                    if (s.isNotEmpty() && !s.equals(query, ignoreCase = true)) add(s)
                }
            }
        }.getOrDefault(emptyList())
    }

    private suspend fun fetchBaidu(query: String, limit: Int): List<String> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val body = httpGetUtf8("https://www.baidu.com/sugrec?prod=pc&wd=$encoded") ?: return emptyList()
        return runCatching {
            val arr = JSONObject(body).optJSONArray("g") ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until minOf(arr.length(), limit)) {
                    val s = arr.optJSONObject(i)?.optString("q")?.trim().orEmpty()
                    if (s.isNotEmpty() && !s.equals(query, ignoreCase = true)) add(s)
                }
            }
        }.getOrDefault(emptyList())
    }

    private suspend fun httpGetUtf8(urlStr: String): String? {
        currentCoroutineContext().ensureActive()
        val conn = runCatching {
            (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                requestMethod = "GET"
                setRequestProperty("User-Agent", "Mozilla/5.0")
            }
        }.getOrNull() ?: return null
        val handle = currentCoroutineContext().job.invokeOnCompletion { cause ->
            if (cause is CancellationException) runCatching { conn.disconnect() }
        }
        return try {
            if (conn.responseCode !in 200..299) return null
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            null
        } finally {
            handle.dispose()
            runCatching { conn.disconnect() }
        }
    }
}
