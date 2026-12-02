package com.nunziotech.koradest.module.scoring

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TeacherScoringTest {

    @Test
    fun evaluates180DaysAndFebruaryContinuityForGps() {
        val services = listOf(
            ServicePeriod(
                id = "t1",
                kind = ServiceKind.OTHER_SCHOOL,
                role = null,
                start = LocalDate.of(2024, 9, 15),
                end = LocalDate.of(2025, 6, 30),
            ),
            ServicePeriod(
                id = "t2",
                kind = ServiceKind.OTHER_SCHOOL,
                role = null,
                start = LocalDate.of(2026, 2, 1),
                end = LocalDate.of(2026, 6, 12),
            ),
            ServicePeriod(
                id = "t3",
                kind = ServiceKind.OTHER_SCHOOL,
                role = null,
                start = LocalDate.of(2023, 10, 1),
                end = LocalDate.of(2023, 11, 20),
            ),
        )

        val summary = TeacherScoring.evaluate(services, LocalDate.of(2026, 8, 31))
        assertEquals(3, summary.years.size)
        assertEquals(2, summary.validYears)
        val y2025 = summary.years.first { it.schoolYear == 2025 }
        assertTrue(y2025.februaryContinuity)
        assertTrue(y2025.validYear)
        assertEquals(12_000, y2025.specificMilli)
        assertEquals(6_000, y2025.aspecificMilli)

        val y2024 = summary.years.first { it.schoolYear == 2024 }
        assertTrue(y2024.validYear)
        assertEquals(12_000, y2024.specificMilli)

        val y2023 = summary.years.first { it.schoolYear == 2023 }
        assertFalse(y2023.validYear)
        assertEquals(4_000, y2023.specificMilli)
        assertEquals(2_000, y2023.aspecificMilli)
        assertEquals(28_000, summary.specificTotalMilli)
        assertEquals(14_000, summary.aspecificTotalMilli)
    }
}
