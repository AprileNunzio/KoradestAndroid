package com.nunziotech.koradest.core.data

import com.nunziotech.koradest.core.domain.repository.SessionState
import com.nunziotech.koradest.core.domain.usecase.UpdateSettingsUseCase
import com.nunziotech.koradest.core.model.Absence
import com.nunziotech.koradest.core.model.AbsenceCategory
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.AppSettings
import com.nunziotech.koradest.core.model.AuditAction
import com.nunziotech.koradest.core.model.ConsentType
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.RetentionPolicy
import com.nunziotech.koradest.core.model.SchoolPayrollRow
import com.nunziotech.koradest.core.model.SchoolPayrollSection
import com.nunziotech.koradest.core.model.ThemeSetting
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RepositoriesTest {

    @get:Rule
    val folder = TemporaryFolder()

    private lateinit var env: DataTestEnvironment

    @Before
    fun setUp() {
        env = DataTestEnvironment(folder.newFolder())
    }

    @After
    fun tearDown() {
        env.close()
    }

    private fun absence(id: String, category: AbsenceCategory) = Absence(
        id = id,
        category = category,
        startDate = LocalDate.of(2026, 10, 1),
        endDate = LocalDate.of(2026, 10, 2),
        certificateProtocol = if (category == AbsenceCategory.SICK_LEAVE) "P-$id" else "",
        notes = "",
    )

    @Test
    fun revokingHealthConsentDeletesOnlyHealthAbsences() = runBlocking {
        val noipa = env.noipa()
        val consents = env.consents(noipa)
        val absences = RoomAbsenceRepository(env.database.absenceDao())
        consents.set(ConsentType.HEALTH_DATA, true)
        absences.save(absence("sick", AbsenceCategory.SICK_LEAVE))
        absences.save(absence("annual", AbsenceCategory.ANNUAL_LEAVE))
        assertTrue(consents.isGranted(ConsentType.HEALTH_DATA))

        consents.set(ConsentType.HEALTH_DATA, false)

        assertFalse(consents.isGranted(ConsentType.HEALTH_DATA))
        assertEquals(listOf("annual"), absences.observeAll().first().map { it.id })
    }

    @Test
    fun consentChangesAreAudited() = runBlocking {
        val consents = env.consents(env.noipa())
        consents.set(ConsentType.PAYROLL_SYNC, true)
        consents.set(ConsentType.PAYROLL_SYNC, false)
        val actions = env.audit.observeRecent(10).first().map { it.action }
        assertTrue(AuditAction.CONSENT_GRANTED in actions)
        assertTrue(AuditAction.CONSENT_REVOKED in actions)
    }

    @Test
    fun revokingPayrollConsentEndsSession() = runBlocking {
        val noipa = env.noipa()
        val consents = env.consents(noipa)
        noipa.captureSession()
        assertNotNull(env.sessions.cookieHeader())
        consents.set(ConsentType.PAYROLL_SYNC, false)
        assertNull(env.sessions.cookieHeader())
        assertEquals(1, env.webSession.cleared)
    }

    @Test
    fun captureWithoutSessionCookieIsUnauthorized() = runBlocking {
        env.webSession.cookie = null
        assertEquals(Outcome.Failure(AppError.Unauthorized), env.noipa().captureSession())
    }

    @Test
    fun syncStoresSnapshotAndKeepsPdfFlag() = runBlocking {
        val noipa = env.noipa()
        env.api.payslips = Outcome.Success(listOf(payslip("p1")))
        env.api.pdf = Outcome.Success("%PDF-1.7 riservato".toByteArray())
        assertEquals(Outcome.Success(Unit), noipa.sync())
        noipa.payslipPdf(noipa.observeSnapshot().first().payslips.single())
        assertTrue(noipa.observeSnapshot().first().payslips.single().pdfStored)

        env.api.payslips = Outcome.Success(listOf(payslip("p1", net = 160_000L), payslip("p2")))
        assertEquals(Outcome.Success(Unit), noipa.sync())

        val payslips = noipa.observeSnapshot().first().payslips.associateBy { it.id }
        assertEquals(2, payslips.size)
        assertTrue(payslips.getValue("p1").pdfStored)
        assertEquals(160_000L, payslips.getValue("p1").netCents)
        assertFalse(payslips.getValue("p2").pdfStored)
    }

    @Test
    fun pdfIsEncryptedAtRestAndServedFromCache() = runBlocking {
        val noipa = env.noipa()
        val plain = "%PDF-1.7 DATI-RISERVATI".toByteArray() + ByteArray(4096) { it.toByte() }
        env.api.payslips = Outcome.Success(listOf(payslip("p1")))
        env.api.pdf = Outcome.Success(plain)
        noipa.sync()
        val payslip = noipa.observeSnapshot().first().payslips.single()

        val first = noipa.payslipPdf(payslip) as Outcome.Success
        val second = noipa.payslipPdf(payslip) as Outcome.Success

        assertArrayEquals(plain, first.value)
        assertArrayEquals(plain, second.value)
        assertEquals(1, env.api.pdfDownloads)
        val stored = File(env.secureDirectory, "payslips").listFiles().orEmpty()
        assertEquals(1, stored.size)
        assertFalse(String(stored.single().readBytes(), Charsets.ISO_8859_1).contains("DATI-RISERVATI"))
        assertFalse(stored.single().name.contains("p1"))
    }

    @Test
    fun schoolDataIsKeptEncryptedAndSurvivesEmptyAnswers() = runBlocking {
        val noipa = env.noipa()
        val row = SchoolPayrollRow(SchoolPayrollSection.CONTRACTS, listOf("SUPPLENZA-RISERVATA"), emptyList(), 2025)
        env.api.school = listOf(row)
        noipa.sync()
        env.api.school = emptyList()
        noipa.sync()
        assertEquals(listOf(row), noipa.observeArchive().first().school)
        val stored = File(env.secureDirectory, "noipa/archive.enc").readBytes()
        assertFalse(String(stored, Charsets.ISO_8859_1).contains("SUPPLENZA-RISERVATA"))
        assertEquals(listOf(row), NoipaArchiveStore(env.streamingCipher, env.secureDirectory).read().school)
    }

    @Test
    fun unauthorizedSyncSignsOut() = runBlocking {
        val noipa = env.noipa()
        noipa.captureSession()
        env.api.payslips = UnauthorizedFailure
        assertEquals(UnauthorizedFailure, noipa.sync())
        assertNull(env.sessions.cookieHeader())
        assertEquals(SessionState.SignedOut, noipa.observeSession().first())
    }

    @Test
    fun settingsRoundTrip() = runBlocking {
        val settings = SecureSettingsRepository(env.preferences)
        assertEquals(AppSettings(), settings.observe().first())
        val updated = settings.update {
            it.copy(
                theme = ThemeSetting.DARK,
                dynamicColor = false,
                highContrast = true,
                biometricLockEnabled = false,
                lockTimeoutSeconds = 300,
                retention = RetentionPolicy(5),
            )
        }
        assertEquals(Outcome.Success(Unit), updated)
        val stored = settings.observe().first()
        assertEquals(ThemeSetting.DARK, stored.theme)
        assertFalse(stored.dynamicColor)
        assertTrue(stored.highContrast)
        assertFalse(stored.biometricLockEnabled)
        assertEquals(300, stored.lockTimeoutSeconds)
        assertEquals(RetentionPolicy(5), stored.retention)
    }

    @Test
    fun settingsRejectUnsupportedLockTimeout() = runBlocking {
        val result = UpdateSettingsUseCase(SecureSettingsRepository(env.preferences))
            .invoke { it.copy(lockTimeoutSeconds = 7) }
        assertTrue(result is Outcome.Failure)
    }
}
