package com.nunziotech.koradest.core.data

import androidx.room.withTransaction
import com.nunziotech.koradest.core.database.KoradestDatabase
import com.nunziotech.koradest.core.database.toEntity
import com.nunziotech.koradest.core.domain.repository.AuditRepository
import com.nunziotech.koradest.core.domain.repository.FamilyPlanRepository
import com.nunziotech.koradest.core.domain.repository.RestoreRepository
import com.nunziotech.koradest.core.domain.repository.SettingsRepository
import com.nunziotech.koradest.core.domain.repository.VaultRepository
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.AuditAction
import com.nunziotech.koradest.core.model.BackupSummary
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.security.PassphraseCipher
import com.nunziotech.koradest.core.security.SecureFiles
import com.nunziotech.koradest.core.security.StreamingFileCipher
import com.nunziotech.koradest.module.family.FamilyStore
import com.nunziotech.koradest.module.profile.ProfileStore
import com.nunziotech.koradest.module.scoring.ScoringStore
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.GeneralSecurityException
import java.util.Base64
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

@Singleton
internal class RestoreRepositoryImpl @Inject constructor(
    private val database: KoradestDatabase,
    private val archive: NoipaArchiveStore,
    private val familyPlan: FamilyPlanRepository,
    private val settings: SettingsRepository,
    private val audit: AuditRepository,
    private val profileStore: ProfileStore,
    private val familyStore: FamilyStore,
    private val scoringStore: ScoringStore,
    private val vault: VaultRepository,
    private val fileCipher: StreamingFileCipher,
    @SecureFiles private val secureDirectory: File,
    private val cipher: PassphraseCipher,
) : RestoreRepository {

    private val decoder = Json {
        ignoreUnknownKeys = true
    }

    override suspend fun inspect(passphrase: CharArray, source: InputStream): Outcome<BackupSummary> =
        decode(passphrase, source).let { outcome ->
            when (outcome) {
                is Outcome.Success -> Outcome.Success(outcome.value.toSummary())
                is Outcome.Failure -> outcome
            }
        }

    override suspend fun restore(passphrase: CharArray, source: InputStream): Outcome<BackupSummary> =
        when (val decoded = decode(passphrase, source)) {
            is Outcome.Failure -> decoded
            is Outcome.Success -> apply(decoded.value)
        }

    private suspend fun decode(passphrase: CharArray, source: InputStream): Outcome<ExportDocument> =
        withContext(Dispatchers.Default) {
            var plain: ByteArray? = null
            try {
                val container = withContext(Dispatchers.IO) { readBounded(source) }
                    ?: return@withContext Outcome.Failure(AppError.Validation(FormatField))
                plain = cipher.decrypt(container, passphrase)
                val document = decoder.decodeFromString(ExportDocument.serializer(), plain.toString(Charsets.UTF_8))
                Outcome.Success(document)
            } catch (_: GeneralSecurityException) {
                Outcome.Failure(AppError.Security)
            } catch (_: SerializationException) {
                Outcome.Failure(AppError.Validation(FormatField))
            } catch (_: IllegalArgumentException) {
                Outcome.Failure(AppError.Validation(FormatField))
            } catch (_: IOException) {
                Outcome.Failure(AppError.Storage)
            } finally {
                plain?.fill(0)
                passphrase.fill('\u0000')
            }
        }

    private suspend fun apply(doc: ExportDocument): Outcome<BackupSummary> = guardedStorage {
        val b64 = Base64.getDecoder()
        val restoredPayslipIds = mutableSetOf<String>()
        withContext(Dispatchers.IO) {
            doc.payslipPdfsBase64.forEach { (id, encoded) ->
                val raw = runCatching { b64.decode(encoded) }.getOrNull() ?: return@forEach
                val target = PayslipFiles.file(secureDirectory, id)
                target.parentFile?.mkdirs()
                fileCipher.encrypt(raw.inputStream(), target, "payslip:$id")
                restoredPayslipIds += id
            }
            doc.certificatePdfsBase64.forEach { (id, encoded) ->
                val raw = runCatching { b64.decode(encoded) }.getOrNull() ?: return@forEach
                val target = PayslipFiles.certificate(secureDirectory, id)
                target.parentFile?.mkdirs()
                fileCipher.encrypt(raw.inputStream(), target, "certificate:$id")
            }
        }
        val vaultFiles = buildMap {
            doc.vaultFilesBase64.forEach { (id, encoded) ->
                runCatching { b64.decode(encoded) }.getOrNull()?.let { put(id, it) }
            }
        }
        val vaultResult = vault.replaceAll(doc.vaultDocuments, vaultFiles)
        if (vaultResult is Outcome.Failure) throw IOException("vault restore failed")

        val profileResult = doc.personalProfile?.let { profileStore.write(it) } ?: profileStore.erase()
        if (profileResult is Outcome.Failure) throw IOException("profile restore failed")
        val familyResult = doc.familyLedger?.let { familyStore.write(it) } ?: familyStore.erase()
        if (familyResult is Outcome.Failure) throw IOException("family restore failed")
        val scoringResult = doc.scoringProfile?.let { scoringStore.write(it) } ?: scoringStore.erase()
        if (scoringResult is Outcome.Failure) throw IOException("scoring restore failed")
        archive.update { doc.noipaArchive }
        familyPlan.update { doc.familyPlan }
        settings.update { doc.settings }

        database.withTransaction {
            database.schoolDao().clear()
            doc.school?.let { database.schoolDao().upsert(it.toEntity()) }
            database.absenceDao().clear()
            doc.absences.forEach { database.absenceDao().upsert(it.toEntity()) }
            database.budgetDao().clear()
            database.budgetDao().upsertAll(doc.budgetEntries.map { it.toEntity() })
            database.budgetDao().clearSalaryConfig()
            doc.salaryConfig?.let { database.budgetDao().upsertSalaryConfig(it.toEntity()) }
            database.noipaDao().clearAll()
            database.noipaDao().replaceSnapshot(
                profile = doc.noipa.profile?.toEntity(),
                payslips = doc.noipa.payslips.map { payslip ->
                    val mapped = payslip.toEntity()
                    mapped.copy(payslip = mapped.payslip.copy(pdfStored = payslip.id in restoredPayslipIds))
                },
                certificates = doc.noipa.certificates.map { it.toEntity() },
                upcoming = doc.noipa.upcomingPayments.map { it.toEntity() },
            )
            database.consentDao().clear()
            doc.consents.forEach { database.consentDao().upsert(it.toEntity()) }
        }
        audit.record(AuditAction.DATA_RESTORE, "v${doc.formatVersion}")
        doc.toSummary()
    }

    private fun readBounded(source: InputStream): ByteArray? {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(BufferBytes)
        var total = 0
        while (true) {
            val read = source.read(buffer)
            if (read < 0) break
            total += read
            if (total > MaxContainerBytes) return null
            output.write(buffer, 0, read)
        }
        return output.toByteArray()
    }

    private fun ExportDocument.toSummary() = BackupSummary(
        formatVersion = formatVersion,
        generatedAt = generatedAt,
        servicesCount = scoringProfile?.services?.size ?: 0,
        titlesCount = scoringProfile?.titles?.size ?: 0,
        absencesCount = absences.size,
        movementsCount = budgetEntries.size,
        payslipsCount = noipa.payslips.size,
        hasProfile = personalProfile != null || school != null,
        vaultDocumentsCount = vaultDocuments.size,
        cachedPdfsCount = payslipPdfsBase64.size + certificatePdfsBase64.size,
    )

    companion object {
        const val FormatField = "backup_format"
        private const val BufferBytes = 16_384
        private const val MaxContainerBytes = 64 * 1024 * 1024
    }
}
