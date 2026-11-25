package com.nunziotech.koradest.feature.bilancio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.domain.calc.BudgetCalculator
import com.nunziotech.koradest.core.domain.usecase.BudgetOverview
import com.nunziotech.koradest.core.domain.usecase.DeleteBudgetEntryUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveBudgetUseCase
import com.nunziotech.koradest.core.domain.usecase.SaveBudgetEntryUseCase
import com.nunziotech.koradest.core.domain.usecase.SaveSalaryConfigUseCase
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.Outcome
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import javax.inject.Inject
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class BudgetViewModel @Inject constructor(
    observeBudget: ObserveBudgetUseCase,
    private val saveEntry: SaveBudgetEntryUseCase,
    private val deleteEntry: DeleteBudgetEntryUseCase,
    private val saveSalary: SaveSalaryConfigUseCase,
    private val clock: Clock,
) : ViewModel() {

    private val mutableState = MutableStateFlow(BudgetUiState(month = YearMonth.now(clock)))
    val state: StateFlow<BudgetUiState> = mutableState.asStateFlow()
    private var overview: BudgetOverview? = null

    init {
        viewModelScope.launch {
            observeBudget().collect { latest ->
                overview = latest
                mutableState.update { project(it, latest) }
            }
        }
    }

    private fun project(current: BudgetUiState, latest: BudgetOverview): BudgetUiState {
        val monthEntries = BudgetCalculator.forMonth(latest.entries, current.month)
        return current.copy(
            loading = false,
            entries = monthEntries.toImmutableList(),
            summary = BudgetCalculator.summarize(monthEntries),
            salaryConfig = latest.salaryConfig,
        )
    }

    private fun shiftMonth(delta: Long) {
        mutableState.update { current ->
            val moved = current.copy(month = current.month.plusMonths(delta))
            overview?.let { project(moved, it) } ?: moved
        }
    }

    fun onEvent(event: BudgetEvent) {
        when (event) {
            BudgetEvent.PreviousMonth -> shiftMonth(-1)
            BudgetEvent.NextMonth -> shiftMonth(1)
            BudgetEvent.AddEntry -> mutableState.update {
                it.copy(entryEditor = EntryForm(id = UUID.randomUUID().toString(), date = defaultDate(it.month)), invalidFields = emptySet())
            }
            is BudgetEvent.EditEntry -> mutableState.update { it.copy(entryEditor = event.entry.toForm(), invalidFields = emptySet()) }
            is BudgetEvent.EntryChanged -> mutableState.update { it.copy(entryEditor = event.form, invalidFields = emptySet()) }
            BudgetEvent.SaveEntry -> persistEntry()
            BudgetEvent.EntryEditorDismissed -> mutableState.update { it.copy(entryEditor = null, invalidFields = emptySet()) }
            BudgetEvent.EditSalary -> mutableState.update {
                it.copy(salaryEditor = it.salaryConfig?.toForm() ?: SalaryForm(), invalidFields = emptySet())
            }
            is BudgetEvent.SalaryChanged -> mutableState.update { it.copy(salaryEditor = event.form, invalidFields = emptySet()) }
            BudgetEvent.SaveSalary -> persistSalary()
            BudgetEvent.SalaryEditorDismissed -> mutableState.update { it.copy(salaryEditor = null, invalidFields = emptySet()) }
            is BudgetEvent.DeleteRequested -> mutableState.update { it.copy(deleteCandidate = event.entry) }
            BudgetEvent.DeleteConfirmed -> removeEntry()
            BudgetEvent.DeleteDismissed -> mutableState.update { it.copy(deleteCandidate = null) }
            BudgetEvent.FailureShown -> mutableState.update { it.copy(failure = null) }
        }
    }

    private fun defaultDate(month: YearMonth): LocalDate {
        val today = LocalDate.now(clock)
        return if (YearMonth.from(today) == month) today else month.atDay(1)
    }

    private fun persistEntry() {
        val form = mutableState.value.entryEditor ?: return
        if (MoneyFormatter.parseToCents(form.amount) == null) {
            mutableState.update { it.copy(invalidFields = setOf("amountCents")) }
            return
        }
        viewModelScope.launch {
            when (val outcome = saveEntry(form.toEntry())) {
                is Outcome.Success -> mutableState.update { it.copy(entryEditor = null, invalidFields = emptySet()) }
                is Outcome.Failure -> mutableState.update { it.withFailure(outcome.error) }
            }
        }
    }

    private fun persistSalary() {
        val form = mutableState.value.salaryEditor ?: return
        val config = form.toConfig()
        if (config == null) {
            mutableState.update { it.copy(invalidFields = setOf("amountCents")) }
            return
        }
        viewModelScope.launch {
            when (val outcome = saveSalary(config)) {
                is Outcome.Success -> mutableState.update { it.copy(salaryEditor = null, invalidFields = emptySet()) }
                is Outcome.Failure -> mutableState.update { it.withFailure(outcome.error) }
            }
        }
    }

    private fun removeEntry() {
        val candidate = mutableState.value.deleteCandidate ?: return
        mutableState.update { it.copy(deleteCandidate = null) }
        viewModelScope.launch {
            val outcome = deleteEntry(candidate.id)
            if (outcome is Outcome.Failure) mutableState.update { it.copy(failure = outcome.error) }
        }
    }

    private fun BudgetUiState.withFailure(error: AppError): BudgetUiState =
        if (error is AppError.Validation) copy(invalidFields = setOf(error.field)) else copy(failure = error)
}
