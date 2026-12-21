package com.nunziotech.koradest.feature.bilancio

import com.nunziotech.koradest.core.domain.usecase.WalletItem
import com.nunziotech.koradest.core.model.Account
import com.nunziotech.koradest.core.model.AccountKind
import com.nunziotech.koradest.core.model.Card
import com.nunziotech.koradest.core.model.CardKind
import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.domain.calc.LeaseInsights
import com.nunziotech.koradest.core.model.Lease
import com.nunziotech.koradest.core.model.LeaseContractType
import com.nunziotech.koradest.core.model.LeaseDepositStatus
import com.nunziotech.koradest.core.model.LeasePaymentMethod
import com.nunziotech.koradest.core.model.LeaseRole
import com.nunziotech.koradest.core.model.Loan
import com.nunziotech.koradest.core.model.LoanKind
import com.nunziotech.koradest.core.model.Transfer
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.format.DateTimeParseException

enum class FormKind { ACCOUNT, CARD, TRANSFER, LOAN, LEASE }

enum class FieldType {
    TEXT, MONEY, RATE, DAY, INTERVAL, DIGITS, DATE, OPTIONAL_DATE, ACCOUNT, ACCOUNT_KIND, CARD_KIND, LOAN_KIND,
    CONTRACT_KIND, LEASE_ROLE, PAYMENT_METHOD, DEPOSIT_STATUS, TOGGLE,
}

enum class Field(val type: FieldType) {
    NAME(FieldType.TEXT),
    ACCOUNT_TYPE(FieldType.ACCOUNT_KIND),
    CARD_TYPE(FieldType.CARD_KIND),
    LOAN_TYPE(FieldType.LOAN_KIND),
    BANK(FieldType.TEXT),
    LENDER(FieldType.TEXT),
    LANDLORD(FieldType.TEXT),
    LAST_FOUR(FieldType.DIGITS),
    OPENING(FieldType.MONEY),
    OPENING_DATE(FieldType.DATE),
    RECEIVES_NOIPA(FieldType.TOGGLE),
    INCLUDE_IN_BUDGET(FieldType.TOGGLE),
    ACCOUNT(FieldType.ACCOUNT),
    FROM(FieldType.ACCOUNT),
    TO(FieldType.ACCOUNT),
    AMOUNT(FieldType.MONEY),
    DATE(FieldType.DATE),
    LIMIT(FieldType.MONEY),
    CLOSING_DAY(FieldType.DAY),
    CHARGE_DAY(FieldType.DAY),
    INSTALLMENT(FieldType.MONEY),
    RATE(FieldType.RATE),
    OPENING_DEBT(FieldType.MONEY),
    ORIGINAL(FieldType.MONEY),
    RESIDUAL(FieldType.MONEY),
    NEXT_DUE(FieldType.DATE),
    RENT(FieldType.MONEY),
    CHARGES(FieldType.MONEY),
    DEPOSIT(FieldType.MONEY),
    ENDS_ON(FieldType.OPTIONAL_DATE),
    EVERY_MONTHS(FieldType.INTERVAL),
    START_ON(FieldType.OPTIONAL_DATE),
    CONTRACT_TYPE(FieldType.CONTRACT_KIND),
    NOTICE_MONTHS(FieldType.INTERVAL),
    ANNUAL_INCREASE(FieldType.RATE),
    DEPOSIT_RETURNED(FieldType.TOGGLE),
    ADDRESS(FieldType.TEXT),
    LEASE_ROLE(FieldType.LEASE_ROLE),
    PAYMENT_METHOD(FieldType.PAYMENT_METHOD),
    DEDUCTIBLE_730(FieldType.TOGGLE),
    EXPECTED_ADJUSTMENT(FieldType.MONEY),
    DEPOSIT_STATUS(FieldType.DEPOSIT_STATUS),
    DEPOSIT_DUE_ON(FieldType.OPTIONAL_DATE),
    REMINDERS_ENABLED(FieldType.TOGGLE),
    REMINDER_DAYS(FieldType.DAY),
    SHARED_WITH_MEMBERS(FieldType.TOGGLE),
    FLAT_TAX_RATE(FieldType.RATE),
}

