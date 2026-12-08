package com.nunziotech.koradest.core.domain

import com.nunziotech.koradest.core.domain.calc.SchoolRecords
import com.nunziotech.koradest.core.model.PaymentDetail
import com.nunziotech.koradest.core.model.SchoolPayrollRow
import com.nunziotech.koradest.core.model.SchoolPayrollSection
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SchoolRecordsTest {

    private fun row(section: SchoolPayrollSection, vararg cells: String) =
        SchoolPayrollRow(section, cells.toList(), emptyList(), 2025)

    @Test
    fun contractsExposeKindDatesSchoolAndHours() {
        val contract = SchoolRecords.contracts(
            listOf(
                row(
                    SchoolPayrollSection.CONTRACTS,
                    "ROSSI ANNA", "", "Supplenza breve", "Z0000001", "18/12/2025", "23/12/2025", "Acquisito",
                    "ABCD00000E", "18:00", "18:00", "0:00",
                ),
            ),
        ).single()
        assertEquals("Supplenza breve", contract.kind)
        assertEquals(LocalDate.of(2025, 12, 18), contract.start)
        assertEquals(LocalDate.of(2025, 12, 23), contract.end)
        assertEquals("ABCD00000E", contract.schoolCode)
        assertEquals("18:00", contract.weeklyHours)
        assertEquals("Acquisito", contract.status)
        assertTrue(contract.isActive(LocalDate.of(2025, 12, 23)))
    }

    @Test
    fun paymentsReadMonthsDescriptionAndAmount() {
        val payment = SchoolRecords.payments(
            listOf(
                row(
                    SchoolPayrollSection.PAYMENTS,
                    "ROSSI ANNA", "1234567", "01/2026", "12/2025", "31 - EMISSIONE SPECIALE", "EMESSO", "1.183,69",
                ),
            ),
        ).single()
        assertEquals(YearMonth.of(2026, 1), payment.paidIn)
        assertEquals(YearMonth.of(2025, 12), payment.competence)
        assertEquals("EMISSIONE SPECIALE", payment.description)
        assertEquals("EMESSO", payment.status)
        assertEquals(118_369L, payment.amountCents)
    }

    @Test
    fun creditDatesLinkPaymentsToTheirDetails() {
        val payments = SchoolRecords.payments(
            listOf(
                SchoolPayrollRow(
                    SchoolPayrollSection.PAYMENTS,
                    listOf("1", "12/2025", "12/2025", "0 - ORDINARIA", "EMESSO", "100,00"),
                    listOf("1", "202512", "0"),
                ),
            ),
        )
        val detail = PaymentDetail(
            payments.single().reference!!, 10_000L, null, LocalDate.of(2025, 12, 15), null, "", "", "", "", "", "", "",
        )
        assertEquals(
            LocalDate.of(2025, 12, 15),
            SchoolRecords.creditDates(payments, listOf(detail))[YearMonth.of(2025, 12) to 10_000L],
        )
    }

    @Test
    fun installmentsAndSeveranceIgnoreMalformedRows() {
        val rows = listOf(
            row(SchoolPayrollSection.INSTALLMENTS, "ROSSI ANNA", "06 - 2025", "126,58"),
            row(SchoolPayrollSection.INSTALLMENTS, "senza dati"),
            row(
                SchoolPayrollSection.SEVERANCE,
                "123", "ROSSI ANNA", "Z0000001", "08/02/2025", "30/06/2025", "TFR2", "Termine Contratto", "Inviato", "0001",
            ),
        )
        assertEquals(12_658L, SchoolRecords.installments(rows).single().amountCents)
        val file = SchoolRecords.severance(rows).single()
        assertEquals("TFR2", file.model)
        assertEquals(listOf("Termine Contratto", "Inviato"), file.details)
    }

    @Test
    fun installmentsPreserveStatusDetailsAndMatchPaymentsAndContracts() {
        val rows = listOf(
            SchoolPayrollRow(
                SchoolPayrollSection.INSTALLMENTS,
                listOf("ROSSI ANNA", "11 - 2025", "Autorizzato pagamento", "1.250,00"),
                listOf("123", "202511", "0"),
                2025,
            ),
            SchoolPayrollRow(
                SchoolPayrollSection.PAYMENTS,
                listOf("ROSSI ANNA", "123", "12/2025", "11/2025", "31 - EMISSIONE SPECIALE", "EMESSO", "1.250,00"),
                listOf("123", "202512", "31"),
                2025,
            ),
            row(
                SchoolPayrollSection.CONTRACTS,
                "ROSSI ANNA", "", "Supplenza breve", "Z0000001", "01/11/2025", "30/11/2025", "Acquisito",
                "ABCD00000E", "18:00",
            ),
        )
        val installment = SchoolRecords.installments(rows).single()
        assertEquals(YearMonth.of(2025, 11), installment.period)
        assertEquals("Autorizzato pagamento", installment.status)
        assertEquals(listOf("Autorizzato pagamento"), installment.details)
        assertEquals("123", installment.reference?.enrolment)
        val linkedPayments = SchoolRecords.paymentsForInstallment(installment.period, SchoolRecords.payments(rows))
        assertEquals(1, linkedPayments.size)
        assertEquals("EMESSO", linkedPayments.single().status)
        val linkedContracts = SchoolRecords.contractsForPeriod(installment.period, SchoolRecords.contracts(rows))
        assertEquals(1, linkedContracts.size)
        assertEquals("ABCD00000E", linkedContracts.single().schoolCode)
    }

    @Test
    fun evaluatesShortSubstituteArrearsSchoolApprovalAndFundsStatuses() {
        val today = LocalDate.of(2026, 12, 10)
        val sepRef = com.nunziotech.koradest.core.model.PaymentReference("123", "202609", "31")
        val rows = listOf(
            SchoolPayrollRow(
                SchoolPayrollSection.INSTALLMENTS,
                listOf("ROSSI ANNA", "09 - 2026", "Autorizzato pagamento", "1.100,00"),
                listOf("123", "202609", "31"),
                2026,
            ),
            SchoolPayrollRow(
                SchoolPayrollSection.PAYMENTS,
                listOf("ROSSI ANNA", "123", "10/2026", "09/2026", "31 - EMISSIONE SPECIALE", "EMESSO", "1.100,00"),
                listOf("123", "202609", "31"),
                2026,
            ),
            SchoolPayrollRow(
                SchoolPayrollSection.INSTALLMENTS,
                listOf("ROSSI ANNA", "10 - 2026", "IN ATTESA DI FONDI", "1.250,00"),
                emptyList(),
                2026,
            ),
            SchoolPayrollRow(
                SchoolPayrollSection.INSTALLMENTS,
                listOf("ROSSI ANNA", "11 - 2026", "AUTORIZZATO SCUOLA"),
                emptyList(),
                2026,
            ),
            SchoolPayrollRow(
                SchoolPayrollSection.INSTALLMENTS,
                listOf("ROSSI ANNA", "12 - 2026", "ELABORATO"),
                emptyList(),
                2026,
            ),
        )
        val sepDetail = PaymentDetail(
            sepRef, 110_000L, null, LocalDate.of(2026, 10, 27), LocalDate.of(2026, 10, 27), "", "", "", "", "", "", "",
        )
        val reports = SchoolRecords.evaluateInstallments(rows, listOf(sepDetail), emptyList(), today)
            .associateBy { it.period }

        val sep = reports.getValue(YearMonth.of(2026, 9))
        assertEquals(com.nunziotech.koradest.core.domain.calc.InstallmentStage.PAID, sep.stage)
        assertTrue(sep.isPaid)
        assertTrue(sep.schoolAccepted)
        assertEquals(true, sep.fundsAvailable)

        val oct = reports.getValue(YearMonth.of(2026, 10))
        assertEquals(com.nunziotech.koradest.core.domain.calc.InstallmentStage.WAITING_FUNDS, oct.stage)
        assertTrue(oct.isPending)
        assertTrue(oct.isArrears)
        assertTrue(oct.schoolAccepted)
        assertTrue(oct.approved)
        assertEquals(false, oct.fundsAvailable)
        assertEquals(125_000L, oct.totalAmountCents)

        val nov = reports.getValue(YearMonth.of(2026, 11))
        assertEquals(com.nunziotech.koradest.core.domain.calc.InstallmentStage.SCHOOL_AUTHORIZED, nov.stage)
        assertTrue(nov.isPending)
        assertTrue(nov.isArrears)
        assertTrue(nov.schoolAccepted)
        assertEquals(0L, nov.totalAmountCents)

        val dec = reports.getValue(YearMonth.of(2026, 12))
        assertEquals(com.nunziotech.koradest.core.domain.calc.InstallmentStage.ELABORATING, dec.stage)
        assertTrue(dec.isPending)
        org.junit.Assert.assertFalse(dec.isArrears)
        org.junit.Assert.assertFalse(dec.schoolAccepted)
    }
}
