package com.nunziotech.koradest.feature.noipa.payroll

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.domain.usecase.LoadSchoolPayrollUseCase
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
class SchoolPayrollViewModel @Inject constructor(
    private val load: LoadSchoolPayrollUseCase,
    clock: Clock,
) : ViewModel() {

    private val currentYear = Year.now(clock).value
    private val mutableState = MutableStateFlow(
        SchoolPayrollUiState(year = currentYear, years = (currentYear downTo currentYear - HistoryYears).toList()),
    )
    val state: StateFlow<SchoolPayrollUiState> = mutableState.asStateFlow()
    private var loadJob: Job? = null

    init {
        refresh()
    }

    fun onEvent(event: SchoolPayrollEvent) {
        when (event) {
            is SchoolPayrollEvent.SectionSelected -> {
                mutableState.update { it.copy(section = event.section, rows = null, failure = null) }
                refresh()
            }
            is SchoolPayrollEvent.YearSelected -> {
                mutableState.update { it.copy(year = event.year, rows = null, failure = null) }
                refresh()
            }
            SchoolPayrollEvent.Refresh -> refresh()
        }
    }

    private fun refresh() {
        loadJob?.cancel()
        val current = mutableState.value
        mutableState.update { it.copy(loading = true) }
        loadJob = viewModelScope.launch {
            when (val outcome = load(current.section, current.year)) {
                is Outcome.Success -> mutableState.update { it.copy(loading = false, rows = outcome.value, failure = null) }
                is Outcome.Failure -> mutableState.update { it.copy(loading = false, rows = null, failure = outcome.error) }
            }
        }
    }

    private companion object {
        const val HistoryYears = 5
    }
}
