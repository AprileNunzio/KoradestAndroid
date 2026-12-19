package com.nunziotech.koradest.module.scoring

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class PreRoleRecognitionTest {

    private fun period(id: String, start: LocalDate, end: LocalDate, role: AtaProfile? = null) = ServicePeriod(
        id = id,
        kind = ServiceKind.PROFILE_SPECIFIC,
        role = role,
        start = start,
        end = end,
    )

    @Test
    fun teacherCountsOnlyDaysOfValidSchoolYears() {
        val input = ScoringProfile(
            services = listOf(
                period("a", LocalDate.of(2020, 9, 15), LocalDate.of(2021, 6, 30)),
                period("b", LocalDate.of(2021, 11, 1), LocalDate.of(2021, 11, 30)),
            ),
        )
        val days = java.time.temporal.ChronoUnit.DAYS.between(LocalDate.of(2020, 9, 15), LocalDate.of(2021, 6, 30)).toInt() + 1
        assertEquals(days / 30, PreRoleRecognition.estimateMonths(input, LocalDate.of(2023, 9, 1)))
    }

    @Test
    fun ataCountsFirstFourYearsFullAndTheRestAtTwoThirds() {
        val services = (0..4).map { year ->
            period("y$year", LocalDate.of(2015 + year, 9, 1), LocalDate.of(2016 + year, 6, 30), AtaProfile.SCHOOL_COLLABORATOR)
        }
        val input = ScoringProfile(services = services)
        assertEquals(4 * 12 + 8, PreRoleRecognition.estimateMonths(input, LocalDate.of(2021, 9, 1)))
    }

    @Test
    fun noPriorServiceGivesZero() {
        assertEquals(0, PreRoleRecognition.estimateMonths(ScoringProfile(), LocalDate.of(2023, 9, 1)))
    }
}
