package com.nunziotech.koradest.feature.famiglia

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.module.family.FamilyApi
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class FamigliaViewModel @Inject constructor(
    private val api: FamilyApi,
    clock: Clock,
) : ViewModel() {

    private val mutableState = MutableStateFlow(FamigliaUiState(month = YearMonth.now(clock)))
    val state: StateFlow<FamigliaUiState> = mutableState.asStateFlow()
    private val month = MutableStateFlow(YearMonth.now(clock))

    init {
        viewModelScope.launch {
            month.flatMapLatest { selected ->
                combine(api.observeDashboard(selected), api.observeLedger(), api.observeCashflow(CashflowMonths)) { dashboard, ledger, cashflow ->
                    Triple(dashboard, ledger, cashflow)
                }
            }.collect { (dashboard, ledger, cashflow) ->
                mutableState.update {
                    it.copy(loading = false, month = dashboard.month, dashboard = dashboard, ledger = ledger, cashflow = cashflow)
                }
            }
        }
    }

    fun onEvent(event: FamigliaEvent) {
        when (event) {
            FamigliaEvent.PreviousMonth -> month.update { it.minusMonths(1) }
            FamigliaEvent.NextMonth -> month.update { it.plusMonths(1) }
            is FamigliaEvent.AddTransaction -> run { api.addTransaction(event.value) }
            is FamigliaEvent.RemoveTransaction -> run { api.removeTransaction(event.id) }
            is FamigliaEvent.AddAccount -> run { api.upsertAccount(event.value) }
            is FamigliaEvent.SetBudget -> run { api.setBudget(event.value) }
            is FamigliaEvent.AddGoal -> run { api.upsertGoal(event.value) }
            FamigliaEvent.ImportSalary -> importSalary()
            FamigliaEvent.ApplyRecurring -> applyRecurring()
            FamigliaEvent.FeedbackShown -> mutableState.update { it.copy(notice = null, failure = null) }
        }
    }

    private fun run(block: suspend () -> Outcome<Unit>) {
        viewModelScope.launch {
            val outcome = block()
            if (outcome is Outcome.Failure) mutableState.update { it.copy(failure = outcome.error) }
        }
    }

    private fun importSalary() {
        val account = mutableState.value.ledger.accounts.firstOrNull() ?: return
        viewModelScope.launch {
            when (val outcome = api.importSalary(account.id, mutableState.value.ledger.members.firstOrNull()?.id)) {
                is Outcome.Success -> mutableState.update {
                    it.copy(notice = if (outcome.value) Notice.SalaryImported else Notice.NoNewSalary)
                }
                is Outcome.Failure -> mutableState.update { it.copy(failure = outcome.error) }
            }
        }
    }

    private fun applyRecurring() {
        viewModelScope.launch {
            when (val outcome = api.applyRecurring(month.value)) {
                is Outcome.Success -> mutableState.update { it.copy(notice = Notice.RecurringApplied(outcome.value)) }
                is Outcome.Failure -> mutableState.update { it.copy(failure = outcome.error) }
            }
        }
    }

    private companion object {
        const val CashflowMonths = 6
    }
}
