package com.nunziotech.koradest.module.scoring

import com.nunziotech.koradest.core.model.ContractType
import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit

data class SeniorityStep(val fromYears: Int, val date: LocalDate)

data class SeniorityStatus(
    val tenureStart: LocalDate,
    val steps: List<SeniorityStep>,
    val current: SeniorityStep,
    val next: SeniorityStep?,
    val matured: Period,
    val progress: Float,
    val daysToNext: Long,
    val shiftedDays: Long,
)

object Seniority {

    val Steps = listOf(0, 9, 15, 21, 28, 35)
    const val MaxRecognisedMonths = 480
    private val FrozenStart: LocalDate = LocalDate.of(2013, 1, 1)
    private val FrozenEnd: LocalDate = LocalDate.of(2013, 12, 31)

    fun defaultTenureStart(input: ScoringProfile): LocalDate? =
        CareerPath.items(input, emptyList()).filterIsInstance<PathItem.Tenure>().lastOrNull()?.date

    fun status(input: ScoringProfile, today: LocalDate, unpaid: List<Interval>): SeniorityStatus? {
        val settings = input.seniority
        val start = settings.tenureStart ?: defaultTenureStart(input) ?: return null
        val months = settings.recognisedMonths.takeIf { it > 0 } ?: PreRoleRecognition.estimateMonths(input, start)
        val base = start.minusMonths(months.toLong())
        val frozen = if (settings.excludeYear2013 && !base.isAfter(FrozenEnd)) {
            ChronoUnit.DAYS.between(maxOf(base, FrozenStart), FrozenEnd) + 1
        } else {
            0L
        }
        val permanent = input.services.filter { it.contract == ContractType.PERMANENT }
        val interrupted = CareerEngine.merge(unpaid)
            .filter { gap -> permanent.any { gap.start <= it.end && gap.endInclusive >= it.start } }
            .sumOf { ChronoUnit.DAYS.between(maxOf(it.start, start), minOf(it.endInclusive, today)).plus(1).coerceAtLeast(0) }
        val shift = frozen + interrupted
        val steps = Steps.map { SeniorityStep(it, base.plusYears(it.toLong()).plusDays(if (it == 0) 0 else shift)) }
        val current = steps.lastOrNull { !it.date.isAfter(today) } ?: steps.first()
        val next = steps.firstOrNull { it.date.isAfter(today) && it.fromYears > current.fromYears }
        val progress = if (next == null) {
            1f
        } else {
            val span = ChronoUnit.DAYS.between(current.date, next.date).coerceAtLeast(1)
            (ChronoUnit.DAYS.between(current.date, today).toFloat() / span).coerceIn(0f, 1f)
        }
        val effective = base.plusDays(shift)
        return SeniorityStatus(
            tenureStart = start,
            steps = steps,
            current = current,
            next = next,
            matured = if (effective.isBefore(today)) Period.between(effective, today) else Period.ZERO,
            progress = progress,
            daysToNext = next?.let { ChronoUnit.DAYS.between(today, it.date) } ?: 0L,
            shiftedDays = shift,
        )
    }
}
