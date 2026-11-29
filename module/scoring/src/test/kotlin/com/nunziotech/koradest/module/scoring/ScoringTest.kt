package com.nunziotech.koradest.module.scoring

import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.Outcome
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private class MemoryStore : ScoringStore {
    val state = MutableStateFlow<ScoringProfile?>(null)
    override fun observe(): Flow<ScoringProfile?> = state
    override suspend fun write(profile: ScoringProfile): Outcome<Unit> {
        state.value = profile
        return Outcome.Success(Unit)
    }
    override suspend fun erase(): Outcome<Unit> {
        state.value = null
        return Outcome.Success(Unit)
    }
}

class ScoringTest {
    private val today = LocalDate.of(2027, 3, 1)
    private val clock = Clock.fixed(today.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC)

    private fun period(
        id: String,
        start: LocalDate,
        end: LocalDate,
        kind: ServiceKind = ServiceKind.PROFILE_SPECIFIC,
        role: AtaProfile? = AtaProfile.SCHOOL_COLLABORATOR,
        sector: SchoolSector = SchoolSector.STATE,
    ) = ServicePeriod(id, kind, role, sector, start, end)

    @Test
    fun gradeIsScaledToTenAndRounded() {
        assertEquals(8000, ThirdBandEngine.gradeMilli(GradeFraction(80, 100)))
        assertEquals(7170, ThirdBandEngine.gradeMilli(GradeFraction(7166, 10000)))
        assertEquals(6830, ThirdBandEngine.gradeMilli(GradeFraction(6833, 10000)))
        assertEquals(0, ThirdBandEngine.gradeMilli(null))
    }

    @Test
    fun cultureItemsDependOnAnnex() {
        val input = ScoringProfile(culture = setOf(CultureItem.DEGREE, CultureItem.DIPLOMA, CultureItem.DIGITAL_CERTIFICATION))
        assertEquals(2250, ThirdBandEngine.evaluate(AtaProfile.ADMINISTRATIVE_ASSISTANT, input).totalMilli)
        assertEquals(3250, ThirdBandEngine.evaluate(AtaProfile.WARDROBE_KEEPER, input).totalMilli)
        assertEquals(250, ThirdBandEngine.evaluate(AtaProfile.SCHOOL_COLLABORATOR, input).totalMilli)
    }

    @Test
    fun fullSchoolYearInStateSchoolIsSixPoints() {
        val input = ScoringProfile(services = listOf(period("a", LocalDate.of(2024, 9, 1), LocalDate.of(2025, 8, 31))))
        val result = ThirdBandEngine.evaluate(AtaProfile.SCHOOL_COLLABORATOR, input)
        assertEquals(6000, result.totalMilli)
        assertEquals(600, result.totalCentesimi)
    }

    @Test
    fun fractionAboveFifteenDaysCountsAsMonth() {
        assertEquals(1, ThirdBandEngine.monthsOf(46 - 30))
        assertEquals(0, ThirdBandEngine.monthsOf(15))
        assertEquals(1, ThirdBandEngine.monthsOf(16))
        assertEquals(2, ThirdBandEngine.monthsOf(46))
        assertEquals(12, ThirdBandEngine.monthsOf(400))
    }

    @Test
    fun nonStateServiceIsHalved() {
        val input = ScoringProfile(
            services = listOf(period("a", LocalDate.of(2024, 9, 1), LocalDate.of(2025, 8, 31), sector = SchoolSector.NON_STATE)),
        )
        assertEquals(3000, ThirdBandEngine.evaluate(AtaProfile.SCHOOL_COLLABORATOR, input).totalMilli)
    }

    @Test
    fun otherServiceUsesProfileSpecificCaps() {
        val other = ScoringProfile(
            services = listOf(period("a", LocalDate.of(2024, 9, 1), LocalDate.of(2025, 8, 31), ServiceKind.OTHER_SCHOOL, null)),
        )
        assertEquals(1800, ThirdBandEngine.evaluate(AtaProfile.SCHOOL_COLLABORATOR, other).totalMilli)
        assertEquals(1200, ThirdBandEngine.evaluate(AtaProfile.ADMINISTRATIVE_ASSISTANT, other).totalMilli)
        val admin = ScoringProfile(
            services = listOf(period("a", LocalDate.of(2024, 9, 1), LocalDate.of(2025, 8, 31), ServiceKind.STATE_ADMINISTRATION, null)),
        )
        assertEquals(600, ThirdBandEngine.evaluate(AtaProfile.SCHOOL_COLLABORATOR, admin).totalMilli)
    }

