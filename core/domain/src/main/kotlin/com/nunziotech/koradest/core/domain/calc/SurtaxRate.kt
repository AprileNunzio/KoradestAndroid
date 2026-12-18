package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.TaxCertificate

object SurtaxRate {

    private const val MaxPlausibleRate = 0.05

    fun effective(certificates: List<TaxCertificate>): Double? {
        val latest = certificates
            .filter { it.employmentIncomeCents > 0L && it.regionalSurtaxCents + it.municipalSurtaxCents > 0L }
            .maxByOrNull { it.taxYear }
            ?: return null
        val rate = (latest.regionalSurtaxCents + latest.municipalSurtaxCents).toDouble() / latest.employmentIncomeCents
        return rate.takeIf { it in 0.0..MaxPlausibleRate }
    }
}
