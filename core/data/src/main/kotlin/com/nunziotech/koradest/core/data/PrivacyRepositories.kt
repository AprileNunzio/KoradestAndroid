package com.nunziotech.koradest.core.data

import com.nunziotech.koradest.core.database.KoradestDatabase
import com.nunziotech.koradest.core.database.dao.RetentionDao
import com.nunziotech.koradest.core.database.toKey
import com.nunziotech.koradest.core.domain.repository.AbsenceRepository
import com.nunziotech.koradest.core.domain.repository.AuditRepository
import com.nunziotech.koradest.core.domain.repository.BudgetRepository
import com.nunziotech.koradest.core.domain.repository.ConsentRepository
import com.nunziotech.koradest.core.domain.repository.ErasureRepository
import com.nunziotech.koradest.core.domain.repository.ExportRepository
import com.nunziotech.koradest.core.domain.repository.FamilyPlanRepository
import com.nunziotech.koradest.core.domain.repository.NoipaRepository
import com.nunziotech.koradest.core.domain.repository.OnboardingRepository
import com.nunziotech.koradest.core.domain.repository.RetentionRepository
import com.nunziotech.koradest.core.domain.repository.SchoolRepository
import com.nunziotech.koradest.core.domain.repository.SettingsRepository
import com.nunziotech.koradest.core.domain.repository.VaultRepository
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.AuditAction
import com.nunziotech.koradest.core.model.ExportFormat
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.network.WebSession
import com.nunziotech.koradest.core.security.PassphraseCipher
import com.nunziotech.koradest.core.security.SecureEraser
import com.nunziotech.koradest.core.security.SecureFiles
import com.nunziotech.koradest.core.security.SecurePreferences
import com.nunziotech.koradest.core.security.StreamingFileCipher
import com.nunziotech.koradest.module.family.FamilyApi
import com.nunziotech.koradest.module.profile.ProfileApi
import com.nunziotech.koradest.module.scoring.ScoringApi
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.security.GeneralSecurityException
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import java.util.Base64
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString

@Singleton
internal class PreferencesOnboardingRepository @Inject constructor(
    private val preferences: SecurePreferences,
) : OnboardingRepository {
    override fun observeCompleted(): Flow<Boolean> = preferences.observeBoolean(Key, false)

    override suspend fun complete(): Outcome<Unit> = guardedStorage { preferences.putBoolean(Key, true) }

    private companion object {
        const val Key = "onboarding.completed"
    }
}

