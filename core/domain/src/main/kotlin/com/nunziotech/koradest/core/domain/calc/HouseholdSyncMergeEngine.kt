package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.BudgetEntry
import com.nunziotech.koradest.core.model.EntryAttribution
import com.nunziotech.koradest.core.model.FamilyAsset
import com.nunziotech.koradest.core.model.SavingsGoal
import com.nunziotech.koradest.core.model.SettlementRecord
import com.nunziotech.koradest.core.model.SyncConflict
import kotlin.math.abs

data class SyncMergeResult(
    val entries: List<BudgetEntry>,
    val attributions: Map<String, EntryAttribution>,
    val tombstones: Map<String, Long>,
    val goals: List<SavingsGoal>,
    val assets: List<FamilyAsset>,
    val newConflicts: List<SyncConflict>,
    val addedCount: Int,
    val updatedCount: Int,
    val settlements: List<SettlementRecord> = emptyList(),
)

enum class ConflictResolution {
    KEEP_LOCAL,
    KEEP_REMOTE,
    KEEP_BOTH,
}

object HouseholdSyncMergeEngine {

    private const val ToleranceBps = 100L
    private const val FullBps = 10_000L

    fun merge(
        localEntries: List<BudgetEntry>,
        localAttributions: Map<String, EntryAttribution>,
        localTombstones: Map<String, Long>,
        localGoals: List<SavingsGoal>,
        localAssets: List<FamilyAsset>,
        remoteEntries: List<BudgetEntry>,
        remoteAttributions: Map<String, EntryAttribution>,
        remoteTombstones: Map<String, Long>,
        remoteGoals: List<SavingsGoal>,
        remoteAssets: List<FamilyAsset>,
        remotePeerName: String,
        nowEpochMs: Long,
        localSettlements: List<SettlementRecord> = emptyList(),
        remoteSettlements: List<SettlementRecord> = emptyList(),
    ): SyncMergeResult {
        val mergedTombstones = HashMap<String, Long>(localTombstones)
        for ((id, ts) in remoteTombstones) {
            val prev = mergedTombstones[id] ?: 0L
            if (ts > prev) mergedTombstones[id] = ts
        }

        val entriesById = LinkedHashMap<String, BudgetEntry>()
        val attrsById = HashMap<String, EntryAttribution>()
        for (entry in localEntries) {
            val deletedAt = mergedTombstones[entry.id] ?: 0L
            val updatedAt = localAttributions[entry.id]?.updatedAtEpochMs ?: 0L
            if (deletedAt <= updatedAt) {
                entriesById[entry.id] = entry
                localAttributions[entry.id]?.let { attrsById[entry.id] = it }
            }
        }

        val conflicts = ArrayList<SyncConflict>()
        var added = 0
        var updated = 0

        for (remote in remoteEntries) {
            val remoteAttr = remoteAttributions[remote.id] ?: EntryAttribution()
            val deletedAt = mergedTombstones[remote.id] ?: 0L
            if (deletedAt > remoteAttr.updatedAtEpochMs) continue

            val existingSameId = entriesById[remote.id]
            if (existingSameId != null) {
                val localAttr = attrsById[remote.id] ?: EntryAttribution()
                if (remoteAttr.updatedAtEpochMs > localAttr.updatedAtEpochMs) {
                    entriesById[remote.id] = remote
                    attrsById[remote.id] = remoteAttr
                    updated++
                }
                continue
            }

            val potentialDuplicate = entriesById.values.firstOrNull { local ->
                isSameDayDuplicateCandidate(
                    local = local,
                    localAttr = attrsById[local.id],
                    remote = remote,
                    remoteAttr = remoteAttr,
                )
            }
            if (potentialDuplicate != null) {
                conflicts += SyncConflict(
                    id = "${potentialDuplicate.id}__${remote.id}",
                    localEntry = potentialDuplicate,
                    remoteEntry = remote,
                    localAttribution = attrsById[potentialDuplicate.id] ?: EntryAttribution(),
                    remoteAttribution = remoteAttr,
                    remotePeerName = remotePeerName,
                    detectedAtEpochMs = nowEpochMs,
                )
            } else {
                entriesById[remote.id] = remote
                attrsById[remote.id] = remoteAttr
                added++
            }
        }

        val mergedGoals = mergeByTimestamp(
            local = localGoals,
            remote = remoteGoals,
            idOf = { it.id },
            updatedOf = { it.updatedAtEpochMs },
            tombstones = mergedTombstones,
        )
        val mergedAssets = mergeByTimestamp(
            local = localAssets,
            remote = remoteAssets,
            idOf = { it.id },
            updatedOf = { it.updatedAtEpochMs },
            tombstones = mergedTombstones,
        )
        val mergedSettlements = mergeByTimestamp(
            local = localSettlements,
            remote = remoteSettlements,
            idOf = { it.id },
            updatedOf = { it.updatedAtEpochMs },
            tombstones = mergedTombstones,
        )

        return SyncMergeResult(
            entries = entriesById.values.sortedByDescending { it.date },
            attributions = attrsById,
            tombstones = mergedTombstones,
            goals = mergedGoals,
            assets = mergedAssets,
            newConflicts = conflicts,
            addedCount = added,
            updatedCount = updated,
            settlements = mergedSettlements,
        )
    }

