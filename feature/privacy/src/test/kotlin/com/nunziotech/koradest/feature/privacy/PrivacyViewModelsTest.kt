package com.nunziotech.koradest.feature.privacy

import com.nunziotech.koradest.core.domain.usecase.ApplyRetentionUseCase
import com.nunziotech.koradest.core.domain.usecase.CompleteOnboardingUseCase
import com.nunziotech.koradest.core.domain.usecase.EraseAllDataUseCase
import com.nunziotech.koradest.core.domain.usecase.ExportDataUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveConsentsUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveSettingsUseCase
import com.nunziotech.koradest.core.domain.usecase.RecordAuditUseCase
import com.nunziotech.koradest.core.domain.usecase.SetConsentUseCase
import com.nunziotech.koradest.core.domain.usecase.UpdateSettingsUseCase
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.AppSettings
import com.nunziotech.koradest.core.model.AuditAction
import com.nunziotech.koradest.core.model.ConsentRecord
import com.nunziotech.koradest.core.model.ConsentType
import com.nunziotech.koradest.core.model.ExportFormat
import com.nunziotech.koradest.core.model.Outcome
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.io.ByteArrayOutputStream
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PrivacyViewModelsTest {

    private val setConsent = mockk<SetConsentUseCase>()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun onboardingRequiresAcknowledgementBeforeContinuing() = runTest {
        val complete = mockk<CompleteOnboardingUseCase>()
        coEvery { complete() } returns Outcome.Success(Unit)
        coEvery { setConsent(any(), any()) } returns Outcome.Success(Unit)
        val model = OnboardingViewModel(setConsent, complete)
        model.onEvent(OnboardingEvent.Continue)
        assertFalse(model.state.value.completed)
        coVerify(exactly = 0) { complete() }
    }

    @Test
    fun onboardingStoresBothConsentsExplicitlyAndCompletes() = runTest {
        val complete = mockk<CompleteOnboardingUseCase>()
        coEvery { complete() } returns Outcome.Success(Unit)
        coEvery { setConsent(any(), any()) } returns Outcome.Success(Unit)
        val model = OnboardingViewModel(setConsent, complete)
        model.onEvent(OnboardingEvent.HealthConsentChanged(true))
        model.onEvent(OnboardingEvent.NoticeAcknowledged(true))
        model.onEvent(OnboardingEvent.Continue)
        assertTrue(model.state.value.completed)
        coVerify { setConsent(ConsentType.PAYROLL_SYNC, false) }
        coVerify { setConsent(ConsentType.HEALTH_DATA, true) }
    }

    @Test
    fun onboardingStopsOnConsentFailure() = runTest {
        val complete = mockk<CompleteOnboardingUseCase>()
        coEvery { setConsent(any(), any()) } returns Outcome.Failure(AppError.Storage)
        val model = OnboardingViewModel(setConsent, complete)
        model.onEvent(OnboardingEvent.NoticeAcknowledged(true))
        model.onEvent(OnboardingEvent.Continue)
        assertEquals(AppError.Storage, model.state.value.failure)
        assertFalse(model.state.value.completed)
        coVerify(exactly = 0) { complete() }
    }

    private class SettingsHarness {
        val settings = MutableStateFlow(AppSettings())
        val consents = MutableStateFlow(emptyList<ConsentRecord>())
        val audit = mutableListOf<Pair<AuditAction, String>>()
        val setConsent = mockk<SetConsentUseCase>()
        val applyRetention = mockk<ApplyRetentionUseCase>()
        val model: PrivacySettingsViewModel

        init {
            val observeSettings = mockk<ObserveSettingsUseCase>()
            every { observeSettings() } returns settings
            val observeConsents = mockk<ObserveConsentsUseCase>()
            every { observeConsents() } returns consents
            val update = mockk<UpdateSettingsUseCase>()
            coEvery { update(any()) } coAnswers {
                val transform = firstArg<(AppSettings) -> AppSettings>()
                settings.value = transform(settings.value)
                Outcome.Success(Unit)
            }
            coEvery { applyRetention() } returns Outcome.Success(0)
            coEvery { setConsent(any(), any()) } returns Outcome.Success(Unit)
            val record = mockk<RecordAuditUseCase>()
            coEvery { record(any(), any()) } coAnswers { audit += firstArg<AuditAction>() to secondArg<String>() }
            model = PrivacySettingsViewModel(observeSettings, observeConsents, update, setConsent, applyRetention, record)
        }
    }

    @Test
    fun settingsChangesArePersistedAndLockChangesAreAudited() = runTest {
        val harness = SettingsHarness()
        harness.model.onEvent(PrivacySettingsEvent.BiometricLockChanged(false))
        harness.model.onEvent(PrivacySettingsEvent.LockTimeoutSelected(300))
        harness.model.onEvent(PrivacySettingsEvent.HighContrastChanged(true))
        assertFalse(harness.model.state.value.settings.biometricLockEnabled)
        assertEquals(300, harness.model.state.value.settings.lockTimeoutSeconds)
        assertTrue(harness.model.state.value.settings.highContrast)
        assertEquals(listOf(AuditAction.APP_LOCK_DISABLED to "app_lock"), harness.audit)
    }

    @Test
    fun retentionChangeAppliesPurgeImmediately() = runTest {
        val harness = SettingsHarness()
        harness.model.onEvent(PrivacySettingsEvent.RetentionSelected(3))
        assertEquals(3, harness.model.state.value.settings.retention.years)
        coVerify(exactly = 1) { harness.applyRetention() }
    }

    @Test
    fun revokingConsentNeedsConfirmationGrantingDoesNot() = runTest {
        val harness = SettingsHarness()
        harness.model.onEvent(PrivacySettingsEvent.ConsentChanged(ConsentType.HEALTH_DATA, true))
        coVerify(exactly = 1) { harness.setConsent(ConsentType.HEALTH_DATA, true) }
        harness.model.onEvent(PrivacySettingsEvent.ConsentChanged(ConsentType.HEALTH_DATA, false))
        assertEquals(ConsentType.HEALTH_DATA, harness.model.state.value.pendingRevoke)
        coVerify(exactly = 0) { harness.setConsent(ConsentType.HEALTH_DATA, false) }
        harness.model.onEvent(PrivacySettingsEvent.RevokeConfirmed)
        coVerify(exactly = 1) { harness.setConsent(ConsentType.HEALTH_DATA, false) }
        assertNull(harness.model.state.value.pendingRevoke)
    }

    private fun exportModel(sink: ByteArrayOutputStream?, export: ExportDataUseCase): ExportViewModel =
        ExportViewModel(export, { sink }, Clock.fixed(Instant.parse("2026-11-25T10:00:00Z"), ZoneOffset.UTC))

    @Test
    fun exportValidatesPassphraseAndConfirmation() = runTest {
        val model = exportModel(ByteArrayOutputStream(), mockk())
        model.onEvent(ExportEvent.PassphraseChanged("corta"))
        model.onEvent(ExportEvent.ConfirmationChanged("diversa"))
        model.onEvent(ExportEvent.ExportClicked)
        assertEquals(setOf("passphrase", "confirmation"), model.state.value.invalidFields)
        assertNull(model.state.value.awaitingDestination)
    }

    @Test
    fun exportAsksForDestinationClearsFieldsThenExports() = runTest {
        val export = mockk<ExportDataUseCase>()
        val received = mutableListOf<String>()
        coEvery { export(any(), any(), any()) } coAnswers {
            received += String(secondArg<CharArray>())
            Outcome.Success(Unit)
        }
        val model = exportModel(ByteArrayOutputStream(), export)
        model.onEvent(ExportEvent.FormatSelected(ExportFormat.PDF))
        model.onEvent(ExportEvent.PassphraseChanged("una frase molto lunga"))
        model.onEvent(ExportEvent.ConfirmationChanged("una frase molto lunga"))
        model.onEvent(ExportEvent.ExportClicked)
        assertEquals("koradest-export-2026-11-25.pdf.kdx", model.state.value.awaitingDestination)
        assertEquals("", model.state.value.passphrase)
        model.onEvent(ExportEvent.DestinationChosen("content://x"))
        assertTrue(model.state.value.completed)
        assertEquals(listOf("una frase molto lunga"), received)
    }

    @Test
    fun cancelledDestinationExportsNothing() = runTest {
        val export = mockk<ExportDataUseCase>()
        val model = exportModel(ByteArrayOutputStream(), export)
        model.onEvent(ExportEvent.PassphraseChanged("una frase molto lunga"))
        model.onEvent(ExportEvent.ConfirmationChanged("una frase molto lunga"))
        model.onEvent(ExportEvent.ExportClicked)
        model.onEvent(ExportEvent.DestinationChosen(null))
        coVerify(exactly = 0) { export(any(), any(), any()) }
        assertFalse(model.state.value.completed)
    }

    @Test
    fun unavailableDestinationIsStorageFailure() = runTest {
        val model = exportModel(null, mockk())
        model.onEvent(ExportEvent.PassphraseChanged("una frase molto lunga"))
        model.onEvent(ExportEvent.ConfirmationChanged("una frase molto lunga"))
        model.onEvent(ExportEvent.ExportClicked)
        model.onEvent(ExportEvent.DestinationChosen("content://x"))
        assertEquals(AppError.Storage, model.state.value.failure)
    }

    @Test
    fun erasureNeedsTheConfirmationWord() = runTest {
        val erase = mockk<EraseAllDataUseCase>()
        coEvery { erase() } returns Outcome.Success(Unit)
        val model = ErasureViewModel(erase)
        model.onEvent(ErasureEvent.Open)
        model.onEvent(ErasureEvent.ConfirmationChanged("elimina"))
        model.onEvent(ErasureEvent.Confirm)
        coVerify(exactly = 0) { erase() }
        model.onEvent(ErasureEvent.ConfirmationChanged("ELIMINA"))
        model.onEvent(ErasureEvent.Confirm)
        coVerify(exactly = 1) { erase() }
        assertTrue(model.state.value.erased)
    }

    @Test
    fun erasureFailureIsReported() = runTest {
        val erase = mockk<EraseAllDataUseCase>()
        coEvery { erase() } returns Outcome.Failure(AppError.Security)
        val model = ErasureViewModel(erase)
        model.onEvent(ErasureEvent.Open)
        model.onEvent(ErasureEvent.ConfirmationChanged("ELIMINA"))
        model.onEvent(ErasureEvent.Confirm)
        assertEquals(AppError.Security, model.state.value.failure)
        assertFalse(model.state.value.erased)
    }
}