    @Test
    fun overlappingServicesCountOnceWithMostFavourable() {
        val input = ScoringProfile(
            services = listOf(
                period("a", LocalDate.of(2024, 9, 1), LocalDate.of(2024, 9, 30)),
                period("b", LocalDate.of(2024, 9, 1), LocalDate.of(2024, 9, 30), ServiceKind.OTHER_SCHOOL, null),
            ),
        )
        val result = ThirdBandEngine.evaluate(AtaProfile.SCHOOL_COLLABORATOR, input)
        assertEquals(500, result.totalMilli)
        assertEquals(30, result.discardedOverlapDays)
    }

    @Test
    fun yearCeilingFollowsMostFavourableKind() {
        val input = ScoringProfile(
            services = listOf(
                period("a", LocalDate.of(2024, 9, 1), LocalDate.of(2025, 2, 28)),
                period("b", LocalDate.of(2025, 3, 1), LocalDate.of(2025, 8, 31), ServiceKind.OTHER_SCHOOL, null),
            ),
        )
        val result = ThirdBandEngine.evaluate(AtaProfile.SCHOOL_COLLABORATOR, input)
        assertTrue(result.totalMilli <= 6000)
        assertEquals(1, result.years.size)
    }

    @Test
    fun specificServiceOnlyCountsForOwnProfile() {
        val input = ScoringProfile(
            services = listOf(period("a", LocalDate.of(2024, 9, 1), LocalDate.of(2025, 8, 31), role = AtaProfile.ADMINISTRATIVE_ASSISTANT)),
        )
        assertEquals(0, ThirdBandEngine.evaluate(AtaProfile.SCHOOL_COLLABORATOR, input).totalMilli)
        assertEquals(6000, ThirdBandEngine.evaluate(AtaProfile.ADMINISTRATIVE_ASSISTANT, input).totalMilli)
    }

    @Test
    fun whatIfReportsDelta() {
        val base = ScoringProfile(culture = setOf(CultureItem.DIGITAL_CERTIFICATION))
        val extra = ScoringProfile(culture = setOf(CultureItem.SOCIAL_CARE_QUALIFICATION))
        val result = ThirdBandEngine.whatIf(AtaProfile.SCHOOL_COLLABORATOR, base, extra)
        assertEquals(1000, result.deltaMilli)
    }

    @Test
    fun apiValidatesAndPersists() = runTest {
        val api = DefaultScoringApi(MemoryStore(), clock)
        assertEquals(Outcome.Failure(AppError.Validation("grade")), api.setGrade(GradeFraction(5, 10)))
        assertEquals(Outcome.Success(Unit), api.setGrade(GradeFraction(80, 100)))
        val future = period("f", LocalDate.of(2040, 1, 1), LocalDate.of(2040, 6, 1))
        assertEquals(Outcome.Failure(AppError.Validation("end")), api.upsertService(future))
        val ok = period("a", LocalDate.of(2025, 9, 1), LocalDate.of(2026, 6, 30))
        assertEquals(Outcome.Success(Unit), api.upsertService(ok))
        assertEquals(Outcome.Success(Unit), api.upsertService(ok.copy(end = LocalDate.of(2026, 8, 31))))
        assertEquals(1, api.observe().first().services.size)
        assertEquals(Outcome.Failure(AppError.Validation("role")), api.upsertService(ok.copy(id = "b", role = null)))
        assertTrue(api.observeThirdBand(AtaProfile.SCHOOL_COLLABORATOR).first().totalMilli > 8000)
        api.removeService("a")
        assertTrue(api.observe().first().services.isEmpty())
        api.erase()
        assertEquals(ScoringProfile(), api.observe().first())
    }
}
