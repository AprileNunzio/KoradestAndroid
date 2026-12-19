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
    val dueIncomeCents: Long = 0L,
    val dueExpenseCents: Long = 0L,
    val overdueCount: Int = 0,
    val expenseByMethod: Map<PaymentMethod, Long> = emptyMap(),
)

data class BudgetUsage(
    val category: FamilyCategory,
    val limitCents: Long,
    val spentCents: Long,
    val usageBasisPoints: Int,
    val status: BudgetStatus,
    val committedCents: Long = 0L,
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

    fun accountBalances(ledger: FamilyLedger): Map<String, Long> {
        val deltas = HashMap<String, Long>()
        ledger.transactions.forEach { transaction ->
            val sign = if (transaction.category.flow == MoneyFlow.INCOME) 1L else -1L
            PaymentLogic.breakdown(transaction, ledger).forEach { part ->
                val id = part.accountId ?: return@forEach
                deltas.merge(id, sign * part.amountCents, Long::plus)
            }
        }
        ledger.transfers.forEach { transfer ->
            deltas.merge(transfer.fromAccountId, -transfer.amountCents, Long::plus)
            deltas.merge(transfer.toAccountId, transfer.amountCents, Long::plus)
        }
        return ledger.accounts.associate { it.id to it.openingBalanceCents + (deltas[it.id] ?: 0L) }
    }

    fun netWorthCents(ledger: FamilyLedger): Long = accountBalances(ledger).values.sum()

    fun summarize(ledger: FamilyLedger, month: YearMonth, today: LocalDate? = null): MonthSummary {
        val live = ledger.transactions.filter { it.status != PaymentStatus.SKIPPED }
        val paid = live.flatMap { transaction ->
            PaymentLogic.breakdown(transaction, ledger).filter { YearMonth.from(it.date) == month }.map { transaction to it }
        }
        val income = paid.filter { it.first.category.flow == MoneyFlow.INCOME }.sumOf { it.second.amountCents }
        val expenseParts = paid.filter { it.first.category.flow == MoneyFlow.EXPENSE }
        val expense = expenseParts.sumOf { it.second.amountCents }
        val balance = income - expense
        val due = live.filter { YearMonth.from(it.date) == month }
        return MonthSummary(
            month = month,
            incomeCents = income,
            expenseCents = expense,
            balanceCents = balance,
            savingsRateBasisPoints = if (income > 0) ((balance * 10_000L) / income).coerceIn(-10_000L, 10_000L).toInt() else null,
            expenseByCategory = expenseParts.groupBy { it.first.category }.mapValues { (_, v) -> v.sumOf { it.second.amountCents } }
                .toList().sortedByDescending { it.second }.toMap(),
            expenseByMember = expenseParts.groupBy { it.first.memberId }.mapValues { (_, v) -> v.sumOf { it.second.amountCents } }
                .toList().sortedByDescending { it.second }.toMap(),
            dueIncomeCents = due.filter { it.category.flow == MoneyFlow.INCOME }.sumOf(PaymentLogic::remainingCents),
            dueExpenseCents = due.filter { it.category.flow == MoneyFlow.EXPENSE }.sumOf(PaymentLogic::remainingCents),
            overdueCount = if (today == null) 0 else due.count { PaymentLogic.isOverdue(it, today) },
            expenseByMethod = expenseParts.groupBy { it.second.method }.mapValues { (_, v) -> v.sumOf { it.second.amountCents } },
        )
    }

    fun budgetUsage(ledger: FamilyLedger, month: YearMonth): List<BudgetUsage> {
        val spent = summarize(ledger, month).expenseByCategory
        val committed = ledger.transactions
            .filter { it.category.flow == MoneyFlow.EXPENSE && YearMonth.from(it.date) == month }
            .groupBy { it.category }
            .mapValues { (_, v) -> v.sumOf(PaymentLogic::remainingCents) }
        return ledger.budgets.filter { it.monthlyLimitCents > 0 }.map { budget ->
            val paid = spent[budget.category] ?: 0L
            val pending = committed[budget.category] ?: 0L
            val used = paid + pending
            val basisPoints = (used * 10_000L / budget.monthlyLimitCents).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            BudgetUsage(
                category = budget.category,
                limitCents = budget.monthlyLimitCents,
                spentCents = paid,
                committedCents = pending,
                usageBasisPoints = basisPoints,
                status = when {
                    used > budget.monthlyLimitCents -> BudgetStatus.EXCEEDED
                    basisPoints >= WarningThresholdBasisPoints -> BudgetStatus.WARNING
                    else -> BudgetStatus.ON_TRACK
                },
            )
        }.sortedByDescending { it.usageBasisPoints }
    }

    fun materializeRecurring(ledger: FamilyLedger, month: YearMonth, today: LocalDate? = null): List<FamilyTransaction> {
        val existing = ledger.transactions.mapNotNull { t -> t.recurringRuleId?.let { it to YearMonth.from(t.date) } }.toSet()
        return ledger.rules.filter { it.appliesTo(month) && (it.id to month) !in existing }.map { rule ->
            val date = rule.dateIn(month)
            val settled = rule.autoPay && rule.accountId != null && today != null && !date.isAfter(today)
            FamilyTransaction(
                id = "${rule.id}:$month",
                date = date,
                accountId = rule.accountId,
                memberId = rule.memberId,
                category = rule.category,
                amountCents = rule.amountCents,
                description = rule.description,
                recurringRuleId = rule.id,
                status = if (settled) PaymentStatus.PAID else PaymentStatus.TO_PAY,
                splits = if (settled) {
                    listOf(PaymentSplit("${rule.id}:$month:auto", PaymentMethod.DIRECT_DEBIT, rule.amountCents, rule.accountId, date))
                } else {
                    emptyList()
                },
                notes = rule.notes,
                estimated = rule.estimated,
            )
        }
    }

    private fun signedRemaining(transaction: FamilyTransaction): Long {
        val remaining = PaymentLogic.remainingCents(transaction)
        return if (transaction.category.flow == MoneyFlow.INCOME) remaining else -remaining
    }

    fun forecastMonth(ledger: FamilyLedger, month: YearMonth, today: LocalDate, salary: SalaryReference?): MonthForecast {
        val actual = summarize(ledger, month)
        val pending = materializeRecurring(ledger, month).filter { !it.date.isBefore(today) || YearMonth.from(today) != month }
        val pendingIncome = pending.filter { it.category.flow == MoneyFlow.INCOME }.sumOf { it.amountCents } + actual.dueIncomeCents
        val pendingFixed = pending.filter { it.category.flow == MoneyFlow.EXPENSE }.sumOf { it.amountCents } + actual.dueExpenseCents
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
            .filter { it.category.flow == MoneyFlow.EXPENSE && it.status != PaymentStatus.SKIPPED && it.recurringRuleId !in recurringIds }
            .flatMap { PaymentLogic.breakdown(it, ledger) }
            .filter { YearMonth.from(it.date) == month }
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
            val due = ledger.transactions.filter {
                val own = YearMonth.from(it.date)
                own == month || (offset == 0 && own.isBefore(month))
            }.sumOf { signedRemaining(it) }
            val net = projected.sumOf { it.signedCents } + due + salaryNet
            balance += net
            CashflowPoint(month, net, balance)
        }
    }

    fun goalContributions(ledger: FamilyLedger, goalId: String, month: YearMonth? = null): Long =
        ledger.transactions.filter { it.goalId == goalId && it.status != PaymentStatus.SKIPPED }
            .flatMap { PaymentLogic.breakdown(it, ledger) }
            .filter { month == null || YearMonth.from(it.date) == month }
            .sumOf { it.amountCents }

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
