package io.github.osamaxz0.ezbooknative.core

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * Pure expression evaluator for the Add-sheet mini calculator (0.101.0).
 *
 * Deliberately no third-party parser and no floating point: amounts are
 * currency values, so the arithmetic runs in [BigDecimal] and the result is
 * rounded to the active currency's decimal places (HALF_UP) before it is
 * written into the amount field. Nothing here touches the ledger, the network
 * or persistence — the evaluated number is the only thing saved, never the
 * expression.
 *
 * Supported grammar: `+ - * /` (also the keypad glyphs `× ÷ −`), unary signs,
 * parentheses, decimal numbers with `.`, and arbitrary whitespace.
 */
object CalcEval {

    const val MAX_LENGTH = 80

    private val MC = MathContext(20, RoundingMode.HALF_UP)

    /** Returns the exact evaluation, or null when the expression is malformed or divides by zero. */
    fun evaluate(expression: String): BigDecimal? {
        if (expression.length > MAX_LENGTH) return null
        val normalized = expression
            .trim()
            .replace('×', '*')
            .replace('÷', '/')
            .replace('−', '-')
        if (normalized.isEmpty()) return null
        return try {
            val parser = Parser(normalized)
            val value = parser.parseExpression()
            parser.skipSpaces()
            if (parser.atEnd()) value else null
        } catch (_: CalcFailure) {
            null
        } catch (_: ArithmeticException) {
            null
        } catch (_: NumberFormatException) {
            null
        }
    }

    /**
     * True while the expression is still being typed (empty, trailing operator,
     * open bracket, trailing decimal point) — the UI shows no error for these.
     */
    fun isIncomplete(expression: String): Boolean {
        val t = expression.trimEnd()
        if (t.isEmpty()) return true
        if (t.last() in "+-*/×÷−(") return true
        if (t.endsWith(".")) return true
        return false
    }

    /** Rounds [value] to [decimalPlace] places HALF_UP and strips insignificant trailing zeros. */
    fun formatResult(value: BigDecimal, decimalPlace: Int): String {
        val scale = decimalPlace.coerceIn(0, 6)
        val rounded = value.setScale(scale, RoundingMode.HALF_UP)
        if (rounded.signum() == 0) return "0"
        return rounded.stripTrailingZeros().toPlainString()
    }

    /**
     * Evaluates [expression] for the amount field: null when invalid or when the
     * rounded result is not greater than zero (the Add form carries the sign in
     * the transaction type, so amount zero/negative is never savable).
     */
    fun evaluateAmount(expression: String, decimalPlace: Int): String? {
        val value = evaluate(expression) ?: return null
        val scale = decimalPlace.coerceIn(0, 6)
        val rounded = value.setScale(scale, RoundingMode.HALF_UP)
        if (rounded.signum() <= 0) return null
        return formatResult(value, scale)
    }

    private class CalcFailure : RuntimeException()

    private class Parser(private val s: String) {
        private var i = 0

        fun skipSpaces() {
            while (i < s.length && s[i].isWhitespace()) i++
        }

        fun atEnd(): Boolean {
            skipSpaces()
            return i >= s.length
        }

        fun parseExpression(): BigDecimal {
            var v = parseTerm()
            while (true) {
                skipSpaces()
                if (i >= s.length) return v
                when (s[i]) {
                    '+' -> {
                        i++
                        v = v.add(parseTerm(), MC)
                    }
                    '-' -> {
                        i++
                        v = v.subtract(parseTerm(), MC)
                    }
                    else -> return v
                }
            }
        }

        private fun parseTerm(): BigDecimal {
            var v = parseFactor()
            while (true) {
                skipSpaces()
                if (i >= s.length) return v
                when (s[i]) {
                    '*' -> {
                        i++
                        v = v.multiply(parseFactor(), MC)
                    }
                    '/' -> {
                        i++
                        val divisor = parseFactor()
                        if (divisor.signum() == 0) throw CalcFailure()
                        v = v.divide(divisor, MC)
                    }
                    else -> return v
                }
            }
        }

        private fun parseFactor(): BigDecimal {
            skipSpaces()
            if (i < s.length && (s[i] == '+' || s[i] == '-')) {
                val negative = s[i] == '-'
                i++
                val v = parseFactor()
                return if (negative) v.negate() else v
            }
            if (i < s.length && s[i] == '(') {
                i++
                val v = parseExpression()
                skipSpaces()
                if (i >= s.length || s[i] != ')') throw CalcFailure()
                i++
                return v
            }
            return parseNumber()
        }

        private fun parseNumber(): BigDecimal {
            skipSpaces()
            val start = i
            var sawDigit = false
            var sawDot = false
            while (i < s.length) {
                val c = s[i]
                if (c.isDigit()) {
                    sawDigit = true
                    i++
                } else if (c == '.' && !sawDot) {
                    sawDot = true
                    i++
                } else {
                    break
                }
            }
            if (!sawDigit) throw CalcFailure()
            var text = s.substring(start, i)
            if (text.endsWith(".")) text = text.dropLast(1)
            return BigDecimal(text)
        }
    }
}
