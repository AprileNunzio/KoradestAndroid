package com.nunziotech.koradest.feature.scuola

import com.nunziotech.koradest.core.domain.usecase.ObserveSchoolProfileUseCase
import com.nunziotech.koradest.core.domain.usecase.SaveSchoolProfileUseCase
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.SchoolProfile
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SchoolViewModelTest {

    private val observe = mockk<ObserveSchoolProfileUseCase>()
    private val save = mockk<SaveSchoolProfileUseCase>()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { observe() } returns flowOf(null)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = SchoolViewModel(observe, save)

    private fun validForm() = SchoolForm(
        schoolName = "IC Test",
        mechanographicCode = "rmic8ab001",
        city = "Roma",
        province = "rm",
        serviceStart = LocalDate.of(2026, 9, 14),
    )

    @Test
    fun loadsEmptyFormWhenNoProfileExists() = runTest {
        val model = viewModel()
        assertFalse(model.state.value.loading)
        assertEquals(SchoolForm(), model.state.value.form)
    }

    @Test
    fun savesNormalizedProfile() = runTest {
        val slot = mutableListOf<SchoolProfile>()
        coEvery { save(capture(slot)) } returns Outcome.Success(Unit)
        val model = viewModel()
        model.onEvent(SchoolEvent.FormChanged(validForm()))
        model.onEvent(SchoolEvent.Save)
        assertTrue(model.state.value.saved)
        assertEquals("RMIC8AB001", slot.single().mechanographicCode)
        assertEquals("RM", slot.single().province)
    }

    @Test
    fun missingServiceStartIsFlaggedWithoutCallingUseCase() = runTest {
        val model = viewModel()
        model.onEvent(SchoolEvent.FormChanged(validForm().copy(serviceStart = null)))
        model.onEvent(SchoolEvent.Save)
        assertEquals(setOf("serviceStart"), model.state.value.invalidFields)
        coVerify(exactly = 0) { save(any()) }
    }

    @Test
    fun validationFailureMarksField() = runTest {
        coEvery { save(any()) } returns Outcome.Failure(AppError.Validation("mechanographicCode"))
        val model = viewModel()
        model.onEvent(SchoolEvent.FormChanged(validForm()))
        model.onEvent(SchoolEvent.Save)
        assertEquals(setOf("mechanographicCode"), model.state.value.invalidFields)
        assertFalse(model.state.value.saved)
        model.onEvent(SchoolEvent.FormChanged(validForm().copy(mechanographicCode = "RMIC8AB002")))
        assertTrue(model.state.value.invalidFields.isEmpty())
    }

    @Test
    fun feedbackShownClearsTransientState() = runTest {
        coEvery { save(any()) } returns Outcome.Failure(AppError.Storage)
        val model = viewModel()
        model.onEvent(SchoolEvent.FormChanged(validForm()))
        model.onEvent(SchoolEvent.Save)
        assertEquals(AppError.Storage, model.state.value.failure)
        model.onEvent(SchoolEvent.FeedbackShown)
        assertNull(model.state.value.failure)
    }
}
