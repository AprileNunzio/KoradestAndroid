package com.nunziotech.koradest.core.data

import com.nunziotech.koradest.core.database.dao.NoipaDao
import com.nunziotech.koradest.core.database.toEntity
import com.nunziotech.koradest.core.database.toModel
import com.nunziotech.koradest.core.domain.repository.AuditRepository
import com.nunziotech.koradest.core.domain.repository.NoipaRepository
import com.nunziotech.koradest.core.domain.repository.SessionState
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.AuditAction
import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.model.NoipaSnapshot
import com.nunziotech.koradest.core.model.NoipaSyncProgress
import com.nunziotech.koradest.core.model.NoipaSyncStage
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.PaymentReference
import com.nunziotech.koradest.core.model.Payslip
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
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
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
    @com.nunziotech.koradest.core.domain.ApplicationScope applicationScope: kotlinx.coroutines.CoroutineScope,
    @com.nunziotech.koradest.core.domain.IoDispatcher ioDispatcher: kotlinx.coroutines.CoroutineDispatcher,
) : NoipaRepository {

    private val syncProgress = MutableStateFlow(NoipaSyncProgress())
    private val paymentSyncHelper = NoipaPaymentSyncHelper(api)
    private val documentPrefetcher = NoipaDocumentPrefetcher(
        api = api,
        dao = dao,
        cipher = cipher,
        secureDirectory = secureDirectory,
        scope = applicationScope,
        ioDispatcher = ioDispatcher,
    )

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

    override fun observeSyncProgress(): Flow<NoipaSyncProgress> = syncProgress.asStateFlow()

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
        verified.getOrNull()?.let { profile ->
            guardedStorage { dao.upsertProfile(profile.toEntity()) }
        }
        audit.record(AuditAction.SESSION_LOGIN, Subject)
        return Outcome.Success(Unit)
    }

    override suspend fun signOut(): Outcome<Unit> {
        documentPrefetcher.cancel()
        val cleared = guardedStorage { sessions.clear() }
        webSession.clearWebState()
        audit.record(AuditAction.SESSION_LOGOUT, Subject)
        return cleared
    }

    override suspend fun sync(): Outcome<Unit> {
        val today = LocalDate.now(clock)
        val currentYear = today.year
        val existingArchive = archive.read()
        val recentCutoff = currentYear - RecentYears
        val recentYears = (currentYear downTo recentCutoff).toList()
        val alreadySyncedHistorical = existingArchive.syncedHistoricalYears +
            existingArchive.school.map { it.year }.filter { it < recentCutoff }
        val olderYears = ((recentCutoff - 1) downTo (currentYear - SchoolHistoryYears))
            .filterNot { it in alreadySyncedHistorical }
        val totalSteps = if (olderYears.isEmpty()) 4 else NoipaSyncProgress.TotalSyncSteps
        val outcomes = mutableListOf<Outcome<*>>()
        var anyStored = false

        try {
            // Stage 1: Profile + newest payslips (highest priority, visible within seconds)
            emitProgress(NoipaSyncStage.PROFILE_AND_PAYSLIPS, 0, totalSteps)
            val (profileOutcome, initialPayslipsOutcome) = coroutineScope {
                val profileJob = async { bounded(StepMillis) { api.profile() } }
                val payslipsJob = async { bounded(StepMillis) { api.payslips() } }
                profileJob.await() to payslipsJob.await()
            }
            outcomes += profileOutcome
            outcomes += initialPayslipsOutcome
            if (isUnauthorized(profileOutcome, initialPayslipsOutcome)) {
                signOut()
                return Outcome.Failure(AppError.Unauthorized)
            }
            val stage1Store = guardedStorage {
                profileOutcome.getOrNull()?.let { dao.upsertProfile(it.toEntity()) }
                initialPayslipsOutcome.getOrNull()?.takeIf { it.isNotEmpty() }?.let { list ->
                    dao.upsertPayslips(list.map { it.toEntity() })
                }
            }
            if (stage1Store is Outcome.Failure) return stage1Store
            if (profileOutcome is Outcome.Success || initialPayslipsOutcome is Outcome.Success) anyStored = true

            // Stage 2: Most recent school years (current contracts & upcoming payments)
            emitProgress(NoipaSyncStage.RECENT_CONTRACTS_AND_PAYMENTS, 1, totalSteps)
            val recentSchoolOutcome = bounded(StepMillis) { api.schoolHistory(recentYears) }
            outcomes += recentSchoolOutcome
            if (isUnauthorized(recentSchoolOutcome)) {
                signOut()
                return Outcome.Failure(AppError.Unauthorized)
            }
            val recentSchool = recentSchoolOutcome.getOrNull().orEmpty()
            if (recentSchool.isNotEmpty()) {
                val stored = guardedStorage {
                    archive.update { it.merged(newSchool = recentSchool, at = clock.instant()) }
                }
                if (stored is Outcome.Failure) return stored
                anyStored = true
            }

            emitProgress(NoipaSyncStage.PAYMENT_DETAILS, 2, totalSteps)
            val currentArchive = archive.read()
            val syncRows = if (recentSchool.isNotEmpty()) recentSchool else currentArchive.school
            var chunkStorageFailure: Outcome.Failure? = null
            val paymentsOutcome = bounded(DetailMillis) {
                paymentSyncHelper.fetchRecentOrderSummaries(syncRows, currentArchive.payments, today) { chunk ->
                    val stored = guardedStorage {
                        archive.update { it.merged(newPayments = chunk, at = clock.instant()) }
                    }
                    if (stored is Outcome.Failure && chunkStorageFailure == null) {
                        chunkStorageFailure = stored
                    } else if (stored is Outcome.Success) {
                        anyStored = true
                    }
                }
            }
            chunkStorageFailure?.let { return it }
            outcomes += paymentsOutcome
            if (isUnauthorized(paymentsOutcome)) {
                signOut()
                return Outcome.Failure(AppError.Unauthorized)
            }
            val updatedArchive = archive.read()
            val pendingInstallmentOutcome = bounded(DetailMillis) {
                paymentSyncHelper.fetchPendingInstallmentDetails(
                    rows = updatedArchive.school,
                    payments = updatedArchive.payments,
                    payslips = initialPayslipsOutcome.getOrNull().orEmpty(),
                    existingDetails = updatedArchive.installmentDetails,
                    today = today,
                )
            }
            if (isUnauthorized(pendingInstallmentOutcome)) {
                signOut()
                return Outcome.Failure(AppError.Unauthorized)
            }
            val pendingDetails = pendingInstallmentOutcome.getOrNull().orEmpty()
            if (pendingDetails.isNotEmpty()) {
                val stored = guardedStorage {
                    archive.update { it.merged(newInstallmentDetails = pendingDetails, at = clock.instant()) }
                }
                if (stored is Outcome.Failure) return stored
                anyStored = true
            }

            // Stage 4: CU certificates, annual salary, personal records, and extra payslip history
            emitProgress(NoipaSyncStage.DOCUMENTS_AND_SALARY, 3, totalSteps)
            val stage4Failure = coroutineScope {
                val certJob = async {
                    bounded(StepMillis) { api.certificates() }.also { res ->
                        res.getOrNull()?.takeIf { it.isNotEmpty() }?.let { list ->
                            guardedStorage { dao.upsertCertificates(list.map { it.toEntity() }) }
                        }
                    }
                }
                val recordsJob = async {
                    bounded(StepMillis) { api.personalRecords() }.also { res ->
                        res.getOrNull()?.takeIf { it.isNotEmpty() }?.let { list ->
                            guardedStorage { archive.update { it.merged(newRecords = list, at = clock.instant()) } }
                        }
                    }
                }
                val salariesJob = async {
                    bounded(StepMillis) { api.salaryHistory() }.also { res ->
                        res.getOrNull()?.takeIf { it.isNotEmpty() }?.let { list ->
                            guardedStorage { archive.update { it.merged(newSalaries = list, at = clock.instant()) } }
                        }
                    }
                }
                val extraPayslipsJob = async {
                    bounded(StepMillis) { extraPayslipHistory(initialPayslipsOutcome.getOrNull().orEmpty()) }.also { res ->
                        res.getOrNull()?.takeIf { it.isNotEmpty() }?.let { list ->
                            guardedStorage { dao.upsertPayslips(list.map { it.toEntity() }) }
                        }
                    }
                }
                val cert = certJob.await()
                val rec = recordsJob.await()
                val sal = salariesJob.await()
                val extra = extraPayslipsJob.await()
                outcomes += listOf(cert, rec, sal, extra)
                when {
                    isUnauthorized(cert) -> Outcome.Failure(AppError.Unauthorized)
                    else -> null
                }
            }
            if (stage4Failure != null) {
                signOut()
                return stage4Failure
            }
            if (outcomes.any { it is Outcome.Success }) anyStored = true

            if (olderYears.isNotEmpty()) {
                emitProgress(NoipaSyncStage.ARCHIVE_HISTORY, 4, totalSteps)
                val historyOutcome = paymentSyncHelper.syncOlderSchoolYears(olderYears, StepMillis) { rows, years ->
                    guardedStorage {
                        archive.update {
                            it.merged(
                                newSchool = rows,
                                newSyncedHistoricalYears = years,
                                at = clock.instant(),
                            )
                        }
                    }
                }
                when (historyOutcome) {
                    is Outcome.Failure -> {
                        if (historyOutcome.error == AppError.Unauthorized) signOut()
                        return historyOutcome
                    }
                    is Outcome.Success -> if (historyOutcome.value) anyStored = true
                }
            }

            // Stamp syncedAt even if archive sections were empty
            val stamp = guardedStorage {
                archive.update { it.merged(at = clock.instant()) }
            }
            if (stamp is Outcome.Failure) return stamp

            val failures = outcomes.filterIsInstance<Outcome.Failure>()
            return if (!anyStored && failures.isNotEmpty()) {
                failures.first()
            } else {
                audit.record(AuditAction.PAYROLL_SYNC, Subject)
                if (sessions.cookieHeader() != null) {
                    val storedPayslips = dao.observePayslips().first().map { it.toModel() }
                    val storedCertificates = dao.observeCertificates().first().map { it.toModel() }
                    documentPrefetcher.startInBackground(storedPayslips, storedCertificates)
                }
                failures.firstOrNull { it.error != AppError.Unavailable && it.error != AppError.Unauthorized }
                    ?: Outcome.Success(Unit)
            }
        } finally {
            syncProgress.value = NoipaSyncProgress()
        }
    }

    private fun emitProgress(stage: NoipaSyncStage, completed: Int, total: Int) {
        syncProgress.value = NoipaSyncProgress(
            active = true,
            stage = stage,
            completedSteps = completed,
            totalSteps = total,
        )
    }

    private fun isUnauthorized(vararg results: Outcome<*>): Boolean =
        results.filterIsInstance<Outcome.Failure>().any { it.error == AppError.Unauthorized }

    private suspend fun extraPayslipHistory(initial: List<Payslip>): Outcome<List<Payslip>> {
        val collected = LinkedHashMap<String, Payslip>()
        initial.forEach { collected[it.id] = it }
        var attempt = 1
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

    override suspend fun installmentDetail(periodKey: String, detailRef: List<String>): Outcome<Unit> =
        when (val outcome = api.installmentDetail(periodKey, detailRef)) {
            is Outcome.Failure -> outcome
            is Outcome.Success -> {
                val detail = outcome.value ?: return Outcome.Success(Unit)
                val stored = guardedStorage {
                    archive.update { current ->
                        current.copy(
                            installmentDetails = current.installmentDetails
                                .filterNot { it.periodKey == periodKey } + detail,
                        )
                    }
                }
                if (stored is Outcome.Success) audit.record(AuditAction.PAYROLL_SYNC, Subject)
                stored
            }
        }

    override suspend fun verifyPendingInstallments(): Outcome<Int> {
        val today = LocalDate.now(clock)
        val currentArchive = archive.read()
        val payslips = dao.observePayslips().first().map { it.toModel() }
        val outcome = bounded(DetailMillis) {
            paymentSyncHelper.verifyPending(currentArchive, payslips, today)
        }
        return when (outcome) {
            is Outcome.Failure -> {
                if (outcome.error == AppError.Unauthorized) signOut()
                outcome
            }
            is Outcome.Success -> {
                val batch = outcome.value
                if (batch.updatedCount > 0) {
                    val stored = guardedStorage {
                        archive.update {
                            it.merged(
                                newPayments = batch.payments,
                                newInstallmentDetails = batch.installmentDetails,
                                at = clock.instant(),
                            )
                        }
                    }
                    if (stored is Outcome.Failure) return stored
                    audit.record(AuditAction.PAYROLL_SYNC, Subject)
                }
                Outcome.Success(batch.updatedCount)
            }
        }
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
        const val SchoolHistoryYears = 30
        const val RecentYears = 1
        const val StepMillis = 45_000L
        const val DetailMillis = 40_000L
    }
}
