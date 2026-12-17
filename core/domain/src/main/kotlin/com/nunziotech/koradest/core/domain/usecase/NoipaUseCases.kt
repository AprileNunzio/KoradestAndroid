package com.nunziotech.koradest.core.domain.usecase

import com.nunziotech.koradest.core.domain.repository.BudgetRepository
import com.nunziotech.koradest.core.domain.repository.ConsentRepository
import com.nunziotech.koradest.core.domain.repository.NoipaRepository
import com.nunziotech.koradest.core.domain.repository.SessionState
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.BudgetEntry
import com.nunziotech.koradest.core.model.ConsentType
import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.model.NoipaSnapshot
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.PaymentReference
import com.nunziotech.koradest.core.model.PaymentSelfDeclaration
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.TaxCertificate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveNoipaUseCase @Inject constructor(private val repository: NoipaRepository) {
    operator fun invoke(): Flow<NoipaSnapshot> = repository.observeSnapshot()
}

class ObserveNoipaSessionUseCase @Inject constructor(private val repository: NoipaRepository) {
    operator fun invoke(): Flow<SessionState> = repository.observeSession()
}

class CaptureNoipaSessionUseCase @Inject constructor(
    private val repository: NoipaRepository,
    private val consents: ConsentRepository,
) {
    suspend operator fun invoke(): Outcome<Unit> =
        if (consents.isGranted(ConsentType.PAYROLL_SYNC)) repository.captureSession() else Outcome.Failure(AppError.ConsentMissing)
}

class SyncNoipaUseCase @Inject constructor(
    private val repository: NoipaRepository,
    private val consents: ConsentRepository,
) {
    suspend operator fun invoke(): Outcome<Unit> =
        if (consents.isGranted(ConsentType.PAYROLL_SYNC)) repository.sync() else Outcome.Failure(AppError.ConsentMissing)
}

class SignOutNoipaUseCase @Inject constructor(private val repository: NoipaRepository) {
    suspend operator fun invoke(): Outcome<Unit> = repository.signOut()
}

class GetPayslipPdfUseCase @Inject constructor(private val repository: NoipaRepository) {
    suspend operator fun invoke(payslip: Payslip): Outcome<ByteArray> = repository.payslipPdf(payslip)
}

class GetPayslipMessagePdfUseCase @Inject constructor(private val repository: NoipaRepository) {
    suspend operator fun invoke(payslip: Payslip, messageId: String): Outcome<ByteArray> =
        repository.payslipMessagePdf(payslip, messageId)
}

class GetPaymentSelfDeclarationPdfUseCase @Inject constructor(private val repository: NoipaRepository) {
    suspend operator fun invoke(declaration: PaymentSelfDeclaration): Outcome<ByteArray> =
        repository.paymentSelfDeclarationPdf(declaration)
}

class GetCertificatePdfUseCase @Inject constructor(private val repository: NoipaRepository) {
    suspend operator fun invoke(certificate: TaxCertificate): Outcome<ByteArray> = repository.certificatePdf(certificate)
}

class ObserveNoipaArchiveUseCase @Inject constructor(private val repository: NoipaRepository) {
    operator fun invoke(): Flow<NoipaArchive> = repository.observeArchive()
}

class ObserveNoipaSyncProgressUseCase @Inject constructor(private val repository: NoipaRepository) {
    operator fun invoke(): Flow<com.nunziotech.koradest.core.model.NoipaSyncProgress> = repository.observeSyncProgress()
}

class LoadPaymentDetailUseCase @Inject constructor(
    private val repository: NoipaRepository,
    private val consents: ConsentRepository,
) {
    suspend operator fun invoke(reference: PaymentReference): Outcome<Unit> =
        if (consents.isGranted(ConsentType.PAYROLL_SYNC)) repository.paymentDetail(reference)
        else Outcome.Failure(AppError.ConsentMissing)
}

class LoadInstallmentDetailUseCase @Inject constructor(
    private val repository: NoipaRepository,
    private val consents: ConsentRepository,
) {
    suspend operator fun invoke(periodKey: String, detailRef: List<String>): Outcome<Unit> =
        if (consents.isGranted(ConsentType.PAYROLL_SYNC)) repository.installmentDetail(periodKey, detailRef)
        else Outcome.Failure(AppError.ConsentMissing)
}

class LoadContractDetailUseCase @Inject constructor(
    private val repository: NoipaRepository,
    private val consents: ConsentRepository,
) {
    suspend operator fun invoke(contractId: String): Outcome<Unit> =
        if (consents.isGranted(ConsentType.PAYROLL_SYNC)) repository.contractDetail(contractId)
        else Outcome.Failure(AppError.ConsentMissing)
}

class LoadSeveranceDetailUseCase @Inject constructor(
    private val repository: NoipaRepository,
    private val consents: ConsentRepository,
) {
    suspend operator fun invoke(tfrId: String): Outcome<Unit> =
        if (consents.isGranted(ConsentType.PAYROLL_SYNC)) repository.severanceDetail(tfrId)
        else Outcome.Failure(AppError.ConsentMissing)
}

class LoadPayslipsForYearUseCase @Inject constructor(
    private val repository: NoipaRepository,
    private val consents: ConsentRepository,
) {
    suspend operator fun invoke(year: Int): Outcome<Unit> =
        if (consents.isGranted(ConsentType.PAYROLL_SYNC)) repository.loadPayslipsForYear(year)
        else Outcome.Failure(AppError.ConsentMissing)
}

class VerifyPendingInstallmentsUseCase @Inject constructor(
    private val repository: NoipaRepository,
    private val consents: ConsentRepository,
) {
    suspend operator fun invoke(): Outcome<Int> =
        if (consents.isGranted(ConsentType.PAYROLL_SYNC)) repository.verifyPendingInstallments()
        else Outcome.Failure(AppError.ConsentMissing)
}

class SyncPayslipToBudgetUseCase @Inject constructor(private val budget: BudgetRepository) {
    suspend operator fun invoke(payslip: Payslip, description: String): Outcome<Unit> =
        budget.saveEntry(
            BudgetEntry(
                id = EntryIdPrefix + payslip.id,
                date = payslip.payableOn ?: payslip.referenceMonth.atDay(1),
                description = description,
                amountCents = payslip.netCents,
                category = BudgetCategory.SALARY,
                recurring = true,
                notes = payslip.administration,
                sourcePayslipId = payslip.id,
            ),
        )

    companion object {
        const val EntryIdPrefix = "noipa_"
    }
}
