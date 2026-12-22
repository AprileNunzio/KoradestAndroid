package com.nunziotech.koradest.feature.noipa

import com.nunziotech.koradest.core.domain.repository.SessionState
import com.nunziotech.koradest.core.model.AnnualSalary
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.model.NoipaSnapshot
import com.nunziotech.koradest.core.model.NoipaSyncProgress
import com.nunziotech.koradest.core.model.PaymentReference
import com.nunziotech.koradest.core.model.PaymentSelfDeclaration
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.TaxCertificate
import com.nunziotech.koradest.core.model.UpcomingPayment
import java.time.LocalDate
import java.time.YearMonth

enum class NoipaPane { HUB, LOGIN }

enum class PendingAction { LOGIN, SYNC }

enum class LoginProvider(val url: String) {
    SPID("https://noipa.mef.gov.it/mobilespid"),
    CIE("https://noipa.mef.gov.it/mobilecie"),
}

enum class NoipaSection { PAYSLIPS, PAYMENTS, INSTALLMENTS, SALARY, CERTIFICATES, CONTRACTS, SEVERANCE, PERSONAL }

enum class NoipaTab { TODAY, PAY, DOCUMENTS, PROFILE }

enum class NoipaAnalysis { ADVICE, PAY, PAYMENTS, SALARY, CONTRACTS, SENIORITY, FORECAST }

enum class NoipaNotice { SYNCED, SALARY_APPLIED, PENDING_VERIFIED }

data class NoipaUiState(
    val today: LocalDate = LocalDate.ofEpochDay(0),
    val loading: Boolean = true,
    val absenceDeductionCents: Long = 0L,
    val snapshot: NoipaSnapshot = NoipaSnapshot(null, emptyList(), emptyList(), emptyList()),
    val archive: NoipaArchive = NoipaArchive(),
    val derived: NoipaDerivedData = NoipaDerivedData(),
    val syncProgress: NoipaSyncProgress = NoipaSyncProgress(),
    val isPermanentStaff: Boolean = false,
    val session: SessionState = SessionState.SignedOut,
    val consentGranted: Boolean = false,
    val pane: NoipaPane = NoipaPane.HUB,
    val provider: LoginProvider = LoginProvider.SPID,
    val tab: NoipaTab = NoipaTab.TODAY,
    val section: NoipaSection? = null,
    val analysis: NoipaAnalysis? = null,
    val busy: Boolean = false,
    val consentPrompt: PendingAction? = null,
    val signOutPrompt: Boolean = false,
    val loginChooser: Boolean = false,
    val selectedPayslipId: String? = null,
    val pendingMessageOpen: Pair<String, String>? = null,
    val selectedCertificateId: String? = null,
    val selectedSelfDeclarationId: String? = null,
    val selectedPayment: PaymentReference? = null,
    val selectedUpcomingPayment: UpcomingPayment? = null,
    val selectedInstallment: YearMonth? = null,
    val selectedContractId: String? = null,
    val selectedSeveranceId: String? = null,
    val payslipYearLoading: Int? = null,
    val detailLoading: Boolean = false,
    val verifyingPending: Boolean = false,
    val amountsHidden: Boolean = false,
    val ignoredPendingKeys: Set<String> = emptySet(),
    val failure: AppError? = null,
    val notice: NoipaNotice? = null,
) {
    val selectedPayslip: Payslip?
        get() = snapshot.payslips.firstOrNull { it.id == selectedPayslipId }

    val selectedCertificate: TaxCertificate?
        get() = snapshot.certificates.firstOrNull { it.id == selectedCertificateId }

    val selectedSelfDeclaration: PaymentSelfDeclaration?
        get() = archive.selfDeclarations.firstOrNull { it.id == selectedSelfDeclarationId }

    val hasData: Boolean
        get() = snapshot.profile != null ||
            snapshot.payslips.isNotEmpty() ||
            snapshot.certificates.isNotEmpty() ||
            archive.school.isNotEmpty() ||
            archive.salaries.isNotEmpty() ||
            archive.records.isNotEmpty() ||
            archive.syncedAt != null
}

sealed interface NoipaEvent {
    data class LoginClicked(val provider: LoginProvider) : NoipaEvent
    data object ExternalSignInStarted : NoipaEvent
    data object LoginPageReached : NoipaEvent
    data object LoginCompleted : NoipaEvent
    data object LoginCancelled : NoipaEvent
    data object LoginChooserDismissed : NoipaEvent
    data object RefreshClicked : NoipaEvent
    data object VerifyPendingClicked : NoipaEvent
    data object SignOutClicked : NoipaEvent
    data object SignOutConfirmed : NoipaEvent
    data object SignOutDismissed : NoipaEvent
    data class ConsentAnswered(val granted: Boolean) : NoipaEvent
    data class TabSelected(val tab: NoipaTab) : NoipaEvent
    data class SectionSelected(val section: NoipaSection?) : NoipaEvent
    data class AnalysisSelected(val analysis: NoipaAnalysis?) : NoipaEvent
    data class PayslipSelected(val id: String?) : NoipaEvent
    data class PayslipMessageSelected(val payslipId: String, val messageId: String) : NoipaEvent
    data object PendingMessageConsumed : NoipaEvent
    data class CertificateSelected(val id: String?) : NoipaEvent
    data class SelfDeclarationSelected(val declarationId: String?) : NoipaEvent
    data class PaymentSelected(val reference: PaymentReference?) : NoipaEvent
    data class UpcomingPaymentSelected(val payment: UpcomingPayment?) : NoipaEvent
    data class InstallmentSelected(val period: YearMonth?) : NoipaEvent
    data class ContractSelected(val contractId: String?) : NoipaEvent
    data class SeveranceSelected(val tfrId: String?) : NoipaEvent
    data class PayslipYearSelected(val year: Int) : NoipaEvent
    data class SalaryApplied(val salary: AnnualSalary) : NoipaEvent
    data class IgnorePendingItem(val key: String) : NoipaEvent
    data object AmountsToggled : NoipaEvent
    data object FeedbackShown : NoipaEvent
}
