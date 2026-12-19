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
        val expiredDocumentsCount: Int = 0,
        val unclassifiedContractsCount: Int = 0,
    ) : HomeUiState
}

enum class HomeShortcut {
    CAREER,
    AUTOFILL,
    JOURNEY,
    NOIPA,
    CURRENT_PAYSLIP,
    NEXT_PAYMENT,
    NEXT_PAYMENT_FORECAST,
    PROFILE,
    FAMILY_HUB,
    BUDGET,
    FAMILY,
    ADVISOR,
    SEARCH,
    INBOX,
    SETTINGS,
    GAMES,
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    observeDashboard: ObserveDashboardUseCase,
    observeSettings: ObserveSettingsUseCase,
    profileApi: com.nunziotech.koradest.module.profile.ProfileApi,
    scoringApi: com.nunziotech.koradest.module.scoring.ScoringApi,
    private val updateSettings: UpdateSettingsUseCase,
    @Computation computation: CoroutineDispatcher,
) : ViewModel() {

    val state: StateFlow<HomeUiState> = combine(
        observeDashboard(),
        observeSettings(),
        profileApi.observeDocumentAlerts(),
        scoringApi.observe(),
    ) { dashboard, settings, docAlerts, scoring ->
        HomeUiState.Content(
            dashboard = dashboard,
            amountsHidden = settings.hideAmounts,
            biometricEnabled = settings.biometricLockEnabled,
            checklistDismissed = settings.onboardingChecklistDismissed,
            welcomeDismissed = settings.homeWelcomeDismissed,
            expiredDocumentsCount = docAlerts.count { it.expired },
            unclassifiedContractsCount = scoring.services.count { !it.isClassified },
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
