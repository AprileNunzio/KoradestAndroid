@file:UseSerializers(LocalDateSerializer::class)

package com.nunziotech.koradest.core.model

import java.time.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers

private val LastFour = Regex("^\\d{4}$")
private val Days = 1..31
private const val MaxRateBps = 5_000

enum class AccountKind { CHECKING, SAVINGS, PREPAID, CASH }

@Serializable
data class Account(
    val id: String,
    val name: String,
    val kind: AccountKind,
    val openingCents: Long,
    val openingDate: LocalDate,
    val bank: String = "",
    val lastFour: String = "",
    val receivesNoipa: Boolean = false,
    val includeInMonthlyBudget: Boolean? = null,
) {
    val countsInMonthlyBudget: Boolean
        get() = includeInMonthlyBudget ?: (kind != AccountKind.SAVINGS)

    companion object {
        fun validate(account: Account): AppError.Validation? = when {
            account.name.isBlank() -> AppError.Validation("name")
            account.lastFour.isNotEmpty() && !LastFour.matches(account.lastFour) -> AppError.Validation("lastFour")
            else -> null
        }
    }
}

enum class CardKind { CREDIT, DEBIT }

@Serializable
data class Card(
    val id: String,
    val name: String,
    val kind: CardKind,
    val accountId: String,
    val openingDate: LocalDate,
    val lastFour: String = "",
    val limitCents: Long = 0L,
    val closingDay: Int = 31,
    val chargeDay: Int = 15,
    val installmentCents: Long = 0L,
    val rateBps: Int = 0,
    val openingDebtCents: Long = 0L,
    val includeInMonthlyBudget: Boolean? = null,
) {
    val paysInInstallments: Boolean
        get() = kind == CardKind.CREDIT && installmentCents > 0L

    val countsInMonthlyBudget: Boolean
        get() = kind == CardKind.CREDIT && (includeInMonthlyBudget ?: false)

    companion object {
        fun validate(card: Card): AppError.Validation? = when {
            card.name.isBlank() -> AppError.Validation("name")
            card.accountId.isBlank() -> AppError.Validation("accountId")
            card.lastFour.isNotEmpty() && !LastFour.matches(card.lastFour) -> AppError.Validation("lastFour")
            card.closingDay !in Days -> AppError.Validation("closingDay")
            card.chargeDay !in Days -> AppError.Validation("chargeDay")
            card.limitCents < 0L || card.installmentCents < 0L || card.openingDebtCents < 0L ->
                AppError.Validation("amount")
            card.rateBps !in 0..MaxRateBps -> AppError.Validation("rateBps")
            else -> null
        }
    }
}

@Serializable
data class Transfer(
    val id: String,
    val date: LocalDate,
    val fromAccountId: String,
    val toAccountId: String,
    val amountCents: Long,
) {
    companion object {
        fun validate(transfer: Transfer): AppError.Validation? = when {
            transfer.amountCents <= 0L -> AppError.Validation("amountCents")
            transfer.fromAccountId.isBlank() || transfer.toAccountId.isBlank() -> AppError.Validation("accountId")
            transfer.fromAccountId == transfer.toAccountId -> AppError.Validation("toAccountId")
            else -> null
        }
    }
}

@Serializable
data class CardPayment(
    val cardId: String,
    val statement: LocalDate,
    val date: LocalDate,
    val amountCents: Long,
)

enum class LoanKind { MORTGAGE, PERSONAL, CAR, SALARY_BACKED, OTHER }

@Serializable
data class Loan(
    val id: String,
    val name: String,
    val kind: LoanKind,
    val originalCents: Long,
    val residualCents: Long,
    val rateBps: Int,
    val installmentCents: Long,
    val nextDue: LocalDate,
    val accountId: String = "",
    val lender: String = "",
    val paidCount: Int = 0,
    val dueDay: Int = nextDue.dayOfMonth,
) {
    val withheldFromPay: Boolean
        get() = kind == LoanKind.SALARY_BACKED

    companion object {
        fun validate(loan: Loan): AppError.Validation? = when {
            loan.name.isBlank() -> AppError.Validation("name")
            loan.residualCents < 0L || loan.originalCents < loan.residualCents -> AppError.Validation("residualCents")
            loan.installmentCents <= 0L -> AppError.Validation("installmentCents")
            loan.rateBps !in 0..MaxRateBps -> AppError.Validation("rateBps")
            loan.dueDay !in Days -> AppError.Validation("nextDue")
            else -> null
        }
    }
}

