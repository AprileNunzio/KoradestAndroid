@file:UseSerializers(LocalDateSerializer::class, YearMonthSerializer::class, InstantSerializer::class)

package com.nunziotech.koradest.core.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class AbsenceCategory(val isHealthData: Boolean, val countsTowardSickLeaveCeiling: Boolean) {
    SICK_LEAVE(isHealthData = true, countsTowardSickLeaveCeiling = true),
    MEDICAL_VISIT(isHealthData = true, countsTowardSickLeaveCeiling = false),
    ANNUAL_LEAVE(isHealthData = false, countsTowardSickLeaveCeiling = false),
    PERSONAL_LEAVE(isHealthData = false, countsTowardSickLeaveCeiling = false),
    LAW_104(isHealthData = true, countsTowardSickLeaveCeiling = false),
    PARENTAL_LEAVE(isHealthData = false, countsTowardSickLeaveCeiling = false),
    TRAINING(isHealthData = false, countsTowardSickLeaveCeiling = false),
    UNPAID_LEAVE(isHealthData = false, countsTowardSickLeaveCeiling = false),
}

@Serializable
data class Absence(
    val id: String,
    val category: AbsenceCategory,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val certificateProtocol: String,
    val notes: String,
) {
    val days: Int
        get() = (ChronoUnit.DAYS.between(startDate, endDate) + 1).toInt()

    companion object {
        fun validate(absence: Absence): AppError.Validation? = when {
            absence.endDate.isBefore(absence.startDate) -> AppError.Validation("endDate")
            absence.category == AbsenceCategory.SICK_LEAVE && absence.certificateProtocol.isBlank() ->
                AppError.Validation("certificateProtocol")
            else -> null
        }
    }
}
