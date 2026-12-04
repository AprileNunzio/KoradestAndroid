package com.nunziotech.koradest.feature.home

import app.cash.turbine.test
import com.nunziotech.koradest.core.domain.calc.CreditSchedule
import com.nunziotech.koradest.core.domain.calc.FamilyBudget
import com.nunziotech.koradest.core.domain.calc.SickLeaveStats
import com.nunziotech.koradest.core.domain.usecase.Dashboard
import com.nunziotech.koradest.core.domain.usecase.ObserveDashboardUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveSettingsUseCase
import com.nunziotech.koradest.core.domain.usecase.UpdateSettingsUseCase
import com.nunziotech.koradest.core.model.AppSettings
import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.Outcome
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun settingsUseCases(initial: AppSettings = AppSettings()): Pair<ObserveSettingsUseCase, UpdateSettingsUseCase> {
        val state = MutableStateFlow(initial)
        val observe = mockk<ObserveSettingsUseCase>()
        every { observe() } returns state
        val update = mockk<UpdateSettingsUseCase>()
        coEvery { update(any()) } answers {
            val transform = firstArg<(AppSettings) -> AppSettings>()
            state.value = transform(state.value)
            Outcome.Success(Unit)
        }
        return observe to update
    }

    private fun createViewModel(
        observe: ObserveDashboardUseCase,
        observeSettings: ObserveSettingsUseCase,
        updateSettings: UpdateSettingsUseCase,
    ): HomeViewModel {
        val profileApi = mockk<com.nunziotech.koradest.module.profile.ProfileApi>()
        every { profileApi.observeDocumentAlerts() } returns flowOf(emptyList())
        val scoringApi = mockk<com.nunziotech.koradest.module.scoring.ScoringApi>()
        every { scoringApi.observe() } returns flowOf(com.nunziotech.koradest.module.scoring.ScoringProfile())
        return HomeViewModel(
            observe,
            observeSettings,
            profileApi,
            scoringApi,
            updateSettings,
            kotlinx.coroutines.Dispatchers.Unconfined,
        )
    }

    @Test
    fun emitsLoadingThenDashboard() = runTest {
        val dashboard = Dashboard(
            now = LocalDateTime.of(2026, 11, 29, 9, 0),
            userName = "",
            service = null,
            sickLeave = SickLeaveStats(0, 0, 0, 0, 540, 0f, true),
            credits = CreditSchedule(null, null),
            month = FamilyBudget.picture(emptyList(), FamilyPlan(), YearMonth.of(2026, 11), LocalDate.of(2026, 11, 29)),
            budgetStarted = false,
            dueSoon = emptyList(),
        )
        val observe = mockk<ObserveDashboardUseCase>()
        every { observe() } returns flowOf(dashboard)
        val (observeSettings, updateSettings) = settingsUseCases()
        val model = createViewModel(observe, observeSettings, updateSettings)
        model.state.test {
            val first = awaitItem()
            val content = if (first is HomeUiState.Content) first else awaitItem()
            assertEquals(HomeUiState.Content(dashboard), content)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun togglesAmountsVisibility() = runTest {
        val dashboard = Dashboard(
            now = LocalDateTime.of(2026, 11, 29, 9, 0),
            userName = "",
            service = null,
            sickLeave = SickLeaveStats(0, 0, 0, 0, 540, 0f, true),
            credits = CreditSchedule(null, null),
            month = FamilyBudget.picture(emptyList(), FamilyPlan(), YearMonth.of(2026, 11), LocalDate.of(2026, 11, 29)),
            budgetStarted = true,
            dueSoon = emptyList(),
        )
        val observe = mockk<ObserveDashboardUseCase>()
        every { observe() } returns flowOf(dashboard)
        val (observeSettings, updateSettings) = settingsUseCases()
        val model = createViewModel(observe, observeSettings, updateSettings)
        model.state.test {
            val first = awaitItem()
            val initial = (if (first is HomeUiState.Content) first else awaitItem()) as HomeUiState.Content
            assertEquals(false, initial.amountsHidden)
            model.onToggleAmounts()
            assertEquals(true, (awaitItem() as HomeUiState.Content).amountsHidden)
            model.onToggleAmounts()
            assertEquals(false, (awaitItem() as HomeUiState.Content).amountsHidden)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun dismissesOnboardingChecklist() = runTest {
        val dashboard = Dashboard(
            now = LocalDateTime.of(2026, 11, 29, 9, 0),
            userName = "",
            service = null,
            sickLeave = SickLeaveStats(0, 0, 0, 0, 540, 0f, true),
            credits = CreditSchedule(null, null),
            month = FamilyBudget.picture(emptyList(), FamilyPlan(), YearMonth.of(2026, 11), LocalDate.of(2026, 11, 29)),
            budgetStarted = false,
            dueSoon = emptyList(),
        )
        val observe = mockk<ObserveDashboardUseCase>()
        every { observe() } returns flowOf(dashboard)
        val (observeSettings, updateSettings) = settingsUseCases()
        val model = createViewModel(observe, observeSettings, updateSettings)
        model.state.test {
            val first = awaitItem()
            val initial = (if (first is HomeUiState.Content) first else awaitItem()) as HomeUiState.Content
            assertEquals(false, initial.checklistDismissed)
            model.onDismissChecklist()
            assertEquals(true, (awaitItem() as HomeUiState.Content).checklistDismissed)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun dismissesWelcomeGuide() = runTest {
        val dashboard = Dashboard(
            now = LocalDateTime.of(2026, 11, 29, 9, 0),
            userName = "",
            service = null,
            sickLeave = SickLeaveStats(0, 0, 0, 0, 540, 0f, true),
            credits = CreditSchedule(null, null),
            month = FamilyBudget.picture(emptyList(), FamilyPlan(), YearMonth.of(2026, 11), LocalDate.of(2026, 11, 29)),
            budgetStarted = false,
            dueSoon = emptyList(),
        )
        val observe = mockk<ObserveDashboardUseCase>()
        every { observe() } returns flowOf(dashboard)
        val (observeSettings, updateSettings) = settingsUseCases()
        val model = createViewModel(observe, observeSettings, updateSettings)
        model.state.test {
            val first = awaitItem()
            val initial = (if (first is HomeUiState.Content) first else awaitItem()) as HomeUiState.Content
            assertEquals(false, initial.welcomeDismissed)
            model.onDismissWelcome()
            assertEquals(true, (awaitItem() as HomeUiState.Content).welcomeDismissed)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
