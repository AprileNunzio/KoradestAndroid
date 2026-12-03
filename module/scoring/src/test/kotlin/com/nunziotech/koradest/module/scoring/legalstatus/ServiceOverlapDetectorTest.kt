package com.nunziotech.koradest.module.scoring.legalstatus

import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.module.scoring.AtaProfile
import com.nunziotech.koradest.module.scoring.SchoolSector
import com.nunziotech.koradest.module.scoring.ServiceKind
import com.nunziotech.koradest.module.scoring.ServicePeriod
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ServiceOverlapDetectorTest {

    @Test
    fun detectsIllegalOverlapBetweenTwoFullTimeContracts() {
        val a = ServicePeriod(
            id = "1",
            kind = ServiceKind.PROFILE_SPECIFIC,
            role = AtaProfile.SCHOOL_COLLABORATOR,
            sector = SchoolSector.STATE,
            start = LocalDate.of(2025, 9, 1),
            end = LocalDate.of(2026, 6, 30),
            contract = ContractType.FIXED_TERM_UNTIL_30_JUNE,
        )
        val b = a.copy(id = "2", start = LocalDate.of(2026, 1, 1), end = LocalDate.of(2026, 3, 31))
        val overlaps = ServiceOverlapDetector.detect(listOf(a, b))
        assertEquals(1, overlaps.size)
        assertEquals(LocalDate.of(2026, 1, 1), overlaps.first().from)
        assertEquals(LocalDate.of(2026, 3, 31), overlaps.first().to)
    }

    @Test
    fun allowsArt70AndPartTimeCompletion() {
        val tenureCs = ServicePeriod(
            id = "t",
            kind = ServiceKind.PROFILE_SPECIFIC,
            role = AtaProfile.SCHOOL_COLLABORATOR,
            start = LocalDate.of(2025, 9, 1),
            end = LocalDate.of(2026, 8, 31),
            contract = ContractType.PERMANENT,
        )
        val art70At = ServicePeriod(
            id = "s",
            kind = ServiceKind.PROFILE_SPECIFIC,
            role = AtaProfile.TECHNICAL_ASSISTANT,
            start = LocalDate.of(2025, 9, 1),
            end = LocalDate.of(2026, 6, 30),
            contract = ContractType.FIXED_TERM_UNTIL_30_JUNE,
        )
        assertTrue(ServiceOverlapDetector.detect(listOf(tenureCs, art70At)).isEmpty())

        val pt1 = art70At.copy(id = "p1", weeklyHours = 18, fullHours = 36)
        val pt2 = art70At.copy(id = "p2", weeklyHours = 18, fullHours = 36)
        assertTrue(ServiceOverlapDetector.detect(listOf(pt1, pt2)).isEmpty())
    }
}
