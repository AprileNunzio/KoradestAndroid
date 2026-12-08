package com.nunziotech.koradest.module.scoring

import com.nunziotech.koradest.core.model.ContractType
import java.time.LocalDate

data class Track(val role: AtaProfile?, val publicAdministration: Boolean = false) {
    val teaching: Boolean get() = role == null && !publicAdministration
}

sealed interface PathItem {
    val date: LocalDate

    data class Started(override val date: LocalDate) : PathItem

    data class Stage(
        val track: Track,
        val permanent: Boolean,
        override val date: LocalDate,
        val end: LocalDate,
        val contracts: Int,
        val days: Int,
        val schools: List<String>,
        val keptTenure: Track?,
    ) : PathItem

    data class RequirementReached(val profile: AtaProfile, override val date: LocalDate) : PathItem

    data class Tenure(val track: Track, val previous: Track?, override val date: LocalDate) : PathItem

    data class TitleObtained(val title: Title) : PathItem {
        override val date: LocalDate get() = title.obtainedOn
    }
}

object CareerPath {

    private fun ServicePeriod.track(): Track =
        Track(role.takeIf { kind != ServiceKind.STATE_ADMINISTRATION }, kind == ServiceKind.STATE_ADMINISTRATION)

    private val ServicePeriod.permanent: Boolean get() = contract == ContractType.PERMANENT

    fun items(input: ScoringProfile, unpaid: List<Interval>): List<PathItem> {
        val services = input.services.sortedWith(compareBy({ it.start }, { it.end }))
        val first = services.firstOrNull()?.let { listOf(PathItem.Started(it.start)) }.orEmpty()
        val titles = input.titles.map(PathItem::TitleObtained)
        val all = first + stages(services, unpaid) + tenures(services) + requirements(input, unpaid) + titles
        return all.sortedWith(compareBy({ it.date }, ::order))
    }

    private fun order(item: PathItem): Int = when (item) {
        is PathItem.Started -> 0
        is PathItem.TitleObtained -> 1
        is PathItem.RequirementReached -> 2
        is PathItem.Tenure -> 3
        is PathItem.Stage -> 4
    }

    private fun stages(services: List<ServicePeriod>, unpaid: List<Interval>): List<PathItem.Stage> {
        val groups = ArrayList<MutableList<ServicePeriod>>()
        services.forEach { period ->
            val last = groups.lastOrNull()?.last()
            if (last != null && last.track() == period.track() && last.permanent == period.permanent) {
                groups.last() += period
            } else {
                groups += mutableListOf(period)
            }
        }
        return groups.map { group ->
            val head = group.first()
            val worked = CareerEngine.merge(group.flatMap { CareerEngine.pieces(it.start, it.end, unpaid) })
            val tenure = services.firstOrNull {
                it.permanent && it.track() != head.track() && !head.permanent && head.start in it.start..it.end
            }
            PathItem.Stage(
                track = head.track(),
                permanent = head.permanent,
                date = head.start,
                end = group.maxOf { it.end },
                contracts = group.size,
                days = worked.sumOf(CareerEngine::commercialDays),
                schools = group.map { it.schoolName }.filter { it.isNotBlank() }.distinct(),
                keptTenure = tenure?.track(),
            )
        }
    }

    private fun tenures(services: List<ServicePeriod>): List<PathItem.Tenure> {
        var current: Track? = null
        return services.filter { it.permanent }.mapNotNull { period ->
            val track = period.track()
            if (track == current) {
                null
            } else {
                PathItem.Tenure(track, current, period.start).also { current = track }
            }
        }
    }

    private fun requirements(input: ScoringProfile, unpaid: List<Interval>): List<PathItem.RequirementReached> {
        val last = input.services.maxOfOrNull { it.end } ?: return emptyList()
        return input.services.mapNotNull { it.role }.distinct().mapNotNull { profile ->
            CareerEngine.requirement(profile, input, last, unpaid).reachedOn
                ?.let { PathItem.RequirementReached(profile, it) }
        }
    }
}
