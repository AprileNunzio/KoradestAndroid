package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.SchoolProfile
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class ServiceStats(
    val daysServed: Int,
    val daysRequired: Int,
    val progress: Float,
    val fullYearRecognized: Boolean,
    val contractEnded: Boolean,
)

object ServiceCalculator {
    const val DaysRequiredForRecognizedYear = 180

    fun calculate(profile: SchoolProfile, today: LocalDate): ServiceStats {
        val referenceEnd = profile.contractEnd?.takeIf { it.isBefore(today) } ?: today
        val days = if (referenceEnd.isBefore(profile.serviceStart)) {
            0
        } else {
            (ChronoUnit.DAYS.between(profile.serviceStart, referenceEnd) + 1).toInt()
        }
        return ServiceStats(
            daysServed = days,
            daysRequired = DaysRequiredForRecognizedYear,
            progress = (days.toFloat() / DaysRequiredForRecognizedYear).coerceIn(0f, 1f),
            fullYearRecognized = days >= DaysRequiredForRecognizedYear,
            contractEnded = profile.contractEnd?.isBefore(today) == true,
        )
    }
}
