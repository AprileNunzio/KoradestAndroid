package com.nunziotech.koradest.module.family

import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.Outcome
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class MemoryStore : FamilyStore {
    val state = MutableStateFlow<FamilyLedger?>(null)
    override fun observe(): Flow<FamilyLedger?> = state
    override suspend fun write(ledger: FamilyLedger): Outcome<Unit> {
        state.value = ledger
        return Outcome.Success(Unit)
    }
    override suspend fun erase(): Outcome<Unit> {
        state.value = null
        return Outcome.Success(Unit)
    }
}

private class FixedSalary(reference: SalaryReference?) : SalarySource {
    private val state = MutableStateFlow(reference)
    override fun observeLatest(): Flow<SalaryReference?> = state
}

class FamilyTest {
    private val march = YearMonth.of(2027, 3)
    private val today = LocalDate.of(2027, 3, 10)
    private val clock = Clock.fixed(today.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC)
    private val account = FamilyAccount("a1", "Conto", AccountType.CHECKING, 100_000)

    private fun tx(id: String, date: LocalDate, category: FamilyCategory, cents: Long, member: String? = null) =
        FamilyTransaction(id, date, "a1", member, category, cents, id)

    private fun ledger(vararg t: FamilyTransaction, budgets: List<CategoryBudget> = emptyList(), rules: List<RecurringRule> = emptyList()) =
        FamilyLedger(
            members = listOf(FamilyMember("m1", "Mario", MemberRole.HOLDER)),
            accounts = listOf(account),
            transactions = t.toList(),
            budgets = budgets,
            rules = rules,
        )

    @Test
    fun summaryBalancesAndBreakdown() {
        val l = ledger(
            tx("s", LocalDate.of(2027, 3, 1), FamilyCategory.SALARY, 200_000),
            tx("g", LocalDate.of(2027, 3, 2), FamilyCategory.GROCERIES, 30_000, "m1"),
            tx("r", LocalDate.of(2027, 3, 3), FamilyCategory.RENT_MORTGAGE, 70_000),
            tx("old", LocalDate.of(2027, 2, 3), FamilyCategory.GROCERIES, 99_999),
        )
        val s = FamilyEngine.summarize(l, march)
        assertEquals(200_000, s.incomeCents)
        assertEquals(100_000, s.expenseCents)
        assertEquals(100_000, s.balanceCents)
        assertEquals(5_000, s.savingsRateBasisPoints)
        assertEquals(FamilyCategory.RENT_MORTGAGE, s.expenseByCategory.keys.first())
        assertEquals(30_000L, s.expenseByMember["m1"])
        assertEquals(100_000 + 200_000 - 100_000 + 99_999 * -1 + 0, FamilyEngine.netWorthCents(l).toInt())
    }

    @Test
    fun budgetUsageStatuses() {
        val l = ledger(
            tx("a", LocalDate.of(2027, 3, 2), FamilyCategory.GROCERIES, 85_000),
            tx("b", LocalDate.of(2027, 3, 2), FamilyCategory.LEISURE, 12_000),
            tx("c", LocalDate.of(2027, 3, 2), FamilyCategory.TRANSPORT, 5_000),
            budgets = listOf(
                CategoryBudget(FamilyCategory.GROCERIES, 100_000),
                CategoryBudget(FamilyCategory.LEISURE, 10_000),
                CategoryBudget(FamilyCategory.TRANSPORT, 50_000),
            ),
        )
        val usage = FamilyEngine.budgetUsage(l, march).associateBy { it.category }
        assertEquals(BudgetStatus.WARNING, usage.getValue(FamilyCategory.GROCERIES).status)
        assertEquals(BudgetStatus.EXCEEDED, usage.getValue(FamilyCategory.LEISURE).status)
        assertEquals(BudgetStatus.ON_TRACK, usage.getValue(FamilyCategory.TRANSPORT).status)
        assertEquals(FamilyCategory.LEISURE, FamilyEngine.budgetUsage(l, march).first().category)
    }

    @Test
    fun recurringMaterializationIsIdempotent() = runTest {
        val rule = RecurringRule("r1", "Affitto", FamilyCategory.RENT_MORTGAGE, 50_000, 31, "a1", null, YearMonth.of(2027, 1), YearMonth.of(2027, 6))
        val store = MemoryStore()
        val api = DefaultFamilyApi(store, FixedSalary(null), clock)
        api.upsertAccount(account)
        assertTrue(api.upsertRule(rule) is Outcome.Success)
        assertEquals(Outcome.Success(1), api.applyRecurring(YearMonth.of(2027, 2)))
        assertEquals(Outcome.Success(0), api.applyRecurring(YearMonth.of(2027, 2)))
        assertEquals(Outcome.Success(0), api.applyRecurring(YearMonth.of(2027, 7)))
        assertEquals(LocalDate.of(2027, 2, 28), api.observeLedger().first().transactions.single().date)
    }

