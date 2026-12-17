@file:UseSerializers(LocalDateSerializer::class)

package com.nunziotech.koradest.core.model

import java.time.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers

enum class SalaryComponentKey(val isEarning: Boolean) {
    QUALIFICATION(true),
    OTHER_ALLOWANCES(true),
    OVERTIME(true),
    OTHER_ACCESSORY(true),
    ARREARS_CREDIT(true),
    OTHER_ADJUSTMENTS_CREDIT(true),
    FAMILY_ALLOWANCE(true),
    TAX_RELIEF(true),
    SOCIAL_SECURITY(false),
    TAX(false),
    SURTAXES(false),
    LOANS(false),
    INSURANCE(false),
    MANDATORY_RECOVERIES(false),
    ARREARS_DEBIT(false),
    OTHER_WITHHOLDINGS(false),
    OTHER_ADJUSTMENTS_DEBIT(false),
}

@Serializable
data class SalaryComponent(
    val key: SalaryComponentKey,
    val amountCents: Long,
)

@Serializable
data class MonthlyGrossPoint(
    val month: String,
    val grossCents: Long,
)

@Serializable
data class AnnualSalary(
    val year: Int,
    val grossCents: Long,
    val netCents: Long,
    val from: LocalDate?,
    val to: LocalDate?,
    val components: List<SalaryComponent>,
    val monthlyTrend: List<MonthlyGrossPoint> = emptyList(),
    val withholdingDistribution: List<AnnualWithholdingEntry> = emptyList(),
) {
    val earnings: List<SalaryComponent>
        get() = components.filter { it.key.isEarning }

    val withholdings: List<SalaryComponent>
        get() = components.filterNot { it.key.isEarning }

    val averageNetMonthlyCents: Long
        get() = netCents / MonthsPerYear

    companion object {
        const val MonthsPerYear = 12
    }
}
