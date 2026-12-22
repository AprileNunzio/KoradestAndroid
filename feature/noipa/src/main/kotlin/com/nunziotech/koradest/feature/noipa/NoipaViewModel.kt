package com.nunziotech.koradest.feature.noipa

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.domain.calc.ExternalSignInGuard
import com.nunziotech.koradest.core.domain.calc.SchoolRecords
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
import com.nunziotech.koradest.core.model.AnnualSalary
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.ConsentType
import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.model.NoipaFieldKey
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.PaymentReference
import com.nunziotech.koradest.module.scoring.ScoringApi
import com.nunziotech.koradest.module.scoring.ScoringProfile
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private const val SyncMillis = 150_000L

@HiltViewModel
class NoipaViewModel @Inject constructor(
    observeNoipa: ObserveNoipaUseCase,
    observeArchive: ObserveNoipaArchiveUseCase,
    observeSyncProgress: ObserveNoipaSyncProgressUseCase,
    observeSession: ObserveNoipaSessionUseCase,
    observeConsents: ObserveConsentsUseCase,
    observeSettings: ObserveSettingsUseCase,
    observeLeave: com.nunziotech.koradest.core.domain.usecase.ObserveLeaveAndNaspiUseCase,
    observeSchoolProfile: com.nunziotech.koradest.core.domain.usecase.ObserveSchoolProfileUseCase,
    scoring: ScoringApi,
    private val updateSettings: UpdateSettingsUseCase,
    private val captureSession: CaptureNoipaSessionUseCase,
    private val sync: SyncNoipaUseCase,
    private val signOut: SignOutNoipaUseCase,
    private val setConsent: SetConsentUseCase,
    private val applySalary: ApplyAnnualSalaryToBudgetUseCase,
    private val loadPaymentDetail: LoadPaymentDetailUseCase,
    private val loadInstallmentDetail: com.nunziotech.koradest.core.domain.usecase.LoadInstallmentDetailUseCase,
    private val loadContractDetail: com.nunziotech.koradest.core.domain.usecase.LoadContractDetailUseCase,
    private val loadSeveranceDetail: com.nunziotech.koradest.core.domain.usecase.LoadSeveranceDetailUseCase,
    private val loadPayslipsForYear: com.nunziotech.koradest.core.domain.usecase.LoadPayslipsForYearUseCase,
    private val verifyPendingInstallments: com.nunziotech.koradest.core.domain.usecase.VerifyPendingInstallmentsUseCase,
    private val externalSignIn: ExternalSignInGuard,
    clock: Clock,
    @com.nunziotech.koradest.core.domain.Computation computation: kotlinx.coroutines.CoroutineDispatcher,
) : ViewModel() {

    private val mutableState = MutableStateFlow(NoipaUiState(today = LocalDate.now(clock)))
    val state: StateFlow<NoipaUiState> = mutableState.asStateFlow()

    init {
        val today = LocalDate.now(clock)
        viewModelScope.launch {
            combine(
                observeNoipa(),
                observeArchive(),
                scoring.observe(),
                observeSchoolProfile(),
                observeSettings().map { it.ignoredPendingKeys }.distinctUntilChanged(),
            ) { snapshot, archive, career, profile, ignoredKeys ->
                val derived = NoipaDerivedData.compute(snapshot, archive, today, profile, ignoredKeys)
                val permanent = isPermanentStaff(career, archive, derived.contracts)
                Triple(snapshot, archive, derived to permanent)
            }.flowOn(computation).collect { (snapshot, archive, computed) ->
                mutableState.update {
                    it.copy(
                        loading = false,
                        snapshot = snapshot,
                        archive = archive,
                        derived = computed.first,
                        isPermanentStaff = computed.second,
                    )
                }
            }
        }
        viewModelScope.launch {
            observeLeave().flowOn(computation).collect { overview ->
                mutableState.update { it.copy(absenceDeductionCents = overview.outlook?.monthlyDeductionCents ?: 0L) }
            }
        }
        viewModelScope.launch {
            observeSyncProgress().collect { progress -> mutableState.update { it.copy(syncProgress = progress) } }
        }
        viewModelScope.launch { observeSession().collect { session -> mutableState.update { it.copy(session = session) } } }
        viewModelScope.launch {
            observeSettings().collect { settings ->
                mutableState.update {
                    it.copy(
                        amountsHidden = settings.hideAmounts,
                        ignoredPendingKeys = settings.ignoredPendingKeys,
                    )
                }
            }
        }
        viewModelScope.launch {
            observeConsents().collect { records ->
                val granted = records.any { it.type == ConsentType.PAYROLL_SYNC && it.granted }
                mutableState.update { it.copy(consentGranted = granted) }
            }
        }
    }

    fun onEvent(event: NoipaEvent) {
        when (event) {
            is NoipaEvent.LoginClicked -> {
                mutableState.update { it.copy(provider = event.provider, loginChooser = false) }
                requestLogin()
            }
            NoipaEvent.LoginPageReached -> completeLogin(silent = true)
            NoipaEvent.ExternalSignInStarted -> externalSignIn.begin()
            NoipaEvent.LoginCompleted -> completeLogin(silent = false)
            NoipaEvent.LoginCancelled -> mutableState.update { it.copy(pane = NoipaPane.HUB) }
            NoipaEvent.LoginChooserDismissed -> mutableState.update { it.copy(loginChooser = false) }
            NoipaEvent.RefreshClicked -> refresh()
            NoipaEvent.VerifyPendingClicked -> verifyPending()
            NoipaEvent.SignOutClicked -> mutableState.update { it.copy(signOutPrompt = true) }
            NoipaEvent.SignOutConfirmed -> performSignOut()
            NoipaEvent.SignOutDismissed -> mutableState.update { it.copy(signOutPrompt = false) }
            is NoipaEvent.ConsentAnswered -> answerConsent(event.granted)
            is NoipaEvent.TabSelected -> mutableState.update { it.copy(tab = event.tab) }
            is NoipaEvent.AnalysisSelected -> mutableState.update { it.copy(analysis = event.analysis) }
            is NoipaEvent.SectionSelected -> mutableState.update { it.copy(section = event.section) }
            is NoipaEvent.PayslipSelected -> mutableState.update {
                it.copy(selectedPayslipId = event.id, pendingMessageOpen = if (event.id == null) null else it.pendingMessageOpen)
            }
            is NoipaEvent.PayslipMessageSelected -> mutableState.update {
                it.copy(selectedPayslipId = event.payslipId, pendingMessageOpen = event.payslipId to event.messageId)
            }
            NoipaEvent.PendingMessageConsumed -> mutableState.update { it.copy(pendingMessageOpen = null) }
            is NoipaEvent.CertificateSelected -> mutableState.update { it.copy(selectedCertificateId = event.id) }
            is NoipaEvent.SelfDeclarationSelected -> mutableState.update { it.copy(selectedSelfDeclarationId = event.declarationId) }
            is NoipaEvent.PaymentSelected -> selectPayment(event.reference)
            is NoipaEvent.UpcomingPaymentSelected -> mutableState.update { it.copy(selectedUpcomingPayment = event.payment) }
            is NoipaEvent.InstallmentSelected -> selectInstallment(event.period)
            is NoipaEvent.ContractSelected -> selectContract(event.contractId)
            is NoipaEvent.SeveranceSelected -> selectSeverance(event.tfrId)
            is NoipaEvent.PayslipYearSelected -> loadPayslipYear(event.year)
            is NoipaEvent.SalaryApplied -> useForBudget(event.salary)
            is NoipaEvent.IgnorePendingItem -> ignorePendingItem(event.key)
            NoipaEvent.AmountsToggled -> toggleAmounts()
            NoipaEvent.FeedbackShown -> mutableState.update { it.copy(failure = null, notice = null) }
        }
    }

    private fun ignorePendingItem(key: String) {
        viewModelScope.launch {
            updateSettings { it.copy(ignoredPendingKeys = it.ignoredPendingKeys + key) }
        }
    }

    private fun toggleAmounts() {
        val next = !mutableState.value.amountsHidden
        mutableState.update { it.copy(amountsHidden = next) }
        viewModelScope.launch { updateSettings { it.copy(hideAmounts = next) } }
    }

    private fun selectPayment(reference: PaymentReference?) {
        mutableState.update { it.copy(selectedPayment = reference) }
        if (reference != null) refreshPaymentDetails(listOf(reference))
    }

    private fun selectInstallment(period: YearMonth?) {
        mutableState.update { it.copy(selectedInstallment = period) }
        if (period == null) return
        val current = mutableState.value
        val payments = SchoolRecords.paymentsForInstallment(period, current.derived.payments)
            .mapNotNull { it.reference }
        val entries = current.derived.installments.filter { it.period == period }
        val installmentRefs = entries.mapNotNull { it.reference }
        val detailRef = entries.firstOrNull { it.detailRef.isNotEmpty() }?.detailRef.orEmpty()
        refreshPaymentDetails((payments + installmentRefs).distinct())
        refreshInstallmentDetail(period, detailRef)
    }

    private fun refreshInstallmentDetail(period: YearMonth, detailRef: List<String>) {
        val current = mutableState.value
        if (current.session !is SessionState.Active) return
        val periodKey = SchoolRecords.periodKey(period)
        viewModelScope.launch {
            loadInstallmentDetail(periodKey, detailRef)
        }
    }

    private fun selectContract(contractId: String?) {
        mutableState.update { it.copy(selectedContractId = contractId) }
        val current = mutableState.value
        if (contractId.isNullOrBlank() || current.session !is SessionState.Active || current.detailLoading) return
        if (current.derived.contractDetailsById.containsKey(contractId)) return
        mutableState.update { it.copy(detailLoading = true) }
        viewModelScope.launch {
            val outcome = loadContractDetail(contractId)
            val error = (outcome as? Outcome.Failure)?.error
            mutableState.update { it.copy(detailLoading = false, failure = error ?: it.failure) }
        }
    }

    private fun selectSeverance(tfrId: String?) {
        mutableState.update { it.copy(selectedSeveranceId = tfrId) }
        val current = mutableState.value
        if (tfrId.isNullOrBlank() || current.session !is SessionState.Active || current.detailLoading) return
        if (current.derived.severanceDetailsById.containsKey(tfrId)) return
        mutableState.update { it.copy(detailLoading = true) }
        viewModelScope.launch {
            val outcome = loadSeveranceDetail(tfrId)
            val error = (outcome as? Outcome.Failure)?.error
            mutableState.update { it.copy(detailLoading = false, failure = error ?: it.failure) }
        }
    }

    private fun loadPayslipYear(year: Int) {
        val current = mutableState.value
        if (current.session !is SessionState.Active || current.payslipYearLoading == year) return
        if (current.snapshot.payslips.any { it.referenceMonth.year == year }) return
        mutableState.update { it.copy(payslipYearLoading = year) }
        viewModelScope.launch {
            val outcome = loadPayslipsForYear(year)
            val error = (outcome as? Outcome.Failure)?.error
            mutableState.update { it.copy(payslipYearLoading = null, failure = error ?: it.failure) }
        }
    }

    private fun refreshPaymentDetails(references: List<PaymentReference>) {
        val current = mutableState.value
        if (references.isEmpty() || current.detailLoading || current.session !is SessionState.Active) return
        val stored = current.archive.payments.associateBy { it.reference }
        val needed = references.filter { ref ->
            val detail = stored[ref]
            detail == null || detail.isOutdated || detail.summaryOnly || !detail.isSettledOn(current.today)
        }
        if (needed.isEmpty()) return
        mutableState.update { it.copy(detailLoading = true) }
        viewModelScope.launch {
            var error: AppError? = null
            for (ref in needed) {
                val outcome = loadPaymentDetail(ref)
                if (outcome is Outcome.Failure && error == null) error = outcome.error
            }
            mutableState.update { it.copy(detailLoading = false, failure = error ?: it.failure) }
        }
    }

    private fun verifyPending() {
        val current = mutableState.value
        if (current.verifyingPending || current.busy) return
        if (current.session !is SessionState.Active) {
            mutableState.update { it.copy(loginChooser = true) }
            return
        }
        if (!current.consentGranted) {
            mutableState.update { it.copy(consentPrompt = PendingAction.SYNC) }
            return
        }
        mutableState.update { it.copy(verifyingPending = true) }
        viewModelScope.launch {
            when (val outcome = verifyPendingInstallments()) {
                is Outcome.Success -> mutableState.update {
                    it.copy(verifyingPending = false, notice = NoipaNotice.PENDING_VERIFIED)
                }
                is Outcome.Failure -> mutableState.update {
                    it.copy(
                        verifyingPending = false,
                        failure = outcome.error,
                        loginChooser = outcome.error == AppError.Unauthorized,
                    )
                }
            }
        }
    }

    private fun refresh() {
        if (mutableState.value.session is SessionState.Active) {
            synchronize()
        } else {
            mutableState.update { it.copy(loginChooser = true) }
        }
    }

    private fun requestLogin() {
        if (!mutableState.value.consentGranted) {
            mutableState.update { it.copy(consentPrompt = PendingAction.LOGIN) }
        } else {
            mutableState.update { it.copy(pane = NoipaPane.LOGIN) }
        }
    }

    private fun completeLogin(silent: Boolean) {
        if (mutableState.value.busy || mutableState.value.pane != NoipaPane.LOGIN) return
        mutableState.update { it.copy(busy = true) }
        viewModelScope.launch {
            when (val outcome = captureSession()) {
                is Outcome.Success -> {
                    mutableState.update { it.copy(busy = false, pane = NoipaPane.HUB) }
                    synchronize()
                }
                is Outcome.Failure -> mutableState.update {
                    if (silent && outcome.error == AppError.Unauthorized) it.copy(busy = false)
                    else it.copy(busy = false, failure = outcome.error)
                }
            }
        }
    }

    private fun synchronize() {
        val current = mutableState.value
        if (current.busy) return
        if (!current.consentGranted) {
            mutableState.update { it.copy(consentPrompt = PendingAction.SYNC) }
            return
        }
        mutableState.update { it.copy(busy = true) }
        viewModelScope.launch {
            when (val outcome = withTimeoutOrNull(SyncMillis) { sync() } ?: Outcome.Failure(AppError.Network)) {
                is Outcome.Success -> mutableState.update { it.copy(busy = false, notice = NoipaNotice.SYNCED) }
                is Outcome.Failure -> mutableState.update {
                    it.copy(
                        busy = false,
                        failure = outcome.error,
                        pane = NoipaPane.HUB,
                        loginChooser = outcome.error == AppError.Unauthorized,
                    )
                }
            }
        }
    }

    private fun useForBudget(salary: AnnualSalary) {
        viewModelScope.launch {
            when (val outcome = applySalary(salary)) {
                is Outcome.Success -> mutableState.update { it.copy(notice = NoipaNotice.SALARY_APPLIED) }
                is Outcome.Failure -> mutableState.update { it.copy(failure = outcome.error) }
            }
        }
    }

    private fun performSignOut() {
        mutableState.update { it.copy(signOutPrompt = false, busy = true) }
        viewModelScope.launch {
            when (val outcome = signOut()) {
                is Outcome.Success -> mutableState.update { it.copy(busy = false) }
                is Outcome.Failure -> mutableState.update { it.copy(busy = false, failure = outcome.error) }
            }
        }
    }

    private fun answerConsent(granted: Boolean) {
        val pending = mutableState.value.consentPrompt
        mutableState.update { it.copy(consentPrompt = null) }
        if (!granted || pending == null) return
        viewModelScope.launch {
            when (val outcome = setConsent(ConsentType.PAYROLL_SYNC, true)) {
                is Outcome.Success -> {
                    mutableState.update { it.copy(consentGranted = true) }
                    when (pending) {
                        PendingAction.LOGIN -> requestLogin()
                        PendingAction.SYNC -> synchronize()
                    }
                }
                is Outcome.Failure -> mutableState.update { it.copy(failure = outcome.error) }
            }
        }
    }
}

internal fun isPermanentStaff(
    career: ScoringProfile,
    archive: NoipaArchive,
    contracts: List<com.nunziotech.koradest.core.domain.calc.SchoolContract> = SchoolRecords.contracts(archive.school),
): Boolean {
    if (career.seniority.tenureStart != null) return true
    if (career.services.any { it.contract == ContractType.PERMANENT }) return true
    if (contracts.any { it.kind.contains("indeterminato", ignoreCase = true) }) {
        return true
    }
    val relationValues = archive.records
        .flatMap { it.fields }
        .filter {
            it.key == NoipaFieldKey.CONTRACT ||
                it.key == NoipaFieldKey.RELATION_TYPE ||
                it.key == NoipaFieldKey.SERVICE_TYPE
        }
        .map { it.value.lowercase() }
    return relationValues.any { value ->
        "indeterminato" in value || ("ruolo" in value && "non di ruolo" !in value && "pre-ruolo" !in value)
    }
}
