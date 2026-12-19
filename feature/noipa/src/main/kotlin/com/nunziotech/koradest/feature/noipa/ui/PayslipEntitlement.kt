package com.nunziotech.koradest.feature.noipa.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.designsystem.help.Certainty
import com.nunziotech.koradest.core.designsystem.help.Entitlement
import com.nunziotech.koradest.core.designsystem.help.HelpText
import com.nunziotech.koradest.core.designsystem.rich.HiddenAmount
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.domain.calc.PayslipLineExplainer
import com.nunziotech.koradest.core.domain.calc.PayslipLineTopic
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.feature.noipa.R
import java.time.LocalDate

@Composable
internal fun rememberPayslipEntitlement(payslip: Payslip, hidden: Boolean): Entitlement {
    val recoveries = remember(payslip) {
        payslip.deductions.filter {
            PayslipLineExplainer.classify(it.description) == PayslipLineTopic.ARREARS_OR_ADJUSTMENT
        }
    }
    val today = remember { LocalDate.now() }
    val date = payslip.payableOn
    val dateText = when {
        date == null -> stringResource(R.string.noipa_ent_date_unknown)
        date.isAfter(today) -> stringResource(R.string.noipa_ent_expected_on, shortDate(date))
        else -> stringResource(R.string.noipa_ent_paid_on, shortDate(date))
    }
    val gross = if (hidden) HiddenAmount else MoneyFormatter.format(payslip.grossCents)
    val deducted = if (hidden) HiddenAmount else MoneyFormatter.format(payslip.deductionsCents)
    return Entitlement(
        title = stringResource(R.string.noipa_ent_title),
        amountCents = payslip.netCents,
        dateText = dateText,
        reason = stringResource(R.string.noipa_ent_reason, gross, deducted),
        repayCents = recoveries.sumOf { it.amountCents },
        repayReason = recoveries.takeIf { it.isNotEmpty() }
            ?.joinToString(", ") { it.description }
            ?.let { stringResource(R.string.noipa_ent_repay_reason, it) },
        certainty = Certainty.CONFIRMED,
        amountHelp = HelpText(
            title = stringResource(R.string.noipa_ent_title),
            body = stringResource(R.string.noipa_ent_amount_help_body),
            why = stringResource(R.string.noipa_ent_amount_help_why),
        ),
        reasonHelp = HelpText(
            title = stringResource(R.string.noipa_ent_reason_help_title),
            body = stringResource(R.string.noipa_ent_reason_help_body),
        ),
        repayHelp = HelpText(
            title = stringResource(R.string.noipa_ent_repay_help_title),
            body = stringResource(R.string.noipa_ent_repay_help_body),
            why = stringResource(R.string.noipa_ent_repay_help_why),
        ),
        certaintyHelp = HelpText(
            title = stringResource(R.string.noipa_ent_certainty_help_title),
            body = stringResource(R.string.noipa_ent_certainty_help_body),
        ),
    )
}
