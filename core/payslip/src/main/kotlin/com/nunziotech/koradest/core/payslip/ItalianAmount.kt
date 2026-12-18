package com.nunziotech.koradest.core.payslip

import java.math.BigDecimal
import java.math.RoundingMode

object ItalianAmount {

    private val AmountPattern = Regex("^(-)?(\\d{1,3}(?:\\.\\d{3})+|\\d*),(\\d{2})(-)?$")
    private val RatePattern = Regex("^\\d{1,3},\\d{2,3}$")

    fun parseCents(raw: String): Long? {
        val match = AmountPattern.matchEntire(raw.trim()) ?: return null
        val negative = match.groupValues[1].isNotEmpty() || match.groupValues[4].isNotEmpty()
        val whole = match.groupValues[2].replace(".", "").ifEmpty { "0" }.toLongOrNull() ?: return null
        val cents = Math.addExact(Math.multiplyExact(whole, 100L), match.groupValues[3].toLong())
        return if (negative) -cents else cents
    }

    fun parseBasisPoints(raw: String): Int? {
        val text = raw.trim()
        if (!RatePattern.matches(text)) return null
        return BigDecimal(text.replace(',', '.')).movePointRight(2).setScale(0, RoundingMode.HALF_UP).toInt()
    }

    fun isAmount(raw: String): Boolean = parseCents(raw) != null
}
