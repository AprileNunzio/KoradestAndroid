package com.nunziotech.koradest.core.domain

import com.nunziotech.koradest.core.domain.calc.CreditSchedule
import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.model.NoipaSnapshot
import com.nunziotech.koradest.core.model.UpcomingPayment
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CreditScheduleTest {

    private val today = LocalDate.of(2026, 11, 29)

    private fun payment(date: LocalDate, cents: Long) =
        UpcomingPayment("", YearMonth.from(date), cents, 0, date, "", "", "")

    private fun schedule(vararg payments: UpcomingPayment) = CreditSchedule.of(
        NoipaSnapshot(null, emptyList(), emptyList(), payments.toList()), NoipaArchive(), today,
    )

    @Test
    fun withoutDataThereIsNothingToShow() {
        assertEquals(CreditSchedule(null, null), schedule())
    }

    @Test
    fun sameDayPaymentsAreAddedTogether() {
        val day = LocalDate.of(2026, 12, 15)
        val result = schedule(payment(day, 100), payment(day, 200), payment(day.plusDays(8), 999))
        assertEquals(300L, result.next?.amountCents)
        assertEquals(2, result.next?.count)
        assertEquals(1299L, result.next?.monthTotalCents)
        assertEquals(3, result.next?.monthCount)
        assertEquals(16, result.next?.daysFrom(today))
        assertNull(result.last)
    }

    @Test
    fun todayCountsAsNextAndEarlierOnesAsLast() {
        val result = schedule(payment(today, 100), payment(today.minusDays(6), 200))
        assertEquals(today, result.next?.date)
        assertEquals(200L, result.last?.amountCents)
    }

    @Test
    fun surfacesUnpaidShortSubstituteArrearsWhenNoConfirmedNextDateExists() {
        val december = LocalDate.of(2026, 12, 10)
        val archive = NoipaArchive(
            school = listOf(
                com.nunziotech.koradest.core.model.SchoolPayrollRow(
                    com.nunziotech.koradest.core.model.SchoolPayrollSection.INSTALLMENTS,
                    listOf("ROSSI ANNA", "10 - 2026", "IN ATTESA DI FONDI", "1.200,00"),
                    emptyList(),
                    2026,
                ),
                com.nunziotech.koradest.core.model.SchoolPayrollRow(
                    com.nunziotech.koradest.core.model.SchoolPayrollSection.INSTALLMENTS,
                    listOf("ROSSI ANNA", "11 - 2026", "AUTORIZZATO SCUOLA", "1.100,00"),
                    emptyList(),
                    2026,
                ),
            ),
        )
        val result = CreditSchedule.of(
            NoipaSnapshot(null, emptyList(), emptyList(), emptyList()),
            archive,
            december,
        )
        assertNull(result.next)
        assertEquals(2, result.pendingCount)
        assertEquals(2, result.arrearsCount)
        assertEquals(230_000L, result.pendingTotalCents)
        assertEquals(YearMonth.of(2026, 10), result.oldestPending?.period)
        assertEquals(com.nunziotech.koradest.core.domain.calc.InstallmentStage.WAITING_FUNDS, result.oldestPending?.stage)
    }

    @Test
    fun ignoredPendingInstallmentIsExcludedFromSchedule() {
        val december = LocalDate.of(2026, 12, 10)
        val archive = NoipaArchive(
            school = listOf(
                com.nunziotech.koradest.core.model.SchoolPayrollRow(
                    com.nunziotech.koradest.core.model.SchoolPayrollSection.INSTALLMENTS,
                    listOf("ROSSI ANNA", "05 - 2017", "IN ATTESA DI FONDI", "1.200,00"),
                    emptyList(),
                    2017,
                ),
            ),
        )
        val result = CreditSchedule.of(
            snapshot = NoipaSnapshot(null, emptyList(), emptyList(), emptyList()),
            archive = archive,
            today = december,
            ignoredPendingKeys = setOf(
                com.nunziotech.koradest.core.domain.calc.PendingPaymentKeys.installment(YearMonth.of(2017, 5)),
            ),
        )
        assertNull(result.next)
        assertEquals(0, result.pendingCount)
        assertEquals(0, result.arrearsCount)
        assertEquals(0L, result.pendingTotalCents)
    }

    @Test
    fun ignoredUpcomingPaymentIsExcludedWithoutAffectingLastCredit() {
        val upcoming = UpcomingPayment("202612", YearMonth.of(2026, 12), 150_000L, 0, LocalDate.of(2026, 12, 15), "ORD-1", "", "")
        val past = UpcomingPayment("202611", YearMonth.of(2026, 11), 140_000L, 0, LocalDate.of(2026, 11, 23), "ORD-0", "", "")
        val result = CreditSchedule.of(
            snapshot = NoipaSnapshot(null, emptyList(), emptyList(), listOf(upcoming, past)),
            archive = NoipaArchive(),
            today = today,
            ignoredPendingKeys = setOf(
                com.nunziotech.koradest.core.domain.calc.PendingPaymentKeys.announced(upcoming),
            ),
        )
        assertNull(result.next)
        assertEquals(140_000L, result.last?.amountCents)
    }
}
