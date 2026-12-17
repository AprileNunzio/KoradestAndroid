@file:UseSerializers(LocalDateSerializer::class)

package com.nunziotech.koradest.core.model

import java.time.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers

enum class SavingsGoalCategory {
    VACATION,
    EMERGENCY_FUND,
    HOME,
    CAR,
    CHILDREN_EDUCATION,
    HEALTH,
    HOLIDAYS_GIFTS,
    ANNUAL_BILLS,
    CUSTOM,
}

@Serializable
data class GoalContribution(
    val id: String,
    val memberId: String = "",
    val amountCents: Long,
    val date: LocalDate,
    val note: String = "",
)

@Serializable
data class SavingsGoal(
    val id: String,
    val name: String,
    val category: SavingsGoalCategory = SavingsGoalCategory.VACATION,
    val targetCents: Long,
    val savedCents: Long = 0L,
    val targetDate: LocalDate? = null,
    val isSinkingFund: Boolean = false,
    val contributions: List<GoalContribution> = emptyList(),
    val updatedAtEpochMs: Long = 0L,
) {
    val progressFraction: Float
        get() = if (targetCents <= 0L) 0f else (savedCents.toFloat() / targetCents.toFloat()).coerceIn(0f, 1f)

    val remainingCents: Long
        get() = (targetCents - savedCents).coerceAtLeast(0L)

    companion object {
        fun validate(goal: SavingsGoal): AppError.Validation? = when {
            goal.name.isBlank() -> AppError.Validation("goal_name")
            goal.targetCents <= 0L -> AppError.Validation("goal_target")
            goal.savedCents < 0L -> AppError.Validation("goal_saved")
            else -> null
        }
    }
}

enum class AssetKind {
    SAVINGS_DEPOSIT,
    INVESTMENT_ETF,
    REAL_ESTATE,
    VEHICLE_ASSET,
    PENSION_FUND,
    OTHER_ASSET,
}

@Serializable
data class FamilyAsset(
    val id: String,
    val name: String,
    val kind: AssetKind = AssetKind.SAVINGS_DEPOSIT,
    val valueCents: Long,
    val ownerMemberId: String = "",
    val notes: String = "",
    val updatedAtEpochMs: Long = 0L,
) {
    companion object {
        fun validate(asset: FamilyAsset): AppError.Validation? = when {
            asset.name.isBlank() -> AppError.Validation("asset_name")
            asset.valueCents < 0L -> AppError.Validation("asset_value")
            else -> null
        }
    }
}
