package com.nunziotech.koradest.core.data

import com.nunziotech.koradest.core.model.TaxCertificate
import com.nunziotech.koradest.core.payslip.ParsedCertificate

internal object CertificateEnricher {

    fun enrich(certificate: TaxCertificate, parsed: ParsedCertificate?): TaxCertificate? {
        if (parsed == null || parsed.taxYear != certificate.taxYear) return null
        return certificate.copy(
            employmentIncomeCents = parsed.employmentIncomeCents,
            irpefWithheldCents = parsed.irpefWithheldCents,
            regionalSurtaxCents = parsed.regionalSurtaxCents,
            municipalSurtaxCents = parsed.municipalSurtaxCents,
            municipalAdvanceCents = parsed.municipalAdvanceCents,
            integrativeTreatmentCents = parsed.integrativeTreatmentCents,
        )
    }
}
