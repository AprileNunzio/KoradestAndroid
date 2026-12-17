package com.nunziotech.koradest.core.network

import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.ContractDetail
import com.nunziotech.koradest.core.model.InstallmentDetail
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.PaymentDetail
import com.nunziotech.koradest.core.model.PaymentReference
import com.nunziotech.koradest.core.model.SchoolPayrollRow
import com.nunziotech.koradest.core.model.SchoolPayrollSection
import com.nunziotech.koradest.core.model.SeveranceDetail
import com.nunziotech.koradest.core.model.getOrNull
import java.time.Clock
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import okhttp3.HttpUrl

internal class SchoolPaymentFetcher(
    private val sessions: NoipaSessionStore,
    private val schoolBaseUrl: String,
    private val clock: Clock,
    private val resolveTaxCode: suspend () -> Outcome<String>,
    private val fetchRows: suspend (SchoolPayrollSection, Int, String, SchoolSession) -> Outcome<List<SchoolPayrollRow>>,
    private val callSchool: suspend (HttpUrl, String, SchoolSession) -> Outcome<JsonElement>,
) {

    suspend fun paymentDetails(references: List<PaymentReference>): Outcome<List<PaymentDetail>> {
        if (references.isEmpty()) return Outcome.Success(emptyList())
        val cookies = sessions.cookieHeader() ?: return Outcome.Failure(AppError.Unauthorized)
        val session = SchoolSession(cookies)
        val taxCode = resolveTaxCode().getOrNull()
        val primedYears = HashSet<Int>()
        val details = ArrayList<PaymentDetail>()
        var failure: Outcome.Failure? = null
        var missed = 0
        for (reference in references) {
            if (missed >= MaxMisses) break
            primeYear(reference, taxCode, session, primedYears)
            val order = fetchOrderWithRenewal(reference, session)
            if (order is Outcome.Failure) {
                failure = order
                missed++
                continue
            }
            missed = 0
            val referrer = SchoolPayrollRequests.referrer(SchoolPayrollSection.PAYMENTS)
            val extras = coroutineScope {
                val payslipMethodJob = async {
                    callSchool(SchoolPayrollRequests.paymentMethodForPayslip(reference, schoolBaseUrl), referrer, session)
                }
                val latestMethodJob = async {
                    callSchool(SchoolPayrollRequests.paymentMethod(reference, schoolBaseUrl), referrer, session)
                }
                val contractsJob = async {
                    callSchool(
                        SchoolPayrollRequests.paymentContracts(reference, clock.millis(), schoolBaseUrl),
                        referrer,
                        session,
                    )
                }
                val reductionsJob = async {
                    callSchool(
                        SchoolPayrollRequests.paymentReductions(reference, clock.millis(), schoolBaseUrl),
                        referrer,
                        session,
                    )
                }
                PaymentExtras(
                    payslipMethod = payslipMethodJob.await().getOrNull(),
                    latestMethod = latestMethodJob.await().getOrNull(),
                    contracts = contractsJob.await().getOrNull()?.let(SchoolPayrollParser::table).orEmpty(),
                    reductions = reductionsJob.await().getOrNull()?.let(SchoolPayrollParser::table).orEmpty(),
                )
            }
            order.getOrNull()?.let { body ->
                PaymentDetailMapper.map(
                    reference = reference,
                    order = body,
                    method = extras.latestMethod,
                    contracts = extras.contracts,
                    reductions = extras.reductions,
                    payslipMethod = extras.payslipMethod,
                )
            }?.let(details::add)
        }
        val failed = failure
        return if (details.isEmpty() && failed != null) failed else Outcome.Success(details)
    }

    suspend fun paymentOrderSummaries(references: List<PaymentReference>): Outcome<List<PaymentDetail>> {
        if (references.isEmpty()) return Outcome.Success(emptyList())
        val cookies = sessions.cookieHeader() ?: return Outcome.Failure(AppError.Unauthorized)
        val session = SchoolSession(cookies)
        val taxCode = resolveTaxCode().getOrNull()
        val byYear = references.distinct().groupBy { it.installment.take(YearDigits).toIntOrNull() }
        val semaphore = Semaphore(SummaryConcurrency)
        val collected = ArrayList<PaymentDetail>()
        var firstFailure: Outcome.Failure? = null
        for ((year, yearRefs) in byYear) {
            if (year != null && taxCode != null && SchoolPayrollRequests.isValidYear(year)) {
                val first = fetchRows(SchoolPayrollSection.PAYMENTS, year, taxCode, session)
                if (session.consumeRenewal() && first.getOrNull().isNullOrEmpty()) {
                    fetchRows(SchoolPayrollSection.PAYMENTS, year, taxCode, session).let { }
                }
            }
            val outcomes = coroutineScope {
                yearRefs.map { reference ->
                    async {
                        semaphore.withPermit {
                            val outcome = withTimeoutOrNull(SingleOrderTimeoutMillis) {
                                fetchOrderWithRenewal(reference, session)
                            } ?: Outcome.Failure(AppError.Network)
                            reference to outcome
                        }
                    }
                }.awaitAll()
            }
            for ((reference, outcome) in outcomes) {
                when (outcome) {
                    is Outcome.Failure -> {
                        if (outcome.error == AppError.Unauthorized) return outcome
                        if (firstFailure == null) firstFailure = outcome
                    }
                    is Outcome.Success -> {
                        PaymentDetailMapper.map(reference, outcome.value, null, emptyList(), emptyList())
                            ?.copy(summaryOnly = true)
                            ?.let(collected::add)
                    }
                }
            }
        }
        val failed = firstFailure
        return if (collected.isEmpty() && failed != null) failed else Outcome.Success(collected)
    }

    suspend fun installmentDetail(
        periodKey: String,
        detailRef: List<String>,
    ): Outcome<InstallmentDetail?> {
        if (!NoipaInputSanitizer.isValidPeriodKey(periodKey)) {
            return Outcome.Failure(AppError.Validation("period"))
        }
        val year = periodKey.take(YearDigits).toInt()
        val cookies = sessions.cookieHeader() ?: return Outcome.Failure(AppError.Unauthorized)
        val session = SchoolSession(cookies)
        val taxCode = resolveTaxCode().getOrNull().orEmpty()
        if (taxCode.isNotEmpty()) {
            val first = fetchRows(SchoolPayrollSection.INSTALLMENTS, year, taxCode, session)
            if (session.consumeRenewal() && first.getOrNull().isNullOrEmpty()) {
                fetchRows(SchoolPayrollSection.INSTALLMENTS, year, taxCode, session).let { }
            }
        }
        val contractId = resolveContractId(periodKey, detailRef)
        val queryTaxCode = taxCode.ifBlank { detailRef.firstOrNull { NoipaInputSanitizer.isValidTaxCode(it) }.orEmpty() }
        val referrer = SchoolPayrollRequests.referrer(SchoolPayrollSection.INSTALLMENTS)
        val detailUrl = SchoolPayrollRequests.installmentDetail(periodKey, queryTaxCode, contractId, clock.millis(), schoolBaseUrl)
        var detailBody = callSchool(detailUrl, referrer, session)
        if (session.consumeRenewal() && detailBody is Outcome.Failure) {
            detailBody = callSchool(detailUrl, referrer, session)
        }
        if (detailBody is Outcome.Failure && detailBody.error == AppError.Unauthorized) return detailBody

        val subCalls = if (contractId.isNotBlank()) {
            coroutineScope {
                val headerJob = async {
                    callSchool(SchoolPayrollRequests.installmentHeader(periodKey, contractId, schoolBaseUrl), referrer, session)
                }
                val earningsJob = async {
                    callSchool(
                        SchoolPayrollRequests.installmentEarnings(periodKey, contractId, clock.millis(), schoolBaseUrl),
                        referrer,
                        session,
                    )
                }
                val withholdingsJob = async {
                    callSchool(
                        SchoolPayrollRequests.installmentWithholdings(periodKey, contractId, clock.millis(), schoolBaseUrl),
                        referrer,
                        session,
                    )
                }
                val reductionsJob = async {
                    callSchool(
                        SchoolPayrollRequests.installmentReductions(periodKey, contractId, clock.millis(), schoolBaseUrl),
                        referrer,
                        session,
                    )
                }
                val adjustmentsJob = async {
                    callSchool(
                        SchoolPayrollRequests.installmentAdjustments(periodKey, contractId, clock.millis(), schoolBaseUrl),
                        referrer,
                        session,
                    )
                }
                InstallmentSubResults(
                    header = headerJob.await().getOrNull(),
                    earnings = earningsJob.await().getOrNull()?.let(SchoolPayrollParser::rawRows).orEmpty(),
                    withholdings = withholdingsJob.await().getOrNull()?.let(SchoolPayrollParser::rawRows).orEmpty(),
                    reductions = reductionsJob.await().getOrNull()?.let(SchoolPayrollParser::rawRows).orEmpty(),
                    adjustments = adjustmentsJob.await().getOrNull()?.let(SchoolPayrollParser::rawRows).orEmpty(),
                )
            }
        } else {
            InstallmentSubResults()
        }

        val mapped = InstallmentDetailMapper.map(
            periodKey = periodKey,
            contractId = contractId,
            detailPayload = detailBody.getOrNull(),
            headerPayload = subCalls.header,
            earningsRows = subCalls.earnings,
            withholdingsRows = subCalls.withholdings,
            reductionsRows = subCalls.reductions,
            adjustmentsRows = subCalls.adjustments,
        )
        return Outcome.Success(mapped)
    }

    suspend fun contractDetail(contractId: String): Outcome<ContractDetail?> {
        if (!NoipaInputSanitizer.isValidRefToken(contractId)) {
            return Outcome.Failure(AppError.Validation("contractId"))
        }
        val cookies = sessions.cookieHeader() ?: return Outcome.Failure(AppError.Unauthorized)
        val session = SchoolSession(cookies)
        val referrer = SchoolPayrollRequests.referrer(SchoolPayrollSection.CONTRACTS)
        val detailUrl = SchoolPayrollRequests.contractDetail(contractId, schoolBaseUrl)
        var body = callSchool(detailUrl, referrer, session)
        if (session.consumeRenewal() && body is Outcome.Failure) {
            body = callSchool(detailUrl, referrer, session)
        }
        if (body is Outcome.Failure && body.error == AppError.Unauthorized) return body
        val (installmentRows, vsgRows) = coroutineScope {
            val installmentsJob = async {
                callSchool(SchoolPayrollRequests.contractInstallments(contractId, clock.millis(), schoolBaseUrl), referrer, session)
            }
            val vsgJob = async {
                callSchool(SchoolPayrollRequests.contractVsg(contractId, clock.millis(), schoolBaseUrl), referrer, session)
            }
            installmentsJob.await().getOrNull()?.let(SchoolPayrollParser::rawRows).orEmpty() to
                vsgJob.await().getOrNull()?.let(SchoolPayrollParser::rawRows).orEmpty()
        }
        return Outcome.Success(
            ContractAndSeveranceMapper.mapContract(
                contractId = contractId,
                body = body.getOrNull(),
                installmentRows = installmentRows,
                vsgRows = vsgRows,
            ),
        )
    }

    suspend fun severanceDetail(tfrId: String): Outcome<SeveranceDetail?> {
        if (!NoipaInputSanitizer.isValidRefToken(tfrId)) {
            return Outcome.Failure(AppError.Validation("tfrId"))
        }
        val cookies = sessions.cookieHeader() ?: return Outcome.Failure(AppError.Unauthorized)
        val session = SchoolSession(cookies)
        val referrer = SchoolPayrollRequests.referrer(SchoolPayrollSection.SEVERANCE)
        val url = SchoolPayrollRequests.severanceDetail(tfrId, clock.millis(), schoolBaseUrl)
        var body = callSchool(url, referrer, session)
        if (session.consumeRenewal() && body is Outcome.Failure) {
            body = callSchool(url, referrer, session)
        }
        if (body is Outcome.Failure && body.error == AppError.Unauthorized) return body
        val rows = body.getOrNull()?.let(SchoolPayrollParser::rawRows).orEmpty()
        return Outcome.Success(ContractAndSeveranceMapper.mapSeverance(tfrId, rows))
    }

    private fun resolveContractId(periodKey: String, detailRef: List<String>): String {
        val clean = detailRef.map(String::trim).filter { it.isNotEmpty() && NoipaInputSanitizer.isValidRefToken(it) }
        return when {
            clean.size >= 3 -> clean[2]
            clean.size == 2 -> if (clean[1] != periodKey) clean[1] else clean[0]
            clean.size == 1 -> clean[0].takeUnless { it == periodKey || NoipaInputSanitizer.isValidTaxCode(it) }.orEmpty()
            else -> ""
        }
    }

    private suspend fun primeYear(
        reference: PaymentReference,
        taxCode: String?,
        session: SchoolSession,
        primedYears: MutableSet<Int>,
    ) {
        if (taxCode == null) return
        val year = reference.installment.take(YearDigits).toIntOrNull() ?: return
        if (!SchoolPayrollRequests.isValidYear(year) || !primedYears.add(year)) return
        val first = fetchRows(SchoolPayrollSection.PAYMENTS, year, taxCode, session)
        if (session.consumeRenewal() && first.getOrNull().isNullOrEmpty()) {
            fetchRows(SchoolPayrollSection.PAYMENTS, year, taxCode, session).let { }
        }
    }

    private suspend fun fetchOrderWithRenewal(
        reference: PaymentReference,
        session: SchoolSession,
    ): Outcome<JsonElement> {
        val referrer = SchoolPayrollRequests.referrer(SchoolPayrollSection.PAYMENTS)
        var order = callSchool(SchoolPayrollRequests.paymentOrder(reference, schoolBaseUrl), referrer, session)
        if (session.consumeRenewal() && order.getOrNull()?.isOrder() != true) {
            order = callSchool(SchoolPayrollRequests.paymentOrder(reference, schoolBaseUrl), referrer, session)
        }
        return order
    }

    private fun JsonElement.isOrder(): Boolean = (this as? JsonObject)?.containsKey("impNetto") == true

    private data class PaymentExtras(
        val payslipMethod: JsonElement?,
        val latestMethod: JsonElement?,
        val contracts: List<List<String>>,
        val reductions: List<List<String>>,
    )

    private data class InstallmentSubResults(
        val header: JsonElement? = null,
        val earnings: List<List<String>> = emptyList(),
        val withholdings: List<List<String>> = emptyList(),
        val reductions: List<List<String>> = emptyList(),
        val adjustments: List<List<String>> = emptyList(),
    )

    private companion object {
        const val MaxMisses = 2
        const val YearDigits = 4
        const val SummaryConcurrency = 4
        const val SingleOrderTimeoutMillis = 12_000L
    }
}
