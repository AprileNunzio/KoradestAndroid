package com.nunziotech.koradest.core.data

import com.nunziotech.koradest.core.model.Absence
import com.nunziotech.koradest.core.model.AbsenceCategory
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.AuditAction
import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.BudgetEntry
import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.ExportFormat
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.SchoolProfile
import com.nunziotech.koradest.core.model.StaffCategory
import com.nunziotech.koradest.core.security.PassphraseCipher
import com.nunziotech.koradest.core.security.SecureEraser
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.GeneralSecurityException
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import com.nunziotech.koradest.module.family.DefaultFamilyApi
import com.nunziotech.koradest.module.family.SalaryReference
import com.nunziotech.koradest.module.family.SalarySource
import com.nunziotech.koradest.module.profile.DefaultProfileApi
import com.nunziotech.koradest.module.scoring.DefaultScoringApi
import com.nunziotech.koradest.module.profile.Identity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private object NoSalary : SalarySource {
    override fun observeLatest(): Flow<SalaryReference?> = flowOf(null)
}

@RunWith(RobolectricTestRunner::class)
class PrivacyRepositoriesTest {

    @get:Rule
    val folder = TemporaryFolder()

    private lateinit var env: DataTestEnvironment
    private val cipher = PassphraseCipher(iterations = PassphraseCipher.MinIterations)
    private val passphrase = "una frase molto lunga".toCharArray()

    @Before
    fun setUp() {
        env = DataTestEnvironment(folder.newFolder())
    }

    @After
    fun tearDown() {
        env.close()
    }

