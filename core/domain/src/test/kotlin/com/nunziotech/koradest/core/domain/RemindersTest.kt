package com.nunziotech.koradest.core.domain

import com.nunziotech.koradest.core.domain.calc.Credit
import com.nunziotech.koradest.core.domain.calc.DueItem
import com.nunziotech.koradest.core.domain.calc.ReminderKind
import com.nunziotech.koradest.core.domain.calc.Reminders
import com.nunziotech.koradest.core.model.BudgetCategory
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Test

class RemindersTest {

    private val now = LocalDateTime.of(2026, 11, 29, 12, 0)

    private fun due(date: LocalDate, category: BudgetCategory = BudgetCategory.RENT_MORTGAGE) =
        DueItem(date, "x", 100, category, null, false)

    @Test
    fun remindsTheDayBeforePaymentsAndOnTheCreditDay() {
        val result = Reminders.plan(
            listOf(
                due(LocalDate.of(2026, 12, 5)),
                due(LocalDate.of(2026, 11, 30)),
                due(LocalDate.of(2026, 12, 6), BudgetCategory.SALARY),
                due(LocalDate.of(2027, 6, 1)),
            ),
            Credit(YearMonth.of(2026, 12), LocalDate.of(2026, 12, 15), 100, 1),
            now,
        )
        assertEquals(
            listOf(
                LocalDateTime.of(2026, 12, 1, 9, 0),
                LocalDateTime.of(2026, 12, 4, 9, 0),
                LocalDateTime.of(2026, 12, 15, 7, 0),
            ),
            result.map { it.at },
        )
        assertEquals(
            listOf(ReminderKind.MONTHLY_CHECK, ReminderKind.PAYMENT_DUE, ReminderKind.CREDIT),
            result.map { it.kind },
        )
    }

    @Test
    fun creditReminderUsesTheConfiguredTime() {
        val result = Reminders.plan(
            emptyList(),
            Credit(YearMonth.of(2026, 12), LocalDate.of(2026, 12, 15), 100, 1),
            now,
            creditTime = java.time.LocalTime.of(8, 30),
        )
        assertEquals(
            listOf(LocalDateTime.of(2026, 12, 1, 9, 0), LocalDateTime.of(2026, 12, 15, 8, 30)),
            result.map { it.at },
        )
    }

    @Test
    fun monthlyCheckMovesToNextMonthWhenFirstPassed() {
        val afterNine = LocalDateTime.of(2026, 12, 1, 10, 0)
        val result = Reminders.nextMonthlyCheck(afterNine)
        assertEquals(LocalDateTime.of(2027, 1, 1, 9, 0), result.at)
        assertEquals(ReminderKind.MONTHLY_CHECK, result.kind)
    }
}
