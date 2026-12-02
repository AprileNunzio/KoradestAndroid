package com.nunziotech.koradest.core.domain

import com.nunziotech.koradest.core.domain.calc.GlobalSearch
import com.nunziotech.koradest.core.domain.calc.SearchSection
import com.nunziotech.koradest.core.model.Absence
import com.nunziotech.koradest.core.model.AbsenceCategory
import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.BudgetEntry
import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.model.NoipaSnapshot
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.VaultCategory
import com.nunziotech.koradest.core.model.VaultDocument
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GlobalSearchTest {

    @Test
    fun findsHitsAcrossPayslipsBudgetAbsencesAndVault() {
        val snapshot = NoipaSnapshot(
            profile = null,
            payslips = listOf(
                Payslip(
                    id = "p1",
                    indexName = "202611",
                    referenceMonth = YearMonth.of(2026, 11),
                    netCents = 152_000L,
                    grossCents = 200_000L,
                    deductionsCents = 48_000L,
                    issueType = "Ordinaria",
                    administration = "MIM ROMA",
                    producedOn = null,
                    payableOn = LocalDate.of(2026, 11, 23),
                    earnings = emptyList(),
                    deductions = emptyList(),
                    pdfStored = false,
                ),
            ),
            certificates = emptyList(),
            upcomingPayments = emptyList(),
        )
        val entries = listOf(
            BudgetEntry("b1", LocalDate.of(2026, 11, 10), "Farmacia Roma", 3_500L, BudgetCategory.HEALTH, false, "#730", null),
        )
        val absences = listOf(
            Absence("a1", AbsenceCategory.SICK_LEAVE, LocalDate.of(2026, 11, 4), LocalDate.of(2026, 11, 5), "INPS-ROMA-1", "Febbre"),
        )
        val docs = listOf(
            VaultDocument("v1", "Contratto Scuola Roma", VaultCategory.CONTRACT, LocalDate.of(2026, 9, 1), null, "application/pdf", 1200L, ""),
        )

        val hits = GlobalSearch.searchCore("roma", snapshot, NoipaArchive(), entries, absences, docs)
        assertEquals(
            setOf(SearchSection.PAYSLIP, SearchSection.BUDGET, SearchSection.ABSENCE, SearchSection.VAULT),
            hits.map { it.section }.toSet(),
        )
        assertTrue(GlobalSearch.searchCore("a", snapshot, NoipaArchive(), entries, absences, docs).isEmpty())
    }
}
