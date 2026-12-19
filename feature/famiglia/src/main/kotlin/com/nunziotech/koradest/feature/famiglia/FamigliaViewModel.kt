package com.nunziotech.koradest.feature.famiglia

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.module.family.AccountType
import com.nunziotech.koradest.module.family.FamilyApi
import com.nunziotech.koradest.module.family.FamilyDashboard
import com.nunziotech.koradest.module.family.FamilyLedger
import com.nunziotech.koradest.module.family.MemberRole
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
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

    private val mutableState = MutableStateFlow(FamigliaUiState(month = YearMonth.now(clock), today = LocalDate.now(clock)))
    val state: StateFlow<FamigliaUiState> = mutableState.asStateFlow()
    private val month = MutableStateFlow(YearMonth.now(clock))
    private var lastSalaryTried: String? = null

    init {
        viewModelScope.launch {
            month.collect { selected -> (0L..AheadMonths).forEach { api.applyRecurring(selected.plusMonths(it)) } }
        }
        viewModelScope.launch {
            month.flatMapLatest { selected ->
                combine(api.observeDashboard(selected), api.observeLedger(), api.observeCashflow(CashflowMonths)) { dashboard, ledger, cashflow ->
                    Triple(dashboard, ledger, cashflow)
                }
            }.collect { (dashboard, ledger, cashflow) ->
                mutableState.update {
                    it.copy(loading = false, month = dashboard.month, dashboard = dashboard, ledger = ledger, cashflow = cashflow)
                }
                autoImportSalary(dashboard, ledger)
            }
        }
    }

    fun onEvent(event: FamigliaEvent) {
        when (event) {
            FamigliaEvent.PreviousMonth -> month.update { it.minusMonths(1) }
            FamigliaEvent.NextMonth -> month.update { it.plusMonths(1) }
            is FamigliaEvent.AddTransaction -> run { api.addTransaction(event.value) }
            is FamigliaEvent.RemoveTransaction -> run { api.removeTransaction(event.id) }
            is FamigliaEvent.AddPayment -> run { api.addPayment(event.transactionId, event.split) }
            is FamigliaEvent.RemovePayment -> run { api.removePayment(event.transactionId, event.splitId) }
            is FamigliaEvent.SetStatus -> run { api.setStatus(event.transactionId, event.status) }
            is FamigliaEvent.SetReserved -> run { api.setReserved(event.transactionId, event.cents) }
            is FamigliaEvent.AddTransfer -> run { api.addTransfer(event.value) }
            is FamigliaEvent.RemoveTransfer -> run { api.removeTransfer(event.id) }
            is FamigliaEvent.RemoveAccount -> run { api.removeAccount(event.id) }
            is FamigliaEvent.RemoveBudget -> run { api.removeBudget(event.category) }
            is FamigliaEvent.RemoveGoal -> run { api.removeGoal(event.id) }
            is FamigliaEvent.SaveMember -> run { api.upsertMember(event.value) }
            is FamigliaEvent.RemoveMember -> run { api.removeMember(event.id) }
            is FamigliaEvent.SaveRule -> run { api.upsertRule(event.value) }
            is FamigliaEvent.RemoveRule -> run { api.removeRule(event.id) }
            is FamigliaEvent.AddAccount -> run { api.upsertAccount(event.value) }
            is FamigliaEvent.SetBudget -> run { api.setBudget(event.value) }
            is FamigliaEvent.AddGoal -> run { api.upsertGoal(event.value) }
            FamigliaEvent.ImportSalary -> importSalary()
            FamigliaEvent.ApplyRecurring -> applyRecurring()
            FamigliaEvent.FeedbackShown -> mutableState.update { it.copy(notice = null, failure = null) }
        }
    }

    private fun autoImportSalary(dashboard: FamilyDashboard, ledger: FamilyLedger) {
        val salary = dashboard.salary ?: return
        val account = ledger.accounts.firstOrNull { it.type == AccountType.CHECKING } ?: ledger.accounts.firstOrNull() ?: return
        if (salary.payslipId == lastSalaryTried || ledger.transactions.any { it.sourcePayslipId == salary.payslipId }) return
        lastSalaryTried = salary.payslipId
        val holder = ledger.members.firstOrNull { it.role == MemberRole.HOLDER }
        viewModelScope.launch { api.importSalary(account.id, holder?.id) }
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
        const val AheadMonths = 3L
    }
}
