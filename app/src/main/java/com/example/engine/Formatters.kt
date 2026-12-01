package com.example.engine

import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

/**
 * Crash-proof math & Indian Rupee (₹) formatting utilities.
 */
object Formatters {

    fun round2(n: Double): Double {
        if (!n.isFinite()) return 0.0
        val rounded = round(n * 100.0) / 100.0
        return if (abs(rounded) < 0.0005) 0.0 else rounded
    }

    fun safeDiv(a: Double, b: Double): Double {
        if (!a.isFinite() || !b.isFinite() || abs(b) < 1e-12) return 0.0
        val res = a / b
        return if (res.isFinite()) res else 0.0
    }

    /**
     * Formats amount in Indian Rupee format with Indian comma grouping (e.g., ₹78,591.00, ₹1,25,000.00).
     */
    fun formatINR(
        n: Double,
        showPlus: Boolean = false,
        showDecimals: Boolean = true
    ): String {
        val safe = round2(n)
        val isNegative = safe < 0.0
        val absVal = abs(safe)

        val formattedNumber = if (showDecimals) {
            val whole = absVal.toLong()
            val decimals = round((absVal - whole) * 100.0).toInt().coerceIn(0, 99)
            val wholeGrouped = groupIndianDigits(whole)
            String.format(Locale.US, "%s.%02d", wholeGrouped, decimals)
        } else {
            val whole = round(absVal).toLong()
            groupIndianDigits(whole)
        }

        val prefix = when {
            isNegative -> "-₹"
            showPlus && absVal > 0.0 -> "+₹"
            else -> "₹"
        }
        return "$prefix$formattedNumber"
    }

    /**
     * Compact Indian currency formatter for chart Y-axis ticks (e.g., ₹1.2L, ₹45K, ₹500).
     */
    fun formatCompactINR(n: Double): String {
        val safe = round2(n)
        val sign = if (safe < 0) "-" else ""
        val absVal = abs(safe)
        return when {
            absVal >= 1_00_00_000.0 -> "${sign}₹${trimZero(absVal / 1_00_00_000.0)}Cr"
            absVal >= 1_00_000.0 -> "${sign}₹${trimZero(absVal / 1_00_000.0)}L"
            absVal >= 1_000.0 -> "${sign}₹${trimZero(absVal / 1_000.0)}K"
            else -> "${sign}₹${absVal.toLong()}"
        }
    }

    fun formatPercent(ratio: Double): String {
        val pct = round2(ratio * 100.0)
        return if (pct % 1.0 == 0.0) "${pct.toInt()}%" else String.format(Locale.US, "%.1f%%", pct)
    }

    private fun trimZero(v: Double): String {
        val r = round(v * 10.0) / 10.0
        return if (r % 1.0 == 0.0) r.toLong().toString() else String.format(Locale.US, "%.1f", r)
    }

    private fun groupIndianDigits(number: Long): String {
        val str = number.toString()
        if (str.length <= 3) return str
        val lastThree = str.substring(str.length - 3)
        val remaining = str.substring(0, str.length - 3)
        val sb = StringBuilder()
        var count = 0
        for (i in remaining.length - 1 downTo 0) {
            sb.append(remaining[i])
            count++
            if (count == 2 && i > 0) {
                sb.append(',')
                count = 0
            }
        }
        return sb.reverse().append(',').append(lastThree).toString()
    }
}
