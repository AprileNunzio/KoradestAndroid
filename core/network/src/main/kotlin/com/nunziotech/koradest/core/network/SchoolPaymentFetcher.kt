package com.nunziotech.koradest.core.network

import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.InstallmentDetail
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.PaymentDetail
import com.nunziotech.koradest.core.model.PaymentReference
import com.nunziotech.koradest.core.model.SchoolPayrollRow
import com.nunziotech.koradest.core.model.SchoolPayrollSection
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
            val (method, contracts, reductions) = coroutineScope {
                val methodJob = async {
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
                Triple(
                    methodJob.await().getOrNull(),
                    contractsJob.await().getOrNull()?.let(SchoolPayrollParser::table).orEmpty(),
                    reductionsJob.await().getOrNull()?.let(SchoolPayrollParser::table).orEmpty(),
                )
            }
            order.getOrNull()?.let { body ->
                PaymentDetailMapper.map(reference, body, method, contracts, reductions)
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
                    fetchRows(SchoolPayrollSection.PAYMENTS, year, taxCode, session)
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
        val year = periodKey.take(YearDigits).toIntOrNull()
            ?.takeIf(SchoolPayrollRequests::isValidYear)
            ?: return Outcome.Failure(AppError.Validation("period"))
        val cookies = sessions.cookieHeader() ?: return Outcome.Failure(AppError.Unauthorized)
        val session = SchoolSession(cookies)
        resolveTaxCode().getOrNull()?.let { taxCode ->
            val first = fetchRows(SchoolPayrollSection.INSTALLMENTS, year, taxCode, session)
            if (session.consumeRenewal() && first.getOrNull().isNullOrEmpty()) {
                fetchRows(SchoolPayrollSection.INSTALLMENTS, year, taxCode, session)
            }
        }
        val referrer = SchoolPayrollRequests.referrer(SchoolPayrollSection.INSTALLMENTS)
        var header = callSchool(
            SchoolPayrollRequests.installmentDetail(periodKey, detailRef, clock.millis(), schoolBaseUrl),
            referrer,
            session,
        )
        if (session.consumeRenewal() && header is Outcome.Failure) {
            header = callSchool(
                SchoolPayrollRequests.installmentDetail(periodKey, detailRef, clock.millis(), schoolBaseUrl),
                referrer,
                session,
            )
        }
        if (header is Outcome.Failure && header.error == AppError.Unauthorized) return header
        val (earnings, withholdings, reductions) = coroutineScope {
            val earningsJob = async {
                callSchool(
                    SchoolPayrollRequests.installmentEarnings(periodKey, detailRef, clock.millis(), schoolBaseUrl),
                    referrer,
                    session,
                )
            }
            val withholdingsJob = async {
                callSchool(
                    SchoolPayrollRequests.installmentWithholdings(periodKey, detailRef, clock.millis(), schoolBaseUrl),
                    referrer,
                    session,
                )
            }
            val reductionsJob = async {
                callSchool(
                    SchoolPayrollRequests.installmentReductions(periodKey, detailRef, clock.millis(), schoolBaseUrl),
                    referrer,
                    session,
                )
            }
            Triple(
                earningsJob.await().getOrNull()?.let(SchoolPayrollParser::table).orEmpty(),
                withholdingsJob.await().getOrNull()?.let(SchoolPayrollParser::table).orEmpty(),
                reductionsJob.await().getOrNull()?.let(SchoolPayrollParser::table).orEmpty(),
            )
        }
        val mapped = InstallmentDetailMapper.map(
            periodKey = periodKey,
            header = header.getOrNull(),
            earnings = earnings,
            withholdings = withholdings,
            reductions = reductions,
        )
        return Outcome.Success(mapped)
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
            fetchRows(SchoolPayrollSection.PAYMENTS, year, taxCode, session)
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

    private companion object {
        const val MaxMisses = 2
        const val YearDigits = 4
        const val SummaryConcurrency = 4
        const val SingleOrderTimeoutMillis = 12_000L
    }
}
