package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.TaxCertificate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SurtaxRateTest {

    private fun cu(year: Int, income: Long, regional: Long, municipal: Long) =
        TaxCertificate("c$year", year, year + 1, income, 0L, regional, municipal, 0L, 0L, 0L)

    @Test
    fun usesLatestCertificateWithAmounts() {
        val rate = SurtaxRate.effective(listOf(cu(2024, 2_000_000L, 40_000L, 10_000L), cu(2025, 2_400_000L, 50_000L, 22_000L)))
        assertEquals(0.03, rate!!, 0.0001)
    }

    @Test
    fun ignoresEmptyCertificates() {
        assertNull(SurtaxRate.effective(listOf(cu(2025, 0L, 0L, 0L))))
    }

    @Test
    fun rejectsImplausibleRate() {
        assertNull(SurtaxRate.effective(listOf(cu(2025, 100_000L, 50_000L, 50_000L))))
    }
}