    private suspend fun seed() {
        DefaultProfileApi(SecureProfileStore(env.preferences)).updateIdentity(Identity(firstName = "NomeSegreto", lastName = "Rossi"))
        RoomSchoolRepository(env.database.schoolDao()).save(
            SchoolProfile(
                schoolName = "IC Riservato",
                mechanographicCode = "RMIC8AB001",
                city = "Roma",
                province = "RM",
                staffCategory = StaffCategory.ATA,
                role = "Collaboratore",
                contractType = ContractType.PERMANENT,
                serviceStart = LocalDate.of(2026, 9, 14),
                contractEnd = null,
                weeklyHours = 36,
                campus = "",
                serviceProtocol = "",
                notes = "",
            ),
        )
        RoomAbsenceRepository(env.database.absenceDao()).save(
            Absence("a1", AbsenceCategory.SICK_LEAVE, LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 3), "PROT-SEGRETO", ""),
        )
        RoomBudgetRepository(env.database.budgetDao()).saveEntry(
            BudgetEntry("b1", LocalDate.of(2026, 10, 5), "Affitto", 50_000L, BudgetCategory.HOUSING_UTILITIES, true, "", null),
        )
    }

    private fun vaultRepo() = VaultRepositoryImpl(env.preferences, env.streamingCipher, env.secureDirectory, env.clock)

    private fun exporter() = ExportRepositoryImpl(
        school = RoomSchoolRepository(env.database.schoolDao()),
        absences = RoomAbsenceRepository(env.database.absenceDao()),
        budget = RoomBudgetRepository(env.database.budgetDao()),
        noipa = env.noipa(),
        familyPlan = FamilyPlanRepositoryImpl(env.streamingCipher, env.secureDirectory),
        consents = env.consents(env.noipa()),
        settings = SecureSettingsRepository(env.preferences),
        audit = env.audit,
        profile = DefaultProfileApi(SecureProfileStore(env.preferences)),
        family = DefaultFamilyApi(SecureFamilyStore(env.preferences), NoSalary),
        scoring = DefaultScoringApi(SecureScoringStore(env.preferences)),
        vault = vaultRepo(),
        fileCipher = env.streamingCipher,
        secureDirectory = env.secureDirectory,
        pdfWriter = ExportPdfWriter(org.robolectric.RuntimeEnvironment.getApplication()),
        cipher = cipher,
        clock = env.clock,
    )

    @Test
    fun jsonExportIsEncryptedAndContainsAllData() = runBlocking<Unit> {
        seed()
        val sink = ByteArrayOutputStream()
        val outcome = exporter().export(ExportFormat.JSON, passphrase.copyOf(), sink)
        assertEquals(Outcome.Success(Unit), outcome)
        val container = sink.toByteArray()
        assertFalse(String(container, Charsets.ISO_8859_1).contains("IC Riservato"))
        val json = String(cipher.decrypt(container, passphrase.copyOf()), Charsets.UTF_8)
        assertTrue(json.contains("IC Riservato"))
        assertTrue(json.contains("PROT-SEGRETO"))
        assertTrue(json.contains("Affitto"))
        assertTrue(json.contains("NomeSegreto"))
        assertTrue(json.contains("\"formatVersion\": 4"))
        assertThrows(GeneralSecurityException::class.java) { cipher.decrypt(container, "frase sbagliata!!".toCharArray()) }
    }

    @Test
    fun exportIsAuditedAndPassphraseIsWiped() = runBlocking<Unit> {
        val key = passphrase.copyOf()
        exporter().export(ExportFormat.JSON, key, ByteArrayOutputStream())
        assertTrue(key.all { it == '\u0000' })
        assertTrue(env.audit.observeRecent(10).first().any { it.action == AuditAction.DATA_EXPORT })
    }

    @Test
    fun pdfExportDecryptsToPdfDocument() = runBlocking<Unit> {
        seed()
        val sink = ByteArrayOutputStream()
        assertEquals(Outcome.Success(Unit), exporter().export(ExportFormat.PDF, passphrase.copyOf(), sink))
        val pdf = cipher.decrypt(sink.toByteArray(), passphrase.copyOf())
        assertEquals("%PDF", String(pdf.copyOf(4), Charsets.ISO_8859_1))
    }

    @Test
    fun retentionRemovesOldRecordsAndTheirEncryptedPdf() = runBlocking<Unit> {
        val noipa = env.noipa()
        env.api.payslips = Outcome.Success(listOf(payslip("old", YearMonth.of(2019, 3)), payslip("new", YearMonth.of(2026, 9))))
        env.api.pdf = Outcome.Success("%PDF-1.7 x".toByteArray())
        noipa.sync()
        noipa.payslipPdf(noipa.observeSnapshot().first().payslips.first { it.id == "old" })
        val absences = RoomAbsenceRepository(env.database.absenceDao())
        absences.save(Absence("oldA", AbsenceCategory.ANNUAL_LEAVE, LocalDate.of(2019, 1, 1), LocalDate.of(2019, 1, 2), "", ""))
        absences.save(Absence("newA", AbsenceCategory.ANNUAL_LEAVE, LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 2), "", ""))
        assertEquals(1, File(env.secureDirectory, "payslips").listFiles().orEmpty().size)

        val outcome = RetentionRepositoryImpl(env.database.retentionDao(), env.secureDirectory, env.archive).purgeBefore(LocalDate.of(2021, 11, 25))

        assertEquals(Outcome.Success(2), outcome)
        assertEquals(listOf("new"), noipa.observeSnapshot().first().payslips.map { it.id })
        assertEquals(listOf("newA"), absences.observeAll().first().map { it.id })
        assertEquals(0, File(env.secureDirectory, "payslips").listFiles().orEmpty().size)
    }

    @Test
    fun erasureOverwritesFilesClosesDatabaseAndClearsWebState() = runBlocking<Unit> {
        val target = folder.newFolder("erasable")
        val secret = File(target, "secret.bin").apply { writeText("riservato") }
        var keyRemoved = false
        val eraser = SecureEraser(targets = { listOf(target) }, keyRemovers = listOf({ keyRemoved = true }))
        val outcome = ErasureRepositoryImpl(env.database, eraser, env.webSession).eraseAll()
        assertEquals(Outcome.Success(Unit), outcome)
        assertFalse(secret.exists())
        assertTrue(keyRemoved)
        assertFalse(env.database.isOpen)
        assertEquals(1, env.webSession.cleared)
    }

    @Test
    fun erasureReportsFailureWhenKeyRemovalFails() = runBlocking<Unit> {
        val eraser = SecureEraser(targets = { emptyList() }, keyRemovers = listOf({ throw GeneralSecurityException("keystore") }))
        val outcome = ErasureRepositoryImpl(env.database, eraser, env.webSession).eraseAll()
        assertEquals(Outcome.Failure(AppError.Security), outcome)
    }

    @Test
    fun onboardingFlagPersists() = runBlocking<Unit> {
        val repository = PreferencesOnboardingRepository(env.preferences)
        assertFalse(repository.observeCompleted().first())
        assertEquals(Outcome.Success(Unit), repository.complete())
        assertTrue(repository.observeCompleted().first())
    }

    private fun restorer() = RestoreRepositoryImpl(
        database = env.database,
        archive = env.archive,
        familyPlan = FamilyPlanRepositoryImpl(env.streamingCipher, env.secureDirectory),
        settings = SecureSettingsRepository(env.preferences),
        audit = env.audit,
        profileStore = SecureProfileStore(env.preferences),
        familyStore = SecureFamilyStore(env.preferences),
        scoringStore = SecureScoringStore(env.preferences),
        vault = vaultRepo(),
        fileCipher = env.streamingCipher,
        secureDirectory = env.secureDirectory,
        cipher = cipher,
    )

    @Test
    fun encryptedJsonBackupInspectsAndRestoresAllData() = runBlocking<Unit> {
        seed()
        val vault = vaultRepo()
        val addedDoc = vault.add(
            title = "Certificato CIAD",
            category = com.nunziotech.koradest.core.model.VaultCategory.DIPLOMA_TITLE,
            expiresOn = LocalDate.of(2028, 6, 30),
            mimeType = "application/pdf",
            notes = "DigComp 2.2",
            bytes = "%PDF-1.4 ciad".toByteArray(),
        )
        assertTrue(addedDoc is Outcome.Success)
        SecureSettingsRepository(env.preferences).update { it.copy(hideAmounts = true) }
        val sink = ByteArrayOutputStream()
        assertEquals(Outcome.Success(Unit), exporter().export(ExportFormat.JSON, passphrase.copyOf(), sink))
        val container = sink.toByteArray()

        val inspected = restorer().inspect(passphrase.copyOf(), container.inputStream())
        assertTrue(inspected is Outcome.Success)
        val summary = (inspected as Outcome.Success).value
        assertEquals(4, summary.formatVersion)
        assertEquals(1, summary.absencesCount)
        assertEquals(1, summary.movementsCount)
        assertEquals(1, summary.vaultDocumentsCount)
        assertTrue(summary.hasProfile)

        val wrong = restorer().inspect("passphrase completamente errata".toCharArray(), container.inputStream())
        assertEquals(Outcome.Failure(AppError.Security), wrong)

        env.database.schoolDao().clear()
        env.database.absenceDao().clear()
        env.database.budgetDao().clear()
        SecureProfileStore(env.preferences).erase()
        SecureSettingsRepository(env.preferences).update { it.copy(hideAmounts = false) }
        vault.replaceAll(emptyList(), emptyMap())

        val restored = restorer().restore(passphrase.copyOf(), container.inputStream())
        assertTrue(restored is Outcome.Success)
        assertEquals("IC Riservato", RoomSchoolRepository(env.database.schoolDao()).observe().first()?.schoolName)
        assertEquals(1, RoomAbsenceRepository(env.database.absenceDao()).observeAll().first().size)
        assertEquals(1, RoomBudgetRepository(env.database.budgetDao()).observeEntries().first().size)
        assertEquals("NomeSegreto", DefaultProfileApi(SecureProfileStore(env.preferences)).observe().first().identity.firstName)
        assertTrue(SecureSettingsRepository(env.preferences).observe().first().hideAmounts)
        val restoredDocs = vault.observeAll().first()
        assertEquals(1, restoredDocs.size)
        assertEquals("Certificato CIAD", restoredDocs.first().title)
        val restoredBytes = vault.readBytes(restoredDocs.first().id)
        assertTrue(restoredBytes is Outcome.Success)
        assertEquals("%PDF-1.4 ciad", String((restoredBytes as Outcome.Success).value))
        assertTrue(env.audit.observeRecent(10).first().any { it.action == AuditAction.DATA_RESTORE })
    }
}
