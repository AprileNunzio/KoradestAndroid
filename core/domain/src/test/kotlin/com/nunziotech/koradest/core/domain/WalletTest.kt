package com.nunziotech.koradest.core.domain

import com.nunziotech.koradest.core.domain.calc.Debts
import com.nunziotech.koradest.core.domain.calc.FamilyBudget
import com.nunziotech.koradest.core.domain.calc.LedgerEntry
import com.nunziotech.koradest.core.domain.calc.LedgerOrigin
import com.nunziotech.koradest.core.domain.calc.PayoffMethod
import com.nunziotech.koradest.core.domain.calc.Wallet
import com.nunziotech.koradest.core.domain.usecase.SettleDueUseCase
import com.nunziotech.koradest.core.domain.usecase.SettlePlannedItemUseCase
import com.nunziotech.koradest.core.model.Account
import com.nunziotech.koradest.core.model.AccountKind
import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.Card
import com.nunziotech.koradest.core.model.CardKind
import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.Lease
import com.nunziotech.koradest.core.model.PaymentPart
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.Loan
import com.nunziotech.koradest.core.model.LoanKind
import com.nunziotech.koradest.core.model.Transfer
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WalletTest {

    private val start = LocalDate.of(2027, 1, 1)
    private val today = LocalDate.of(2027, 3, 10)
    private val bank = Account("bank", "Conto", AccountKind.CHECKING, 100_000, start)
    private val cash = Account("cash", "Contanti", AccountKind.CASH, 0, start)
    private val debit = Card("debit", "Bancomat", CardKind.DEBIT, "bank", start)
    private val credit = Card("credit", "Carta", CardKind.CREDIT, "bank", start, limitCents = 100_000)

    private fun entry(id: String, cents: Long, day: LocalDate) = LedgerEntry(
        Fixtures.entry(id, cents, BudgetCategory.GROCERIES).copy(date = day), LedgerOrigin.MANUAL, day.isAfter(today),
    )

    @Test
    fun balancesFollowSourcesTransfersAndDebitCards() {
        val plan = FamilyPlan(
            accounts = listOf(bank, cash),
            cards = listOf(debit, credit),
            transfers = listOf(Transfer("t", start.plusDays(3), "bank", "cash", 20_000)),
            sources = mapOf("a" to "debit", "b" to "cash", "c" to "credit"),
        )
        val ledger = listOf(
            entry("a", 10_000, start.plusDays(5)),
            entry("b", 5_000, start.plusDays(6)),
            entry("c", 30_000, LocalDate.of(2027, 2, 15)),
            entry("d", 1_000, start.plusDays(7)),
        )
        val picture = Wallet.picture(plan, ledger, today)
        assertEquals(listOf(69_000L, 15_000L), picture.accounts.map { it.balanceCents })
        assertEquals(30_000L, picture.cardDebtCents)
        assertEquals(70_000L, picture.cards.single().availableCents)
        assertEquals(1, picture.unassigned)
        val statement = picture.cards.single().statement!!
        assertEquals(LocalDate.of(2027, 2, 28), statement.closing)
        assertEquals(LocalDate.of(2027, 3, 15), statement.chargeOn)
        assertEquals(30_000L, statement.chargeCents)
    }

    @Test
    fun unassignedIncomeCountsOnTheDefaultAccountAndDeletingItRestoresTheBalance() {
        val plan = FamilyPlan(accounts = listOf(bank.copy(openingCents = 0), cash))
        val salary = LedgerEntry(
            Fixtures.entry("s", 236_649, BudgetCategory.SALARY).copy(date = LocalDate.of(2027, 3, 5)), LedgerOrigin.MANUAL, false,
        )
        val withSalary = Wallet.picture(plan, listOf(salary), today)
        assertEquals(236_649L, withSalary.budgetLiquidCents)
        assertEquals(236_649L, withSalary.accounts.first().balanceCents)
        assertEquals(0L, Wallet.picture(plan, emptyList(), today).budgetLiquidCents)
    }

    @Test
    fun loanScheduleEndsAtZeroAndDetectsInstallmentsThatNeverEnd() {
        val loan = Loan("l", "Prestito", LoanKind.PERSONAL, 120_000, 120_000, 0, 10_000, LocalDate.of(2027, 1, 31))
        val plan = Debts.schedule(loan)
        assertEquals(12, plan.installments.size)
        assertEquals(LocalDate.of(2027, 2, 28), plan.installments[1].date)
        assertEquals(LocalDate.of(2027, 3, 31), plan.installments[2].date)
        assertEquals(0L, plan.installments.last().residualCents)
        assertTrue(Debts.schedule(loan.copy(rateBps = 1_200, installmentCents = 1_000)).neverEnds)
    }

    @Test
    fun extraPaymentShortensThePayoff() {
        val debts = Debts.debts(
            listOf(
                Loan("a", "A", LoanKind.PERSONAL, 500_000, 500_000, 900, 20_000, today),
                Loan("b", "B", LoanKind.CAR, 100_000, 100_000, 400, 10_000, today),
            ),
            emptyList(),
            includeMortgage = false,
        )
        val strategy = Debts.strategy(debts, 10_000, PayoffMethod.AVALANCHE)
        assertTrue(strategy.savedMonths!! > 0)
        assertTrue(strategy.savedInterestCents!! > 0)
    }

    @Test
    fun payingDuesRecordsExpensesAndAdvancesDebts() = runTest {
        val budget = FakeBudgetRepository()
        val plans = FakeFamilyPlanRepository()
        plans.plan.value = FamilyPlan(
            accounts = listOf(bank),
            loans = listOf(Loan("l", "Mutuo", LoanKind.MORTGAGE, 100_000, 100_000, 1_200, 11_000, today)),
            leases = listOf(Lease("h", "Affitto", 50_000, 5_000, today, accountId = "bank")),
        )
        val settle = SettleDueUseCase(budget, plans, SettlePlannedItemUseCase(budget, plans))
        assertEquals(2, FamilyBudget.dueItems(plans.plan.value, today).size)
        settle("loan:l", today)
        settle("lease:h", today)
        val saved = budget.observeEntries().first()
        assertEquals(setOf(11_000L, 55_000L), saved.map { it.amountCents }.toSet())
        assertEquals(90_000L, plans.plan.value.loans.single().residualCents)
        assertEquals(LocalDate.of(2027, 4, 10), plans.plan.value.leases.single().nextDue)
        assertEquals(listOf("bank"), plans.plan.value.sources.values.toList())
        assertNull(FamilyBudget.dueItems(plans.plan.value, today).firstOrNull())
    }

    @Test
    fun leaseCanBePaidInPartsAcrossMethodsAndSkipped() = runTest {
        val budget = FakeBudgetRepository()
        val plans = FakeFamilyPlanRepository()
        plans.plan.value = FamilyPlan(
            accounts = listOf(bank, cash),
            leases = listOf(Lease("h", "Affitto", 40_000, 5_000, today, everyMonths = 2)),
        )
        val settle = SettleDueUseCase(budget, plans, SettlePlannedItemUseCase(budget, plans))
        assertEquals(Outcome.Failure(AppError.Validation("parts.total")), settle("lease:h", today, listOf(PaymentPart("cash", 60_000))))
        assertTrue(settle("lease:h", today, listOf(PaymentPart("cash", 25_000))) is Outcome.Success)
        val partial = plans.plan.value.leases.single()
        assertEquals(today, partial.nextDue)
        assertEquals(20_000L, partial.remainingCents)
        assertEquals(20_000L, FamilyBudget.dueItems(plans.plan.value, today).single().amountCents)
        assertTrue(settle("lease:h", today, listOf(PaymentPart("bank", 20_000))) is Outcome.Success)
        val done = plans.plan.value.leases.single()
        assertEquals(LocalDate.of(2027, 5, 10), done.nextDue)
        assertEquals(0L, done.partialPaidCents)
        assertEquals(listOf(25_000L, 20_000L), budget.observeEntries().first().map { it.amountCents })
        assertEquals(setOf("cash", "bank"), plans.plan.value.sources.values.toSet())
        assertTrue(settle.skip("lease:h") is Outcome.Success)
        assertEquals(LocalDate.of(2027, 7, 10), plans.plan.value.leases.single().nextDue)
    }
}
