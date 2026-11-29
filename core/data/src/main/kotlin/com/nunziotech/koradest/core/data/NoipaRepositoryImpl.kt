package com.nunziotech.koradest.core.data

import com.nunziotech.koradest.core.database.dao.NoipaDao
import com.nunziotech.koradest.core.database.toEntity
import com.nunziotech.koradest.core.database.toModel
import com.nunziotech.koradest.core.domain.repository.AuditRepository
import com.nunziotech.koradest.core.domain.repository.NoipaRepository
import com.nunziotech.koradest.core.domain.repository.SessionState
import com.nunziotech.koradest.core.model.AnnualSalary
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.AuditAction
import com.nunziotech.koradest.core.model.NoipaRecord
import com.nunziotech.koradest.core.model.NoipaSnapshot
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.SchoolPayrollRow
import com.nunziotech.koradest.core.model.SchoolPayrollSection
import com.nunziotech.koradest.core.model.TaxCertificate
import com.nunziotech.koradest.core.model.getOrNull
import com.nunziotech.koradest.core.network.NoipaApi
import com.nunziotech.koradest.core.network.NoipaSessionStore
import com.nunziotech.koradest.core.network.WebSession
import com.nunziotech.koradest.core.security.SecureFiles
import com.nunziotech.koradest.core.security.StreamingFileCipher
import java.io.File
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@Singleton
internal class NoipaRepositoryImpl @Inject constructor(
    private val api: NoipaApi,
    private val sessions: NoipaSessionStore,
    private val webSession: WebSession,
    private val dao: NoipaDao,
    private val cipher: StreamingFileCipher,
    @SecureFiles private val secureDirectory: File,
    private val audit: AuditRepository,
    private val clock: Clock,
) : NoipaRepository {

    override fun observeSnapshot(): Flow<NoipaSnapshot> = combine(
        dao.observeProfile(),
        dao.observePayslips(),
        dao.observeCertificates(),
        dao.observeUpcomingPayments(),
    ) { profile, payslips, certificates, upcoming ->
        NoipaSnapshot(
            profile = profile?.toModel(),
            payslips = payslips.map { it.toModel() },
            certificates = certificates.map { it.toModel() },
            upcomingPayments = upcoming.map { it.toModel() },
        )
    }

    override fun observeSession(): Flow<SessionState> = combine(sessions.observeExpiry(), ticker()) { expiry, _ ->
        if (expiry != null && clock.instant().isBefore(expiry)) SessionState.Active(expiry) else SessionState.SignedOut
    }

    override suspend fun captureSession(): Outcome<Unit> {
        val header = webSession.captureCookieHeader() ?: return Outcome.Failure(AppError.Unauthorized)
        val saved = guardedStorage { sessions.save(header) }
        if (saved is Outcome.Failure) return saved
        val verified = api.profile()
        if (verified is Outcome.Failure && verified.error != AppError.Parsing) {
            guardedStorage { sessions.clear() }
            return verified
        }
        audit.record(AuditAction.SESSION_LOGIN, Subject)
        return Outcome.Success(Unit)
    }

    override suspend fun signOut(): Outcome<Unit> {
        val cleared = guardedStorage { sessions.clear() }
        webSession.clearWebState()
        audit.record(AuditAction.SESSION_LOGOUT, Subject)
        return cleared
    }

    override suspend fun sync(): Outcome<Unit> = coroutineScope {
        val profileRequest = async { api.profile() }
        val payslipsRequest = async { api.payslips() }
        val certificatesRequest = async { api.certificates() }
        val profile = profileRequest.await()
        val payslips = payslipsRequest.await()
        val certificates = certificatesRequest.await()
        val results = listOf(profile, payslips, certificates)
        val failures = results.filterIsInstance<Outcome.Failure>()
        val unauthorized = failures.firstOrNull { it.error == AppError.Unauthorized }
        when {
            unauthorized != null -> {
                signOut()
                unauthorized
            }
            failures.size == results.size -> failures.first()
            else -> {
                val stored = guardedStorage {
                    dao.replaceSnapshot(
                        profile = profile.getOrNull()?.toEntity(),
                        payslips = payslips.getOrNull().orEmpty().map { it.toEntity() },
                        certificates = certificates.getOrNull().orEmpty().map { it.toEntity() },
                        upcoming = emptyList(),
                    )
                }
                if (stored is Outcome.Failure) {
                    stored
                } else {
                    audit.record(AuditAction.PAYROLL_SYNC, Subject)
                    failures.firstOrNull() ?: Outcome.Success(Unit)
                }
            }
        }
    }

    override suspend fun personalRecords(): Outcome<List<NoipaRecord>> {
        val outcome = api.personalRecords()
        if (outcome is Outcome.Failure && outcome.error == AppError.Unauthorized) signOut()
        if (outcome is Outcome.Success) audit.record(AuditAction.PAYROLL_SYNC, Subject)
        return outcome
    }

    override suspend fun certificatePdf(certificate: TaxCertificate): Outcome<ByteArray> {
        val outcome = api.certificatePdf(certificate.id)
        if (outcome is Outcome.Failure && outcome.error == AppError.Unauthorized) signOut()
        if (outcome is Outcome.Success) audit.record(AuditAction.PAYSLIP_PDF_OPENED, certificate.id)
        return outcome
    }

    override suspend fun annualSalary(year: Int): Outcome<AnnualSalary> {
        val outcome = api.annualSalary(year)
        if (outcome is Outcome.Failure && outcome.error == AppError.Unauthorized) signOut()
        if (outcome is Outcome.Success) audit.record(AuditAction.PAYROLL_SYNC, Subject)
        return outcome
    }

    override suspend fun schoolPayroll(section: SchoolPayrollSection, year: Int): Outcome<List<SchoolPayrollRow>> {
        val outcome = api.schoolPayroll(section, year)
        if (outcome is Outcome.Failure && outcome.error == AppError.Unauthorized) signOut()
        if (outcome is Outcome.Success) audit.record(AuditAction.PAYROLL_SYNC, Subject)
        return outcome
    }

    override suspend fun payslipPdf(payslip: Payslip): Outcome<ByteArray> = withContext(Dispatchers.IO) {
        val file = PayslipFiles.file(secureDirectory, payslip.id)
        val associatedData = "payslip:${payslip.id}"
        if (file.exists()) {
            val cached = guardedStorage { cipher.readDecrypted(file, associatedData) }
            if (cached is Outcome.Success) {
                audit.record(AuditAction.PAYSLIP_PDF_OPENED, payslip.id)
                return@withContext cached
            }
            file.delete()
        }
        when (val downloaded = api.payslipPdf(payslip.id)) {
            is Outcome.Failure -> {
                if (downloaded.error == AppError.Unauthorized) signOut()
                downloaded
            }
            is Outcome.Success -> {
                val saved = guardedStorage {
                    cipher.encrypt(downloaded.value.inputStream(), file, associatedData)
                    dao.setPdfStored(payslip.id, true)
                }
                if (saved is Outcome.Failure) {
                    saved
                } else {
                    audit.record(AuditAction.PAYSLIP_PDF_OPENED, payslip.id)
                    downloaded
                }
            }
        }
    }

    private fun ticker(): Flow<Unit> = flow {
        while (true) {
            emit(Unit)
            delay(TickMillis)
        }
    }

    private companion object {
        const val Subject = "noipa"
        const val TickMillis = 15_000L
    }
}
