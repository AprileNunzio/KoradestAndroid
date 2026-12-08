package com.nunziotech.koradest.core.domain

import com.nunziotech.koradest.core.domain.calc.AccessoryCompensationCalculator
import com.nunziotech.koradest.core.domain.calc.AccessoryKind
import com.nunziotech.koradest.core.domain.calc.AccessoryTask
import com.nunziotech.koradest.core.domain.calc.IcsCalendarExporter
import com.nunziotech.koradest.core.domain.calc.NaspiEstimate
import com.nunziotech.koradest.core.domain.calc.PayslipAuditCode
import com.nunziotech.koradest.core.domain.calc.PayslipAuditor
import com.nunziotech.koradest.core.model.Absence
import com.nunziotech.koradest.core.model.AbsenceCategory
import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.CurrentService
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.PayslipLine
import com.nunziotech.koradest.core.model.VaultCategory
import com.nunziotech.koradest.core.model.VaultDocument
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PayslipAuditorAndAccessoriesTest {

    private fun samplePayslip(
        id: String,
        month: YearMonth,
        netCents: Long,
        earnings: List<PayslipLine> = emptyList(),
        deductions: List<PayslipLine> = emptyList(),
    ) = Payslip(
        id = id,
        indexName = id,
        referenceMonth = month,
        netCents = netCents,
        grossCents = netCents + 40_000L,
        deductionsCents = 40_000L,
        payableOn = month.atDay(23),
        producedOn = month.atDay(15),
        issueType = "Ordinaria",
        administration = "MIM",
        earnings = earnings,
        deductions = deductions,
        pdfStored = false,
    )

    @Test
    fun auditsExemptBrunettaMissingRpdNetDropAndFondoEspero() {
        val prev = samplePayslip("p1", YearMonth.of(2026, 3), 150_000L)
        val curr = samplePayslip(
            id = "p2",
            month = YearMonth.of(2026, 4),
            netCents = 115_000L,
            earnings = listOf(PayslipLine("001", "Stipendio tabellare", 155_000L)),
            deductions = listOf(
                PayslipLine("071", "Trattenuta malattia art. 71 Brunetta", 4_500L),
                PayslipLine("900", "Conguaglio IRPEF anno precedente", 12_000L),
                PayslipLine("850", "Contributo Fondo Espero", 5_000L),
            ),
        )
        val absences = listOf(
            Absence("a1", AbsenceCategory.SICK_LEAVE, LocalDate.of(2026, 4, 2), LocalDate.of(2026, 4, 5), "P1", "Ricovero ospedaliero"),
        )
        val service = CurrentService(
            schoolName = "IC Prova",
            schoolCode = "RMIC000001",
            start = LocalDate.of(2026, 3, 1),
            end = LocalDate.of(2026, 5, 31),
            contract = ContractType.SHORT_SUBSTITUTION,
            daysThisYear = 60,
        )

        val findings = PayslipAuditor.audit(curr, prev, null, absences, service)
        val codes = findings.map { it.code }.toSet()
        assertTrue(PayslipAuditCode.BRUNETTA_EXEMPT_CHECK in codes)
        assertTrue(PayslipAuditCode.MISSING_RPD_OR_CIA in codes)
        assertTrue(PayslipAuditCode.NET_DROP_ANOMALY in codes)
        assertTrue(PayslipAuditCode.TAX_ADJUSTMENT_DETECTED in codes)
        assertTrue(PayslipAuditCode.LOAN_OR_ESPERO_DETECTED in codes)
        assertEquals(5_000L, PayslipAuditor.totalFondoEsperoCents(listOf(prev, curr), 2026))
    }

    @Test
    fun calculatesAccessoryCompensationNetAndPendingTotals() {
        val tasks = listOf(
            AccessoryTask("1", "Intensificazione ATA", AccessoryKind.FIS_ATA_INTENSIFICAZIONE, 2025, 100_000L, liquidated = false),
            AccessoryTask("2", "Progetto PNRR", AccessoryKind.PNRR_PROGETTO, 2025, 200_000L, liquidated = true),
        )
        val summary = AccessoryCompensationCalculator.summarize(tasks, marginalIrpefBps = 2_300L)
        assertEquals(300_000L, summary.totalGrossCents)
        assertEquals(2, summary.itemCount)
        assertEquals(69_955L, summary.pendingNetCents)
        assertEquals(139_909L, summary.liquidatedNetCents)
        assertEquals(summary.pendingNetCents + summary.liquidatedNetCents, summary.totalEstimatedNetCents)
    }

    @Test
    fun exportsRfc5545IcsForNaspiAndVaultDocument() {
        val naspi = NaspiEstimate(
            contractEnd = LocalDate.of(2026, 6, 30),
            daysUntilEnd = 30L,
            optimalDeadline = LocalDate.of(2026, 7, 8),
            finalDeadline = LocalDate.of(2026, 9, 6),
            contributedWeeks = 40,
            estimatedDurationWeeks = 20,
            estimatedMonthlyCents = 120_000L,
        )
        val naspiIcs = IcsCalendarExporter.forNaspi(naspi)
        assertTrue(naspiIcs.startsWith("BEGIN:VCALENDAR\r\n"))
        assertTrue("DTSTART;VALUE=DATE:20260630" in naspiIcs)
        assertTrue("DTSTART;VALUE=DATE:20260708" in naspiIcs)
        assertTrue("DTSTART;VALUE=DATE:20260906" in naspiIcs)
        assertTrue(naspiIcs.endsWith("END:VCALENDAR\r\n"))

        val doc = VaultDocument(
            id = "doc-1",
            title = "Certificato CIAD",
            category = VaultCategory.DIPLOMA_TITLE,
            addedOn = LocalDate.of(2026, 1, 10),
            expiresOn = LocalDate.of(2027, 6, 30),
            mimeType = "application/pdf",
            sizeBytes = 1024L,
            notes = "Rinnovo certificazione",
        )
        val docIcs = IcsCalendarExporter.forVaultDocument(doc)
        assertNotNull(docIcs)
        assertTrue("DTSTART;VALUE=DATE:20270630" in docIcs!!)
        assertTrue("SUMMARY:Scadenza documento: Certificato CIAD" in docIcs)
    }
}
