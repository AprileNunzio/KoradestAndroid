package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.Lease
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SetAsideTest {

    private val today = LocalDate.of(2026, 12, 19)

    @Test
    fun recurringRentIsCountedOnceAtItsNextDue() {
        val lease = Lease(
            id = "l1",
            name = "Casa",
            rentCents = 40_000L,
            chargesCents = 5_000L,
            nextDue = LocalDate.of(2027, 1, 1),
        )
        val result = SetAside.plan(FamilyPlan(leases = listOf(lease)), today)
        assertEquals(1, result.items.size)
        assertEquals(45_000L, result.monthlyCents)
    }

    @Test
    fun emptyPlanNeedsNothingSetAside() {
        assertTrue(SetAside.plan(FamilyPlan(), today).items.isEmpty())
    }

    @Test
    fun ignoresDueDatesBeyondOneMonth() {
        val farLease = Lease(
            id = "l2",
            name = "Box",
            rentCents = 15_000L,
            chargesCents = 0L,
            nextDue = today.plusMonths(2),
        )
        assertTrue(SetAside.plan(FamilyPlan(leases = listOf(farLease)), today).items.isEmpty())
    }
}
