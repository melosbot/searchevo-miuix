package com.searchevo.miuix.data

import android.icu.text.Transliterator
import android.os.Build

object PinyinMatcher {

    data class PinyinIndex(
        val fullPinyin: String,
        val initials: String,
    )

    private val hanToLatin: Transliterator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                Transliterator.getInstance("Han-Latin; NFD; [:Nonspacing Mark:] Remove; NFC")
            }.getOrNull()
        } else {
            null
        }
    }

    fun buildIndex(text: String): PinyinIndex {
        if (text.isBlank()) return PinyinIndex("", "")
        val full = StringBuilder()
        val initials = StringBuilder()
        val transliterator = hanToLatin

        for (ch in text) {
            if (isHanChar(ch) && transliterator != null) {
                val py = transliterator.transliterate(ch.toString())
                    .lowercase()
                    .filter { it in 'a'..'z' }
                if (py.isNotEmpty()) {
                    full.append(py)
                    initials.append(py[0])
                }
            } else if (ch.isLetterOrDigit()) {
                val lower = ch.lowercaseChar()
                full.append(lower)
                initials.append(lower)
            }
        }
        return PinyinIndex(full.toString(), initials.toString())
    }

    /**
     * Returns match score (> 0 means matched, higher is better), or 0 if not matched.
     */
    fun score(
        query: String,
        label: String,
        fullPinyin: String,
        initials: String,
        extra: String = "",
    ): Int {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return 1

        val lowerLabel = label.lowercase()
        if (lowerLabel == q) return 1000
        if (lowerLabel.startsWith(q)) return 850
        if (lowerLabel.contains(q)) return 700

        if (initials.startsWith(q)) return 650
        if (fullPinyin.startsWith(q)) return 620
        if (initials.contains(q)) return 520
        if (fullPinyin.contains(q)) return 480

        if (isSubsequence(q, initials)) return 360
        if (extra.isNotEmpty() && extra.lowercase().contains(q)) return 260

        return 0
    }

    private fun isSubsequence(needle: String, haystack: String): Boolean {
        if (needle.isEmpty() || needle.length > haystack.length) return false
        var i = 0
        for (ch in haystack) {
            if (ch == needle[i]) {
                i++
                if (i == needle.length) return true
            }
        }
        return false
    }

    private fun isHanChar(ch: Char): Boolean {
        val code = ch.code
        return code in 0x4E00..0x9FFF || code in 0x3400..0x4DBF
    }
}
