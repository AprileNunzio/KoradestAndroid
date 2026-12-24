package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.MovementType
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

enum class ReminderKind { PAYMENT_DUE, CREDIT, CONTRACT_END, NASPI_DEADLINE, DOCUMENT_EXPIRY, MONTHLY_CHECK }

data class Reminder(
    val at: LocalDateTime,
    val kind: ReminderKind,
)

object Reminders {

    const val Maximum = 10
    const val HorizonDays = 45L

    private val Morning = LocalTime.of(9, 0)
    val DefaultCreditTime: LocalTime = LocalTime.of(7, 0)

    fun plan(
        dues: List<DueItem>,
        credit: Credit?,
        now: LocalDateTime,
        extraDeadlines: List<Reminder> = emptyList(),
        creditTime: LocalTime = DefaultCreditTime,
    ): List<Reminder> {
        val until = now.toLocalDate().plusDays(HorizonDays)
        val payments = dues.filter { it.category.type == MovementType.EXPENSE }
            .map { Reminder(WorkingCalendar.previousWorkingDay(it.date.minusDays(1)).atTime(Morning), ReminderKind.PAYMENT_DUE) }
        val credits = listOfNotNull(credit?.date?.let { date: LocalDate ->
            Reminder(date.atTime(creditTime), ReminderKind.CREDIT)
        })
        val monthlyCheck = nextMonthlyCheck(now)
        return (payments + credits + extraDeadlines + monthlyCheck)
            .filter { it.at.isAfter(now) && !it.at.toLocalDate().isAfter(until) }
            .distinct()
            .sortedBy { it.at }
            .take(Maximum)
    }

    fun nextMonthlyCheck(now: LocalDateTime): Reminder {
        val firstThisMonth = now.toLocalDate().withDayOfMonth(1).atTime(Morning)
        val target = if (firstThisMonth.isAfter(now)) {
            firstThisMonth
        } else {
            now.toLocalDate().plusMonths(1).withDayOfMonth(1).atTime(Morning)
        }
        return Reminder(target, ReminderKind.MONTHLY_CHECK)
    }

    fun morningOf(date: LocalDate): LocalDateTime = date.atTime(Morning)
}
