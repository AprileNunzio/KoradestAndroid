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
        mergeCookies(SessionUrls.mapNotNull { manager.getCookie(it) }).takeIf { it.isNotEmpty() }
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
        val SessionUrls = listOf(
            "https://noipa.mef.gov.it/spa/services/",
            "https://noipa.mef.gov.it/MonitoraggioContrattiScuola/",
        )

        fun mergeCookies(headers: List<String>): String = headers
            .flatMap { it.split(';') }
            .map { it.trim() }
            .filter { it.indexOf('=') > 0 }
            .distinctBy { it.substringBefore('=') }
            .joinToString("; ")
    }
}
