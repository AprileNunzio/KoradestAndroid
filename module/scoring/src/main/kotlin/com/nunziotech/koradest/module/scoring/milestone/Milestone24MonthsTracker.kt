package com.nunziotech.koradest.module.scoring.milestone

import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.module.scoring.AtaProfile
import com.nunziotech.koradest.module.scoring.CareerEngine
import com.nunziotech.koradest.module.scoring.Interval
import com.nunziotech.koradest.module.scoring.PermanentRequirement
import com.nunziotech.koradest.module.scoring.ScoringProfile
import com.nunziotech.koradest.module.scoring.legalstatus.LegalStatusResolver
import java.time.LocalDate

enum class Milestone24Status {
    /** L'utente ha già ottenuto il ruolo (tempo indeterminato) su questo profilo. */
    PERMANENT_ROLE,

    /** Maturati almeno 23 mesi e 16 giorni (706 giorni commerciali): accesso alla I fascia 24 mesi! */
    REACHED,

    /** Traguardo vicino (<= 90 giorni mancanti oppure raggiunto entro la fine del contratto in corso). */
    ALMOST_THERE,

    /** Servizio in accumulo verso i 24 mesi. */
    IN_PROGRESS,
}

data class Profile24MonthsMilestone(
    val profile: AtaProfile,
    val status: Milestone24Status,
    val requirement: PermanentRequirement,
) {
    val days: Int get() = requirement.days
    val requiredDays: Int get() = requirement.requiredDays
    val missingDays: Int get() = requirement.missingDays
    val progress: Float get() = requirement.progress
    val reachedOn: LocalDate? get() = requirement.reachedOn
}

/**
 * Monitora contemporaneamente la maturazione dei 24 mesi (706 giorni commerciali = 23 mesi e 16 giorni)
 * su ogni singolo profilo ATA in cui l'utente ha prestato servizio o presentato domanda.
 */
object Milestone24MonthsTracker {

    private const val AlmostThereThresholdDays = 90

    fun evaluateAll(
        input: ScoringProfile,
        today: LocalDate,
        unpaid: List<Interval> = emptyList(),
    ): List<Profile24MonthsMilestone> {
        val permanentRoles = input.services
            .filter {
                LegalStatusResolver.inferContractType(it) == ContractType.PERMANENT &&
                    !it.start.isAfter(today)
            }
            .mapNotNull { it.role }
            .toSet()

        val profilesWithServices = input.services.mapNotNull { it.role }.toSet()
        val profilesFromApps = input.applications.flatMap { it.profiles }.toSet()
        val candidateProfiles = (profilesWithServices + profilesFromApps)
            .filter { it != AtaProfile.SCHOOL_OPERATOR }
            .sortedBy { it.ordinal }

        return candidateProfiles.mapNotNull { profile ->
            val req = CareerEngine.requirement(profile, input, today, unpaid)
            if (req.days == 0 && req.daysWithPlanned == 0 && profile !in permanentRoles) {
                return@mapNotNull null
            }
            val status = when {
                profile in permanentRoles -> Milestone24Status.PERMANENT_ROLE
                req.reached -> Milestone24Status.REACHED
                req.daysWithPlanned >= req.requiredDays || req.missingDays <= AlmostThereThresholdDays ->
                    Milestone24Status.ALMOST_THERE
                else -> Milestone24Status.IN_PROGRESS
            }
            Profile24MonthsMilestone(
                profile = profile,
                status = status,
                requirement = req,
            )
        }.sortedWith(
            compareBy<Profile24MonthsMilestone> { statusPriority(it.status) }
                .thenByDescending { it.days },
        )
    }

    private fun statusPriority(status: Milestone24Status): Int = when (status) {
        Milestone24Status.REACHED -> 0
        Milestone24Status.ALMOST_THERE -> 1
        Milestone24Status.IN_PROGRESS -> 2
        Milestone24Status.PERMANENT_ROLE -> 3
    }
}
