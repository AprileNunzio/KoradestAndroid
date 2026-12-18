package com.nunziotech.koradest.core.domain.calc

import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class ProfileSegment(
    val role: String,
    val start: LocalDate,
    val end: LocalDate,
    val grossCents: Long,
    val fixedTerm: Boolean,
)

data class SegmentShare(
    val role: String,
    val days: Int,
    val grossCents: Long,
)

data class AnnualSegmentsResult(
    val year: Int,
    val shares: List<SegmentShare>,
    val workDays: Int,
    val totalGrossCents: Long,
    val fixedTerm: Boolean,
    val net: GrossNetBreakdown,
)

object AnnualSegments {

    fun summarize(
        year: Int,
        segments: List<ProfileSegment>,
        socialBasisPoints: Int = GrossNetCalculator.DefaultSocialBasisPoints,
        surchargeBasisPoints: Int = 0,
    ): AnnualSegmentsResult {
        val first = LocalDate.of(year, 1, 1)
        val last = LocalDate.of(year, 12, 31)
        val clipped = segments.mapNotNull { segment ->
            val start = maxOf(segment.start, first)
            val end = minOf(segment.end, last)
            if (end.isBefore(start)) null else segment to ChronoUnit.DAYS.between(start, end).toInt() + 1
        }
        val covered = clipped.flatMap { (segment, _) ->
            val start = maxOf(segment.start, first)
            val end = minOf(segment.end, last)
            (0..ChronoUnit.DAYS.between(start, end)).map { start.plusDays(it) }
        }.toSet()
        val shares = clipped.map { (segment, days) -> SegmentShare(segment.role, days, segment.grossCents) }
        val totalGross = shares.sumOf { it.grossCents }
        val fixedTerm = clipped.isNotEmpty() && clipped.all { it.first.fixedTerm }
        val workDays = covered.size
        return AnnualSegmentsResult(
            year = year,
            shares = shares,
            workDays = workDays,
            totalGrossCents = totalGross,
            fixedTerm = fixedTerm,
            net = GrossNetCalculator.annual(totalGross, year, socialBasisPoints, surchargeBasisPoints, workDays, fixedTerm),
        )
    }
}
