package com.example.core

import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Pure arithmetic calculator engine supporting +, -, ×, ÷, and %
 * with operator precedence (* and / before + and -).
 */
object CalculatorEngine {

    data class EvalResult(
        val value: Double?,
        val paise: Long?,
        val error: String? = null
    )

    fun evaluate(rawExpression: String): EvalResult {
        val expr = rawExpression
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace(" ", "")
            .trim()

        if (expr.isEmpty()) return EvalResult(0.0, 0L)

        return try {
            val tokens = tokenize(expr)
            if (tokens.isEmpty()) return EvalResult(0.0, 0L)
            val parser = Parser(tokens)
            val result = parser.parseExpression()
            if (result.isNaN() || result.isInfinite()) {
                EvalResult(null, null, "Cannot divide by zero")
            } else {
                val rounded = (result * 100.0).roundToLong()
                EvalResult(rounded / 100.0, rounded, null)
            }
        } catch (e: ArithmeticException) {
            EvalResult(null, null, e.message ?: "Math error")
        } catch (_: Exception) {
            EvalResult(null, null, "Invalid expression")
        }
    }

    fun formatValue(value: Double): String {
        val paise = (value * 100.0).roundToLong()
        val rupees = paise / 100L
        val rem = abs(paise % 100L)
        return if (rem == 0L) rupees.toString() else "$rupees.${rem.toString().padStart(2, '0')}"
    }

    private fun tokenize(expr: String): List<String> {
        val tokens = mutableListOf<String>()
        var i = 0
        while (i < expr.length) {
            val c = expr[i]
            when {
                c.isDigit() || c == '.' -> {
                    val start = i
                    var dotSeen = c == '.'
                    i++
                    while (i < expr.length && (expr[i].isDigit() || (expr[i] == '.' && !dotSeen))) {
                        if (expr[i] == '.') dotSeen = true
                        i++
                    }
                    tokens.add(expr.substring(start, i))
                }
                c in charArrayOf('+', '-', '*', '/', '%') -> {
                    tokens.add(c.toString())
                    i++
                }
                else -> throw IllegalArgumentException("Unexpected character: $c")
            }
        }
        return tokens
    }

    private class Parser(private val tokens: List<String>) {
        private var pos = 0

        fun parseExpression(): Double {
            var left = parseTerm()
            while (pos < tokens.size && (tokens[pos] == "+" || tokens[pos] == "-")) {
                val op = tokens[pos++]
                val right = parseTerm()
                left = if (op == "+") left + right else left - right
            }
            return left
        }

        private fun parseTerm(): Double {
            var left = parseFactor()
            while (pos < tokens.size && (tokens[pos] == "*" || tokens[pos] == "/")) {
                val op = tokens[pos++]
                val right = parseFactor()
                if (op == "/") {
                    if (abs(right) < 1e-12) throw ArithmeticException("Cannot divide by zero")
                    left /= right
                } else {
                    left *= right
                }
            }
            return left
        }

        private fun parseFactor(): Double {
            if (pos >= tokens.size) return 0.0
            val token = tokens[pos]
            if (token == "+") {
                pos++
                return parseFactor()
            }
            if (token == "-") {
                pos++
                return -parseFactor()
            }
            pos++
            var num = token.toDoubleOrNull() ?: throw IllegalArgumentException("Bad number: $token")
            while (pos < tokens.size && tokens[pos] == "%") {
                pos++
                num /= 100.0
            }
            return num
        }
    }
}
