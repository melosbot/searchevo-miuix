package com.searchevo.miuix.data

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.pow

/**
 * Lightweight safe arithmetic evaluator supporting +, -, *, /, %, ^, and parentheses.
 * Returns formatted result string only when the input looks like a genuine arithmetic expression.
 */
object MathEvaluator {

    private val allowedPattern = Regex("""^[0-9+\-*/%^().\s×÷（）]+$""")
    private val operatorPattern = Regex("""[+\-*/%^×÷]""")
    private val plainNumberPattern = Regex("""^-?\d+(\.\d+)?$""")
    private val unitPattern = Regex("""^\s*(-?\d+(?:\.\d+)?)\s*(km|m|cm|mm|mi|ft|in|kg|g|lb|oz|℃|℉|c|f|kb|mb|gb|tb)\s*$""", RegexOption.IGNORE_CASE)

    fun evaluateOrNull(raw: String): String? {
        if (raw.length > 512) return null
        runCatching { evaluateUnitConversionOrNull(raw) }.getOrNull()?.let { return it }

        val cleaned = raw.trim()
            .replace('×', '*')
            .replace('÷', '/')
            .replace('（', '(')
            .replace('）', ')')
            .replace(" ", "")
        if (cleaned.length < 3 || !allowedPattern.matches(cleaned) || !operatorPattern.containsMatchIn(cleaned)) {
            return null
        }
        // Avoid treating plain single negative numbers like -123 as math.
        if (plainNumberPattern.matches(cleaned)) return null

        return runCatching {
            val parser = Parser(cleaned)
            val result = parser.parseExpression()
            if (parser.pos != cleaned.length || result.isNaN() || result.isInfinite()) {
                null
            } else {
                formatResult(result)
            }
        }.getOrNull()
    }

    private fun evaluateUnitConversionOrNull(raw: String): String? {
        val m = unitPattern.matchEntire(raw) ?: return null
        val v = m.groupValues[1].toDoubleOrNull() ?: return null
        if (v.isNaN() || v.isInfinite()) return null
        return when (m.groupValues[2].lowercase()) {
            "km" -> "${formatResult(v * 1000.0)} m · ${formatResult(v * 0.621371)} mi"
            "m" -> "${formatResult(v * 100.0)} cm · ${formatResult(v * 3.28084)} ft"
            "cm" -> "${formatResult(v / 100.0)} m · ${formatResult(v / 2.54)} in"
            "mm" -> "${formatResult(v / 10.0)} cm · ${formatResult(v / 25.4)} in"
            "mi" -> "${formatResult(v * 1.609344)} km · ${formatResult(v * 1609.344)} m"
            "ft" -> "${formatResult(v * 0.3048)} m · ${formatResult(v * 30.48)} cm"
            "in" -> "${formatResult(v * 2.54)} cm · ${formatResult(v * 25.4)} mm"
            "kg" -> "${formatResult(v * 1000.0)} g · ${formatResult(v * 2.20462)} lb"
            "g" -> "${formatResult(v / 1000.0)} kg · ${formatResult(v / 28.3495)} oz"
            "lb" -> "${formatResult(v * 0.453592)} kg · ${formatResult(v * 453.592)} g"
            "oz" -> "${formatResult(v * 28.3495)} g"
            "c", "℃" -> "${formatResult(v * 9.0 / 5.0 + 32.0)} °F"
            "f", "℉" -> "${formatResult((v - 32.0) * 5.0 / 9.0)} °C"
            "kb" -> "${formatResult(v / 1024.0)} MB"
            "mb" -> "${formatResult(v * 1024.0)} KB · ${formatResult(v / 1024.0)} GB"
            "gb" -> "${formatResult(v * 1024.0)} MB · ${formatResult(v / 1024.0)} TB"
            "tb" -> "${formatResult(v * 1024.0)} GB"
            else -> null
        }
    }

    private fun formatResult(value: Double): String {
        val bd = BigDecimal.valueOf(value)
            .setScale(8, RoundingMode.HALF_UP)
            .stripTrailingZeros()
        return bd.toPlainString()
    }

    private class Parser(private val s: String) {
        var pos = 0

        fun parseExpression(): Double {
            var x = parseTerm()
            while (pos < s.length) {
                x = when (s[pos]) {
                    '+' -> { pos++; x + parseTerm() }
                    '-' -> { pos++; x - parseTerm() }
                    else -> return x
                }
            }
            return x
        }

        private fun parseTerm(): Double {
            var x = parsePower()
            while (pos < s.length) {
                x = when (s[pos]) {
                    '*' -> { pos++; x * parsePower() }
                    '/' -> {
                        pos++
                        val d = parsePower()
                        if (d == 0.0) throw ArithmeticException("Division by zero")
                        x / d
                    }
                    '%' -> {
                        pos++
                        val d = parsePower()
                        if (d == 0.0) throw ArithmeticException("Modulo by zero")
                        x % d
                    }
                    else -> return x
                }
            }
            return x
        }

        private fun parsePower(): Double {
            var x = parseFactor()
            if (pos < s.length && s[pos] == '^') {
                pos++
                x = x.pow(parsePower())
            }
            return x
        }

        private fun parseFactor(): Double {
            if (pos < s.length && s[pos] == '+') {
                pos++
                return parseFactor()
            }
            if (pos < s.length && s[pos] == '-') {
                pos++
                return -parseFactor()
            }
            if (pos < s.length && s[pos] == '(') {
                pos++
                val x = parseExpression()
                if (pos >= s.length || s[pos] != ')') throw IllegalArgumentException("Unmatched (")
                pos++
                return x
            }
            val start = pos
            while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
            if (start == pos) throw IllegalArgumentException("Expected number")
            return s.substring(start, pos).toDouble()
        }
    }
}
