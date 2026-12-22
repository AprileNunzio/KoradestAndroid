package com.nunziotech.koradest

import com.nunziotech.koradest.core.domain.calc.ExternalSignInGuard
import com.nunziotech.koradest.core.domain.usecase.ApplyRetentionUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveOnboardingUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveSettingsUseCase
import com.nunziotech.koradest.core.model.AppSettings
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.lock.AuthAvailability
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.time.Clock
import java.time.Duration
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
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    private val settings = MutableStateFlow(AppSettings())
    private val onboarding = MutableStateFlow(true)
    private val retention = mockk<ApplyRetentionUseCase>()
    private var available = true
    private var now = Instant.parse("2026-11-25T10:00:00Z")
    private val clock = object : Clock() {
        override fun getZone() = ZoneOffset.UTC
        override fun withZone(zone: java.time.ZoneId) = this
        override fun instant(): Instant = now
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        coEvery { retention() } returns Outcome.Success(0)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private val guard by lazy { ExternalSignInGuard(clock) }

    private fun viewModel(
        savedStateHandle: androidx.lifecycle.SavedStateHandle = androidx.lifecycle.SavedStateHandle(),
    ): MainViewModel {
        val observeSettings = mockk<ObserveSettingsUseCase>()
        every { observeSettings() } returns settings
        val observeOnboarding = mockk<ObserveOnboardingUseCase>()
        every { observeOnboarding() } returns onboarding
        val observeSyncProgress = mockk<com.nunziotech.koradest.core.domain.usecase.ObserveNoipaSyncProgressUseCase>()
        every { observeSyncProgress() } returns MutableStateFlow(com.nunziotech.koradest.core.model.NoipaSyncProgress())
        val profileApi = mockk<com.nunziotech.koradest.module.profile.ProfileApi>()
        every { profileApi.observe() } returns MutableStateFlow(com.nunziotech.koradest.module.profile.PersonalProfile())
        val noipaRepo = mockk<com.nunziotech.koradest.core.domain.repository.NoipaRepository>()
        every { noipaRepo.observeArchive() } returns MutableStateFlow(com.nunziotech.koradest.core.model.NoipaArchive())
        return MainViewModel(
            observeSettings,
            observeOnboarding,
            observeSyncProgress,
            profileApi,
            noipaRepo,
            retention,
            AuthAvailability { available },
            guard,
            clock,
            savedStateHandle,
        )
    }

    @Test
    fun incompleteOnboardingShowsOnboarding() = runTest {
        onboarding.value = false
        assertEquals(GateState.Onboarding, viewModel().gate.value)
    }

    @Test
    fun coldStartIsLockedWhenLockEnabledAndAvailable() = runTest {
        assertEquals(GateState.Locked, viewModel().gate.value)
    }

    @Test
    fun unlockShowsStartupLoginThenProceedOpensTheApp() = runTest {
        val model = viewModel()
        model.onUnlocked()
        assertEquals(GateState.Login, model.gate.value)
        model.onLoginProceed()
        assertEquals(GateState.Open, model.gate.value)
    }

    @Test
    fun lockDisabledOrUnavailableShowsStartupLoginDirectly() = runTest {
        settings.value = AppSettings(biometricLockEnabled = false)
        assertEquals(GateState.Login, viewModel().gate.value)
        settings.value = AppSettings()
        available = false
        assertEquals(GateState.Login, viewModel().gate.value)
    }

    @Test
    fun relocksOnlyAfterTimeoutInBackground() = runTest {
        val model = viewModel()
        model.onUnlocked()
        model.onLoginProceed()
        model.onBackgrounded()
        now = now.plus(Duration.ofSeconds(10))
        model.onForegrounded()
        assertEquals(GateState.Open, model.gate.value)
        model.onBackgrounded()
        now = now.plus(Duration.ofSeconds(31))
        model.onForegrounded()
        assertEquals(GateState.Locked, model.gate.value)
    }

    @Test
    fun returningFromExternalSignInDoesNotLockOnlyOnceAndWithinTheWindow() = runTest {
        val model = viewModel()
        model.onUnlocked()
        model.onLoginProceed()
        guard.begin()
        model.onBackgrounded()
        now = now.plus(Duration.ofMinutes(2))
        model.onForegrounded()
        assertEquals(GateState.Open, model.gate.value)
        model.onBackgrounded()
        now = now.plus(Duration.ofMinutes(2))
        model.onForegrounded()
        assertEquals(GateState.Locked, model.gate.value)
        model.onUnlocked()
        guard.begin()
        model.onBackgrounded()
        now = now.plus(Duration.ofMinutes(6))
        model.onForegrounded()
        assertEquals(GateState.Locked, model.gate.value)
    }

    @Test
    fun retentionRunsOnceWhenAppOpens() = runTest {
        val model = viewModel()
        coVerify(exactly = 0) { retention() }
        model.onUnlocked()
        coVerify(exactly = 0) { retention() }
        model.onLoginProceed()
        coVerify(exactly = 1) { retention() }
    }

    @Test
    fun finishingOnboardingMovesToStartupLogin() = runTest {
        onboarding.value = false
        val model = viewModel()
        onboarding.value = true
        model.onOnboardingFinished()
        assertEquals(GateState.Login, model.gate.value)
    }

    @Test
    fun pendingShortcutSurvivesRecreationViaSavedStateHandle() = runTest {
        val handle = androidx.lifecycle.SavedStateHandle()
        val first = viewModel(handle)
        first.onShortcutReceived(com.nunziotech.koradest.feature.home.HomeShortcut.BUDGET)
        assertEquals(com.nunziotech.koradest.feature.home.HomeShortcut.BUDGET, first.pendingShortcut.value)

        val recreated = viewModel(handle)
        assertEquals(com.nunziotech.koradest.feature.home.HomeShortcut.BUDGET, recreated.pendingShortcut.value)

        recreated.onShortcutConsumed()
        assertEquals(null, recreated.pendingShortcut.value)
    }

    @Test
    fun authenticationFailureIsExposedAndClearedOnRetryOrUnlock() = runTest {
        val model = viewModel()
        val failure = com.nunziotech.koradest.lock.AuthFailure(cancelled = false, message = "Too many attempts")
        model.onAuthenticationFailed(failure)
        assertEquals(failure, model.authFailure.value)

        model.onAuthenticationStarted()
        assertEquals(null, model.authFailure.value)

        model.onAuthenticationFailed(com.nunziotech.koradest.lock.AuthFailure(cancelled = true))
        model.onUnlocked()
        assertEquals(null, model.authFailure.value)
    }
}
