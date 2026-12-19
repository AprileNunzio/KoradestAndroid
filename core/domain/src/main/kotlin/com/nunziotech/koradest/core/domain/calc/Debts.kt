package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.Loan
import com.nunziotech.koradest.core.model.LoanKind
import java.time.LocalDate
import java.time.YearMonth

data class Installment(
    val number: Int,
    val date: LocalDate,
    val amountCents: Long,
    val interestCents: Long,
    val capitalCents: Long,
    val residualCents: Long,
)

data class LoanPlan(
    val loan: Loan,
    val installments: List<Installment>,
) {
    val neverEnds: Boolean = loan.residualCents > 0L && installments.lastOrNull()?.residualCents != 0L
    val endsOn: LocalDate? = installments.lastOrNull()?.takeIf { it.residualCents == 0L }?.date
    val futureInterestCents: Long = installments.sumOf { it.interestCents }
    val paidPercent: Int = if (loan.originalCents <= 0L) 0
    else ((loan.originalCents - loan.residualCents) * 100 / loan.originalCents).toInt().coerceIn(0, 100)
}

enum class PayoffMethod { AVALANCHE, SNOWBALL }

data class Debt(
    val id: String,
    val name: String,
    val balanceCents: Long,
    val rateBps: Int,
    val minimumCents: Long,
)

data class PayoffStep(
    val debt: Debt,
    val month: Int?,
)

data class PayoffOutcome(
    val months: Int,
    val interestCents: Long,
    val complete: Boolean,
)

data class PayoffStrategy(
    val without: PayoffOutcome,
    val with: PayoffOutcome,
    val order: List<PayoffStep>,
) {
    val savedMonths: Int? = if (without.complete && with.complete) without.months - with.months else null
    val savedInterestCents: Long? =
        if (without.complete && with.complete) without.interestCents - with.interestCents else null
}

object Debts {

    private const val MaxMonths = 480

    fun dayIn(month: YearMonth, day: Int): LocalDate = month.atDay(minOf(day, month.lengthOfMonth()))

    fun following(date: LocalDate, day: Int, months: Int = 1): LocalDate = dayIn(YearMonth.from(date).plusMonths(months.toLong()), day)

    fun schedule(loan: Loan): LoanPlan {
        val rows = ArrayList<Installment>()
        var residual = loan.residualCents
        var date = loan.nextDue
        while (residual > 0L && rows.size < MaxMonths) {
            val interest = Wallet.monthlyInterest(residual, loan.rateBps)
            if (loan.installmentCents <= interest) break
            val capital = minOf(residual, loan.installmentCents - interest)
            residual -= capital
            rows += Installment(loan.paidCount + rows.size + 1, date, capital + interest, interest, capital, residual)
            date = following(date, loan.dueDay)
        }
        return LoanPlan(loan, rows)
    }

    fun debts(loans: List<Loan>, cards: List<CardStatus>, includeMortgage: Boolean): List<Debt> {
        val fromLoans = loans
            .filter { it.residualCents > 0L && (includeMortgage || it.kind != LoanKind.MORTGAGE) }
            .map { Debt(it.id, it.name, it.residualCents, it.rateBps, it.installmentCents) }
        val fromCards = cards
            .filter { it.card.paysInInstallments && it.debtCents > 0L }
            .map { Debt(it.card.id, it.card.name, it.debtCents, it.card.rateBps, it.card.installmentCents) }
        return fromLoans + fromCards
    }

    fun strategy(debts: List<Debt>, extraCents: Long, method: PayoffMethod): PayoffStrategy {
        val alone = debts.map { simulate(listOf(it), 0L, method, shared = false) }
        val without = PayoffOutcome(
            months = alone.maxOfOrNull { it.first.months } ?: 0,
            interestCents = alone.sumOf { it.first.interestCents },
            complete = alone.all { it.first.complete },
        )
        val (with, order) = simulate(debts, extraCents, method, shared = true)
        return PayoffStrategy(without, with, order.sortedBy { it.month ?: Int.MAX_VALUE })
    }

    private class Running(val debt: Debt) {
        var residual = debt.balanceCents
        var month: Int? = null
    }

    private fun simulate(
        debts: List<Debt>,
        extraCents: Long,
        method: PayoffMethod,
        shared: Boolean,
    ): Pair<PayoffOutcome, List<PayoffStep>> {
        val running = debts.map(::Running)
        val budget = debts.sumOf { it.minimumCents } + extraCents
        var month = 0
        var interest = 0L
        while (running.any { it.residual > 0L } && month < MaxMonths) {
            month++
            running.filter { it.residual > 0L }.forEach {
                val accrued = Wallet.monthlyInterest(it.residual, it.debt.rateBps)
                it.residual += accrued
                interest += accrued
            }
            var available = budget
            running.filter { it.residual > 0L }.forEach {
                val limit = if (shared) minOf(available, it.debt.minimumCents) else it.debt.minimumCents
                val paid = minOf(limit, it.residual)
                it.residual -= paid
                available -= paid
            }
            if (shared) {
                ordered(running.filter { it.residual > 0L }, method).forEach {
                    val paid = minOf(available, it.residual).coerceAtLeast(0L)
                    it.residual -= paid
                    available -= paid
                }
            }
            running.filter { it.residual == 0L && it.month == null }.forEach { it.month = month }
        }
        val complete = running.all { it.residual == 0L }
        return PayoffOutcome(month, interest, complete) to running.map { PayoffStep(it.debt, it.month) }
    }

    private fun ordered(active: List<Running>, method: PayoffMethod): List<Running> = when (method) {
        PayoffMethod.AVALANCHE ->
            active.sortedWith(compareByDescending<Running> { it.debt.rateBps }.thenBy { it.residual })
        PayoffMethod.SNOWBALL ->
            active.sortedWith(compareBy<Running> { it.residual }.thenByDescending { it.debt.rateBps })
    }
}