@Singleton
internal class ExportRepositoryImpl @Inject constructor(
    private val school: SchoolRepository,
    private val absences: AbsenceRepository,
    private val budget: BudgetRepository,
    private val noipa: NoipaRepository,
    private val familyPlan: FamilyPlanRepository,
    private val consents: ConsentRepository,
    private val settings: SettingsRepository,
    private val audit: AuditRepository,
    private val profile: ProfileApi,
    private val family: FamilyApi,
    private val scoring: ScoringApi,
    private val vault: VaultRepository,
    private val fileCipher: StreamingFileCipher,
    @SecureFiles private val secureDirectory: File,
    private val pdfWriter: ExportPdfWriter,
    private val cipher: PassphraseCipher,
    private val clock: Clock,
) : ExportRepository {

    override suspend fun export(format: ExportFormat, passphrase: CharArray, sink: OutputStream): Outcome<Unit> =
        withContext(Dispatchers.Default) {
            try {
                val document = collect(includeBinaries = format == ExportFormat.JSON)
                val plain = when (format) {
                    ExportFormat.JSON -> ExportDocument.Format.encodeToString(document).toByteArray(Charsets.UTF_8)
                    ExportFormat.PDF -> pdfWriter.write(document)
                }
                val container = cipher.encrypt(plain, passphrase)
                plain.fill(0)
                withContext(Dispatchers.IO) {
                    sink.write(container)
                    sink.flush()
                }
                audit.record(AuditAction.DATA_EXPORT, format.name)
                Outcome.Success(Unit)
            } catch (_: GeneralSecurityException) {
                Outcome.Failure(AppError.Security)
            } catch (_: IOException) {
                Outcome.Failure(AppError.Storage)
            } finally {
                passphrase.fill('\u0000')
            }
        }

    private suspend fun collect(includeBinaries: Boolean): ExportDocument {
        val snapshot = noipa.observeSnapshot().first()
        val vaultDocs = vault.observeAll().first()
        val encoder = Base64.getEncoder()
        var totalBinaryBytes = 0L
        val vaultFiles = linkedMapOf<String, String>()
        val payslipPdfs = linkedMapOf<String, String>()
        val certificatePdfs = linkedMapOf<String, String>()
        if (includeBinaries) {
            for (doc in vaultDocs) {
                val bytes = (vault.readBytes(doc.id) as? Outcome.Success)?.value ?: continue
                if (totalBinaryBytes + bytes.size > MaxEmbeddedBinaryBytes) continue
                vaultFiles[doc.id] = encoder.encodeToString(bytes)
                totalBinaryBytes += bytes.size
            }
            withContext(Dispatchers.IO) {
                for (payslip in snapshot.payslips) {
                    val file = PayslipFiles.file(secureDirectory, payslip.id)
                    if (!file.exists()) continue
                    val bytes = runCatching { fileCipher.readDecrypted(file, "payslip:${payslip.id}") }.getOrNull() ?: continue
                    if (totalBinaryBytes + bytes.size > MaxEmbeddedBinaryBytes) continue
                    payslipPdfs[payslip.id] = encoder.encodeToString(bytes)
                    totalBinaryBytes += bytes.size
                }
                for (cert in snapshot.certificates) {
                    val file = PayslipFiles.certificate(secureDirectory, cert.id)
                    if (!file.exists()) continue
                    val bytes = runCatching { fileCipher.readDecrypted(file, "certificate:${cert.id}") }.getOrNull() ?: continue
                    if (totalBinaryBytes + bytes.size > MaxEmbeddedBinaryBytes) continue
                    certificatePdfs[cert.id] = encoder.encodeToString(bytes)
                    totalBinaryBytes += bytes.size
                }
            }
        }
        return ExportDocument(
            formatVersion = ExportDocument.CurrentVersion,
            generatedAt = clock.instant(),
            school = school.observe().first(),
            absences = absences.observeAll().first(),
            budgetEntries = budget.observeEntries().first(),
            salaryConfig = budget.observeSalaryConfig().first(),
            noipa = snapshot,
            noipaArchive = noipa.observeArchive().first(),
            familyPlan = familyPlan.observe().first(),
            consents = consents.observeAll().first(),
            settings = settings.observe().first(),
            auditLog = audit.observeRecent(AuditLimit).first(),
            personalProfile = profile.observe().first(),
            familyLedger = family.observeLedger().first(),
            scoringProfile = scoring.observe().first(),
            vaultDocuments = vaultDocs,
            vaultFilesBase64 = vaultFiles,
            payslipPdfsBase64 = payslipPdfs,
            certificatePdfsBase64 = certificatePdfs,
        )
    }

    private companion object {
        const val AuditLimit = 100_000
        const val MaxEmbeddedBinaryBytes = 32L * 1024L * 1024L
    }
}

@Singleton
internal class ErasureRepositoryImpl @Inject constructor(
    private val database: KoradestDatabase,
    private val eraser: SecureEraser,
    private val webSession: WebSession,
) : ErasureRepository {

    override suspend fun eraseAll(): Outcome<Unit> = withContext(Dispatchers.IO) {
        database.close()
        webSession.clearWebState()
        val report = eraser.eraseAll()
        if (report.complete) Outcome.Success(Unit) else Outcome.Failure(AppError.Security)
    }
}

@Singleton
internal class RetentionRepositoryImpl @Inject constructor(
    private val dao: RetentionDao,
    @SecureFiles private val secureDirectory: File,
    private val archive: NoipaArchiveStore,
) : RetentionRepository {

    override suspend fun purgeBefore(cutoff: LocalDate): Outcome<Int> = guardedStorage {
        val referenceKey = YearMonth.from(cutoff).toKey()
        dao.payslipIdsBefore(referenceKey).forEach { id -> PayslipFiles.file(secureDirectory, id).delete() }
        PayslipFiles.certificates(secureDirectory).deleteRecursively()
        archive.update { it.since(cutoff.year) }
        dao.purgeBefore(cutoff.toEpochDay(), referenceKey, cutoff.year)
    }
}
