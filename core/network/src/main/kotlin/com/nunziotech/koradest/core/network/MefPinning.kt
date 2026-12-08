package com.nunziotech.koradest.core.network

import okhttp3.CertificatePinner

object MefPinning {
    val PinnedHosts: List<String> = listOf("noipa.mef.gov.it", "accessnoipa.mef.gov.it")

    val SpkiSha256Pins: List<String> = listOf(
        "C5+lpZ7tcVwmwQIMcRtPbsQtWLABXhQzejna0wHFr8M=",
        "fk6IOKit1ild5647BH06ujSIq5XbCgqlbYl6ANhhi88=",
        "diGVwiVYbubAI3RW4hB9xU8e/CH2GnkuvVFZE8zmgzI=",
        "i7WTqTvh0OioIruIfFR4kMPnBqrS2rdiVPl/s2uC/CY=",
    )

    fun certificatePinner(): CertificatePinner =
        CertificatePinner.Builder().apply {
            val pins = SpkiSha256Pins.map { "sha256/$it" }.toTypedArray()
            PinnedHosts.forEach { add(it, *pins) }
        }.build()
}
