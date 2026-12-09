package com.nunziotech.koradest.feature.bilancio.household

import com.nunziotech.koradest.core.domain.usecase.ContributeSavingsGoalUseCase
import com.nunziotech.koradest.core.domain.usecase.ControlHouseholdDiscoveryUseCase
import com.nunziotech.koradest.core.domain.usecase.DeleteFamilyAssetUseCase
import com.nunziotech.koradest.core.domain.usecase.DeleteSavingsGoalUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveHouseholdSyncUseCase
import com.nunziotech.koradest.core.domain.usecase.PairHouseholdDeviceUseCase
import com.nunziotech.koradest.core.domain.usecase.ResolveSyncConflictUseCase
import com.nunziotech.koradest.core.domain.usecase.SaveBudgetEntryUseCase
import com.nunziotech.koradest.core.domain.usecase.SaveFamilyAssetUseCase
import com.nunziotech.koradest.core.domain.usecase.SaveSavingsGoalUseCase
import com.nunziotech.koradest.core.domain.usecase.SetEntryAttributionUseCase
import com.nunziotech.koradest.core.domain.usecase.SetNoipaCreditIgnoredUseCase
import com.nunziotech.koradest.core.domain.usecase.StartHouseholdPairingUseCase
import com.nunziotech.koradest.core.domain.usecase.StopHouseholdPairingUseCase
import com.nunziotech.koradest.core.domain.usecase.SyncHouseholdPeerUseCase
import com.nunziotech.koradest.core.domain.usecase.UpdateHouseholdConfigUseCase
import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.BudgetEntry
import com.nunziotech.koradest.core.model.EntryAttribution
import com.nunziotech.koradest.core.model.GoalContribution
import com.nunziotech.koradest.core.model.HouseholdMember
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.SplitRule
import com.nunziotech.koradest.feature.bilancio.BudgetEvent
import com.nunziotech.koradest.feature.bilancio.BudgetNotice
import com.nunziotech.koradest.feature.bilancio.BudgetUiState
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

