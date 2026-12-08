package com.nunziotech.koradest.module.scoring

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CareerChecklistTest {

    @Test
    fun requiresCiadForAdministrativeAssistantButNotSchoolCollaborator() {
        val base = ScoringProfile(
            target = AtaProfile.ADMINISTRATIVE_ASSISTANT,
            grade = GradeFraction(80, 100),
            services = listOf(
                ServicePeriod(
                    id = "s1",
                    kind = ServiceKind.PROFILE_SPECIFIC,
                    role = AtaProfile.ADMINISTRATIVE_ASSISTANT,
                    sector = SchoolSector.STATE,
                    start = LocalDate.of(2024, 9, 1),
                    end = LocalDate.of(2026, 8, 31),
                    schoolCode = "NAIC8AB001",
                ),
            ),
        )
        val withoutCiad = CareerChecklist.evaluate(base, null)
        assertTrue(withoutCiad.ciadRequired)
        assertFalse(withoutCiad.readyForThirdBand)

        val withCiad = CareerChecklist.evaluate(
            base.copy(titles = listOf(Title("t1", TitleKind.DIGITAL_LITERACY, "CIAD", LocalDate.of(2025, 1, 1)))),
            null,
        )
        assertTrue(withCiad.readyForThirdBand)
        assertTrue(withCiad.allSchoolsCoded)

        val cs = CareerChecklist.evaluate(base.copy(target = AtaProfile.SCHOOL_COLLABORATOR), null)
        assertFalse(cs.ciadRequired)
        assertTrue(cs.readyForThirdBand)
    }
}
