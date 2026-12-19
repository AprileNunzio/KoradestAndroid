@file:UseSerializers(LocalDateSerializer::class)

package com.nunziotech.koradest.core.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers

enum class HouseholdMode {
    SINGLE,
    SHARED_POOL,
    SPLIT_EXPENSES,
}

enum class SplitRule {
    EQUAL_50_50,
    PROPORTIONAL_INCOME,
    CUSTOM_PERCENT,
    PERSONAL_100,
}

@Serializable
data class HouseholdMember(
    val id: String,
    val name: String,
    val accentIndex: Int = 0,
    val monthlyIncomeCents: Long = 0L,
    val isLocalOwner: Boolean = false,
) {
    companion object {
        fun validate(member: HouseholdMember): AppError.Validation? = when {
            member.name.isBlank() -> AppError.Validation("member_name")
            member.monthlyIncomeCents < 0L -> AppError.Validation("member_income")
            else -> null
        }
    }
}

@Serializable
data class EntryAttribution(
    val memberId: String = "",
    val paidByMemberId: String = "",
    val splitRule: SplitRule = SplitRule.EQUAL_50_50,
    val ownerShareBps: Int = 5_000,
    val updatedAtEpochMs: Long = 0L,
    val originDeviceId: String = "",
)

@Serializable
data class TrustedPeer(
    val peerId: String,
    val name: String,
    val sharedKeyBase64: String,
    val fingerprint: String,
    val lastSyncEpochMs: Long = 0L,
    val autoSyncEnabled: Boolean = true,
)

@Serializable
data class SyncConflict(
    val id: String,
    val localEntry: BudgetEntry,
    val remoteEntry: BudgetEntry,
    val localAttribution: EntryAttribution = EntryAttribution(),
    val remoteAttribution: EntryAttribution = EntryAttribution(),
    val remotePeerName: String = "",
    val detectedAtEpochMs: Long = 0L,
)

@Serializable
data class SettlementRecord(
    val id: String,
    val date: java.time.LocalDate,
    val fromMemberId: String,
    val toMemberId: String,
    val amountCents: Long,
    val updatedAtEpochMs: Long = 0L,
)

@Serializable
enum class SyncShare { ACCOUNTS, CARDS, LOANS, PLANNED_ITEMS, LEASES }

@Serializable
data class HouseholdConfig(
    val mode: HouseholdMode = HouseholdMode.SINGLE,
    val members: List<HouseholdMember> = emptyList(),
    val localDeviceId: String = "",
    val trustedPeers: List<TrustedPeer> = emptyList(),
    val entryAttributions: Map<String, EntryAttribution> = emptyMap(),
    val pendingConflicts: List<SyncConflict> = emptyList(),
    val tombstones: Map<String, Long> = emptyMap(),
    val settlements: List<SettlementRecord> = emptyList(),
    val sharedKinds: Set<SyncShare> = emptySet(),
) {
    fun memberName(memberId: String): String =
        members.firstOrNull { it.id == memberId }?.name.orEmpty()

    val localOwner: HouseholdMember?
        get() = members.firstOrNull { it.isLocalOwner } ?: members.firstOrNull()
}
