package com.nunziotech.koradest.core.data

import com.nunziotech.koradest.core.model.TaxCertificate
import com.nunziotech.koradest.core.payslip.ParsedCertificate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CertificateEnricherTest {

    private val empty = TaxCertificate("c", 2025, 2026, 0L, 0L, 0L, 0L, 0L, 0L, 0L)

    private fun parsed(year: Int) = ParsedCertificate(
        taxYear = year,
        employmentIncomeCents = 2_400_000L,
        irpefWithheldCents = 180_000L,
        regionalSurtaxCents = 50_000L,
        municipalSurtaxCents = 12_000L,
        municipalAdvanceCents = 3_500L,
        integrativeTreatmentCents = 0L,
        grossTaxCents = 552_000L,
        employmentDeductionCents = 200_000L,
        netTaxCents = 180_000L,
        workDays = 365,
        arrearsCents = 0L,
    )

    @Test
    fun fillsAmountsFromMatchingYear() {
        val result = CertificateEnricher.enrich(empty, parsed(2025))
        assertEquals(2_400_000L, result?.employmentIncomeCents)
        assertEquals(180_000L, result?.irpefWithheldCents)
        assertEquals(12_000L, result?.municipalSurtaxCents)
    }

    @Test
    fun ignoresDifferentYearOrMissingParse() {
        assertNull(CertificateEnricher.enrich(empty, parsed(2024)))
        assertNull(CertificateEnricher.enrich(empty, null))
    }
}
