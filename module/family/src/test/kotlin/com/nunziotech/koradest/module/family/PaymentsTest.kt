package com.nunziotech.koradest.module.family

import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentsTest {
    private val cash = FamilyAccount("c", "Contanti", AccountType.CASH, 100_000)
    private val bank = FamilyAccount("b", "Conto", AccountType.CHECKING, 500_000)
    private val ledgerBase = FamilyLedger(accounts = listOf(cash, bank))
    private val rent = FamilyTransaction(
        id = "rent",
        date = LocalDate.of(2027, 3, 1),
        accountId = null,
        memberId = null,
        category = FamilyCategory.RENT_MORTGAGE,
        amountCents = 45_000,
        description = "Affitto",
        status = PaymentStatus.TO_PAY,
    )

    @Test
    fun splitPaymentMovesBalancesAndStatus() {
        val first = PaymentLogic.withSplit(rent, PaymentSplit("s1", PaymentMethod.CASH, 25_000, "c", LocalDate.of(2027, 3, 1)))
        assertEquals(PaymentStatus.PARTIAL, first.status)
        assertEquals(20_000L, PaymentLogic.remainingCents(first))
        val full = PaymentLogic.withSplit(first, PaymentSplit("s2", PaymentMethod.CARD, 20_000, "b", LocalDate.of(2027, 3, 4)))
        assertEquals(PaymentStatus.PAID, full.status)
        val ledger = ledgerBase.copy(transactions = listOf(full))
        val balances = FamilyEngine.accountBalances(ledger)
        assertEquals(75_000L, balances["c"])
        assertEquals(480_000L, balances["b"])
        assertNull(FamilyValidator.transaction(full, ledger))
    }

    @Test
    fun paymentsCountInTheMonthTheyAreMade() {
        val paid = PaymentLogic.withSplit(rent, PaymentSplit("s1", PaymentMethod.CARD, 45_000, "b", LocalDate.of(2027, 4, 2)))
        val ledger = ledgerBase.copy(transactions = listOf(paid))
        assertEquals(0L, FamilyEngine.summarize(ledger, YearMonth.of(2027, 3)).expenseCents)
        assertEquals(45_000L, FamilyEngine.summarize(ledger, YearMonth.of(2027, 4)).expenseCents)
        assertEquals(mapOf(PaymentMethod.CARD to 45_000L), FamilyEngine.summarize(ledger, YearMonth.of(2027, 4)).expenseByMethod)
    }

    @Test
    fun unpaidEntryIsDueNotSpent() {
        val ledger = ledgerBase.copy(transactions = listOf(rent))
        val summary = FamilyEngine.summarize(ledger, YearMonth.of(2027, 3), LocalDate.of(2027, 3, 10))
        assertEquals(0L, summary.expenseCents)
        assertEquals(45_000L, summary.dueExpenseCents)
        assertEquals(1, summary.overdueCount)
        assertEquals(600_000L, FamilyEngine.netWorthCents(ledger))
    }

    @Test
    fun overpayingAndPaidWithoutAccountAreRejected() {
        val over = rent.copy(splits = listOf(PaymentSplit("s", PaymentMethod.CASH, 50_000, "c")))
        assertTrue(FamilyValidator.transaction(over, ledgerBase.copy(transactions = listOf(rent))) != null)
        assertTrue(FamilyValidator.transaction(rent.copy(status = PaymentStatus.PAID), ledgerBase) != null)
    }

    @Test
    fun markingPaidSettlesTheRemainderOnTheAccount() {
        val withAccount = rent.copy(accountId = "b")
        val paid = PaymentLogic.withStatus(withAccount, PaymentStatus.PAID, ledgerBase, LocalDate.of(2027, 3, 2), "x")
        assertEquals(PaymentStatus.PAID, paid.status)
        assertEquals(45_000L, PaymentLogic.paidCents(paid))
        assertEquals(PaymentMethod.BANK_TRANSFER, paid.splits.single().method)
        val reopened = PaymentLogic.withStatus(paid, PaymentStatus.TO_PAY, ledgerBase, LocalDate.of(2027, 3, 2), "y")
        assertTrue(reopened.splits.isEmpty())
    }

    @Test
    fun recurrenceRespectsIntervalAndPause() {
        val rule = RecurringRule("r", "Assicurazione", FamilyCategory.INSURANCE, 30_000, 15, null, null, YearMonth.of(2027, 1), everyMonths = 3)
        assertTrue(rule.appliesTo(YearMonth.of(2027, 4)))
        assertTrue(!rule.appliesTo(YearMonth.of(2027, 3)))
        assertTrue(!rule.copy(active = false).appliesTo(YearMonth.of(2027, 4)))
        val ledger = ledgerBase.copy(rules = listOf(rule))
        val created = FamilyEngine.materializeRecurring(ledger, YearMonth.of(2027, 4))
        assertEquals(PaymentStatus.TO_PAY, created.single().status)
        assertNull(created.single().accountId)
    }

    @Test
    fun adviceSuggestsMonthlyReserve() {
        val due = rent.copy(date = LocalDate.of(2027, 6, 1), reservedCents = 15_000)
        val advice = AdviceEngine.advise(ledgerBase.copy(transactions = listOf(due)), LocalDate.of(2027, 3, 1), 20_000)
        assertEquals(30_000L, advice.totalToReserveCents)
        assertEquals(10_000L, advice.monthlyToReserveCents)
        assertEquals(AdviceLevel.COMFORTABLE, advice.level)
        assertEquals(AdviceLevel.SHORTFALL, AdviceEngine.advise(ledgerBase.copy(transactions = listOf(due)), LocalDate.of(2027, 3, 1), -1).level)
    }

    @Test
    fun transfersMoveBalancesWithoutAffectingSpending() {
        val transfer = AccountTransfer("t", LocalDate.of(2027, 3, 5), "b", "c", 20_000)
        val ledger = ledgerBase.copy(transfers = listOf(transfer))
        val balances = FamilyEngine.accountBalances(ledger)
        assertEquals(480_000L, balances["b"])
        assertEquals(120_000L, balances["c"])
        assertEquals(600_000L, FamilyEngine.netWorthCents(ledger))
        assertEquals(0L, FamilyEngine.summarize(ledger, YearMonth.of(2027, 3)).expenseCents)
        assertTrue(FamilyValidator.transfer(transfer.copy(toAccountId = "b"), ledger) != null)
        assertNull(FamilyValidator.transfer(transfer, ledger))
    }

    @Test
    fun budgetCountsCommittedAndGoalsGrowFromLinkedSavings() {
        val march = YearMonth.of(2027, 3)
        val goal = SavingsGoal("g", "Vacanza", 100_000, 10_000, null)
        val saving = FamilyTransaction(
            "sv", LocalDate.of(2027, 3, 3), "b", null, FamilyCategory.SAVINGS_TRANSFER, 20_000, "Versamento", goalId = "g",
        )
        val ledger = ledgerBase.copy(
            transactions = listOf(rent, saving),
            budgets = listOf(CategoryBudget(FamilyCategory.RENT_MORTGAGE, 50_000)),
            goals = listOf(goal),
        )
        val usage = FamilyEngine.budgetUsage(ledger, march).single()
        assertEquals(0L, usage.spentCents)
        assertEquals(45_000L, usage.committedCents)
        assertEquals(20_000L, FamilyEngine.goalContributions(ledger, "g"))
        assertNull(FamilyValidator.transaction(saving, ledger))
        assertTrue(FamilyValidator.transaction(saving.copy(goalId = "x"), ledger) != null)
    }
}
