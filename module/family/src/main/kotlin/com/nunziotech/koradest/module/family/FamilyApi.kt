package com.nunziotech.koradest.module.family

import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.Outcome
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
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
    val advice: SpendingAdvice,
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
    suspend fun addPayment(transactionId: String, split: PaymentSplit): Outcome<Unit>
    suspend fun removePayment(transactionId: String, splitId: String): Outcome<Unit>
    suspend fun setStatus(transactionId: String, status: PaymentStatus): Outcome<Unit>
    suspend fun setReserved(transactionId: String, cents: Long): Outcome<Unit>
    suspend fun upsertRule(rule: RecurringRule): Outcome<Unit>
    suspend fun addTransfer(transfer: AccountTransfer): Outcome<Unit>
    suspend fun removeTransfer(id: String): Outcome<Unit>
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
            val summary = FamilyEngine.summarize(ledger, month, today())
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
                goals = ledger.goals.map { goal ->
                    val linkedNow = FamilyEngine.goalContributions(ledger, goal.id, month)
                    val effective = goal.copy(savedCents = goal.savedCents + FamilyEngine.goalContributions(ledger, goal.id))
                    FamilyEngine.goalProgress(effective, if (linkedNow > 0L) linkedNow else saving, today())
                },
                solvency = FamilyEngine.solvency(ledger, history, reference?.netCents ?: forecast.projectedIncomeCents),
                salary = reference,
                advice = AdviceEngine.advise(ledger, today(), forecast.projectedBalanceCents),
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
            if (ledger.transactions.any { it.accountId == id || it.splits.any { s -> s.accountId == id } } ||
                ledger.rules.any { it.accountId == id } ||
                ledger.transfers.any { it.fromAccountId == id || it.toAccountId == id }
            ) {
                AppError.Validation("account.inUse")
            } else {
                null
            }
        }) { it.copy(accounts = it.accounts.filterNot { a -> a.id == id }) }

    override suspend fun addTransaction(transaction: FamilyTransaction): Outcome<Unit> =
        PaymentLogic.normalized(transaction).let { normalized ->
            mutate({ FamilyValidator.transaction(normalized, it) }) { it.copy(transactions = it.transactions.upsert(normalized) { t -> t.id }) }
        }

    override suspend fun removeTransaction(id: String): Outcome<Unit> =
        mutate({ null }) { it.copy(transactions = it.transactions.filterNot { t -> t.id == id }) }

    override suspend fun addTransfer(transfer: AccountTransfer): Outcome<Unit> =
        mutate({ FamilyValidator.transfer(transfer, it) }) { it.copy(transfers = it.transfers.upsert(transfer) { t -> t.id }) }

    override suspend fun removeTransfer(id: String): Outcome<Unit> =
        mutate({ null }) { it.copy(transfers = it.transfers.filterNot { t -> t.id == id }) }

    override suspend fun addPayment(transactionId: String, split: PaymentSplit): Outcome<Unit> =
        amend(transactionId) { _, target -> PaymentLogic.withSplit(target, split) }

    override suspend fun removePayment(transactionId: String, splitId: String): Outcome<Unit> =
        amend(transactionId) { _, target -> PaymentLogic.withoutSplit(target, splitId) }

    override suspend fun setStatus(transactionId: String, status: PaymentStatus): Outcome<Unit> =
        amend(transactionId) { ledger, target -> PaymentLogic.withStatus(target, status, ledger, today(), UUID.randomUUID().toString()) }

    override suspend fun setReserved(transactionId: String, cents: Long): Outcome<Unit> =
        amend(transactionId) { _, target -> target.copy(reservedCents = cents) }

    override suspend fun upsertRule(rule: RecurringRule): Outcome<Unit> =
        mutate({ FamilyValidator.rule(rule, it) }) { syncUnpaid(it.copy(rules = it.rules.upsert(rule) { r -> r.id }), rule, it.rules.firstOrNull { r -> r.id == rule.id }) }

    override suspend fun removeRule(id: String): Outcome<Unit> =
        mutate({ null }) { ledger ->
            val rule = ledger.rules.firstOrNull { it.id == id }
            val remaining = ledger.copy(rules = ledger.rules.filterNot { r -> r.id == id })
            if (rule == null) remaining else syncUnpaid(remaining, rule.copy(active = false))
        }

    override suspend fun applyRecurring(month: YearMonth): Outcome<Int> {
        var applied = 0
        val result = mutate({ null }) { ledger ->
            val created = FamilyEngine.materializeRecurring(ledger, month, today())
            applied = created.size
            settleDue(ledger.copy(transactions = ledger.transactions + created))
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
            FamilyValidator.transaction(salaryTransaction(reference, accountId, memberId, today()), ledger)
        }) { ledger ->
            if (ledger.transactions.any { it.sourcePayslipId == reference.payslipId }) {
                ledger
            } else {
                inserted = true
                settleDue(ledger.copy(transactions = ledger.transactions + salaryTransaction(reference, accountId, memberId, today())))
            }
        }
        return when (result) {
            is Outcome.Success -> Outcome.Success(inserted)
            is Outcome.Failure -> result
        }
    }

    override suspend fun erase(): Outcome<Unit> = writeLock.withLock { store.erase() }

    private fun salaryTransaction(reference: SalaryReference, accountId: String, memberId: String?, now: LocalDate): FamilyTransaction {
        val date = reference.payableOn ?: reference.month.atEndOfMonth()
        return FamilyTransaction(
            id = "salary:${reference.payslipId}",
            date = date,
            accountId = accountId,
            memberId = memberId,
            category = FamilyCategory.SALARY,
            amountCents = reference.netCents,
            description = "NoiPA ${reference.month}",
            sourcePayslipId = reference.payslipId,
            status = if (reference.payableOn != null && date.isAfter(now)) PaymentStatus.TO_PAY else PaymentStatus.PAID,
        )
    }

    private suspend fun amend(
        id: String,
        change: (FamilyLedger, FamilyTransaction) -> FamilyTransaction,
    ): Outcome<Unit> = writeLock.withLock {
        val current = store.observe().firstOrNull() ?: FamilyLedger()
        val target = current.transactions.firstOrNull { it.id == id }
            ?: return@withLock Outcome.Failure(AppError.Validation("transaction.missing"))
        val updated = PaymentLogic.normalized(change(current, target))
        val error = FamilyValidator.transaction(updated, current)
        if (error != null) {
            Outcome.Failure(error)
        } else {
            store.write(current.copy(transactions = current.transactions.map { if (it.id == id) updated else it }))
        }
    }

    private fun settleDue(ledger: FamilyLedger): FamilyLedger {
        val now = today()
        val autoRules = ledger.rules.filter { it.autoPay }.map { it.id }.toSet()
        val settled = ledger.transactions.map { transaction ->
            val account = ledger.accounts.firstOrNull { it.id == transaction.accountId }
            val eligible = account != null &&
                transaction.status == PaymentStatus.TO_PAY &&
                transaction.splits.isEmpty() &&
                !transaction.estimated &&
                !transaction.date.isAfter(now) &&
                (transaction.recurringRuleId in autoRules || transaction.sourcePayslipId != null)
            if (!eligible || account == null) {
                transaction
            } else {
                val method = if (transaction.sourcePayslipId != null) PaymentLogic.methodFor(account.type) else PaymentMethod.DIRECT_DEBIT
                PaymentLogic.normalized(
                    transaction.copy(
                        status = PaymentStatus.PAID,
                        splits = listOf(PaymentSplit("${transaction.id}:auto", method, transaction.amountCents, account.id, transaction.date)),
                    ),
                )
            }
        }
        return ledger.copy(transactions = settled)
    }

    private fun syncUnpaid(ledger: FamilyLedger, rule: RecurringRule, previous: RecurringRule? = null): FamilyLedger {
        val first = YearMonth.from(today())
        val synced = ledger.transactions.mapNotNull { transaction ->
            val month = YearMonth.from(transaction.date)
            val unpaid = transaction.recurringRuleId == rule.id &&
                transaction.status == PaymentStatus.TO_PAY &&
                transaction.splits.isEmpty() &&
                !month.isBefore(first)
            when {
                !unpaid -> transaction
                !rule.appliesTo(month) -> null
                else -> transaction.copy(
                    date = rule.dateIn(month),
                    accountId = rule.accountId,
                    memberId = rule.memberId,
                    category = rule.category,
                    amountCents = if (transaction.estimated || transaction.amountCents == previous?.amountCents) rule.amountCents else transaction.amountCents,
                    description = rule.description,
                    notes = rule.notes,
                    estimated = if (transaction.estimated || transaction.amountCents == previous?.amountCents) rule.estimated else transaction.estimated,
                )
            }
        }
        return ledger.copy(transactions = synced)
    }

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
