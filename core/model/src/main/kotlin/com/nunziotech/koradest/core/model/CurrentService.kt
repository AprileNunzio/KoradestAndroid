package com.nunziotech.koradest.core.model

import java.time.LocalDate

data class CurrentService(
    val schoolName: String,
    val schoolCode: String,
    val start: LocalDate,
    val end: LocalDate,
    val contract: ContractType?,
    val daysThisYear: Int,
    val staffCategory: StaffCategory = StaffCategory.ATA,
    val isArt70Leave: Boolean = false,
    val keptTenureSchoolName: String = "",
    val returnsToTenureOn: LocalDate? = null,
    val seniorVacationTier: Boolean = false,
) {
    fun isRunning(today: LocalDate): Boolean = !today.isBefore(start) && !today.isAfter(end)
}
