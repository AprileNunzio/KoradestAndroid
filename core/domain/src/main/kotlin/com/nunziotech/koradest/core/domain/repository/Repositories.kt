package com.nunziotech.koradest.core.domain.repository

import com.nunziotech.koradest.core.model.CurrentService
import com.nunziotech.koradest.core.model.Absence
import com.nunziotech.koradest.core.model.AppSettings
import com.nunziotech.koradest.core.model.AuditAction
import com.nunziotech.koradest.core.model.AuditLogEntry
import com.nunziotech.koradest.core.model.BudgetEntry
import com.nunziotech.koradest.core.model.ConsentRecord
import com.nunziotech.koradest.core.model.ConsentType
import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.model.NoipaSnapshot
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.PaymentReference
import com.nunziotech.koradest.core.model.PaymentSelfDeclaration
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.SalaryConfig
import com.nunziotech.koradest.core.model.SchoolProfile
import com.nunziotech.koradest.core.model.TaxCertificate
import java.time.Instant
import kotlinx.coroutines.flow.Flow

interface CurrentServiceSource {
    fun observe(): Flow<CurrentService?>

    /** Tutti i periodi di servizio dichiarati (lista vuota = copertura non verificabile). */
    fun observeServiceIntervals(): Flow<List<ClosedRange<java.time.LocalDate>>> =
        kotlinx.coroutines.flow.flowOf(emptyList())
}

interface SchoolRepository {
    fun observe(): Flow<SchoolProfile?>
    suspend fun save(profile: SchoolProfile): Outcome<Unit>
}

interface AbsenceRepository {
    fun observeAll(): Flow<List<Absence>>
    suspend fun save(absence: Absence): Outcome<Unit>
    suspend fun delete(id: String): Outcome<Unit>
}

interface BudgetRepository {
    fun observeEntries(): Flow<List<BudgetEntry>>
    fun observeSalaryConfig(): Flow<SalaryConfig?>
    suspend fun saveEntry(entry: BudgetEntry): Outcome<Unit>
    suspend fun deleteEntry(id: String): Outcome<Unit>
    suspend fun saveSalaryConfig(config: SalaryConfig): Outcome<Unit>
}

interface FamilyPlanRepository {
    fun observe(): Flow<FamilyPlan>
    suspend fun update(transform: (FamilyPlan) -> FamilyPlan): Outcome<Unit>
}

sealed interface SessionState {
    data object SignedOut : SessionState
    data class Active(val expiresAt: Instant) : SessionState
}

interface NoipaRepository {
    fun observeSnapshot(): Flow<NoipaSnapshot>
    fun observeArchive(): Flow<NoipaArchive>
    fun observeSyncProgress(): Flow<com.nunziotech.koradest.core.model.NoipaSyncProgress> = kotlinx.coroutines.flow.emptyFlow()
    suspend fun paymentDetail(reference: PaymentReference): Outcome<Unit>
    suspend fun installmentDetail(periodKey: String, detailRef: List<String>): Outcome<Unit> = Outcome.Success(Unit)
    suspend fun contractDetail(contractId: String): Outcome<Unit> = Outcome.Success(Unit)
    suspend fun severanceDetail(tfrId: String): Outcome<Unit> = Outcome.Success(Unit)
    suspend fun loadPayslipsForYear(year: Int): Outcome<Unit> = Outcome.Success(Unit)
    suspend fun verifyPendingInstallments(): Outcome<Int> = Outcome.Success(0)
    fun observeSession(): Flow<SessionState>
    suspend fun captureSession(): Outcome<Unit>
    suspend fun signOut(): Outcome<Unit>
    suspend fun sync(): Outcome<Unit>
    suspend fun payslipPdf(payslip: Payslip): Outcome<ByteArray>
    suspend fun payslipMessagePdf(payslip: Payslip, messageId: String): Outcome<ByteArray> =
        Outcome.Failure(com.nunziotech.koradest.core.model.AppError.Unavailable)
    suspend fun paymentSelfDeclarationPdf(declaration: PaymentSelfDeclaration): Outcome<ByteArray> =
        Outcome.Failure(com.nunziotech.koradest.core.model.AppError.Unavailable)
    suspend fun certificatePdf(certificate: TaxCertificate): Outcome<ByteArray>
}

interface ConsentRepository {
    fun observeAll(): Flow<List<ConsentRecord>>
    suspend fun isGranted(type: ConsentType): Boolean
    suspend fun set(type: ConsentType, granted: Boolean): Outcome<Unit>
}

interface AuditRepository {
    fun observeRecent(limit: Int): Flow<List<AuditLogEntry>>
    suspend fun record(action: AuditAction, subject: String)
}

interface SettingsRepository {
    fun observe(): Flow<AppSettings>
    suspend fun update(transform: (AppSettings) -> AppSettings): Outcome<Unit>
}
