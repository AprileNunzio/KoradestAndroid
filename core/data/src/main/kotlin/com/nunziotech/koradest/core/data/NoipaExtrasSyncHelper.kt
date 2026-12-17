package com.nunziotech.koradest.core.data

import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.NoipaAccountSecurity
import com.nunziotech.koradest.core.model.NoipaCollectingContract
import com.nunziotech.koradest.core.model.NoipaDelegationItem
import com.nunziotech.koradest.core.model.NoipaFiscalYearInfo
import com.nunziotech.koradest.core.model.NoipaNewsItem
import com.nunziotech.koradest.core.model.NoipaSupportRequest
import com.nunziotech.koradest.core.model.NoipaSupportTaxonomy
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
    val supportTaxonomy: NoipaSupportTaxonomy?,
    val news: List<NoipaNewsItem>?,
    val fiscalYearInfo: NoipaFiscalYearInfo?,
    val delegations: List<NoipaDelegationItem>?,
    val collectingContracts: List<NoipaCollectingContract>?,
) {
    val hasAny: Boolean
        get() = selfDeclarations != null ||
            accountSecurity != null ||
            supportRequests != null ||
            supportTaxonomy != null ||
            news != null ||
            fiscalYearInfo != null ||
            delegations != null ||
            collectingContracts != null
}

internal class NoipaExtrasSyncHelper(
    private val api: NoipaApi,
) {

    suspend fun fetchAll(timeoutMillis: Long): Outcome<NoipaExtrasBatch> = coroutineScope {
        val declarationsJob = async { bounded(timeoutMillis) { api.paymentSelfDeclarations() } }
        val securityJob = async { bounded(timeoutMillis) { api.accountSecurity() } }
        val supportJob = async { bounded(timeoutMillis) { api.supportRequests() } }
        val taxonomyJob = async { bounded(timeoutMillis) { api.supportTaxonomy() } }
        val newsJob = async { bounded(timeoutMillis) { api.noipaNews() } }
        val fiscalYearJob = async { bounded(timeoutMillis) { api.fiscalYearInfo() } }
        val delegationsJob = async { bounded(timeoutMillis) { api.delegations() } }
        val collectingJob = async { bounded(timeoutMillis) { api.collectingContracts() } }
        val declarations = declarationsJob.await()
        val security = securityJob.await()
        val support = supportJob.await()
        val taxonomy = taxonomyJob.await()
        val news = newsJob.await()
        val fiscalYear = fiscalYearJob.await()
        val delegations = delegationsJob.await()
        val collecting = collectingJob.await()
        val unauthorized = listOf(declarations, security, support, taxonomy, news, fiscalYear, delegations, collecting)
            .filterIsInstance<Outcome.Failure>()
            .firstOrNull { it.error == AppError.Unauthorized }
        if (unauthorized != null) return@coroutineScope unauthorized
        Outcome.Success(
            NoipaExtrasBatch(
                selfDeclarations = declarations.getOrNull(),
                accountSecurity = security.getOrNull(),
                supportRequests = support.getOrNull(),
                supportTaxonomy = taxonomy.getOrNull(),
                news = news.getOrNull(),
                fiscalYearInfo = fiscalYear.getOrNull(),
                delegations = delegations.getOrNull(),
                collectingContracts = collecting.getOrNull(),
            ),
        )
    }

    private suspend fun <T> bounded(limitMillis: Long, request: suspend () -> Outcome<T>): Outcome<T> =
        withTimeoutOrNull(limitMillis) { request() } ?: Outcome.Failure(AppError.Network)
}
