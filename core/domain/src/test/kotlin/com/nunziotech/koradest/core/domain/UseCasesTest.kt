package com.nunziotech.koradest.core.domain

import app.cash.turbine.test
import com.nunziotech.koradest.core.domain.usecase.CaptureNoipaSessionUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveBudgetUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveDashboardUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveFamilyBudgetUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveSickLeaveStatsUseCase
import com.nunziotech.koradest.core.domain.usecase.SaveAbsenceUseCase
import com.nunziotech.koradest.core.domain.usecase.SaveBudgetEntryUseCase
import com.nunziotech.koradest.core.domain.usecase.SaveSalaryConfigUseCase
import com.nunziotech.koradest.core.domain.usecase.SaveSchoolProfileUseCase
import com.nunziotech.koradest.core.domain.usecase.SyncNoipaUseCase
import com.nunziotech.koradest.core.domain.usecase.SyncPayslipToBudgetUseCase
import com.nunziotech.koradest.core.model.AbsenceCategory
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.ConsentType
import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.CurrentService
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.SalaryConfig
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UseCasesTest {

    private val clock = Clock.fixed(Instant.parse("2027-03-01T10:00:00Z"), ZoneOffset.UTC)

    private val permanent = CurrentService(
        "Scuola", "NAIS000000", LocalDate.of(2027, 2, 1), LocalDate.of(2027, 8, 31), ContractType.PERMANENT, 29,
    )

    @Test
    fun invalidSchoolProfileIsRejectedWithoutPersisting() = runTest {
        val repository = FakeSchoolRepository()
        val result = SaveSchoolProfileUseCase(repository)(Fixtures.school().copy(mechanographicCode = "bad"))
        assertEquals(Outcome.Failure(AppError.Validation("mechanographicCode")), result)
        assertEquals(null, repository.state.value)
    }

    @Test
    fun validSchoolProfileIsStored() = runTest {
        val repository = FakeSchoolRepository()
        assertTrue(SaveSchoolProfileUseCase(repository)(Fixtures.school()) is Outcome.Success)
        assertEquals(Fixtures.school(), repository.state.value)
    }

    private fun activeService(): FakeCurrentService = FakeCurrentService(
        com.nunziotech.koradest.core.model.CurrentService(
            schoolName = "IC Test",
            schoolCode = "RMIC800001",
            start = LocalDate.of(2026, 9, 1),
            end = LocalDate.of(2027, 6, 30),
            contract = com.nunziotech.koradest.core.model.ContractType.FIXED_TERM_UNTIL_30_JUNE,
            daysThisYear = 180,
        ),
    )

    private val testClock: java.time.Clock =
        java.time.Clock.fixed(LocalDate.of(2027, 2, 10).atStartOfDay(java.time.ZoneOffset.UTC).toInstant(), java.time.ZoneOffset.UTC)

    @Test
    fun healthAbsenceRequiresExplicitConsent() = runTest {
        val repository = FakeAbsenceRepository()
        val consents = FakeConsentRepository()
        val save = SaveAbsenceUseCase(repository, consents, activeService(), testClock)
        val sick = Fixtures.absence("a", AbsenceCategory.SICK_LEAVE, LocalDate.of(2027, 2, 1), LocalDate.of(2027, 2, 3))
        assertEquals(Outcome.Failure(AppError.ConsentMissing), save(sick))
        assertTrue(repository.state.value.isEmpty())
        consents.set(ConsentType.HEALTH_DATA, true)
        assertTrue(save(sick) is Outcome.Success)
        assertEquals(1, repository.state.value.size)
    }

    @Test
    fun nonHealthAbsenceDoesNotNeedConsent() = runTest {
        val repository = FakeAbsenceRepository()
        val leave = Fixtures.absence("a", AbsenceCategory.ANNUAL_LEAVE, LocalDate.of(2027, 2, 1), LocalDate.of(2027, 2, 3))
        assertTrue(SaveAbsenceUseCase(repository, FakeConsentRepository(), activeService(), testClock)(leave) is Outcome.Success)
    }

    @Test
    fun absenceWithInvertedDatesOrMissingCertificateIsRejected() = runTest {
        val save = SaveAbsenceUseCase(
            FakeAbsenceRepository(),
            FakeConsentRepository().apply { set(ConsentType.HEALTH_DATA, true) },
            activeService(),
            testClock,
        )
        val inverted = Fixtures.absence("a", AbsenceCategory.ANNUAL_LEAVE, LocalDate.of(2027, 2, 5), LocalDate.of(2027, 2, 3))
        assertEquals(Outcome.Failure(AppError.Validation("endDate")), save(inverted))
        val noCertificate = Fixtures.absence("b", AbsenceCategory.SICK_LEAVE, LocalDate.of(2027, 2, 1), LocalDate.of(2027, 2, 3)).copy(certificateProtocol = " ")
        assertEquals(Outcome.Failure(AppError.Validation("certificateProtocol")), save(noCertificate))
    }

    @Test
    fun absenceWithoutActiveContractIsBlocked() = runTest {
        val save = SaveAbsenceUseCase(FakeAbsenceRepository(), FakeConsentRepository(), FakeCurrentService(null), testClock)
        val leave = Fixtures.absence("a", AbsenceCategory.ANNUAL_LEAVE, LocalDate.of(2027, 2, 1), LocalDate.of(2027, 2, 3))
        assertEquals(Outcome.Failure(AppError.Validation(SaveAbsenceUseCase.NoActiveContractField)), save(leave))
    }

    @Test
    fun syncRequiresPayrollConsent() = runTest {
        val noipa = FakeNoipaRepository()
        val consents = FakeConsentRepository()
        assertEquals(Outcome.Failure(AppError.ConsentMissing), SyncNoipaUseCase(noipa, consents)())
        assertEquals(Outcome.Failure(AppError.ConsentMissing), CaptureNoipaSessionUseCase(noipa, consents)())
        assertEquals(0, noipa.syncCalls + noipa.captureCalls)
        consents.set(ConsentType.PAYROLL_SYNC, true)
        assertTrue(SyncNoipaUseCase(noipa, consents)() is Outcome.Success)
        assertTrue(CaptureNoipaSessionUseCase(noipa, consents)() is Outcome.Success)
        assertEquals(2, noipa.syncCalls + noipa.captureCalls)
    }

    @Test
    fun budgetEntryValidationAndOverview() = runTest {
        val repository = FakeBudgetRepository()
        val save = SaveBudgetEntryUseCase(repository)
        assertEquals(Outcome.Failure(AppError.Validation("amountCents")), save(Fixtures.entry("1", 0, BudgetCategory.GROCERIES)))
        assertEquals(Outcome.Failure(AppError.Validation("description")), save(Fixtures.entry("1", 10, BudgetCategory.GROCERIES).copy(description = " ")))
        save(Fixtures.entry("2", 1_000, BudgetCategory.SALARY))
        save(Fixtures.entry("3", 400, BudgetCategory.GROCERIES))
        ObserveBudgetUseCase(repository)().test {
            val overview = awaitItem()
            assertEquals(600L, overview.summary.balanceCents)
            assertEquals(null, overview.salaryConfig)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun salaryConfigIsValidated() = runTest {
        val repository = FakeBudgetRepository()
        val valid = SalaryConfig(2_400_000, 150_000, 0, 0, 0, 23)
        assertEquals(Outcome.Failure(AppError.Validation("payDayOfMonth")), SaveSalaryConfigUseCase(repository)(valid.copy(payDayOfMonth = 32)))
        assertTrue(SaveSalaryConfigUseCase(repository)(valid) is Outcome.Success)
        assertEquals(valid, repository.config.value)
    }

    @Test
    fun payslipSyncCreatesIdempotentSalaryEntry() = runTest {
        val repository = FakeBudgetRepository()
        val sync = SyncPayslipToBudgetUseCase(repository)
        val payslip = Fixtures.payslip("p1", YearMonth.of(2027, 2), 150_000, 200_000)
        sync(payslip, "Stipendio febbraio")
        sync(payslip, "Stipendio febbraio")
        val entry = repository.entries.value.single()
        assertEquals("noipa_p1", entry.id)
        assertEquals(BudgetCategory.SALARY, entry.category)
        assertEquals(150_000L, entry.amountCents)
        assertEquals(LocalDate.of(2027, 2, 1), entry.date)
        assertEquals("p1", entry.sourcePayslipId)
    }

    @Test
    fun sickLeaveStatsFollowContractType() = runTest {
        val absences = FakeAbsenceRepository()
        val school = FakeCurrentService(permanent)
        absences.save(Fixtures.absence("a", AbsenceCategory.SICK_LEAVE, LocalDate.of(2027, 2, 1), LocalDate.of(2027, 2, 10)))
        ObserveSickLeaveStatsUseCase(absences, school, clock)().test {
            val stats = awaitItem()
            assertEquals(10, stats.daysInWindow)
            assertTrue(stats.tiersApplicable)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun dashboardCombinesAllSources() = runTest {
        val school = FakeCurrentService(permanent)
        val absences = FakeAbsenceRepository()
        val budget = FakeBudgetRepository()
        val noipa = FakeNoipaRepository()
        budget.saveEntry(Fixtures.entry("1", 1_000, BudgetCategory.SALARY))
        noipa.snapshot.value = noipa.snapshot.value.copy(
            upcomingPayments = listOf(
                com.nunziotech.koradest.core.model.UpcomingPayment("202602", YearMonth.of(2027, 2), 1, 1, LocalDate.of(2027, 2, 23), "", "", ""),
                com.nunziotech.koradest.core.model.UpcomingPayment("202604", YearMonth.of(2027, 4), 1, 1, LocalDate.of(2027, 4, 23), "", "", ""),
                com.nunziotech.koradest.core.model.UpcomingPayment("202603", YearMonth.of(2027, 3), 1, 1, LocalDate.of(2027, 3, 23), "", "", ""),
            ),
        )
        val familyBudget = ObserveFamilyBudgetUseCase(budget, FakeFamilyPlanRepository(), noipa)
        val settings = FakeSettingsRepository()
        ObserveDashboardUseCase(school, absences, familyBudget, settings, clock)().test {
            val dashboard = awaitItem()
            assertEquals(29, dashboard.service?.daysThisYear)
            assertEquals(LocalDate.of(2027, 3, 23), dashboard.credits.next?.date)
            assertEquals(LocalDate.of(2027, 2, 23), dashboard.credits.last?.date)
            assertEquals(true, dashboard.budgetStarted)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun dashboardExcludesIgnoredPendingInstallmentFromCredits() = runTest {
        val school = FakeCurrentService(permanent)
        val absences = FakeAbsenceRepository()
        val budget = FakeBudgetRepository()
        val noipa = FakeNoipaRepository()
        noipa.archive.value = com.nunziotech.koradest.core.model.NoipaArchive(
            school = listOf(
                com.nunziotech.koradest.core.model.SchoolPayrollRow(
                    com.nunziotech.koradest.core.model.SchoolPayrollSection.INSTALLMENTS,
                    listOf("ROSSI ANNA", "05 - 2017", "IN ATTESA DI FONDI", "1.100,00"),
                    emptyList(),
                    2017,
                ),
            ),
        )
        val familyBudget = ObserveFamilyBudgetUseCase(budget, FakeFamilyPlanRepository(), noipa)
        val settings = FakeSettingsRepository()
        ObserveDashboardUseCase(school, absences, familyBudget, settings, clock)().test {
            val before = awaitItem()
            assertEquals(1, before.credits.pendingCount)
            settings.update {
                it.copy(
                    ignoredPendingKeys = setOf(
                        com.nunziotech.koradest.core.domain.calc.PendingPaymentKeys.installment(YearMonth.of(2017, 5)),
                    ),
                )
            }
            val after = awaitItem()
            assertEquals(0, after.credits.pendingCount)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