    fun resolveConflict(
        conflict: SyncConflict,
        resolution: ConflictResolution,
        entries: List<BudgetEntry>,
        attributions: Map<String, EntryAttribution>,
        tombstones: Map<String, Long>,
        nowEpochMs: Long,
    ): Triple<List<BudgetEntry>, Map<String, EntryAttribution>, Map<String, Long>> {
        val nextEntries = entries.associateBy { it.id }.toMutableMap()
        val nextAttrs = attributions.toMutableMap()
        val nextTombstones = tombstones.toMutableMap()
        when (resolution) {
            ConflictResolution.KEEP_LOCAL -> {
                nextAttrs.remove(conflict.remoteEntry.id)
                nextTombstones[conflict.remoteEntry.id] = nowEpochMs
                val localAttr = nextAttrs[conflict.localEntry.id] ?: conflict.localAttribution
                nextAttrs[conflict.localEntry.id] = localAttr.copy(updatedAtEpochMs = maxOf(localAttr.updatedAtEpochMs, nowEpochMs))
            }
            ConflictResolution.KEEP_REMOTE -> {
                nextEntries.remove(conflict.localEntry.id)
                nextAttrs.remove(conflict.localEntry.id)
                nextTombstones[conflict.localEntry.id] = nowEpochMs
                nextEntries[conflict.remoteEntry.id] = conflict.remoteEntry
                nextAttrs[conflict.remoteEntry.id] = conflict.remoteAttribution.copy(
                    updatedAtEpochMs = maxOf(conflict.remoteAttribution.updatedAtEpochMs, nowEpochMs),
                )
            }
            ConflictResolution.KEEP_BOTH -> {
                nextEntries[conflict.remoteEntry.id] = conflict.remoteEntry
                nextAttrs[conflict.remoteEntry.id] = conflict.remoteAttribution.copy(
                    updatedAtEpochMs = maxOf(conflict.remoteAttribution.updatedAtEpochMs, nowEpochMs),
                )
            }
        }
        return Triple(nextEntries.values.sortedByDescending { it.date }, nextAttrs, nextTombstones)
    }

    private fun isSameDayDuplicateCandidate(
        local: BudgetEntry,
        localAttr: EntryAttribution?,
        remote: BudgetEntry,
        remoteAttr: EntryAttribution,
    ): Boolean {
        if (local.date != remote.date || local.type != remote.type) return false
        val sameOrigin = localAttr?.originDeviceId?.isNotBlank() == true &&
            localAttr.originDeviceId == remoteAttr.originDeviceId
        if (sameOrigin) return false
        val diff = abs(local.amountCents - remote.amountCents)
        val maxVal = maxOf(local.amountCents, remote.amountCents, 1L)
        val amountMatches = diff == 0L || (diff * FullBps) / maxVal <= ToleranceBps
        if (!amountMatches) return false
        if (local.category == remote.category) return true
        val a = normalizeText(local.description)
        val b = normalizeText(remote.description)
        return a.isNotEmpty() && b.isNotEmpty() && (a == b || a in b || b in a)
    }

    private fun normalizeText(raw: String): String =
        raw.lowercase().filter { it.isLetterOrDigit() }

    private fun <T> mergeByTimestamp(
        local: List<T>,
        remote: List<T>,
        idOf: (T) -> String,
        updatedOf: (T) -> Long,
        tombstones: Map<String, Long>,
    ): List<T> {
        val byId = LinkedHashMap<String, T>()
        for (item in local) {
            val id = idOf(item)
            if ((tombstones[id] ?: 0L) <= updatedOf(item)) byId[id] = item
        }
        for (item in remote) {
            val id = idOf(item)
            if ((tombstones[id] ?: 0L) > updatedOf(item)) continue
            val existing = byId[id]
            if (existing == null || updatedOf(item) > updatedOf(existing)) {
                byId[id] = item
            }
        }
        return byId.values.toList()
    }
}
