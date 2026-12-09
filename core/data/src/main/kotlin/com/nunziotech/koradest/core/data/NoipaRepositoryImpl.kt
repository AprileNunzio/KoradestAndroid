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
import com.nunziotech.koradest.core.model.PaymentSelfDeclaration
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
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.withLock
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
    private val syncMutex = kotlinx.coroutines.sync.Mutex()
    private val paymentSyncHelper = NoipaPaymentSyncHelper(api)
    private val stageSyncHelper = NoipaStageSyncHelper(
        api = api,
        dao = dao,
        archive = archive,
        clock = clock,
        payslipHistoryHelper = NoipaPayslipHistoryHelper(api),
        extrasSyncHelper = NoipaExtrasSyncHelper(api),
    )
    private val documentVault = NoipaDocumentVault(
        api = api,
        dao = dao,
        cipher = cipher,
        secureDirectory = secureDirectory,
        audit = audit,
        onUnauthorized = { signOut() },
    )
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

    override suspend fun sync(): Outcome<Unit> = syncMutex.withLock {
        performSync()
    }

    private suspend fun performSync(): Outcome<Unit> {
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

            emitProgress(NoipaSyncStage.RECENT_CONTRACTS_AND_PAYMENTS, 1, totalSteps)
            val schoolEnabledOutcome = bounded(StepMillis) { api.isSchoolModuleEnabled() }
            if (isUnauthorized(schoolEnabledOutcome)) {
                signOut()
                return Outcome.Failure(AppError.Unauthorized)
            }
            val schoolEnabled = schoolEnabledOutcome.getOrNull() != false
            val recentSchoolOutcome = if (schoolEnabled) {
                bounded(StepMillis) { api.schoolHistory(recentYears) }
            } else {
                Outcome.Success(emptyList())
            }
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
            val contractDetailsOutcome = bounded(DetailMillis) {
                paymentSyncHelper.fetchMissingContractDetails(
                    rows = updatedArchive.school,
                    existingDetails = updatedArchive.contractDetails,
                )
            }
            if (isUnauthorized(contractDetailsOutcome)) {
                signOut()
                return Outcome.Failure(AppError.Unauthorized)
            }
            val prefetchedContracts = contractDetailsOutcome.getOrNull().orEmpty()
            if (pendingDetails.isNotEmpty() || prefetchedContracts.isNotEmpty()) {
                val stored = guardedStorage {
                    archive.update {
                        it.merged(
                            newInstallmentDetails = pendingDetails,
                            newContractDetails = prefetchedContracts,
                            at = clock.instant(),
                        )
                    }
                }
                if (stored is Outcome.Failure) return stored
                anyStored = true
            }

            emitProgress(NoipaSyncStage.DOCUMENTS_AND_SALARY, 3, totalSteps)
            val stage4 = stageSyncHelper.syncDocumentsAndExtras(
                initialPayslips = initialPayslipsOutcome.getOrNull().orEmpty(),
                stepMillis = StepMillis,
            )
            outcomes += stage4.outcomes
            if (stage4.unauthorized) {
                signOut()
                return Outcome.Failure(AppError.Unauthorized)
            }
            if (outcomes.any { it is Outcome.Success }) anyStored = true

            if (schoolEnabled && olderYears.isNotEmpty()) {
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

    override suspend fun contractDetail(contractId: String): Outcome<Unit> {
        ensureSessionAlive()?.let { return it }
        return when (val outcome = api.contractDetail(contractId)) {
            is Outcome.Failure -> {
                if (outcome.error == AppError.Unauthorized) signOut()
                outcome
            }
            is Outcome.Success -> {
                val detail = outcome.value ?: return Outcome.Success(Unit)
                val stored = guardedStorage {
                    archive.update { current ->
                        current.merged(newContractDetails = listOf(detail), at = clock.instant())
                    }
                }
                if (stored is Outcome.Success) audit.record(AuditAction.PAYROLL_SYNC, Subject)
                stored
            }
        }
    }

    override suspend fun severanceDetail(tfrId: String): Outcome<Unit> {
        ensureSessionAlive()?.let { return it }
        return when (val outcome = api.severanceDetail(tfrId)) {
            is Outcome.Failure -> {
                if (outcome.error == AppError.Unauthorized) signOut()
                outcome
            }
            is Outcome.Success -> {
                val detail = outcome.value ?: return Outcome.Success(Unit)
                val stored = guardedStorage {
                    archive.update { current ->
                        current.merged(newSeveranceDetails = listOf(detail), at = clock.instant())
                    }
                }
                if (stored is Outcome.Success) audit.record(AuditAction.PAYROLL_SYNC, Subject)
                stored
            }
        }
    }

    override suspend fun loadPayslipsForYear(year: Int): Outcome<Unit> {
        ensureSessionAlive()?.let { return it }
        return when (val outcome = api.payslipsByYear(year)) {
            is Outcome.Failure -> {
                if (outcome.error == AppError.Unauthorized) signOut()
                outcome
            }
            is Outcome.Success -> {
                val stored = guardedStorage {
                    if (outcome.value.isNotEmpty()) {
                        dao.upsertPayslips(outcome.value.map { it.toEntity() })
                    }
                    archive.update { it.merged(newPayslipYears = listOf(year), at = clock.instant()) }
                }
                if (stored is Outcome.Success) audit.record(AuditAction.PAYROLL_SYNC, Subject)
                stored
            }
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

    private suspend fun ensureSessionAlive(): Outcome.Failure? {
        val alive = bounded(SessionCheckMillis) { api.isSessionAlive() }
        return when {
            alive is Outcome.Success && !alive.value -> {
                signOut()
                Outcome.Failure(AppError.Unauthorized)
            }
            alive is Outcome.Failure && alive.error == AppError.Unauthorized -> {
                signOut()
                alive
            }
            else -> null
        }
    }

    private suspend fun <T> bounded(limitMillis: Long, request: suspend () -> Outcome<T>): Outcome<T> =
        withTimeoutOrNull(limitMillis) { request() } ?: Outcome.Failure(AppError.Network)

    override suspend fun certificatePdf(certificate: TaxCertificate): Outcome<ByteArray> =
        documentVault.certificatePdf(certificate)

    override suspend fun payslipPdf(payslip: Payslip): Outcome<ByteArray> =
        documentVault.payslipPdf(payslip)

    override suspend fun payslipMessagePdf(payslip: Payslip, messageId: String): Outcome<ByteArray> =
        documentVault.payslipMessagePdf(payslip, messageId)

    override suspend fun paymentSelfDeclarationPdf(declaration: PaymentSelfDeclaration): Outcome<ByteArray> =
        documentVault.selfDeclarationPdf(declaration)

    private fun ticker(): Flow<Unit> = flow {
        while (true) {
            emit(Unit)
            delay(TickMillis)
        }
    }

    private companion object {
        const val Subject = "noipa"
        const val TickMillis = 15_000L
        const val SchoolHistoryYears = 30
        const val RecentYears = 1
        const val StepMillis = 45_000L
        const val DetailMillis = 40_000L
        const val SessionCheckMillis = 10_000L
    }
}
