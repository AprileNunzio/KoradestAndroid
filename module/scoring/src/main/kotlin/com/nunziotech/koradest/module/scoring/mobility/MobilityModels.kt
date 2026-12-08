package com.nunziotech.koradest.module.scoring.mobility

import com.nunziotech.koradest.module.scoring.AtaProfile
import java.time.LocalDate
import kotlinx.serialization.Serializable

/**
 * Evento di mobilità o stato particolare associato a un periodo di servizio scolastico.
 */
@Serializable
enum class MobilityKind {
    NONE,
    TRANSFER,
    PROVISIONAL_ASSIGNMENT,
    UTILIZATION,
    ART_70_SUBSTITUTION,
    ROLE_TRANSITION,
}

/**
 * Segmento temporale effettivo e disgiunto dopo la risoluzione di aspettative Art. 70
 * (ex Art. 59) e passaggi di ruolo.
 */
data class EffectiveServiceSegment(
    val sourcePeriodId: String,
    val role: AtaProfile?,
    val isTeaching: Boolean,
    val isPermanent: Boolean,
    val start: LocalDate,
    val end: LocalDate,
    val schoolName: String,
    val mobilityKind: MobilityKind,
    val keptTenureRole: AtaProfile? = null,
)

/**
 * Finestra di supplenza su altro profilo/ordine svolta in aspettativa Art. 70 (ex Art. 59)
 * con conservazione della titolarità sul profilo di ruolo [tenureRole].
 */
data class Art70Window(
    val tenureRole: AtaProfile?,
    val substitutionRole: AtaProfile?,
    val isTeachingSubstitution: Boolean,
    val start: LocalDate,
    val end: LocalDate,
    val summerReturnOn: LocalDate?,
)

/**
 * Passaggio di ruolo definitivo da un profilo precedente [fromRole] a un nuovo profilo [toRole].
 */
data class RoleTransition(
    val fromRole: AtaProfile?,
    val toRole: AtaProfile?,
    val effectiveDate: LocalDate,
)

data class MixedCareerTimeline(
    val segments: List<EffectiveServiceSegment>,
    val art70Windows: List<Art70Window>,
    val roleTransitions: List<RoleTransition>,
    val permanentRoles: Set<AtaProfile>,
)