    @Test
    fun forecastProjectsVariableSpendingAndSalary() {
        val l = ledger(tx("g", LocalDate.of(2027, 3, 5), FamilyCategory.GROCERIES, 10_000))
        val salary = SalaryReference(march, 180_000, "p1")
        val f = FamilyEngine.forecastMonth(l, march, today, salary)
        assertEquals(180_000, f.projectedIncomeCents)
        assertEquals(10_000 + 10_000 * 21 / 10, f.projectedExpenseCents)
        val booked = l.copy(transactions = l.transactions + tx("s", LocalDate.of(2027, 3, 1), FamilyCategory.SALARY, 150_000))
        assertEquals(150_000, FamilyEngine.forecastMonth(booked, march, today, salary).projectedIncomeCents)
    }

    @Test
    fun cashflowAccumulatesRulesAndSalary() {
        val rule = RecurringRule("r1", "Affitto", FamilyCategory.RENT_MORTGAGE, 50_000, 5, "a1", null, march)
        val l = ledger(rules = listOf(rule))
        val points = FamilyEngine.cashflow(l, march, 3, SalaryReference(march, 150_000, "p1"))
        assertEquals(listOf(100_000L, 100_000L, 100_000L), points.map { it.netCents })
        assertEquals(400_000, points.last().closingBalanceCents)
    }

    @Test
    fun goalProgressEstimates() {
        val goal = SavingsGoal("g", "Vacanza", 100_000, 40_000, LocalDate.of(2027, 9, 10))
        val p = FamilyEngine.goalProgress(goal, 20_000, today)
        assertEquals(4_000, p.progressBasisPoints)
        assertEquals(3, p.monthsToCompletion)
        assertEquals(10_000L, p.requiredMonthlyCents)
        assertEquals(true, p.onTrack)
        assertNull(FamilyEngine.goalProgress(goal, 0, today).monthsToCompletion)
        assertEquals(false, FamilyEngine.goalProgress(goal, 0, today).onTrack)
        assertEquals(true, FamilyEngine.goalProgress(goal.copy(savedCents = 100_000), 0, today).onTrack)
    }

    @Test
    fun normalCdfIsAccurate() {
        assertEquals(0.5, Statistics.normalCdf(0.0), 1e-6)
        assertEquals(0.8413, Statistics.normalCdf(1.0), 1e-3)
        assertEquals(0.0228, Statistics.normalCdf(-2.0), 1e-3)
        assertEquals(1.0, Statistics.probabilityAtMost(5.0, 3.0, 0.0), 0.0)
    }

    @Test
    fun solvencyNeedsEnoughHistory() {
        val months = (1L..6L).map { march.minusMonths(it) }
        val l = ledger(*months.mapIndexed { i, m -> tx("e$i", m.atDay(5), FamilyCategory.GROCERIES, 100_000L + i * 10_000L) }.toTypedArray())
        val estimate = FamilyEngine.solvency(l, months, 130_000)
        assertEquals(6, estimate.monthsObserved)
        assertNotNull(estimate.probabilityWithinIncome)
        assertTrue(estimate.probabilityWithinIncome!! in 0.0..1.0)
        assertNull(FamilyEngine.solvency(ledger(), months, 130_000).probabilityWithinIncome)
    }

    @Test
    fun apiValidationAndSalaryImport() = runTest {
        val store = MemoryStore()
        val salary = FixedSalary(SalaryReference(march, 190_000, "p9"))
        val api = DefaultFamilyApi(store, salary, clock)
        assertEquals(
            Outcome.Failure(AppError.Validation("transaction.account")),
            api.addTransaction(tx("x", today, FamilyCategory.GROCERIES, 100)),
        )
        api.upsertAccount(account)
        assertEquals(Outcome.Failure(AppError.Validation("budget.category")), api.setBudget(CategoryBudget(FamilyCategory.SALARY, 100)))
        assertEquals(Outcome.Success(true), api.importSalary("a1", null))
        assertEquals(Outcome.Success(false), api.importSalary("a1", null))
        val l = api.observeLedger().first()
        assertEquals(1, l.transactions.size)
        assertEquals("p9", l.transactions.single().sourcePayslipId)
        assertEquals(Outcome.Failure(AppError.Validation("account.inUse")), api.removeAccount("a1"))
        val dashboard = api.observeDashboard(march).first()
        assertEquals(190_000, dashboard.summary.incomeCents)
        assertEquals(290_000, dashboard.netWorthCents)
    }

    @Test
    fun ledgerIsNotPrintable() {
        assertEquals("FamilyLedger(redacted)", ledger().toString())
    }
}
