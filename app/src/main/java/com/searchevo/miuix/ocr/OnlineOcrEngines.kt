package com.searchevo.miuix.ocr

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.util.Base64
import com.searchevo.miuix.data.OcrConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Online OCR clients (Baidu General / Accurate, iFLYTEK WebAPI) and CopyEVO external IPC bridge,
 * restoring original SearchEVO v4.2.2 online protocols cleanly without extra network dependencies.
 */
object OnlineOcrEngines {

    const val COPY_EVO_PACKAGE = "com.jwg.copyevo"
    const val COPY_EVO_ACTION_OCR = "com.jwg.copyevo.action.OCR"

    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 20_000
    private const val MAX_COPY_EVO_CHARS = 512 * 1024
    private const val MAX_COPY_EVO_NODES = 2_000

    private data class CachedToken(
        val accessToken: String,
        val expiresAtMs: Long,
    )

    private data class EncodedImagePayload(
        val base64Jpeg: String,
        val scaleX: Float,
        val scaleY: Float,
    )

    private val baiduTokenCache = ConcurrentHashMap<String, CachedToken>()

    fun isCopyEvoInstalled(context: Context): Boolean {
        val pm = context.packageManager
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(COPY_EVO_PACKAGE, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(COPY_EVO_PACKAGE, 0)
            }
            true
        }.getOrDefault(false)
    }

    fun copyEvoIntent(context: Context): Intent = Intent(COPY_EVO_ACTION_OCR).apply {
        setPackage(COPY_EVO_PACKAGE)
        putExtra("callerPackage", context.packageName)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun isCopyEvoResult(intent: Intent): Boolean = intent.action == Intent.ACTION_VIEW &&
        (intent.getBooleanExtra("isCopyEVO", false) || intent.data?.let {
            it.scheme == "searchevo" && it.host == "main" && it.path == "/screenContent"
        } == true)

    suspend fun parseCopyEvoIntent(context: Context, intent: Intent): List<OcrTextBlock>? = withContext(Dispatchers.IO) {
        if (!isCopyEvoResult(intent)) return@withContext null
        val inline = intent.getStringExtra("ScreenContentNodeJson")?.trim().orEmpty()
        val rawJson = if (inline.startsWith('[')) {
            inline.takeIf { it.length <= MAX_COPY_EVO_CHARS }
        } else {
            val uri = when {
                inline.startsWith("content://") -> Uri.parse(inline)
                intent.data?.scheme == "content" -> intent.data
                else -> intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
            }
            readCopyEvoContent(context, intent, uri)
        }
        rawJson?.let(::parseCopyEvoNodesJson)
    }

    private fun readCopyEvoContent(context: Context, intent: Intent, uri: Uri?): String? {
        if (uri?.scheme != "content" || intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION == 0) return null
        val authority = uri.authority ?: return null
        if (context.packageManager.resolveContentProvider(authority, 0)?.packageName != COPY_EVO_PACKAGE) return null
        return runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { reader ->
                val output = StringBuilder()
                val buffer = CharArray(4_096)
                while (true) {
                    val count = reader.read(buffer)
                    if (count == -1) break
                    if (output.length + count > MAX_COPY_EVO_CHARS) return null
                    output.append(buffer, 0, count)
                }
                output.toString()
            }
        }.getOrNull()
    }

    fun parseCopyEvoNodesJson(rawJson: String): List<OcrTextBlock>? {
        if (rawJson.length > MAX_COPY_EVO_CHARS) return null
        return runCatching {
            val arr = JSONArray(rawJson)
            val count = minOf(arr.length(), MAX_COPY_EVO_NODES)
            val blocks = ArrayList<OcrTextBlock>(count)
            for (i in 0 until count) {
                val obj = arr.optJSONObject(i) ?: continue
                val text = obj.optString("content").trim()
                if (text.isEmpty()) continue
                val left = obj.optInt("left", -1)
                val top = obj.optInt("top", -1)
                val width = obj.optInt("width", 0)
                val height = obj.optInt("height", 0)
                if (left < 0 || top < 0 || width !in 1..Int.MAX_VALUE - left || height !in 1..Int.MAX_VALUE - top) continue
                blocks.add(
                    OcrTextBlock(
                        rect = Rect(left, top, left + width, top + height),
                        text = text,
                        confidence = 1.0f,
                    ),
                )
            }
            blocks.sortedWith(compareBy<OcrTextBlock> { it.rect.top / 24 }.thenBy { it.rect.left })
        }.getOrNull()
    }

    suspend fun recognizeBaidu(
        bitmap: Bitmap,
        config: OcrConfig,
        highPrecision: Boolean,
    ): OcrRecognitionOutput = withContext(Dispatchers.IO) {
        val apiKey = config.baiduApiKey.trim()
        val secretKey = config.baiduSecretKey.trim()
        if (apiKey.isEmpty() || secretKey.isEmpty()) {
            error("请先在「设置 → 识屏与扫码」填写百度 OCR API Key 与 Secret Key")
        }

        val start = System.currentTimeMillis()
        val payload = encodeBitmapForUpload(bitmap, maxLongEdge = 2400, jpegQuality = 88)
        val encodedImage = URLEncoder.encode(payload.base64Jpeg, "UTF-8")
        val body = "image=$encodedImage&detect_direction=false"

        val endpoint = if (highPrecision) {
            "https://aip.baidubce.com/rest/2.0/ocr/v1/accurate"
        } else {
            "https://aip.baidubce.com/rest/2.0/ocr/v1/general"
        }

        var token = fetchBaiduToken(apiKey, secretKey, forceRefresh = false)
        var json = JSONObject(postForm("$endpoint?access_token=${URLEncoder.encode(token, "UTF-8")}", body))
        val errCode = json.optInt("error_code", 0)
        if (errCode == 110 || errCode == 111) {
            token = fetchBaiduToken(apiKey, secretKey, forceRefresh = true)
            json = JSONObject(postForm("$endpoint?access_token=${URLEncoder.encode(token, "UTF-8")}", body))
        }
        val finalErr = json.optInt("error_code", 0)
        if (finalErr != 0) {
            val msg = json.optString("error_msg").ifBlank { "未知错误($finalErr)" }
            error("百度 OCR 调用失败: $msg")
        }

        val maxW = bitmap.width
        val maxH = bitmap.height
        val blocks = parseBaiduWordsResult(json, payload.scaleX, payload.scaleY, maxW, maxH)

        val elapsed = System.currentTimeMillis() - start
        OcrRecognitionOutput(
            blocks = blocks,
            totalMs = elapsed,
            backendLabel = if (highPrecision) "百度高精度" else "百度标准版",
        )
    }

    suspend fun recognizeXunfei(
        bitmap: Bitmap,
        config: OcrConfig,
    ): OcrRecognitionOutput = withContext(Dispatchers.IO) {
        val appId = config.xunfeiAppId.trim()
        val apiKey = config.xunfeiApiKey.trim()
        if (appId.isEmpty() || apiKey.isEmpty()) {
            error("请先在「设置 → 识屏与扫码」填写讯飞 OCR AppID 与 APIKey")
        }

        val start = System.currentTimeMillis()
        val payload = encodeBitmapForUpload(bitmap, maxLongEdge = 2048, jpegQuality = 85)
        val curTime = (System.currentTimeMillis() / 1000L).toString()
        val xParam = Base64.encodeToString(
            """{"location":"true","language":"cn|en"}""".toByteArray(Charsets.UTF_8),
            Base64.NO_WRAP,
        )
        val checkSum = md5Hex(apiKey + curTime + xParam)
        val headers = mapOf(
            "X-Appid" to appId,
            "X-CurTime" to curTime,
            "X-Param" to xParam,
            "X-CheckSum" to checkSum,
        )
        val body = "image=${URLEncoder.encode(payload.base64Jpeg, "UTF-8")}"
        val raw = postForm("https://webapi.xfyun.cn/v1/service/v1/ocr/general", body, headers)
        val json = JSONObject(raw)
        val code = json.optString("code")
        if (code != "0") {
            val desc = json.optString("desc").ifBlank { "错误码 $code" }
            error("讯飞 OCR 调用失败: $desc")
        }

        val maxW = bitmap.width
        val maxH = bitmap.height
        val blocks = ArrayList<OcrTextBlock>()
        val data = json.optJSONObject("data")
        val blockArr = data?.optJSONArray("block") ?: JSONArray()
        for (bi in 0 until blockArr.length()) {
            val blockObj = blockArr.optJSONObject(bi) ?: continue
            val lines = blockObj.optJSONArray("line") ?: continue
            for (li in 0 until lines.length()) {
                val lineObj = lines.optJSONObject(li) ?: continue
                val words = lineObj.optJSONArray("word") ?: continue
                val textBuf = StringBuilder()
                var minL = Int.MAX_VALUE
                var minT = Int.MAX_VALUE
                var maxR = Int.MIN_VALUE
                var maxB = Int.MIN_VALUE
                for (wi in 0 until words.length()) {
                    val wObj = words.optJSONObject(wi) ?: continue
                    val wText = wObj.optString("content")
                    if (wText.isBlank()) continue
                    if (textBuf.isNotEmpty() && wText.first().isLetterOrDigit() && textBuf.last().isLetterOrDigit()) {
                        textBuf.append(' ')
                    }
                    textBuf.append(wText.trim())
                    val loc = wObj.optJSONObject("location") ?: continue
                    val tl = loc.optJSONObject("top_left")
                    val rb = loc.optJSONObject("right_bottom")
                    if (tl != null && rb != null) {
                        minL = min(minL, tl.optInt("x", 0))
                        minT = min(minT, tl.optInt("y", 0))
                        maxR = max(maxR, rb.optInt("x", 0))
                        maxB = max(maxB, rb.optInt("y", 0))
                    }
                }
                val finalText = textBuf.toString().trim()
                if (finalText.isEmpty() || minL == Int.MAX_VALUE || maxR <= minL || maxB <= minT) continue
                val l = (minL * payload.scaleX).roundToInt().coerceIn(0, maxW - 1)
                val t = (minT * payload.scaleY).roundToInt().coerceIn(0, maxH - 1)
                val r = (maxR * payload.scaleX).roundToInt().coerceIn(l + 1, maxW)
                val b = (maxB * payload.scaleY).roundToInt().coerceIn(t + 1, maxH)
                blocks.add(OcrTextBlock(Rect(l, t, r, b), finalText, 1.0f))
            }
        }

        val elapsed = System.currentTimeMillis() - start
        OcrRecognitionOutput(
            blocks = blocks,
            totalMs = elapsed,
            backendLabel = "讯飞在线",
        )
    }

    private fun fetchBaiduToken(apiKey: String, secretKey: String, forceRefresh: Boolean): String {
        val cacheKey = "$apiKey:$secretKey"
        val now = System.currentTimeMillis()
        if (!forceRefresh) {
            baiduTokenCache[cacheKey]?.let { cached ->
                if (now < cached.expiresAtMs - 60_000L) {
                    return cached.accessToken
                }
            }
        }
        val tokenBody = "grant_type=client_credentials" +
            "&client_id=${URLEncoder.encode(apiKey, "UTF-8")}" +
            "&client_secret=${URLEncoder.encode(secretKey, "UTF-8")}"
        val raw = postForm("https://aip.baidubce.com/oauth/2.0/token", tokenBody)
        val json = JSONObject(raw)
        val token = json.optString("access_token")
        if (token.isBlank()) {
            val err = json.optString("error_description").ifBlank { json.optString("error").ifBlank { "获取 Token 失败" } }
            error("百度鉴权失败: $err")
        }
        val expiresSec = json.optLong("expires_in", 2_592_000L)
        baiduTokenCache[cacheKey] = CachedToken(token, now + expiresSec * 1000L)
        return token
    }

    private fun postForm(
        urlStr: String,
        body: String,
        extraHeaders: Map<String, String> = emptyMap(),
    ): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            doOutput = true
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=utf-8")
            extraHeaders.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        return try {
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299 && text.isBlank()) {
                error("HTTP $code")
            }
            text
        } finally {
            conn.disconnect()
        }
    }

    private fun encodeBitmapForUpload(
        bitmap: Bitmap,
        maxLongEdge: Int,
        jpegQuality: Int,
    ): EncodedImagePayload {
        val w = bitmap.width
        val h = bitmap.height
        val longEdge = max(w, h)
        val working: Bitmap
        val recycled: Boolean
        if (longEdge > maxLongEdge) {
            val ratio = maxLongEdge.toFloat() / longEdge.toFloat()
            val nw = (w * ratio).roundToInt().coerceAtLeast(1)
            val nh = (h * ratio).roundToInt().coerceAtLeast(1)
            working = Bitmap.createScaledBitmap(bitmap, nw, nh, true)
            recycled = working !== bitmap
        } else {
            working = bitmap
            recycled = false
        }
        val scaleX = w.toFloat() / working.width.toFloat()
        val scaleY = h.toFloat() / working.height.toFloat()
        val baos = ByteArrayOutputStream()
        try {
            working.compress(Bitmap.CompressFormat.JPEG, jpegQuality, baos)
        } finally {
            if (recycled) working.recycle()
        }
        val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        return EncodedImagePayload(base64Jpeg = b64, scaleX = scaleX, scaleY = scaleY)
    }

    internal fun parseBaiduWordsResult(
        json: JSONObject,
        scaleX: Float,
        scaleY: Float,
        maxW: Int,
        maxH: Int,
    ): List<OcrTextBlock> {
        if (maxW <= 0 || maxH <= 0) return emptyList()
        val wordsResult = json.optJSONArray("words_result") ?: return emptyList()
        val blocks = ArrayList<OcrTextBlock>(wordsResult.length())
        for (i in 0 until wordsResult.length()) {
            val item = wordsResult.optJSONObject(i) ?: continue
            val text = item.optString("words").trim()
            if (text.isEmpty()) continue
            val loc = item.optJSONObject("location") ?: continue
            val l = (loc.optDouble("left", 0.0) * scaleX).roundToInt().coerceIn(0, maxW - 1)
            val t = (loc.optDouble("top", 0.0) * scaleY).roundToInt().coerceIn(0, maxH - 1)
            val w = (loc.optDouble("width", 0.0) * scaleX).roundToInt().coerceAtLeast(1)
            val h = (loc.optDouble("height", 0.0) * scaleY).roundToInt().coerceAtLeast(1)
            val r = (l + w).coerceIn(l + 1, maxW)
            val b = (t + h).coerceIn(t + 1, maxH)
            blocks.add(OcrTextBlock(Rect(l, t, r, b), text, 1.0f))
        }
        return blocks
    }

    private fun md5Hex(input: String): String {
        val digest = MessageDigest.getInstance("MD5").digest(input.toByteArray(Charsets.UTF_8))
        val sb = StringBuilder(digest.size * 2)
        for (b in digest) {
            sb.append(String.format("%02x", b.toInt() and 0xFF))
        }
        return sb.toString()
    }
}