data class PaymentPart(val sourceId: String, val amountCents: Long)

@Serializable
enum class LeaseContractType(val firstTermMonths: Int) {
    OTHER(0),
    FOUR_PLUS_FOUR(48),
    THREE_PLUS_TWO(36),
    TRANSITORY(12),
    STUDENT(36),
    ;

    companion object {
        const val DefaultNoticeMonths = 6
    }
}

@Serializable
enum class LeaseRole { TENANT, LANDLORD }

@Serializable
enum class LeasePaymentMethod { BANK_TRANSFER, DIRECT_DEBIT, CASH, CARD }

@Serializable
enum class LeaseDepositStatus { HELD, DUE_BACK, RETURNED }

@Serializable
data class Lease(
    val id: String,
    val name: String,
    val rentCents: Long,
    val chargesCents: Long,
    val nextDue: LocalDate,
    val endsOn: LocalDate? = null,
    val depositCents: Long = 0L,
    val accountId: String = "",
    val landlord: String = "",
    val dueDay: Int = nextDue.dayOfMonth,
    val everyMonths: Int = 1,
    val partialPaidCents: Long = 0L,
    val startsOn: LocalDate? = null,
    val contractType: LeaseContractType = LeaseContractType.OTHER,
    val noticeMonths: Int = LeaseContractType.DefaultNoticeMonths,
    val annualIncreaseBps: Int = 0,
    val depositReturned: Boolean = false,
    val address: String = "",
    val role: LeaseRole = LeaseRole.TENANT,
    val paymentMethod: LeasePaymentMethod = LeasePaymentMethod.BANK_TRANSFER,
    val deductible730: Boolean = false,
    val expectedAdjustmentCents: Long = 0L,
    val depositStatus: LeaseDepositStatus = LeaseDepositStatus.HELD,
    val depositDueOn: LocalDate? = null,
    val remindersEnabled: Boolean = true,
    val reminderDaysBefore: Int = 5,
    val sharedWithMembers: Boolean = false,
    val flatTaxBps: Int = 0,
    val skippedDueDates: List<LocalDate> = emptyList(),
) {
    val effectiveDepositStatus: LeaseDepositStatus
        get() = if (depositReturned) LeaseDepositStatus.RETURNED else depositStatus

    val monthlyCents: Long
        get() = rentCents + chargesCents

    val remainingCents: Long
        get() = (monthlyCents - partialPaidCents).coerceAtLeast(0L)

    companion object {
        const val DefaultReminderDays = 5
        const val FlatTaxOrdinaryBps = 2_100
        const val FlatTaxAgreedBps = 1_000

        fun validate(lease: Lease): AppError.Validation? = when {
            lease.name.isBlank() -> AppError.Validation("name")
            lease.rentCents <= 0L || lease.chargesCents < 0L || lease.depositCents < 0L ->
                AppError.Validation("rentCents")
            lease.endsOn != null && lease.endsOn.isBefore(lease.nextDue) -> AppError.Validation("endsOn")
            lease.everyMonths !in 1..24 -> AppError.Validation("everyMonths")
            lease.noticeMonths !in 0..24 || lease.annualIncreaseBps !in 0..2_500 -> AppError.Validation("contract")
            lease.reminderDaysBefore !in 0..60 || lease.flatTaxBps !in 0..5_000 -> AppError.Validation("contract")
            lease.startsOn != null && lease.endsOn != null && lease.endsOn.isBefore(lease.startsOn) ->
                AppError.Validation("endsOn")
            else -> null
        }
    }
}
