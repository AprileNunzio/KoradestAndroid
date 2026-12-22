package com.nunziotech.koradest.feature.noipa

import com.nunziotech.koradest.core.domain.calc.ExternalSignInGuard
import com.nunziotech.koradest.core.domain.repository.SessionState
import com.nunziotech.koradest.core.domain.usecase.ApplyAnnualSalaryToBudgetUseCase
import com.nunziotech.koradest.core.domain.usecase.CaptureNoipaSessionUseCase
import com.nunziotech.koradest.core.domain.usecase.LoadPaymentDetailUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveConsentsUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveNoipaArchiveUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveNoipaSessionUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveNoipaSyncProgressUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveNoipaUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveSettingsUseCase
import com.nunziotech.koradest.core.domain.usecase.SetConsentUseCase
import com.nunziotech.koradest.core.domain.usecase.SignOutNoipaUseCase
import com.nunziotech.koradest.core.domain.usecase.SyncNoipaUseCase
import com.nunziotech.koradest.core.domain.usecase.UpdateSettingsUseCase
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.AppSettings
import com.nunziotech.koradest.core.model.ConsentRecord
import com.nunziotech.koradest.core.model.ConsentType
import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.model.NoipaSnapshot
import com.nunziotech.koradest.core.model.NoipaSyncProgress
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.PaymentReference
import com.nunziotech.koradest.module.scoring.AtaProfile
import com.nunziotech.koradest.module.scoring.ScoringApi
import com.nunziotech.koradest.module.scoring.ScoringProfile
import com.nunziotech.koradest.module.scoring.ServiceKind
import com.nunziotech.koradest.module.scoring.ServicePeriod
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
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
    private val settings = MutableStateFlow(AppSettings())
    private val scoringProfile = MutableStateFlow(ScoringProfile())
    private val syncProgress = MutableStateFlow(NoipaSyncProgress())
    private val observeSettings = mockk<ObserveSettingsUseCase>().also { every { it() } returns settings }
    private val observeSyncProgress = mockk<ObserveNoipaSyncProgressUseCase>().also { every { it() } returns syncProgress }
    private val scoring = mockk<ScoringApi>().also { every { it.observe() } returns scoringProfile }
    private val updateSettings = mockk<UpdateSettingsUseCase>().also {
        coEvery { it(any()) } answers {
            settings.value = firstArg<(AppSettings) -> AppSettings>()(settings.value)
            Outcome.Success(Unit)
        }
    }
    private val applySalary = mockk<ApplyAnnualSalaryToBudgetUseCase>()
    private val paymentDetail = mockk<LoadPaymentDetailUseCase>()
    private val clock = Clock.fixed(Instant.parse("2026-11-25T10:00:00Z"), ZoneOffset.UTC)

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
        val observeArchive = mockk<ObserveNoipaArchiveUseCase>()
        every { observeArchive() } returns flowOf(NoipaArchive())
        val installmentDetail = mockk<com.nunziotech.koradest.core.domain.usecase.LoadInstallmentDetailUseCase>(relaxed = true)
        val contractDetail = mockk<com.nunziotech.koradest.core.domain.usecase.LoadContractDetailUseCase>(relaxed = true)
        val severanceDetail = mockk<com.nunziotech.koradest.core.domain.usecase.LoadSeveranceDetailUseCase>(relaxed = true)
        val payslipsForYear = mockk<com.nunziotech.koradest.core.domain.usecase.LoadPayslipsForYearUseCase>(relaxed = true)
        val verifyPending = mockk<com.nunziotech.koradest.core.domain.usecase.VerifyPendingInstallmentsUseCase>(relaxed = true)
        val observeLeave = mockk<com.nunziotech.koradest.core.domain.usecase.ObserveLeaveAndNaspiUseCase>()
        every { observeLeave() } returns kotlinx.coroutines.flow.emptyFlow()
        val observeSchoolProfile = mockk<com.nunziotech.koradest.core.domain.usecase.ObserveSchoolProfileUseCase>()
        every { observeSchoolProfile() } returns flowOf(null)
        return NoipaViewModel(
            observeNoipa, observeArchive, observeSyncProgress, observeSession, observeConsents, observeSettings,
            observeLeave, observeSchoolProfile, scoring, updateSettings, capture, sync, signOut, setConsent, applySalary, paymentDetail, installmentDetail,
            contractDetail, severanceDetail, payslipsForYear,
            verifyPending, ExternalSignInGuard(clock), clock, UnconfinedTestDispatcher(),
        )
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
        assertEquals(NoipaNotice.SYNCED, model.state.value.notice)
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
        assertTrue(isRefusedPage("https://noipa.mef.gov.it/cl/web/mypa/navigazione-non-consentita"))
        assertFalse(isRefusedPage("https://example.org/navigazione-non-consentita"))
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
        session.value = SessionState.Active(Instant.parse("2026-11-25T11:00:00Z"))
        coEvery { sync() } returns Outcome.Failure(AppError.Network)
        val model = viewModel()
        model.onEvent(NoipaEvent.RefreshClicked)
        assertEquals(AppError.Network, model.state.value.failure)
        assertFalse(model.state.value.busy)
    }

    @Test
    fun updatingWithoutSessionOffersTheLogin() = runTest {
        grant()
        val model = viewModel()
        model.onEvent(NoipaEvent.RefreshClicked)
        assertTrue(model.state.value.loginChooser)
        coVerify(exactly = 0) { sync() }
        model.onEvent(NoipaEvent.LoginClicked(LoginProvider.SPID))
        assertFalse(model.state.value.loginChooser)
        assertEquals(NoipaPane.LOGIN, model.state.value.pane)
    }

    @Test
    fun returningFromASectionKeepsTheChosenPage() = runTest {
        val model = viewModel()
        assertEquals(NoipaTab.TODAY, model.state.value.tab)
        model.onEvent(NoipaEvent.TabSelected(NoipaTab.DOCUMENTS))
        model.onEvent(NoipaEvent.SectionSelected(NoipaSection.CONTRACTS))
        model.onEvent(NoipaEvent.SectionSelected(null))
        assertEquals(NoipaTab.DOCUMENTS, model.state.value.tab)
    }

    @Test
    fun openingAPaymentWithoutDetailsReadsThemOnlyWhenSignedIn() = runTest {
        val reference = PaymentReference("1", "202612", "0")
        coEvery { paymentDetail(reference) } returns Outcome.Success(Unit)
        val model = viewModel()
        model.onEvent(NoipaEvent.PaymentSelected(reference))
        coVerify(exactly = 0) { paymentDetail(any()) }
        session.value = SessionState.Active(Instant.parse("2026-11-25T11:00:00Z"))
        model.onEvent(NoipaEvent.PaymentSelected(reference))
        coVerify(exactly = 1) { paymentDetail(reference) }
        assertFalse(model.state.value.detailLoading)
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

    @Test
    fun openingAnInstallmentLoadsLinkedPaymentDetailWhenSignedIn() = runTest {
        val reference = PaymentReference("1", "202612", "31")
        coEvery { paymentDetail(reference) } returns Outcome.Success(Unit)
        val observeNoipa = mockk<ObserveNoipaUseCase>()
        every { observeNoipa() } returns flowOf(NoipaSnapshot(null, emptyList(), emptyList(), emptyList()))
        val observeSession = mockk<ObserveNoipaSessionUseCase>()
        every { observeSession() } returns session
        val observeConsents = mockk<ObserveConsentsUseCase>()
        every { observeConsents() } returns consents
        val observeArchive = mockk<ObserveNoipaArchiveUseCase>()
        every { observeArchive() } returns flowOf(
            NoipaArchive(
                school = listOf(
                    com.nunziotech.koradest.core.model.SchoolPayrollRow(
                        com.nunziotech.koradest.core.model.SchoolPayrollSection.INSTALLMENTS,
                        listOf("ROSSI ANNA", "11 - 2026", "1.200,00"),
                        emptyList(),
                        2026,
                    ),
                    com.nunziotech.koradest.core.model.SchoolPayrollRow(
                        com.nunziotech.koradest.core.model.SchoolPayrollSection.PAYMENTS,
                        listOf("ROSSI ANNA", "1", "12/2026", "11/2026", "31 - EMISSIONE SPECIALE", "EMESSO", "1.200,00"),
                        listOf("1", "202612", "31"),
                        2026,
                    ),
                ),
            ),
        )
        session.value = SessionState.Active(Instant.parse("2026-11-25T11:00:00Z"))
        val installmentDetail = mockk<com.nunziotech.koradest.core.domain.usecase.LoadInstallmentDetailUseCase>(relaxed = true)
        val contractDetail = mockk<com.nunziotech.koradest.core.domain.usecase.LoadContractDetailUseCase>(relaxed = true)
        val severanceDetail = mockk<com.nunziotech.koradest.core.domain.usecase.LoadSeveranceDetailUseCase>(relaxed = true)
        val payslipsForYear = mockk<com.nunziotech.koradest.core.domain.usecase.LoadPayslipsForYearUseCase>(relaxed = true)
        val verifyPending = mockk<com.nunziotech.koradest.core.domain.usecase.VerifyPendingInstallmentsUseCase>(relaxed = true)
        val observeLeave = mockk<com.nunziotech.koradest.core.domain.usecase.ObserveLeaveAndNaspiUseCase>()
        every { observeLeave() } returns kotlinx.coroutines.flow.emptyFlow()
        val observeSchoolProfile = mockk<com.nunziotech.koradest.core.domain.usecase.ObserveSchoolProfileUseCase>()
        every { observeSchoolProfile() } returns flowOf(null)
        val model = NoipaViewModel(
            observeNoipa, observeArchive, observeSyncProgress, observeSession, observeConsents, observeSettings,
            observeLeave, observeSchoolProfile, scoring, updateSettings, capture, sync, signOut, setConsent, applySalary, paymentDetail, installmentDetail,
            contractDetail, severanceDetail, payslipsForYear,
            verifyPending, ExternalSignInGuard(clock), clock, UnconfinedTestDispatcher(),
        )
        model.onEvent(NoipaEvent.InstallmentSelected(java.time.YearMonth.of(2026, 11)))
        assertEquals(java.time.YearMonth.of(2026, 11), model.state.value.selectedInstallment)
        coVerify(exactly = 1) { paymentDetail(reference) }
        assertFalse(model.state.value.detailLoading)
    }

    @Test
    fun seniorityHiddenForTemporaryStaffAndShownForPermanent() = runTest {
        val model = viewModel()
        assertFalse(model.state.value.isPermanentStaff)
        scoringProfile.value = ScoringProfile(
            services = listOf(
                ServicePeriod(
                    id = "s1",
                    kind = ServiceKind.PROFILE_SPECIFIC,
                    role = AtaProfile.ADMINISTRATIVE_ASSISTANT,
                    start = LocalDate.of(2025, 9, 1),
                    end = LocalDate.of(2026, 6, 30),
                    contract = ContractType.FIXED_TERM_UNTIL_30_JUNE,
                ),
            ),
        )
        assertFalse(model.state.value.isPermanentStaff)
        scoringProfile.value = ScoringProfile(
            services = listOf(
                ServicePeriod(
                    id = "s2",
                    kind = ServiceKind.PROFILE_SPECIFIC,
                    role = AtaProfile.ADMINISTRATIVE_ASSISTANT,
                    start = LocalDate.of(2026, 9, 1),
                    end = LocalDate.of(2027, 8, 31),
                    contract = ContractType.PERMANENT,
                ),
            ),
        )
        assertTrue(model.state.value.isPermanentStaff)
    }

    @Test
    fun selectingAndClearingUpcomingPaymentUpdatesState() = runTest {
        val model = viewModel()
        val upcoming = com.nunziotech.koradest.core.model.UpcomingPayment(
            installment = "202612",
            period = java.time.YearMonth.of(2026, 12),
            netCents = 150_000L,
            irpefCents = 30_000L,
            payableOn = LocalDate.of(2026, 12, 23),
            orderNumber = "ORD-1",
            sidiCode = "RMIS001",
            status = "AUTORIZZATO",
        )
        model.onEvent(NoipaEvent.UpcomingPaymentSelected(upcoming))
        assertEquals(upcoming, model.state.value.selectedUpcomingPayment)
        model.onEvent(NoipaEvent.UpcomingPaymentSelected(null))
        assertNull(model.state.value.selectedUpcomingPayment)
    }
}
