package com.nunziotech.koradest.core.model

import java.time.LocalDate

data class CurrentService(
    val schoolName: String,
    val schoolCode: String,
    val start: LocalDate,
    val end: LocalDate,
    val contract: ContractType?,
    val daysThisYear: Int,
) {
    fun isRunning(today: LocalDate): Boolean = !today.isBefore(start) && !today.isAfter(end)
}
