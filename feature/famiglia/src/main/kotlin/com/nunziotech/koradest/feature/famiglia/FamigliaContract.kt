package com.nunziotech.koradest.feature.famiglia

import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.module.family.AccountTransfer
import com.nunziotech.koradest.module.family.CashflowPoint
import com.nunziotech.koradest.module.family.CategoryBudget
import com.nunziotech.koradest.module.family.FamilyAccount
import com.nunziotech.koradest.module.family.FamilyCategory
import com.nunziotech.koradest.module.family.FamilyDashboard
import com.nunziotech.koradest.module.family.FamilyLedger
import com.nunziotech.koradest.module.family.FamilyMember
import com.nunziotech.koradest.module.family.FamilyTransaction
import com.nunziotech.koradest.module.family.PaymentSplit
import com.nunziotech.koradest.module.family.PaymentStatus
import com.nunziotech.koradest.module.family.RecurringRule
import com.nunziotech.koradest.module.family.SavingsGoal
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth

sealed interface Notice {
    data object SalaryImported : Notice
    data object NoNewSalary : Notice
    data class RecurringApplied(val count: Int) : Notice
}

data class FamigliaUiState(
    val loading: Boolean = true,
    val month: YearMonth = YearMonth.now(),
    val today: LocalDate = LocalDate.now(),
    val dashboard: FamilyDashboard? = null,
    val ledger: FamilyLedger = FamilyLedger(),
    val cashflow: List<CashflowPoint> = emptyList(),
    val notice: Notice? = null,
    val failure: AppError? = null,
)

sealed interface FamigliaEvent {
    data object PreviousMonth : FamigliaEvent
    data object NextMonth : FamigliaEvent
    data class AddTransaction(val value: FamilyTransaction) : FamigliaEvent
    data class RemoveTransaction(val id: String) : FamigliaEvent
    data class AddAccount(val value: FamilyAccount) : FamigliaEvent
    data class SetBudget(val value: CategoryBudget) : FamigliaEvent
    data class AddGoal(val value: SavingsGoal) : FamigliaEvent
    data class AddPayment(val transactionId: String, val split: PaymentSplit) : FamigliaEvent
    data class RemovePayment(val transactionId: String, val splitId: String) : FamigliaEvent
    data class SetStatus(val transactionId: String, val status: PaymentStatus) : FamigliaEvent
    data class SetReserved(val transactionId: String, val cents: Long) : FamigliaEvent
    data class AddTransfer(val value: AccountTransfer) : FamigliaEvent
    data class RemoveTransfer(val id: String) : FamigliaEvent
    data class RemoveAccount(val id: String) : FamigliaEvent
    data class RemoveBudget(val category: FamilyCategory) : FamigliaEvent
    data class RemoveGoal(val id: String) : FamigliaEvent
    data class SaveMember(val value: FamilyMember) : FamigliaEvent
    data class RemoveMember(val id: String) : FamigliaEvent
    data class SaveRule(val value: RecurringRule) : FamigliaEvent
    data class RemoveRule(val id: String) : FamigliaEvent
    data object ImportSalary : FamigliaEvent
    data object ApplyRecurring : FamigliaEvent
    data object FeedbackShown : FamigliaEvent
}

internal fun parseCents(raw: String): Long? {
    val normalized = raw.trim().replace(',', '.')
    if (normalized.isEmpty()) return null
    val value = normalized.toBigDecimalOrNull() ?: return null
    if (value.signum() < 0 || value.scale() > 2) return null
    return value.setScale(2, RoundingMode.UNNECESSARY).multiply(BigDecimal(100)).longValueExact()
}

internal fun moneyInput(raw: String): String = raw.filter { it.isDigit() || it == ',' || it == '.' }.take(12)

internal fun formatCents(cents: Long): String =
    BigDecimal(cents).movePointLeft(2).setScale(2, RoundingMode.UNNECESSARY).toPlainString().replace('.', ',')
