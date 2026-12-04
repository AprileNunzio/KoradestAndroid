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
}
