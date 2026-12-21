package com.nunziotech.koradest.core.domain.usecase

import com.nunziotech.koradest.core.domain.calc.Debts
import com.nunziotech.koradest.core.domain.calc.LedgerEntry
import com.nunziotech.koradest.core.domain.calc.LedgerOrigin
import com.nunziotech.koradest.core.domain.calc.Wallet
import com.nunziotech.koradest.core.domain.repository.BudgetRepository
import com.nunziotech.koradest.core.domain.repository.FamilyPlanRepository
import com.nunziotech.koradest.core.model.Account
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.BudgetEntry
import com.nunziotech.koradest.core.model.Card
import com.nunziotech.koradest.core.model.CardPayment
import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.Lease
import com.nunziotech.koradest.core.model.LeaseDepositStatus
import com.nunziotech.koradest.core.model.LeaseRole
import com.nunziotech.koradest.core.model.PaymentPart
import com.nunziotech.koradest.core.model.Loan
import com.nunziotech.koradest.core.model.LoanKind
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.Transfer
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.first

sealed interface WalletItem {
    val id: String

    data class OfAccount(val account: Account) : WalletItem {
        override val id: String get() = account.id
    }

    data class OfCard(val card: Card) : WalletItem {
        override val id: String get() = card.id
    }

    data class OfTransfer(val transfer: Transfer) : WalletItem {
        override val id: String get() = transfer.id
    }

    data class OfLoan(val loan: Loan) : WalletItem {
        override val id: String get() = loan.id
    }

    data class OfLease(val lease: Lease) : WalletItem {
        override val id: String get() = lease.id
    }
}

class SaveWalletItemUseCase @Inject constructor(private val plans: FamilyPlanRepository) {
    suspend operator fun invoke(item: WalletItem): Outcome<Unit> {
        val error = when (item) {
            is WalletItem.OfAccount -> Account.validate(item.account)
            is WalletItem.OfCard -> Card.validate(item.card)
            is WalletItem.OfTransfer -> Transfer.validate(item.transfer)
            is WalletItem.OfLoan -> Loan.validate(item.loan)
            is WalletItem.OfLease -> Lease.validate(item.lease)
        }
        if (error != null) return Outcome.Failure(error)
        return plans.update { plan -> plan.with(item) }
    }

    private fun FamilyPlan.with(item: WalletItem): FamilyPlan = when (item) {
        is WalletItem.OfAccount -> {
            val others = accounts.filterNot { it.id == item.id }.map {
                if (item.account.receivesNoipa) it.copy(receivesNoipa = false) else it
            }
            val replaced = if (accounts.any { it.id == item.id }) {
                accounts.map { current -> others.firstOrNull { it.id == current.id } ?: item.account }
            } else {
                others + item.account
            }
            copy(accounts = replaced)
        }
        is WalletItem.OfCard -> copy(cards = cards.filterNot { it.id == item.id } + item.card)
        is WalletItem.OfTransfer -> copy(transfers = transfers.filterNot { it.id == item.id } + item.transfer)
        is WalletItem.OfLoan -> copy(loans = loans.filterNot { it.id == item.id } + item.loan)
        is WalletItem.OfLease -> copy(leases = leases.filterNot { it.id == item.id } + item.lease)
    }
}

class DeleteWalletItemUseCase @Inject constructor(private val plans: FamilyPlanRepository) {
    suspend operator fun invoke(id: String): Outcome<Unit> {
        val current = plans.observe().first()
        val isAccount = current.accounts.any { it.id == id }
        if (isAccount && current.cards.any { it.accountId == id }) {
            return Outcome.Failure(AppError.Validation(AccountInUse))
        }
        return plans.update { plan ->
            plan.copy(
                accounts = plan.accounts.filterNot { it.id == id },
                cards = plan.cards.filterNot { it.id == id },
                cardPayments = plan.cardPayments.filterNot { it.cardId == id },
                transfers = plan.transfers.filterNot {
                    it.id == id || it.fromAccountId == id || it.toAccountId == id
                },
                loans = plan.loans.filterNot { it.id == id }
                    .map { if (it.accountId == id) it.copy(accountId = "") else it },
                leases = plan.leases.filterNot { it.id == id }
                    .map { if (it.accountId == id) it.copy(accountId = "") else it },
                items = plan.items.map { if (it.sourceId == id) it.copy(sourceId = "") else it },
                sources = plan.sources.filterValues { it != id },
            )
        }
    }

    companion object {
        const val AccountInUse = "account.inUse"
    }
}

class SetEntrySourceUseCase @Inject constructor(private val plans: FamilyPlanRepository) {
    suspend operator fun invoke(entryId: String, sourceId: String): Outcome<Unit> = plans.update { plan ->
        plan.copy(sources = if (sourceId.isBlank()) plan.sources - entryId else plan.sources + (entryId to sourceId))
    }
}

