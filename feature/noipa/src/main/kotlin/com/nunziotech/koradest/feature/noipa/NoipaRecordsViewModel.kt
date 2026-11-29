package com.nunziotech.koradest.feature.noipa

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.domain.usecase.LoadNoipaRecordsUseCase
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.NoipaRecord
import com.nunziotech.koradest.core.model.Outcome
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class NoipaRecordsState(
    val records: List<NoipaRecord> = emptyList(),
    val loading: Boolean = false,
    val failure: AppError? = null,
)

@HiltViewModel
internal class NoipaRecordsViewModel @Inject constructor(
    private val load: LoadNoipaRecordsUseCase,
) : ViewModel() {

    private val mutableState = MutableStateFlow(NoipaRecordsState())
    val state: StateFlow<NoipaRecordsState> = mutableState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        if (mutableState.value.loading) return
        mutableState.update { it.copy(loading = true, failure = null) }
        viewModelScope.launch {
            when (val outcome = load()) {
                is Outcome.Success -> mutableState.update { it.copy(loading = false, records = outcome.value) }
                is Outcome.Failure -> mutableState.update { it.copy(loading = false, failure = outcome.error) }
            }
        }
    }
}
