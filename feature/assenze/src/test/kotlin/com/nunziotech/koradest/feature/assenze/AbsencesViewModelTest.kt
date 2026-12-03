package com.nunziotech.koradest.feature.assenze

import com.nunziotech.koradest.core.domain.calc.LeaveSummary
import com.nunziotech.koradest.core.domain.calc.SickLeaveStats
import com.nunziotech.koradest.core.domain.usecase.DeleteAbsenceUseCase
import com.nunziotech.koradest.core.domain.usecase.LeaveAndNaspiOverview
import com.nunziotech.koradest.core.domain.usecase.ObserveAbsencesUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveLeaveAndNaspiUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveSettingsUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveSickLeaveStatsUseCase
import com.nunziotech.koradest.core.domain.usecase.SaveAbsenceUseCase
import com.nunziotech.koradest.core.domain.usecase.SetConsentUseCase
import com.nunziotech.koradest.core.model.Absence
import com.nunziotech.koradest.core.model.AbsenceCategory
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.AppSettings
import com.nunziotech.koradest.core.model.ConsentType
import com.nunziotech.koradest.core.model.Outcome
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AbsencesViewModelTest {

    private val observeAbsences = mockk<ObserveAbsencesUseCase>()
    private val observeStats = mockk<ObserveSickLeaveStatsUseCase>()
    private val observeLeave = mockk<ObserveLeaveAndNaspiUseCase>()
    private val observeCompliance = mockk<com.nunziotech.koradest.core.domain.usecase.ObserveAbsenceComplianceUseCase>()
    private val observeSettings = mockk<ObserveSettingsUseCase>()
    private val save = mockk<SaveAbsenceUseCase>()
    private val delete = mockk<DeleteAbsenceUseCase>()
    private val consent = mockk<SetConsentUseCase>()

    private val stats = SickLeaveStats(0, 0, 0, 0, 540, 0f, true)
    private val leave = LeaveSummary(30, 1, 29, 4, 0, 4, 0, 3, 0, 3, 0, false)
    private val day = LocalDate.of(2026, 10, 5)

    private val existing = Absence("a1", AbsenceCategory.ANNUAL_LEAVE, day, day, "", "")

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { observeAbsences() } returns flowOf(listOf(existing))
        every { observeStats() } returns flowOf(stats)
        every { observeLeave() } returns flowOf(LeaveAndNaspiOverview(leave, null))
        every { observeCompliance() } returns flowOf(
            com.nunziotech.koradest.core.domain.usecase.AbsenceCompliance(
                inService = true,
                current = null,
                issues = emptyList(),
            ),
        )
        every { observeSettings() } returns flowOf(AppSettings())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = AbsencesViewModel(
        observeAbsences,
        observeStats,
        observeLeave,
        observeCompliance,
        observeSettings,
        save,
        delete,
        consent,
    )

    private fun AbsencesViewModel.fillSick() {
        onEvent(AbsencesEvent.AddClicked)
        val form = state.value.editor!!
        onEvent(AbsencesEvent.EditorChanged(form.copy(startDate = day, endDate = day, certificateProtocol = "P1")))
    }

    @Test
    fun exposesAbsencesAndStats() = runTest {
        val model = viewModel()
        assertFalse(model.state.value.loading)
        assertEquals(listOf(existing), model.state.value.absences)
        assertEquals(stats, model.state.value.stats)
    }

    @Test
    fun saveClosesEditorOnSuccess() = runTest {
        coEvery { save(any()) } returns Outcome.Success(Unit)
        val model = viewModel()
        model.fillSick()
        model.onEvent(AbsencesEvent.SaveClicked)
        assertNull(model.state.value.editor)
    }

    @Test
    fun missingDatesAreFlagged() = runTest {
        val model = viewModel()
        model.onEvent(AbsencesEvent.AddClicked)
        model.onEvent(AbsencesEvent.SaveClicked)
        assertEquals(setOf("startDate", "endDate"), model.state.value.invalidFields)
        coVerify(exactly = 0) { save(any()) }
    }

    @Test
    fun missingConsentPromptsAndGrantedConsentRetriesSave() = runTest {
        coEvery { save(any()) } returnsMany listOf(Outcome.Failure(AppError.ConsentMissing), Outcome.Success(Unit))
        coEvery { consent(ConsentType.HEALTH_DATA, true) } returns Outcome.Success(Unit)
        val model = viewModel()
        model.fillSick()
        model.onEvent(AbsencesEvent.SaveClicked)
        assertTrue(model.state.value.consentPrompt)
        model.onEvent(AbsencesEvent.ConsentAnswered(true))
        assertFalse(model.state.value.consentPrompt)
        assertNull(model.state.value.editor)
        coVerify(exactly = 2) { save(any()) }
    }

    @Test
    fun declinedConsentKeepsEditorAndSavesNothing() = runTest {
        coEvery { save(any()) } returns Outcome.Failure(AppError.ConsentMissing)
        val model = viewModel()
        model.fillSick()
        model.onEvent(AbsencesEvent.SaveClicked)
        model.onEvent(AbsencesEvent.ConsentAnswered(false))
        assertNotNull(model.state.value.editor)
        coVerify(exactly = 0) { consent(any(), any()) }
    }

    @Test
    fun deleteRequiresConfirmation() = runTest {
        coEvery { delete("a1") } returns Outcome.Success(Unit)
        val model = viewModel()
        model.onEvent(AbsencesEvent.DeleteRequested(existing))
        coVerify(exactly = 0) { delete(any()) }
        model.onEvent(AbsencesEvent.DeleteConfirmed)
        coVerify(exactly = 1) { delete("a1") }
        assertNull(model.state.value.deleteCandidate)
    }

    @Test
    fun storageFailureIsSurfaced() = runTest {
        coEvery { save(any()) } returns Outcome.Failure(AppError.Storage)
        val model = viewModel()
        model.fillSick()
        model.onEvent(AbsencesEvent.SaveClicked)
        assertEquals(AppError.Storage, model.state.value.failure)
    }
}
