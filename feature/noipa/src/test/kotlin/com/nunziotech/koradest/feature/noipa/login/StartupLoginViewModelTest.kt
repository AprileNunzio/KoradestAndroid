package com.nunziotech.koradest.feature.noipa.login

import com.nunziotech.koradest.core.domain.calc.ExternalSignInGuard
import com.nunziotech.koradest.core.domain.repository.SessionState
import com.nunziotech.koradest.core.domain.usecase.CaptureNoipaSessionUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveConsentsUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveNoipaArchiveUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveNoipaSessionUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveNoipaUseCase
import com.nunziotech.koradest.core.domain.usecase.SetConsentUseCase
import com.nunziotech.koradest.core.domain.usecase.SyncNoipaUseCase
import com.nunziotech.koradest.core.model.ConsentRecord
import com.nunziotech.koradest.core.model.ConsentType
import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.model.NoipaSnapshot
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.feature.noipa.LoginProvider
import com.nunziotech.koradest.feature.noipa.NoipaPane
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StartupLoginViewModelTest {

    private val snapshot = MutableStateFlow(NoipaSnapshot(null, emptyList(), emptyList(), emptyList()))
    private val archive = MutableStateFlow(NoipaArchive())
    private val session = MutableStateFlow<SessionState>(SessionState.SignedOut)
    private val consents = MutableStateFlow<List<ConsentRecord>>(emptyList())
    private val captureSession = mockk<CaptureNoipaSessionUseCase>()
    private val backgroundSync = mockk<com.nunziotech.koradest.core.domain.usecase.NoipaBackgroundSyncCoordinator>()
    private val setConsent = mockk<SetConsentUseCase>()
    private val clock = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(): StartupLoginViewModel {
        val observeNoipa = mockk<ObserveNoipaUseCase>().also { every { it() } returns snapshot }
        val observeArchive = mockk<ObserveNoipaArchiveUseCase>().also { every { it() } returns archive }
        val observeSession = mockk<ObserveNoipaSessionUseCase>().also { every { it() } returns session }
        val observeConsents = mockk<ObserveConsentsUseCase>().also { every { it() } returns consents }
        return StartupLoginViewModel(
            observeNoipa = observeNoipa,
            observeArchive = observeArchive,
            observeSession = observeSession,
            observeConsents = observeConsents,
            captureSession = captureSession,
            backgroundSync = backgroundSync,
            setConsent = setConsent,
            externalSignIn = ExternalSignInGuard(clock),
        )
    }

    @Test
    fun continueWithoutLoginWorksBothOnFreshInstallAndWithCachedData() = runTest {
        val freshModel = viewModel()
        assertFalse(freshModel.state.value.hasCachedData)
        freshModel.onEvent(StartupLoginEvent.ContinueWithoutLogin)
        assertTrue(freshModel.state.value.readyToProceed)

        archive.value = NoipaArchive(syncedAt = Instant.parse("2026-11-30T08:00:00Z"))
        val cachedModel = viewModel()
        assertTrue(cachedModel.state.value.hasCachedData)
        cachedModel.onEvent(StartupLoginEvent.ContinueWithoutLogin)
        assertTrue(cachedModel.state.value.readyToProceed)
    }

    @Test
    fun spidLoginCapturesStartsBackgroundSyncAndProceedsAfterInitialData() = runTest {
        consents.value = listOf(ConsentRecord(ConsentType.PAYROLL_SYNC, true, Instant.EPOCH, 1))
        coEvery { captureSession() } returns Outcome.Success(Unit)
        coEvery { backgroundSync.startAndAwaitInitialData(any()) } returns Unit

        val model = viewModel()
        model.onEvent(StartupLoginEvent.ProviderClicked(LoginProvider.SPID))
        assertEquals(NoipaPane.LOGIN, model.state.value.pane)

        model.onEvent(StartupLoginEvent.LoginCompleted)
        assertTrue(model.state.value.readyToProceed)
        assertTrue(model.state.value.hasCachedData)
    }
}
