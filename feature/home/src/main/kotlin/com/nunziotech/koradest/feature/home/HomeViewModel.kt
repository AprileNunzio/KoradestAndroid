package com.nunziotech.koradest.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.domain.usecase.Dashboard
import com.nunziotech.koradest.core.domain.usecase.ObserveDashboardUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data class Content(val dashboard: Dashboard) : HomeUiState
}

enum class HomeShortcut {
    FIRST_BAND,
    THIRD_BAND,
    ABSENCES,
    NOIPA,
    PROFILE,
    FAMILY_HUB,
    SERVICES_HUB,
    SCHOOL,
    BUDGET,
    FAMILY,
    SERVICES,
}

@HiltViewModel
class HomeViewModel @Inject constructor(observeDashboard: ObserveDashboardUseCase) : ViewModel() {

    val state: StateFlow<HomeUiState> = observeDashboard()
        .map<Dashboard, HomeUiState> { HomeUiState.Content(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(StopTimeoutMillis), HomeUiState.Loading)

    private companion object {
        const val StopTimeoutMillis = 5_000L
    }
}
