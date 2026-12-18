package com.nunziotech.koradest.module.scoring.mobility

import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.module.scoring.AtaProfile
import com.nunziotech.koradest.module.scoring.CareerEngine
import com.nunziotech.koradest.module.scoring.Interval
import com.nunziotech.koradest.module.scoring.ServiceKind
import com.nunziotech.koradest.module.scoring.ServicePeriod
import com.nunziotech.koradest.module.scoring.legalstatus.LegalStatusResolver
import java.time.LocalDate

object MixedCareerTimelineEngine {

    fun build(
        services: List<ServicePeriod>,
        asOf: LocalDate = LocalDate.MAX,
        unpaid: List<Interval> = emptyList(),
    ): MixedCareerTimeline {
        val valid = services
            .filterNot { it.end.isBefore(it.start) || it.start.isAfter(asOf) }
            .sortedWith(compareBy({ it.start }, { it.end }))
        if (valid.isEmpty()) {
            return MixedCareerTimeline(emptyList(), emptyList(), emptyList(), emptySet())
        }

        val permanentPeriods = valid.filter { LegalStatusResolver.inferContractType(it) == ContractType.PERMANENT }
        val nonPermanentPeriods = valid.filter { LegalStatusResolver.inferContractType(it) != ContractType.PERMANENT }

        val transitions = mutableListOf<RoleTransition>()
        val permanentEndById = mutableMapOf<String, LocalDate>()
        var previousTenure: ServicePeriod? = null

        for (i in permanentPeriods.indices) {
            val current = permanentPeriods[i]
            val nextDifferentRole = permanentPeriods
                .drop(i + 1)
                .firstOrNull { !sameTrack(it, current) && it.start.isAfter(current.start) }

            val effectiveEnd = minOf(
                current.end,
                asOf,
                nextDifferentRole?.start?.minusDays(1) ?: LocalDate.MAX,
            )
            permanentEndById[current.id] = effectiveEnd

            if (previousTenure != null && !sameTrack(previousTenure, current)) {
                transitions += RoleTransition(
                    fromRole = previousTenure.role,
                    toRole = current.role,
                    effectiveDate = current.start,
                )
            }
            if (previousTenure == null || !sameTrack(previousTenure, current)) {
                previousTenure = current
            }
        }

        val art70Windows = mutableListOf<Art70Window>()
        val suspensionByPermanentId = mutableMapOf<String, MutableList<Interval>>()
        val keptTenureBySubId = mutableMapOf<String, AtaProfile?>()

        for (sub in nonPermanentPeriods) {
            val subEnd = minOf(sub.end, asOf)
            val overlappingTenure = permanentPeriods.firstOrNull { perm ->
                val permEnd = permanentEndById[perm.id] ?: return@firstOrNull false
                !sameTrack(perm, sub) &&
                    !sub.start.isAfter(permEnd) &&
                    !subEnd.isBefore(perm.start)
            }
            if (overlappingTenure != null) {
                val permEnd = permanentEndById[overlappingTenure.id]!!
                val overlapStart = maxOf(sub.start, overlappingTenure.start)
                val overlapEnd = minOf(subEnd, permEnd)
                suspensionByPermanentId.getOrPut(overlappingTenure.id) { mutableListOf() }
                    .add(overlapStart..overlapEnd)
                keptTenureBySubId[sub.id] = overlappingTenure.role
                val summerReturn = if (sub.end.isBefore(permEnd)) sub.end.plusDays(1) else null
                art70Windows += Art70Window(
                    tenureRole = overlappingTenure.role,
                    substitutionRole = sub.role,
                    isTeachingSubstitution = sub.role == null && sub.kind == ServiceKind.OTHER_SCHOOL,
                    start = overlapStart,
                    end = overlapEnd,
                    summerReturnOn = summerReturn,
                )
            }
        }

        val segments = mutableListOf<EffectiveServiceSegment>()
        for (perm in permanentPeriods) {
            val permEnd = permanentEndById[perm.id] ?: continue
            if (permEnd.isBefore(perm.start)) continue
            val gaps = unpaid + suspensionByPermanentId[perm.id].orEmpty()
            for (piece in CareerEngine.pieces(perm.start, permEnd, gaps)) {
                segments += EffectiveServiceSegment(
                    sourcePeriodId = perm.id,
                    role = perm.role,
                    isTeaching = perm.role == null && perm.kind == ServiceKind.OTHER_SCHOOL,
                    isPermanent = true,
                    start = piece.start,
                    end = piece.endInclusive,
                    schoolName = perm.schoolName,
                    mobilityKind = perm.mobilityKind,
                )
            }
        }

        for (sub in nonPermanentPeriods) {
            val subEnd = minOf(sub.end, asOf)
            if (subEnd.isBefore(sub.start)) continue
            val kept = keptTenureBySubId[sub.id]
            val mobility = if (kept != null && sub.mobilityKind == MobilityKind.NONE) {
                MobilityKind.ART_70_SUBSTITUTION
            } else {
                sub.mobilityKind
            }
            for (piece in CareerEngine.pieces(sub.start, subEnd, unpaid)) {
                segments += EffectiveServiceSegment(
                    sourcePeriodId = sub.id,
                    role = sub.role,
                    isTeaching = sub.role == null && sub.kind == ServiceKind.OTHER_SCHOOL,
                    isPermanent = false,
                    start = piece.start,
                    end = piece.endInclusive,
                    schoolName = sub.schoolName,
                    mobilityKind = mobility,
                    keptTenureRole = kept,
                )
            }
        }

        return MixedCareerTimeline(
            segments = segments.sortedWith(compareBy({ it.start }, { it.end })),
            art70Windows = art70Windows.sortedBy { it.start },
            roleTransitions = transitions.sortedBy { it.effectiveDate },
            permanentRoles = permanentPeriods.mapNotNull { it.role }.toSet(),
        )
    }

    private fun sameTrack(a: ServicePeriod, b: ServicePeriod): Boolean =
        a.role == b.role && (a.kind == ServiceKind.STATE_ADMINISTRATION) == (b.kind == ServiceKind.STATE_ADMINISTRATION)
}
