package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.Account
import com.nunziotech.koradest.core.model.AccountKind
import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.Lease
import com.nunziotech.koradest.core.model.SyncShare
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class PlanSyncMergeTest {

    private val base = Lease(
        id = "l1",
        name = "Casa",
        rentCents = 40_000L,
        chargesCents = 5_000L,
        nextDue = LocalDate.of(2026, 12, 1),
    )

    private val account = Account(id = "a1", name = "Conto", kind = AccountKind.CHECKING, openingCents = 0L, openingDate = LocalDate.of(2026, 1, 1))

    @Test
    fun paidRentOnPartnerPhoneAdvancesTheLocalLeaseMatchedByName() {
        val remote = base.copy(id = "other", name = " casa ", nextDue = LocalDate.of(2027, 1, 1))
        val merged = PlanSyncMerge.leases(listOf(base), listOf(remote)).single()
        assertEquals(remote.nextDue, merged.nextDue)
        assertEquals("l1", merged.id)
    }

    @Test
    fun olderRemoteStateNeverRewindsALease() {
        val local = base.copy(nextDue = LocalDate.of(2027, 1, 1))
        assertEquals(local, PlanSyncMerge.leases(listOf(local), listOf(base)).single())
    }

    @Test
    fun unknownRemoteLeaseIsAddedOnlyWhenSharingIsOn() {
        val remote = SharedStructures(leases = listOf(base))
        val off = PlanSyncMerge.structures(FamilyPlan(), remote, emptySet())
        val on = PlanSyncMerge.structures(FamilyPlan(), remote, setOf(SyncShare.LEASES))
        assertEquals(0, off.plan.leases.size)
        assertEquals(1, on.plan.leases.size)
    }

    @Test
    fun accountsWithTheSameNameAreMappedInsteadOfDuplicated() {
        val remote = SharedStructures(accounts = listOf(account.copy(id = "b9")))
        val result = PlanSyncMerge.structures(FamilyPlan(accounts = listOf(account)), remote, setOf(SyncShare.ACCOUNTS))
        assertEquals(1, result.plan.accounts.size)
        assertEquals("a1", result.idMap["b9"])
    }

    @Test
    fun sourcesAreTranslatedAndAddedOnlyForKnownEntriesAndSources() {
        val merged = PlanSyncMerge.sources(
            local = mapOf("a" to "cash"),
            remote = mapOf("a" to "card", "b" to "b9", "c" to "x"),
            entryIds = setOf("a", "b"),
            knownSourceIds = setOf("cash", "a1"),
            idMap = mapOf("b9" to "a1"),
        )
        assertEquals(mapOf("a" to "cash", "b" to "a1"), merged)
    }
}