data class WalletForm(
    val id: String,
    val kind: FormKind,
    val isNew: Boolean,
    val values: Map<Field, String>,
) {
    operator fun get(field: Field): String = values[field].orEmpty()

    fun with(field: Field, value: String): WalletForm {
        val updated = values + (field to value)
        if (kind == FormKind.LEASE && (field == Field.CONTRACT_TYPE || field == Field.START_ON)) {
            return copy(values = updated + suggestedEnd(updated))
        }
        return if (kind == FormKind.ACCOUNT && isNew && field == Field.ACCOUNT_TYPE) {
            copy(values = updated + (Field.INCLUDE_IN_BUDGET to (value != AccountKind.SAVINGS.name).toString()))
        } else {
            copy(values = updated)
        }
    }

    private fun suggestedEnd(updated: Map<Field, String>): Map<Field, String> {
        val start = date(updated[Field.START_ON].orEmpty()) ?: return emptyMap()
        val type = updated[Field.CONTRACT_TYPE]?.let { name -> LeaseContractType.entries.firstOrNull { it.name == name } }
        val end = type?.let { LeaseInsights.suggestedEnd(start, it.firstTermMonths) } ?: return emptyMap()
        return mapOf(Field.ENDS_ON to end.toString())
    }

    val hasDeposit: Boolean
        get() = cents(this[Field.DEPOSIT].trim()).let { it != null && it > 0L }

    val isLandlord: Boolean
        get() = this[Field.LEASE_ROLE] == LeaseRole.LANDLORD.name

    /** 5-step wizard layout for LEASE forms: 0 Casa, 1 Importi, 2 Date, 3 Pagamento, 4 Promemoria. */
    val leaseSteps: List<List<Field>>
        get() = listOf(
            listOf(Field.NAME, Field.LEASE_ROLE, Field.ADDRESS, Field.LANDLORD, Field.CONTRACT_TYPE),
            listOf(Field.RENT, Field.CHARGES, Field.EXPECTED_ADJUSTMENT, Field.ANNUAL_INCREASE, Field.DEPOSIT) +
                (if (hasDeposit) listOf(Field.DEPOSIT_STATUS) else emptyList()) +
                (if (isLandlord) listOf(Field.FLAT_TAX_RATE) else emptyList()),
            listOf(Field.START_ON, Field.ENDS_ON, Field.NOTICE_MONTHS, Field.NEXT_DUE, Field.EVERY_MONTHS) +
                (if (hasDeposit) listOf(Field.DEPOSIT_DUE_ON) else emptyList()),
            listOf(Field.ACCOUNT, Field.PAYMENT_METHOD) +
                (if (!isLandlord) listOf(Field.DEDUCTIBLE_730) else emptyList()) +
                listOf(Field.SHARED_WITH_MEMBERS),
            listOf(Field.REMINDERS_ENABLED) +
                (if (this[Field.REMINDERS_ENABLED] != "false") listOf(Field.REMINDER_DAYS) else emptyList()),
        )

    val fields: List<Field>
        get() = when (kind) {
            FormKind.ACCOUNT -> listOf(
                Field.NAME, Field.ACCOUNT_TYPE, Field.OPENING, Field.OPENING_DATE, Field.BANK, Field.LAST_FOUR,
                Field.INCLUDE_IN_BUDGET, Field.RECEIVES_NOIPA,
            )
            FormKind.CARD -> listOf(Field.NAME, Field.CARD_TYPE, Field.ACCOUNT, Field.LAST_FOUR) +
                if (this[Field.CARD_TYPE] == CardKind.CREDIT.name) {
                    listOf(
                        Field.LIMIT, Field.CLOSING_DAY, Field.CHARGE_DAY, Field.INSTALLMENT, Field.RATE,
                        Field.OPENING_DEBT, Field.INCLUDE_IN_BUDGET,
                    )
                } else {
                    emptyList()
                }
            FormKind.TRANSFER -> listOf(Field.FROM, Field.TO, Field.AMOUNT, Field.DATE)
            FormKind.LOAN -> listOf(
                Field.NAME, Field.LOAN_TYPE, Field.LENDER, Field.ORIGINAL, Field.RESIDUAL, Field.INSTALLMENT,
                Field.RATE, Field.NEXT_DUE,
            ) + if (this[Field.LOAN_TYPE] == LoanKind.SALARY_BACKED.name) emptyList() else listOf(Field.ACCOUNT)
            FormKind.LEASE -> leaseSteps.flatten()
        }

    val invalid: Set<Field>
        get() = fields.filterTo(mutableSetOf()) { field ->
            val raw = this[field].trim()
            when (field.type) {
                FieldType.MONEY -> raw.isNotEmpty() && cents(raw) == null
                FieldType.RATE -> raw.isNotEmpty() && rate(raw) == null
                FieldType.DAY -> raw.toIntOrNull()?.let { it in 1..31 } != true
                FieldType.INTERVAL -> raw.toIntOrNull()?.let { it in 1..24 } != true
                FieldType.DIGITS -> raw.isNotEmpty() && (raw.length != 4 || raw.any { !it.isDigit() })
                FieldType.DATE -> date(raw) == null
                else -> false
            } || (field in Required && raw.isEmpty())
        }

    fun toItem(plan: FamilyPlan, today: LocalDate): WalletItem? {
        if (invalid.isNotEmpty()) return null
        fun text(field: Field) = this[field].trim()
        fun money(field: Field) = cents(text(field)) ?: 0L
        return when (kind) {
            FormKind.ACCOUNT -> WalletItem.OfAccount(
                Account(
                    id = id,
                    name = text(Field.NAME),
                    kind = AccountKind.valueOf(text(Field.ACCOUNT_TYPE)),
                    openingCents = money(Field.OPENING),
                    openingDate = date(text(Field.OPENING_DATE)) ?: today,
                    bank = text(Field.BANK),
                    lastFour = text(Field.LAST_FOUR),
                    receivesNoipa = text(Field.RECEIVES_NOIPA).toBoolean(),
                    includeInMonthlyBudget = text(Field.INCLUDE_IN_BUDGET).toBoolean(),
                ),
            )
            FormKind.CARD -> {
                val cardKind = CardKind.valueOf(text(Field.CARD_TYPE))
                WalletItem.OfCard(
                    Card(
                        id = id,
                        name = text(Field.NAME),
                        kind = cardKind,
                        accountId = text(Field.ACCOUNT),
                        openingDate = plan.cards.firstOrNull { it.id == id }?.openingDate ?: today,
                        lastFour = text(Field.LAST_FOUR),
                        limitCents = money(Field.LIMIT),
                        closingDay = text(Field.CLOSING_DAY).toIntOrNull() ?: DefaultClosing,
                        chargeDay = text(Field.CHARGE_DAY).toIntOrNull() ?: DefaultCharge,
                        installmentCents = money(Field.INSTALLMENT),
                        rateBps = rate(text(Field.RATE)) ?: 0,
                        openingDebtCents = money(Field.OPENING_DEBT),
                        includeInMonthlyBudget = if (cardKind == CardKind.CREDIT) {
                            text(Field.INCLUDE_IN_BUDGET).toBoolean()
                        } else {
                            false
                        },
                    ),
                )
            }
            FormKind.TRANSFER -> WalletItem.OfTransfer(
                Transfer(id, date(text(Field.DATE)) ?: today, text(Field.FROM), text(Field.TO), money(Field.AMOUNT)),
            )
            FormKind.LOAN -> {
                val next = date(text(Field.NEXT_DUE)) ?: today
                val previous = plan.loans.firstOrNull { it.id == id }
                val type = LoanKind.valueOf(text(Field.LOAN_TYPE))
                val residual = money(Field.RESIDUAL)
                WalletItem.OfLoan(
                    Loan(
                        id = id,
                        name = text(Field.NAME),
                        kind = type,
                        originalCents = cents(text(Field.ORIGINAL)) ?: residual,
                        residualCents = residual,
                        rateBps = rate(text(Field.RATE)) ?: 0,
                        installmentCents = money(Field.INSTALLMENT),
                        nextDue = next,
                        accountId = if (type == LoanKind.SALARY_BACKED) "" else text(Field.ACCOUNT),
                        lender = text(Field.LENDER),
                        paidCount = previous?.paidCount ?: 0,
                        dueDay = previous?.takeIf { it.nextDue == next }?.dueDay ?: next.dayOfMonth,
                    ),
                )
            }
            FormKind.LEASE -> {
                val next = date(text(Field.NEXT_DUE)) ?: today
                val previous = plan.leases.firstOrNull { it.id == id }
                val depStatus = LeaseDepositStatus.entries.firstOrNull { it.name == text(Field.DEPOSIT_STATUS) }
                    ?: if (text(Field.DEPOSIT_RETURNED).toBoolean()) LeaseDepositStatus.RETURNED else LeaseDepositStatus.HELD
                WalletItem.OfLease(
                    Lease(
                        id = id,
                        name = text(Field.NAME),
                        rentCents = money(Field.RENT),
                        chargesCents = money(Field.CHARGES),
                        nextDue = next,
                        endsOn = date(text(Field.ENDS_ON)),
                        depositCents = money(Field.DEPOSIT),
                        accountId = text(Field.ACCOUNT),
                        landlord = text(Field.LANDLORD),
                        dueDay = previous?.takeIf { it.nextDue == next }?.dueDay ?: next.dayOfMonth,
                        everyMonths = text(Field.EVERY_MONTHS).toIntOrNull() ?: 1,
                        partialPaidCents = previous?.takeIf { it.nextDue == next }?.partialPaidCents ?: 0L,
                        startsOn = date(text(Field.START_ON)),
                        contractType = LeaseContractType.entries.firstOrNull { it.name == text(Field.CONTRACT_TYPE) }
                            ?: LeaseContractType.OTHER,
                        noticeMonths = text(Field.NOTICE_MONTHS).toIntOrNull() ?: LeaseContractType.DefaultNoticeMonths,
                        annualIncreaseBps = rate(text(Field.ANNUAL_INCREASE)) ?: 0,
                        depositReturned = depStatus == LeaseDepositStatus.RETURNED,
                        address = text(Field.ADDRESS),
                        role = LeaseRole.entries.firstOrNull { it.name == text(Field.LEASE_ROLE) } ?: LeaseRole.TENANT,
                        paymentMethod = LeasePaymentMethod.entries.firstOrNull { it.name == text(Field.PAYMENT_METHOD) }
                            ?: LeasePaymentMethod.BANK_TRANSFER,
                        deductible730 = text(Field.DEDUCTIBLE_730).toBoolean(),
                        expectedAdjustmentCents = money(Field.EXPECTED_ADJUSTMENT),
                        depositStatus = depStatus,
                        depositDueOn = date(text(Field.DEPOSIT_DUE_ON)),
                        remindersEnabled = text(Field.REMINDERS_ENABLED) != "false",
                        reminderDaysBefore = text(Field.REMINDER_DAYS).toIntOrNull() ?: Lease.DefaultReminderDays,
                        sharedWithMembers = text(Field.SHARED_WITH_MEMBERS).toBoolean(),
                        flatTaxBps = rate(text(Field.FLAT_TAX_RATE)) ?: 0,
                        skippedDueDates = previous?.skippedDueDates.orEmpty(),
                    ),
                )
            }
        }
    }

    companion object {
        private const val DefaultClosing = 31
        private const val DefaultCharge = 15
        private val Required = setOf(
            Field.NAME, Field.ACCOUNT_TYPE, Field.CARD_TYPE, Field.LOAN_TYPE, Field.FROM, Field.TO, Field.AMOUNT,
            Field.RESIDUAL, Field.INSTALLMENT, Field.RENT,
        )
        private val MoneyPattern = Regex("^-?(\\d{1,3}(\\.\\d{3})+|\\d{1,9})([,.]\\d{1,2})?$")
        private val RatePattern = Regex("^\\d{1,2}([,.]\\d{1,2})?$")
        private val Grouped = Regex("^-?\\d{1,3}(\\.\\d{3})+(,\\d{1,2})?$")

        fun cents(raw: String): Long? {
            if (!MoneyPattern.matches(raw)) return null
            val plain = if (Grouped.matches(raw)) raw.replace(".", "") else raw
            return BigDecimal(plain.replace(',', '.')).setScale(2, RoundingMode.HALF_EVEN).movePointRight(2).toLong()
        }

        fun rate(raw: String): Int? =
            if (!RatePattern.matches(raw)) null else BigDecimal(raw.replace(',', '.')).movePointRight(2).toInt()

        fun date(raw: String): LocalDate? = try {
            LocalDate.parse(raw)
        } catch (_: DateTimeParseException) {
            null
        }

        private fun amount(cents: Long): String =
            if (cents == 0L) "" else BigDecimal.valueOf(cents, 2).toPlainString().replace('.', ',').removeSuffix(",00")

        private fun percent(bps: Int): String =
            if (bps == 0) "" else BigDecimal.valueOf(bps.toLong(), 2).stripTrailingZeros().toPlainString().replace('.', ',')

        fun blank(id: String, kind: FormKind, plan: FamilyPlan, today: LocalDate): WalletForm {
            val first = plan.accounts.firstOrNull()?.id.orEmpty()
            val values = mapOf(
                Field.ACCOUNT_TYPE to AccountKind.CHECKING.name,
                Field.CARD_TYPE to CardKind.CREDIT.name,
                Field.LOAN_TYPE to LoanKind.PERSONAL.name,
                Field.OPENING_DATE to today.toString(),
                Field.DATE to today.toString(),
                Field.NEXT_DUE to today.toString(),
                Field.ACCOUNT to if (kind == FormKind.LEASE) "" else first,
                Field.EVERY_MONTHS to "1",
                Field.CONTRACT_TYPE to LeaseContractType.OTHER.name,
                Field.NOTICE_MONTHS to LeaseContractType.DefaultNoticeMonths.toString(),
                Field.LEASE_ROLE to LeaseRole.TENANT.name,
                Field.PAYMENT_METHOD to LeasePaymentMethod.BANK_TRANSFER.name,
                Field.DEPOSIT_STATUS to LeaseDepositStatus.HELD.name,
                Field.REMINDERS_ENABLED to "true",
                Field.REMINDER_DAYS to Lease.DefaultReminderDays.toString(),
                Field.DEDUCTIBLE_730 to "false",
                Field.SHARED_WITH_MEMBERS to "false",
                Field.FROM to first,
                Field.TO to plan.accounts.getOrNull(1)?.id.orEmpty(),
                Field.CLOSING_DAY to DefaultClosing.toString(),
                Field.CHARGE_DAY to DefaultCharge.toString(),
                Field.RECEIVES_NOIPA to plan.accounts.none { it.receivesNoipa }.toString(),
                Field.INCLUDE_IN_BUDGET to (kind == FormKind.ACCOUNT).toString(),
            )
            return WalletForm(id, kind, isNew = true, values = values)
        }

        fun of(id: String, plan: FamilyPlan): WalletForm? {
            fun form(kind: FormKind, vararg values: Pair<Field, String>) = WalletForm(id, kind, false, mapOf(*values))
            plan.accounts.firstOrNull { it.id == id }?.let {
                return form(
                    FormKind.ACCOUNT, Field.NAME to it.name, Field.ACCOUNT_TYPE to it.kind.name,
                    Field.OPENING to amount(it.openingCents), Field.OPENING_DATE to it.openingDate.toString(),
                    Field.BANK to it.bank, Field.LAST_FOUR to it.lastFour,
                    Field.RECEIVES_NOIPA to it.receivesNoipa.toString(),
                    Field.INCLUDE_IN_BUDGET to it.countsInMonthlyBudget.toString(),
                )
            }
            plan.cards.firstOrNull { it.id == id }?.let {
                return form(
                    FormKind.CARD, Field.NAME to it.name, Field.CARD_TYPE to it.kind.name,
                    Field.ACCOUNT to it.accountId, Field.LAST_FOUR to it.lastFour, Field.LIMIT to amount(it.limitCents),
                    Field.CLOSING_DAY to it.closingDay.toString(), Field.CHARGE_DAY to it.chargeDay.toString(),
                    Field.INSTALLMENT to amount(it.installmentCents), Field.RATE to percent(it.rateBps),
                    Field.OPENING_DEBT to amount(it.openingDebtCents),
                    Field.INCLUDE_IN_BUDGET to it.countsInMonthlyBudget.toString(),
                )
            }
            plan.transfers.firstOrNull { it.id == id }?.let {
                return form(
                    FormKind.TRANSFER, Field.FROM to it.fromAccountId, Field.TO to it.toAccountId,
                    Field.AMOUNT to amount(it.amountCents), Field.DATE to it.date.toString(),
                )
            }
            plan.loans.firstOrNull { it.id == id }?.let {
                return form(
                    FormKind.LOAN, Field.NAME to it.name, Field.LOAN_TYPE to it.kind.name, Field.LENDER to it.lender,
                    Field.ORIGINAL to amount(it.originalCents), Field.RESIDUAL to amount(it.residualCents),
                    Field.INSTALLMENT to amount(it.installmentCents), Field.RATE to percent(it.rateBps),
                    Field.NEXT_DUE to it.nextDue.toString(), Field.ACCOUNT to it.accountId,
                )
            }
            return plan.leases.firstOrNull { it.id == id }?.let {
                form(
                    FormKind.LEASE, Field.NAME to it.name, Field.LANDLORD to it.landlord,
                    Field.RENT to amount(it.rentCents), Field.CHARGES to amount(it.chargesCents),
                    Field.DEPOSIT to amount(it.depositCents), Field.NEXT_DUE to it.nextDue.toString(),
                    Field.ENDS_ON to it.endsOn?.toString().orEmpty(), Field.ACCOUNT to it.accountId,
                    Field.EVERY_MONTHS to it.everyMonths.toString(),
                    Field.START_ON to it.startsOn?.toString().orEmpty(), Field.CONTRACT_TYPE to it.contractType.name,
                    Field.NOTICE_MONTHS to it.noticeMonths.coerceAtLeast(1).toString(),
                    Field.ANNUAL_INCREASE to percent(it.annualIncreaseBps),
                    Field.DEPOSIT_RETURNED to it.depositReturned.toString(),
                    Field.ADDRESS to it.address,
                    Field.LEASE_ROLE to it.role.name,
                    Field.PAYMENT_METHOD to it.paymentMethod.name,
                    Field.DEDUCTIBLE_730 to it.deductible730.toString(),
                    Field.EXPECTED_ADJUSTMENT to amount(it.expectedAdjustmentCents),
                    Field.DEPOSIT_STATUS to it.effectiveDepositStatus.name,
                    Field.DEPOSIT_DUE_ON to it.depositDueOn?.toString().orEmpty(),
                    Field.REMINDERS_ENABLED to it.remindersEnabled.toString(),
                    Field.REMINDER_DAYS to it.reminderDaysBefore.coerceAtLeast(1).toString(),
                    Field.SHARED_WITH_MEMBERS to it.sharedWithMembers.toString(),
                    Field.FLAT_TAX_RATE to percent(it.flatTaxBps),
                )
            }
        }
    }
}
