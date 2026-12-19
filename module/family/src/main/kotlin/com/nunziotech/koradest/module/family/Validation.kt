package com.nunziotech.koradest.module.family

import com.nunziotech.koradest.core.model.AppError

object FamilyValidator {
    const val MaxAmountCents = 100_000_000_00L

    fun member(value: FamilyMember): AppError.Validation? =
        if (value.name.isBlank() || value.name.length > 60) AppError.Validation("member.name") else null

    fun account(value: FamilyAccount): AppError.Validation? = when {
        value.name.isBlank() || value.name.length > 60 -> AppError.Validation("account.name")
        kotlin.math.abs(value.openingBalanceCents) > MaxAmountCents -> AppError.Validation("account.openingBalance")
        else -> null
    }

    fun transaction(value: FamilyTransaction, ledger: FamilyLedger): AppError.Validation? = when {
        value.description.isBlank() || value.description.length > 200 -> AppError.Validation("transaction.description")
        value.amountCents !in 1..MaxAmountCents -> AppError.Validation("transaction.amount")
        value.accountId != null && ledger.accounts.none { it.id == value.accountId } -> AppError.Validation("transaction.account")
        value.memberId != null && ledger.members.none { it.id == value.memberId } -> AppError.Validation("transaction.member")
        value.status == PaymentStatus.PAID && value.splits.isEmpty() && value.accountId == null -> AppError.Validation("transaction.account")
        value.notes.length > 500 -> AppError.Validation("transaction.notes")
        value.goalId != null && ledger.goals.none { it.id == value.goalId } -> AppError.Validation("transaction.goal")
        value.reservedCents !in 0..value.amountCents -> AppError.Validation("transaction.reserved")
        value.splits.size > 20 -> AppError.Validation("transaction.splits")
        value.splits.any { it.amountCents !in 1..MaxAmountCents } -> AppError.Validation("transaction.splitAmount")
        value.splits.any { it.accountId != null && ledger.accounts.none { a -> a.id == it.accountId } } -> AppError.Validation("transaction.splitAccount")
        value.splits.sumOf { it.amountCents } > value.amountCents -> AppError.Validation("transaction.splitTotal")
        else -> null
    }

    fun rule(value: RecurringRule, ledger: FamilyLedger): AppError.Validation? = when {
        value.description.isBlank() -> AppError.Validation("rule.description")
        value.amountCents !in 1..MaxAmountCents -> AppError.Validation("rule.amount")
        value.dayOfMonth !in 1..31 -> AppError.Validation("rule.day")
        value.endMonth != null && value.endMonth.isBefore(value.startMonth) -> AppError.Validation("rule.endMonth")
        value.everyMonths !in 1..24 -> AppError.Validation("rule.interval")
        value.notes.length > 500 -> AppError.Validation("rule.notes")
        value.accountId != null && ledger.accounts.none { it.id == value.accountId } -> AppError.Validation("rule.account")
        value.autoPay && value.accountId == null -> AppError.Validation("rule.autoPay")
        else -> null
    }

    fun transfer(value: AccountTransfer, ledger: FamilyLedger): AppError.Validation? = when {
        value.amountCents !in 1..MaxAmountCents -> AppError.Validation("transfer.amount")
        value.fromAccountId == value.toAccountId -> AppError.Validation("transfer.same")
        ledger.accounts.none { it.id == value.fromAccountId } || ledger.accounts.none { it.id == value.toAccountId } ->
            AppError.Validation("transfer.account")
        value.note.length > 200 -> AppError.Validation("transfer.note")
        else -> null
    }

    fun budget(value: CategoryBudget): AppError.Validation? = when {
        value.category.flow != MoneyFlow.EXPENSE -> AppError.Validation("budget.category")
        value.monthlyLimitCents !in 1..MaxAmountCents -> AppError.Validation("budget.limit")
        else -> null
    }

    fun goal(value: SavingsGoal): AppError.Validation? = when {
        value.name.isBlank() -> AppError.Validation("goal.name")
        value.targetCents !in 1..MaxAmountCents -> AppError.Validation("goal.target")
        value.savedCents !in 0..MaxAmountCents -> AppError.Validation("goal.saved")
        else -> null
    }
}
