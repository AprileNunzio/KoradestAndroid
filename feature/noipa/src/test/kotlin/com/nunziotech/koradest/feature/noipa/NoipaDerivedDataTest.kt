package com.nunziotech.koradest.feature.noipa

import com.nunziotech.koradest.core.domain.calc.InstallmentStage
import com.nunziotech.koradest.core.domain.calc.InstallmentVerification
import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.model.NoipaSnapshot
import com.nunziotech.koradest.core.model.PaymentDetail
import com.nunziotech.koradest.core.model.PaymentReference
import com.nunziotech.koradest.core.model.SchoolPayrollRow
import com.nunziotech.koradest.core.model.SchoolPayrollSection
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NoipaDerivedDataTest {

    @Test
    fun computeProducesImmutableCollectionsAndSeparatesHistoricalFromPending() {
        val today = LocalDate.of(2026, 12, 9)
        val futureRef = PaymentReference("1", "202612", "31")
        val rows = listOf(
            SchoolPayrollRow(
                SchoolPayrollSection.CONTRACTS,
                listOf("Sup. breve", "01/09/2026", "30/06/2027", "RMIS001001", "18:00", "ATTIVO"),
                emptyList(),
                2026,
            ),
            SchoolPayrollRow(
                SchoolPayrollSection.INSTALLMENTS,
                listOf("ROSSI ANNA", "05 - 2024", "AUTORIZZATO PAGAMENTO", "1.100,00"),
                emptyList(),
                2024,
            ),
            SchoolPayrollRow(
                SchoolPayrollSection.PAYMENTS,
                listOf("ROSSI ANNA", "1", "05/2024", "05/2024", "10 - ORDINARIA", "EMESSO", "1.100,00"),
                listOf("1", "202405", "10"),
                2024,
            ),
            SchoolPayrollRow(
                SchoolPayrollSection.INSTALLMENTS,
                listOf("ROSSI ANNA", "10 - 2026", "IN ATTESA DI FONDI", "1.250,00"),
                emptyList(),
                2026,
            ),
            SchoolPayrollRow(
                SchoolPayrollSection.INSTALLMENTS,
                listOf("ROSSI ANNA", "11 - 2026", "AUTORIZZATO PAGAMENTO", "1.150,00"),
                emptyList(),
                2026,
            ),
            SchoolPayrollRow(
                SchoolPayrollSection.PAYMENTS,
                listOf("ROSSI ANNA", "1", "12/2026", "11/2026", "31 - SPECIALE", "EMESSO", "1.150,00"),
                listOf("1", "202612", "31"),
                2026,
            ),
        )
        val futureDetail = PaymentDetail(
            reference = futureRef,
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
        val archive = NoipaArchive(school = rows, payments = listOf(futureDetail))
        val derived = NoipaDerivedData.compute(
            snapshot = NoipaSnapshot(null, emptyList(), emptyList(), emptyList()),
            archive = archive,
            today = today,
        )

        assertNotNull(derived.activeContract)
        assertNotNull(derived.nextUpcomingPayment)
        assertEquals(futureRef, derived.nextUpcomingPayment?.reference)
        assertTrue(derived.hasPendingInstallments)
        assertEquals(2, derived.pendingInstallments.size)
        assertEquals(YearMonth.of(2026, 10), derived.pendingInstallments.first().period)
        assertEquals(InstallmentStage.WAITING_FUNDS, derived.pendingInstallments[0].stage)
        assertEquals(InstallmentStage.PAYMENT_AUTHORIZED, derived.pendingInstallments[1].stage)
        val historical = derived.installmentReports.first { it.period == YearMonth.of(2024, 5) }
        assertTrue(historical.isPaid)
        assertFalse(historical.isPending)
        assertEquals(InstallmentVerification.SETTLED_HISTORICAL, historical.verification)
        assertTrue(derived.uncreditedPayments.isEmpty())
        assertTrue(derived.hasUncreditedItems)
        assertEquals(2, derived.uncreditedItemCount)
        assertEquals(240_000L, derived.uncreditedTotalCents)
    }

    @Test
    fun uncreditedPaymentsIncludesStandaloneUpcomingAndExcludesCreditedOrDuplicateItems() {
        val today = LocalDate.of(2026, 12, 9)
        val paidRef = PaymentReference("1", "202611", "10")
        val upcomingRef = PaymentReference("1", "202612", "10")
        val cancelledRef = PaymentReference("1", "202612", "99")
        val rows = listOf(
            SchoolPayrollRow(
                SchoolPayrollSection.PAYMENTS,
                listOf("ROSSI ANNA", "1", "11/2026", "11/2026", "10 - ORDINARIA", "EMESSO", "1.600,00"),
                listOf("1", "202611", "10"),
                2026,
            ),
            SchoolPayrollRow(
                SchoolPayrollSection.PAYMENTS,
                listOf("ROSSI ANNA", "1", "12/2026", "12/2026", "10 - ORDINARIA", "EMESSO", "1.700,00"),
                listOf("1", "202612", "10"),
                2026,
            ),
            SchoolPayrollRow(
                SchoolPayrollSection.PAYMENTS,
                listOf("ROSSI ANNA", "1", "12/2026", "12/2026", "99 - SPECIALE", "EMESSO", "300,00"),
                listOf("1", "202612", "99"),
                2026,
            ),
        )
        val details = listOf(
            PaymentDetail(
                reference = paidRef,
                netCents = 160_000L,
                irpefCents = null,
                payableOn = LocalDate.of(2026, 11, 23),
                collectedOn = LocalDate.of(2026, 11, 23),
                orderNumber = "ORD-NOV",
                officeCode = "",
                method = "",
                bank = "",
                branch = "",
                accountLastFour = "",
                receipt = "",
            ),
            PaymentDetail(
                reference = upcomingRef,
                netCents = 170_000L,
                irpefCents = null,
                payableOn = LocalDate.of(2026, 12, 23),
                collectedOn = null,
                orderNumber = "ORD-DEC",
                officeCode = "",
                method = "",
                bank = "",
                branch = "",
                accountLastFour = "",
                receipt = "",
            ),
            PaymentDetail(
                reference = cancelledRef,
                netCents = 30_000L,
                irpefCents = null,
                payableOn = LocalDate.of(2026, 12, 20),
                collectedOn = null,
                orderNumber = "ORD-CAN",
                officeCode = "",
                method = "",
                bank = "",
                branch = "",
                accountLastFour = "",
                receipt = "",
                cancelled = true,
            ),
        )
        val snapshot = NoipaSnapshot(
            profile = null,
            payslips = listOf(
                com.nunziotech.koradest.core.model.Payslip(
                    id = "ps-nov",
                    indexName = "202611",
                    referenceMonth = YearMonth.of(2026, 11),
                    netCents = 160_000L,
                    grossCents = 200_000L,
                    deductionsCents = 40_000L,
                    issueType = "Ordinaria",
                    administration = "",
                    producedOn = LocalDate.of(2026, 11, 14),
                    payableOn = LocalDate.of(2026, 11, 23),
                    earnings = emptyList(),
                    deductions = emptyList(),
                    pdfStored = true,
                ),
                com.nunziotech.koradest.core.model.Payslip(
                    id = "ps-dec-dup",
                    indexName = "202612",
                    referenceMonth = YearMonth.of(2026, 12),
                    netCents = 170_000L,
                    grossCents = 210_000L,
                    deductionsCents = 40_000L,
                    issueType = "Ordinaria",
                    administration = "",
                    producedOn = LocalDate.of(2026, 12, 8),
                    payableOn = LocalDate.of(2026, 12, 23),
                    earnings = emptyList(),
                    deductions = emptyList(),
                    pdfStored = true,
                ),
                com.nunziotech.koradest.core.model.Payslip(
                    id = "ps-dec-extra",
                    indexName = "202612-S",
                    referenceMonth = YearMonth.of(2026, 12),
                    netCents = 45_000L,
                    grossCents = 55_000L,
                    deductionsCents = 10_000L,
                    issueType = "Speciale",
                    administration = "",
                    producedOn = LocalDate.of(2026, 12, 8),
                    payableOn = LocalDate.of(2026, 12, 18),
                    earnings = emptyList(),
                    deductions = emptyList(),
                    pdfStored = true,
                ),
            ),
            certificates = emptyList(),
            upcomingPayments = listOf(
                com.nunziotech.koradest.core.model.UpcomingPayment(
                    installment = "202612",
                    period = YearMonth.of(2026, 12),
                    netCents = 170_000L,
                    irpefCents = 20_000L,
                    payableOn = LocalDate.of(2026, 12, 23),
                    orderNumber = "ORD-DEC",
                    sidiCode = "",
                    status = "AUTORIZZATO",
                ),
                com.nunziotech.koradest.core.model.UpcomingPayment(
                    installment = "202612",
                    period = YearMonth.of(2026, 12),
                    netCents = 25_000L,
                    irpefCents = 5_000L,
                    payableOn = LocalDate.of(2026, 12, 28),
                    orderNumber = "ORD-BONUS",
                    sidiCode = "RMIS001",
                    status = "AUTORIZZATO",
                ),
            ),
        )
        val derived = NoipaDerivedData.compute(
            snapshot = snapshot,
            archive = NoipaArchive(school = rows, payments = details),
            today = today,
        )

        assertEquals(1, derived.uncreditedPayments.size)
        assertEquals(upcomingRef, derived.uncreditedPayments.single().reference)
        assertEquals(1, derived.uncreditedAnnouncedPayments.size)
        assertEquals("ORD-BONUS", derived.uncreditedAnnouncedPayments.single().orderNumber)
        assertEquals(1, derived.uncreditedPayslips.size)
        assertEquals("ps-dec-extra", derived.uncreditedPayslips.single().id)
        assertEquals(3, derived.uncreditedItemCount)
        assertEquals(240_000L, derived.uncreditedTotalCents)
    }

    @Test
    fun ignoredPendingKeysExcludeStaleInstallmentsAndUpdateTotals() {
        val today = LocalDate.of(2026, 12, 10)
        val rows = listOf(
            SchoolPayrollRow(
                SchoolPayrollSection.INSTALLMENTS,
                listOf("ROSSI ANNA", "05 - 2017", "IN ATTESA DI FONDI", "1.200,00"),
                emptyList(),
                2017,
            ),
        )
        val derived = NoipaDerivedData.compute(
            snapshot = NoipaSnapshot(null, emptyList(), emptyList(), emptyList()),
            archive = NoipaArchive(school = rows),
            today = today,
            ignoredPendingKeys = setOf(
                com.nunziotech.koradest.core.domain.calc.PendingPaymentKeys.installment(YearMonth.of(2017, 5)),
            ),
        )

        assertEquals(1, derived.installmentReports.size)
        assertEquals(0, derived.pendingInstallments.size)
        assertEquals(0, derived.uncreditedItemCount)
        assertEquals(0L, derived.uncreditedTotalCents)
    }
}
