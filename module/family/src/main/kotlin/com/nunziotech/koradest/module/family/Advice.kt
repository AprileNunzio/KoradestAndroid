package com.nunziotech.koradest.module.family

import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class AdviceLevel { NOTHING_DUE, COMFORTABLE, TIGHT, SHORTFALL }

data class UpcomingExpense(
    val transactionId: String,
    val description: String,
    val dueDate: LocalDate,
    val remainingCents: Long,
    val reservedCents: Long,
    val toReserveCents: Long,
    val suggestedMonthlyCents: Long,
    val overdue: Boolean,
)

data class SpendingAdvice(
    val upcoming: List<UpcomingExpense>,
    val totalToReserveCents: Long,
    val monthlyToReserveCents: Long,
    val monthlySurplusCents: Long,
    val level: AdviceLevel,
)

object AdviceEngine {
    const val HorizonMonths = 6L

    fun advise(ledger: FamilyLedger, today: LocalDate, monthlySurplusCents: Long): SpendingAdvice {
        val horizon = today.plusMonths(HorizonMonths)
        val upcoming = ledger.transactions
            .filter { it.category.flow == MoneyFlow.EXPENSE && PaymentLogic.remainingCents(it) > 0L && !it.date.isAfter(horizon) }
            .sortedBy { it.date }
            .map { transaction ->
                val remaining = PaymentLogic.remainingCents(transaction)
                val reserved = transaction.reservedCents.coerceIn(0L, remaining)
                val toReserve = remaining - reserved
                val months = ChronoUnit.MONTHS.between(today, transaction.date).coerceAtLeast(1L)
                UpcomingExpense(
                    transactionId = transaction.id,
                    description = transaction.description,
                    dueDate = transaction.date,
                    remainingCents = remaining,
                    reservedCents = reserved,
                    toReserveCents = toReserve,
                    suggestedMonthlyCents = (toReserve + months - 1) / months,
                    overdue = transaction.date.isBefore(today),
                )
            }
        val total = upcoming.sumOf { it.toReserveCents }
        val monthly = upcoming.sumOf { it.suggestedMonthlyCents }
        val level = when {
            upcoming.isEmpty() || total == 0L -> AdviceLevel.NOTHING_DUE
            monthlySurplusCents <= 0L -> AdviceLevel.SHORTFALL
            monthlySurplusCents < monthly -> AdviceLevel.TIGHT
            else -> AdviceLevel.COMFORTABLE
        }
        return SpendingAdvice(upcoming, total, monthly, monthlySurplusCents, level)
    }
}
