package com.nunziotech.koradest.core.data.sync

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

internal data class ResolvedNsdPeer(
    val peerId: String,
    val host: String,
    val port: Int,
)

internal class NsdPeerScanner(
    context: Context,
    private val localPeerId: String,
    private val onPeersChanged: (List<ResolvedNsdPeer>) -> Unit,
) {
    private val nsdManager = context.getSystemService(NsdManager::class.java)
    private val peers = ConcurrentHashMap<String, ResolvedNsdPeer>()
    private val discovering = AtomicBoolean(false)
    private val advertising = AtomicBoolean(false)

    private val registrationListener = object : NsdManager.RegistrationListener {
        override fun onServiceRegistered(serviceInfo: NsdServiceInfo) = Unit
        override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
            advertising.set(false)
        }
        override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) {
            advertising.set(false)
        }
        override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
            advertising.set(false)
        }
    }

    private val discoveryListener = object : NsdManager.DiscoveryListener {
        override fun onDiscoveryStarted(regType: String) = Unit
        override fun onDiscoveryStopped(serviceType: String) {
            discovering.set(false)
        }
        override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
            discovering.set(false)
        }
        override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
            discovering.set(false)
        }
        override fun onServiceFound(serviceInfo: NsdServiceInfo) {
            if (!serviceInfo.serviceType.contains(ServiceTypePrefix)) return
            val remotePeerId = extractPeerId(serviceInfo.serviceName) ?: return
            if (remotePeerId == localPeerId) return
            resolveService(serviceInfo, remotePeerId)
        }
        override fun onServiceLost(serviceInfo: NsdServiceInfo) {
            val remotePeerId = extractPeerId(serviceInfo.serviceName) ?: return
            if (peers.remove(remotePeerId) != null) {
                onPeersChanged(peers.values.toList())
            }
        }
    }

    fun startAdvertising(port: Int) {
        if (!advertising.compareAndSet(false, true)) return
        val info = NsdServiceInfo().apply {
            serviceName = "$NamePrefix$localPeerId"
            serviceType = ServiceType
            this.port = port
        }
        runCatching {
            nsdManager.registerService(info, NsdManager.PROTOCOL_DNS_SD, registrationListener)
        }.onFailure {
            advertising.set(false)
        }
    }

    fun startDiscovery() {
        if (!discovering.compareAndSet(false, true)) return
        runCatching {
            nsdManager.discoverServices(ServiceType, NsdManager.PROTOCOL_DNS_SD, discoveryListener)
        }.onFailure {
            discovering.set(false)
        }
    }

    fun stopAll() {
        if (discovering.getAndSet(false)) {
            runCatching { nsdManager.stopServiceDiscovery(discoveryListener) }
        }
        if (advertising.getAndSet(false)) {
            runCatching { nsdManager.unregisterService(registrationListener) }
        }
        peers.clear()
        onPeersChanged(emptyList())
    }

    @Suppress("DEPRECATION")
    private fun resolveService(serviceInfo: NsdServiceInfo, remotePeerId: String) {
        runCatching {
            nsdManager.resolveService(
                serviceInfo,
                object : NsdManager.ResolveListener {
                    override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) = Unit
                    override fun onServiceResolved(info: NsdServiceInfo) {
                        val host = info.host?.hostAddress ?: return
                        if (!QrPairingCodec.isPrivateLanIpv4(host)) return
                        peers[remotePeerId] = ResolvedNsdPeer(remotePeerId, host, info.port)
                        onPeersChanged(peers.values.toList())
                    }
                },
            )
        }
    }

    private fun extractPeerId(serviceName: String): String? {
        if (!serviceName.startsWith(NamePrefix)) return null
        return serviceName.removePrefix(NamePrefix).substringBefore(' ').takeIf { it.isNotBlank() }
    }

    companion object {
        const val ServiceType = "_koradest._tcp."
        private const val ServiceTypePrefix = "_koradest"
        private const val NamePrefix = "krd-"
    }
}
