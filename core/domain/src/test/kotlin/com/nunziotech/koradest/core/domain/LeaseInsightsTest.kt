package com.nunziotech.koradest.core.domain

import com.nunziotech.koradest.core.domain.calc.LeaseInsights
import com.nunziotech.koradest.core.domain.calc.LeasePaymentState
import com.nunziotech.koradest.core.domain.calc.LeaseStatus
import com.nunziotech.koradest.core.domain.calc.LedgerEntry
import com.nunziotech.koradest.core.domain.calc.LedgerOrigin
import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.BudgetEntry
import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.Frequency
import com.nunziotech.koradest.core.model.Lease
import com.nunziotech.koradest.core.model.LeaseContractType
import com.nunziotech.koradest.core.model.LeaseRole
import com.nunziotech.koradest.core.model.PlannedItem
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LeaseInsightsTest {

    private val lease = Lease(
        id = "l1",
        name = "Casa",
        rentCents = 50_000L,
        chargesCents = 5_000L,
        nextDue = LocalDate.of(2026, 12, 1),
        endsOn = LocalDate.of(2030, 11, 30),
        startsOn = LocalDate.of(2026, 12, 1),
        contractType = LeaseContractType.FOUR_PLUS_FOUR,
        noticeMonths = 6,
        annualIncreaseBps = 75,
    )

    private fun paid(id: String, date: LocalDate, cents: Long) = LedgerEntry(
        BudgetEntry(id, date, "Casa", cents, BudgetCategory.RENT_MORTGAGE, true, "", null),
        LedgerOrigin.MANUAL,
        expected = false,
    )

    @Test
    fun endDateFollowsTheContractTerm() {
        assertEquals(LocalDate.of(2030, 11, 30), LeaseInsights.suggestedEnd(LocalDate.of(2026, 12, 1), 48))
        assertNull(LeaseInsights.suggestedEnd(LocalDate.of(2026, 12, 1), 0))
    }

    @Test
    fun noticeDeadlineAndStatus() {
        assertEquals(LocalDate.of(2030, 5, 30), LeaseInsights.noticeDeadline(lease))
        val summary = LeaseInsights.summarize(lease, emptyList(), LocalDate.of(2026, 12, 21))
        assertEquals(LeaseStatus.ACTIVE, summary.status)
        assertEquals(LeaseStatus.NOTICE_WINDOW, LeaseInsights.summarize(lease, emptyList(), LocalDate.of(2030, 6, 10)).status)
        assertEquals(LeaseStatus.ENDING_SOON, LeaseInsights.summarize(lease, emptyList(), LocalDate.of(2030, 10, 15)).status)
        assertEquals(LeaseStatus.ENDED, LeaseInsights.summarize(lease, emptyList(), LocalDate.of(2031, 1, 1)).status)
    }

    @Test
    fun istatIncreaseIsProjectedFromTheAnniversary() {
        val summary = LeaseInsights.summarize(lease, emptyList(), LocalDate.of(2026, 12, 21))
        assertEquals(LocalDate.of(2027, 12, 1), summary.nextIncreaseOn)
        assertEquals(50_375L + 5_000L, summary.rentAfterIncreaseCents)
        assertNull(LeaseInsights.summarize(lease.copy(annualIncreaseBps = 0), emptyList(), LocalDate.of(2026, 12, 21)).nextIncreaseOn)
    }

    @Test
    fun paidThisYearCountsOnlyThisLeaseAndYear() {
        val ledger = listOf(
            paid("lease:l1:2026-12-01", LocalDate.of(2026, 12, 1), 55_000L),
            paid("lease:l1:2026-11-01:0:0", LocalDate.of(2026, 11, 1), 20_000L),
            paid("lease:other:2026-12-01", LocalDate.of(2026, 12, 1), 99_000L),
            paid("lease:l1:2025-12-01", LocalDate.of(2025, 12, 1), 10_000L),
        )
        assertEquals(75_000L, LeaseInsights.summarize(lease, ledger, LocalDate.of(2026, 12, 21)).paidThisYearCents)
    }

    @Test
    fun progressIsPercentOfTheContractElapsed() {
        val summary = LeaseInsights.summarize(lease, emptyList(), LocalDate.of(2028, 12, 1))
        assertEquals(50, summary.progressPercent)
    }

    @Test
    fun simulates75PercentIstatAdjustment() {
        // 500€ rent, 2.00% ISTAT index * 75% = 1.50% -> 507.50€
        assertEquals(50_750L, LeaseInsights.simulateIstat(50_000L, 200))
        assertEquals(50_000L, LeaseInsights.simulateIstat(50_000L, 0))
    }

    @Test
    fun computes12MonthChartHistoryAndUtilities() {
        val enriched = lease.copy(
            expectedAdjustmentCents = 12_000L,
            skippedDueDates = listOf(LocalDate.of(2026, 10, 1)),
            nextDue = LocalDate.of(2026, 12, 1),
        )
        val ledger = listOf(
            paid("lease:l1:2026-11-01", LocalDate.of(2026, 11, 1), 55_000L),
        )
        val plan = FamilyPlan(
            items = listOf(
                PlannedItem("u1", "Luce", 6_000L, BudgetCategory.HOUSING_UTILITIES, Frequency.MONTHLY, LocalDate.of(2026, 1, 1)),
            ),
        )
        val summary = LeaseInsights.summarize(enriched, ledger, LocalDate.of(2026, 12, 21), plan)
        assertEquals(12, summary.last12Months.size)
        assertEquals(1_000L, summary.monthlyAdjustmentReserveCents)
        assertEquals(6_000L, summary.utilitiesMonthlyCents)
        assertEquals(61_000L, summary.totalHousingMonthlyCents)
        assertEquals(LeasePaymentState.PAID, summary.last12Months[10].state)
        assertEquals(LeasePaymentState.SKIPPED, summary.last12Months[9].state)
        assertEquals(LeasePaymentState.LATE, summary.last12Months[11].state)
        assertEquals(3, summary.history.size)
    }

    @Test
    fun computesLandlordFlatAndRegistrationTaxes() {
        val landlordFlat = lease.copy(role = LeaseRole.LANDLORD, flatTaxBps = 2_100)
        val flatSummary = LeaseInsights.summarize(landlordFlat, emptyList(), LocalDate.of(2026, 12, 21))
        assertEquals(126_000L, flatSummary.annualFlatTaxCents)
        assertNull(flatSummary.registrationTaxCents)

        val landlordReg = lease.copy(role = LeaseRole.LANDLORD, flatTaxBps = 0)
        val regSummary = LeaseInsights.summarize(landlordReg, emptyList(), LocalDate.of(2026, 12, 21))
        assertNull(regSummary.annualFlatTaxCents)
        assertEquals(12_000L, regSummary.registrationTaxCents)
    }
}
