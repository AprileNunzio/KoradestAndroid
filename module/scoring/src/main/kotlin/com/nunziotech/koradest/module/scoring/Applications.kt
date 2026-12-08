@file:UseSerializers(LocalDateSerializer::class)

package com.nunziotech.koradest.module.scoring

import com.nunziotech.koradest.core.model.LocalDateSerializer
import com.nunziotech.koradest.module.scoring.decrees.DecreeId
import com.nunziotech.koradest.module.scoring.decrees.DecreeRegistry
import java.time.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers

enum class RankingType {
    THIRD_BAND_ATA,
    PERMANENT_24_MONTHS,
    GPS_TEACHERS,
    COMPETITION,
    OTHER,
}

enum class ApplicationStatus {
    SUBMITTED,
    DRAFT,
    RANKED,
    EXPIRED,
}

@Serializable
data class CareerApplication(
    val id: String,
    val rankingType: RankingType = RankingType.THIRD_BAND_ATA,
    val title: String,
    val periodLabel: String = "2024/2027",
    val province: String = "",
    val submittedOn: LocalDate? = null,
    val protocol: String = "",
    val profiles: Set<AtaProfile> = emptySet(),
    val accessTitleId: String? = null,
    val attachedTitleIds: Set<String> = emptySet(),
    val status: ApplicationStatus = ApplicationStatus.SUBMITTED,
    val notes: String = "",
    val decreeId: DecreeId? = null,
)

object CareerApplications {

    fun latestApplication(profile: ScoringProfile): CareerApplication? =
        profile.applications
            .withIndex()
            .maxWithOrNull(
                compareBy<IndexedValue<CareerApplication>> { it.value.submittedOn ?: LocalDate.MIN }
                    .thenBy { it.index },
            )?.value

    fun latestApplicationWithProfiles(profile: ScoringProfile): CareerApplication? =
        profile.applications
            .withIndex()
            .filter { it.value.profiles.isNotEmpty() }
            .maxWithOrNull(
                compareBy<IndexedValue<CareerApplication>> { it.value.submittedOn ?: LocalDate.MIN }
                    .thenBy { it.index },
            )?.value

    fun activeProfiles(profile: ScoringProfile): List<AtaProfile> {
        val declared = latestApplicationWithProfiles(profile)?.profiles.orEmpty()
        return if (declared.isEmpty()) {
            AtaProfile.entries
        } else {
            AtaProfile.entries.filter { it in declared }
        }
    }

    fun hasDeclaredProfiles(profile: ScoringProfile): Boolean =
        latestApplicationWithProfiles(profile) != null

    fun effectiveTarget(profile: ScoringProfile): AtaProfile {
        val active = activeProfiles(profile)
        return if (profile.target in active) profile.target else active.first()
    }

    fun latestForProfile(profile: ScoringProfile, target: AtaProfile): CareerApplication? =
        profile.applications
            .withIndex()
            .filter { target in it.value.profiles }
            .maxWithOrNull(
                compareBy<IndexedValue<CareerApplication>> { it.value.submittedOn ?: LocalDate.MIN }
                    .thenBy { it.index },
            )?.value

    fun activeDecreeForProfile(profile: ScoringProfile, target: AtaProfile): DecreeId {
        val latestThirdBand = profile.applications
            .withIndex()
            .filter { target in it.value.profiles && it.value.rankingType == RankingType.THIRD_BAND_ATA }
            .maxWithOrNull(
                compareBy<IndexedValue<CareerApplication>> { it.value.submittedOn ?: LocalDate.MIN }
                    .thenBy { it.index },
            )?.value
        val candidate = latestThirdBand?.let { DecreeRegistry.resolveForApplication(it) }
        return if (candidate != null && candidate.isThirdBand) candidate else DecreeId.LatestThirdBand
    }

    fun resolvedAccessTitle(profile: ScoringProfile, target: AtaProfile): Title? {
        val byId = profile.titles.associateBy { it.id }
        val appTitle = latestForProfile(profile, target)?.accessTitleId?.let { byId[it] }
        if (appTitle != null) return appTitle
        val anyAppTitle = profile.applications.firstNotNullOfOrNull { it.accessTitleId?.let(byId::get) }
        if (anyAppTitle != null) return anyAppTitle
        return profile.titles
            .filter { it.kind.isAcademic && it.parsedGradeFraction() != null }
            .maxByOrNull { ThirdBandEngine.gradeMilli(it.parsedGradeFraction()) }
    }

    fun resolvedAccessGrade(profile: ScoringProfile, target: AtaProfile): GradeFraction? {
        val fromTitle = resolvedAccessTitle(profile, target)?.parsedGradeFraction()
        return fromTitle ?: profile.grade
    }

    fun titlesUsedInApplications(profile: ScoringProfile): Set<String> =
        profile.applications.flatMap { app ->
            buildList {
                app.accessTitleId?.let(::add)
                addAll(app.attachedTitleIds)
            }
        }.toSet()
}
