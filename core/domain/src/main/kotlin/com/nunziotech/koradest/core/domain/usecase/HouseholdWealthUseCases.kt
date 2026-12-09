package com.nunziotech.koradest.core.domain.usecase

import com.nunziotech.koradest.core.domain.calc.ConflictResolution
import com.nunziotech.koradest.core.domain.calc.HouseholdSyncMergeEngine
import com.nunziotech.koradest.core.domain.calc.SyncMergeResult
import com.nunziotech.koradest.core.domain.repository.BudgetRepository
import com.nunziotech.koradest.core.domain.repository.FamilyPlanRepository
import com.nunziotech.koradest.core.domain.repository.HouseholdSyncRepository
import com.nunziotech.koradest.core.domain.repository.HouseholdSyncState
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.EntryAttribution
import com.nunziotech.koradest.core.model.FamilyAsset
import com.nunziotech.koradest.core.model.GoalContribution
import com.nunziotech.koradest.core.model.HouseholdConfig
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.SavingsGoal
import com.nunziotech.koradest.core.model.TrustedPeer
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class UpdateHouseholdConfigUseCase @Inject constructor(
    private val plans: FamilyPlanRepository,
) {
    suspend operator fun invoke(transform: (HouseholdConfig) -> HouseholdConfig): Outcome<Unit> =
        plans.update { plan -> plan.copy(household = transform(plan.household)) }
}

class SetEntryAttributionUseCase @Inject constructor(
    private val plans: FamilyPlanRepository,
    private val clock: Clock,
) {
    suspend fun set(entryId: String, attribution: EntryAttribution): Outcome<Unit> =
        plans.update { plan ->
            val now = clock.millis()
            val stamped = attribution.copy(
                updatedAtEpochMs = now,
                originDeviceId = attribution.originDeviceId.ifBlank { plan.household.localDeviceId },
            )
            plan.copy(
                household = plan.household.copy(
                    entryAttributions = plan.household.entryAttributions + (entryId to stamped),
                    tombstones = plan.household.tombstones - entryId,
                ),
            )
        }

    suspend fun markDeleted(entryId: String): Outcome<Unit> =
        plans.update { plan ->
            plan.copy(
                household = plan.household.copy(
                    entryAttributions = plan.household.entryAttributions - entryId,
                    tombstones = plan.household.tombstones + (entryId to clock.millis()),
                ),
            )
        }
}

class SaveSavingsGoalUseCase @Inject constructor(
    private val plans: FamilyPlanRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(goal: SavingsGoal): Outcome<Unit> {
        val error = SavingsGoal.validate(goal)
        if (error != null) return Outcome.Failure(error)
        val stamped = goal.copy(updatedAtEpochMs = clock.millis())
        return plans.update { plan ->
            plan.copy(
                savingsGoals = plan.savingsGoals.filterNot { it.id == stamped.id } + stamped,
                household = plan.household.copy(tombstones = plan.household.tombstones - stamped.id),
            )
        }
    }
}

class ContributeSavingsGoalUseCase @Inject constructor(
    private val plans: FamilyPlanRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(goalId: String, contribution: GoalContribution): Outcome<Unit> {
        if (contribution.amountCents <= 0L) return Outcome.Failure(AppError.Validation("contribution_amount"))
        return plans.update { plan ->
            val now = clock.millis()
            val updated = plan.savingsGoals.map { goal ->
                if (goal.id != goalId) {
                    goal
                } else {
                    goal.copy(
                        savedCents = goal.savedCents + contribution.amountCents,
                        contributions = goal.contributions + contribution,
                        updatedAtEpochMs = now,
                    )
                }
            }
            plan.copy(savingsGoals = updated)
        }
    }
}

class DeleteSavingsGoalUseCase @Inject constructor(
    private val plans: FamilyPlanRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(goalId: String): Outcome<Unit> =
        plans.update { plan ->
            plan.copy(
                savingsGoals = plan.savingsGoals.filterNot { it.id == goalId },
                household = plan.household.copy(tombstones = plan.household.tombstones + (goalId to clock.millis())),
            )
        }
}

