package com.nunziotech.koradest.feature.home

import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.CoroutineDispatcher
import com.nunziotech.koradest.core.domain.Computation
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.domain.usecase.Dashboard
import com.nunziotech.koradest.core.domain.usecase.ObserveDashboardUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data class Content(val dashboard: Dashboard, val amountsHidden: Boolean = false) : HomeUiState
}

enum class HomeShortcut {
    CAREER,
    AUTOFILL,
    JOURNEY,
    NOIPA,
    PROFILE,
    FAMILY_HUB,
    BUDGET,
    FAMILY,
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    observeDashboard: ObserveDashboardUseCase,
    @Computation computation: CoroutineDispatcher,
) : ViewModel() {

    private val hidden = MutableStateFlow(false)

    val state: StateFlow<HomeUiState> = combine(observeDashboard(), hidden) { dashboard, amountsHidden ->
        HomeUiState.Content(dashboard, amountsHidden) as HomeUiState
    }
        .flowOn(computation)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(StopTimeoutMillis), HomeUiState.Loading)

    fun onToggleAmounts() {
        hidden.update { !it }
    }

    private companion object {
        const val StopTimeoutMillis = 5_000L
    }
}
