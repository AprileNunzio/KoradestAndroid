package com.nunziotech.koradest.feature.bilancio

import com.nunziotech.koradest.core.domain.calc.BudgetCalculator
import com.nunziotech.koradest.core.domain.usecase.BudgetOverview
import com.nunziotech.koradest.core.domain.usecase.DeleteBudgetEntryUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveBudgetUseCase
import com.nunziotech.koradest.core.domain.usecase.SaveBudgetEntryUseCase
import com.nunziotech.koradest.core.domain.usecase.SaveSalaryConfigUseCase
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.BudgetEntry
import com.nunziotech.koradest.core.model.Outcome
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BudgetViewModelTest {

    private val observe = mockk<ObserveBudgetUseCase>()
    private val saveEntry = mockk<SaveBudgetEntryUseCase>()
    private val deleteEntry = mockk<DeleteBudgetEntryUseCase>()
    private val saveSalary = mockk<SaveSalaryConfigUseCase>()
    private val clock = Clock.fixed(Instant.parse("2026-10-15T10:00:00Z"), ZoneOffset.UTC)

    private val salary = BudgetEntry("s1", LocalDate.of(2026, 10, 27), "Stipendio", 150_000L, BudgetCategory.SALARY, true, "", null)
    private val rent = BudgetEntry("r1", LocalDate.of(2026, 10, 1), "Affitto", 50_000L, BudgetCategory.HOUSING_UTILITIES, true, "", null)
    private val older = BudgetEntry("o1", LocalDate.of(2026, 9, 3), "Spesa", 10_000L, BudgetCategory.GROCERIES, false, "", null)

    private val originalLocale = Locale.getDefault()

    @Before
    fun setUp() {
        Locale.setDefault(Locale.ITALY)
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val entries = listOf(salary, rent, older)
        every { observe() } returns flowOf(BudgetOverview(entries, BudgetCalculator.summarize(entries), null))
    }

    @After
    fun tearDown() {
        Locale.setDefault(originalLocale)
        Dispatchers.resetMain()
    }

    private fun viewModel() = BudgetViewModel(observe, saveEntry, deleteEntry, saveSalary, clock)

    @Test
    fun summarizesCurrentMonthOnly() = runTest {
        val state = viewModel().state.value
        assertEquals(YearMonth.of(2026, 10), state.month)
        assertEquals(2, state.entries.size)
        assertEquals(150_000L, state.summary.incomeCents)
        assertEquals(50_000L, state.summary.expenseCents)
        assertEquals(100_000L, state.summary.balanceCents)
    }

    @Test
    fun switchingMonthReprojectsEntries() = runTest {
        val model = viewModel()
        model.onEvent(BudgetEvent.PreviousMonth)
        assertEquals(YearMonth.of(2026, 9), model.state.value.month)
        assertEquals(listOf(older), model.state.value.entries)
        model.onEvent(BudgetEvent.NextMonth)
        assertEquals(2, model.state.value.entries.size)
    }

    @Test
    fun newEntryDefaultsToTodayInCurrentMonth() = runTest {
        val model = viewModel()
        model.onEvent(BudgetEvent.AddEntry)
        assertEquals(LocalDate.of(2026, 10, 15), model.state.value.entryEditor?.date)
    }

    @Test
    fun invalidAmountIsFlaggedWithoutSaving() = runTest {
        val model = viewModel()
        model.onEvent(BudgetEvent.AddEntry)
        model.onEvent(BudgetEvent.EntryChanged(model.state.value.entryEditor!!.copy(description = "Caffè", amount = "abc")))
        model.onEvent(BudgetEvent.SaveEntry)
        assertEquals(setOf("amountCents"), model.state.value.invalidFields)
        coVerify(exactly = 0) { saveEntry(any()) }
    }

    @Test
    fun savesEntryWithParsedCents() = runTest {
        val saved = mutableListOf<BudgetEntry>()
        coEvery { saveEntry(capture(saved)) } returns Outcome.Success(Unit)
        val model = viewModel()
        model.onEvent(BudgetEvent.AddEntry)
        model.onEvent(BudgetEvent.EntryChanged(model.state.value.entryEditor!!.copy(description = "Caffè", amount = "1,50")))
        model.onEvent(BudgetEvent.SaveEntry)
        assertEquals(150L, saved.single().amountCents)
        assertNull(model.state.value.entryEditor)
    }

    @Test
    fun validationFailureFromDomainMarksField() = runTest {
        coEvery { saveEntry(any()) } returns Outcome.Failure(AppError.Validation("description"))
        val model = viewModel()
        model.onEvent(BudgetEvent.AddEntry)
        model.onEvent(BudgetEvent.EntryChanged(model.state.value.entryEditor!!.copy(amount = "2,00")))
        model.onEvent(BudgetEvent.SaveEntry)
        assertEquals(setOf("description"), model.state.value.invalidFields)
    }

    @Test
    fun deleteNeedsConfirmation() = runTest {
        coEvery { deleteEntry("r1") } returns Outcome.Success(Unit)
        val model = viewModel()
        model.onEvent(BudgetEvent.DeleteRequested(rent))
        coVerify(exactly = 0) { deleteEntry(any()) }
        model.onEvent(BudgetEvent.DeleteConfirmed)
        coVerify(exactly = 1) { deleteEntry("r1") }
    }

    @Test
    fun salaryFormConvertsPercentToBasisPoints() = runTest {
        val form = SalaryForm(grossAnnual = "30000,00", estimatedNetMonthly = "1500,00", loanInstallment = "300,00", tan = "4,50", taeg = "5,10", payDay = "27")
        val config = form.toConfig()!!
        assertEquals(3_000_000L, config.grossAnnualCents)
        assertEquals(450, config.tanBasisPoints)
        assertEquals(510, config.taegBasisPoints)
        assertEquals(120_000L, config.availableNetMonthlyCents)
    }
}
