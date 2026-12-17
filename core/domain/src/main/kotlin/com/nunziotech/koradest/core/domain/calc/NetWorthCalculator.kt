package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.SavingsGoal
import com.nunziotech.koradest.core.model.SavingsGoalCategory
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class GoalProjection(
    val goal: SavingsGoal,
    val monthsRemaining: Int?,
    val monthlyRecommendedCents: Long,
    val progressPercent: Int,
)

data class NetWorthSummary(
    val liquidCents: Long,
    val goalsSavedCents: Long,
    val assetsCents: Long,
    val totalAssetsCents: Long,
    val totalLiabilitiesCents: Long,
    val netWorthCents: Long,
    val emergencyRunwayMonths: Double,
    val monthlyGoalsNeededCents: Long,
    val goalProjections: List<GoalProjection>,
)

object NetWorthCalculator {

    fun calculate(
        plan: FamilyPlan,
        wallet: WalletPicture?,
        loans: List<LoanPlan>,
        averageMonthlyExpenseCents: Long,
        today: LocalDate,
    ): NetWorthSummary {
        val liquidCents = wallet?.accounts
            ?.sumOf { it.balanceCents.coerceAtLeast(0L) }
            ?: plan.accounts.sumOf { it.openingCents.coerceAtLeast(0L) }
        val negativeAccounts = wallet?.accounts
            ?.sumOf { (-it.balanceCents).coerceAtLeast(0L) }
            ?: 0L
        val goalsSavedCents = plan.savingsGoals.sumOf { it.savedCents }
        val assetsCents = plan.assets.sumOf { it.valueCents }
        val totalAssets = liquidCents + goalsSavedCents + assetsCents
        val loansRemaining = loans.sumOf { it.loan.residualCents }
        val cardDebt = wallet?.cardDebtCents ?: 0L
        val totalLiabilities = loansRemaining + negativeAccounts + cardDebt
        val netWorth = totalAssets - totalLiabilities

        val emergencySavings = liquidCents + plan.savingsGoals
            .filter { it.category == SavingsGoalCategory.EMERGENCY_FUND }
            .sumOf { it.savedCents }
        val runway = if (averageMonthlyExpenseCents > 0L) {
            emergencySavings.toDouble() / averageMonthlyExpenseCents.toDouble()
        } else {
            0.0
        }

        val projections = plan.savingsGoals.map { goal ->
            val months = goal.targetDate?.let { target ->
                ChronoUnit.MONTHS.between(today.withDayOfMonth(1), target.withDayOfMonth(1)).toInt().coerceAtLeast(1)
            }
            val monthly = when {
                goal.remainingCents <= 0L -> 0L
                months != null -> (goal.remainingCents + months - 1) / months
                else -> 0L
            }
            GoalProjection(
                goal = goal,
                monthsRemaining = months,
                monthlyRecommendedCents = monthly,
                progressPercent = (goal.progressFraction * 100f).toInt(),
            )
        }
        val monthlyGoalsNeeded = projections.sumOf { it.monthlyRecommendedCents }

        return NetWorthSummary(
            liquidCents = liquidCents,
            goalsSavedCents = goalsSavedCents,
            assetsCents = assetsCents,
            totalAssetsCents = totalAssets,
            totalLiabilitiesCents = totalLiabilities,
            netWorthCents = netWorth,
            emergencyRunwayMonths = runway,
            monthlyGoalsNeededCents = monthlyGoalsNeeded,
            goalProjections = projections,
        )
    }
}
