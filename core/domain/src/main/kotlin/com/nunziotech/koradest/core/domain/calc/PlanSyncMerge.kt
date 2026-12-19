package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.Account
import com.nunziotech.koradest.core.model.Card
import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.Lease
import com.nunziotech.koradest.core.model.Loan
import com.nunziotech.koradest.core.model.PlannedItem
import com.nunziotech.koradest.core.model.SyncShare
import java.util.Locale

data class SharedStructures(
    val accounts: List<Account> = emptyList(),
    val cards: List<Card> = emptyList(),
    val loans: List<Loan> = emptyList(),
    val items: List<PlannedItem> = emptyList(),
    val leases: List<Lease> = emptyList(),
) {
    companion object {
        fun of(plan: FamilyPlan, kinds: Set<SyncShare>): SharedStructures = SharedStructures(
            accounts = if (SyncShare.ACCOUNTS in kinds) plan.accounts else emptyList(),
            cards = if (SyncShare.CARDS in kinds) plan.cards else emptyList(),
            loans = if (SyncShare.LOANS in kinds) plan.loans else emptyList(),
            items = if (SyncShare.PLANNED_ITEMS in kinds) plan.items else emptyList(),
            leases = if (SyncShare.LEASES in kinds) plan.leases else emptyList(),
        )
    }
}

data class StructureMerge(val plan: FamilyPlan, val idMap: Map<String, String>)

object PlanSyncMerge {

    fun structures(local: FamilyPlan, remote: SharedStructures, kinds: Set<SyncShare>): StructureMerge {
        val idMap = HashMap<String, String>()
        val accounts = if (SyncShare.ACCOUNTS in kinds) {
            union(local.accounts, remote.accounts, Account::name, Account::id, idMap) { it }
        } else {
            local.accounts
        }
        val cards = if (SyncShare.CARDS in kinds) {
            union(local.cards, remote.cards, Card::name, Card::id, idMap) { it.copy(accountId = idMap[it.accountId] ?: it.accountId) }
        } else {
            local.cards
        }
        val loans = if (SyncShare.LOANS in kinds) {
            union(local.loans, remote.loans, Loan::name, Loan::id, idMap) { it.copy(accountId = idMap[it.accountId] ?: it.accountId) }
        } else {
            local.loans
        }
        val items = if (SyncShare.PLANNED_ITEMS in kinds) {
            union(local.items, remote.items, PlannedItem::description, PlannedItem::id, idMap) {
                it.copy(sourceId = idMap[it.sourceId] ?: it.sourceId)
            }
        } else {
            local.items
        }
        val leases = if (SyncShare.LEASES in kinds) leases(local.leases, remote.leases, idMap) else local.leases
        return StructureMerge(
            plan = local.copy(accounts = accounts, cards = cards, loans = loans, items = items, leases = leases),
            idMap = idMap,
        )
    }

    fun leases(local: List<Lease>, remote: List<Lease>, idMap: Map<String, String> = emptyMap()): List<Lease> {
        val remoteByName = remote.associateBy { key(it.name) }
        val merged = local.map { mine ->
            val theirs = remoteByName[key(mine.name)] ?: return@map mine
            if (ahead(theirs, mine)) {
                mine.copy(nextDue = theirs.nextDue, partialPaidCents = theirs.partialPaidCents)
            } else {
                mine
            }
        }
        val known = local.map { key(it.name) }.toSet()
        val added = remote
            .filter { key(it.name) !in known }
            .map { it.copy(accountId = idMap[it.accountId] ?: it.accountId) }
        return merged + added
    }

    fun sources(
        local: Map<String, String>,
        remote: Map<String, String>,
        entryIds: Set<String>,
        knownSourceIds: Set<String>,
        idMap: Map<String, String> = emptyMap(),
    ): Map<String, String> {
        val additions = remote.mapValues { (_, sourceId) -> idMap[sourceId] ?: sourceId }.filter { (entryId, sourceId) ->
            entryId in entryIds && sourceId in knownSourceIds && local[entryId].isNullOrBlank()
        }
        return if (additions.isEmpty()) local else local + additions
    }

    fun sourceIds(plan: FamilyPlan): Set<String> = (plan.accounts.map { it.id } + plan.cards.map { it.id }).toSet()

    private fun <T> union(
        local: List<T>,
        remote: List<T>,
        name: (T) -> String,
        id: (T) -> String,
        idMap: MutableMap<String, String>,
        adapt: (T) -> T,
    ): List<T> {
        val byName = local.associateBy { key(name(it)) }
        val added = ArrayList<T>()
        remote.forEach { item ->
            val match = byName[key(name(item))]
            if (match != null) {
                idMap[id(item)] = id(match)
            } else {
                added += adapt(item)
            }
        }
        return local + added
    }

    private fun key(name: String): String = name.trim().lowercase(Locale.ROOT)

    private fun ahead(candidate: Lease, base: Lease): Boolean = when {
        candidate.nextDue.isAfter(base.nextDue) -> true
        candidate.nextDue.isBefore(base.nextDue) -> false
        else -> candidate.partialPaidCents > base.partialPaidCents
    }
}
