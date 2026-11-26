package com.nunziotech.koradest.feature.famiglia

import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.module.family.CashflowPoint
import com.nunziotech.koradest.module.family.CategoryBudget
import com.nunziotech.koradest.module.family.FamilyAccount
import com.nunziotech.koradest.module.family.FamilyDashboard
import com.nunziotech.koradest.module.family.FamilyLedger
import com.nunziotech.koradest.module.family.FamilyTransaction
import com.nunziotech.koradest.module.family.SavingsGoal
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.YearMonth

sealed interface Notice {
    data object SalaryImported : Notice
    data object NoNewSalary : Notice
    data class RecurringApplied(val count: Int) : Notice
}

data class FamigliaUiState(
    val loading: Boolean = true,
    val month: YearMonth = YearMonth.now(),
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
