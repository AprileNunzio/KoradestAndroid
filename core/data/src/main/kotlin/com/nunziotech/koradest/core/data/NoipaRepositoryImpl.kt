package com.nunziotech.koradest.core.data

import com.nunziotech.koradest.core.database.dao.NoipaDao
import com.nunziotech.koradest.core.database.toEntity
import com.nunziotech.koradest.core.database.toModel
import com.nunziotech.koradest.core.domain.repository.AuditRepository
import com.nunziotech.koradest.core.domain.repository.NoipaRepository
import com.nunziotech.koradest.core.domain.repository.SessionState
import com.nunziotech.koradest.core.model.AnnualSalary
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.SchoolPayrollRow
import com.nunziotech.koradest.core.model.SchoolPayrollSection
import com.nunziotech.koradest.core.model.AuditAction
import com.nunziotech.koradest.core.model.NoipaSnapshot
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.NoipaProfile
import com.nunziotech.koradest.core.model.TaxCertificate
import com.nunziotech.koradest.core.model.UpcomingPayment
import com.nunziotech.koradest.core.model.Payslip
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
        audit.record(AuditAction.SESSION_LOGIN, Subject)
        return Outcome.Success(Unit)
    }

    override suspend fun signOut(): Outcome<Unit> {
        val cleared = guardedStorage { sessions.clear() }
        webSession.clearWebState()
        audit.record(AuditAction.SESSION_LOGOUT, Subject)
        return cleared
    }

    override suspend fun sync(): Outcome<Unit> {
        val results = coroutineScope {
            val profile = async { api.profile() }
            val payslips = async { api.payslips() }
            val certificates = async { api.certificates() }
            val upcoming = async { api.upcomingPayments() }
            listOf(profile.await(), payslips.await(), certificates.await(), upcoming.await())
        }
        results.filterIsInstance<Outcome.Failure>().firstOrNull()?.let { failure ->
            if (failure.error == AppError.Unauthorized) signOut()
            return failure
        }
        @Suppress("UNCHECKED_CAST")
        val profile = (results[0] as Outcome.Success<NoipaProfile?>).value
        @Suppress("UNCHECKED_CAST")
        val payslips = (results[1] as Outcome.Success<List<Payslip>>).value
        @Suppress("UNCHECKED_CAST")
        val certificates = (results[2] as Outcome.Success<List<TaxCertificate>>).value
        @Suppress("UNCHECKED_CAST")
        val upcoming = (results[3] as Outcome.Success<List<UpcomingPayment>>).value
        val stored = guardedStorage {
            dao.replaceSnapshot(
                profile = profile?.toEntity(),
                payslips = payslips.map { it.toEntity() },
                certificates = certificates.map { it.toEntity() },
                upcoming = upcoming.map { it.toEntity() },
            )
        }
        if (stored is Outcome.Failure) return stored
        audit.record(AuditAction.PAYROLL_SYNC, Subject)
        return Outcome.Success(Unit)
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
        when (val downloaded = api.payslipPdf(payslip.indexName, payslip.id)) {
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
