package com.nunziotech.koradest.feature.home

import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.CoroutineDispatcher
import com.nunziotech.koradest.core.domain.Computation
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.domain.usecase.Dashboard
import com.nunziotech.koradest.core.domain.usecase.ObserveDashboardUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveSettingsUseCase
import com.nunziotech.koradest.core.domain.usecase.UpdateSettingsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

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
    observeSettings: ObserveSettingsUseCase,
    private val updateSettings: UpdateSettingsUseCase,
    @Computation computation: CoroutineDispatcher,
) : ViewModel() {

    val state: StateFlow<HomeUiState> = combine(
        observeDashboard(),
        observeSettings().map { it.hideAmounts },
    ) { dashboard, amountsHidden ->
        HomeUiState.Content(dashboard, amountsHidden) as HomeUiState
    }
        .flowOn(computation)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(StopTimeoutMillis), HomeUiState.Loading)

    fun onToggleAmounts() {
        viewModelScope.launch {
            updateSettings { it.copy(hideAmounts = !it.hideAmounts) }
        }
    }

    private companion object {
        const val StopTimeoutMillis = 5_000L
    }
}
