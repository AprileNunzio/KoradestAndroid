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

    @Test
    fun historicalSettledPaymentsNeverInflatePendingTotal() {
        val today = LocalDate.of(2026, 12, 9)
        val rows = buildList {
            for (year in 2022..2025) {
                for (month in 1..10) {
                    val mm = "%02d".format(month)
                    add(
                        SchoolPayrollRow(
                            SchoolPayrollSection.INSTALLMENTS,
                            listOf("ROSSI ANNA", "$mm - $year", "AUTORIZZATO PAGAMENTO", "1.100,00"),
                            emptyList(),
                            year,
                        ),
                    )
                    add(
                        SchoolPayrollRow(
                            SchoolPayrollSection.PAYMENTS,
                            listOf("ROSSI ANNA", "1", "$mm/$year", "$mm/$year", "10 - EMISSIONE ORDINARIA", "EMESSO", "1.100,00"),
                            listOf("1", "${year}$mm", "10"),
                            year,
                        ),
                    )
                }
            }
            add(
                SchoolPayrollRow(
                    SchoolPayrollSection.INSTALLMENTS,
                    listOf("ROSSI ANNA", "10 - 2026", "IN ATTESA DI FONDI", "1.250,00"),
                    emptyList(),
                    2026,
                ),
            )
        }
        val reports = SchoolRecords.evaluateInstallments(rows, emptyList(), emptyList(), today)
        val pending = reports.filter { it.isPending }
        assertEquals(1, pending.size)
        assertEquals(YearMonth.of(2026, 10), pending.first().period)
        assertEquals(125_000L, pending.sumOf { it.totalAmountCents })
        val old2023 = reports.first { it.period == YearMonth.of(2023, 5) }
        assertTrue(old2023.isPaid)
        assertEquals(
            com.nunziotech.koradest.core.domain.calc.InstallmentVerification.SETTLED_HISTORICAL,
            old2023.verification,
        )
    }

    @Test
    fun installmentDetailEnrichesSchoolAuthDateAndEstimatedNet() {
        val today = LocalDate.of(2026, 12, 9)
        val rows = listOf(
            SchoolPayrollRow(
                SchoolPayrollSection.INSTALLMENTS,
                listOf("ROSSI ANNA", "11 - 2026", "ELABORATO"),
                emptyList(),
                2026,
            ),
        )
        val detail = com.nunziotech.koradest.core.model.InstallmentDetail(
            periodKey = "202611",
            processingStatus = "AUTORIZZATO SCUOLA",
            schoolAuthDate = LocalDate.of(2026, 11, 28),
            grossCents = 120_000L,
            employeeSocialCents = 11_500L,
            taxWithholdingCents = 10_000L,
        )
        val report = SchoolRecords.evaluateInstallments(
            rows = rows,
            paymentDetails = emptyList(),
            payslips = emptyList(),
            today = today,
            installmentDetails = listOf(detail),
        ).single()
        assertEquals(com.nunziotech.koradest.core.domain.calc.InstallmentStage.SCHOOL_AUTHORIZED, report.stage)
        assertEquals(LocalDate.of(2026, 11, 28), report.schoolAuthDate)
        assertEquals(98_500L, report.totalAmountCents)
        assertTrue(report.schoolAccepted)
        assertEquals(
            com.nunziotech.koradest.core.domain.calc.InstallmentVerification.VERIFIED_INSTALLMENT_DETAIL,
            report.verification,
        )
    }

    @Test
    fun futureCollectedOnDateIsNotMarkedAsPaidBeforeCreditDay() {
        val today = LocalDate.of(2026, 12, 9)
        val ref = com.nunziotech.koradest.core.model.PaymentReference("1", "202612", "31")
        val rows = listOf(
            SchoolPayrollRow(
                SchoolPayrollSection.INSTALLMENTS,
                listOf("ROSSI ANNA", "11 - 2026", "AUTORIZZATO PAGAMENTO", "1.150,00"),
                emptyList(),
                2026,
            ),
            SchoolPayrollRow(
                SchoolPayrollSection.PAYMENTS,
                listOf("ROSSI ANNA", "1", "12/2026", "11/2026", "31 - EMISSIONE SPECIALE", "EMESSO", "1.150,00"),
                listOf("1", "202612", "31"),
                2026,
            ),
        )
        val futureDetail = PaymentDetail(
            reference = ref,
            netCents = 115_000L,
            irpefCents = null,
            payableOn = LocalDate.of(2026, 12, 15),
            collectedOn = LocalDate.of(2026, 12, 15),
            orderNumber = "",
            officeCode = "",
            method = "",
            bank = "",
            branch = "",
            accountLastFour = "",
            receipt = "",
        )
        val report = SchoolRecords.evaluateInstallments(rows, listOf(futureDetail), emptyList(), today).single()
        assertEquals(com.nunziotech.koradest.core.domain.calc.InstallmentStage.PAYMENT_AUTHORIZED, report.stage)
        org.junit.Assert.assertNull(report.collectedOn)
        assertEquals(LocalDate.of(2026, 12, 15), report.payableOn)
        org.junit.Assert.assertFalse(report.isPaid)
        assertTrue(report.isPending)
    }

    @Test
    fun schoolPaymentIsUncreditedExcludesCollectedPastAndCancelled() {
        val today = LocalDate.of(2026, 12, 9)
        val ref = com.nunziotech.koradest.core.model.PaymentReference("1", "202612", "10")
        val decPayment = com.nunziotech.koradest.core.domain.calc.SchoolPayment(
            paidIn = YearMonth.of(2026, 12),
            competence = YearMonth.of(2026, 12),
            description = "ORDINARIA",
            status = "EMESSO",
            amountCents = 150_000L,
            reference = ref,
        )
        fun detail(
            payableOn: LocalDate?,
            collectedOn: LocalDate? = null,
            cancelled: Boolean = false,
            reversalDate: String = "",
        ) = PaymentDetail(
            reference = ref,
            netCents = 150_000L,
            irpefCents = null,
            payableOn = payableOn,
            collectedOn = collectedOn,
            orderNumber = "",
            officeCode = "",
            method = "",
            bank = "",
            branch = "",
            accountLastFour = "",
            receipt = "",
            cancelled = cancelled,
            reversalDate = reversalDate,
        )

        // Future payable date (even if NoiPA pre-filled future collectedOn) -> uncredited
        assertTrue(decPayment.isUncredited(today, detail(LocalDate.of(2026, 12, 23), LocalDate.of(2026, 12, 23))))
        // Payable today and not yet collected -> uncredited
        assertTrue(decPayment.isUncredited(today, detail(today, null)))
        // Already collected today -> credited
        org.junit.Assert.assertFalse(decPayment.isUncredited(today, detail(today, today)))
        // Past payable date -> credited
        org.junit.Assert.assertFalse(decPayment.isUncredited(today, detail(LocalDate.of(2026, 11, 23), null)))
        // Cancelled or reversed -> excluded
        org.junit.Assert.assertFalse(decPayment.isUncredited(today, detail(LocalDate.of(2026, 12, 23), cancelled = true)))
        org.junit.Assert.assertFalse(decPayment.isUncredited(today, detail(LocalDate.of(2026, 12, 23), reversalDate = "05/12/2026")))
        // No detail: current month EMESSO without fallback -> excluded, with future fallback -> uncredited
        org.junit.Assert.assertFalse(decPayment.isUncredited(today, null))
        assertTrue(decPayment.isUncredited(today, null, fallbackPayableOn = LocalDate.of(2026, 12, 23)))
        // Future month without detail -> uncredited
        val janPayment = decPayment.copy(paidIn = YearMonth.of(2027, 1))
        assertTrue(janPayment.isUncredited(today, null))
        // Waiting status in current month without detail -> uncredited
        val waitingPayment = decPayment.copy(status = "IN ATTESA DI FONDI")
        assertTrue(waitingPayment.isUncredited(today, null))
        // Paid or cancelled status without detail -> excluded
        org.junit.Assert.assertFalse(janPayment.copy(status = "PAGATO").isUncredited(today, null))
        org.junit.Assert.assertFalse(janPayment.copy(status = "STORNATO").isUncredited(today, null))
    }
}
