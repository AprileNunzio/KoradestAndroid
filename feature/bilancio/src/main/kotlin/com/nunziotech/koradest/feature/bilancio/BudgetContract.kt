package com.nunziotech.koradest.feature.bilancio

import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.domain.calc.BudgetSummary
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.BudgetEntry
import com.nunziotech.koradest.core.model.SalaryConfig
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

data class EntryForm(
    val id: String,
    val date: LocalDate,
    val description: String = "",
    val amount: String = "",
    val category: BudgetCategory = BudgetCategory.GROCERIES,
    val recurring: Boolean = false,
    val notes: String = "",
    val sourcePayslipId: String? = null,
) {
    fun toEntry(): BudgetEntry = BudgetEntry(
        id = id,
        date = date,
        description = description.trim(),
        amountCents = MoneyFormatter.parseToCents(amount) ?: 0L,
        category = category,
        recurring = recurring,
        notes = notes.trim(),
        sourcePayslipId = sourcePayslipId,
    )
}

internal fun BudgetEntry.toForm() = EntryForm(
    id = id,
    date = date,
    description = description,
    amount = MoneyFormatter.formatNumber(amountCents),
    category = category,
    recurring = recurring,
    notes = notes,
    sourcePayslipId = sourcePayslipId,
)

data class SalaryForm(
    val grossAnnual: String = "",
    val estimatedNetMonthly: String = "",
    val loanInstallment: String = "",
    val tan: String = "",
    val taeg: String = "",
    val payDay: String = "27",
) {
    fun toConfig(): SalaryConfig? {
        val gross = parseOrZero(grossAnnual) ?: return null
        val net = parseOrZero(estimatedNetMonthly) ?: return null
        val loan = parseOrZero(loanInstallment) ?: return null
        val tanBp = parseOrZero(tan) ?: return null
        val taegBp = parseOrZero(taeg) ?: return null
        return SalaryConfig(
            grossAnnualCents = gross,
            estimatedNetMonthlyCents = net,
            loanInstallmentCents = loan,
            tanBasisPoints = tanBp.toInt(),
            taegBasisPoints = taegBp.toInt(),
            payDayOfMonth = payDay.trim().toIntOrNull() ?: 0,
        )
    }

    private fun parseOrZero(text: String): Long? =
        if (text.isBlank()) 0L else MoneyFormatter.parseToCents(text)
}

internal fun SalaryConfig.toForm() = SalaryForm(
    grossAnnual = MoneyFormatter.formatNumber(grossAnnualCents),
    estimatedNetMonthly = MoneyFormatter.formatNumber(estimatedNetMonthlyCents),
    loanInstallment = MoneyFormatter.formatNumber(loanInstallmentCents),
    tan = MoneyFormatter.formatNumber(tanBasisPoints.toLong()),
    taeg = MoneyFormatter.formatNumber(taegBasisPoints.toLong()),
    payDay = payDayOfMonth.toString(),
)

data class BudgetUiState(
    val loading: Boolean = true,
    val month: YearMonth = YearMonth.now(),
    val entries: ImmutableList<BudgetEntry> = persistentListOf(),
    val summary: BudgetSummary = BudgetSummary(0L, 0L, 0L, null, emptyMap()),
    val salaryConfig: SalaryConfig? = null,
    val entryEditor: EntryForm? = null,
    val salaryEditor: SalaryForm? = null,
    val invalidFields: Set<String> = emptySet(),
    val deleteCandidate: BudgetEntry? = null,
    val failure: AppError? = null,
)

sealed interface BudgetEvent {
    data object PreviousMonth : BudgetEvent
    data object NextMonth : BudgetEvent
    data object AddEntry : BudgetEvent
    data class EditEntry(val entry: BudgetEntry) : BudgetEvent
    data class EntryChanged(val form: EntryForm) : BudgetEvent
    data object SaveEntry : BudgetEvent
    data object EntryEditorDismissed : BudgetEvent
    data object EditSalary : BudgetEvent
    data class SalaryChanged(val form: SalaryForm) : BudgetEvent
    data object SaveSalary : BudgetEvent
    data object SalaryEditorDismissed : BudgetEvent
    data class DeleteRequested(val entry: BudgetEntry) : BudgetEvent
    data object DeleteConfirmed : BudgetEvent
    data object DeleteDismissed : BudgetEvent
    data object FailureShown : BudgetEvent
}
