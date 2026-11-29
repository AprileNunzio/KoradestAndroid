package com.nunziotech.koradest.module.scoring

import com.nunziotech.koradest.core.model.ContractType
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PathTest {

    private fun period(
        id: String,
        role: AtaProfile?,
        start: LocalDate,
        end: LocalDate,
        contract: ContractType = ContractType.FIXED_TERM_UNTIL_31_AUGUST,
    ) = ServicePeriod(
        id = id,
        kind = if (role == null) ServiceKind.OTHER_SCHOOL else ServiceKind.PROFILE_SPECIFIC,
        role = role,
        start = start,
        end = end,
        contract = contract,
    )

    private val collaborator = AtaProfile.SCHOOL_COLLABORATOR
    private val administrative = AtaProfile.ADMINISTRATIVE_ASSISTANT

    private val career = ScoringProfile(
        services = listOf(
            period("a", collaborator, LocalDate.of(2018, 9, 1), LocalDate.of(2020, 8, 31)),
            period("b", collaborator, LocalDate.of(2020, 9, 1), LocalDate.of(2026, 8, 31), ContractType.PERMANENT),
            period("c", administrative, LocalDate.of(2022, 9, 1), LocalDate.of(2024, 8, 31)),
            period("d", administrative, LocalDate.of(2026, 9, 1), LocalDate.of(2027, 8, 31), ContractType.PERMANENT),
        ),
    )

    @Test
    fun followsPassagesBetweenProfiles() {
        val items = CareerPath.items(career, emptyList())
        val tenures = items.filterIsInstance<PathItem.Tenure>()
        assertEquals(listOf(collaborator, administrative), tenures.map { it.track.role })
        assertEquals(collaborator, tenures.last().previous?.role)
        val temporary = items.filterIsInstance<PathItem.Stage>().single { it.keptTenure != null }
        assertEquals(administrative, temporary.track.role)
        val reached = items.filterIsInstance<PathItem.RequirementReached>().map { it.profile }.toSet()
        assertEquals(setOf(collaborator, administrative), reached)
    }

    @Test
    fun permanentRankingUsesOfficialMonthlyPoints() {
        val input = ScoringProfile(
            grade = GradeFraction(80, 100),
            services = listOf(period("a", administrative, LocalDate.of(2024, 9, 1), LocalDate.of(2025, 8, 31))),
        )
        val own = PermanentRanking.score(administrative, input, LocalDate.of(2026, 1, 1), emptyList())!!
        assertEquals(8000 + 6000, own.totalMilli)
        val other = PermanentRanking.score(collaborator, input, LocalDate.of(2026, 1, 1), emptyList())!!
        assertEquals(3000 + 1800, other.totalMilli)
        assertNull(PermanentRanking.score(AtaProfile.SCHOOL_OPERATOR, input, LocalDate.of(2026, 1, 1), emptyList()))
    }

    @Test
    fun seniorityStepsFollowTenureAndRecognisedService() {
        val input = career.copy(
            seniority = SenioritySettings(tenureStart = LocalDate.of(2020, 9, 1), recognisedMonths = 24),
        )
        val status = Seniority.status(input, LocalDate.of(2026, 11, 29), emptyList())!!
        assertEquals(0, status.current.fromYears)
        assertEquals(LocalDate.of(2027, 9, 1), status.next?.date)
        assertNotNull(Seniority.defaultTenureStart(career))
    }
}
