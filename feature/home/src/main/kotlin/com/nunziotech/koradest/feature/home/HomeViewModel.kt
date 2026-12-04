package com.nunziotech.koradest.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.domain.Computation
import com.nunziotech.koradest.core.domain.usecase.Dashboard
import com.nunziotech.koradest.core.domain.usecase.ObserveDashboardUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveSettingsUseCase
import com.nunziotech.koradest.core.domain.usecase.UpdateSettingsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data class Content(
        val dashboard: Dashboard,
        val amountsHidden: Boolean = false,
        val biometricEnabled: Boolean = true,
        val checklistDismissed: Boolean = false,
        val welcomeDismissed: Boolean = false,
    ) : HomeUiState
}

enum class HomeShortcut {
    CAREER,
    AUTOFILL,
    JOURNEY,
    NOIPA,
    CURRENT_PAYSLIP,
    NEXT_PAYMENT,
    PROFILE,
    FAMILY_HUB,
    BUDGET,
    FAMILY,
    SEARCH,
    SETTINGS,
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
        observeSettings(),
    ) { dashboard, settings ->
        HomeUiState.Content(
            dashboard = dashboard,
            amountsHidden = settings.hideAmounts,
            biometricEnabled = settings.biometricLockEnabled,
            checklistDismissed = settings.onboardingChecklistDismissed,
            welcomeDismissed = settings.homeWelcomeDismissed,
        ) as HomeUiState
    }
        .flowOn(computation)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(StopTimeoutMillis), HomeUiState.Loading)

    fun onToggleAmounts() {
        viewModelScope.launch {
            updateSettings { it.copy(hideAmounts = !it.hideAmounts) }
        }
    }

    fun onDismissChecklist() {
        viewModelScope.launch {
            updateSettings { it.copy(onboardingChecklistDismissed = true) }
        }
    }

    fun onDismissWelcome() {
        viewModelScope.launch {
            updateSettings { it.copy(homeWelcomeDismissed = true) }
        }
    }

    private companion object {
        const val StopTimeoutMillis = 5_000L
    }
}
