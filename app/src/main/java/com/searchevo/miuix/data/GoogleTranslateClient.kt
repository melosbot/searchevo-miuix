package com.searchevo.miuix.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

enum class TranslateTargetLang(val code: String, val label: String) {
    AUTO("auto", "自动"),
    ZH_CN("zh-CN", "中文"),
    EN("en", "英文"),
    JA("ja", "日文"),
    KO("ko", "韩文"),
}

data class TranslateResult(
    val translatedText: String,
    val detectedSourceLang: String,
    val targetLang: String,
)

/**
 * Lightweight Google Translate HTTP API client (zero WebView / zero browser window),
 * using `translate.googleapis.com` gtx endpoint with `clients5.google.com` fallback.
 */
object GoogleTranslateClient {

    private const val CONNECT_TIMEOUT_MS = 6_000
    private const val READ_TIMEOUT_MS = 8_000

    fun resolveTargetCode(sourceText: String, requested: TranslateTargetLang): String {
        if (requested != TranslateTargetLang.AUTO) return requested.code
        var hanCount = 0
        var latinCount = 0
        for (ch in sourceText) {
            val code = ch.code
            when {
                code in 0x4E00..0x9FFF || code in 0x3400..0x4DBF -> hanCount++
                ch in 'A'..'Z' || ch in 'a'..'z' -> latinCount++
            }
        }
        return if (hanCount > 0 && hanCount * 2 >= latinCount) "en" else "zh-CN"
    }

    fun formatLangDisplay(code: String): String = when (code.lowercase()) {
        "zh-cn", "zh" -> "中文"
        "zh-tw" -> "繁体中文"
        "en" -> "英文"
        "ja" -> "日文"
        "ko" -> "韩文"
        "fr" -> "法文"
        "de" -> "德文"
        "es" -> "西班牙文"
        "ru" -> "俄文"
        "auto", "" -> "自动"
        else -> code
    }

    suspend fun translate(
        text: String,
        target: TranslateTargetLang = TranslateTargetLang.AUTO,
    ): Result<TranslateResult> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = text.trim()
            require(trimmed.isNotEmpty()) { "请输入或粘贴要翻译的文本" }

            val targetCode = resolveTargetCode(trimmed, target)
            val encoded = URLEncoder.encode(trimmed, Charsets.UTF_8.name())
            val body = "q=$encoded"

            val primary = runCatching {
                val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=$targetCode&dt=t"
                postForm(url, body)?.let { parseGtxResponse(it, targetCode) }
            }.getOrNull()

            if (primary != null) return@runCatching primary

            val fallback = runCatching {
                val url = "https://clients5.google.com/translate_a/t?client=dict-chrome-ex&sl=auto&tl=$targetCode"
                postForm(url, body)?.let { parseClients5Response(it, targetCode) }
            }.getOrNull()

            fallback ?: error("无法连接谷歌翻译接口，请检查网络或代理设置")
        }
    }

    private fun postForm(endpoint: String, formBody: String): String? {
        val conn = (URL(endpoint).openConnection() as HttpURLConnection)
        return try {
            conn.requestMethod = "POST"
            conn.connectTimeout = CONNECT_TIMEOUT_MS
            conn.readTimeout = READ_TIMEOUT_MS
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
            conn.setRequestProperty("User-Agent", "Mozilla/5.0")
            conn.outputStream.use { it.write(formBody.toByteArray(Charsets.UTF_8)) }
            if (conn.responseCode !in 200..299) return null
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    internal fun parseGtxResponse(rawJson: String, targetLang: String): TranslateResult? {
        return runCatching {
            val root = JSONArray(rawJson)
            val sentences = root.optJSONArray(0) ?: return null
            val sb = StringBuilder()
            for (i in 0 until sentences.length()) {
                val seg = sentences.optJSONArray(i) ?: continue
                val piece = seg.optString(0)
                if (piece.isNotEmpty()) sb.append(piece)
            }
            val translated = sb.toString().trim()
            if (translated.isEmpty()) return null
            val detected = root.optString(2).trim().ifEmpty { "auto" }
            TranslateResult(
                translatedText = translated,
                detectedSourceLang = detected,
                targetLang = targetLang,
            )
        }.getOrNull()
    }

    internal fun parseClients5Response(rawJson: String, targetLang: String): TranslateResult? {
        return runCatching {
            val root = JSONArray(rawJson)
            if (root.length() == 0) return null
            val sb = StringBuilder()
            var detected = "auto"
            for (i in 0 until root.length()) {
                val item = root.opt(i)
                when (item) {
                    is JSONArray -> {
                        val piece = item.optString(0)
                        if (piece.isNotEmpty()) sb.append(piece)
                        val lang = item.optString(1).trim()
                        if (lang.isNotEmpty() && detected == "auto") detected = lang
                    }
                    is String -> if (item.isNotEmpty()) sb.append(item)
                }
            }
            val translated = sb.toString().trim()
            if (translated.isEmpty()) return null
            TranslateResult(
                translatedText = translated,
                detectedSourceLang = detected,
                targetLang = targetLang,
            )
        }.getOrNull()
    }
}
