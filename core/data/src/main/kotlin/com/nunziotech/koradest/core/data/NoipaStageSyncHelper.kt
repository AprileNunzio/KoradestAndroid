package com.nunziotech.koradest.core.data

import com.nunziotech.koradest.core.database.dao.NoipaDao
import com.nunziotech.koradest.core.database.toEntity
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.getOrNull
import com.nunziotech.koradest.core.network.NoipaApi
import java.time.Clock
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull

internal data class Stage4Result(
    val outcomes: List<Outcome<*>>,
    val unauthorized: Boolean,
)

internal class NoipaStageSyncHelper(
    private val api: NoipaApi,
    private val dao: NoipaDao,
    private val archive: NoipaArchiveStore,
    private val clock: Clock,
    private val payslipHistoryHelper: NoipaPayslipHistoryHelper,
    private val extrasSyncHelper: NoipaExtrasSyncHelper,
) {

    suspend fun syncDocumentsAndExtras(
        initialPayslips: List<Payslip>,
        stepMillis: Long,
    ): Stage4Result = coroutineScope {
        val certJob = async {
            bounded(stepMillis) { api.certificates() }.also { res ->
                res.getOrNull()?.takeIf { it.isNotEmpty() }?.let { list ->
                    guardedStorage { dao.upsertCertificates(list.map { it.toEntity() }) }
                }
            }
        }
        val recordsJob = async {
            bounded(stepMillis) { api.personalRecords() }.also { res ->
                res.getOrNull()?.takeIf { it.isNotEmpty() }?.let { list ->
                    guardedStorage { archive.update { it.merged(newRecords = list, at = clock.instant()) } }
                }
            }
        }
        val salariesJob = async {
            bounded(stepMillis) { api.salaryHistory() }.also { res ->
                res.getOrNull()?.takeIf { it.isNotEmpty() }?.let { list ->
                    guardedStorage { archive.update { it.merged(newSalaries = list, at = clock.instant()) } }
                }
            }
        }
        val extraPayslipsJob = async {
            bounded(stepMillis) {
                payslipHistoryHelper.collectHistory(initialPayslips)
            }.also { res ->
                res.getOrNull()?.let { batch ->
                    if (batch.payslips.isNotEmpty()) {
                        guardedStorage { dao.upsertPayslips(batch.payslips.map { it.toEntity() }) }
                    }
                    if (batch.years.isNotEmpty()) {
                        guardedStorage {
                            archive.update { it.merged(newPayslipYears = batch.years, at = clock.instant()) }
                        }
                    }
                }
            }
        }
        val extrasJob = async {
            extrasSyncHelper.fetchAll(stepMillis).also { res ->
                res.getOrNull()?.takeIf { it.hasAny }?.let { batch ->
                    guardedStorage {
                        archive.update {
                            it.merged(
                                newSelfDeclarations = batch.selfDeclarations,
                                newAccountSecurity = batch.accountSecurity,
                                newSupportRequests = batch.supportRequests,
                                newSupportTaxonomy = batch.supportTaxonomy,
                                newNews = batch.news,
                                newFiscalYearInfo = batch.fiscalYearInfo,
                                newDelegations = batch.delegations,
                                newCollectingContracts = batch.collectingContracts,
                                at = clock.instant(),
                            )
                        }
                    }
                }
            }
        }
        val cert = certJob.await()
        val rec = recordsJob.await()
        val sal = salariesJob.await()
        val extra = extraPayslipsJob.await()
        val extras = extrasJob.await()
        val unauthorized = listOf(cert, extra, extras)
            .filterIsInstance<Outcome.Failure>()
            .any { it.error == AppError.Unauthorized }
        Stage4Result(outcomes = listOf(cert, rec, sal, extra), unauthorized = unauthorized)
    }

    private suspend fun <T> bounded(limitMillis: Long, request: suspend () -> Outcome<T>): Outcome<T> =
        withTimeoutOrNull(limitMillis) { request() } ?: Outcome.Failure(AppError.Network)
}