class SettleDueUseCase @Inject constructor(
    private val budget: BudgetRepository,
    private val plans: FamilyPlanRepository,
    private val settlePlanned: SettlePlannedItemUseCase,
) {
    suspend operator fun invoke(dueId: String, paidOn: LocalDate, parts: List<PaymentPart> = emptyList()): Outcome<Unit> {
        val plan = plans.observe().first()
        val id = dueId.substringAfter(':')
        return when (dueId.substringBefore(':', "")) {
            LoanPrefix -> plan.loans.firstOrNull { it.id == id }?.let { payLoan(it, paidOn) } ?: missing()
            LeasePrefix -> plan.leases.firstOrNull { it.id == id }?.let { payLease(it, paidOn, parts) } ?: missing()
            CardPrefix -> payCard(plan, id, paidOn)
            else -> settlePlanned(dueId, paidOn)
        }
    }

    private suspend fun payLoan(loan: Loan, paidOn: LocalDate): Outcome<Unit> {
        val next = Debts.schedule(loan).installments.firstOrNull() ?: return missing()
        if (!loan.withheldFromPay) {
            val category = if (loan.kind == LoanKind.MORTGAGE) {
                BudgetCategory.RENT_MORTGAGE
            } else {
                BudgetCategory.LOAN_INSTALLMENT
            }
            val saved = record("$LoanPrefix:${loan.id}:${next.date}", paidOn, loan.name, next.amountCents, category)
            if (saved is Outcome.Failure) return saved
        }
        return plans.update { plan ->
            plan.copy(
                loans = plan.loans.map {
                    if (it.id != loan.id) it else it.copy(
                        residualCents = next.residualCents,
                        paidCount = it.paidCount + 1,
                        nextDue = Debts.following(it.nextDue, it.dueDay),
                    )
                },
                sources = if (loan.withheldFromPay) {
                    plan.sources
                } else {
                    plan.linked("$LoanPrefix:${loan.id}:${next.date}", loan.accountId)
                },
            )
        }
    }

    private suspend fun payLease(lease: Lease, paidOn: LocalDate, parts: List<PaymentPart>): Outcome<Unit> {
        if (lease.endsOn != null && lease.nextDue.isAfter(lease.endsOn)) return missing()
        val remaining = lease.remainingCents
        val chosen = parts.ifEmpty { listOf(PaymentPart(lease.accountId, remaining)) }
        val total = chosen.sumOf { it.amountCents }
        if (chosen.any { it.amountCents <= 0L } || total > remaining) return Outcome.Failure(AppError.Validation("parts.total"))
        val base = "$LeasePrefix:${lease.id}:${lease.nextDue}"
        val simple = chosen.size == 1 && lease.partialPaidCents == 0L && total == remaining
        val keys = chosen.mapIndexed { index, _ -> if (simple) base else "$base:${lease.partialPaidCents}:$index" }
        val category = if (lease.role == LeaseRole.LANDLORD) {
            BudgetCategory.RENT_INCOME
        } else {
            BudgetCategory.RENT_MORTGAGE
        }
        chosen.forEachIndexed { index, part ->
            val saved = record(keys[index], paidOn, lease.name, part.amountCents, category)
            if (saved is Outcome.Failure) return saved
        }
        val complete = total == remaining
        return plans.update { plan ->
            plan.copy(
                leases = plan.leases.map {
                    when {
                        it.id != lease.id -> it
                        complete -> it.copy(
                            nextDue = Debts.following(it.nextDue, it.dueDay, it.everyMonths),
                            partialPaidCents = 0L,
                        )
                        else -> it.copy(partialPaidCents = it.partialPaidCents + total)
                    }
                },
                sources = chosen.foldIndexed(plan.sources) { index, acc, part ->
                    if (part.sourceId.isBlank()) acc else acc + (keys[index] to part.sourceId)
                },
            )
        }
    }

    /** Deleting a movement created by a scheduled due reopens that due, so the plan follows the movements. */
    suspend fun reopen(entryId: String): Outcome<Unit> {
        val parts = entryId.split(':')
        if (parts.size < ReopenMinParts) return Outcome.Success(Unit)
        val date = runCatching { LocalDate.parse(parts[2]) }.getOrNull() ?: return Outcome.Success(Unit)
        return when (parts[0]) {
            PlannedEntryPrefix -> plans.update { plan ->
                plan.copy(
                    items = plan.items.map { item ->
                        if (item.id == parts[1] && item.settled > 0 && item.occurrence(item.settled - 1) == date) {
                            item.copy(settled = item.settled - 1)
                        } else {
                            item
                        }
                    },
                )
            }
            LeasePrefix -> plans.update { plan ->
                plan.copy(
                    leases = plan.leases.map { lease ->
                        if (lease.id == parts[1] && date.isBefore(lease.nextDue)) {
                            lease.copy(nextDue = date, partialPaidCents = 0L)
                        } else if (lease.id == parts[1] && date == lease.nextDue) {
                            lease.copy(partialPaidCents = 0L)
                        } else {
                            lease
                        }
                    },
                )
            }
            else -> Outcome.Success(Unit)
        }
    }
    suspend fun skip(dueId: String): Outcome<Unit> {
        val plan = plans.observe().first()
        val prefix = dueId.substringBefore(':', "")
        if (prefix != LeasePrefix) {
            if (prefix == LoanPrefix || prefix == CardPrefix) return missing()
            val item = plan.items.firstOrNull { it.id == dueId } ?: return missing()
            if (item.nextDue == null) return missing()
            return plans.update { current ->
                current.copy(items = current.items.map { if (it.id == item.id) it.copy(settled = it.settled + 1) else it })
            }
        }
        val lease = plan.leases.firstOrNull { it.id == dueId.substringAfter(':') } ?: return missing()
        return plans.update { current ->
            current.copy(
                leases = current.leases.map {
                    if (it.id != lease.id) it else it.copy(
                        nextDue = Debts.following(it.nextDue, it.dueDay, it.everyMonths),
                        partialPaidCents = 0L,
                        skippedDueDates = (it.skippedDueDates + it.nextDue).distinct().sorted(),
                    )
                },
            )
        }
    }

    suspend fun postponeLease(leaseId: String, newDate: LocalDate): Outcome<Unit> {
        val plan = plans.observe().first()
        val lease = plan.leases.firstOrNull { it.id == leaseId } ?: return missing()
        if (lease.endsOn != null && newDate.isAfter(lease.endsOn)) {
            return Outcome.Failure(AppError.Validation("endsOn"))
        }
        return plans.update { current ->
            current.copy(
                leases = current.leases.map { if (it.id != leaseId) it else it.copy(nextDue = newDate) },
            )
        }
    }

    suspend fun applyLeaseIstat(leaseId: String, newRentCents: Long): Outcome<Unit> {
        if (newRentCents <= 0L) return Outcome.Failure(AppError.Validation("rentCents"))
        return plans.update { current ->
            current.copy(
                leases = current.leases.map { if (it.id != leaseId) it else it.copy(rentCents = newRentCents) },
            )
        }
    }

    suspend fun setLeaseDepositStatus(leaseId: String, status: LeaseDepositStatus): Outcome<Unit> =
        plans.update { current ->
            current.copy(
                leases = current.leases.map {
                    if (it.id != leaseId) it else it.copy(
                        depositStatus = status,
                        depositReturned = status == LeaseDepositStatus.RETURNED,
                    )
                },
            )
        }

    private suspend fun payCard(plan: FamilyPlan, id: String, paidOn: LocalDate): Outcome<Unit> {
        val entries = budget.observeEntries().first().map { LedgerEntry(it, LedgerOrigin.MANUAL, it.date.isAfter(paidOn)) }
        val status = Wallet.picture(plan, entries, paidOn).cards.firstOrNull { it.card.id == id } ?: return missing()
        val statement = status.statement ?: return missing()
        val interest = status.monthlyInterestCents
        val key = "$CardPrefix:$id:${statement.closing}"
        if (interest > 0L) {
            val saved = record(key, paidOn, status.card.name, interest, BudgetCategory.OTHER_EXPENSE)
            if (saved is Outcome.Failure) return saved
        }
        return plans.update { current ->
            current.copy(
                cardPayments = current.cardPayments +
                    CardPayment(id, statement.closing, paidOn, statement.chargeCents),
                sources = if (interest > 0L) current.linked(key, id) else current.sources,
            )
        }
    }

    private fun FamilyPlan.linked(entryId: String, sourceId: String): Map<String, String> =
        if (sourceId.isBlank()) sources else sources + (entryId to sourceId)

    private suspend fun record(
        id: String,
        date: LocalDate,
        description: String,
        amount: Long,
        category: BudgetCategory,
    ): Outcome<Unit> = budget.saveEntry(
        BudgetEntry(id, date, description, amount, category, recurring = true, notes = "", sourcePayslipId = null),
    )

    private fun missing(): Outcome<Unit> = Outcome.Failure(AppError.Validation("item"))

    companion object {
        const val LoanPrefix = "loan"
        const val LeasePrefix = "lease"
        private const val PlannedEntryPrefix = "plan"
        private const val ReopenMinParts = 3
        const val CardPrefix = "card"
    }
}
