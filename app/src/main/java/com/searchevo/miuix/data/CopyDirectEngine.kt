package com.searchevo.miuix.data

import android.content.Intent
import java.net.URLEncoder

data class CopyDirectRule(
    val name: String,
    val packageName: String,
    val triggers: List<String>,
    val extract: List<String> = emptyList(),
    val template: String = "",
    val parse: Boolean = false,
    val isIntentUri: Boolean = false,
    val action: String = Intent.ACTION_VIEW,
    val encodeInput: Boolean = false,
    val optional: Set<String> = emptySet(),
    val extras: Map<String, String> = emptyMap(),
    val skipUrlText: Boolean = false,
) {
    internal val triggerRegexes: List<Regex> by lazy { triggers.map(::Regex) }
    internal val extractRegexes: List<Regex> by lazy { extract.map(::Regex) }
}

data class CopyDirectCandidate(
    val appName: String,
    val packageName: String,
    val action: String,
    val destinationUri: String,
    val isIntentUri: Boolean,
    val extras: Map<String, String>,
)

data class CopyDirectMatch(
    val appName: String,
    val packageName: String,
    val intent: Intent,
    val sourceText: String,
)

/**
 * Pure Kotlin local Copy Direct rule matcher and template expander.
 * Supports TaplusEnhance / HyperCopy rule fields and placeholders with zero external dependencies.
 */
object CopyDirectEngine {

    const val MAX_INPUT_LENGTH = 4096

    private val webUrlRegex = Regex(
        """https?://[^\s<>"“”‘’\p{IsHan}，。！？；：、（）【】]+""",
        RegexOption.IGNORE_CASE,
    )
    private val placeholderRegex = Regex("""\$\{([^}]+)\}""")

    fun extractUrls(text: String): List<String> = webUrlRegex.findAll(text)
        .mapNotNull { cleanUrl(it.value) }
        .toList()

    private fun cleanUrl(raw: String): String? {
        if (raw.endsWith("...") || raw.endsWith('…')) return null
        return raw.trimEnd('.', ',', ';', '!', '?', ')', ']').takeIf { it.isNotEmpty() }
    }

    fun matchCandidates(
        text: String,
        rules: List<CopyDirectRule> = CopyDirectRules.builtIn,
    ): Sequence<CopyDirectCandidate> = sequence {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || trimmed.length > MAX_INPUT_LENGTH) return@sequence
        val urls = extractUrls(trimmed)
        val hasHttpUrl = urls.isNotEmpty()

        for (rule in rules) {
            if (rule.packageName.isBlank()) continue
            if (rule.skipUrlText && hasHttpUrl) continue

            val triggerMatch = rule.triggerRegexes.firstNotNullOfOrNull { it.find(trimmed) } ?: continue
            if (rule.template.isEmpty()) {
                yield(
                    CopyDirectCandidate(
                        appName = rule.name,
                        packageName = rule.packageName,
                        action = rule.action,
                        destinationUri = "",
                        isIntentUri = false,
                        extras = emptyMap(),
                    ),
                )
                continue
            }

            val link = urls.firstOrNull { url -> rule.triggerRegexes.any { it.containsMatchIn(url) } }
                ?: urls.firstOrNull()
            val expander = buildExpander(
                text = trimmed,
                matchedText = triggerMatch.value,
                link = link,
                rule = rule,
            ) ?: continue

            val destination = expander(rule.template, true)?.takeIf { it.isNotBlank() } ?: continue
            val expandedExtras = if (rule.extras.isEmpty()) {
                emptyMap()
            } else {
                buildMap {
                    for ((k, v) in rule.extras) {
                        val rendered = expander(v, false) ?: return@buildMap
                        put(k, rendered)
                    }
                }.also {
                    if (it.size != rule.extras.size) continue
                }
            }

            yield(
                CopyDirectCandidate(
                    appName = rule.name,
                    packageName = rule.packageName,
                    action = rule.action,
                    destinationUri = destination,
                    isIntentUri = rule.isIntentUri,
                    extras = expandedExtras,
                ),
            )
        }
    }

    private fun buildExpander(
        text: String,
        matchedText: String,
        link: String?,
        rule: CopyDirectRule,
    ): ((String, Boolean) -> String?)? {
        val values = HashMap<String, String>(8).apply {
            put("input", text)
            put("match", matchedText)
        }
        var legacyIndex = 1
        rule.extractRegexes.forEachIndexed { i, regex ->
            val match = regex.find(text) ?: return@forEachIndexed
            for (j in 1 until match.groups.size) {
                val value = match.groups[j]?.value ?: continue
                if (j == 1) values["r${i + 1}"] = value
                values["r${i + 1}_$j"] = value
                values["p${legacyIndex++}"] = value
            }
        }
        if (rule.parse && rule.extractRegexes.isNotEmpty() && legacyIndex == 1) {
            return null
        }

        return { template, encode ->
            var missing = false
            val rendered = placeholderRegex.replace(template) { matchResult ->
                val key = matchResult.groupValues[1]
                val resolved = when {
                    key == "url:input" -> link
                    key.startsWith("url:") -> extractUrls(values[key.removePrefix("url:")].orEmpty()).firstOrNull()
                    key.startsWith("raw:") -> values[key.removePrefix("raw:")]
                    key == "input" -> if (encode && rule.encodeInput) urlEncode(text) else text
                    else -> values[key]?.let { value -> if (encode) urlEncode(value) else value }
                }
                if (resolved != null) {
                    resolved
                } else {
                    if (key !in rule.optional) missing = true
                    ""
                }
            }
            rendered.takeUnless { missing }
        }
    }

    private fun urlEncode(value: String): String =
        URLEncoder.encode(value, "UTF-8").replace("+", "%20")
}
