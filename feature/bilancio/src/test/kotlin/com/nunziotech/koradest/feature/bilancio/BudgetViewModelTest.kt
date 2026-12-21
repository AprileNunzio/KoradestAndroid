package com.nunziotech.koradest.feature.bilancio

import com.nunziotech.koradest.core.domain.usecase.DeleteBudgetEntryUseCase
import com.nunziotech.koradest.core.domain.usecase.DeletePlannedItemUseCase
import com.nunziotech.koradest.core.domain.usecase.FamilyBudgetData
import com.nunziotech.koradest.core.domain.usecase.ObserveFamilyBudgetUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveSettingsUseCase
import com.nunziotech.koradest.core.domain.usecase.SaveBudgetEntryUseCase
import com.nunziotech.koradest.core.domain.usecase.SavePlannedItemUseCase
import com.nunziotech.koradest.core.domain.usecase.SetNoipaIncomeUseCase
import com.nunziotech.koradest.core.domain.usecase.SetSpendingLimitUseCase
import com.nunziotech.koradest.core.domain.usecase.UpdateSettingsUseCase
import com.nunziotech.koradest.core.domain.usecase.WalletItem
import com.nunziotech.koradest.core.domain.usecase.DeleteWalletItemUseCase
import com.nunziotech.koradest.core.domain.usecase.SaveWalletItemUseCase
import com.nunziotech.koradest.core.domain.usecase.SetEntrySourceUseCase
import com.nunziotech.koradest.core.domain.usecase.SettleDueUseCase
import com.nunziotech.koradest.core.model.AppSettings
import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.BudgetEntry
import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.Frequency
import com.nunziotech.koradest.core.model.MovementType
import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.model.NoipaSnapshot
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.PlannedItem
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BudgetViewModelTest {

    private val saveEntry = mockk<SaveBudgetEntryUseCase>()
    private val savePlanned = mockk<SavePlannedItemUseCase>()
    private val clock = Clock.fixed(Instant.parse("2026-11-20T10:00:00Z"), ZoneOffset.UTC)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private val setSource = mockk<SetEntrySourceUseCase> {
        coEvery { this@mockk.invoke(any(), any()) } returns Outcome.Success(Unit)
    }

    private fun viewModel(): BudgetViewModel {
        val observe = mockk<ObserveFamilyBudgetUseCase>()
        every { observe() } returns flowOf(
            FamilyBudgetData(
                emptyList(), FamilyPlan(), NoipaSnapshot(null, emptyList(), emptyList(), emptyList()), NoipaArchive(),
            ),
        )
        val settings = MutableStateFlow(AppSettings())
        val observeSettings = mockk<ObserveSettingsUseCase>().also { every { it() } returns settings }
        val updateSettings = mockk<UpdateSettingsUseCase>().also {
            coEvery { it(any()) } answers {
                settings.value = firstArg<(AppSettings) -> AppSettings>()(settings.value)
                Outcome.Success(Unit)
            }
        }
        val coordinator = mockk<com.nunziotech.koradest.feature.bilancio.household.BudgetHouseholdCoordinator>(relaxed = true).also {
            every { it.observeSync() } returns flowOf(com.nunziotech.koradest.core.domain.repository.HouseholdSyncState())
            every { it.handle(any(), any(), any(), any()) } returns false
            coEvery { it.setEntryAttribution.set(any(), any()) } returns Outcome.Success(Unit)
            coEvery { it.setEntryAttribution.markDeleted(any()) } returns Outcome.Success(Unit)
        }
        return BudgetViewModel(
            observe, observeSettings, updateSettings, saveEntry, mockk<DeleteBudgetEntryUseCase>(), savePlanned, mockk<DeletePlannedItemUseCase>(),
            mockk<SettleDueUseCase>(), mockk<SaveWalletItemUseCase>(), mockk<DeleteWalletItemUseCase>(), setSource,
            mockk<SetSpendingLimitUseCase>(), mockk<SetNoipaIncomeUseCase>(), coordinator, BudgetCsvSource { null }, clock, kotlinx.coroutines.Dispatchers.Unconfined,
        )
    }

    private fun BudgetViewModel.type(keys: String) {
        keys.forEach { key -> onEvent(BudgetEvent.DraftChanged(state.value.draft!!.press(key))) }
    }

    private fun BudgetViewModel.choose(category: BudgetCategory, frequency: Frequency = Frequency.ONCE) {
        onEvent(BudgetEvent.DraftChanged(state.value.draft!!.copy(category = category, frequency = frequency)))
    }

    @Test
    fun keypadBuildsExactCentsAndLimitsDecimals() = runTest {
        val model = viewModel()
        model.onEvent(BudgetEvent.NewEntry(MovementType.EXPENSE))
        model.type("12,505")
        assertEquals("12,50", model.state.value.draft!!.amount)
        assertEquals(1_250L, model.state.value.draft!!.amountCents)
        model.type("<<<,")
        assertEquals("12,", model.state.value.draft!!.amount)
        assertFalse(model.state.value.draft!!.isReady)
    }

    @Test
    fun savingAOneOffExpenseClosesTheForm() = runTest {
        val saved = slot<BudgetEntry>()
        coEvery { saveEntry(capture(saved)) } returns Outcome.Success(Unit)
        val model = viewModel()
        model.onEvent(BudgetEvent.NewEntry(MovementType.EXPENSE))
        model.type("20")
        model.choose(BudgetCategory.GROCERIES)
        model.onEvent(BudgetEvent.SaveDraft)
        assertEquals(2_000L, saved.captured.amountCents)
        assertEquals(LocalDate.of(2026, 11, 20), saved.captured.date)
        assertNull(model.state.value.draft)
        assertEquals(BudgetNotice.SAVED, model.state.value.notice)
    }

    @Test
    fun repeatingExpenseIsNeverAutoPaidAndStartsFromTheChosenDate() = runTest {
        val planned = slot<PlannedItem>()
        coEvery { saveEntry(any()) } returns Outcome.Success(Unit)
        coEvery { savePlanned(capture(planned)) } returns Outcome.Success(Unit)
        val model = viewModel()
        model.onEvent(BudgetEvent.NewEntry(MovementType.EXPENSE))
        model.type("500")
        model.choose(BudgetCategory.RENT_MORTGAGE, Frequency.MONTHLY)
        model.onEvent(BudgetEvent.SaveDraft)
        coVerify(exactly = 0) { saveEntry(any()) }
        assertEquals(LocalDate.of(2026, 11, 20), planned.captured.nextDue)
        assertEquals(0, planned.captured.settled)
    }

    @Test
    fun accountFormParsesItalianAmounts() {
        val form = WalletForm.blank("a", FormKind.ACCOUNT, FamilyPlan(), LocalDate.of(2026, 11, 20))
            .with(Field.NAME, "Conto")
            .with(Field.OPENING, "1.234,5")
        val item = form.toItem(FamilyPlan(), LocalDate.of(2026, 11, 20)) as WalletItem.OfAccount
        assertEquals(123_450L, item.account.openingCents)
        assertEquals(true, item.account.receivesNoipa)
        assertNull(form.with(Field.OPENING, "abc").toItem(FamilyPlan(), LocalDate.of(2026, 11, 20)))
    }

    @Test
    fun incompleteDraftIsNotSaved() = runTest {
        val model = viewModel()
        model.onEvent(BudgetEvent.NewEntry(MovementType.INCOME))
        model.onEvent(BudgetEvent.SaveDraft)
        coVerify(exactly = 0) { saveEntry(any()) }
    }

    @Test
    fun togglesAmountsVisibility() = runTest {
        val model = viewModel()
        assertFalse(model.state.value.amountsHidden)
        model.onEvent(BudgetEvent.AmountsToggled)
        assertEquals(true, model.state.value.amountsHidden)
        model.onEvent(BudgetEvent.AmountsToggled)
        assertFalse(model.state.value.amountsHidden)
    }

    @Test
    fun savingsAccountDefaultsToExcludedFromMonthlyBudgetUntilFlagged() {
        val today = LocalDate.of(2026, 11, 20)
        val form = WalletForm.blank("sav", FormKind.ACCOUNT, FamilyPlan(), today)
            .with(Field.NAME, "Conto Deposito")
            .with(Field.ACCOUNT_TYPE, com.nunziotech.koradest.core.model.AccountKind.SAVINGS.name)
            .with(Field.OPENING, "5000")
        val excluded = form.toItem(FamilyPlan(), today) as WalletItem.OfAccount
        assertFalse(excluded.account.countsInMonthlyBudget)

        val included = form.with(Field.INCLUDE_IN_BUDGET, "true").toItem(FamilyPlan(), today) as WalletItem.OfAccount
        assertEquals(true, included.account.countsInMonthlyBudget)
    }
}
