package com.nunziotech.koradest.core.network

import okhttp3.CertificatePinner

object MefPinning {
    const val ApexDomain = "mef.gov.it"
    const val SubdomainPattern = "*.mef.gov.it"

    val SpkiSha256Pins: List<String> = listOf(
        "C5+lpZ7tcVwmwQIMcRtPbsQtWLABXhQzejna0wHFr8M=",
        "fk6IOKit1ild5647BH06ujSIq5XbCgqlbYl6ANhhi88=",
        "diGVwiVYbubAI3RW4hB9xU8e/CH2GnkuvVFZE8zmgzI=",
    )

    fun certificatePinner(): CertificatePinner =
        CertificatePinner.Builder().apply {
            val pins = SpkiSha256Pins.map { "sha256/$it" }.toTypedArray()
            add(SubdomainPattern, *pins)
            add(ApexDomain, *pins)
        }.build()
}
