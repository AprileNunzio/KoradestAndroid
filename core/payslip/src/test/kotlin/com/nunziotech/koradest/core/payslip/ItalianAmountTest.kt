package com.nunziotech.koradest.core.payslip

import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull

class ItalianAmountTest {

    @Test
    fun parsesGroupedAndPlainAmounts() {
        assertEquals(168_834L, ItalianAmount.parseCents("1.688,34"))
        assertEquals(2_366_049L, ItalianAmount.parseCents("23.660,49"))
        assertEquals(26_600L, ItalianAmount.parseCents("266,00"))
        assertEquals(35L, ItalianAmount.parseCents(",35"))
        assertEquals(1_000_000_000_00L, ItalianAmount.parseCents("1.000.000.000,00"))
    }

    @Test
    fun parsesNegativeAmountsInBothNotations() {
        assertEquals(-1_250L, ItalianAmount.parseCents("-12,50"))
        assertEquals(-1_250L, ItalianAmount.parseCents("12,50-"))
    }

    @Test
    fun rejectsTextRatesAndMalformedValues() {
        assertNull(ItalianAmount.parseCents("8,800"))
        assertNull(ItalianAmount.parseCents("12.34"))
        assertNull(ItalianAmount.parseCents("1.68,34"))
        assertNull(ItalianAmount.parseCents(""))
        assertNull(ItalianAmount.parseCents("abc"))
        assertFalse(ItalianAmount.isAmount("2,500 su 80"))
    }

    @Test
    fun parsesRatesAsBasisPoints() {
        assertEquals(880, ItalianAmount.parseBasisPoints("8,800"))
        assertEquals(35, ItalianAmount.parseBasisPoints("0,350"))
        assertEquals(2_300, ItalianAmount.parseBasisPoints("23,00"))
        assertNull(ItalianAmount.parseBasisPoints("1.234,56"))
    }
}
