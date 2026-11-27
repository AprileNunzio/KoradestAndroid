package com.nunziotech.koradest.feature.noipa.salary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.domain.usecase.ApplyAnnualSalaryToBudgetUseCase
import com.nunziotech.koradest.core.domain.usecase.LoadAnnualSalaryUseCase
import com.nunziotech.koradest.core.model.Outcome
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.Year
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class AnnualSalaryViewModel @Inject constructor(
    private val load: LoadAnnualSalaryUseCase,
    private val applyToBudget: ApplyAnnualSalaryToBudgetUseCase,
    clock: Clock,
) : ViewModel() {

    private val currentYear = Year.now(clock).value
    private val mutableState = MutableStateFlow(
        AnnualSalaryUiState(year = currentYear, years = (currentYear downTo currentYear - HistoryYears).toList()),
    )
    val state: StateFlow<AnnualSalaryUiState> = mutableState.asStateFlow()
    private var loadJob: Job? = null

    init {
        refresh()
    }

    fun onEvent(event: AnnualSalaryEvent) {
        when (event) {
            is AnnualSalaryEvent.YearSelected -> {
                mutableState.update { it.copy(year = event.year, salary = null) }
                refresh()
            }
            AnnualSalaryEvent.Refresh -> refresh()
            AnnualSalaryEvent.ApplyToBudget -> apply()
            AnnualSalaryEvent.FeedbackShown -> mutableState.update { it.copy(failure = null, appliedNotice = false) }
        }
    }

    private fun refresh() {
        loadJob?.cancel()
        val year = mutableState.value.year
        mutableState.update { it.copy(loading = true) }
        loadJob = viewModelScope.launch {
            when (val outcome = load(year)) {
                is Outcome.Success -> mutableState.update { it.copy(loading = false, salary = outcome.value) }
                is Outcome.Failure -> mutableState.update { it.copy(loading = false, salary = null, failure = outcome.error) }
            }
        }
    }

    private fun apply() {
        val salary = mutableState.value.salary ?: return
        viewModelScope.launch {
            when (val outcome = applyToBudget(salary)) {
                is Outcome.Success -> mutableState.update { it.copy(appliedNotice = true) }
                is Outcome.Failure -> mutableState.update { it.copy(failure = outcome.error) }
            }
        }
    }

    private companion object {
        const val HistoryYears = 5
    }
}
