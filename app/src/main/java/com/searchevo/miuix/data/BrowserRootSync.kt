package com.searchevo.miuix.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.json.JSONObject
import java.io.File
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

@Serializable
enum class BrowserSource(val label: String, val packageName: String) {
    CHROME("Chrome", "com.android.chrome"),
    EDGE("Edge", "com.microsoft.emmx"),
}

@Serializable
data class BrowserEntry(
    val id: String,
    val title: String,
    val url: String,
    val domain: String,
    val source: BrowserSource,
    val isBookmark: Boolean,
    val lastVisitTimeMs: Long = 0L,
    val visitCount: Int = 0,
    val fullPinyin: String = "",
    val initials: String = "",
)

data class BrowserSyncResult(
    val success: Boolean,
    val rootAvailable: Boolean,
    val bookmarkCount: Int = 0,
    val historyCount: Int = 0,
    val chromeFound: Boolean = false,
    val edgeFound: Boolean = false,
    val errorMessage: String = "",
    val syncedAtMs: Long = System.currentTimeMillis(),
)

/**
 * Bulletproof read-only Root synchronizer for Chrome (Stable/Beta/Dev/Canary) and
 * Edge (Stable/Beta/Dev/Canary) bookmarks JSON and SQLite browsing history.
 *
 * Uses `su -mm -c` (falling back to `su -c`) with automatic `find` discovery across
 * `Default`, `Profile *`, `app_chrome`, `app_edge`, and streams file contents directly
 * via stdout into our app's private cache directory — completely immune to Android 14-17
 * SELinux MCS context and `chown` permission errors!
 */
