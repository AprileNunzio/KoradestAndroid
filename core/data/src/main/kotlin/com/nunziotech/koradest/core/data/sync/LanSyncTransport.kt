@file:UseSerializers(LocalDateSerializer::class)

package com.nunziotech.koradest.core.data.sync

import com.nunziotech.koradest.core.model.BudgetEntry
import com.nunziotech.koradest.core.model.EntryAttribution
import com.nunziotech.koradest.core.model.FamilyAsset
import com.nunziotech.koradest.core.model.Account
import com.nunziotech.koradest.core.model.Card
import com.nunziotech.koradest.core.model.Lease
import com.nunziotech.koradest.core.model.Loan
import com.nunziotech.koradest.core.model.PlannedItem
import com.nunziotech.koradest.core.model.LocalDateSerializer
import com.nunziotech.koradest.core.model.SavingsGoal
import com.nunziotech.koradest.core.model.SettlementRecord
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import kotlinx.serialization.json.Json

@Serializable
internal data class SyncWirePacket(
    val senderPeerId: String,
    val senderName: String,
    val timestampEpochMs: Long,
    val isPairingHello: Boolean = false,
    val entries: List<BudgetEntry> = emptyList(),
    val attributions: Map<String, EntryAttribution> = emptyMap(),
    val tombstones: Map<String, Long> = emptyMap(),
    val goals: List<SavingsGoal> = emptyList(),
    val assets: List<FamilyAsset> = emptyList(),
    val settlements: List<SettlementRecord> = emptyList(),
    val accounts: List<Account> = emptyList(),
    val cards: List<Card> = emptyList(),
    val loans: List<Loan> = emptyList(),
    val items: List<PlannedItem> = emptyList(),
    val leases: List<Lease> = emptyList(),
    val sources: Map<String, String> = emptyMap(),
)

internal object LanSyncTransport {

    private const val MaxFrameBytes = 8 * 1024 * 1024
    private const val SocketTimeoutMillis = 10_000
    private const val ConnectTimeoutMillis = 5_000
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun openServer(): ServerSocket = ServerSocket(0).apply {
        reuseAddress = true
    }

    fun exchangeAsClient(
        host: String,
        port: Int,
        keyBase64: String,
        aad: String,
        outgoing: SyncWirePacket,
    ): SyncWirePacket {
        Socket().use { socket ->
            socket.connect(InetSocketAddress(host, port), ConnectTimeoutMillis)
            socket.soTimeout = SocketTimeoutMillis
            val out = DataOutputStream(socket.getOutputStream())
            val input = DataInputStream(socket.getInputStream())
            writeEncrypted(out, outgoing, keyBase64, aad)
            return readEncrypted(input, keyBase64, aad)
        }
    }

    fun handleServerClient(
        socket: Socket,
        keyResolver: (String) -> Pair<String, String>?,
        onPacket: (SyncWirePacket) -> SyncWirePacket,
    ) {
        socket.use { client ->
            client.soTimeout = SocketTimeoutMillis
            val input = DataInputStream(client.getInputStream())
            val out = DataOutputStream(client.getOutputStream())
            val peerIdLen = input.readInt()
            if (peerIdLen !in 1..128) return
            val peerIdBytes = ByteArray(peerIdLen)
            input.readFully(peerIdBytes)
            val peerId = String(peerIdBytes, Charsets.UTF_8)
            val resolved = keyResolver(peerId) ?: return
            val (keyBase64, aad) = resolved
            val frameLen = input.readInt()
            if (frameLen !in 16..MaxFrameBytes) return
            val frame = ByteArray(frameLen)
            input.readFully(frame)
            val plaintext = SyncCrypto.decryptFrame(frame, keyBase64, aad)
            val incoming = json.decodeFromString(SyncWirePacket.serializer(), String(plaintext, Charsets.UTF_8))
            val reply = onPacket(incoming)
            val replyPlain = json.encodeToString(SyncWirePacket.serializer(), reply).toByteArray(Charsets.UTF_8)
            val replyFrame = SyncCrypto.encryptFrame(replyPlain, keyBase64, aad)
            out.writeInt(replyFrame.size)
            out.write(replyFrame)
            out.flush()
        }
    }

    private fun writeEncrypted(
        out: DataOutputStream,
        packet: SyncWirePacket,
        keyBase64: String,
        aad: String,
    ) {
        val peerBytes = packet.senderPeerId.toByteArray(Charsets.UTF_8)
        val plain = json.encodeToString(SyncWirePacket.serializer(), packet).toByteArray(Charsets.UTF_8)
        val frame = SyncCrypto.encryptFrame(plain, keyBase64, aad)
        out.writeInt(peerBytes.size)
        out.write(peerBytes)
        out.writeInt(frame.size)
        out.write(frame)
        out.flush()
    }

    private fun readEncrypted(
        input: DataInputStream,
        keyBase64: String,
        aad: String,
    ): SyncWirePacket {
        val len = input.readInt()
        require(len in 16..MaxFrameBytes)
        val frame = ByteArray(len)
        input.readFully(frame)
        val plain = SyncCrypto.decryptFrame(frame, keyBase64, aad)
        return json.decodeFromString(SyncWirePacket.serializer(), String(plain, Charsets.UTF_8))
    }
}
