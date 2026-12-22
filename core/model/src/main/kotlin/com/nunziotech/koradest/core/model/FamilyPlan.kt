@file:UseSerializers(LocalDateSerializer::class)

package com.nunziotech.koradest.core.model

import java.time.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers

enum class Frequency(val months: Long, val weeks: Long) {
    ONCE(0L, 0L),
    WEEKLY(0L, 1L),
    MONTHLY(1L, 0L),
    BIMONTHLY(2L, 0L),
    QUARTERLY(3L, 0L),
    SEMIANNUAL(6L, 0L),
    ANNUAL(12L, 0L),
}

@Serializable
data class PlannedItem(
    val id: String,
    val description: String,
    val amountCents: Long,
    val category: BudgetCategory,
    val frequency: Frequency,
    val anchor: LocalDate,
    val settled: Int = 0,
    val sourceId: String = "",
) {
    val type: MovementType
        get() = category.type

    fun occurrence(index: Int): LocalDate? = when {
        index < 0 -> null
        frequency == Frequency.ONCE -> anchor.takeIf { index == 0 }
        frequency.weeks > 0L -> anchor.plusWeeks(frequency.weeks * index)
        else -> anchor.plusMonths(frequency.months * index)
    }

    val nextDue: LocalDate?
        get() = occurrence(settled)

    val monthlyCents: Long
        get() = when {
            frequency == Frequency.ONCE -> 0L
            frequency.weeks > 0L -> kotlin.math.round((amountCents.toDouble() * WeeksPerYear) / (frequency.weeks * MonthsPerYear)).toLong()
            else -> kotlin.math.round(amountCents.toDouble() / frequency.months).toLong()
        }

    companion object {
        private const val WeeksPerYear = 52L
        private const val MonthsPerYear = 12L

        fun validate(item: PlannedItem): AppError.Validation? = when {
            item.description.isBlank() -> AppError.Validation("description")
            item.amountCents <= 0L -> AppError.Validation("amountCents")
            else -> null
        }
    }
}

@Serializable
data class SpendingLimit(
    val category: BudgetCategory,
    val monthlyCents: Long,
)

@Serializable
data class FamilyPlan(
    val items: List<PlannedItem> = emptyList(),
    val limits: List<SpendingLimit> = emptyList(),
    val noipaIncome: Boolean = false,
    val accounts: List<Account> = emptyList(),
    val cards: List<Card> = emptyList(),
    val transfers: List<Transfer> = emptyList(),
    val cardPayments: List<CardPayment> = emptyList(),
    val loans: List<Loan> = emptyList(),
    val leases: List<Lease> = emptyList(),
    val sources: Map<String, String> = emptyMap(),
    val household: HouseholdConfig = HouseholdConfig(),
    val savingsGoals: List<SavingsGoal> = emptyList(),
    val assets: List<FamilyAsset> = emptyList(),
    val ignoredNoipaSourceIds: Set<String> = emptySet(),
    val fiscalDossier: FiscalDossier = FiscalDossier(),
)
