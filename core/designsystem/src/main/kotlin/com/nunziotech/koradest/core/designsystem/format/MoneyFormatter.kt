package com.nunziotech.koradest.core.designsystem.format

import com.nunziotech.koradest.core.model.MovementType
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

object MoneyFormatter {

    private val euro: Currency = Currency.getInstance("EUR")

    fun format(cents: Long, locale: Locale = Locale.getDefault()): String =
        NumberFormat.getCurrencyInstance(locale).apply { currency = euro }.format(BigDecimal.valueOf(cents, 2))

    fun formatNumber(cents: Long, locale: Locale = Locale.getDefault()): String =
        NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }.format(BigDecimal.valueOf(cents, 2))

    fun formatSigned(cents: Long, type: MovementType?, locale: Locale = Locale.getDefault()): String {
        val sign = when (type) {
            MovementType.INCOME -> "+"
            MovementType.EXPENSE -> "\u2212"
            null -> ""
        }
        return sign + format(cents, locale)
    }

    fun parseToCents(input: String, locale: Locale = Locale.getDefault()): Long? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        val format = NumberFormat.getNumberInstance(locale) as java.text.DecimalFormat
        format.isParseBigDecimal = true
        val position = java.text.ParsePosition(0)
        val parsed = format.parse(trimmed, position) as? BigDecimal ?: return null
        if (position.index != trimmed.length) return null
        if (parsed.scale() > 2 && parsed.stripTrailingZeros().scale() > 2) return null
        return runCatching { parsed.movePointRight(2).longValueExact() }.getOrNull()
    }
}
