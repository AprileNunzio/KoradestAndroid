package com.nunziotech.koradest.module.family

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

enum class BudgetStatus { ON_TRACK, WARNING, EXCEEDED }

data class MonthSummary(
    val month: YearMonth,
    val incomeCents: Long,
    val expenseCents: Long,
    val balanceCents: Long,
    val savingsRateBasisPoints: Int?,
    val expenseByCategory: Map<FamilyCategory, Long>,
    val expenseByMember: Map<String?, Long>,
)

data class BudgetUsage(
    val category: FamilyCategory,
    val limitCents: Long,
    val spentCents: Long,
    val usageBasisPoints: Int,
    val status: BudgetStatus,
)

data class MonthForecast(
    val month: YearMonth,
    val projectedIncomeCents: Long,
    val projectedExpenseCents: Long,
    val projectedBalanceCents: Long,
)

data class CashflowPoint(val month: YearMonth, val netCents: Long, val closingBalanceCents: Long)

data class GoalProgress(
    val goal: SavingsGoal,
    val progressBasisPoints: Int,
    val monthsToCompletion: Int?,
    val requiredMonthlyCents: Long?,
    val onTrack: Boolean?,
)

data class SolvencyEstimate(
    val monthsObserved: Int,
    val meanExpenseCents: Long,
    val deviationExpenseCents: Long,
    val probabilityWithinIncome: Double?,
)

object FamilyEngine {
    const val WarningThresholdBasisPoints = 8_000

    fun accountBalances(ledger: FamilyLedger): Map<String, Long> =
        ledger.accounts.associate { account ->
            account.id to account.openingBalanceCents +
                ledger.transactions.filter { it.accountId == account.id }.sumOf { it.signedCents }
        }

    fun netWorthCents(ledger: FamilyLedger): Long = accountBalances(ledger).values.sum()

    fun summarize(ledger: FamilyLedger, month: YearMonth): MonthSummary {
        val monthly = ledger.transactions.filter { YearMonth.from(it.date) == month }
        val income = monthly.filter { it.category.flow == MoneyFlow.INCOME }.sumOf { it.amountCents }
        val expenses = monthly.filter { it.category.flow == MoneyFlow.EXPENSE }
        val expense = expenses.sumOf { it.amountCents }
        val balance = income - expense
        return MonthSummary(
            month = month,
            incomeCents = income,
            expenseCents = expense,
            balanceCents = balance,
            savingsRateBasisPoints = if (income > 0) ((balance * 10_000L) / income).coerceIn(-10_000L, 10_000L).toInt() else null,
            expenseByCategory = expenses.groupBy { it.category }.mapValues { (_, v) -> v.sumOf { it.amountCents } }
                .toList().sortedByDescending { it.second }.toMap(),
            expenseByMember = expenses.groupBy { it.memberId }.mapValues { (_, v) -> v.sumOf { it.amountCents } }
                .toList().sortedByDescending { it.second }.toMap(),
        )
    }

    fun budgetUsage(ledger: FamilyLedger, month: YearMonth): List<BudgetUsage> {
        val spent = summarize(ledger, month).expenseByCategory
        return ledger.budgets.filter { it.monthlyLimitCents > 0 }.map { budget ->
            val used = spent[budget.category] ?: 0L
            val basisPoints = (used * 10_000L / budget.monthlyLimitCents).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            BudgetUsage(
                category = budget.category,
                limitCents = budget.monthlyLimitCents,
                spentCents = used,
                usageBasisPoints = basisPoints,
                status = when {
                    used > budget.monthlyLimitCents -> BudgetStatus.EXCEEDED
                    basisPoints >= WarningThresholdBasisPoints -> BudgetStatus.WARNING
                    else -> BudgetStatus.ON_TRACK
                },
            )
        }.sortedByDescending { it.usageBasisPoints }
    }

    fun materializeRecurring(ledger: FamilyLedger, month: YearMonth): List<FamilyTransaction> {
        val existing = ledger.transactions.mapNotNull { t -> t.recurringRuleId?.let { it to YearMonth.from(t.date) } }.toSet()
        return ledger.rules.filter { it.appliesTo(month) && (it.id to month) !in existing }.map { rule ->
            FamilyTransaction(
                id = "${rule.id}:$month",
                date = rule.dateIn(month),
                accountId = rule.accountId,
                memberId = rule.memberId,
                category = rule.category,
                amountCents = rule.amountCents,
                description = rule.description,
                recurringRuleId = rule.id,
            )
        }
    }

