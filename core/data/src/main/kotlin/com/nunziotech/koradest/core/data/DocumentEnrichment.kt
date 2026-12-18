package com.nunziotech.koradest.core.data

import com.nunziotech.koradest.core.database.dao.NoipaDao
import com.nunziotech.koradest.core.database.toEntity
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.TaxCertificate
import com.nunziotech.koradest.core.payslip.CertificateReader
import com.nunziotech.koradest.core.payslip.PayslipReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal object DocumentEnrichment {

    suspend fun payslip(dao: NoipaDao, payslip: Payslip, pdf: ByteArray) {
        if (payslip.hasBreakdown) return
        val enriched = withContext(Dispatchers.Default) {
            PayslipBreakdownMapper.enrich(payslip, PayslipReader.read(pdf))
        } ?: return
        dao.applyBreakdown(enriched.toEntity())
    }

    suspend fun certificate(dao: NoipaDao, certificate: TaxCertificate, pdf: ByteArray) {
        if (certificate.hasReadAmounts) return
        val enriched = withContext(Dispatchers.Default) {
            CertificateEnricher.enrich(certificate, CertificateReader.read(pdf))
        } ?: return
        dao.upsertCertificates(listOf(enriched.toEntity()))
    }
}
