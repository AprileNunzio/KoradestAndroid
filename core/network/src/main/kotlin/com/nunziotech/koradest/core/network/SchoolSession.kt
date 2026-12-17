package com.nunziotech.koradest.core.network

internal class SchoolSession(initial: String) {

    private val lock = Any()
    private var currentHeader: String = initial
    private var renewed = false

    val header: String
        get() = synchronized(lock) { currentHeader }

    fun absorb(setCookies: List<String>) {
        val received = setCookies.map { it.substringBefore(';').trim() }.filter { it.indexOf('=') > 0 }
        if (received.isEmpty()) return
        synchronized(lock) {
            val known = currentHeader.split("; ").map { it.substringBefore('=') }.toSet()
            if (received.any { it.substringBefore('=') !in known }) renewed = true
            currentHeader = WebViewSessionBridge.mergeCookies(received + currentHeader)
        }
    }

    fun consumeRenewal(): Boolean = synchronized(lock) {
        renewed.also { renewed = false }
    }
}