class BrowserRootSync(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val cacheStoreFile: File
        get() = File(context.filesDir, "browser_entries_cache.json")

    suspend fun loadCachedEntries(): List<BrowserEntry> = withContext(Dispatchers.IO) {
        if (!cacheStoreFile.exists()) return@withContext emptyList()
        runCatching {
            val raw = cacheStoreFile.readText(Charsets.UTF_8)
            json.decodeFromString(ListSerializer(BrowserEntry.serializer()), raw)
        }.getOrDefault(emptyList())
    }

    suspend fun clearCache() = withContext(Dispatchers.IO) {
        runCatching { cacheStoreFile.delete() }
    }

    suspend fun syncFromRoot(): Pair<BrowserSyncResult, List<BrowserEntry>> = withContext(Dispatchers.IO) {
        val suPrefix = detectSuCommand()
        if (suPrefix == null) {
            val existing = loadCachedEntries()
            return@withContext BrowserSyncResult(
                success = false,
                rootAvailable = false,
                errorMessage = "未获取到 Root (su) 权限，请在 Magisk / KernelSU / APatch 中授予本应用 Root 权限后重试。",
            ) to existing
        }

        val tmpDir = File(context.cacheDir, "root_browser_sync_${System.currentTimeMillis()}")
        tmpDir.mkdirs()

        try {
            val mergedByUrl = LinkedHashMap<String, BrowserEntry>()
            var chromeFound = false
            var edgeFound = false

            val chromePkgs = listOf(
                "com.android.chrome",
                "com.chrome.beta",
                "com.chrome.dev",
                "com.chrome.canary",
            )
            val edgePkgs = listOf(
                "com.microsoft.emmx",
                "com.microsoft.emmx.beta",
                "com.microsoft.emmx.canary",
                "com.microsoft.emmx.dev",
            )

            val discoveredFiles = discoverBrowserFiles(suPrefix, chromePkgs + edgePkgs)

            for (remotePath in discoveredFiles) {
                val isEdge = remotePath.contains("com.microsoft.emmx")
                val source = if (isEdge) BrowserSource.EDGE else BrowserSource.CHROME
                val fileName = remotePath.substringAfterLast('/')

                if (fileName == "Bookmarks") {
                    val localBm = File(tmpDir, "bm_${remotePath.hashCode()}.json")
                    if (streamFileAsRoot(suPrefix, remotePath, localBm)) {
                        if (isEdge) edgeFound = true else chromeFound = true
                        parseBookmarksJson(localBm, source).forEach { entry ->
                            mergedByUrl[entry.url] = entry
                        }
                    }
                } else if (fileName == "History") {
                    val localDb = File(tmpDir, "hs_${remotePath.hashCode()}.db")
                    if (streamFileAsRoot(suPrefix, remotePath, localDb)) {
                        // Also stream companion WAL file if present so recent uncommitted rows are visible!
                        val localWal = File(tmpDir, "${localDb.name}-wal")
                        streamFileAsRoot(suPrefix, "$remotePath-wal", localWal)

                        if (isEdge) edgeFound = true else chromeFound = true
                        parseHistorySqlite(localDb, source).forEach { entry ->
                            val existing = mergedByUrl[entry.url]
                            if (existing != null) {
                                mergedByUrl[entry.url] = existing.copy(
                                    lastVisitTimeMs = maxOf(existing.lastVisitTimeMs, entry.lastVisitTimeMs),
                                    visitCount = maxOf(existing.visitCount, entry.visitCount),
                                    title = existing.title.ifBlank { entry.title },
                                )
                            } else {
                                mergedByUrl[entry.url] = entry
                            }
                        }
                    }
                }
            }

            val finalList = mergedByUrl.values
                .sortedWith(
                    compareByDescending<BrowserEntry> { it.isBookmark }
                        .thenByDescending { it.lastVisitTimeMs }
                        .thenByDescending { it.visitCount }
                )
                .take(1000)

            runCatching {
                cacheStoreFile.writeText(
                    json.encodeToString(ListSerializer(BrowserEntry.serializer()), finalList),
                    Charsets.UTF_8,
                )
            }

            val bookmarks = finalList.count { it.isBookmark }
            val histories = finalList.count { !it.isBookmark }
            val result = BrowserSyncResult(
                success = chromeFound || edgeFound,
                rootAvailable = true,
                bookmarkCount = bookmarks,
                historyCount = histories,
                chromeFound = chromeFound,
                edgeFound = edgeFound,
                errorMessage = if (!chromeFound && !edgeFound) {
                    "已获 Root，但未在 /data/user/0 或 /data/data 下找到 Chrome / Edge 的 Bookmarks/History（请确认已安装并至少打开过一次浏览器）"
                } else {
                    ""
                },
            )
            result to finalList
        } catch (t: Throwable) {
            val existing = loadCachedEntries()
            BrowserSyncResult(
                success = false,
                rootAvailable = true,
                errorMessage = "读取浏览器数据异常：${t.message ?: t.javaClass.simpleName}",
            ) to existing
        } finally {
            runCatching { tmpDir.deleteRecursively() }
        }
    }

    /**
     * Prefers `su -mm -c` (mount-master global namespace for Magisk/KernelSU/APatch) and falls back to `su -c`.
     */
    private fun detectSuCommand(): List<String>? {
        val candidates = listOf(
            listOf("su", "-mm", "-c"),
            listOf("su", "-c"),
        )
        for (prefix in candidates) {
            val ok = runCatching {
                val proc = ProcessBuilder(prefix + "id").redirectErrorStream(true).start()
                val finished = proc.waitFor(5, TimeUnit.SECONDS)
                if (!finished) {
                    proc.destroyForcibly()
                    return@runCatching false
                }
                val output = proc.inputStream.bufferedReader().use { it.readText() }
                proc.exitValue() == 0 && output.contains("uid=0")
            }.getOrDefault(false)
            if (ok) return prefix
        }
        return null
    }

    private fun discoverBrowserFiles(suPrefix: List<String>, packages: List<String>): List<String> {
        val pkgList = packages.joinToString(" ")
        val script = """
            for pkg in $pkgList; do
              for root in /data/user/0 /data/data; do
                dir="${'$'}root/${'$'}pkg"
                if [ -d "${'$'}dir" ]; then
                  find "${'$'}dir" -maxdepth 4 \( -name "Bookmarks" -o -name "History" \) -type f 2>/dev/null
                  break
                fi
              done
            done
        """.trimIndent()
        return runCatching {
            val proc = ProcessBuilder(suPrefix + script)
                .redirectError(File("/dev/null"))
                .start()
            val readerTask = FutureTask {
                proc.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                    reader.lineSequence()
                        .map { it.trim() }
                        .filter { it.startsWith("/") && (it.endsWith("/Bookmarks") || it.endsWith("/History")) }
                        .distinct()
                        .take(64)
                        .toList()
                }
            }
            try {
                thread(isDaemon = true, name = "browser-root-discover") { readerTask.run() }
                if (!proc.waitFor(8, TimeUnit.SECONDS)) {
                    proc.destroyForcibly()
                    return@runCatching emptyList()
                }
                readerTask.get(500, TimeUnit.MILLISECONDS)
            } finally {
                if (proc.isAlive) proc.destroyForcibly()
                readerTask.cancel(true)
            }
        }.getOrDefault(emptyList())
    }

    /**
     * Streams bytes directly from `su -c "cat '<remotePath>'"` into a Kotlin-created local file.
     * Avoids `cp` / `chown` / SELinux MCS context denial issues completely!
     */
    private fun streamFileAsRoot(suPrefix: List<String>, remotePath: String, destFile: File): Boolean {
        val escaped = remotePath.replace("'", "'\\''")
        val cmd = "if [ -s '$escaped' ]; then cat '$escaped'; else exit 2; fi"
        return runCatching {
            val proc = ProcessBuilder(suPrefix + cmd)
                .redirectError(File("/dev/null"))
                .start()
            val copyTask = FutureTask {
                var total = 0L
                val buf = ByteArray(64 * 1024)
                destFile.outputStream().use { out ->
                    proc.inputStream.use { input ->
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            total += n
                            if (total > MAX_REMOTE_FILE_BYTES) {
                                proc.destroyForcibly()
                                return@FutureTask false
                            }
                            out.write(buf, 0, n)
                        }
                    }
                }
                total > 0L
            }
            val ok = try {
                thread(isDaemon = true, name = "browser-root-stream") { copyTask.run() }
                val finished = proc.waitFor(8, TimeUnit.SECONDS)
                if (!finished) {
                    proc.destroyForcibly()
                    false
                } else {
                    copyTask.get(500, TimeUnit.MILLISECONDS) && proc.exitValue() == 0 && destFile.exists() && destFile.length() > 0L
                }
            } finally {
                if (proc.isAlive) proc.destroyForcibly()
                copyTask.cancel(true)
            }
            if (!ok) destFile.delete()
            ok
        }.getOrDefault(false)
    }

    private companion object {
        const val MAX_REMOTE_FILE_BYTES = 32L * 1024L * 1024L
    }

    private fun parseBookmarksJson(file: File, source: BrowserSource): List<BrowserEntry> {
        val out = ArrayList<BrowserEntry>()
        runCatching {
            val root = JSONObject(file.readText(Charsets.UTF_8)).optJSONObject("roots") ?: return@runCatching
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val node = root.optJSONObject(key) ?: continue
                collectBookmarkNode(node, source, out)
            }
        }
        return out
    }

    private fun collectBookmarkNode(node: JSONObject, source: BrowserSource, out: MutableList<BrowserEntry>) {
        if (out.size >= 600) return
        val type = node.optString("type")
        if (type == "url") {
            val url = node.optString("url").trim()
            if (url.startsWith("http://", true) || url.startsWith("https://", true)) {
                val name = node.optString("name").trim().ifBlank { extractDomain(url) }
                val domain = extractDomain(url)
                val py = PinyinMatcher.buildIndex("$name $domain")
                val addedMicros = node.optString("date_added").toLongOrNull() ?: 0L
                out.add(
                    BrowserEntry(
                        id = "${source.name}_bm_${url.hashCode()}",
                        title = name,
                        url = url,
                        domain = domain,
                        source = source,
                        isBookmark = true,
                        lastVisitTimeMs = webkitMicrosToUnixMs(addedMicros),
                        visitCount = 1,
                        fullPinyin = py.fullPinyin,
                        initials = py.initials,
                    )
                )
            }
            return
        }
        val children = node.optJSONArray("children") ?: return
        for (i in 0 until children.length()) {
            val child = children.optJSONObject(i) ?: continue
            collectBookmarkNode(child, source, out)
        }
    }

    private fun parseHistorySqlite(dbFile: File, source: BrowserSource): List<BrowserEntry> {
        val out = ArrayList<BrowserEntry>()
        var db: SQLiteDatabase? = null
        try {
            db = SQLiteDatabase.openDatabase(
                dbFile.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS,
            )
            db.rawQuery(
                "SELECT url, title, visit_count, last_visit_time FROM urls WHERE hidden = 0 AND length(url) > 0 ORDER BY last_visit_time DESC LIMIT 420",
                null,
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val url = cursor.getString(0)?.trim().orEmpty()
                    if (!url.startsWith("http://", true) && !url.startsWith("https://", true)) continue
                    val domain = extractDomain(url)
                    val title = cursor.getString(1)?.trim().orEmpty().ifBlank { domain }
                    val visitCount = cursor.getInt(2)
                    val lastVisitMicros = cursor.getLong(3)
                    val py = PinyinMatcher.buildIndex("$title $domain")
                    out.add(
                        BrowserEntry(
                            id = "${source.name}_hs_${url.hashCode()}",
                            title = title,
                            url = url,
                            domain = domain,
                            source = source,
                            isBookmark = false,
                            lastVisitTimeMs = webkitMicrosToUnixMs(lastVisitMicros),
                            visitCount = visitCount,
                            fullPinyin = py.fullPinyin,
                            initials = py.initials,
                        )
                    )
                }
            }
        } catch (_: Throwable) {
            // Gracefully skip if SQLite file is unreadable
        } finally {
            runCatching { db?.close() }
        }
        return out
    }

    private fun webkitMicrosToUnixMs(webkitMicros: Long): Long {
        if (webkitMicros <= 0L) return 0L
        val ms = (webkitMicros / 1000L) - 11644473600000L
        return if (ms > 0L) ms else 0L
    }

    private fun extractDomain(url: String): String {
        return runCatching { Uri.parse(url).host.orEmpty().removePrefix("www.") }.getOrDefault("")
    }
}
