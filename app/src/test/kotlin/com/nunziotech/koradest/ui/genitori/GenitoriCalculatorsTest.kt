package com.nunziotech.koradest.ui.genitori

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GenitoriCalculatorsTest {

    @Test
    fun `dueDateFromLastPeriod adds 280 days`() {
        val lastPeriod = LocalDate.of(2026, 1, 1)
        assertEquals(LocalDate.of(2026, 10, 8), GenitoriCalculators.dueDateFromLastPeriod(lastPeriod))
    }

    @Test
    fun `calculatePregnancyProgress computes week and trimester accurately`() {
        val dueDate = LocalDate.of(2026, 10, 8)
        val today = dueDate.minusWeeks(10) // week 30
        val progress = GenitoriCalculators.calculatePregnancyProgress(dueDate, today)
        assertEquals(30, progress.week)
        assertEquals(3, progress.trimester)
        assertEquals(70, progress.daysRemaining)
    }

    @Test
    fun `calculateTimeline respects 2+3 and 1+4 formulas`() {
        val dueDate = LocalDate.of(2026, 10, 15)
        val standard = GenitoriCalculators.calculateTimeline(dueDate, MaternityFormula.TWO_PLUS_THREE)
        assertEquals(LocalDate.of(2026, 8, 15), standard.maternityStart)
        assertEquals(LocalDate.of(2027, 1, 15), standard.maternityEnd)
        assertEquals(LocalDate.of(2026, 8, 15), standard.paternityWindowStart)
        assertEquals(LocalDate.of(2027, 3, 15), standard.paternityWindowEnd)

        val flexible = GenitoriCalculators.calculateTimeline(dueDate, MaternityFormula.ONE_PLUS_FOUR)
        assertEquals(LocalDate.of(2026, 9, 15), flexible.maternityStart)
        assertEquals(LocalDate.of(2027, 2, 15), flexible.maternityEnd)
    }

    @Test
    fun `calculateParentalLeavePay splits 100, 80, and 30 percent days`() {
        val breakdown = GenitoriCalculators.calculateParentalLeavePay(
            daysRequested = 60,
            childUnderSix = true,
            alreadyUsedFullPayDays = 10,
            alreadyUsed80Days = 70,
            alreadyUsedTotalParentalDays = 80,
        )
        assertEquals(20, breakdown.daysAt100)
        assertEquals(20, breakdown.daysAt80)
        assertEquals(20, breakdown.daysAt30)
        assertEquals(0, breakdown.daysAt0)
    }

    @Test
    fun `pregnancy weeks cover 4 to 42 continuously`() {
        for (week in 4..42) {
            val info = GenitoriPregnancyData.forWeek(week)
            assertEquals(week, info.week)
            assertTrue(info.babyDevelopment.isNotBlank())
            assertTrue(info.fatherTips.isNotBlank())
        }
    }

    @Test
    fun `estimateBenefits computes 2025+ new birth bonus and nursery bonus`() {
        val result = GenitoriCalculators.estimateBenefits(
            MoneyEstimateInput(
                iseeBracket = IseeBracket.FROM_17K_TO_25K,
                childrenCount = 1,
                motherUnder21 = false,
                bothParentsWorking = true,
                isBorn2025OrLater = true,
                attendsNursery = true,
                contractKind = SchoolContractKind.TI,
                monthlyGrossCents = 180_000L,
            ),
        )
        assertEquals(100_000L, result.bonusNuoviNatiCents)
        assertEquals(360_000L, result.bonusNidoAnnualCents)
        assertEquals((16_500L + 2_600L) * 12L, result.auuAnnualCents)
        assertEquals(6_000L, result.dailyPay100Cents)
    }

    @Test
    fun `work protections cover every school staff profile including CS`() {
        SchoolStaffRole.entries.forEach { role ->
            val rule = GenitoriWorkProtectionData.forProfile(role)
            assertTrue(rule.forbiddenTasks.isNotEmpty())
            assertTrue(rule.adaptedTasks.isNotEmpty())
            assertTrue(rule.activeRights.isNotEmpty())
        }
    }

    @Test
    fun `request templates replace placeholders with state values`() {
        val state = GenitoriProfileState(
            applicantFullName = "Maria Rossi",
            schoolName = "IC Leonardo da Vinci",
            staffRole = SchoolStaffRole.ATA_CS,
            contractKind = SchoolContractKind.TI,
            dueDateIso = "2026-10-15",
        )
        val template = GenitoriRequestsData.templates.first()
        val rendered = GenitoriRequestsData.renderBody(template, state)
        assertTrue(rendered.contains("Maria Rossi"))
        assertTrue(rendered.contains("IC Leonardo da Vinci"))
        assertTrue(rendered.contains("Collaboratore Scolastico (CS)"))
    }

    @Test
    fun `dueDateFromPositiveTest adds 252 days`() {
        val testDate = LocalDate.of(2026, 1, 29)
        assertEquals(LocalDate.of(2026, 10, 8), GenitoriCalculators.dueDateFromPositiveTest(testDate))
    }

    @Test
    fun `estimateBenefits unlocks 3+ children, 4+ flat bonus, disability, and out-of-region rights`() {
        val result = GenitoriCalculators.estimateBenefits(
            MoneyEstimateInput(
                iseeBracket = IseeBracket.UNDER_17K,
                childrenCount = 4,
                disabledChildrenCount = 1,
                nurseryChildrenCount = 1,
                motherUnder21 = false,
                bothParentsWorking = true,
                isBorn2025OrLater = true,
                attendsNursery = true,
                isOutOfRegion = true,
                contractKind = SchoolContractKind.TI,
                monthlyGrossCents = 180_000L,
            ),
        )
        assertTrue(result.auuMonthlyCents > 100_000L)
        assertTrue(result.extraDiscountsAndRights.any { it.contains("ARERA") })
        assertTrue(result.extraDiscountsAndRights.any { it.contains("150 €") })
        assertTrue(result.extraDiscountsAndRights.any { it.contains("Legge 104") })
        assertTrue(result.extraDiscountsAndRights.any { it.contains("Fuori Regione") })
    }

    @Test
    fun `computeCoupleLeaves unlocks dad bonus month and detects ARAN weekend gap`() {
        val entries = listOf(
            CoupleLeaveEntry(
                id = "1",
                parent = ParentRole.MOTHER,
                kind = CoupleLeaveKind.CONGEDO_PARENTALE,
                startDateIso = "2026-10-05",
                endDateIso = "2026-10-09",
                days = 5,
            ),
            CoupleLeaveEntry(
                id = "2",
                parent = ParentRole.MOTHER,
                kind = CoupleLeaveKind.CONGEDO_PARENTALE,
                startDateIso = "2026-10-12",
                endDateIso = "2026-10-16",
                days = 5,
            ),
            CoupleLeaveEntry(
                id = "3",
                parent = ParentRole.FATHER,
                kind = CoupleLeaveKind.CONGEDO_PARENTALE,
                startDateIso = "2026-11-01",
                endDateIso = "2027-01-29",
                days = 90,
            ),
        )
        val summary = computeCoupleLeaves(entries)
        assertEquals(10, summary.momParentalDays)
        assertEquals(90, summary.dadParentalDays)
        assertEquals(100, summary.totalParentalDays)
        assertTrue(summary.dadBonusMonthUnlocked)
        assertEquals(330, summary.coupleParentalMaxDays)
        assertEquals(30, summary.used100Days)
        assertEquals(70, summary.used80Days)
        assertEquals(20, summary.remaining80Days)
        assertTrue(summary.aranWeekendWarnings.size == 1)
    }
}
