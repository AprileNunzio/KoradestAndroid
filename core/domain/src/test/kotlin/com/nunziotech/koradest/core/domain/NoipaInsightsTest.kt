package com.nunziotech.koradest.core.domain

import com.nunziotech.koradest.core.domain.calc.AdviceInput
import com.nunziotech.koradest.core.domain.calc.AdviceKind
import com.nunziotech.koradest.core.domain.calc.NoipaInsights
import com.nunziotech.koradest.core.domain.calc.PaymentKind
import com.nunziotech.koradest.core.domain.calc.SchoolContract
import com.nunziotech.koradest.core.model.Payslip
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NoipaInsightsTest {

    private fun payslip(year: Int, month: Int, net: Long) = Payslip(
        "$year-$month-$net", "", YearMonth.of(year, month), net, net, 0L, "", "", null, null, emptyList(), emptyList(), false,
    )

    private fun contract(start: LocalDate, end: LocalDate) = SchoolContract("Annuale", start, end, "", "", "")

    private fun input(today: LocalDate, contracts: List<SchoolContract> = emptyList(), payslips: List<Payslip> = emptyList()) =
        AdviceInput(today, payslips, emptyList(), emptyList(), contracts, emptyList(), null)

    @Test
    fun yearsAreComparedOnlyOnSharedMonths() {
        val years = NoipaInsights.payYears(
            listOf(payslip(2026, 1, 1100), payslip(2026, 2, 1100), payslip(2025, 1, 1000), payslip(2025, 12, 5000)),
        )
        val comparison = NoipaInsights.compare(years, 2026)!!
        assertEquals(1, comparison.comparedMonths)
        assertEquals(100L, comparison.differenceCents)
        assertEquals(10, comparison.percent)
        assertEquals(listOf(1100L, 2200L), years.first().running)
        assertNull(NoipaInsights.compare(years, 2025))
    }

    @Test
    fun paymentDescriptionsAreClassified() {
        assertEquals(PaymentKind.ORDINARY, NoipaInsights.kindOf("EMISSIONE ORDINARIA"))
        assertEquals(PaymentKind.ARREARS, NoipaInsights.kindOf("EMISSIONE SPECIALE ARRETRATI"))
        assertEquals(PaymentKind.ACCESSORY, NoipaInsights.kindOf("EMISSIONE COMPETENZE ACCESSORIE"))
        assertEquals(PaymentKind.SUBSTITUTE, NoipaInsights.kindOf("EMISSIONE SPECIALE SUPPLENTI BREVI"))
        assertEquals(PaymentKind.OTHER, NoipaInsights.kindOf("ALTRO"))
    }

    @Test
    fun overlappingContractDaysAreCountedOnce() {
        val today = LocalDate.of(2026, 11, 30)
        val years = NoipaInsights.serviceYears(
            listOf(
                contract(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 10)),
                contract(LocalDate.of(2026, 9, 5), LocalDate.of(2026, 9, 15)),
            ),
            today,
        )
        assertEquals(15, years.single().days)
    }

    @Test
    fun endedContractOpensTheUnemploymentWindowOnlyForSixtyEightDays() {
        val contracts = listOf(contract(LocalDate.of(2025, 9, 1), LocalDate.of(2026, 6, 30)))
        val inside = NoipaInsights.advice(input(LocalDate.of(2026, 7, 10), contracts))
        assertEquals(58, inside.single { it.kind == AdviceKind.UNEMPLOYMENT_WINDOW }.number)
        val outside = NoipaInsights.advice(input(LocalDate.of(2026, 9, 7), contracts))
        assertTrue(outside.none { it.kind == AdviceKind.UNEMPLOYMENT_WINDOW })
    }

    @Test
    fun activeContractWarnsOnlyWhenTheEndIsNear() {
        val contracts = listOf(contract(LocalDate.of(2025, 9, 1), LocalDate.of(2026, 6, 30)))
        assertTrue(NoipaInsights.advice(input(LocalDate.of(2026, 3, 1), contracts)).none { it.kind == AdviceKind.CONTRACT_ENDING })
        val near = NoipaInsights.advice(input(LocalDate.of(2026, 6, 20), contracts))
        assertEquals(10, near.single { it.kind == AdviceKind.CONTRACT_ENDING }.number)
    }
}