class SaveFamilyAssetUseCase @Inject constructor(
    private val plans: FamilyPlanRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(asset: FamilyAsset): Outcome<Unit> {
        val error = FamilyAsset.validate(asset)
        if (error != null) return Outcome.Failure(error)
        val stamped = asset.copy(updatedAtEpochMs = clock.millis())
        return plans.update { plan ->
            plan.copy(
                assets = plan.assets.filterNot { it.id == stamped.id } + stamped,
                household = plan.household.copy(tombstones = plan.household.tombstones - stamped.id),
            )
        }
    }
}

class DeleteFamilyAssetUseCase @Inject constructor(
    private val plans: FamilyPlanRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(assetId: String): Outcome<Unit> =
        plans.update { plan ->
            plan.copy(
                assets = plan.assets.filterNot { it.id == assetId },
                household = plan.household.copy(tombstones = plan.household.tombstones + (assetId to clock.millis())),
            )
        }
}

class ResolveSyncConflictUseCase @Inject constructor(
    private val budget: BudgetRepository,
    private val plans: FamilyPlanRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(conflictId: String, resolution: ConflictResolution): Outcome<Unit> {
        val plan = plans.observe().first()
        val conflict = plan.household.pendingConflicts.firstOrNull { it.id == conflictId }
            ?: return Outcome.Failure(AppError.Validation("conflict_missing"))
        val currentEntries = budget.observeEntries().first()
        val now = clock.millis()
        when (resolution) {
            ConflictResolution.KEEP_LOCAL -> Unit
            ConflictResolution.KEEP_REMOTE -> {
                val del = budget.deleteEntry(conflict.localEntry.id)
                if (del is Outcome.Failure) return del
                val save = budget.saveEntry(conflict.remoteEntry)
                if (save is Outcome.Failure) return save
            }
            ConflictResolution.KEEP_BOTH -> {
                val save = budget.saveEntry(conflict.remoteEntry)
                if (save is Outcome.Failure) return save
            }
        }
        return plans.update { latest ->
            val (_, nextAttrs, nextTombstones) = HouseholdSyncMergeEngine.resolveConflict(
                conflict = conflict,
                resolution = resolution,
                entries = currentEntries,
                attributions = latest.household.entryAttributions,
                tombstones = latest.household.tombstones,
                nowEpochMs = now,
            )
            latest.copy(
                household = latest.household.copy(
                    entryAttributions = nextAttrs,
                    tombstones = nextTombstones,
                    pendingConflicts = latest.household.pendingConflicts.filterNot { it.id == conflictId },
                ),
            )
        }
    }
}

class ObserveHouseholdSyncUseCase @Inject constructor(
    private val sync: HouseholdSyncRepository,
) {
    operator fun invoke(): Flow<HouseholdSyncState> = sync.observeState()
}

class StartHouseholdPairingUseCase @Inject constructor(
    private val sync: HouseholdSyncRepository,
) {
    suspend operator fun invoke(localMemberName: String): Outcome<String> =
        sync.startPairingHost(localMemberName)
}

class StopHouseholdPairingUseCase @Inject constructor(
    private val sync: HouseholdSyncRepository,
) {
    suspend operator fun invoke() = sync.stopPairingHost()
}

class PairHouseholdDeviceUseCase @Inject constructor(
    private val sync: HouseholdSyncRepository,
) {
    suspend operator fun invoke(payload: String, localMemberName: String): Outcome<TrustedPeer> =
        sync.pairWithPayload(payload, localMemberName)
}

class SyncHouseholdPeerUseCase @Inject constructor(
    private val sync: HouseholdSyncRepository,
) {
    suspend operator fun invoke(peerId: String): Outcome<SyncMergeResult> =
        sync.syncWithPeer(peerId)
}

class ControlHouseholdDiscoveryUseCase @Inject constructor(
    private val sync: HouseholdSyncRepository,
) {
    fun start() = sync.startBackgroundDiscovery()
    fun stop() = sync.stopBackgroundDiscovery()
}
