package com.nunziotech.koradest.feature.famiglia

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.help.HelpText
import com.nunziotech.koradest.module.family.MoneyFlow
import com.nunziotech.koradest.module.family.PaymentMethod
import com.nunziotech.koradest.module.family.PaymentStatus

@StringRes
internal fun statusLabel(status: PaymentStatus, flow: MoneyFlow): Int = when (flow) {
    MoneyFlow.EXPENSE -> when (status) {
        PaymentStatus.TO_PAY -> R.string.famiglia_pay_to_pay
        PaymentStatus.PARTIAL -> R.string.famiglia_pay_partial
        PaymentStatus.PAID -> R.string.famiglia_pay_paid
        PaymentStatus.SKIPPED -> R.string.famiglia_pay_skipped
    }
    MoneyFlow.INCOME -> when (status) {
        PaymentStatus.TO_PAY -> R.string.famiglia_in_to_pay
        PaymentStatus.PARTIAL -> R.string.famiglia_in_partial
        PaymentStatus.PAID -> R.string.famiglia_in_paid
        PaymentStatus.SKIPPED -> R.string.famiglia_pay_skipped
    }
}

@StringRes
internal fun methodLabel(method: PaymentMethod): Int = when (method) {
    PaymentMethod.CASH -> R.string.famiglia_method_cash
    PaymentMethod.CARD -> R.string.famiglia_method_card
    PaymentMethod.BANK_TRANSFER -> R.string.famiglia_method_transfer
    PaymentMethod.DIRECT_DEBIT -> R.string.famiglia_method_debit
    PaymentMethod.OTHER -> R.string.famiglia_method_other
}

@Composable
internal fun help(@StringRes title: Int, @StringRes body: Int, @StringRes why: Int): HelpText =
    HelpText(stringResource(title), stringResource(body), stringResource(why))
