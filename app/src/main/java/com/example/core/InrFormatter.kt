package com.example.core

import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Formats paise (Long) into Indian Rupee (INR ₹) currency strings using the
 * Indian numbering system (e.g., ₹1,25,000 or ₹12,34,567.50).
 */
object InrFormatter {

    fun format(paise: Long, showDecimals: Boolean = false, showPlusSign: Boolean = false): String {
        val isNegative = paise < 0L
        val absPaise = abs(paise)
        val rupees = absPaise / 100L
        val remPaise = absPaise % 100L

        val formattedInt = formatIndianInteger(rupees)
        val sign = when {
            isNegative -> "-"
            showPlusSign && paise > 0L -> "+"
            else -> ""
        }
        return if (showDecimals || remPaise != 0L) {
            val dec = remPaise.toString().padStart(2, '0')
            "${sign}₹$formattedInt.$dec"
        } else {
            "${sign}₹$formattedInt"
        }
    }

    fun formatCompact(paise: Long): String {
        val isNegative = paise < 0L
        val rupees = abs(paise) / 100.0
        val sign = if (isNegative) "-" else ""
        return when {
            rupees >= 1_00_00_000.0 -> "${sign}₹${trimZeros(rupees / 1_00_00_000.0)}Cr"
            rupees >= 1_00_000.0 -> "${sign}₹${trimZeros(rupees / 1_00_000.0)}L"
            rupees >= 1_000.0 -> "${sign}₹${trimZeros(rupees / 1_000.0)}K"
            else -> format(paise)
        }
    }

    fun parseRupeesToPaise(input: String): Long? {
        val cleaned = input.replace("₹", "").replace(",", "").trim()
        if (cleaned.isEmpty()) return null
        val parsed = cleaned.toDoubleOrNull() ?: return null
        if (parsed.isNaN() || parsed.isInfinite()) return null
        return (parsed * 100.0).roundToLong()
    }

    fun paiseToInputString(paise: Long): String {
        if (paise == 0L) return ""
        val rupees = paise / 100L
        val rem = abs(paise % 100L)
        return if (rem == 0L) rupees.toString() else "$rupees.${rem.toString().padStart(2, '0')}"
    }

    fun paiseToDecimalString(paise: Long): String {
        val isNeg = paise < 0L
        val absP = abs(paise)
        val r = absP / 100L
        val p = absP % 100L
        return "${if (isNeg) "-" else ""}$r.${p.toString().padStart(2, '0')}"
    }

    private fun formatIndianInteger(value: Long): String {
        val digits = value.toString()
        if (digits.length <= 3) return digits
        val lastThree = digits.takeLast(3)
        val remaining = digits.dropLast(3)
        val sb = StringBuilder()
        var idx = remaining.length % 2
        if (idx > 0) {
            sb.append(remaining.substring(0, idx))
            sb.append(',')
        }
        while (idx < remaining.length) {
            sb.append(remaining.substring(idx, idx + 2))
            sb.append(',')
            idx += 2
        }
        sb.append(lastThree)
        return sb.toString()
    }

    private fun trimZeros(v: Double): String {
        val formatted = String.format(java.util.Locale.US, "%.2f", v)
        return formatted.trimEnd('0').trimEnd('.')
    }
}
