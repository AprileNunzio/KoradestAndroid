package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.BudgetEntry
import com.nunziotech.koradest.core.model.MovementType
import java.time.YearMonth

data class BudgetSummary(
    val incomeCents: Long,
    val expenseCents: Long,
    val balanceCents: Long,
    val savingsRateBasisPoints: Int?,
    val expenseByCategory: Map<BudgetCategory, Long>,
)

object BudgetCalculator {
    fun summarize(entries: List<BudgetEntry>): BudgetSummary {
        val income = entries.filter { it.type == MovementType.INCOME }.sumOf { it.amountCents }
        val expenses = entries.filter { it.type == MovementType.EXPENSE }
        val expense = expenses.sumOf { it.amountCents }
        val balance = income - expense
        val rate = if (income > 0) ((balance * 10_000L) / income).coerceIn(-10_000L, 10_000L).toInt() else null
        return BudgetSummary(
            incomeCents = income,
            expenseCents = expense,
            balanceCents = balance,
            savingsRateBasisPoints = rate,
            expenseByCategory = expenses.groupBy { it.category }
                .mapValues { (_, values) -> values.sumOf { it.amountCents } }
                .toList().sortedByDescending { it.second }.toMap(),
        )
    }

    fun forMonth(entries: List<BudgetEntry>, month: YearMonth): List<BudgetEntry> =
        entries.filter { YearMonth.from(it.date) == month }
}
