package com.nunziotech.koradest.module.scoring.legalstatus

import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.module.scoring.ServicePeriod
import com.nunziotech.koradest.module.scoring.mobility.MobilityKind
import java.time.LocalDate

/** Coppia di servizi in conflitto con l'intervallo di sovrapposizione. */
data class ServiceOverlap(
    val first: ServicePeriod,
    val second: ServicePeriod,
    val from: LocalDate,
    val to: LocalDate,
)

/**
 * Rileva sovrapposizioni non ammesse tra servizi. È legittima solo la coesistenza tra un
 * contratto a tempo indeterminato e una supplenza su profilo diverso (art. 59 CCNL 2007 /
 * art. 70 CCNL 2019-21, mantenimento della titolarità): ogni altro incrocio è un errore di inserimento.
 */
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

    /** Spezzoni orari su più scuole (completamento) entro l'orario pieno del profilo. */
    private fun isPartTimeCompletion(a: ServicePeriod, b: ServicePeriod): Boolean =
        a.weeklyHours < a.fullHours && b.weeklyHours < b.fullHours &&
            a.weeklyHours + b.weeklyHours <= maxOf(a.fullHours, b.fullHours)

    /** Titolarità con trasferimento/assegnazione provvisoria registrata come periodo distinto. */
    private fun isMobility(a: ServicePeriod, b: ServicePeriod): Boolean =
        a.mobilityKind != MobilityKind.NONE || b.mobilityKind != MobilityKind.NONE
}
