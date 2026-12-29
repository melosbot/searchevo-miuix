package com.searchevo.miuix.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlin.math.ln

/**
 * Pure-Kotlin DAG maximum-probability Chinese word segmenter backed by Jieba's prefix dictionary,
 * plus single-character segmentation mode (matching SearchEVO v4.2.2 behavior).
 */
class JiebaSegmenter(private val context: Context) {

    private class DictSnapshot(
        val prefixDict: Map<String, Int>,
        val logTotal: Double,
    )

    private val mutex = Mutex()

    @Volatile
    private var snapshot: DictSnapshot? = null

    fun trimMemory() {
        snapshot = null
    }

    suspend fun ensureLoaded(): Boolean {
        if (snapshot != null) return true
        return mutex.withLock {
            if (snapshot != null) return@withLock true
            withContext(Dispatchers.IO) {
                var sum = 0L
                var wordCount = 0
                val maxWords = 60_000
                val localDict = HashMap<String, Int>(65536)
                val ok = runCatching {
                    context.assets.open("jieba_dict.txt").use { input ->
                        BufferedReader(InputStreamReader(input, Charsets.UTF_8), 32768).useLines { lines ->
                            for (line in lines) {
                                if (wordCount >= maxWords) break
                                val firstSpace = line.indexOf(' ')
                                if (firstSpace <= 0) continue
                                val word = line.substring(0, firstSpace)
                                val secondSpace = line.indexOf(' ', firstSpace + 1)
                                val freqStr = if (secondSpace > firstSpace) {
                                    line.substring(firstSpace + 1, secondSpace)
                                } else {
                                    line.substring(firstSpace + 1)
                                }
                                val freq = freqStr.trim().toIntOrNull() ?: continue
                                localDict[word] = freq
                                sum += freq
                                wordCount++
                                for (i in 1 until word.length) {
                                    val prefix = word.substring(0, i)
                                    if (!localDict.containsKey(prefix)) {
                                        localDict[prefix] = 0
                                    }
                                }
                            }
                        }
                    }
                }.isSuccess
                if (ok && wordCount > 0) {
                    snapshot = DictSnapshot(localDict, ln(sum.coerceAtLeast(1L).toDouble()))
                    true
                } else {
                    false
                }
            }
        }
    }

    suspend fun segment(text: String, singleCharMode: Boolean = false): List<String> {
        if (text.isBlank()) return emptyList()
        if (singleCharMode) {
            return segmentSingleChar(text)
        }
        ensureLoaded()
        val activeSnapshot = snapshot
        return withContext(Dispatchers.Default) {
            segmentDag(text, activeSnapshot)
        }
    }

    private fun segmentSingleChar(text: String): List<String> {
        val result = ArrayList<String>(text.length)
        var i = 0
        while (i < text.length) {
            val cp = text.codePointAt(i)
            val charCount = Character.charCount(cp)
            val token = text.substring(i, i + charCount)
            if (token.isNotBlank()) {
                result.add(token)
            }
            i += charCount
        }
        return result
    }

    private fun segmentDag(text: String, activeSnapshot: DictSnapshot?): List<String> {
        val blocks = splitIntoBlocks(text)
        val output = ArrayList<String>()
        for (block in blocks) {
            if (block.isBlank()) continue
            if (isHanBlock(block)) {
                if (activeSnapshot != null) {
                    output.addAll(cutChineseDag(block, activeSnapshot))
                } else {
                    output.addAll(segmentSingleChar(block))
                }
            } else {
                output.addAll(splitAsciiBlock(block))
            }
        }
        return output
    }

    private fun cutChineseDag(sentence: String, activeSnapshot: DictSnapshot): List<String> {
        val dict = activeSnapshot.prefixDict
        val logTotal = activeSnapshot.logTotal
        val n = sentence.length
        val dag = Array(n) { ArrayList<Int>(4) }
        for (k in 0 until n) {
            val tmplist = dag[k]
            var i = k
            var frag = sentence.substring(k, k + 1)
            while (i < n && dict.containsKey(frag)) {
                if ((dict[frag] ?: 0) > 0) {
                    tmplist.add(i)
                }
                i++
                if (i < n) {
                    frag = sentence.substring(k, i + 1)
                }
            }
            if (tmplist.isEmpty()) {
                tmplist.add(k)
            }
        }

        val routeProb = DoubleArray(n + 1)
        val routeNext = IntArray(n)
        routeProb[n] = 0.0

        for (idx in n - 1 downTo 0) {
            var bestProb = Double.NEGATIVE_INFINITY
            var bestX = idx
            for (x in dag[idx]) {
                val freq = dict[sentence.substring(idx, x + 1)]?.coerceAtLeast(1) ?: 1
                val prob = ln(freq.toDouble()) - logTotal + routeProb[x + 1]
                if (prob > bestProb) {
                    bestProb = prob
                    bestX = x
                }
            }
            routeProb[idx] = bestProb
            routeNext[idx] = bestX
        }

        val tokens = ArrayList<String>()
        var x = 0
        while (x < n) {
            val y = routeNext[x] + 1
            tokens.add(sentence.substring(x, y))
            x = y
        }
        return tokens
    }

    private fun splitIntoBlocks(text: String): List<String> {
        val result = ArrayList<String>()
        val sb = StringBuilder()
        var currentHan: Boolean? = null
        for (ch in text) {
            val han = isHanChar(ch)
            if (currentHan != null && currentHan != han) {
                result.add(sb.toString())
                sb.clear()
            }
            sb.append(ch)
            currentHan = han
        }
        if (sb.isNotEmpty()) result.add(sb.toString())
        return result
    }

    private fun splitAsciiBlock(block: String): List<String> =
        ASCII_TOKEN_REGEX.findAll(block).map { it.value }.filter { it.isNotBlank() }.toList()

    private fun isHanBlock(block: String): Boolean = block.isNotEmpty() && isHanChar(block[0])

    private fun isHanChar(ch: Char): Boolean {
        val code = ch.code
        return code in 0x4E00..0x9FFF || code in 0x3400..0x4DBF
    }

    private companion object {
        val ASCII_TOKEN_REGEX = Regex("""https?://\S+|[A-Za-z0-9._+-]+|\S""")
    }
}
