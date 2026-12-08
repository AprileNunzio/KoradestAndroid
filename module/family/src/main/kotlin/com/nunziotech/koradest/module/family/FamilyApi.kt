package com.nunziotech.koradest.module.family

import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.Outcome
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface FamilyStore {
    fun observe(): Flow<FamilyLedger?>
    suspend fun write(ledger: FamilyLedger): Outcome<Unit>
    suspend fun erase(): Outcome<Unit>
}

interface SalarySource {
    fun observeLatest(): Flow<SalaryReference?>
}

data class FamilyDashboard(
    val month: YearMonth,
    val summary: MonthSummary,
    val usage: List<BudgetUsage>,
    val forecast: MonthForecast,
    val netWorthCents: Long,
    val balances: Map<String, Long>,
    val goals: List<GoalProgress>,
    val solvency: SolvencyEstimate,
    val salary: SalaryReference?,
)

interface FamilyApi {
    fun observeLedger(): Flow<FamilyLedger>
    fun observeDashboard(month: YearMonth): Flow<FamilyDashboard>
    fun observeCashflow(months: Int): Flow<List<CashflowPoint>>
    suspend fun upsertMember(member: FamilyMember): Outcome<Unit>
    suspend fun removeMember(id: String): Outcome<Unit>
    suspend fun upsertAccount(account: FamilyAccount): Outcome<Unit>
    suspend fun removeAccount(id: String): Outcome<Unit>
    suspend fun addTransaction(transaction: FamilyTransaction): Outcome<Unit>
    suspend fun removeTransaction(id: String): Outcome<Unit>
    suspend fun upsertRule(rule: RecurringRule): Outcome<Unit>
    suspend fun removeRule(id: String): Outcome<Unit>
    suspend fun applyRecurring(month: YearMonth): Outcome<Int>
    suspend fun setBudget(budget: CategoryBudget): Outcome<Unit>
    suspend fun removeBudget(category: FamilyCategory): Outcome<Unit>
    suspend fun upsertGoal(goal: SavingsGoal): Outcome<Unit>
    suspend fun removeGoal(id: String): Outcome<Unit>
    suspend fun importSalary(accountId: String, memberId: String?): Outcome<Boolean>
    suspend fun erase(): Outcome<Unit>
}

