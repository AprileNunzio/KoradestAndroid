@file:UseSerializers(LocalDateSerializer::class, YearMonthSerializer::class, InstantSerializer::class)

package com.nunziotech.koradest.core.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import java.time.LocalDate

enum class StaffCategory { ATA, TEACHER }

enum class ContractType {
    PERMANENT,
    FIXED_TERM_UNTIL_30_JUNE,
    FIXED_TERM_UNTIL_31_AUGUST,
    SHORT_SUBSTITUTION,
}

@Serializable
data class SchoolProfile(
    val schoolName: String,
    val mechanographicCode: String,
    val city: String,
    val province: String,
    val staffCategory: StaffCategory,
    val role: String,
    val contractType: ContractType,
    val serviceStart: LocalDate,
    val contractEnd: LocalDate?,
    val weeklyHours: Int,
    val campus: String,
    val serviceProtocol: String,
    val notes: String,
) {
    companion object {
        val MechanographicCodeRegex = Regex("^[A-Z]{2}[A-Z0-9]{8}$")
        const val MaxWeeklyHours = 48

        fun validate(profile: SchoolProfile): AppError.Validation? = when {
            profile.schoolName.isBlank() -> AppError.Validation("schoolName")
            !MechanographicCodeRegex.matches(profile.mechanographicCode) -> AppError.Validation("mechanographicCode")
            profile.weeklyHours !in 1..MaxWeeklyHours -> AppError.Validation("weeklyHours")
            profile.contractEnd != null && profile.contractEnd.isBefore(profile.serviceStart) ->
                AppError.Validation("contractEnd")
            else -> null
        }
    }
}
