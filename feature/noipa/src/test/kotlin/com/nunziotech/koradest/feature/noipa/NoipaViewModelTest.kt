package com.nunziotech.koradest.feature.noipa

import com.nunziotech.koradest.core.domain.repository.SessionState
import com.nunziotech.koradest.core.domain.usecase.CaptureNoipaSessionUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveConsentsUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveNoipaSessionUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveNoipaUseCase
import com.nunziotech.koradest.core.domain.usecase.SetConsentUseCase
import com.nunziotech.koradest.core.domain.usecase.SignOutNoipaUseCase
import com.nunziotech.koradest.core.domain.usecase.SyncNoipaUseCase
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.ConsentRecord
import com.nunziotech.koradest.core.model.ConsentType
import com.nunziotech.koradest.core.model.NoipaSnapshot
import com.nunziotech.koradest.core.model.Outcome
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.time.Instant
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NoipaViewModelTest {

    private val capture = mockk<CaptureNoipaSessionUseCase>()
    private val sync = mockk<SyncNoipaUseCase>()
    private val signOut = mockk<SignOutNoipaUseCase>()
    private val setConsent = mockk<SetConsentUseCase>()
    private val consents = MutableStateFlow(emptyList<ConsentRecord>())
    private val session = MutableStateFlow<SessionState>(SessionState.SignedOut)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(): NoipaViewModel {
        val observeNoipa = mockk<ObserveNoipaUseCase>()
        every { observeNoipa() } returns flowOf(NoipaSnapshot(null, emptyList(), emptyList(), emptyList()))
        val observeSession = mockk<ObserveNoipaSessionUseCase>()
        every { observeSession() } returns session
        val observeConsents = mockk<ObserveConsentsUseCase>()
        every { observeConsents() } returns consents
        return NoipaViewModel(observeNoipa, observeSession, observeConsents, capture, sync, signOut, setConsent)
    }

    private fun grant() {
        consents.value = listOf(ConsentRecord(ConsentType.PAYROLL_SYNC, true, Instant.EPOCH, 1))
    }

    @Test
    fun loginWithoutConsentAsksForConsentFirst() = runTest {
        val model = viewModel()
        model.onEvent(NoipaEvent.LoginClicked(LoginProvider.SPID))
        assertEquals(PendingAction.LOGIN, model.state.value.consentPrompt)
        assertEquals(NoipaPane.HUB, model.state.value.pane)
    }

    @Test
    fun grantedConsentOpensLoginPane() = runTest {
        coEvery { setConsent(ConsentType.PAYROLL_SYNC, true) } returns Outcome.Success(Unit)
        val model = viewModel()
        model.onEvent(NoipaEvent.LoginClicked(LoginProvider.SPID))
        model.onEvent(NoipaEvent.ConsentAnswered(true))
        assertEquals(NoipaPane.LOGIN, model.state.value.pane)
    }

    @Test
    fun declinedConsentChangesNothing() = runTest {
        val model = viewModel()
        model.onEvent(NoipaEvent.LoginClicked(LoginProvider.SPID))
        model.onEvent(NoipaEvent.ConsentAnswered(false))
        assertEquals(NoipaPane.HUB, model.state.value.pane)
        coVerify(exactly = 0) { setConsent(any(), any()) }
    }

    @Test
    fun completedLoginCapturesSessionAndSyncs() = runTest {
        grant()
        coEvery { capture() } returns Outcome.Success(Unit)
        coEvery { sync() } returns Outcome.Success(Unit)
        val model = viewModel()
        model.onEvent(NoipaEvent.LoginClicked(LoginProvider.SPID))
        assertEquals(NoipaPane.LOGIN, model.state.value.pane)
        model.onEvent(NoipaEvent.LoginCompleted)
        assertEquals(NoipaPane.HUB, model.state.value.pane)
        assertTrue(model.state.value.syncedNotice)
        assertFalse(model.state.value.busy)
        coVerify(exactly = 1) { sync() }
    }

    @Test
    fun missingSessionCookieKeepsLoginPaneWithError() = runTest {
        grant()
        coEvery { capture() } returns Outcome.Failure(AppError.Unauthorized)
        val model = viewModel()
        model.onEvent(NoipaEvent.LoginClicked(LoginProvider.SPID))
        model.onEvent(NoipaEvent.LoginCompleted)
        assertEquals(NoipaPane.LOGIN, model.state.value.pane)
        assertEquals(AppError.Unauthorized, model.state.value.failure)
        assertFalse(model.state.value.busy)
    }

    @Test
    fun automaticDetectionStaysSilentUntilTheSessionIsValid() = runTest {
        grant()
        coEvery { capture() } returns Outcome.Failure(AppError.Unauthorized)
        val model = viewModel()
        model.onEvent(NoipaEvent.LoginClicked(LoginProvider.CIE))
        model.onEvent(NoipaEvent.LoginPageReached)
        assertEquals(NoipaPane.LOGIN, model.state.value.pane)
        assertEquals(LoginProvider.CIE, model.state.value.provider)
        assertNull(model.state.value.failure)
    }

    @Test
    fun onlyProtectedNoipaPagesCountAsSignedIn() {
        assertTrue(isSignedInPage("https://noipa.mef.gov.it/spa/#!/"))
        assertTrue(isSignedInPage("https://noipa.mef.gov.it/mobilespid"))
        assertFalse(isSignedInPage("https://noipa.mef.gov.it/cl/web/guest/home"))
        assertFalse(isSignedInPage("https://accessnoipa.mef.gov.it/nl/login/spid"))
        assertFalse(isSignedInPage("http://noipa.mef.gov.it/spa/"))
        assertFalse(isSignedInPage("https://noipa.mef.gov.it.example.org/spa/"))
        assertFalse(isSignedInPage(null))
    }

    @Test
    fun syncFailureIsSurfaced() = runTest {
        grant()
        coEvery { sync() } returns Outcome.Failure(AppError.Network)
        val model = viewModel()
        model.onEvent(NoipaEvent.SyncClicked)
        assertEquals(AppError.Network, model.state.value.failure)
        assertFalse(model.state.value.busy)
    }

    @Test
    fun signOutNeedsConfirmation() = runTest {
        coEvery { signOut() } returns Outcome.Success(Unit)
        val model = viewModel()
        model.onEvent(NoipaEvent.SignOutClicked)
        coVerify(exactly = 0) { signOut() }
        model.onEvent(NoipaEvent.SignOutConfirmed)
        coVerify(exactly = 1) { signOut() }
        assertFalse(model.state.value.signOutPrompt)
    }
}
