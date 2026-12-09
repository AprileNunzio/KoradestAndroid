package com.nunziotech.koradest.core.network

import com.nunziotech.koradest.core.model.AnnualWithholdingEntry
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
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.json.JsonElement
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl

internal class NoipaExtrasFetcher(
    private val baseUrl: HttpUrl,
    private val schoolBaseUrl: String,
    private val sessions: NoipaSessionStore,
    private val getSpa: suspend (String) -> Outcome<JsonElement>,
    private val postSpa: suspend (String, String, List<Pair<String, String>>) -> Outcome<JsonElement>,
    private val getAtUrl: suspend (HttpUrl) -> Outcome<JsonElement>,
    private val downloadSpaPdf: suspend (String, List<Pair<String, String>>) -> Outcome<ByteArray>,
    private val callSchool: suspend (HttpUrl, String, SchoolSession) -> Outcome<JsonElement>,
) {

    suspend fun withholdingDistribution(): Outcome<Map<Int, List<AnnualWithholdingEntry>>> {
        val getOutcome = getSpa("distribuzione-annua-ritenute")
        val resolved = if (getOutcome is Outcome.Failure && getOutcome.error is AppError.Server) {
            postSpa("distribuzione-annua-ritenute", "", emptyList())
        } else {
            getOutcome
        }
        return when (resolved) {
            is Outcome.Failure -> resolved
            is Outcome.Success -> Outcome.Success(AnnualSalaryMapper.withholdingDistribution(resolved.value))
        }
    }

    suspend fun paymentSelfDeclarations(): Outcome<List<PaymentSelfDeclaration>> {
        val getOutcome = getSpa("getPagamentiWithAutodichiarazione")
        val resolved = if (getOutcome is Outcome.Failure && getOutcome.error is AppError.Server) {
            postSpa("getPagamentiWithAutodichiarazione", "", emptyList())
        } else {
            getOutcome
        }
        return when (resolved) {
            is Outcome.Failure -> resolved
            is Outcome.Success -> Outcome.Success(NoipaExtrasMapper.selfDeclarations(resolved.value))
        }
    }

    suspend fun paymentSelfDeclarationPdf(declarationId: String): Outcome<ByteArray> {
        if (!NoipaInputSanitizer.isValidRemoteId(declarationId)) {
            return Outcome.Failure(AppError.Validation("declarationId"))
        }
        val first = downloadSpaPdf("download-autodichiarazione", listOf("id" to declarationId))
        return if (first is Outcome.Failure && first.error != AppError.Unauthorized) {
            downloadSpaPdf("download-autodichiarazione", listOf("idPagamento" to declarationId))
        } else {
            first
        }
    }

    suspend fun accountSecurity(): Outcome<NoipaAccountSecurity?> {
        val securityUrl = profileServiceUrl("get-sicurezza-profilo")
        val securityOutcome = getAtUrl(securityUrl)
        if (securityOutcome is Outcome.Failure && securityOutcome.error == AppError.Unauthorized) {
            return securityOutcome
        }
        val accessesOutcome = getSpa("getUltimiAccessi").let { primary ->
            if (primary is Outcome.Failure && primary.error != AppError.Unauthorized) {
                getSpa("getUltimoAccesso")
            } else {
                primary
            }
        }
        if (accessesOutcome is Outcome.Failure && accessesOutcome.error == AppError.Unauthorized) {
            return accessesOutcome
        }
        val mapped = NoipaExtrasMapper.accountSecurity(
            securityPayload = securityOutcome.getOrNull(),
            accessesPayload = accessesOutcome.getOrNull(),
        )
        return Outcome.Success(mapped)
    }

    suspend fun supportRequests(): Outcome<List<NoipaSupportRequest>> {
        val primary = getSpa("getRichieste")
        val resolved = if (primary is Outcome.Failure && primary.error != AppError.Unauthorized) {
            postSpa("getRichiesteByDates", EmptyFilterPayload, emptyList())
        } else {
            primary
        }
        return when (resolved) {
            is Outcome.Failure -> resolved
            is Outcome.Success -> Outcome.Success(NoipaExtrasMapper.supportRequests(resolved.value))
        }
    }

    suspend fun supportTaxonomy(): Outcome<NoipaSupportTaxonomy> = coroutineScope {
        val typesJob = async { getOrPostSpa("getSelectTipologiaSegnalazione") }
        val adminsJob = async { getOrPostSpa("getAllAmministrazioneAssistenza") }
        val typesOutcome = typesJob.await()
        val adminsOutcome = adminsJob.await()
        val unauthorized = listOf(typesOutcome, adminsOutcome)
            .filterIsInstance<Outcome.Failure>()
            .firstOrNull { it.error == AppError.Unauthorized }
        if (unauthorized != null) return@coroutineScope unauthorized
        val types = typesOutcome.getOrNull()?.let(NoipaTaxonomyAndDelegationMapper::requestTypes).orEmpty()
        val admins = adminsOutcome.getOrNull()?.let(NoipaTaxonomyAndDelegationMapper::administrations).orEmpty()
        Outcome.Success(NoipaSupportTaxonomy(requestTypes = types, administrations = admins))
    }

    suspend fun fiscalYearInfo(): Outcome<NoipaFiscalYearInfo?> {
        val resolved = getOrPostSpa("getAnnoFiscale")
        return when (resolved) {
            is Outcome.Failure -> resolved
            is Outcome.Success -> Outcome.Success(NoipaTaxonomyAndDelegationMapper.fiscalYearInfo(resolved.value))
        }
    }

    suspend fun collectingContracts(): Outcome<List<NoipaCollectingContract>> = coroutineScope {
        val employmentJob = async { getSpa("getAllRapportoLavoro") }
        val userJob = async { getSpa("getDatiUtente") }
        val employment = employmentJob.await()
        val user = userJob.await()
        val unauthorized = listOf(employment, user)
            .filterIsInstance<Outcome.Failure>()
            .firstOrNull { it.error == AppError.Unauthorized }
        if (unauthorized != null) return@coroutineScope unauthorized
        Outcome.Success(
            NoipaTaxonomyAndDelegationMapper.collectingContracts(
                employmentPayload = employment.getOrNull(),
                userPayload = user.getOrNull(),
            ),
        )
    }

    suspend fun delegations(): Outcome<List<NoipaDelegationItem>> = coroutineScope {
        val withholdingsJob = async { getOrPostSpa("distribuzione-annua-ritenute") }
        val requestsJob = async { getSpa("getRichieste") }
        val withholdings = withholdingsJob.await()
        val requests = requestsJob.await()
        val unauthorized = listOf(withholdings, requests)
            .filterIsInstance<Outcome.Failure>()
            .firstOrNull { it.error == AppError.Unauthorized }
        if (unauthorized != null) return@coroutineScope unauthorized
        Outcome.Success(
            NoipaTaxonomyAndDelegationMapper.delegations(
                withholdingPayload = withholdings.getOrNull(),
                requestsPayload = requests.getOrNull(),
            ),
        )
    }

    private suspend fun getOrPostSpa(path: String): Outcome<JsonElement> {
        val primary = getSpa(path)
        return if (primary is Outcome.Failure && primary.error is AppError.Server) {
            postSpa(path, "", emptyList())
        } else {
            primary
        }
    }

    suspend fun noipaNews(): Outcome<List<NoipaNewsItem>> {
        val outcome = getSpa("getDynamicContents")
        val resolved = if (outcome is Outcome.Failure && outcome.error is AppError.Server) {
            postSpa("getDynamicContents", NewsRequestPayload, emptyList())
        } else {
            outcome
        }
        return when (resolved) {
            is Outcome.Failure -> resolved
            is Outcome.Success -> Outcome.Success(NoipaExtrasMapper.news(resolved.value))
        }
    }

    suspend fun isSchoolModuleEnabled(): Outcome<Boolean> {
        val cookies = sessions.cookieHeader() ?: return Outcome.Failure(AppError.Unauthorized)
        val session = SchoolSession(cookies)
        val url = SchoolPayrollRequests.schoolMenu(schoolBaseUrl)
        return when (val outcome = callSchool(url, SchoolPayrollRequests.SchoolRootReferrer, session)) {
            is Outcome.Failure -> if (outcome.error == AppError.Unauthorized) outcome else Outcome.Success(true)
            is Outcome.Success -> Outcome.Success(NoipaExtrasMapper.isSchoolMenuEnabled(outcome.value))
        }
    }

    private fun profileServiceUrl(path: String): HttpUrl {
        val raw = baseUrl.toString()
        val replaced = if (raw.contains("/spa/services/")) {
            raw.replace("/spa/services/", "/profilo/services/")
        } else {
            raw
        }
        return replaced.toHttpUrl().newBuilder().addPathSegment(path).build()
    }

    private companion object {
        const val EmptyFilterPayload = """{"currentPage":1,"elementForPage":30,"searchFilters":{}}"""
        const val NewsRequestPayload = """{"limit":20,"offset":0}"""
    }
}
