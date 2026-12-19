package com.nunziotech.koradest.core.domain

import com.nunziotech.koradest.core.domain.calc.BankCsvImporter
import com.nunziotech.koradest.core.domain.calc.MonthFlow
import com.nunziotech.koradest.core.domain.calc.Tax730Calculator
import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.BudgetEntry
import com.nunziotech.koradest.core.model.FamilyPlan
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BankCsvAndTax730Test {

    @Test
    fun importsItalianBankCsvAutoCategorizesAndDeduplicates() {
        val csv = """
            Data;Descrizione;Importo
            10/11/2026;FARMACIA CENTRALE ROMA;-45,80
            23/11/2026;STIPENDIO NOIPA MEF;+1.480,00
            25/11/2026;CONAD SUPERSTORE;-72,30
        """.trimIndent()
        val first = BankCsvImporter.parse(csv)
        assertEquals(3, first.size)
        val byDesc = first.associateBy { it.description }
        assertEquals(BudgetCategory.HEALTH, byDesc["FARMACIA CENTRALE ROMA"]?.category)
        assertEquals(4_580L, byDesc["FARMACIA CENTRALE ROMA"]?.amountCents)
        assertTrue(Tax730Calculator.Tag730 in byDesc["FARMACIA CENTRALE ROMA"]?.notes.orEmpty())
        assertEquals(BudgetCategory.SALARY, byDesc["STIPENDIO NOIPA MEF"]?.category)
        assertEquals(148_000L, byDesc["STIPENDIO NOIPA MEF"]?.amountCents)
        assertEquals(BudgetCategory.GROCERIES, byDesc["CONAD SUPERSTORE"]?.category)

        val second = BankCsvImporter.parse(csv, existing = first)
        assertTrue(second.isEmpty())
    }

    @Test
    fun csvDedupKeepsDistinctDescriptionsBeyond24CharsAndOppositeSigns() {
        val csv = """
            Data;Descrizione;Importo
            10/11/2026;PAGAMENTO POS CARTA 1234 - BAR CENTRALE;-10,00
            10/11/2026;PAGAMENTO POS CARTA 1234 - LIBRERIA NORD;-10,00
            10/11/2026;PAGAMENTO POS CARTA 1234 - BAR CENTRALE;+10,00
        """.trimIndent()
        val parsed = BankCsvImporter.parse(csv)
        assertEquals(3, parsed.size)
    }

    @Test
    fun calculates730DeductionsWithMedicalFranchiseAndSummerFund() {
        val entries = listOf(
            BudgetEntry("1", LocalDate.of(2026, 3, 10), "Visita specialistica", 30_000L, BudgetCategory.HEALTH, false, "#730", null),
            BudgetEntry("2", LocalDate.of(2026, 4, 5), "Tassa universitaria", 50_000L, BudgetCategory.EDUCATION, false, "", null),
            BudgetEntry("3", LocalDate.of(2026, 5, 1), "Spesa", 10_000L, BudgetCategory.GROCERIES, false, "", null),
        )
        val summary = Tax730Calculator.summarize(entries, FamilyPlan(), emptyList(), 2026)
        assertEquals(30_000L, summary.medicalCents)
        assertEquals(30_000L - 12_911L, summary.medicalEligibleCents)
        assertEquals(50_000L, summary.educationCents)
        assertEquals(67_089L, summary.totalEligibleCents)
        assertEquals((67_089L * 19L) / 100L, summary.estimatedRecoveryCents)
        assertEquals(2, summary.itemCount)

        val summer = Tax730Calculator.summerFund(
            listOf(MonthFlow(YearMonth.of(2026, 10), 150_000L, 100_000L)),
            LocalDate.of(2026, 11, 1),
        )
        assertNotNull(summer)
        assertEquals(70_000L, summer!!.monthlyEssentialCents)
        assertEquals(140_000L, summer.targetTwoMonthsCents)
        assertEquals(8, summer.monthsUntilJuly)
    }

    @Test
    fun enforcesCashTraceabilityAppliesFondoEsperoAndBuildsCafReport() {
        val entries = listOf(
            BudgetEntry("1", LocalDate.of(2026, 2, 10), "Visita privata", 20_000L, BudgetCategory.HEALTH, false, "#contanti", null),
            BudgetEntry("2", LocalDate.of(2026, 2, 12), "Farmacia Comunale", 25_000L, BudgetCategory.HEALTH, false, "#contanti", null),
            BudgetEntry("3", LocalDate.of(2026, 3, 15), "Assicurazione vita", 80_000L, BudgetCategory.INSURANCE, false, "#730", null),
        )
        val payslip = com.nunziotech.koradest.core.model.Payslip(
            id = "p1",
            indexName = "p1",
            referenceMonth = YearMonth.of(2026, 3),
            netCents = 140_000L,
            grossCents = 180_000L,
            deductionsCents = 40_000L,
            payableOn = LocalDate.of(2026, 3, 23),
            producedOn = LocalDate.of(2026, 3, 15),
            issueType = "Ordinaria",
            administration = "MIM",
            earnings = emptyList(),
            deductions = listOf(com.nunziotech.koradest.core.model.PayslipLine("850", "Fondo Espero", 10_000L)),
            pdfStored = false,
        )
        val summary = Tax730Calculator.summarize(entries, FamilyPlan(), emptyList(), 2026, listOf(payslip))
        assertEquals(20_000L, summary.untraceableExcludedCents)
        assertEquals(25_000L, summary.medicalCents)
        assertEquals(53_000L, summary.insuranceCents)
        assertEquals(10_000L, summary.fondoEsperoCents)
        assertEquals(2_300L, summary.fondoEsperoSavingCents)
        val report = Tax730Calculator.buildCafReport(summary, entries)
        assertTrue("RIEPILOGO FISCALE 730 - ANNO 2026" in report)
        assertTrue("Fondo Espero deducibile" in report)
    }

    @Test
    fun taggedDonationsUseTheirOwnRate() {
        val entries = listOf(
            BudgetEntry("1", LocalDate.of(2026, 3, 10), "Donazione", 10_000L, BudgetCategory.GROCERIES, false, "#730-26", null),
            BudgetEntry("2", LocalDate.of(2026, 4, 5), "Altra spesa", 10_000L, BudgetCategory.GROCERIES, false, "#730", null),
        )
        val summary = Tax730Calculator.summarize(entries, FamilyPlan(), emptyList(), 2026)
        assertEquals(2_600L + 1_900L, summary.estimatedRecoveryCents)
    }
}
