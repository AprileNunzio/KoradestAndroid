package com.nunziotech.koradest.core.data

import com.nunziotech.koradest.core.database.dao.NoipaDao
import com.nunziotech.koradest.core.database.toEntity
import com.nunziotech.koradest.core.database.toModel
import com.nunziotech.koradest.core.domain.calc.SchoolRecords
import com.nunziotech.koradest.core.domain.repository.AuditRepository
import com.nunziotech.koradest.core.domain.repository.NoipaRepository
import com.nunziotech.koradest.core.domain.repository.SessionState
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.AuditAction
import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.model.NoipaSnapshot
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.PaymentDetail
import com.nunziotech.koradest.core.model.PaymentReference
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.SchoolPayrollRow
import com.nunziotech.koradest.core.model.TaxCertificate
import com.nunziotech.koradest.core.model.getOrNull
import com.nunziotech.koradest.core.network.NoipaApi
import com.nunziotech.koradest.core.network.NoipaSessionStore
import com.nunziotech.koradest.core.network.WebSession
import com.nunziotech.koradest.core.security.SecureFiles
import com.nunziotech.koradest.core.security.StreamingFileCipher
import java.io.File
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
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
import kotlinx.coroutines.withTimeoutOrNull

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
    private val archive: NoipaArchiveStore,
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

    override fun observeArchive(): Flow<NoipaArchive> = archive.observe()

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
        val years = schoolYears()
        val profileRequest = async { bounded(StepMillis) { api.profile() } }
        val payslipsRequest = async { bounded(StepMillis) { payslipHistory() } }
        val certificatesRequest = async { bounded(StepMillis) { api.certificates() } }
        val recordsRequest = async { bounded(StepMillis) { api.personalRecords() } }
        val salariesRequest = async { bounded(StepMillis) { api.salaryHistory() } }
        val schoolRequest = async { bounded(SchoolMillis) { api.schoolHistory(years) } }
        val profile = profileRequest.await()
        val payslips = payslipsRequest.await()
        val certificates = certificatesRequest.await()
        val records = recordsRequest.await()
        val salaries = salariesRequest.await()
        val school = schoolRequest.await()
        val payments = bounded(DetailMillis) { paymentHistory(school.getOrNull().orEmpty()) }
        val results = listOf(profile, payslips, certificates, records, salaries, school, payments)
        val failures = results.filterIsInstance<Outcome.Failure>()
        val unauthorized = listOf(profile, payslips, certificates)
            .filterIsInstance<Outcome.Failure>()
            .firstOrNull { it.error == AppError.Unauthorized }
        when {
            unauthorized != null -> {
                signOut()
                unauthorized
            }
            failures.size >= results.size - 1 && payments.getOrNull().isNullOrEmpty() -> failures.first()
            else -> {
                val stored = guardedStorage {
                    dao.replaceSnapshot(
                        profile = profile.getOrNull()?.toEntity(),
                        payslips = payslips.getOrNull().orEmpty().map { it.toEntity() },
                        certificates = certificates.getOrNull().orEmpty().map { it.toEntity() },
                        upcoming = emptyList(),
                    )
                    archive.update { current ->
                        current.merged(
                            newRecords = records.getOrNull().orEmpty(),
                            newSalaries = salaries.getOrNull().orEmpty(),
                            newSchool = school.getOrNull().orEmpty(),
                            newPayments = payments.getOrNull().orEmpty(),
                            at = clock.instant(),
                        )
                    }
                }
                if (stored is Outcome.Failure) {
                    stored
                } else {
                    audit.record(AuditAction.PAYROLL_SYNC, Subject)
                    listOf(profile, payslips, certificates, records, salaries, school)
                        .filterIsInstance<Outcome.Failure>()
                        .firstOrNull { it.error != AppError.Unavailable && it.error != AppError.Unauthorized }
                        ?: Outcome.Success(Unit)
                }
            }
        }
    }

    private suspend fun payslipHistory(): Outcome<List<Payslip>> {
        val collected = LinkedHashMap<String, Payslip>()
        var attempt = 0
        while (attempt < HistoryAttempts && collected.values.distinctBy { it.referenceMonth.year }.size < 2) {
            when (val outcome = api.payslips()) {
                is Outcome.Failure -> return if (collected.isEmpty()) outcome else Outcome.Success(collected.values.toList())
                is Outcome.Success -> outcome.value.forEach { collected[it.id] = it }
            }
            attempt++
        }
        return Outcome.Success(collected.values.toList())
    }

    override suspend fun paymentDetail(reference: PaymentReference): Outcome<Unit> =
        when (val outcome = api.paymentDetails(listOf(reference))) {
            is Outcome.Failure -> outcome
            is Outcome.Success -> if (outcome.value.isEmpty()) {
                Outcome.Failure(AppError.Unavailable)
            } else {
                val stored = guardedStorage {
                    archive.update { current ->
                        current.copy(payments = current.payments.filterNot { it.reference == reference } + outcome.value)
                    }
                }
                if (stored is Outcome.Success) audit.record(AuditAction.PAYROLL_SYNC, Subject)
                stored
            }
        }

    private suspend fun paymentHistory(rows: List<SchoolPayrollRow>): Outcome<List<PaymentDetail>> {
        val today = LocalDate.now(clock)
        val oldest = YearMonth.from(today).minusMonths(DetailMonths)
        val settled = archive.read().payments
            .filter { detail -> !detail.isOutdated && detail.collectedOn != null }
            .map { it.reference }
            .toSet()
        val wanted = SchoolRecords.payments(rows)
            .filter { it.paidIn >= oldest }
            .mapNotNull { it.reference }
            .distinct()
            .filterNot { it in settled }
            .take(DetailBatch)
        return api.paymentDetails(wanted)
    }

    private suspend fun schoolYears(): List<Int> {
        val current = LocalDate.now(clock).year
        val known = archive.read().school.isNotEmpty()
        return (current downTo current - if (known) RecentYears else SchoolHistoryYears).toList()
    }

    private suspend fun <T> bounded(limitMillis: Long, request: suspend () -> Outcome<T>): Outcome<T> =
        withTimeoutOrNull(limitMillis) { request() } ?: Outcome.Failure(AppError.Network)

    override suspend fun certificatePdf(certificate: TaxCertificate): Outcome<ByteArray> = withContext(Dispatchers.IO) {
        cachedPdf(
            file = PayslipFiles.certificate(secureDirectory, certificate.id),
            associatedData = "certificate:${certificate.id}",
            subject = certificate.id,
            download = { api.certificatePdf(certificate.id) },
        )
    }

    override suspend fun payslipPdf(payslip: Payslip): Outcome<ByteArray> = withContext(Dispatchers.IO) {
        cachedPdf(
            file = PayslipFiles.file(secureDirectory, payslip.id),
            associatedData = "payslip:${payslip.id}",
            subject = payslip.id,
            download = { api.payslipPdf(payslip.id) },
            stored = { dao.setPdfStored(payslip.id, true) },
        )
    }

    private suspend fun cachedPdf(
        file: File,
        associatedData: String,
        subject: String,
        download: suspend () -> Outcome<ByteArray>,
        stored: suspend () -> Unit = {},
    ): Outcome<ByteArray> {
        if (file.exists()) {
            val cached = guardedStorage { cipher.readDecrypted(file, associatedData) }
            if (cached is Outcome.Success) {
                audit.record(AuditAction.PAYSLIP_PDF_OPENED, subject)
                return cached
            }
            file.delete()
        }
        return when (val downloaded = download()) {
            is Outcome.Failure -> {
                if (downloaded.error == AppError.Unauthorized) signOut()
                downloaded
            }
            is Outcome.Success -> {
                val saved = guardedStorage {
                    cipher.encrypt(downloaded.value.inputStream(), file, associatedData)
                    stored()
                }
                if (saved is Outcome.Failure) {
                    saved
                } else {
                    audit.record(AuditAction.PAYSLIP_PDF_OPENED, subject)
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
        const val HistoryAttempts = 3
        const val SchoolHistoryYears = 11
        const val DetailMonths = 12L
        const val DetailBatch = 8
        const val RecentYears = 1
        const val StepMillis = 45_000L
        const val SchoolMillis = 90_000L
        const val DetailMillis = 40_000L
    }
}
