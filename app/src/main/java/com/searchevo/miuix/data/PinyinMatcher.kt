package com.searchevo.miuix.data

object PinyinMatcher {

    data class PinyinIndex(
        val fullPinyin: String,
        val initials: String,
    )

    private data class Phrase(val word: String, val index: PinyinIndex)

    // Created once, on first Han text. The generator groups characters by syllable and
    // orders exceptions longest first, so a word can override a single character reading.
    private object Dictionary {
        val syllables = arrayOfNulls<String>(0xa000 - 0x3400)
        val phrases = HashMap<Char, MutableList<Phrase>>()

        init {
            val stream = checkNotNull(PinyinMatcher::class.java.getResourceAsStream("/searchevo/pinyin.txt"))
            stream.bufferedReader().forEachLine { line ->
                val parts = line.split(' ')
                if (parts.size == 2) {
                    for (c in parts[1]) syllables[c.code - 0x3400] = parts[0]
                } else {
                    phrases.getOrPut(line.first()) { ArrayList() }
                        .add(Phrase(parts[0], PinyinIndex(parts[1], parts[2])))
                }
            }
        }
    }

    fun buildIndex(text: String): PinyinIndex {
        if (text.isBlank()) return PinyinIndex("", "")
        val full = StringBuilder()
        val initials = StringBuilder()
        var offset = 0
        while (offset < text.length) {
            val ch = text[offset]
            if (isHanChar(ch)) {
                val phrase = Dictionary.phrases[ch]?.firstOrNull { text.startsWith(it.word, offset) }
                if (phrase != null) {
                    full.append(phrase.index.fullPinyin)
                    initials.append(phrase.index.initials)
                    offset += phrase.word.length
                    continue
                }
                Dictionary.syllables[ch.code - 0x3400]?.let { py ->
                    full.append(py)
                    initials.append(py[0])
                }
            } else if (ch.isLetterOrDigit()) {
                val lower = ch.lowercaseChar()
                full.append(lower)
                initials.append(lower)
            }
            offset++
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
        return scoreNormalized(query.trim().lowercase(), label.lowercase(), fullPinyin, initials, extra.lowercase())
    }

    internal fun scoreNormalized(
        q: String,
        lowerLabel: String,
        fullPinyin: String,
        initials: String,
        lowerExtra: String,
    ): Int {
        if (q.isEmpty()) return 1
        if (lowerLabel == q) return 1000
        if (lowerLabel.startsWith(q)) return 850
        if (lowerLabel.contains(q)) return 700

        if (initials.startsWith(q)) return 650
        if (fullPinyin.startsWith(q)) return 620
        if (initials.contains(q)) return 520
        if (fullPinyin.contains(q)) return 480

        if (isSubsequence(q, initials)) return 360
        if (lowerExtra.contains(q)) return 260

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
