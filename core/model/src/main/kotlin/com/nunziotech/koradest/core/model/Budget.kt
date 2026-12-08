@file:UseSerializers(LocalDateSerializer::class, YearMonthSerializer::class, InstantSerializer::class)

package com.nunziotech.koradest.core.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import java.time.LocalDate

enum class MovementType { INCOME, EXPENSE }

enum class BudgetCategory(val type: MovementType) {
    SALARY(MovementType.INCOME),
    EXTRA_INCOME(MovementType.INCOME),
    PENSION(MovementType.INCOME),
    UNEMPLOYMENT(MovementType.INCOME),
    CHILD_ALLOWANCE(MovementType.INCOME),
    RENT_INCOME(MovementType.INCOME),
    REFUND(MovementType.INCOME),
    GIFT_INCOME(MovementType.INCOME),
    GROCERIES(MovementType.EXPENSE),
    RENT_MORTGAGE(MovementType.EXPENSE),
    HOUSING_UTILITIES(MovementType.EXPENSE),
    PHONE_INTERNET(MovementType.EXPENSE),
    FUEL(MovementType.EXPENSE),
    TRANSPORT(MovementType.EXPENSE),
    CAR(MovementType.EXPENSE),
    LOAN_INSTALLMENT(MovementType.EXPENSE),
    HEALTH(MovementType.EXPENSE),
    CHILDREN(MovementType.EXPENSE),
    EDUCATION(MovementType.EXPENSE),
    INSURANCE(MovementType.EXPENSE),
    TAXES(MovementType.EXPENSE),
    HOME(MovementType.EXPENSE),
    PETS(MovementType.EXPENSE),
    EATING_OUT(MovementType.EXPENSE),
    CLOTHING(MovementType.EXPENSE),
    PERSONAL_CARE(MovementType.EXPENSE),
    LEISURE(MovementType.EXPENSE),
    TRAVEL(MovementType.EXPENSE),
    SUBSCRIPTIONS(MovementType.EXPENSE),
    GIFTS(MovementType.EXPENSE),
    SAVINGS(MovementType.EXPENSE),
    OTHER_EXPENSE(MovementType.EXPENSE),
}

@Serializable
data class BudgetEntry(
    val id: String,
    val date: LocalDate,
    val description: String,
    val amountCents: Long,
    val category: BudgetCategory,
    val recurring: Boolean,
    val notes: String,
    val sourcePayslipId: String?,
) {
    val type: MovementType
        get() = category.type

    val signedAmountCents: Long
        get() = if (type == MovementType.INCOME) amountCents else -amountCents

    companion object {
        fun validate(entry: BudgetEntry): AppError.Validation? = when {
            entry.description.isBlank() -> AppError.Validation("description")
            entry.amountCents <= 0L -> AppError.Validation("amountCents")
            else -> null
        }
    }
}

@Serializable
data class SalaryConfig(
    val grossAnnualCents: Long,
    val estimatedNetMonthlyCents: Long,
    val loanInstallmentCents: Long,
    val tanBasisPoints: Int,
    val taegBasisPoints: Int,
    val payDayOfMonth: Int,
) {
    val availableNetMonthlyCents: Long
        get() = (estimatedNetMonthlyCents - loanInstallmentCents).coerceAtLeast(0L)

    companion object {
        fun validate(config: SalaryConfig): AppError.Validation? = when {
            config.grossAnnualCents < 0L -> AppError.Validation("grossAnnualCents")
            config.estimatedNetMonthlyCents < 0L -> AppError.Validation("estimatedNetMonthlyCents")
            config.loanInstallmentCents < 0L -> AppError.Validation("loanInstallmentCents")
            config.tanBasisPoints < 0 -> AppError.Validation("tanBasisPoints")
            config.taegBasisPoints < 0 -> AppError.Validation("taegBasisPoints")
            config.payDayOfMonth !in 1..31 -> AppError.Validation("payDayOfMonth")
            else -> null
        }
    }
}
