package com.nunziotech.koradest.core.domain.calc

import org.junit.Assert.assertEquals
import org.junit.Test

class AuuMinorBaseTest {

    private fun oneChild(isee: Long?) = FiscalRules.estimateMonthlyAuuCents(isee, 1, 0, 0, 0)

    @Test
    fun fullAmountUpToFirstThreshold() {
        assertEquals(20_380L, oneChild(1_740_000L))
    }

    @Test
    fun linearScaleBetweenThresholds() {
        assertEquals(14_117L, oneChild(3_000_000L))
        assertEquals(9_120L, oneChild(4_000_000L))
    }

    @Test
    fun minimumFromUpperThresholdAndWithoutIsee() {
        assertEquals(5_830L, oneChild(4_658_271L))
        assertEquals(5_830L, oneChild(null))
    }
}
