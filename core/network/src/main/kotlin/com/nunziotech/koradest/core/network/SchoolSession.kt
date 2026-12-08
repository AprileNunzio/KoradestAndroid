package com.nunziotech.koradest.core.network

internal class SchoolSession(initial: String) {

    var header: String = initial
        private set

    private var renewed = false

    fun absorb(setCookies: List<String>) {
        val received = setCookies.map { it.substringBefore(';').trim() }.filter { it.indexOf('=') > 0 }
        if (received.isEmpty()) return
        val known = header.split("; ").map { it.substringBefore('=') }.toSet()
        if (received.any { it.substringBefore('=') !in known }) renewed = true
        header = WebViewSessionBridge.mergeCookies(received + header)
    }

    fun consumeRenewal(): Boolean = renewed.also { renewed = false }
}
