package com.nunziotech.koradest.module.scoring.cross

import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.module.scoring.AtaProfile
import com.nunziotech.koradest.module.scoring.CareerApplications
import com.nunziotech.koradest.module.scoring.CareerEngine
import com.nunziotech.koradest.module.scoring.Interval
import com.nunziotech.koradest.module.scoring.SchoolSector
import com.nunziotech.koradest.module.scoring.ScoringProfile
import com.nunziotech.koradest.module.scoring.ServiceKind
import com.nunziotech.koradest.module.scoring.ServicePeriod
import com.nunziotech.koradest.module.scoring.TeacherScoring
import com.nunziotech.koradest.module.scoring.TeacherScoringSummary
import com.nunziotech.koradest.module.scoring.ThirdBandEngine
import com.nunziotech.koradest.module.scoring.ThirdBandResult
import com.nunziotech.koradest.module.scoring.decrees.DecreeId
import com.nunziotech.koradest.module.scoring.decrees.DecreeRegistry
import com.nunziotech.koradest.module.scoring.legalstatus.LegalStatusResolver
import com.nunziotech.koradest.module.scoring.milestone.Milestone24MonthsTracker
import com.nunziotech.koradest.module.scoring.milestone.Profile24MonthsMilestone
import java.time.LocalDate

/**
 * Conversione di un singolo [ServicePeriod] verso ciascun profilo ATA e verso GPS Docenti.
 */
data class ServiceCrossValue(
    val period: ServicePeriod,
    val ataPointsByProfileMilli: Map<AtaProfile, Int>,
    val gpsSpecificMilli: Int,
    val gpsAspecificMilli: Int,
)

/**
 * Risultato completo del calcolo incrociato ATA / Docenti sull'intera carriera dell'utente.
 */
data class CrossRoleReport(
    val ataResults: Map<AtaProfile, ThirdBandResult>,
    val teacherSummary: TeacherScoringSummary,
    val milestones24Months: List<Profile24MonthsMilestone>,
)

/**
 * Risultato della simulazione "Cosa succede se accetto questa supplenza?" (What-If).
 */
data class SubstitutionSimulation(
    val candidate: ServicePeriod,
    val triggersArt70Leave: Boolean,
    val returnsToTenureOn: LocalDate?,
    val effectiveContract: ContractType,
    val scoreDeltaByProfileMilli: Map<AtaProfile, Int>,
    val target24MonthsBeforeDays: Int?,
    val target24MonthsAfterDays: Int?,
    val reaches24MonthsWithContract: Boolean,
    val gpsSpecificDeltaMilli: Int,
)

/**
 * Motore di calcolo incrociato ATA <-> Docenti e simulatore di scelte di carriera.
 *
 * Consente di valutare lo stesso storico di servizi (ATA multi-profilo, Docente, PA)
 * applicando i coefficienti di conversione corretti per ciascuna graduatoria e simulando
 * l'impatto di una nuova supplenza (inclusa l'aspettativa ex art. 70 CCNL) su punteggi,
 * traguardo 24 mesi e stato giuridico.
 */
object CrossRoleScoringEngine {

    fun evaluateCareer(
        input: ScoringProfile,
        asOf: LocalDate,
        unpaid: List<Interval> = emptyList(),
        profiles: List<AtaProfile> = CareerApplications.activeProfiles(input),
    ): CrossRoleReport {
        val ataResults = profiles.associateWith { profile ->
            CareerEngine.score(profile, input, asOf, unpaid)
        }
        val teacher = TeacherScoring.evaluate(input.services, asOf)
        val milestones = Milestone24MonthsTracker.evaluateAll(input, asOf, unpaid)
        return CrossRoleReport(
            ataResults = ataResults,
            teacherSummary = teacher,
            milestones24Months = milestones,
        )
    }

    /**
     * Spiega quanto vale un singolo [period] (es. una supplenza da Docente o da AT)
     * in termini di punteggio su ciascun profilo ATA e nelle GPS Docenti.
     */
    fun evaluateSingleService(
        period: ServicePeriod,
        profiles: List<AtaProfile> = AtaProfile.entries,
        decreeId: DecreeId = DecreeId.LatestThirdBand,
    ): ServiceCrossValue {
        val table = DecreeRegistry.table(decreeId)
        val ataByProfile = profiles.associateWith { target ->
            val mappedKind = when {
                period.kind == ServiceKind.STATE_ADMINISTRATION -> ServiceKind.STATE_ADMINISTRATION
                period.role == target -> ServiceKind.PROFILE_SPECIFIC
                else -> ServiceKind.OTHER_SCHOOL
            }
            val singleInput = ScoringProfile(
                services = listOf(period.copy(kind = mappedKind)),
            )
            if (target in table.supportedProfiles) {
                ThirdBandEngine.evaluate(target, singleInput, decreeId).serviceMilli
            } else {
                0
            }
        }
        val teacherEval = TeacherScoring.evaluate(listOf(period))
        return ServiceCrossValue(
            period = period,
            ataPointsByProfileMilli = ataByProfile,
            gpsSpecificMilli = teacherEval.specificTotalMilli,
            gpsAspecificMilli = teacherEval.aspecificTotalMilli,
        )
    }

    /**
     * Simula l'accettazione di una supplenza [candidate] sulla carriera attuale [base],
     * calcolando delta punteggi su tutti i profili attivi, avanzamento 24 mesi,
     * eventuale attivazione dell'aspettativa Art. 70 e rientro estivo sul ruolo.
     */
    fun simulateSubstitution(
        base: ScoringProfile,
        candidate: ServicePeriod,
        unpaid: List<Interval> = emptyList(),
        profiles: List<AtaProfile> = (CareerApplications.activeProfiles(base) + listOfNotNull(candidate.role)).distinct(),
    ): SubstitutionSimulation {
        val merged = base.copy(services = base.services + candidate)
        val evaluationDate = candidate.end

        val statusDuringCandidate = LegalStatusResolver.resolve(merged.services, candidate.start)
        val deltas = profiles.associateWith { profile ->
            val before = CareerEngine.score(profile, base, evaluationDate, unpaid).totalMilli
            val after = CareerEngine.score(profile, merged, evaluationDate, unpaid).totalMilli
            after - before
        }

        val targetRole = candidate.role
        val before24 = targetRole?.let { CareerEngine.requirementDays(it, base, evaluationDate, unpaid) }
        val after24 = targetRole?.let { CareerEngine.requirementDays(it, merged, evaluationDate, unpaid) }
        val reaches24 = before24 != null && after24 != null &&
            before24 < CareerEngine.RequiredDays &&
            after24 >= CareerEngine.RequiredDays

        val gpsBefore = TeacherScoring.evaluate(base.services, evaluationDate).specificTotalMilli
        val gpsAfter = TeacherScoring.evaluate(merged.services, evaluationDate).specificTotalMilli

        return SubstitutionSimulation(
            candidate = candidate,
            triggersArt70Leave = statusDuringCandidate?.isArt70Leave == true,
            returnsToTenureOn = statusDuringCandidate?.returnsToTenureOn,
            effectiveContract = statusDuringCandidate?.effectiveContract ?: LegalStatusResolver.inferContractType(candidate),
            scoreDeltaByProfileMilli = deltas,
            target24MonthsBeforeDays = before24,
            target24MonthsAfterDays = after24,
            reaches24MonthsWithContract = reaches24,
            gpsSpecificDeltaMilli = gpsAfter - gpsBefore,
        )
    }
}