class BudgetHouseholdCoordinator @Inject constructor(
    val observeSync: ObserveHouseholdSyncUseCase,
    val setEntryAttribution: SetEntryAttributionUseCase,
    val setNoipaCreditIgnored: SetNoipaCreditIgnoredUseCase,
    private val updateHousehold: UpdateHouseholdConfigUseCase,
    private val saveGoal: SaveSavingsGoalUseCase,
    private val contributeGoal: ContributeSavingsGoalUseCase,
    private val deleteGoal: DeleteSavingsGoalUseCase,
    private val saveAsset: SaveFamilyAssetUseCase,
    private val deleteAsset: DeleteFamilyAssetUseCase,
    private val saveEntry: SaveBudgetEntryUseCase,
    private val startPairing: StartHouseholdPairingUseCase,
    private val stopPairing: StopHouseholdPairingUseCase,
    private val pairDevice: PairHouseholdDeviceUseCase,
    private val syncPeer: SyncHouseholdPeerUseCase,
    private val controlDiscovery: ControlHouseholdDiscoveryUseCase,
    private val resolveConflict: ResolveSyncConflictUseCase,
) {
    fun startDiscoveryIfNeeded(state: BudgetUiState) {
        if (state.plan.household.trustedPeers.isNotEmpty()) {
            controlDiscovery.start()
        }
    }

    fun stopDiscovery() {
        controlDiscovery.stop()
    }

    fun handle(
        event: BudgetEvent,
        current: BudgetUiState,
        today: LocalDate,
        runAction: (BudgetNotice?, suspend () -> Outcome<Unit>) -> Unit,
    ): Boolean {
        when (event) {
            is BudgetEvent.DismissNoipa -> runAction(null) {
                setNoipaCreditIgnored(event.sourceId, ignored = true)
            }
            is BudgetEvent.RestoreIgnoredNoipa -> runAction(BudgetNotice.SAVED) {
                setNoipaCreditIgnored(event.sourceId, ignored = false)
            }
            is BudgetEvent.HouseholdModeChanged -> runAction(BudgetNotice.SAVED) {
                updateHousehold { it.copy(mode = event.mode) }
            }
            is BudgetEvent.SaveHouseholdMember -> runAction(BudgetNotice.SAVED) {
                val err = HouseholdMember.validate(event.member)
                if (err != null) Outcome.Failure(err)
                else updateHousehold { cfg ->
                    val others = cfg.members.filterNot { it.id == event.member.id }
                    cfg.copy(members = others + event.member)
                }
            }
            is BudgetEvent.DeleteHouseholdMember -> runAction(BudgetNotice.DELETED) {
                updateHousehold { cfg ->
                    val remaining = cfg.members.filterNot { it.id == event.memberId }
                    val fallbackOwnerId = (remaining.firstOrNull { it.isLocalOwner } ?: remaining.firstOrNull())?.id.orEmpty()
                    val cleanedAttributions = cfg.entryAttributions.mapValues { (_, attr) ->
                        val nextMember = if (attr.memberId == event.memberId) fallbackOwnerId else attr.memberId
                        val nextPayer = if (attr.paidByMemberId == event.memberId) fallbackOwnerId else attr.paidByMemberId
                        if (nextMember == attr.memberId && nextPayer == attr.paidByMemberId) {
                            attr
                        } else {
                            attr.copy(memberId = nextMember, paidByMemberId = nextPayer)
                        }
                    }
                    cfg.copy(members = remaining, entryAttributions = cleanedAttributions)
                }
            }
            is BudgetEvent.SaveSavingsGoal -> runAction(BudgetNotice.SAVED) { saveGoal(event.goal) }
            is BudgetEvent.ContributeSavingsGoal -> runAction(BudgetNotice.SAVED) {
                contributeGoal(
                    goalId = event.goalId,
                    contribution = GoalContribution(
                        id = UUID.randomUUID().toString(),
                        memberId = event.memberId,
                        amountCents = event.amountCents,
                        date = today,
                        note = event.note,
                    ),
                )
            }
            is BudgetEvent.DeleteSavingsGoal -> runAction(BudgetNotice.DELETED) { deleteGoal(event.goalId) }
            is BudgetEvent.SaveFamilyAsset -> runAction(BudgetNotice.SAVED) { saveAsset(event.asset) }
            is BudgetEvent.DeleteFamilyAsset -> runAction(BudgetNotice.DELETED) { deleteAsset(event.assetId) }
            is BudgetEvent.MarkSettlementPaid -> runAction(BudgetNotice.SETTLED) {
                recordSettlement(current, event, today)
            }
            BudgetEvent.StartPairingHost -> runAction(null) {
                val ownerName = current.plan.household.localOwner?.name.orEmpty().ifBlank { "Koradest" }
                when (val result = startPairing(ownerName)) {
                    is Outcome.Success -> Outcome.Success(Unit)
                    is Outcome.Failure -> result
                }
            }
            BudgetEvent.StopPairingHost -> runAction(null) {
                stopPairing()
                Outcome.Success(Unit)
            }
            is BudgetEvent.PairWithPayload -> runAction(BudgetNotice.PAIRED) {
                val ownerName = current.plan.household.localOwner?.name.orEmpty().ifBlank { "Koradest" }
                when (val result = pairDevice(event.payload, ownerName)) {
                    is Outcome.Success -> Outcome.Success(Unit)
                    is Outcome.Failure -> result
                }
            }
            is BudgetEvent.SyncWithPeer -> runAction(BudgetNotice.SYNCED) {
                when (val result = syncPeer(event.peerId)) {
                    is Outcome.Success -> Outcome.Success(Unit)
                    is Outcome.Failure -> result
                }
            }
            is BudgetEvent.TogglePeerAutoSync -> runAction(BudgetNotice.SAVED) {
                updateHousehold { cfg ->
                    cfg.copy(
                        trustedPeers = cfg.trustedPeers.map {
                            if (it.peerId == event.peerId) it.copy(autoSyncEnabled = event.enabled) else it
                        },
                    )
                }
            }
            is BudgetEvent.RemoveTrustedPeer -> runAction(BudgetNotice.DELETED) {
                updateHousehold { cfg ->
                    cfg.copy(trustedPeers = cfg.trustedPeers.filterNot { it.peerId == event.peerId })
                }
            }
            is BudgetEvent.ToggleLanDiscovery -> {
                if (event.enabled) controlDiscovery.start() else controlDiscovery.stop()
            }
            is BudgetEvent.ResolveSyncConflict -> runAction(BudgetNotice.CONFLICT_RESOLVED) {
                resolveConflict(event.conflictId, event.resolution)
            }
            else -> return false
        }
        return true
    }

    private suspend fun recordSettlement(
        current: BudgetUiState,
        event: BudgetEvent.MarkSettlementPaid,
        today: LocalDate,
    ): Outcome<Unit> {
        val fromName = current.plan.household.memberName(event.fromMemberId)
        val toName = current.plan.household.memberName(event.toMemberId)
        val entry = BudgetEntry(
            id = "settle:${UUID.randomUUID()}",
            date = today,
            description = "$fromName -> $toName",
            amountCents = event.amountCents,
            category = BudgetCategory.OTHER_EXPENSE,
            recurring = false,
            notes = "settlement",
            sourcePayslipId = null,
        )
        val saved = saveEntry(entry)
        if (saved is Outcome.Failure) return saved
        return setEntryAttribution.set(
            entry.id,
            EntryAttribution(
                memberId = event.fromMemberId,
                paidByMemberId = event.fromMemberId,
                splitRule = SplitRule.CUSTOM_PERCENT,
                ownerShareBps = 0,
            ),
        )
    }
}
