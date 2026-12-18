package com.nunziotech.koradest.core.data

import com.nunziotech.koradest.core.database.dao.NoipaDao
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.TaxCertificate
import com.nunziotech.koradest.core.network.NoipaApi
import com.nunziotech.koradest.core.security.StreamingFileCipher
import java.io.File
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.yield
import kotlinx.coroutines.withTimeoutOrNull

internal class NoipaDocumentPrefetcher(
    private val api: NoipaApi,
    private val dao: NoipaDao,
    private val cipher: StreamingFileCipher,
    private val secureDirectory: File,
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher,
    private val initialDelayMillis: Long = DefaultInitialDelayMillis,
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

        data class PayslipMessageDoc(
            val payslip: Payslip,
            val messageId: String,
            override val file: File,
        ) : Target {
            override val associatedData: String = "payslip_message:${payslip.id}:$messageId"
        }

        data class CertificateDoc(
            val certificate: TaxCertificate,
            override val file: File,
        ) : Target {
            override val associatedData: String = "certificate:${certificate.id}"
        }
    }

    private val activeJob = AtomicReference<Job?>(null)

    fun startInBackground(
        payslips: List<Payslip>,
        certificates: List<TaxCertificate>,
    ): Job? {
        if (activeJob.get()?.isActive == true) return activeJob.get()
        val queue = buildPriorityQueue(payslips, certificates)
        val toEnrich = payslips.any { !it.hasBreakdown && PayslipFiles.file(secureDirectory, it.id).exists() } ||
            certificates.any { !it.hasReadAmounts && PayslipFiles.certificate(secureDirectory, it.id).exists() }
        if (queue.isEmpty() && !toEnrich) return null
        val job = scope.launch(ioDispatcher) {
            try {
                enrichStoredDocuments(payslips, certificates)
                prefetchQueue(queue)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
            } finally {
                activeJob.compareAndSet(coroutineContext[Job], null)
            }
        }
        val previous = activeJob.getAndSet(job)
        if (previous != null && previous.isActive) {
            previous.cancel()
        }
        return job
    }

    fun cancel() {
        activeJob.getAndSet(null)?.cancel()
    }

    private fun buildPriorityQueue(
        payslips: List<Payslip>,
        certificates: List<TaxCertificate>,
    ): List<Target> {
        val sortedPayslips = payslips
            .sortedByDescending { it.referenceMonth }
            .map { Target.PayslipDoc(it, PayslipFiles.file(secureDirectory, it.id)) }
            .filterNot { it.file.exists() }
        val sortedMessages = payslips
            .sortedByDescending { it.referenceMonth }
            .flatMap { payslip ->
                payslip.messageIds.map { messageId ->
                    Target.PayslipMessageDoc(payslip, messageId, PayslipFiles.message(secureDirectory, payslip.id, messageId))
                }
            }
            .filterNot { it.file.exists() }
        val sortedCertificates = certificates
            .sortedByDescending { it.taxYear }
            .map { Target.CertificateDoc(it, PayslipFiles.certificate(secureDirectory, it.id)) }
            .filterNot { it.file.exists() }

        val topPayslips = sortedPayslips.take(PriorityPayslips)
        val topMessages = sortedMessages.take(PriorityMessages)
        val topCertificates = sortedCertificates.take(PriorityCertificates)
        val restPayslips = sortedPayslips.drop(PriorityPayslips)
        val restMessages = sortedMessages.drop(PriorityMessages)
        val restCertificates = sortedCertificates.drop(PriorityCertificates)
        return topPayslips + topMessages + topCertificates + restPayslips + restMessages + restCertificates
    }

    private suspend fun enrichStoredDocuments(payslips: List<Payslip>, certificates: List<TaxCertificate>) {
        payslips.filter { !it.hasBreakdown }.forEach { payslip ->
            val file = PayslipFiles.file(secureDirectory, payslip.id)
            val pdf = readStored(file, "payslip:${payslip.id}") ?: return@forEach
            enrichSafely { DocumentEnrichment.payslip(dao, payslip, pdf) }
        }
        certificates.filter { !it.hasReadAmounts }.forEach { certificate ->
            val file = PayslipFiles.certificate(secureDirectory, certificate.id)
            val pdf = readStored(file, "certificate:${certificate.id}") ?: return@forEach
            enrichSafely { DocumentEnrichment.certificate(dao, certificate, pdf) }
        }
    }

    private suspend fun readStored(file: File, associatedData: String): ByteArray? {
        if (!file.exists()) return null
        yield()
        return (guardedStorage { cipher.readDecrypted(file, associatedData) } as? Outcome.Success)?.value
    }

    private inline fun enrichSafely(block: () -> Unit) {
        try {
            block()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    private suspend fun prefetchQueue(queue: List<Target>) {
        if (initialDelayMillis > 0L) delay(initialDelayMillis)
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
                is Target.PayslipDoc -> api.payslipPdfForYear(target.payslip.id, target.payslip.referenceMonth.year)
                is Target.PayslipMessageDoc -> api.payslipMessagePdf(
                    target.payslip.id,
                    target.messageId,
                    target.payslip.referenceMonth.year,
                )
                is Target.CertificateDoc -> api.certificatePdf(target.certificate.id)
            }
        } ?: return Outcome.Failure(AppError.Network)
        return when (downloaded) {
            is Outcome.Failure -> downloaded
            is Outcome.Success -> guardedStorage {
                cipher.encrypt(downloaded.value.inputStream(), target.file, target.associatedData)
                when (target) {
                    is Target.PayslipDoc -> {
                        dao.setPdfStored(target.payslip.id, true)
                        DocumentEnrichment.payslip(dao, target.payslip, downloaded.value)
                    }
                    is Target.CertificateDoc -> DocumentEnrichment.certificate(dao, target.certificate, downloaded.value)
                    is Target.PayslipMessageDoc -> Unit
                }
            }
        }
    }

    companion object {
        const val PriorityPayslips = 3
        const val PriorityMessages = 3
        const val PriorityCertificates = 2
        const val Concurrency = 2
        const val ChunkSize = 4
        const val MaxConsecutiveFailures = 4
        const val DefaultInitialDelayMillis = 1_500L
        const val PerDocumentTimeoutMillis = 25_000L
    }
}
