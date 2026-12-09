package com.nunziotech.koradest.core.data

import com.nunziotech.koradest.core.domain.calc.SchoolRecords
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.ContractDetail
import com.nunziotech.koradest.core.model.InstallmentDetail
import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.PaymentDetail
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.SchoolPayrollRow
import com.nunziotech.koradest.core.network.NoipaApi
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull

internal data class PendingVerificationBatch(
    val payments: List<PaymentDetail>,
    val installmentDetails: List<InstallmentDetail>,
) {
    val updatedCount: Int get() = payments.size + installmentDetails.size
}

internal class NoipaPaymentSyncHelper(
    private val api: NoipaApi,
) {

    suspend fun fetchRecentOrderSummaries(
        rows: List<SchoolPayrollRow>,
        existing: List<PaymentDetail>,
        today: LocalDate,
        onChunkReady: suspend (List<PaymentDetail>) -> Unit = {},
    ): Outcome<List<PaymentDetail>> {
        val oldest = YearMonth.from(today).minusMonths(DetailMonths)
        val existingByRef = existing.associateBy { it.reference }
        val settled = existing
            .filter { detail -> !detail.isOutdated && detail.isSettledOn(today) }
            .map { it.reference }
            .toSet()
        val wanted = SchoolRecords.payments(rows)
            .filter { it.paidIn >= oldest }
            .mapNotNull { it.reference }
            .distinct()
            .filterNot { it in settled }
            .take(DetailBatch)
        if (wanted.isEmpty()) return Outcome.Success(emptyList())
        val collected = ArrayList<PaymentDetail>()
        var firstFailure: Outcome.Failure? = null
        for (chunk in wanted.chunked(OrderChunkSize)) {
            when (val outcome = api.paymentOrderSummaries(chunk)) {
                is Outcome.Failure -> {
                    if (outcome.error == AppError.Unauthorized) return outcome
                    if (firstFailure == null) firstFailure = outcome
                }
                is Outcome.Success -> {
                    val merged = outcome.value.map { incoming ->
                        mergeSummaryWithExisting(incoming, existingByRef[incoming.reference])
                    }
                    if (merged.isNotEmpty()) {
                        collected += merged
                        onChunkReady(merged)
                    }
                }
            }
        }
        val failed = firstFailure
        return if (collected.isEmpty() && failed != null) failed else Outcome.Success(collected)
    }

    suspend fun fetchPendingInstallmentDetails(
        rows: List<SchoolPayrollRow>,
        payments: List<PaymentDetail>,
        payslips: List<Payslip>,
        existingDetails: List<InstallmentDetail>,
        today: LocalDate,
        forceRefresh: Boolean = false,
    ): Outcome<List<InstallmentDetail>> {
        val existingKeys = existingDetails.map { it.periodKey }.toSet()
        val pending = SchoolRecords.evaluateInstallments(
            rows = rows,
            paymentDetails = payments,
            payslips = payslips,
            today = today,
            installmentDetails = existingDetails,
        ).filter { it.isPending }
            .sortedByDescending { it.period }
            .filter { report -> forceRefresh || SchoolRecords.periodKey(report.period) !in existingKeys }
            .take(PendingDetailBatch)
        if (pending.isEmpty()) return Outcome.Success(emptyList())
        val semaphore = Semaphore(InstallmentConcurrency)
        val results = coroutineScope {
            pending.map { report ->
                val periodKey = SchoolRecords.periodKey(report.period)
                val detailRef = report.entries.firstOrNull { it.detailRef.isNotEmpty() }?.detailRef.orEmpty()
                async {
                    semaphore.withPermit {
                        withTimeoutOrNull(SingleInstallmentTimeoutMillis) {
                            api.installmentDetail(periodKey, detailRef)
                        } ?: Outcome.Failure(AppError.Network)
                    }
                }
            }.awaitAll()
        }
        val unauthorized = results.filterIsInstance<Outcome.Failure>().firstOrNull { it.error == AppError.Unauthorized }
        if (unauthorized != null) return unauthorized
        return Outcome.Success(results.filterIsInstance<Outcome.Success<InstallmentDetail?>>().mapNotNull { it.value })
    }

    suspend fun fetchMissingContractDetails(
        rows: List<SchoolPayrollRow>,
        existingDetails: List<ContractDetail>,
    ): Outcome<List<ContractDetail>> {
        val existingIds = existingDetails.map { it.contractId }.toSet()
        val missingIds = SchoolRecords.contracts(rows)
            .sortedByDescending { it.start }
            .map { it.detailId }
            .filter { it.isNotBlank() && it !in existingIds }
            .distinct()
            .take(ContractPrefetchBatch)
        if (missingIds.isEmpty()) return Outcome.Success(emptyList())
        val semaphore = Semaphore(ContractConcurrency)
        val results = coroutineScope {
            missingIds.map { contractId ->
                async {
                    semaphore.withPermit {
                        withTimeoutOrNull(SingleContractTimeoutMillis) {
                            api.contractDetail(contractId)
                        } ?: Outcome.Failure(AppError.Network)
                    }
                }
            }.awaitAll()
        }
        val unauthorized = results.filterIsInstance<Outcome.Failure>().firstOrNull { it.error == AppError.Unauthorized }
        if (unauthorized != null) return unauthorized
        return Outcome.Success(results.filterIsInstance<Outcome.Success<ContractDetail?>>().mapNotNull { it.value })
    }

    suspend fun verifyPending(
        archive: NoipaArchive,
        payslips: List<Payslip>,
        today: LocalDate,
    ): Outcome<PendingVerificationBatch> {
        val existingByRef = archive.payments.associateBy { it.reference }
        val settled = archive.payments
            .filter { !it.isOutdated && it.isSettledOn(today) }
            .map { it.reference }
            .toSet()
        val pendingReports = SchoolRecords.evaluateInstallments(
            rows = archive.school,
            paymentDetails = archive.payments,
            payslips = payslips,
            today = today,
            installmentDetails = archive.installmentDetails,
        ).filter { it.isPending }
        val pendingRefs = pendingReports.flatMap { report ->
            report.linkedPayments.mapNotNull { it.reference } + report.entries.mapNotNull { it.reference }
        }
        val oldest = YearMonth.from(today).minusMonths(DetailMonths)
        val recentRefs = SchoolRecords.payments(archive.school)
            .filter { it.paidIn >= oldest }
            .mapNotNull { it.reference }
        val wantedRefs = (pendingRefs + recentRefs)
            .distinct()
            .filterNot { it in settled }
            .take(DetailBatch)

        val refreshedPayments = if (wantedRefs.isEmpty()) {
            emptyList()
        } else {
            when (val orderOutcome = api.paymentOrderSummaries(wantedRefs)) {
                is Outcome.Failure -> {
                    if (orderOutcome.error == AppError.Unauthorized) return orderOutcome
                    emptyList()
                }
                is Outcome.Success -> orderOutcome.value.map { incoming ->
                    mergeSummaryWithExisting(incoming, existingByRef[incoming.reference])
                }
            }
        }
        val mergedPayments = if (refreshedPayments.isEmpty()) {
            archive.payments
        } else {
            val updatedRefs = refreshedPayments.map { it.reference }.toSet()
            archive.payments.filterNot { it.reference in updatedRefs } + refreshedPayments
        }
        val refreshedInstallments = when (
            val detailOutcome = fetchPendingInstallmentDetails(
                rows = archive.school,
                payments = mergedPayments,
                payslips = payslips,
                existingDetails = archive.installmentDetails,
                today = today,
                forceRefresh = true,
            )
        ) {
            is Outcome.Failure -> {
                if (detailOutcome.error == AppError.Unauthorized) return detailOutcome
                emptyList()
            }
            is Outcome.Success -> detailOutcome.value
        }
        return Outcome.Success(PendingVerificationBatch(refreshedPayments, refreshedInstallments))
    }

    private fun mergeSummaryWithExisting(
        incoming: PaymentDetail,
        existing: PaymentDetail?,
    ): PaymentDetail {
        if (existing == null || existing.summaryOnly || !incoming.summaryOnly) return incoming
        return incoming.copy(
            method = existing.method.ifBlank { incoming.method },
            bank = existing.bank.ifBlank { incoming.bank },
            branch = existing.branch.ifBlank { incoming.branch },
            accountLastFour = existing.accountLastFour.ifBlank { incoming.accountLastFour },
            ibanPrefix = existing.ibanPrefix.ifBlank { incoming.ibanPrefix },
            abiCab = existing.abiCab.ifBlank { incoming.abiCab },
            latestMethod = existing.latestMethod.ifBlank { incoming.latestMethod },
            latestBank = existing.latestBank.ifBlank { incoming.latestBank },
            latestBranch = existing.latestBranch.ifBlank { incoming.latestBranch },
            latestAccountLastFour = existing.latestAccountLastFour.ifBlank { incoming.latestAccountLastFour },
            latestIbanPrefix = existing.latestIbanPrefix.ifBlank { incoming.latestIbanPrefix },
            latestAbiCab = existing.latestAbiCab.ifBlank { incoming.latestAbiCab },
            contracts = existing.contracts.ifEmpty { incoming.contracts },
            reductions = existing.reductions.ifEmpty { incoming.reductions },
            summaryOnly = false,
        )
    }

    suspend fun syncOlderSchoolYears(
        years: List<Int>,
        stepMillis: Long,
        onFlush: suspend (List<SchoolPayrollRow>, Set<Int>) -> Outcome<Unit>,
    ): Outcome<Boolean> {
        var consecutiveEmpty = 0
        var anyStored = false
        val pendingRows = ArrayList<SchoolPayrollRow>()
        val pendingYears = HashSet<Int>()
        var flushFailure: Outcome.Failure? = null

        suspend fun flush() {
            if (pendingYears.isEmpty()) return
            val rowsToSave = pendingRows.distinct()
            val yearsToSave = pendingYears.toSet()
            pendingRows.clear()
            pendingYears.clear()
            val stored = onFlush(rowsToSave, yearsToSave)
            if (stored is Outcome.Failure && flushFailure == null) {
                flushFailure = stored
            } else if (stored is Outcome.Success && rowsToSave.isNotEmpty()) {
                anyStored = true
            }
        }

        try {
            for (year in years) {
                val yearOutcome = withTimeoutOrNull(stepMillis) {
                    api.schoolHistory(listOf(year))
                } ?: Outcome.Failure(AppError.Network)
                if (yearOutcome is Outcome.Failure && yearOutcome.error == AppError.Unauthorized) {
                    return yearOutcome
                }
                if (yearOutcome is Outcome.Success) {
                    val rows = yearOutcome.value
                    pendingYears += year
                    if (rows.isNotEmpty()) {
                        pendingRows += rows
                        consecutiveEmpty = 0
                    } else {
                        consecutiveEmpty++
                    }
                    if (pendingYears.size >= HistoryFlushBatch) {
                        flush()
                        flushFailure?.let { return it }
                    }
                    if (consecutiveEmpty >= MaxConsecutiveEmptyYears) break
                }
            }
        } finally {
            kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
                flush()
            }
        }
        return flushFailure ?: Outcome.Success(anyStored)
    }

    private companion object {
        const val DetailMonths = 24L
        const val DetailBatch = 40
        const val OrderChunkSize = 8
        const val PendingDetailBatch = 6
        const val InstallmentConcurrency = 3
        const val SingleInstallmentTimeoutMillis = 15_000L
        const val ContractPrefetchBatch = 10
        const val ContractConcurrency = 2
        const val SingleContractTimeoutMillis = 12_000L
        const val MaxConsecutiveEmptyYears = 4
        const val HistoryFlushBatch = 3
    }
}