    fun forecastMonth(ledger: FamilyLedger, month: YearMonth, today: LocalDate, salary: SalaryReference?): MonthForecast {
        val actual = summarize(ledger, month)
        val pending = materializeRecurring(ledger, month).filter { !it.date.isBefore(today) || YearMonth.from(today) != month }
        val pendingIncome = pending.filter { it.category.flow == MoneyFlow.INCOME }.sumOf { it.amountCents }
        val pendingFixed = pending.filter { it.category.flow == MoneyFlow.EXPENSE }.sumOf { it.amountCents }
        val salaryAlready = ledger.transactions.any { it.category == FamilyCategory.SALARY && YearMonth.from(it.date) == month } ||
            pending.any { it.category == FamilyCategory.SALARY }
        val salaryExtra = if (salary != null && !salaryAlready) salary.netCents else 0L
        val variableProjection = variableExpenseProjection(ledger, month, today)
        val income = actual.incomeCents + pendingIncome + salaryExtra
        val expense = actual.expenseCents + pendingFixed + variableProjection
        return MonthForecast(month, income, expense, income - expense)
    }

    private fun variableExpenseProjection(ledger: FamilyLedger, month: YearMonth, today: LocalDate): Long {
        if (YearMonth.from(today) != month) return 0L
        val recurringIds = ledger.rules.map { it.id }.toSet()
        val variableSoFar = ledger.transactions
            .filter { YearMonth.from(it.date) == month && it.category.flow == MoneyFlow.EXPENSE && it.recurringRuleId !in recurringIds }
            .sumOf { it.amountCents }
        val elapsed = today.dayOfMonth.coerceAtLeast(1)
        val remaining = month.lengthOfMonth() - today.dayOfMonth
        return variableSoFar * remaining / elapsed
    }

    fun cashflow(ledger: FamilyLedger, from: YearMonth, months: Int, salary: SalaryReference?): List<CashflowPoint> {
        var balance = netWorthCents(ledger)
        return (0 until months).map { offset ->
            val month = from.plusMonths(offset.toLong())
            val projected = materializeRecurring(ledger, month)
            val hasSalaryRule = ledger.rules.any { it.category == FamilyCategory.SALARY && it.appliesTo(month) }
            val salaryNet = if (salary != null && !hasSalaryRule) salary.netCents else 0L
            val net = projected.sumOf { it.signedCents } + salaryNet
            balance += net
            CashflowPoint(month, net, balance)
        }
    }

    fun goalProgress(goal: SavingsGoal, monthlySavingCents: Long, today: LocalDate): GoalProgress {
        val remaining = (goal.targetCents - goal.savedCents).coerceAtLeast(0L)
        val progress = if (goal.targetCents > 0) (goal.savedCents * 10_000L / goal.targetCents).coerceIn(0L, 10_000L).toInt() else 0
        val months = when {
            remaining == 0L -> 0
            monthlySavingCents > 0 -> ((remaining + monthlySavingCents - 1) / monthlySavingCents).toInt()
            else -> null
        }
        val monthsToDeadline = goal.deadline?.let { ChronoUnit.MONTHS.between(today, it).toInt().coerceAtLeast(0) }
        val required = monthsToDeadline?.takeIf { it > 0 }?.let { (remaining + it - 1) / it }
        val onTrack = when {
            remaining == 0L -> true
            goal.deadline == null -> null
            months == null -> false
            monthsToDeadline == null -> null
            else -> months <= monthsToDeadline
        }
        return GoalProgress(goal, progress, months, required, onTrack)
    }

    fun solvency(ledger: FamilyLedger, lastMonths: List<YearMonth>, expectedIncomeCents: Long): SolvencyEstimate {
        val expenses = lastMonths.map { summarize(ledger, it).expenseCents }.filter { it > 0 }
        val mean = Statistics.mean(expenses)
        val deviation = Statistics.standardDeviation(expenses)
        val probability = if (expenses.size >= 3 && expectedIncomeCents > 0) {
            Statistics.probabilityAtMost(expectedIncomeCents.toDouble(), mean, deviation)
        } else {
            null
        }
        return SolvencyEstimate(expenses.size, mean.toLong(), deviation.toLong(), probability)
    }

    fun expenseTrend(ledger: FamilyLedger, months: List<YearMonth>, window: Int = 3): List<Pair<YearMonth, Double>> {
        val values = months.map { summarize(ledger, it).expenseCents }
        return months.zip(Statistics.movingAverage(values, window))
    }
}
