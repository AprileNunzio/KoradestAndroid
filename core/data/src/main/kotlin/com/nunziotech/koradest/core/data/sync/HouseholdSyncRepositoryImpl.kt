package com.nunziotech.koradest.core.data.sync

import android.content.Context
import com.nunziotech.koradest.core.domain.ApplicationScope
import com.nunziotech.koradest.core.domain.IoDispatcher
import com.nunziotech.koradest.core.domain.calc.HouseholdSyncMergeEngine
import com.nunziotech.koradest.core.domain.calc.PlanSyncMerge
import com.nunziotech.koradest.core.domain.calc.SharedStructures
import com.nunziotech.koradest.core.domain.calc.SyncMergeResult
import com.nunziotech.koradest.core.domain.repository.BudgetRepository
import com.nunziotech.koradest.core.domain.repository.DiscoveredLanPeer
import com.nunziotech.koradest.core.domain.repository.FamilyPlanRepository
import com.nunziotech.koradest.core.domain.repository.HouseholdSyncRepository
import com.nunziotech.koradest.core.domain.repository.HouseholdSyncState
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.HouseholdMember
import com.nunziotech.koradest.core.model.HouseholdMode
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.TrustedPeer
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.net.ServerSocket
import java.security.GeneralSecurityException
import java.time.Clock
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicReference
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@Singleton
internal class HouseholdSyncRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val budgetRepository: BudgetRepository,
    private val planRepository: FamilyPlanRepository,
    private val clock: Clock,
    @ApplicationScope private val applicationScope: CoroutineScope,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : HouseholdSyncRepository {

    private val mutableState = MutableStateFlow(HouseholdSyncState())
    private val syncMutex = Mutex()
    private val connectionPermits = java.util.concurrent.Semaphore(MaxConcurrentConnections)
    private val serverSocketRef = AtomicReference<ServerSocket?>(null)
    private val serverJobRef = AtomicReference<Job?>(null)
    private val scannerRef = AtomicReference<NsdPeerScanner?>(null)
    private val pendingPairingKey = AtomicReference<String?>(null)
    private val lastAutoSyncByPeer = ConcurrentHashMap<String, Long>()
    private val resolvedPeersById = ConcurrentHashMap<String, ResolvedNsdPeer>()

    override fun observeState(): Flow<HouseholdSyncState> = mutableState.asStateFlow()

    override suspend fun startPairingHost(localMemberName: String): Outcome<String> = withContext(ioDispatcher) {
        val localIp = QrPairingCodec.localLanIpv4()
            ?: return@withContext Outcome.Failure(AppError.Network)
        val localId = ensureLocalDeviceId(localMemberName)
        val server = ensureServerRunning(localId)
        val key = SyncCrypto.generateKeyBase64()
        val fp = SyncCrypto.fingerprint(key)
        pendingPairingKey.set(key)
        val token = QrPairingToken(
            peerId = localId,
            name = localMemberName.ifBlank { DefaultMemberName },
            host = localIp,
            port = server.localPort,
            sharedKeyBase64 = key,
            fingerprint = fp,
            expiresAtEpochSec = clock.instant().epochSecond + PairingTtlSeconds,
        )
        val payload = QrPairingCodec.encode(token)
        mutableState.update {
            it.copy(
                hostingPairing = true,
                pairingPayload = payload,
                pairingShortCode = fp,
            )
        }
        Outcome.Success(payload)
    }

    override suspend fun stopPairingHost() {
        pendingPairingKey.set(null)
        mutableState.update { it.copy(hostingPairing = false, pairingPayload = "", pairingShortCode = "") }
    }

    override suspend fun pairWithPayload(
        payload: String,
        localMemberName: String,
    ): Outcome<TrustedPeer> = withContext(ioDispatcher) {
        val token = QrPairingCodec.decode(payload, clock.instant().epochSecond)
            ?: return@withContext Outcome.Failure(AppError.Validation("qr_payload"))
        val localId = ensureLocalDeviceId(localMemberName)
        val outgoing = buildOutgoingPacket(localId, localMemberName, isPairingHello = true)
        val reply = try {
            LanSyncTransport.exchangeAsClient(
                host = token.host,
                port = token.port,
                keyBase64 = token.sharedKeyBase64,
                aad = PairingAad,
                outgoing = outgoing,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: GeneralSecurityException) {
            return@withContext Outcome.Failure(AppError.Security)
        } catch (_: IOException) {
            return@withContext Outcome.Failure(AppError.Network)
        }
        val peer = TrustedPeer(
            peerId = token.peerId,
            name = token.name,
            sharedKeyBase64 = token.sharedKeyBase64,
            fingerprint = token.fingerprint,
            lastSyncEpochMs = clock.millis(),
            autoSyncEnabled = true,
        )
        persistTrustedPeerAndMerge(peer, reply)
        Outcome.Success(peer)
    }

    override suspend fun syncWithPeer(peerId: String): Outcome<SyncMergeResult> = withContext(ioDispatcher) {
        syncMutex.withLock {
            val plan = planRepository.observe().first()
            val peer = plan.household.trustedPeers.firstOrNull { it.peerId == peerId }
                ?: return@withLock Outcome.Failure(AppError.Validation("peer"))
            val resolved = resolvedPeersById[peerId]
                ?: return@withLock Outcome.Failure(AppError.Unavailable)
            val localId = ensureLocalDeviceId(plan.household.localOwner?.name.orEmpty())
            val localName = plan.household.localOwner?.name ?: DefaultMemberName
            mutableState.update { it.copy(syncing = true) }
            try {
                val outgoing = buildOutgoingPacket(localId, localName, isPairingHello = false)
                val reply = LanSyncTransport.exchangeAsClient(
                    host = resolved.host,
                    port = resolved.port,
                    keyBase64 = peer.sharedKeyBase64,
                    aad = peer.fingerprint,
                    outgoing = outgoing,
                )
                val merged = applyRemotePacket(peer, reply)
                mutableState.update {
                    it.copy(
                        syncing = false,
                        lastSyncEpochMs = clock.millis(),
                        lastAddedCount = merged.addedCount,
                        lastConflictCount = merged.newConflicts.size,
                    )
                }
                Outcome.Success(merged)
            } catch (e: CancellationException) {
                throw e
            } catch (_: GeneralSecurityException) {
                mutableState.update { it.copy(syncing = false) }
                Outcome.Failure(AppError.Security)
            } catch (_: IOException) {
                mutableState.update { it.copy(syncing = false) }
                Outcome.Failure(AppError.Network)
            }
        }
    }

    override fun startBackgroundDiscovery() {
        applicationScope.launch(ioDispatcher) {
            try {
                val plan = planRepository.observe().first()
                val localId = ensureLocalDeviceId(plan.household.localOwner?.name.orEmpty())
                val server = ensureServerRunning(localId)
                val existingScanner = scannerRef.get()
                if (existingScanner != null) return@launch
                val scanner = NsdPeerScanner(context, localId) { resolved ->
                    handleDiscoveredPeers(resolved)
                }
                if (scannerRef.compareAndSet(null, scanner)) {
                    scanner.startAdvertising(server.localPort)
                    scanner.startDiscovery()
                    mutableState.update { it.copy(scanning = true) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                mutableState.update { it.copy(scanning = false) }
            }
        }
    }

    override fun stopBackgroundDiscovery() {
        scannerRef.getAndSet(null)?.stopAll()
        serverJobRef.getAndSet(null)?.cancel()
        runCatching { serverSocketRef.getAndSet(null)?.close() }
        mutableState.update { it.copy(scanning = false, discoveredPeers = emptyList()) }
    }

    private fun handleDiscoveredPeers(resolved: List<ResolvedNsdPeer>) {
        resolvedPeersById.clear()
        resolved.forEach { resolvedPeersById[it.peerId] = it }
        applicationScope.launch(ioDispatcher) {
            try {
                val trustedById = planRepository.observe().first().household.trustedPeers.associateBy { it.peerId }
                val uiPeers = resolved.map { item ->
                    val trusted = trustedById[item.peerId]
                    DiscoveredLanPeer(
                        peerId = item.peerId,
                        name = trusted?.name ?: item.peerId,
                        host = item.host,
                        port = item.port,
                        isTrusted = trusted != null,
                    )
                }
                mutableState.update { it.copy(discoveredPeers = uiPeers) }
                val now = clock.millis()
                for (item in resolved) {
                    val trusted = trustedById[item.peerId] ?: continue
                    if (!trusted.autoSyncEnabled) continue
                    val last = lastAutoSyncByPeer[item.peerId] ?: 0L
                    if (now - last >= AutoSyncCooldownMillis) {
                        lastAutoSyncByPeer[item.peerId] = now
                        syncWithPeer(item.peerId)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
    }

    private fun ensureServerRunning(localId: String): ServerSocket {
        serverSocketRef.get()?.takeIf { !it.isClosed }?.let { return it }
        val server = LanSyncTransport.openServer()
        if (!serverSocketRef.compareAndSet(null, server)) {
            runCatching { server.close() }
            return serverSocketRef.get()?.takeIf { !it.isClosed } ?: LanSyncTransport.openServer().also {
                serverSocketRef.set(it)
            }
        }
        val job = applicationScope.launch(ioDispatcher) {
            while (!server.isClosed) {
                val client = try {
                    server.accept()
                } catch (_: IOException) {
                    if (server.isClosed) break else continue
                }
                if (!connectionPermits.tryAcquire()) {
                    runCatching { client.close() }
                    continue
                }
                launch {
                    try {
                        withTimeoutOrNull(ConnectionDeadlineMillis) {
                            runCatching {
                                LanSyncTransport.handleServerClient(
                                    socket = client,
                                    keyResolver = { senderId -> resolveIncomingKey(senderId) },
                                    onPacket = { incoming -> handleIncomingPacket(localId, incoming) },
                                )
                            }
                        }
                    } finally {
                        runCatching { client.close() }
                        connectionPermits.release()
                    }
                }
            }
        }
        serverJobRef.getAndSet(job)?.cancel()
        return server
    }

    private fun resolveIncomingKey(senderId: String): Pair<String, String>? {
        val plan = runBlocking { planRepository.observe().first() }
        plan.household.trustedPeers.firstOrNull { it.peerId == senderId }?.let { peer ->
            return peer.sharedKeyBase64 to peer.fingerprint
        }
        val pairingKey = pendingPairingKey.get() ?: return null
        return pairingKey to PairingAad
    }

    private fun handleIncomingPacket(localId: String, incoming: SyncWirePacket): SyncWirePacket = runBlocking {
        val plan = planRepository.observe().first()
        val localName = plan.household.localOwner?.name ?: DefaultMemberName
        val reply = buildOutgoingPacket(localId, localName, isPairingHello = incoming.isPairingHello)
        if (incoming.isPairingHello) {
            val key = pendingPairingKey.getAndSet(null)
            if (key != null) {
                val peer = TrustedPeer(
                    peerId = incoming.senderPeerId,
                    name = incoming.senderName,
                    sharedKeyBase64 = key,
                    fingerprint = SyncCrypto.fingerprint(key),
                    lastSyncEpochMs = clock.millis(),
                    autoSyncEnabled = true,
                )
                persistTrustedPeerAndMerge(peer, incoming)
                mutableState.update { it.copy(hostingPairing = false, pairingPayload = "", pairingShortCode = "") }
            }
        } else {
            val peer = plan.household.trustedPeers.firstOrNull { it.peerId == incoming.senderPeerId }
            if (peer != null) {
                applyRemotePacket(peer, incoming)
            }
        }
        reply
    }

    private suspend fun persistTrustedPeerAndMerge(peer: TrustedPeer, packet: SyncWirePacket) {
        planRepository.update { current ->
            val h = current.household
            val nextMode = if (h.mode == HouseholdMode.SINGLE) HouseholdMode.SHARED_POOL else h.mode
            val nextPeers = h.trustedPeers.filterNot { it.peerId == peer.peerId } + peer
            val hasPartnerMember = h.members.any { it.id == peer.peerId }
            val nextMembers = if (hasPartnerMember) {
                h.members
            } else {
                h.members + HouseholdMember(id = peer.peerId, name = peer.name, accentIndex = 1, isLocalOwner = false)
            }
            current.copy(
                household = h.copy(
                    mode = nextMode,
                    members = nextMembers,
                    trustedPeers = nextPeers,
                ),
            )
        }
        applyRemotePacket(peer, packet)
    }

    private suspend fun applyRemotePacket(peer: TrustedPeer, packet: SyncWirePacket): SyncMergeResult {
        val localEntries = budgetRepository.observeEntries().first()
        val plan = planRepository.observe().first()
        val merged = HouseholdSyncMergeEngine.merge(
            localEntries = localEntries,
            localAttributions = plan.household.entryAttributions,
            localTombstones = plan.household.tombstones,
            localGoals = plan.savingsGoals,
            localAssets = plan.assets,
            remoteEntries = packet.entries,
            remoteAttributions = packet.attributions,
            remoteTombstones = packet.tombstones,
            remoteGoals = packet.goals,
            remoteAssets = packet.assets,
            remotePeerName = peer.name,
            nowEpochMs = clock.millis(),
            localSettlements = plan.household.settlements,
            remoteSettlements = packet.settlements,
        )
        val localById = localEntries.associateBy { it.id }
        for (entry in merged.entries) {
            if (localById[entry.id] != entry) {
                budgetRepository.saveEntry(entry)
            }
        }
        val mergedIds = merged.entries.map { it.id }.toSet()
        for (old in localEntries) {
            if (old.id !in mergedIds) {
                budgetRepository.deleteEntry(old.id)
            }
        }
        planRepository.update { current ->
            val combinedTombstones = HashMap(current.household.tombstones).apply {
                for ((id, ts) in merged.tombstones) {
                    if (ts > (this[id] ?: 0L)) this[id] = ts
                }
            }
            val combinedAttrs = HashMap(merged.attributions).apply {
                for ((id, attr) in current.household.entryAttributions) {
                    val existing = this[id]
                    if (existing == null || attr.updatedAtEpochMs > existing.updatedAtEpochMs) {
                        if ((combinedTombstones[id] ?: 0L) <= attr.updatedAtEpochMs) {
                            this[id] = attr
                        }
                    }
                }
            }
            val activeExistingConflicts = current.household.pendingConflicts.filterNot { conflict ->
                val localDeleted = (combinedTombstones[conflict.localEntry.id] ?: 0L) > conflict.localAttribution.updatedAtEpochMs
                val remoteDeleted = (combinedTombstones[conflict.remoteEntry.id] ?: 0L) > conflict.remoteAttribution.updatedAtEpochMs
                localDeleted || remoteDeleted
            }
            val existingConflictIds = activeExistingConflicts.map { it.id }.toSet()
            val addedConflicts = merged.newConflicts.filterNot { it.id in existingConflictIds }
            val updatedPeers = current.household.trustedPeers.map { p ->
                if (p.peerId == peer.peerId) p.copy(lastSyncEpochMs = clock.millis()) else p
            }
            val kinds = current.household.sharedKinds
            val incoming = SharedStructures(packet.accounts, packet.cards, packet.loans, packet.items, packet.leases)
            val result = PlanSyncMerge.structures(current, incoming, kinds)
            val structured = result.plan
            structured.copy(
                sources = PlanSyncMerge.sources(
                    structured.sources,
                    packet.sources,
                    mergedIds,
                    PlanSyncMerge.sourceIds(structured),
                    result.idMap,
                ),
                savingsGoals = merged.goals,
                assets = merged.assets,
                household = current.household.copy(
                    trustedPeers = updatedPeers,
                    entryAttributions = combinedAttrs,
                    tombstones = combinedTombstones,
                    pendingConflicts = activeExistingConflicts + addedConflicts,
                    settlements = merged.settlements,
                ),
            )
        }
        return merged
    }

    private suspend fun buildOutgoingPacket(
        localId: String,
        localName: String,
        isPairingHello: Boolean,
    ): SyncWirePacket {
        val entries = budgetRepository.observeEntries().first()
        val plan = planRepository.observe().first()
        val shared = SharedStructures.of(plan, plan.household.sharedKinds)
        return SyncWirePacket(
            senderPeerId = localId,
            senderName = localName.ifBlank { DefaultMemberName },
            timestampEpochMs = clock.millis(),
            isPairingHello = isPairingHello,
            entries = entries,
            attributions = plan.household.entryAttributions,
            tombstones = plan.household.tombstones,
            goals = plan.savingsGoals,
            assets = plan.assets,
            settlements = plan.household.settlements,
            accounts = shared.accounts,
            cards = shared.cards,
            loans = shared.loans,
            items = shared.items,
            leases = shared.leases,
            sources = plan.sources,
        )
    }

    private suspend fun ensureLocalDeviceId(localMemberName: String): String {
        val plan = planRepository.observe().first()
        val existing = plan.household.localDeviceId
        if (existing.isNotBlank()) return existing
        val generated = UUID.randomUUID().toString().replace("-", "").take(12)
        planRepository.update { current ->
            val h = current.household
            val ownerMember = if (h.members.isEmpty()) {
                listOf(
                    HouseholdMember(
                        id = generated,
                        name = localMemberName.ifBlank { DefaultMemberName },
                        accentIndex = 0,
                        isLocalOwner = true,
                    ),
                )
            } else {
                h.members
            }
            current.copy(household = h.copy(localDeviceId = generated, members = ownerMember))
        }
        return generated
    }

    private companion object {
        const val DefaultMemberName = "Membro 1"
        const val PairingTtlSeconds = 120L
        const val PairingAad = "koradest-pairing-v1"
        const val MaxConcurrentConnections = 4
        const val ConnectionDeadlineMillis = 30_000L
        const val AutoSyncCooldownMillis = 60_000L
    }
}
