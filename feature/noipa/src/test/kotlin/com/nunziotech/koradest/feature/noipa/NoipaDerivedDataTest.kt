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
    }
}
