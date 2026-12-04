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

    @Test
    fun evaluatesGpsByClassOfCompetitionWithTitlesAndCustomScrutinyDate() {
        val services = listOf(
            ServicePeriod(
                id = "c1",
                kind = ServiceKind.OTHER_SCHOOL,
                start = LocalDate.of(2025, 2, 1),
                end = LocalDate.of(2025, 6, 8),
                teachingClassCode = "A-22",
            ),
            ServicePeriod(
                id = "c2",
                kind = ServiceKind.OTHER_SCHOOL,
                start = LocalDate.of(2023, 9, 15),
                end = LocalDate.of(2024, 6, 30),
                teachingClassCode = "A-12",
            ),
        )
        val titles = listOf(
            TeacherTitleKind.HABILITATION,
            TeacherTitleKind.LANGUAGE_B2,
            TeacherTitleKind.LANGUAGE_C1,
            TeacherTitleKind.DIGITAL_CERT,
            TeacherTitleKind.DIGITAL_CERT,
            TeacherTitleKind.DIGITAL_CERT,
            TeacherTitleKind.DIGITAL_CERT,
            TeacherTitleKind.DIGITAL_CERT,
        )
        val score = TeacherScoring.evaluateByClass(
            services = services,
            targetClassCode = "A-22",
            teacherTitles = titles,
            scrutinyDatesByYear = mapOf(2024 to LocalDate.of(2025, 6, 7)),
        )
        assertEquals(12_000, score.specificMilli)
        assertEquals(6_000, score.aspecificMilli)
        assertEquals(18_000, score.titlesMilli)
        assertEquals(36_000, score.totalMilli)
        assertEquals(2, score.validYears)
    }

    @Test
    fun plansReordersDeduplicatesAndExportsSchoolPreferences() {
        var list = emptyList<SchoolPreference>()
        list = SchoolPreferencePlanner.add(list, SchoolPreference("rmic000001", "IC Primo", "Roma", PreferenceContractKind.COI))
        list = SchoolPreferencePlanner.add(list, SchoolPreference("RMIC000001", "IC Primo", "Roma", PreferenceContractKind.COI))
        list = SchoolPreferencePlanner.add(list, SchoolPreference("RMIC000002", "IC Secondo", "Roma", PreferenceContractKind.COE))
        assertEquals(2, list.size)
        list = SchoolPreferencePlanner.move(list, 1, 0)
        assertEquals("RMIC000002", list.first().schoolCode)
        val csv = SchoolPreferencePlanner.exportCsv(list)
        assertTrue("1;RMIC000002;IC Secondo;Roma;COE;" in csv)
        list = SchoolPreferencePlanner.removeAt(list, 0)
        assertEquals(1, list.size)
    }
}
