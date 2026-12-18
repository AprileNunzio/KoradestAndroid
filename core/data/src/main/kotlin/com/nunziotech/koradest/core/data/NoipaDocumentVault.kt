package com.nunziotech.koradest.core.data

import com.nunziotech.koradest.core.database.dao.NoipaDao
import com.nunziotech.koradest.core.database.toEntity
import com.nunziotech.koradest.core.domain.repository.AuditRepository
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.AuditAction
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.PaymentSelfDeclaration
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.TaxCertificate
import com.nunziotech.koradest.core.network.NoipaApi
import com.nunziotech.koradest.core.payslip.PayslipReader
import com.nunziotech.koradest.core.security.StreamingFileCipher
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class NoipaDocumentVault(
    private val api: NoipaApi,
    private val dao: NoipaDao,
    private val cipher: StreamingFileCipher,
    private val secureDirectory: File,
    private val audit: AuditRepository,
    private val onUnauthorized: suspend () -> Unit,
) {

    suspend fun certificatePdf(certificate: TaxCertificate): Outcome<ByteArray> = withContext(Dispatchers.IO) {
        cachedPdf(
            file = PayslipFiles.certificate(secureDirectory, certificate.id),
            associatedData = "certificate:${certificate.id}",
            subject = certificate.id,
            download = { api.certificatePdf(certificate.id) },
        )
    }

    suspend fun payslipPdf(payslip: Payslip): Outcome<ByteArray> = withContext(Dispatchers.IO) {
        val outcome = cachedPdf(
            file = PayslipFiles.file(secureDirectory, payslip.id),
            associatedData = "payslip:${payslip.id}",
            subject = payslip.id,
            download = { api.payslipPdfForYear(payslip.id, payslip.referenceMonth.year) },
            stored = { dao.setPdfStored(payslip.id, true) },
        )
        if (outcome is Outcome.Success && !payslip.hasBreakdown) storeBreakdown(payslip, outcome.value)
        outcome
    }

    private suspend fun storeBreakdown(payslip: Payslip, pdf: ByteArray) {
        val enriched = withContext(Dispatchers.Default) {
            PayslipBreakdownMapper.enrich(payslip, PayslipReader.read(pdf))
        } ?: return
        dao.applyBreakdown(enriched.toEntity())
    }

    suspend fun payslipMessagePdf(payslip: Payslip, messageId: String): Outcome<ByteArray> = withContext(Dispatchers.IO) {
        cachedPdf(
            file = PayslipFiles.message(secureDirectory, payslip.id, messageId),
            associatedData = "payslip_message:${payslip.id}:$messageId",
            subject = "${payslip.id}:$messageId",
            download = { api.payslipMessagePdf(payslip.id, messageId, payslip.referenceMonth.year) },
        )
    }

    suspend fun selfDeclarationPdf(declaration: PaymentSelfDeclaration): Outcome<ByteArray> = withContext(Dispatchers.IO) {
        cachedPdf(
            file = PayslipFiles.selfDeclaration(secureDirectory, declaration.id),
            associatedData = "self_declaration:${declaration.id}",
            subject = "self_declaration:${declaration.id}",
            download = { api.paymentSelfDeclarationPdf(declaration.id) },
        )
    }

    private suspend fun cachedPdf(
        file: File,
        associatedData: String,
        subject: String,
        download: suspend () -> Outcome<ByteArray>,
        stored: suspend () -> Unit = {},
    ): Outcome<ByteArray> {
        if (file.exists()) {
            val cached = guardedStorage { cipher.readDecrypted(file, associatedData) }
            if (cached is Outcome.Success) {
                audit.record(AuditAction.PAYSLIP_PDF_OPENED, subject)
                return cached
            }
            file.delete()
        }
        return when (val downloaded = download()) {
            is Outcome.Failure -> {
                if (downloaded.error == AppError.Unauthorized) onUnauthorized()
                downloaded
            }
            is Outcome.Success -> {
                val saved = guardedStorage {
                    cipher.encrypt(downloaded.value.inputStream(), file, associatedData)
                    stored()
                }
                if (saved is Outcome.Failure) {
                    saved
                } else {
                    audit.record(AuditAction.PAYSLIP_PDF_OPENED, subject)
                    downloaded
                }
            }
        }
    }
}
