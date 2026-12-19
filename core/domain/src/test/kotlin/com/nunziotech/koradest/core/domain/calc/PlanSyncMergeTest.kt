package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.Lease
import java.time.LocalDate
import org.junit.Test
import org.junit.Assert.assertEquals

class PlanSyncMergeTest {

    private val base = Lease(
        id = "l1",
        name = "Casa",
        rentCents = 40_000L,
        chargesCents = 5_000L,
        nextDue = LocalDate.of(2026, 12, 1),
    )

    @Test
    fun paidRentOnPartnerPhoneAdvancesTheLocalLease() {
        val remote = base.copy(nextDue = LocalDate.of(2027, 1, 1))
        assertEquals(remote.nextDue, PlanSyncMerge.leases(listOf(base), listOf(remote)).single().nextDue)
    }

    @Test
    fun partialPaymentIsKeptWhenTheDueDateIsTheSame() {
        val remote = base.copy(partialPaidCents = 25_000L)
        assertEquals(25_000L, PlanSyncMerge.leases(listOf(base), listOf(remote)).single().partialPaidCents)
    }

    @Test
    fun olderRemoteStateNeverRewindsALease() {
        val local = base.copy(nextDue = LocalDate.of(2027, 1, 1))
        assertEquals(local, PlanSyncMerge.leases(listOf(local), listOf(base)).single())
    }

    @Test
    fun unknownRemoteLeasesAreNotResurrected() {
        assertEquals(emptyList<Lease>(), PlanSyncMerge.leases(emptyList(), listOf(base)))
    }

    @Test
    fun sourcesAreAddedOnlyForKnownEntriesWithoutALocalSource() {
        val merged = PlanSyncMerge.sources(
            local = mapOf("a" to "cash"),
            remote = mapOf("a" to "card", "b" to "card", "c" to "card"),
            entryIds = setOf("a", "b"),
        )
        assertEquals(mapOf("a" to "cash", "b" to "card"), merged)
    }
}
