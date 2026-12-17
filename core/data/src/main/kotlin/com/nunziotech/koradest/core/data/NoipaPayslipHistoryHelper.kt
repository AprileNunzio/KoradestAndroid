package com.nunziotech.koradest.core.data

import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.getOrNull
import com.nunziotech.koradest.core.network.NoipaApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull

internal data class PayslipHistoryBatch(
    val years: List<Int>,
    val payslips: List<Payslip>,
)

internal class NoipaPayslipHistoryHelper(
    private val api: NoipaApi,
) {

    suspend fun collectHistory(initial: List<Payslip>): Outcome<PayslipHistoryBatch> {
        val collected = LinkedHashMap<String, Payslip>()
        initial.forEach { collected[it.id] = it }

        var attempt = 1
        while (attempt < RetryAttempts && collected.values.distinctBy { it.referenceMonth.year }.size < 2) {
            when (val outcome = api.payslips()) {
                is Outcome.Failure -> {
                    if (outcome.error == AppError.Unauthorized) return outcome
                    break
                }
                is Outcome.Success -> outcome.value.forEach { collected[it.id] = it }
            }
            attempt++
        }

        val yearsOutcome = api.payslipYears()
        if (yearsOutcome is Outcome.Failure && yearsOutcome.error == AppError.Unauthorized) return yearsOutcome
        val remoteYears = yearsOutcome.getOrNull().orEmpty()
        val knownYears = collected.values.map { it.referenceMonth.year }.toSet()
        val missingYears = remoteYears
            .filterNot { it in knownYears }
            .sortedDescending()
            .take(MaxHistoricalYears)

        if (missingYears.isNotEmpty()) {
            val semaphore = Semaphore(YearConcurrency)
            val outcomes = coroutineScope {
                missingYears.map { year ->
                    async {
                        semaphore.withPermit {
                            withTimeoutOrNull(PerYearTimeoutMillis) {
                                api.payslipsByYear(year)
                            } ?: Outcome.Failure(AppError.Network)
                        }
                    }
                }.awaitAll()
            }
            val unauthorized = outcomes.filterIsInstance<Outcome.Failure>().firstOrNull { it.error == AppError.Unauthorized }
            if (unauthorized != null) return unauthorized
            outcomes.filterIsInstance<Outcome.Success<List<Payslip>>>().forEach { success ->
                success.value.forEach { payslip -> collected[payslip.id] = payslip }
            }
        }

        val allYears = (remoteYears + collected.values.map { it.referenceMonth.year }).distinct().sortedDescending()
        return Outcome.Success(PayslipHistoryBatch(years = allYears, payslips = collected.values.toList()))
    }

    private companion object {
        const val RetryAttempts = 3
        const val MaxHistoricalYears = 10
        const val YearConcurrency = 3
        const val PerYearTimeoutMillis = 15_000L
    }
}
