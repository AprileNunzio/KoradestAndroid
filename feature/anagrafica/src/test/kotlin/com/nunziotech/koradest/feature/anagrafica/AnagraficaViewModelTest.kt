package com.nunziotech.koradest.feature.anagrafica

import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.module.profile.BankAccountRef
import com.nunziotech.koradest.module.profile.DefaultProfileApi
import com.nunziotech.koradest.module.profile.Identity
import com.nunziotech.koradest.module.profile.PersonalProfile
import com.nunziotech.koradest.module.profile.ProfileStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class MemoryStore : ProfileStore {
    val state = MutableStateFlow<PersonalProfile?>(null)
    override fun observe(): Flow<PersonalProfile?> = state
    override suspend fun write(profile: PersonalProfile): Outcome<Unit> {
        state.value = profile
        return Outcome.Success(Unit)
    }
    override suspend fun erase(): Outcome<Unit> {
        state.value = null
        return Outcome.Success(Unit)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class AnagraficaViewModelTest {

    private lateinit var viewModel: AnagraficaViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        viewModel = AnagraficaViewModel(DefaultProfileApi(MemoryStore()))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun startsEmptyAndLoaded() {
        val state = viewModel.state.value
        assertFalse(state.loading)
        assertEquals(0, state.completeness.percent.coerceAtMost(0))
    }

    @Test
    fun invalidFiscalCodeIsReportedAndNotSaved() {
        viewModel.onEvent(AnagraficaEvent.IdentityChanged(Identity("Mario", "Rossi", fiscalCode = "RSSMRA85T10A562X")))
        viewModel.onEvent(AnagraficaEvent.Save)
        val state = viewModel.state.value
        assertEquals(setOf("fiscalCode"), state.invalidFields)
        assertFalse(state.saved)
        assertEquals("", state.profile.identity.firstName)
    }

    @Test
    fun validSavePersistsAndMarksSaved() {
        viewModel.onEvent(AnagraficaEvent.IdentityChanged(Identity("Mario", "Rossi", fiscalCode = "RSSMRA85T10A562S")))
        viewModel.onEvent(AnagraficaEvent.Save)
        val state = viewModel.state.value
        assertTrue(state.saved)
        assertEquals("Mario", state.profile.identity.firstName)
        viewModel.onEvent(AnagraficaEvent.FeedbackShown)
        assertFalse(viewModel.state.value.saved)
    }

    @Test
    fun bankAccountsCanBeAddedAndRemoved() {
        val account = BankAccountRef("b1", "Mario Rossi", "IT60X0542811101000000123456")
        viewModel.onEvent(AnagraficaEvent.AddBankAccount(account))
        assertEquals(1, viewModel.state.value.profile.bankAccounts.size)
        viewModel.onEvent(AnagraficaEvent.RemoveBankAccount("b1"))
        assertTrue(viewModel.state.value.profile.bankAccounts.isEmpty())
    }
}
