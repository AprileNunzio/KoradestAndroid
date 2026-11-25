package com.nunziotech.koradest.core.designsystem

import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.model.MovementType
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyFormatterTest {

    private val italian = Locale.ITALY

    private fun String.normalized() = replace(' ', ' ')

    @Test
    fun formatsEuroAmountsInItalian() {
        assertEquals("1.234,56 €", MoneyFormatter.format(123_456, italian).normalized())
        assertEquals("0,05 €", MoneyFormatter.format(5, italian).normalized())
        assertEquals("-12,00 €", MoneyFormatter.format(-1_200, italian).normalized())
    }

    @Test
    fun formatsPlainNumberWithTwoDecimals() {
        assertEquals("1.500,00", MoneyFormatter.formatNumber(150_000, italian))
    }

    @Test
    fun parsesLocalizedInput() {
        assertEquals(123_456L, MoneyFormatter.parseToCents("1.234,56", italian))
        assertEquals(1_230L, MoneyFormatter.parseToCents("12,3", italian))
        assertEquals(1_200L, MoneyFormatter.parseToCents(" 12 ", italian))
        assertEquals(-500L, MoneyFormatter.parseToCents("-5", italian))
    }

    @Test
    fun rejectsInvalidInput() {
        assertNull(MoneyFormatter.parseToCents("", italian))
        assertNull(MoneyFormatter.parseToCents("abc", italian))
        assertNull(MoneyFormatter.parseToCents("12,345", italian))
        assertNull(MoneyFormatter.parseToCents("12,3x", italian))
    }

    @Test
    fun roundTripsFormattedNumbers() {
        listOf(0L, 1L, 99L, 100L, 123_456L, 99_999_999L).forEach { cents ->
            assertEquals(cents, MoneyFormatter.parseToCents(MoneyFormatter.formatNumber(cents, italian), italian))
        }
    }

    @Test
    fun signedFormatCarriesDirectionInText() {
        assertEquals("+1.500,00 €", MoneyFormatter.formatSigned(150_000, MovementType.INCOME, italian).normalized())
        assertEquals("\u221245,50 €", MoneyFormatter.formatSigned(4_550, MovementType.EXPENSE, italian).normalized())
        assertEquals("45,50 €", MoneyFormatter.formatSigned(4_550, null, italian).normalized())
    }
}
