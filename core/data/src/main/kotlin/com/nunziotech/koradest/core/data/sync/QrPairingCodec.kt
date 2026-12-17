package com.nunziotech.koradest.core.data.sync

import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.URLDecoder
import java.net.URLEncoder

internal data class QrPairingToken(
    val peerId: String,
    val name: String,
    val host: String,
    val port: Int,
    val sharedKeyBase64: String,
    val fingerprint: String,
    val expiresAtEpochSec: Long,
)

internal object QrPairingCodec {

    private const val Prefix = "koradest-sync://v1?"
    private const val MinPort = 1024
    private const val MaxPort = 65535
    private val PeerIdPattern = Regex("^[a-zA-Z0-9_-]{6,64}$")

    fun encode(token: QrPairingToken): String {
        val encName = URLEncoder.encode(token.name.take(40), Charsets.UTF_8.name())
        return buildString {
            append(Prefix)
            append("id=").append(token.peerId)
            append("&name=").append(encName)
            append("&host=").append(token.host)
            append("&port=").append(token.port)
            append("&key=").append(token.sharedKeyBase64)
            append("&fp=").append(token.fingerprint)
            append("&exp=").append(token.expiresAtEpochSec)
        }
    }

    fun decode(raw: String, nowEpochSec: Long): QrPairingToken? {
        val trimmed = raw.trim()
        if (!trimmed.startsWith(Prefix)) return null
        val params = trimmed.removePrefix(Prefix)
            .split('&')
            .mapNotNull { part ->
                val idx = part.indexOf('=')
                if (idx <= 0) null else part.substring(0, idx) to part.substring(idx + 1)
            }.toMap()
        val peerId = params["id"]?.takeIf(PeerIdPattern::matches) ?: return null
        val name = params["name"]?.let { URLDecoder.decode(it, Charsets.UTF_8.name()) }?.trim()?.take(40)
            ?.takeIf { it.isNotBlank() } ?: return null
        val host = params["host"]?.takeIf(::isPrivateLanIpv4) ?: return null
        val port = params["port"]?.toIntOrNull()?.takeIf { it in MinPort..MaxPort } ?: return null
        val key = params["key"]?.takeIf { it.length in 32..64 } ?: return null
        val fp = params["fp"] ?: return null
        val exp = params["exp"]?.toLongOrNull() ?: return null
        if (exp < nowEpochSec) return null
        val computedFp = runCatching { SyncCrypto.fingerprint(key) }.getOrNull() ?: return null
        if (!computedFp.equals(fp, ignoreCase = true)) return null
        return QrPairingToken(peerId, name, host, port, key, fp, exp)
    }

    fun isPrivateLanIpv4(ip: String): Boolean {
        val parts = ip.split('.')
        if (parts.size != 4) return false
        val nums = parts.map { it.toIntOrNull() ?: return false }
        if (nums.any { it !in 0..255 }) return false
        val a = nums[0]
        val b = nums[1]
        return a == 10 || (a == 172 && b in 16..31) || (a == 192 && b == 168)
    }

    fun localLanIpv4(): String? = runCatching {
        NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            .filter { it.isUp && !it.isLoopback && !it.isVirtual }
            .flatMap { it.inetAddresses.toList() }
            .filterIsInstance<Inet4Address>()
            .map { it.hostAddress.orEmpty() }
            .firstOrNull(::isPrivateLanIpv4)
    }.getOrNull()
}
