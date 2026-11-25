package com.nunziotech.koradest.feature.home

import app.cash.turbine.test
import com.nunziotech.koradest.core.domain.calc.BudgetSummary
import com.nunziotech.koradest.core.domain.calc.SickLeaveStats
import com.nunziotech.koradest.core.domain.usecase.Dashboard
import com.nunziotech.koradest.core.domain.usecase.ObserveDashboardUseCase
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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

    @Test
    fun emitsLoadingThenDashboard() = runTest {
        val dashboard = Dashboard(
            school = null,
            service = null,
            sickLeave = SickLeaveStats(0, 0, 0, 0, 540, 0f, true),
            budget = BudgetSummary(0L, 0L, 0L, null, emptyMap()),
            salaryConfig = null,
            nextPayment = null,
            absenceCount = 2,
            entryCount = 3,
        )
        val observe = mockk<ObserveDashboardUseCase>()
        every { observe() } returns flowOf(dashboard)
        val model = HomeViewModel(observe)
        model.state.test {
            val first = awaitItem()
            val content = if (first is HomeUiState.Content) first else awaitItem()
            assertEquals(HomeUiState.Content(dashboard), content)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
