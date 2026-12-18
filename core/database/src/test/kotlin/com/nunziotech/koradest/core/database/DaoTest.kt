package com.nunziotech.koradest.core.database

import com.nunziotech.koradest.core.database.entity.NoipaProfileEntity
import com.nunziotech.koradest.core.database.entity.SalaryConfigEntity
import com.nunziotech.koradest.core.model.AbsenceCategory
import com.nunziotech.koradest.core.model.AuditAction
import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.ConsentRecord
import com.nunziotech.koradest.core.model.ConsentType
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DaoTest {

    @get:Rule
    val rule = DatabaseTestRule()

    private val db get() = rule.database

    @Test
    fun schoolProfileRoundTripsAndClears() = runBlocking {
        val school = Fixtures.school()
        db.schoolDao().upsert(school.toEntity())
        assertEquals(school, db.schoolDao().observe().first()?.toModel())
        db.schoolDao().upsert(school.copy(city = "Milano").toEntity())
        assertEquals("Milano", db.schoolDao().observe().first()?.city)
        db.schoolDao().clear()
        assertNull(db.schoolDao().observe().first())
    }

    @Test
    fun absencesAreOrderedByStartDescendingAndDeletable() = runBlocking {
        val dao = db.absenceDao()
        val old = Fixtures.absence("a", AbsenceCategory.SICK_LEAVE, LocalDate.of(2026, 1, 10), 3)
        val recent = Fixtures.absence("b", AbsenceCategory.ANNUAL_LEAVE, LocalDate.of(2026, 8, 1), 10)
        dao.upsert(old.toEntity())
        dao.upsert(recent.toEntity())
        assertEquals(listOf(recent, old), dao.observeAll().first().map { it.toModel() })
        dao.delete("a")
        assertEquals(listOf(recent), dao.getAll().map { it.toModel() })
    }

    @Test
    fun healthAbsencesCanBeRemovedByCategory() = runBlocking {
        val dao = db.absenceDao()
        dao.upsert(Fixtures.absence("a", AbsenceCategory.SICK_LEAVE, LocalDate.of(2026, 1, 10), 3).toEntity())
        dao.upsert(Fixtures.absence("b", AbsenceCategory.LAW_104, LocalDate.of(2026, 2, 10), 1).toEntity())
        dao.upsert(Fixtures.absence("c", AbsenceCategory.TRAINING, LocalDate.of(2026, 3, 10), 1).toEntity())
        val health = AbsenceCategory.entries.filter { it.isHealthData }.map { it.name }
        dao.deleteByCategories(health)
        assertEquals(listOf("c"), dao.getAll().map { it.id })
    }

    @Test
    fun budgetEntryFromSamePayslipIsNotDuplicated() = runBlocking {
        val dao = db.budgetDao()
        dao.upsert(Fixtures.entry("1", LocalDate.of(2026, 5, 23), 150_000, BudgetCategory.SALARY, "p1").toEntity())
        dao.upsert(Fixtures.entry("2", LocalDate.of(2026, 5, 23), 151_000, BudgetCategory.SALARY, "p1").toEntity())
        val all = dao.getAll()
        assertEquals(1, all.size)
        assertEquals(151_000L, all.single().amountCents)
    }

    @Test
    fun budgetEntriesRoundTripAndSalaryConfigIsSingleton() = runBlocking {
        val dao = db.budgetDao()
        val entry = Fixtures.entry("1", LocalDate.of(2026, 5, 2), 4_550, BudgetCategory.GROCERIES)
        dao.upsert(entry.toEntity())
        assertEquals(entry, dao.observeAll().first().single().toModel())
        dao.upsertSalaryConfig(SalaryConfigEntity(grossAnnualCents = 2_400_000, estimatedNetMonthlyCents = 150_000, loanInstallmentCents = 0, tanBasisPoints = 0, taegBasisPoints = 0, payDayOfMonth = 23))
        dao.upsertSalaryConfig(SalaryConfigEntity(grossAnnualCents = 2_500_000, estimatedNetMonthlyCents = 155_000, loanInstallmentCents = 20_000, tanBasisPoints = 450, taegBasisPoints = 510, payDayOfMonth = 27))
        val config = dao.observeSalaryConfig().first()!!.toModel()
        assertEquals(135_000L, config.availableNetMonthlyCents)
        assertEquals(27, config.payDayOfMonth)
    }

    @Test
    fun snapshotReplacementKeepsPdfFlagAndReplacesLines() = runBlocking {
        val dao = db.noipaDao()
        val month = YearMonth.of(2026, 5)
        val first = Fixtures.payslip("p1", month)
        dao.replaceSnapshot(null, listOf(first.toEntity()), emptyList(), emptyList())
        dao.setPdfStored("p1", true)
        val updated = Fixtures.payslip("p1", month, net = 160_000L).copy(earnings = listOf(first.earnings.first()))
        dao.replaceSnapshot(null, listOf(updated.toEntity()), emptyList(), emptyList())
        val stored = dao.getPayslip("p1")!!.toModel()
        assertTrue(stored.pdfStored)
        assertEquals(160_000L, stored.netCents)
        assertEquals(1, stored.earnings.size)
        assertEquals(first.deductions, stored.deductions)
    }

    @Test
    fun snapshotReplacesUpcomingAndKeepsProfileWhenAbsent() = runBlocking {
        val dao = db.noipaDao()
        val profile = NoipaProfileEntity(displayName = "Mario Rossi", qualification = "ATA", salaryBracket = "0-8", paymentMethod = "Bonifico", ibanLastFour = "1234")
        dao.replaceSnapshot(profile, emptyList(), listOf(Fixtures.certificate("c1", 2025).toEntity()), listOf(Fixtures.upcoming("202606", LocalDate.of(2026, 6, 23)).toEntity()))
        dao.replaceSnapshot(null, emptyList(), emptyList(), listOf(Fixtures.upcoming("202607", LocalDate.of(2026, 7, 23)).toEntity()))
        assertEquals("Mario Rossi", dao.getProfile()?.displayName)
        assertEquals(listOf("202607"), dao.getAllUpcomingPayments().map { it.installment })
        assertEquals(listOf("c1"), dao.getAllCertificates().map { it.id })
    }

    @Test
    fun appliedBreakdownSurvivesApiResync() = runBlocking {
        val dao = db.noipaDao()
        val month = YearMonth.of(2026, 5)
        val api = Fixtures.payslip("p1", month).let {
            it.copy(grossCents = it.netCents, deductionsCents = 0L, earnings = emptyList(), deductions = emptyList())
        }
        dao.upsertPayslips(listOf(api.toEntity()))
        assertFalse(dao.getPayslip("p1")!!.toModel().hasBreakdown)
        val detailed = Fixtures.payslip("p1", month)
        dao.applyBreakdown(detailed.toEntity())
        assertEquals(detailed.copy(pdfStored = false), dao.getPayslip("p1")!!.toModel())
        dao.upsertPayslips(listOf(api.toEntity()))
        assertEquals(detailed.copy(pdfStored = false), dao.getPayslip("p1")!!.toModel())
        dao.replaceSnapshot(null, listOf(api.toEntity()), emptyList(), emptyList())
        assertEquals(detailed.copy(pdfStored = false), dao.getPayslip("p1")!!.toModel())
    }

    @Test
    fun readCertificateAmountsSurviveApiResync() = runBlocking {
        val dao = db.noipaDao()
        val read = Fixtures.certificate("c1", 2025)
        val empty = read.copy(
            employmentIncomeCents = 0L,
            irpefWithheldCents = 0L,
            regionalSurtaxCents = 0L,
            municipalSurtaxCents = 0L,
            municipalAdvanceCents = 0L,
        )
        dao.upsertCertificates(listOf(empty.toEntity()))
        dao.upsertCertificates(listOf(read.toEntity()))
        dao.upsertCertificates(listOf(empty.toEntity()))
        assertEquals(read.employmentIncomeCents, dao.getAllCertificates().single().employmentIncomeCents)
        dao.replaceSnapshot(null, emptyList(), listOf(empty.toEntity()), emptyList())
        assertEquals(read.irpefWithheldCents, dao.getAllCertificates().single().irpefWithheldCents)
    }

    @Test
    fun resyncWithDifferentNetDropsStaleBreakdown() = runBlocking {
        val dao = db.noipaDao()
        val month = YearMonth.of(2026, 5)
        dao.upsertPayslips(listOf(Fixtures.payslip("p1", month).toEntity()))
        val changed = Fixtures.payslip("p1", month, net = 170_000L).let {
            it.copy(grossCents = it.netCents, deductionsCents = 0L, earnings = emptyList(), deductions = emptyList())
        }
        dao.upsertPayslips(listOf(changed.toEntity()))
        assertFalse(dao.getPayslip("p1")!!.toModel().hasBreakdown)
    }

    @Test
    fun payslipsRoundTripThroughMappers() = runBlocking {
        val dao = db.noipaDao()
        val payslips = listOf(Fixtures.payslip("p1", YearMonth.of(2026, 4)), Fixtures.payslip("p2", YearMonth.of(2026, 5)))
        dao.replaceSnapshot(null, payslips.map { it.toEntity() }, emptyList(), emptyList())
        assertEquals(payslips.reversed(), dao.observePayslips().first().map { it.toModel() })
    }

    @Test
    fun clearAllRemovesPayslipLinesByCascade() = runBlocking {
        val dao = db.noipaDao()
        dao.replaceSnapshot(null, listOf(Fixtures.payslip("p1", YearMonth.of(2026, 4)).toEntity()), emptyList(), emptyList())
        dao.clearAll()
        assertTrue(dao.getAllPayslips().isEmpty())
        db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM payslip_line").use {
            it.moveToFirst()
            assertEquals(0, it.getInt(0))
        }
    }

    @Test
    fun retentionPurgesOnlyOlderData() = runBlocking {
        db.absenceDao().upsert(Fixtures.absence("old", AbsenceCategory.SICK_LEAVE, LocalDate.of(2019, 1, 1), 2).toEntity())
        db.absenceDao().upsert(Fixtures.absence("new", AbsenceCategory.SICK_LEAVE, LocalDate.of(2026, 1, 1), 2).toEntity())
        db.budgetDao().upsert(Fixtures.entry("o", LocalDate.of(2019, 1, 1), 100, BudgetCategory.OTHER_EXPENSE).toEntity())
        db.budgetDao().upsert(Fixtures.entry("n", LocalDate.of(2026, 1, 1), 100, BudgetCategory.OTHER_EXPENSE).toEntity())
        db.noipaDao().replaceSnapshot(
            null,
            listOf(Fixtures.payslip("po", YearMonth.of(2019, 3)).toEntity(), Fixtures.payslip("pn", YearMonth.of(2026, 3)).toEntity()),
            listOf(Fixtures.certificate("co", 2018).toEntity(), Fixtures.certificate("cn", 2025).toEntity()),
            emptyList(),
        )
        val cutoff = LocalDate.of(2021, 1, 1)
        val removed = db.retentionDao().purgeBefore(cutoff.toEpochDay(), YearMonth.from(cutoff).toKey(), cutoff.year)
        assertEquals(4, removed)
        assertEquals(listOf("new"), db.absenceDao().getAll().map { it.id })
        assertEquals(listOf("n"), db.budgetDao().getAll().map { it.id })
        assertEquals(listOf("pn"), db.noipaDao().getAllPayslips().map { it.payslip.id })
        assertEquals(listOf("cn"), db.noipaDao().getAllCertificates().map { it.id })
    }

    @Test
    fun consentsAreUpsertedPerType() = runBlocking {
        val dao = db.consentDao()
        dao.upsert(ConsentRecord(ConsentType.HEALTH_DATA, true, Instant.ofEpochMilli(1_000), 1).toEntity())
        dao.upsert(ConsentRecord(ConsentType.HEALTH_DATA, false, Instant.ofEpochMilli(2_000), 1).toEntity())
        val consents = dao.getAll().map { it.toModel() }
        assertEquals(1, consents.size)
        assertFalse(consents.single().granted)
        assertEquals(Instant.ofEpochMilli(2_000), consents.single().changedAt)
    }

    @Test
    fun auditLogIsOrderedAndPrunable() = runBlocking {
        val dao = db.auditLogDao()
        dao.insert(auditLogEntity(Instant.ofEpochMilli(1_000), AuditAction.SESSION_LOGIN, "noipa"))
        dao.insert(auditLogEntity(Instant.ofEpochMilli(3_000), AuditAction.DATA_EXPORT, "json"))
        dao.insert(auditLogEntity(Instant.ofEpochMilli(2_000), AuditAction.PAYROLL_SYNC, "noipa"))
        assertEquals(
            listOf(AuditAction.DATA_EXPORT, AuditAction.PAYROLL_SYNC),
            dao.observeRecent(2).first().map { it.toModel().action },
        )
        assertEquals(1, dao.deleteBefore(2_000))
        assertEquals(2, dao.getAll().size)
    }

    @Test
    fun yearMonthKeyRoundTrips() {
        assertEquals(YearMonth.of(2026, 12), YearMonth.of(2026, 12).toKey().toYearMonth())
        assertEquals(202601, YearMonth.of(2026, 1).toKey())
    }
}
