@file:UseSerializers(LocalDateSerializer::class, YearMonthSerializer::class)

package com.nunziotech.koradest.module.family

import com.nunziotech.koradest.core.model.LocalDateSerializer
import com.nunziotech.koradest.core.model.YearMonthSerializer
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers

enum class MoneyFlow { INCOME, EXPENSE }

enum class FamilyCategory(val flow: MoneyFlow) {
    SALARY(MoneyFlow.INCOME),
    BENEFITS(MoneyFlow.INCOME),
    OTHER_INCOME(MoneyFlow.INCOME),
    RENT_MORTGAGE(MoneyFlow.EXPENSE),
    UTILITIES(MoneyFlow.EXPENSE),
    GROCERIES(MoneyFlow.EXPENSE),
    TRANSPORT(MoneyFlow.EXPENSE),
    HEALTH(MoneyFlow.EXPENSE),
    EDUCATION(MoneyFlow.EXPENSE),
    CHILDREN(MoneyFlow.EXPENSE),
    LOANS(MoneyFlow.EXPENSE),
    INSURANCE(MoneyFlow.EXPENSE),
    TAXES(MoneyFlow.EXPENSE),
    LEISURE(MoneyFlow.EXPENSE),
    SAVINGS_TRANSFER(MoneyFlow.EXPENSE),
    OTHER_EXPENSE(MoneyFlow.EXPENSE),
}

enum class MemberRole { HOLDER, PARTNER, CHILD, PARENT, OTHER }

enum class AccountType { CHECKING, SAVINGS, CASH, CREDIT_CARD, PREPAID }

@Serializable
data class FamilyMember(val id: String, val name: String, val role: MemberRole)

@Serializable
data class FamilyAccount(
    val id: String,
    val name: String,
    val type: AccountType,
    val openingBalanceCents: Long,
)

@Serializable
data class FamilyTransaction(
    val id: String,
    val date: LocalDate,
    val accountId: String?,
    val memberId: String?,
    val category: FamilyCategory,
    val amountCents: Long,
    val description: String,
    val recurringRuleId: String? = null,
    val sourcePayslipId: String? = null,
    val status: PaymentStatus = PaymentStatus.PAID,
    val splits: List<PaymentSplit> = emptyList(),
    val notes: String = "",
    val reservedCents: Long = 0L,
    val goalId: String? = null,
    val estimated: Boolean = false,
) {
    val signedCents: Long
        get() = if (category.flow == MoneyFlow.INCOME) amountCents else -amountCents
}

@Serializable
data class RecurringRule(
    val id: String,
    val description: String,
    val category: FamilyCategory,
    val amountCents: Long,
    val dayOfMonth: Int,
    val accountId: String?,
    val memberId: String?,
    val startMonth: YearMonth,
    val endMonth: YearMonth? = null,
    val everyMonths: Int = 1,
    val active: Boolean = true,
    val autoPay: Boolean = false,
    val notes: String = "",
    val estimated: Boolean = false,
) {
    fun appliesTo(month: YearMonth): Boolean =
        active &&
            !month.isBefore(startMonth) &&
            (endMonth == null || !month.isAfter(endMonth)) &&
            ChronoUnit.MONTHS.between(startMonth, month) % everyMonths.coerceAtLeast(1) == 0L

    fun dateIn(month: YearMonth): LocalDate = month.atDay(dayOfMonth.coerceAtMost(month.lengthOfMonth()))
}

@Serializable
data class AccountTransfer(
    val id: String,
    val date: LocalDate,
    val fromAccountId: String,
    val toAccountId: String,
    val amountCents: Long,
    val note: String = "",
)

@Serializable
data class CategoryBudget(val category: FamilyCategory, val monthlyLimitCents: Long)

@Serializable
data class SavingsGoal(
    val id: String,
    val name: String,
    val targetCents: Long,
    val savedCents: Long,
    val deadline: LocalDate?,
)

@Serializable
data class FamilyLedger(
    val members: List<FamilyMember> = emptyList(),
    val accounts: List<FamilyAccount> = emptyList(),
    val transactions: List<FamilyTransaction> = emptyList(),
    val rules: List<RecurringRule> = emptyList(),
    val budgets: List<CategoryBudget> = emptyList(),
    val goals: List<SavingsGoal> = emptyList(),
    val transfers: List<AccountTransfer> = emptyList(),
) {
    override fun toString(): String = "FamilyLedger(redacted)"
}

data class SalaryReference(val month: YearMonth, val netCents: Long, val payslipId: String, val payableOn: LocalDate? = null)
