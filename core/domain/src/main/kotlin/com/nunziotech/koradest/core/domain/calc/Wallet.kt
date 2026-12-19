package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.Account
import com.nunziotech.koradest.core.model.Card
import com.nunziotech.koradest.core.model.CardKind
import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.MovementType
import java.time.LocalDate
import java.time.YearMonth

data class AccountBalance(
    val account: Account,
    val balanceCents: Long,
)

data class CardStatement(
    val closing: LocalDate,
    val chargeOn: LocalDate,
    val dueCents: Long,
    val chargeCents: Long,
)

data class CardStatus(
    val card: Card,
    val debtCents: Long,
    val availableCents: Long?,
    val usedPercent: Int?,
    val openPurchasesCents: Long,
    val nextClosing: LocalDate,
    val statement: CardStatement?,
    val monthlyInterestCents: Long,
)

data class WalletPicture(
    val accounts: List<AccountBalance>,
    val cards: List<CardStatus>,
    val unassigned: Int,
) {
    val liquidCents: Long = accounts.sumOf { it.balanceCents }
    val budgetLiquidCents: Long = accounts.filter { it.account.countsInMonthlyBudget }.sumOf { it.balanceCents }
    val excludedLiquidCents: Long = accounts.filterNot { it.account.countsInMonthlyBudget }.sumOf { it.balanceCents }
    val cardDebtCents: Long = cards.sumOf { it.debtCents }
    val includedCardMonthlyCents: Long = cards
        .filter { it.card.countsInMonthlyBudget }
        .sumOf { status ->
            if (status.card.paysInInstallments) {
                status.statement?.chargeCents ?: minOf(status.debtCents, status.card.installmentCents)
            } else {
                ((status.statement?.chargeCents ?: 0L) + status.openPurchasesCents).coerceAtMost(status.debtCents)
            }
        }
}

object Wallet {

    private const val RateScale = 120_000L

    fun monthlyInterest(debtCents: Long, rateBps: Int): Long {
        if (debtCents <= 0L || rateBps <= 0) return 0L
        return java.math.BigDecimal.valueOf(debtCents)
            .multiply(java.math.BigDecimal.valueOf(rateBps.toLong()))
            .divide(java.math.BigDecimal.valueOf(RateScale), 0, java.math.RoundingMode.HALF_UP)
            .toLong()
    }

    fun picture(plan: FamilyPlan, ledger: List<LedgerEntry>, today: LocalDate): WalletPicture {
        val debitCards = plan.cards.filter { it.kind == CardKind.DEBIT }.associate { it.id to it.accountId }
        val done = ledger.filter { !it.expected && !it.entry.date.isAfter(today) }
        val accountIds = plan.accounts.map { it.id }.toSet()
        val creditIds = plan.cards.filter { it.kind == CardKind.CREDIT }.map { it.id }.toSet()
        val fallbackId = (plan.accounts.firstOrNull { it.countsInMonthlyBudget } ?: plan.accounts.firstOrNull())?.id
        val noipaTargets = plan.accounts.filter { it.receivesNoipa }.map { it.id }.toSet().ifEmpty { setOfNotNull(fallbackId) }
        fun targetOf(item: LedgerEntry): String? {
            if (item.origin == LedgerOrigin.NOIPA) return null
            val source = plan.sources[item.entry.id]
            val direct = debitCards[source] ?: source
            return when {
                direct != null && direct in accountIds -> direct
                source != null && source in creditIds -> null
                else -> fallbackId
            }
        }
        val accounts = plan.accounts.map { account ->
            val movements = done.filter { item ->
                !item.entry.date.isBefore(account.openingDate) && if (item.origin == LedgerOrigin.NOIPA) {
                    account.id in noipaTargets
                } else {
                    targetOf(item) == account.id
                }
            }.sumOf { it.entry.signedAmountCents }
            val transfers = plan.transfers
                .filter { !it.date.isBefore(account.openingDate) && !it.date.isAfter(today) }
                .sumOf { transfer ->
                    when {
                        transfer.fromAccountId == transfer.toAccountId -> 0L
                        account.id == transfer.toAccountId -> transfer.amountCents
                        account.id == transfer.fromAccountId -> -transfer.amountCents
                        else -> 0L
                    }
                }
            val settled = plan.cardPayments
                .filter { payment -> plan.cards.any { it.id == payment.cardId && it.accountId == account.id } }
                .filter { !it.date.isBefore(account.openingDate) && !it.date.isAfter(today) }
                .sumOf { it.amountCents }
            AccountBalance(account, account.openingCents + movements + transfers - settled)
        }
        val cards = plan.cards.filter { it.kind == CardKind.CREDIT }.map { status(it, plan, done, today) }
        val known = plan.accounts.map { it.id }.toSet() + plan.cards.map { it.id }
        val since = plan.accounts.minOfOrNull { it.openingDate }
        val unassigned = if (since == null) {
            0
        } else {
            done.count {
                it.origin == LedgerOrigin.MANUAL && !it.entry.date.isBefore(since) && plan.sources[it.entry.id] !in known
            }
        }
        return WalletPicture(accounts, cards, unassigned)
    }

