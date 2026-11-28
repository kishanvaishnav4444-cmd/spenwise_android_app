package com.example.domain.util

import kotlin.math.abs

/**
 * Exact integer-paise money formatting and parsing for Indian Rupees (₹).
 * Never uses Float or Double for currency arithmetic or parsing.
 */
object MoneyFormatter {

    /** Maximum allowed single transaction amount: ₹99,99,99,999.00 = 99,999,999,900 paise. */
    const val MAX_AMOUNT_PAISE: Long = 99_999_999_900L

    /**
     * Formats paise in Indian numbering system, e.g.:
     *  12500050L -> "₹1,25,000.50"
     * -4520000L  -> "-₹45,200.00"
     *  50L       -> "₹0.50"
     */
    fun formatInr(
        paise: Long,
        showPlusSign: Boolean = false,
        trimZeroPaise: Boolean = false
    ): String {
        val negative = paise < 0L
        val absPaise = if (paise == Long.MIN_VALUE) Long.MAX_VALUE else abs(paise)
        val rupees = absPaise / 100L
        val remPaise = (absPaise % 100L).toInt()

        val formattedRupees = formatIndianInteger(rupees)
        val prefix = when {
            negative -> "-₹"
            showPlusSign && paise > 0L -> "+₹"
            else -> "₹"
        }

        return if (trimZeroPaise && remPaise == 0) {
            "$prefix$formattedRupees"
        } else {
            val paiseStr = remPaise.toString().padStart(2, '0')
            "$prefix$formattedRupees.$paiseStr"
        }
    }

    /**
     * Formats an integer rupee count with Indian grouping: 1,25,000 or 99,99,99,999.
     */
    fun formatIndianInteger(rupees: Long): String {
        val raw = abs(rupees).toString()
        if (raw.length <= 3) return raw

        val lastThree = raw.substring(raw.length - 3)
        val prefix = raw.substring(0, raw.length - 3)
        val grouped = StringBuilder()
        var idx = prefix.length
        while (idx > 0) {
            val start = (idx - 2).coerceAtLeast(0)
            if (grouped.isNotEmpty()) grouped.insert(0, ',')
            grouped.insert(0, prefix.substring(start, idx))
            idx = start
        }
        return "$grouped,$lastThree"
    }

    /**
     * Compact Indian scale formatting for chart axes (e.g. ₹500, ₹12.5K, ₹1.2L, ₹3.4Cr).
     */
    fun formatCompactInr(paise: Long): String {
        val negative = paise < 0L
        val absPaise = abs(paise)
        val sign = if (negative) "-" else ""
        return when {
            absPaise >= 1_000_000_000L -> { // >= 1 Crore (10^7 rupees = 10^9 paise)
                val tenths = (absPaise + 50_000_000L) / 100_000_000L
                "$sign₹${formatTenths(tenths)}Cr"
            }
            absPaise >= 10_000_000L -> { // >= 1 Lakh (10^5 rupees = 10^7 paise)
                val tenths = (absPaise + 500_000L) / 1_000_000L
                "$sign₹${formatTenths(tenths)}L"
            }
            absPaise >= 100_000L -> { // >= 1 Thousand (10^3 rupees = 10^5 paise)
                val tenths = (absPaise + 5_000L) / 10_000L
                "$sign₹${formatTenths(tenths)}K"
            }
            else -> {
                val rupees = (absPaise + 50L) / 100L
                "$sign₹$rupees"
            }
        }
    }

    private fun formatTenths(tenths: Long): String {
        val whole = tenths / 10L
        val frac = tenths % 10L
        return if (frac == 0L) "$whole" else "$whole.$frac"
    }

    /**
     * Exact plain decimal representation for CSV export and editing input fields.
     * Example: 12500050L -> "125000.50", -4500L -> "-45.00"
     */
    fun paiseToPlainDecimal(paise: Long): String {
        val negative = paise < 0L
        val absPaise = if (paise == Long.MIN_VALUE) Long.MAX_VALUE else abs(paise)
        val rupees = absPaise / 100L
        val remPaise = (absPaise % 100L).toString().padStart(2, '0')
        return if (negative) "-$rupees.$remPaise" else "$rupees.$remPaise"
    }

    /**
     * Converts paise to an editable input string (omits ".00" if whole rupees).
     */
    fun paiseToEditableString(paise: Long): String {
        if (paise <= 0L) return ""
        val rupees = paise / 100L
        val rem = paise % 100L
        return if (rem == 0L) {
            rupees.toString()
        } else {
            "$rupees.${rem.toString().padStart(2, '0')}"
        }
    }

    /**
     * Strictly parses a user-entered INR string (supports commas, optional ₹, up to 2 decimal places)
     * into exact paise without any floating-point conversion.
     * Returns null if invalid, negative, more than 2 decimal places, or overflows Long.
     */
    fun parseRupeeInputToPaise(rawInput: String): Long? {
        val cleaned = rawInput.trim()
            .replace("₹", "")
            .replace(",", "")
            .replace(" ", "")
        if (cleaned.isEmpty()) return null
        if (cleaned.startsWith("-") || cleaned.startsWith("+")) return null

        val parts = cleaned.split('.')
        if (parts.size > 2) return null

        val intPartStr = parts[0].ifEmpty { "0" }
        val fracPartStr = if (parts.size == 2) parts[1] else ""

        if (intPartStr.any { !it.isDigit() }) return null
        if (fracPartStr.any { !it.isDigit() }) return null
        if (fracPartStr.length > 2) return null
        if (intPartStr.length > 12) return null // Prevent Long overflow before multiplication

        val rupees = intPartStr.toLongOrNull() ?: return null
        val paisePart = when (fracPartStr.length) {
            0 -> 0L
            1 -> (fracPartStr[0] - '0') * 10L
            2 -> fracPartStr.toLong()
            else -> return null
        }

        if (rupees > (Long.MAX_VALUE - paisePart) / 100L) return null
        return rupees * 100L + paisePart
    }
}
