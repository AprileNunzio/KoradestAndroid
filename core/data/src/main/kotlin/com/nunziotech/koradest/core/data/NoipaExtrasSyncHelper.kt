package com.nunziotech.koradest.core.data

import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.NoipaAccountSecurity
import com.nunziotech.koradest.core.model.NoipaNewsItem
import com.nunziotech.koradest.core.model.NoipaSupportRequest
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.PaymentSelfDeclaration
import com.nunziotech.koradest.core.model.getOrNull
import com.nunziotech.koradest.core.network.NoipaApi
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull

internal data class NoipaExtrasBatch(
    val selfDeclarations: List<PaymentSelfDeclaration>?,
    val accountSecurity: NoipaAccountSecurity?,
    val supportRequests: List<NoipaSupportRequest>?,
    val news: List<NoipaNewsItem>?,
) {
    val hasAny: Boolean
        get() = selfDeclarations != null || accountSecurity != null || supportRequests != null || news != null
}

internal class NoipaExtrasSyncHelper(
    private val api: NoipaApi,
) {

    suspend fun fetchAll(timeoutMillis: Long): Outcome<NoipaExtrasBatch> = coroutineScope {
        val declarationsJob = async { bounded(timeoutMillis) { api.paymentSelfDeclarations() } }
        val securityJob = async { bounded(timeoutMillis) { api.accountSecurity() } }
        val supportJob = async { bounded(timeoutMillis) { api.supportRequests() } }
        val newsJob = async { bounded(timeoutMillis) { api.noipaNews() } }
        val declarations = declarationsJob.await()
        val security = securityJob.await()
        val support = supportJob.await()
        val news = newsJob.await()
        val unauthorized = listOf(declarations, security, support, news)
            .filterIsInstance<Outcome.Failure>()
            .firstOrNull { it.error == AppError.Unauthorized }
        if (unauthorized != null) return@coroutineScope unauthorized
        Outcome.Success(
            NoipaExtrasBatch(
                selfDeclarations = declarations.getOrNull(),
                accountSecurity = security.getOrNull(),
                supportRequests = support.getOrNull(),
                news = news.getOrNull(),
            ),
        )
    }

    private suspend fun <T> bounded(limitMillis: Long, request: suspend () -> Outcome<T>): Outcome<T> =
        withTimeoutOrNull(limitMillis) { request() } ?: Outcome.Failure(AppError.Network)
}