    fun nextCharge(card: Card, closing: LocalDate): LocalDate {
        val month = YearMonth.from(closing)
        val target = if (card.chargeDay > closing.dayOfMonth) month else month.plusMonths(1)
        return day(target, card.chargeDay)
    }

    private fun status(card: Card, plan: FamilyPlan, done: List<LedgerEntry>, today: LocalDate): CardStatus {
        val own = done.filter { plan.sources[it.entry.id] == card.id && !it.entry.date.isBefore(card.openingDate) }
        val payments = plan.cardPayments.filter {
            it.cardId == card.id && !it.date.isBefore(card.openingDate) && !it.date.isAfter(today)
        }
        fun spent(from: LocalDate, until: LocalDate): Long = own
            .filter { !it.entry.date.isBefore(from) && !it.entry.date.isAfter(until) }
            .sumOf { if (it.entry.type == MovementType.EXPENSE) it.entry.amountCents else -it.entry.amountCents }

        val debt = (card.openingDebtCents + spent(card.openingDate, today) - payments.sumOf { it.amountCents })
            .coerceAtLeast(0L)
        val thisClosing = day(YearMonth.from(today), card.closingDay)
        val lastClosing = if (thisClosing.isBefore(today)) {
            thisClosing
        } else {
            day(YearMonth.from(today).minusMonths(1), card.closingDay)
        }
        val statement = if (lastClosing.isBefore(card.openingDate) || payments.any { it.statement == lastClosing }) {
            null
        } else {
            val owed = card.openingDebtCents + spent(card.openingDate, lastClosing) - payments.sumOf { it.amountCents }
            if (owed <= 0L) {
                null
            } else {
                val charge = if (card.paysInInstallments) minOf(owed, card.installmentCents) else owed
                CardStatement(lastClosing, nextCharge(card, lastClosing), owed, charge)
            }
        }
        return CardStatus(
            card = card,
            debtCents = debt,
            availableCents = card.limitCents.takeIf { it > 0L }?.let { (it - debt).coerceAtLeast(0L) },
            usedPercent = card.limitCents.takeIf { it > 0L }?.let { (debt * 100 / it).toInt() },
            openPurchasesCents = spent(maxOf(lastClosing.plusDays(1), card.openingDate), today).coerceAtLeast(0L),
            nextClosing = if (thisClosing.isBefore(today)) {
                day(YearMonth.from(today).plusMonths(1), card.closingDay)
            } else {
                thisClosing
            },
            statement = statement,
            monthlyInterestCents = if (card.paysInInstallments) monthlyInterest(debt, card.rateBps) else 0L,
        )
    }

    private fun day(month: YearMonth, day: Int): LocalDate = month.atDay(minOf(day, month.lengthOfMonth()))
}
