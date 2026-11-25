package com.nunziotech.koradest.core.network

import android.webkit.CookieManager
import android.webkit.WebStorage
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

interface WebSession {
    suspend fun captureCookieHeader(): String?
    suspend fun clearWebState()
}

@Singleton
class WebViewSessionBridge @Inject constructor() : WebSession {

    override suspend fun captureCookieHeader(): String? = withContext(Dispatchers.Main) {
        val manager = CookieManager.getInstance()
        val header = Hosts.mapNotNull { manager.getCookie("https://$it") }
            .flatMap { it.split(';') }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .joinToString("; ")
        if (hasSessionCookie(header)) header else null
    }

    override suspend fun clearWebState() = withContext(Dispatchers.Main) {
        val manager = CookieManager.getInstance()
        suspendCancellableCoroutine { continuation ->
            manager.removeAllCookies { continuation.resume(Unit) }
        }
        manager.flush()
        WebStorage.getInstance().deleteAllData()
    }

    companion object {
        val Hosts = listOf("noipa.mef.gov.it", "accessnoipa.mef.gov.it")
        val SessionCookieNames = listOf("JSESSIONID", "OAMRequestContext", "LtpaToken2")

        fun hasSessionCookie(header: String): Boolean {
            val names = header.split(';').map { it.substringBefore('=').trim() }
            return SessionCookieNames.any { it in names }
        }
    }
}
