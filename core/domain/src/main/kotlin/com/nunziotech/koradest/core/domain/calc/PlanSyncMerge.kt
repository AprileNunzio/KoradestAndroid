package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.Lease

object PlanSyncMerge {

    fun leases(local: List<Lease>, remote: List<Lease>): List<Lease> {
        val remoteById = remote.associateBy { it.id }
        return local.map { mine ->
            val theirs = remoteById[mine.id] ?: return@map mine
            if (ahead(theirs, mine)) {
                mine.copy(nextDue = theirs.nextDue, partialPaidCents = theirs.partialPaidCents)
            } else {
                mine
            }
        }
    }

    fun sources(
        local: Map<String, String>,
        remote: Map<String, String>,
        entryIds: Set<String>,
    ): Map<String, String> {
        val additions = remote.filter { (entryId, sourceId) ->
            entryId in entryIds && sourceId.isNotBlank() && local[entryId].isNullOrBlank()
        }
        return if (additions.isEmpty()) local else local + additions
    }

    private fun ahead(candidate: Lease, base: Lease): Boolean = when {
        candidate.nextDue.isAfter(base.nextDue) -> true
        candidate.nextDue.isBefore(base.nextDue) -> false
        else -> candidate.partialPaidCents > base.partialPaidCents
    }
}
