package com.searchevo.miuix.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

/**
 * Manages high-definition custom PNG icons (up to 256x256), HD website favicons
 * (`apple-touch-icon` / 256px Google S2 / high-res site icons), and extracted app icons.
 */
object IconStorage {

    private const val TARGET_ICON_PX = 256
    private val bitmapCache = ConcurrentHashMap<String, Bitmap>()

    private fun iconDir(context: Context): File =
        File(context.filesDir, "custom_icons").apply { mkdirs() }

    fun getCachedBitmap(path: String): Bitmap? {
        if (path.isBlank()) return null
        return bitmapCache[path]
    }

    fun loadBitmap(path: String): Bitmap? {
        if (path.isBlank()) return null
        bitmapCache[path]?.let { return it }
        val file = File(path)
        if (!file.exists()) return null
        return runCatching {
            BitmapFactory.decodeFile(path)?.also { bitmapCache[path] = it }
        }.getOrNull()
    }

    suspend fun saveIconFromUri(context: Context, uri: Uri, key: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            val maxDim = maxOf(opts.outWidth, opts.outHeight).coerceAtLeast(1)
            val sample = (maxDim / 512).coerceAtLeast(1)
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val raw = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return@withContext null

            val scaled = scaleSquareFit(raw, TARGET_ICON_PX)
            if (scaled !== raw) raw.recycle()
            saveBitmap(context, scaled, key)
        }.getOrNull()
    }

    suspend fun saveIconFromPackage(context: Context, packageName: String, key: String): String? = withContext(Dispatchers.IO) {
        if (packageName.isBlank()) return@withContext null
        runCatching {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            val bmp = drawableToHighResBitmap(drawable, TARGET_ICON_PX)
            saveBitmap(context, bmp, key)
        }.getOrNull()
    }

    /**
     * Fetches the highest-clarity available website icon (`apple-touch-icon`, HTML HD `<link rel="icon">`,
     * Google S2 256px, DuckDuckGo, or favicon.ico) and picks the sharpest decoded bitmap.
     */
    suspend fun fetchFaviconForUrl(context: Context, urlOrTemplate: String, key: String): String? = withContext(Dispatchers.IO) {
        val host = runCatching {
            val clean = urlOrTemplate.trim().replace("{query}", "a").replace("%s", "a")
            val normalized = if (clean.contains("://")) clean else "https://$clean"
            URL(normalized).host
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: return@withContext null

        val candidateUrls = LinkedHashSet<String>()
        // 1) Try discovering HD apple-touch-icon / large icon from homepage HTML
        discoverHtmlIconUrls(host).forEach { candidateUrls.add(it) }
        // 2) Standard high-resolution endpoints
        candidateUrls.add("https://$host/apple-touch-icon.png")
        candidateUrls.add("https://$host/apple-touch-icon-precomposed.png")
        candidateUrls.add("https://www.google.com/s2/favicons?domain=$host&sz=256")
        candidateUrls.add("https://favicon.im/$host?larger=true")
        candidateUrls.add("https://icons.duckduckgo.com/ip3/$host.ico")
        candidateUrls.add("https://$host/favicon.ico")

        var bestBmp: Bitmap? = null
        var bestPixels = 0

        for (iconUrl in candidateUrls) {
            val bmp = downloadBitmap(iconUrl) ?: continue
            val pixels = bmp.width * bmp.height
            if (pixels > bestPixels) {
                bestBmp?.recycle()
                bestBmp = bmp
                bestPixels = pixels
                // Stop early once we have a guaranteed crisp HD icon (>= 128x128)
                if (bmp.width >= 128 && bmp.height >= 128) break
            } else {
                bmp.recycle()
            }
        }

        val chosen = bestBmp ?: return@withContext null
        val finalBmp = scaleSquareFit(chosen, TARGET_ICON_PX)
        if (finalBmp !== chosen) chosen.recycle()
        saveBitmap(context, finalBmp, key)
    }

    private fun discoverHtmlIconUrls(host: String): List<String> {
        return runCatching {
            val conn = (URL("https://$host/").openConnection() as HttpURLConnection).apply {
                connectTimeout = 2000
                readTimeout = 2000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36")
            }
            try {
                if (conn.responseCode !in 200..299) return@runCatching emptyList()
                val buf = ByteArray(32 * 1024)
                val read = conn.inputStream.read(buf)
                if (read <= 0) return@runCatching emptyList()
                val head = String(buf, 0, read, Charsets.UTF_8)
                val linkRegex = Regex("""<link\b[^>]*rel=["'][^"']*(?:apple-touch-icon|icon)[^"']*["'][^>]*>""", RegexOption.IGNORE_CASE)
                val hrefRegex = Regex("""href=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                val found = ArrayList<String>()
                for (m in linkRegex.findAll(head)) {
                    val tag = m.value
                    val href = hrefRegex.find(tag)?.groupValues?.getOrNull(1)?.trim() ?: continue
                    if (href.endsWith(".svg", ignoreCase = true) || href.startsWith("data:", ignoreCase = true)) continue
                    val full = when {
                        href.startsWith("http://", true) || href.startsWith("https://", true) -> href
                        href.startsWith("//") -> "https:$href"
                        href.startsWith("/") -> "https://$host$href"
                        else -> "https://$host/$href"
                    }
                    if (tag.contains("apple-touch-icon", ignoreCase = true)) {
                        found.add(0, full)
                    } else {
                        found.add(full)
                    }
                }
                found.take(4)
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(emptyList())
    }

    private fun downloadBitmap(iconUrl: String): Bitmap? {
        return runCatching {
            val conn = (URL(iconUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 2200
                readTimeout = 2200
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Mozilla/5.0")
            }
            try {
                if (conn.responseCode !in 200..299) return@runCatching null
                val bytes = conn.inputStream.use { it.readBytes() }
                if (bytes.size < 64) return@runCatching null
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    suspend fun saveIconBytes(context: Context, bytes: ByteArray, key: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@withContext null
            val scaled = scaleSquareFit(bmp, TARGET_ICON_PX)
            if (scaled !== bmp) bmp.recycle()
            saveBitmap(context, scaled, key)
        }.getOrNull()
    }

    suspend fun saveCustomBitmap(context: Context, bitmap: Bitmap, key: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val scaled = scaleSquareFit(bitmap, TARGET_ICON_PX)
            if (scaled !== bitmap) bitmap.recycle()
            saveBitmap(context, scaled, key)
        }.getOrNull()
    }

    private fun drawableToHighResBitmap(drawable: Drawable, targetPx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return scaleSquareFit(drawable.bitmap, targetPx)
        }
        val bmp = Bitmap.createBitmap(targetPx, targetPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, targetPx, targetPx)
        drawable.draw(canvas)
        return bmp
    }

    private fun saveBitmap(context: Context, bmp: Bitmap, key: String): String {
        val safeKey = key.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "icon_${System.currentTimeMillis()}" }
        val file = File(iconDir(context), "${safeKey}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmapCache[file.absolutePath] = bmp
        return file.absolutePath
    }

    private fun scaleSquareFit(src: Bitmap, maxEdge: Int): Bitmap {
        val w = src.width
        val h = src.height
        if (w <= maxEdge && h <= maxEdge) return src
        val ratio = maxEdge.toFloat() / maxOf(w, h).toFloat()
        val nw = (w * ratio).toInt().coerceAtLeast(1)
        val nh = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, nw, nh, true)
    }
}
