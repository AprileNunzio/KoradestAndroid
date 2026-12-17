package com.nunziotech.koradest.core.domain.repository

import com.nunziotech.koradest.core.domain.calc.SyncMergeResult
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.TrustedPeer
import kotlinx.coroutines.flow.Flow

data class DiscoveredLanPeer(
    val peerId: String,
    val name: String,
    val host: String,
    val port: Int,
    val isTrusted: Boolean,
)

data class HouseholdSyncState(
    val hostingPairing: Boolean = false,
    val pairingPayload: String = "",
    val pairingShortCode: String = "",
    val discoveredPeers: List<DiscoveredLanPeer> = emptyList(),
    val syncing: Boolean = false,
    val scanning: Boolean = false,
    val lastSyncEpochMs: Long = 0L,
    val lastAddedCount: Int = 0,
    val lastConflictCount: Int = 0,
)

interface HouseholdSyncRepository {
    fun observeState(): Flow<HouseholdSyncState>
    suspend fun startPairingHost(localMemberName: String): Outcome<String>
    suspend fun stopPairingHost()
    suspend fun pairWithPayload(payload: String, localMemberName: String): Outcome<TrustedPeer>
    suspend fun syncWithPeer(peerId: String): Outcome<SyncMergeResult>
    fun startBackgroundDiscovery()
    fun stopBackgroundDiscovery()
}
