@file:UseSerializers(LocalDateSerializer::class)

package com.nunziotech.koradest.module.family

import com.nunziotech.koradest.core.model.LocalDateSerializer
import java.time.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers

enum class PaymentMethod { CASH, CARD, BANK_TRANSFER, DIRECT_DEBIT, OTHER }

enum class PaymentStatus { TO_PAY, PARTIAL, PAID, SKIPPED }

@Serializable
data class PaymentSplit(
    val id: String,
    val method: PaymentMethod,
    val amountCents: Long,
    val accountId: String? = null,
    val paidOn: LocalDate? = null,
)

data class PaymentBreakdown(val method: PaymentMethod, val accountId: String?, val amountCents: Long, val date: LocalDate)

object PaymentLogic {
    fun methodFor(type: AccountType?): PaymentMethod = when (type) {
        AccountType.CASH -> PaymentMethod.CASH
        AccountType.CREDIT_CARD, AccountType.PREPAID -> PaymentMethod.CARD
        AccountType.CHECKING, AccountType.SAVINGS -> PaymentMethod.BANK_TRANSFER
        null -> PaymentMethod.OTHER
    }

    fun paidCents(transaction: FamilyTransaction): Long = when {
        transaction.status == PaymentStatus.SKIPPED -> 0L
        transaction.splits.isNotEmpty() -> transaction.splits.sumOf { it.amountCents }.coerceAtMost(transaction.amountCents)
        transaction.status == PaymentStatus.PAID -> transaction.amountCents
        else -> 0L
    }

    fun remainingCents(transaction: FamilyTransaction): Long =
        if (transaction.status == PaymentStatus.SKIPPED) 0L else (transaction.amountCents - paidCents(transaction)).coerceAtLeast(0L)

    fun breakdown(transaction: FamilyTransaction, ledger: FamilyLedger): List<PaymentBreakdown> = when {
        transaction.status == PaymentStatus.SKIPPED -> emptyList()
        transaction.splits.isNotEmpty() -> transaction.splits.map { PaymentBreakdown(it.method, it.accountId, it.amountCents, it.paidOn ?: transaction.date) }
        transaction.status == PaymentStatus.PAID -> {
            val account = ledger.accounts.firstOrNull { it.id == transaction.accountId }
            listOf(PaymentBreakdown(methodFor(account?.type), transaction.accountId, transaction.amountCents, transaction.date))
        }
        else -> emptyList()
    }

    fun derivedStatus(transaction: FamilyTransaction): PaymentStatus {
        if (transaction.status == PaymentStatus.SKIPPED) return PaymentStatus.SKIPPED
        if (transaction.splits.isEmpty()) return transaction.status
        val paid = transaction.splits.sumOf { it.amountCents }
        return when {
            paid >= transaction.amountCents -> PaymentStatus.PAID
            paid > 0L -> PaymentStatus.PARTIAL
            else -> PaymentStatus.TO_PAY
        }
    }

    fun normalized(transaction: FamilyTransaction): FamilyTransaction = transaction.copy(status = derivedStatus(transaction))

    fun isOverdue(transaction: FamilyTransaction, today: LocalDate): Boolean =
        remainingCents(transaction) > 0L && transaction.date.isBefore(today)

    fun withSplit(transaction: FamilyTransaction, split: PaymentSplit): FamilyTransaction =
        normalized(transaction.copy(splits = transaction.splits + split, status = PaymentStatus.PARTIAL))

    fun withoutSplit(transaction: FamilyTransaction, splitId: String): FamilyTransaction {
        val remaining = transaction.splits.filterNot { it.id == splitId }
        val base = if (remaining.isEmpty()) PaymentStatus.TO_PAY else PaymentStatus.PARTIAL
        return normalized(transaction.copy(splits = remaining, status = base))
    }

    fun withStatus(transaction: FamilyTransaction, status: PaymentStatus, ledger: FamilyLedger, today: LocalDate, splitId: String): FamilyTransaction =
        when (status) {
            PaymentStatus.TO_PAY -> transaction.copy(status = status, splits = emptyList())
            PaymentStatus.SKIPPED -> transaction.copy(status = status)
            PaymentStatus.PARTIAL -> normalized(transaction.copy(status = if (transaction.splits.isEmpty()) PaymentStatus.TO_PAY else status))
            PaymentStatus.PAID -> {
                val remaining = remainingCents(transaction.copy(status = PaymentStatus.TO_PAY))
                val account = ledger.accounts.firstOrNull { it.id == transaction.accountId }
                if (remaining > 0L && transaction.accountId != null) {
                    normalized(
                        transaction.copy(
                            status = PaymentStatus.PARTIAL,
                            splits = transaction.splits + PaymentSplit(splitId, methodFor(account?.type), remaining, transaction.accountId, today),
                        ),
                    )
                } else {
                    normalized(transaction.copy(status = PaymentStatus.PAID))
                }
            }
        }
}