class DefaultFamilyApi(
    private val store: FamilyStore,
    private val salary: SalarySource,
    private val clock: Clock = Clock.systemDefaultZone(),
) : FamilyApi {
    private val writeLock = Mutex()

    private fun today(): LocalDate = LocalDate.now(clock)

    override fun observeLedger(): Flow<FamilyLedger> = store.observe().map { it ?: FamilyLedger() }

    override fun observeDashboard(month: YearMonth): Flow<FamilyDashboard> =
        combine(observeLedger(), salary.observeLatest()) { ledger, reference ->
            val summary = FamilyEngine.summarize(ledger, month)
            val forecast = FamilyEngine.forecastMonth(ledger, month, today(), reference)
            val history = (1L..6L).map { month.minusMonths(it) }
            val saving = (summary.balanceCents).coerceAtLeast(0L)
            FamilyDashboard(
                month = month,
                summary = summary,
                usage = FamilyEngine.budgetUsage(ledger, month),
                forecast = forecast,
                netWorthCents = FamilyEngine.netWorthCents(ledger),
                balances = FamilyEngine.accountBalances(ledger),
                goals = ledger.goals.map { FamilyEngine.goalProgress(it, saving, today()) },
                solvency = FamilyEngine.solvency(ledger, history, reference?.netCents ?: forecast.projectedIncomeCents),
                salary = reference,
            )
        }

    override fun observeCashflow(months: Int): Flow<List<CashflowPoint>> =
        combine(observeLedger(), salary.observeLatest()) { ledger, reference ->
            FamilyEngine.cashflow(ledger, YearMonth.from(today()), months.coerceIn(1, 60), reference)
        }

    override suspend fun upsertMember(member: FamilyMember): Outcome<Unit> =
        mutate({ FamilyValidator.member(member) }) { it.copy(members = it.members.upsert(member) { m -> m.id }) }

    override suspend fun removeMember(id: String): Outcome<Unit> =
        mutate({ null }) { ledger ->
            ledger.copy(
                members = ledger.members.filterNot { it.id == id },
                transactions = ledger.transactions.map { if (it.memberId == id) it.copy(memberId = null) else it },
                rules = ledger.rules.map { if (it.memberId == id) it.copy(memberId = null) else it },
            )
        }

    override suspend fun upsertAccount(account: FamilyAccount): Outcome<Unit> =
        mutate({ FamilyValidator.account(account) }) { it.copy(accounts = it.accounts.upsert(account) { a -> a.id }) }

    override suspend fun removeAccount(id: String): Outcome<Unit> =
        mutate({ ledger ->
            if (ledger.transactions.any { it.accountId == id } || ledger.rules.any { it.accountId == id }) {
                AppError.Validation("account.inUse")
            } else {
                null
            }
        }) { it.copy(accounts = it.accounts.filterNot { a -> a.id == id }) }

    override suspend fun addTransaction(transaction: FamilyTransaction): Outcome<Unit> =
        mutate({ FamilyValidator.transaction(transaction, it) }) { it.copy(transactions = it.transactions.upsert(transaction) { t -> t.id }) }

    override suspend fun removeTransaction(id: String): Outcome<Unit> =
        mutate({ null }) { it.copy(transactions = it.transactions.filterNot { t -> t.id == id }) }

    override suspend fun upsertRule(rule: RecurringRule): Outcome<Unit> =
        mutate({ FamilyValidator.rule(rule, it) }) { it.copy(rules = it.rules.upsert(rule) { r -> r.id }) }

    override suspend fun removeRule(id: String): Outcome<Unit> =
        mutate({ null }) { it.copy(rules = it.rules.filterNot { r -> r.id == id }) }

    override suspend fun applyRecurring(month: YearMonth): Outcome<Int> {
        var applied = 0
        val result = mutate({ null }) { ledger ->
            val created = FamilyEngine.materializeRecurring(ledger, month)
            applied = created.size
            ledger.copy(transactions = ledger.transactions + created)
        }
        return when (result) {
            is Outcome.Success -> Outcome.Success(applied)
            is Outcome.Failure -> result
        }
    }

    override suspend fun setBudget(budget: CategoryBudget): Outcome<Unit> =
        mutate({ FamilyValidator.budget(budget) }) { it.copy(budgets = it.budgets.upsert(budget) { b -> b.category.name }) }

    override suspend fun removeBudget(category: FamilyCategory): Outcome<Unit> =
        mutate({ null }) { it.copy(budgets = it.budgets.filterNot { b -> b.category == category }) }

    override suspend fun upsertGoal(goal: SavingsGoal): Outcome<Unit> =
        mutate({ FamilyValidator.goal(goal) }) { it.copy(goals = it.goals.upsert(goal) { g -> g.id }) }

    override suspend fun removeGoal(id: String): Outcome<Unit> =
        mutate({ null }) { it.copy(goals = it.goals.filterNot { g -> g.id == id }) }

    override suspend fun importSalary(accountId: String, memberId: String?): Outcome<Boolean> {
        val reference = salary.observeLatest().firstOrNull() ?: return Outcome.Success(false)
        var inserted = false
        val result = mutate({ ledger ->
            FamilyValidator.transaction(salaryTransaction(reference, accountId, memberId), ledger)
        }) { ledger ->
            if (ledger.transactions.any { it.sourcePayslipId == reference.payslipId }) {
                ledger
            } else {
                inserted = true
                ledger.copy(transactions = ledger.transactions + salaryTransaction(reference, accountId, memberId))
            }
        }
        return when (result) {
            is Outcome.Success -> Outcome.Success(inserted)
            is Outcome.Failure -> result
        }
    }

    override suspend fun erase(): Outcome<Unit> = writeLock.withLock { store.erase() }

    private fun salaryTransaction(reference: SalaryReference, accountId: String, memberId: String?) = FamilyTransaction(
        id = "salary:${reference.payslipId}",
        date = reference.month.atEndOfMonth(),
        accountId = accountId,
        memberId = memberId,
        category = FamilyCategory.SALARY,
        amountCents = reference.netCents,
        description = "NoiPA ${reference.month}",
        sourcePayslipId = reference.payslipId,
    )

    private suspend fun mutate(
        validate: (FamilyLedger) -> AppError.Validation?,
        transform: (FamilyLedger) -> FamilyLedger,
    ): Outcome<Unit> = writeLock.withLock {
        val current = store.observe().firstOrNull() ?: FamilyLedger()
        val error = validate(current)
        if (error != null) Outcome.Failure(error) else store.write(transform(current))
    }

    private fun <T> List<T>.upsert(item: T, key: (T) -> String): List<T> {
        val k = key(item)
        return if (any { key(it) == k }) map { if (key(it) == k) item else it } else this + item
    }
}
