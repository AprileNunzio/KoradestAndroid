package com.nunziotech.koradest.module.scoring.legalstatus

import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.module.scoring.ServicePeriod
import com.nunziotech.koradest.module.scoring.mobility.MobilityKind
import java.time.LocalDate

data class ServiceOverlap(
    val first: ServicePeriod,
    val second: ServicePeriod,
    val from: LocalDate,
    val to: LocalDate,
)

object ServiceOverlapDetector {

    fun detect(services: List<ServicePeriod>): List<ServiceOverlap> {
        val sorted = services.filter { it.isClassified }.sortedBy { it.start }
        val result = mutableListOf<ServiceOverlap>()
        for (i in sorted.indices) {
            for (j in i + 1 until sorted.size) {
                val a = sorted[i]
                val b = sorted[j]
                if (b.start.isAfter(a.end)) continue
                if (isLegitimateArt70(a, b) || isPartTimeCompletion(a, b) || isMobility(a, b)) continue
                result += ServiceOverlap(a, b, maxOf(a.start, b.start), minOf(a.end, b.end))
            }
        }
        return result
    }

    private fun isLegitimateArt70(a: ServicePeriod, b: ServicePeriod): Boolean {
        val aPermanent = LegalStatusResolver.inferContractType(a) == ContractType.PERMANENT
        val bPermanent = LegalStatusResolver.inferContractType(b) == ContractType.PERMANENT
        return aPermanent != bPermanent && a.role != b.role
    }

    private fun isPartTimeCompletion(a: ServicePeriod, b: ServicePeriod): Boolean =
        a.weeklyHours < a.fullHours && b.weeklyHours < b.fullHours &&
            a.weeklyHours + b.weeklyHours <= maxOf(a.fullHours, b.fullHours)

    private fun isMobility(a: ServicePeriod, b: ServicePeriod): Boolean =
        a.mobilityKind != MobilityKind.NONE || b.mobilityKind != MobilityKind.NONE
}
