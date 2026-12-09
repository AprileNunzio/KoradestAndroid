package com.nunziotech.koradest.core.data

import com.nunziotech.koradest.core.database.dao.NoipaDao
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.TaxCertificate
import com.nunziotech.koradest.core.network.NoipaApi
import com.nunziotech.koradest.core.security.StreamingFileCipher
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull

internal class NoipaDocumentPrefetcher(
    private val api: NoipaApi,
    private val dao: NoipaDao,
    private val cipher: StreamingFileCipher,
    private val secureDirectory: File,
) {

    private sealed interface Target {
        val file: File
        val associatedData: String

        data class PayslipDoc(
            val payslip: Payslip,
            override val file: File,
        ) : Target {
            override val associatedData: String = "payslip:${payslip.id}"
        }

        data class CertificateDoc(
            val certificate: TaxCertificate,
            override val file: File,
        ) : Target {
            override val associatedData: String = "certificate:${certificate.id}"
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeJob: Job? = null

    fun startInBackground(
        payslips: List<Payslip>,
        certificates: List<TaxCertificate>,
    ) {
        if (activeJob?.isActive == true) return
        val queue = buildPriorityQueue(payslips, certificates)
        if (queue.isEmpty()) return
        activeJob = scope.launch {
            prefetchQueue(queue)
        }
    }

    fun cancel() {
        activeJob?.cancel()
        activeJob = null
    }

    private fun buildPriorityQueue(
        payslips: List<Payslip>,
        certificates: List<TaxCertificate>,
    ): List<Target> {
        val sortedPayslips = payslips
            .sortedByDescending { it.referenceMonth }
            .map { Target.PayslipDoc(it, PayslipFiles.file(secureDirectory, it.id)) }
            .filterNot { it.file.exists() }
        val sortedCertificates = certificates
            .sortedByDescending { it.taxYear }
            .map { Target.CertificateDoc(it, PayslipFiles.certificate(secureDirectory, it.id)) }
            .filterNot { it.file.exists() }

        val topPayslips = sortedPayslips.take(PriorityPayslips)
        val topCertificates = sortedCertificates.take(PriorityCertificates)
        val restPayslips = sortedPayslips.drop(PriorityPayslips)
        val restCertificates = sortedCertificates.drop(PriorityCertificates)
        return topPayslips + topCertificates + restPayslips + restCertificates
    }

    private suspend fun prefetchQueue(queue: List<Target>) {
        kotlinx.coroutines.delay(InitialDelayMillis)
        val semaphore = Semaphore(Concurrency)
        var consecutiveFailures = 0
        for (chunk in queue.chunked(ChunkSize)) {
            val outcomes = coroutineScope {
                chunk.map { target ->
                    async {
                        semaphore.withPermit {
                            fetchAndEncrypt(target)
                        }
                    }
                }.awaitAll()
            }
            if (outcomes.any { it is Outcome.Failure && it.error == AppError.Unauthorized }) return
            val allFailed = outcomes.all { it is Outcome.Failure }
            if (allFailed) {
                consecutiveFailures += outcomes.size
                if (consecutiveFailures >= MaxConsecutiveFailures) return
            } else {
                consecutiveFailures = 0
            }
        }
    }

    private suspend fun fetchAndEncrypt(target: Target): Outcome<Unit> {
        if (target.file.exists()) return Outcome.Success(Unit)
        val downloaded = withTimeoutOrNull(PerDocumentTimeoutMillis) {
            when (target) {
                is Target.PayslipDoc -> api.payslipPdf(target.payslip.id)
                is Target.CertificateDoc -> api.certificatePdf(target.certificate.id)
            }
        } ?: return Outcome.Failure(AppError.Network)
        return when (downloaded) {
            is Outcome.Failure -> downloaded
            is Outcome.Success -> guardedStorage {
                cipher.encrypt(downloaded.value.inputStream(), target.file, target.associatedData)
                if (target is Target.PayslipDoc) {
                    dao.setPdfStored(target.payslip.id, true)
                }
            }
        }
    }

    private companion object {
        const val PriorityPayslips = 3
        const val PriorityCertificates = 2
        const val Concurrency = 2
        const val ChunkSize = 4
        const val MaxConsecutiveFailures = 4
        const val InitialDelayMillis = 1_500L
        const val PerDocumentTimeoutMillis = 25_000L
    }
}
