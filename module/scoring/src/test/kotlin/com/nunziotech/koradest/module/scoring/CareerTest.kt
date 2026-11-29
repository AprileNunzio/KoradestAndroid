package com.nunziotech.koradest.module.scoring

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CareerTest {

    private val target = AtaProfile.SCHOOL_COLLABORATOR

    private fun service(
        id: String,
        start: LocalDate,
        end: LocalDate,
        role: AtaProfile? = target,
        sector: SchoolSector = SchoolSector.STATE,
    ) = ServicePeriod(
        id, if (role == null) ServiceKind.OTHER_SCHOOL else ServiceKind.PROFILE_SPECIFIC, role, sector, start, end,
    )

    private fun year(first: Int) = service("y$first", LocalDate.of(first, 9, 1), LocalDate.of(first + 1, 8, 31))

    @Test
    fun twoFullSchoolYearsReachTheRequirementBeforeTheEnd() {
        val input = ScoringProfile(services = listOf(year(2025), year(2026)))
        val today = LocalDate.of(2026, 11, 30)
        val result = CareerEngine.requirement(target, input, today, emptyList())
        assertEquals(450, result.days)
        assertEquals(720, result.daysWithPlanned)
        assertFalse(result.reached)
        assertEquals(LocalDate.of(2027, 8, 16), result.reachedOn)
        assertTrue(result.ongoing)
    }

    @Test
    fun onlyStateServiceInTheProfileOrTheNextLevelCounts() {
        val start = LocalDate.of(2024, 9, 1)
        val end = LocalDate.of(2024, 9, 30)
        assertTrue(CareerEngine.countsForRequirement(target, service("a", start, end, AtaProfile.SCHOOL_OPERATOR)))
        assertFalse(CareerEngine.countsForRequirement(target, service("b", start, end, AtaProfile.COOK)))
        assertFalse(CareerEngine.countsForRequirement(target, service("c", start, end, null)))
        assertFalse(CareerEngine.countsForRequirement(target, service("d", start, end, sector = SchoolSector.NON_STATE)))
        assertEquals(30, CareerEngine.commercialDays(start..end))
        assertEquals(30, CareerEngine.commercialDays(LocalDate.of(2025, 2, 1)..LocalDate.of(2025, 2, 28)))
    }

    @Test
    fun unpaidLeaveIsRemovedAndNeverReachesWithoutEnoughService() {
        val input = ScoringProfile(services = listOf(year(2025)))
        val unpaid = listOf(LocalDate.of(2025, 10, 1)..LocalDate.of(2025, 10, 31))
        val result = CareerEngine.requirement(target, input, LocalDate.of(2026, 9, 1), unpaid)
        assertEquals(330, result.days)
        assertNull(result.reachedOn)
    }

    @Test
    fun futureScoreIncludesPlannedServiceAndTitles() {
        val input = ScoringProfile(
            services = listOf(year(2026)),
            titles = listOf(Title("t", TitleKind.DIGITAL_CERTIFICATION, "Cert", LocalDate.of(2027, 1, 10))),
        )
        val today = LocalDate.of(2026, 11, 30)
        val now = CareerEngine.score(target, input, today, emptyList())
        val later = CareerEngine.score(target, input, LocalDate.of(2027, 8, 31), emptyList())
        assertEquals(1_500, now.totalMilli)
        assertEquals(6_250, later.totalMilli)
        assertEquals(LocalDate.of(2027, 8, 31), CareerEngine.projectionDates(input, today)[1])
    }

    @Test
    fun ataServiceInAnotherProfileScoresAsOtherService() {
        val input = ScoringProfile(
            services = listOf(
                service("a", LocalDate.of(2025, 9, 1), LocalDate.of(2025, 9, 30), AtaProfile.ADMINISTRATIVE_ASSISTANT),
            ),
        )
        assertEquals(150, CareerEngine.score(target, input, LocalDate.of(2026, 1, 1), emptyList()).totalMilli)
    }
}
