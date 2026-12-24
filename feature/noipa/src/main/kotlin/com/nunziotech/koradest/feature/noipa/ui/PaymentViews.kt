package com.nunziotech.koradest.feature.noipa.ui

import androidx.compose.foundation.layout.Arrangement
import com.nunziotech.koradest.core.designsystem.component.ExpressiveLinearProgress
import com.nunziotech.koradest.core.designsystem.component.ExpressiveIconButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.GlassPill
import com.nunziotech.koradest.core.designsystem.rich.GradientCard
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.designsystem.rich.LabelValue
import com.nunziotech.koradest.core.designsystem.rich.ListRow
import com.nunziotech.koradest.core.designsystem.rich.OnGradient
import com.nunziotech.koradest.core.designsystem.rich.SummaryCard
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.rich.monthTitle
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.FittedSingleLineText
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.designsystem.theme.isLargeFontScale
import com.nunziotech.koradest.core.domain.calc.SchoolPayment
import com.nunziotech.koradest.core.model.PaymentDetail
import com.nunziotech.koradest.feature.noipa.NoipaEvent
import com.nunziotech.koradest.feature.noipa.NoipaUiState
import com.nunziotech.koradest.feature.noipa.R
import java.time.LocalDate
import java.time.temporal.ChronoUnit

internal fun formatAmount(cents: Long, hidden: Boolean): String = if (hidden) HiddenAmount else MoneyFormatter.format(cents)

@Composable
internal fun NoipaAmountsToggle(hidden: Boolean, onToggle: () -> Unit) {
    ExpressiveIconButton(onClick = onToggle) {
        Icon(
            imageVector = if (hidden) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
            contentDescription = stringResource(
                if (hidden) R.string.noipa_show_amounts else R.string.noipa_hide_amounts,
            ),
        )
    }
}

@Composable
internal fun UpcomingPaymentCard(
    payment: SchoolPayment,
    detail: PaymentDetail?,
    today: LocalDate,
    hidden: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val due = detail?.payableOn
    val days = due?.let { ChronoUnit.DAYS.between(today, it).toInt() }
    val whenText = when {
        due == null -> monthTitle(payment.paidIn)
        days != null && days > 0 -> pluralStringResource(R.plurals.noipa_due_in_days, days, shortDate(due), days)
        else -> stringResource(R.string.noipa_due_on, shortDate(due))
    }
    GradientCard(colors = Gradients.Ocean, modifier = modifier, watermark = Icons.Filled.Schedule, onClick = onClick) {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            Text(stringResource(R.string.noipa_upcoming_title), style = MaterialTheme.typography.labelLarge, color = OnGradient)
            FittedSingleLineText(
                text = formatAmount(payment.amountCents, hidden),
                style = MaterialTheme.typography.headlineLarge,
                color = OnGradient,
            )
            GlassPill(whenText, icon = Icons.Filled.Schedule)
            Text(sentence(payment.description), style = MaterialTheme.typography.bodyMedium, color = OnGradient)
        }
    }
}

internal fun sentence(raw: String): String = raw.lowercase().replaceFirstChar { it.titlecase() }

@Composable
internal fun PaymentDetailScreen(
    payment: SchoolPayment,
    state: NoipaUiState,
    snackbar: SnackbarHostState,
    onEvent: (NoipaEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hidden = state.amountsHidden
    val detail = state.archive.payments.firstOrNull { it.reference == payment.reference }
    val payslips = state.snapshot.payslips.filter { it.referenceMonth == payment.paidIn }
    val payslip = payslips.firstOrNull { it.netCents == payment.amountCents } ?: payslips.singleOrNull()
    val installments = state.derived.installments.filter { it.period == payment.competence }
    val previous = state.derived.payments
        .filter { it.paidIn < payment.paidIn && it.description == payment.description }
        .maxByOrNull { it.paidIn }
    val amount = detail?.netCents ?: payment.amountCents
    ScreenScaffold(
        title = stringResource(R.string.noipa_payment_detail),
        modifier = modifier,
        onBack = { onEvent(NoipaEvent.PaymentSelected(null)) },
        snackbarHostState = snackbar,
        actions = { NoipaAmountsToggle(hidden) { onEvent(NoipaEvent.AmountsToggled) } },
    ) { padding ->
        ResponsiveDetailContainer(modifier = Modifier.padding(padding)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(Spacing.M),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
            item(key = "amount") {
                SummaryCard(
                    label = sentence(payment.description),
                    value = formatAmount(amount, hidden),
                    colors = Gradients.Ocean,
                    icon = Icons.Filled.Payments,
                    supporting = dueSentence(payment, detail, state.today),
                )
            }
            if (state.detailLoading) {
                item(key = "loading") { ExpressiveLinearProgress(modifier = Modifier.fillMaxWidth()) }
            }
            if (detail != null && (detail.cancelled || detail.reversalDate.isNotBlank())) {
                item(key = "warning") {
                    ListRow(
                        icon = Icons.Filled.Warning,
                        accent = Accent.TERTIARY,
                        title = stringResource(R.string.noipa_reversed_title),
                        subtitle = stringResource(R.string.noipa_reversed_message),
                    )
                }
            }
            item(key = "timeline") { Timeline(payment, detail, state.today) }
            if (payslip != null) {
                item(key = "payslip") {
                    ListRow(
                        icon = Icons.Filled.PictureAsPdf,
                        accent = Accent.PRIMARY,
                        title = stringResource(R.string.noipa_related_payslip),
                        subtitle = monthTitle(payslip.referenceMonth),
                        onClick = { onEvent(NoipaEvent.PayslipSelected(payslip.id)) },
                    ) { Icon(Icons.Filled.ChevronRight, contentDescription = null) }
                }
            }
            item(key = "amounts") {
                DetailCard(
                    title = stringResource(R.string.noipa_amounts),
                    hint = stringResource(R.string.noipa_amounts_hint),
                    rows = listOf(
                        R.string.noipa_net to formatAmount(amount, hidden),
                        R.string.noipa_irpef to detail?.irpefCents?.let { formatAmount(it, hidden) }.orEmpty(),
                        R.string.noipa_previous_same_kind to previous?.let {
                            monthTitle(it.paidIn) + " \u00b7 " + formatAmount(it.amountCents, hidden)
                        }.orEmpty(),
                        R.string.noipa_difference to previous?.let {
                            if (hidden) HiddenAmount else {
                                val difference = amount - it.amountCents
                                (if (difference > 0L) "+" else "") + MoneyFormatter.format(difference)
                            }
                        }.orEmpty(),
                    ),
                )
            }
            item(key = "order") {
                DetailCard(
                    title = stringResource(R.string.noipa_payment_data),
                    rows = listOf(
                        R.string.noipa_status to payment.status,
                        R.string.noipa_emission_type to sentence(payment.description),
                        R.string.noipa_paid_month to monthTitle(payment.paidIn),
                        R.string.noipa_competence to monthTitle(payment.competence),
                        R.string.noipa_emission_month to detail?.emissionMonth.orEmpty(),
                        R.string.noipa_emission_number to payment.reference?.emission.orEmpty(),
                        R.string.noipa_enrolment to payment.reference?.enrolment.orEmpty(),
                    ),
                )
            }
            if (detail != null) {
                item(key = "bank") { PaymentBankCard(detail) }
                item(key = "accounting") { PaymentAccountingCard(detail) }
            }
            if (installments.isNotEmpty()) {
                item(key = "installments") {
                    TableCard(
                        title = stringResource(R.string.noipa_installments_of, monthTitle(payment.competence)),
                        rows = installments.map { formatAmount(it.amountCents, hidden) },
                    )
                }
            }
            if (detail != null && detail.contracts.isNotEmpty()) {
                item(key = "contracts") {
                    TableCard(
                        title = stringResource(R.string.noipa_related_contracts),
                        rows = detail.contracts.map { it.joinToString(" \u00b7 ") },
                    )
                }
            }
            if (detail != null && detail.reductions.isNotEmpty()) {
                item(key = "reductions") {
                    TableCard(
                        title = stringResource(R.string.noipa_reductions),
                        rows = detail.reductions.map { it.joinToString(" \u00b7 ") },
                    )
                }
            }
            if (detail == null && !state.detailLoading) {
                item(key = "missing") { Explanation(stringResource(R.string.noipa_detail_missing)) }
                item(key = "update") {
                    ExpressiveButton(
                        onClick = { onEvent(NoipaEvent.RefreshClicked) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
                    ) { Text(stringResource(R.string.noipa_update)) }
                }
            }
        }
        }
    }
}

@Composable
internal fun PaymentBankCard(detail: PaymentDetail) {
    DetailCard(
        title = stringResource(R.string.noipa_credit_to),
        rows = listOf(
            R.string.noipa_method to detail.method,
            R.string.noipa_bank to detail.bank,
            R.string.noipa_branch to detail.branch,
            R.string.noipa_iban_prefix to detail.ibanPrefix,
            R.string.noipa_abi_cab to detail.abiCab,
            R.string.noipa_account to detail.accountLastFour.takeIf { it.isNotBlank() }
                ?.let { stringResource(R.string.noipa_account_ending, it) }.orEmpty(),
        ),
    )
    val latestDiffers = (detail.latestAccountLastFour.isNotBlank() && detail.latestAccountLastFour != detail.accountLastFour) ||
        (detail.latestBank.isNotBlank() && detail.latestBank != detail.bank)
    if (latestDiffers) {
        DetailCard(
            title = stringResource(R.string.noipa_latest_credit_to),
            rows = listOf(
                R.string.noipa_method to detail.latestMethod,
                R.string.noipa_bank to detail.latestBank,
                R.string.noipa_branch to detail.latestBranch,
                R.string.noipa_iban_prefix to detail.latestIbanPrefix,
                R.string.noipa_abi_cab to detail.latestAbiCab,
                R.string.noipa_account to detail.latestAccountLastFour.takeIf { it.isNotBlank() }
                    ?.let { stringResource(R.string.noipa_account_ending, it) }.orEmpty(),
            ),
        )
    }
}

@Composable
internal fun PaymentAccountingCard(detail: PaymentDetail) {
    DetailCard(
        title = stringResource(R.string.noipa_accounting),
        hint = stringResource(R.string.noipa_accounting_hint),
        help = com.nunziotech.koradest.core.designsystem.help.HelpText(
            title = stringResource(R.string.noipa_accounting),
            body = stringResource(R.string.noipa_accounting_help_body),
            why = stringResource(R.string.noipa_accounting_help_why),
        ),
        rows = listOf(
            R.string.noipa_rata_payable_on to detail.payableOn?.let(::shortDate).orEmpty(),
            R.string.noipa_collected_date to detail.collectedOn?.let(::shortDate).orEmpty(),
            R.string.noipa_order_number to detail.orderNumber,
            R.string.noipa_receipt to detail.receipt,
            R.string.noipa_office_code to detail.officeCode,
            R.string.noipa_chapter to detail.chapter,
            R.string.noipa_spending_code to detail.spendingCode,
            R.string.noipa_bank_of_italy to detail.bankOfItalyId,
            R.string.noipa_mandate to detail.mandateNumber,
            R.string.noipa_reversal_code to detail.reversalCode,
            R.string.noipa_reversal_date to detail.reversalDate,
        ),
    )
}

@Composable
internal fun dueSentence(payment: SchoolPayment, detail: PaymentDetail?, today: LocalDate): String {
    val collected = detail?.effectiveCollectedOn(today)
    val due = detail?.payableOn ?: detail?.collectedOn
    return when {
        collected != null -> stringResource(R.string.noipa_collected_on, shortDate(collected))
        due == null -> stringResource(R.string.noipa_expected_month, monthTitle(payment.paidIn))
        due.isAfter(today) ->
            pluralStringResource(R.plurals.noipa_due_in_days, ChronoUnit.DAYS.between(today, due).toInt(), shortDate(due), ChronoUnit.DAYS.between(today, due).toInt())
        else -> stringResource(R.string.noipa_payable_since, shortDate(due))
    }
}

@Composable
private fun Timeline(payment: SchoolPayment, detail: PaymentDetail?, today: LocalDate) {
    val due = detail?.payableOn ?: detail?.collectedOn
    val collected = detail?.effectiveCollectedOn(today)
    SurfaceCard {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            Text(stringResource(R.string.noipa_when), style = MaterialTheme.typography.titleMedium)
            Step(
                done = true,
                title = stringResource(R.string.noipa_step_issued),
                value = detail?.emissionMonth?.takeIf { it.isNotBlank() } ?: monthTitle(payment.paidIn),
            )
            Step(
                done = collected != null || due != null && !due.isAfter(today),
                title = stringResource(R.string.noipa_step_payable),
                value = due?.let(::shortDate) ?: stringResource(R.string.noipa_date_unknown),
            )
            Step(
                done = collected != null,
                title = stringResource(R.string.noipa_step_collected),
                value = collected?.let(::shortDate) ?: stringResource(R.string.noipa_waiting),
            )
        }
    }
}

@Composable
internal fun Step(done: Boolean, title: String, value: String) {
    val largeFont = isLargeFontScale()
    Row(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(Spacing.S),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (done) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
            contentDescription = stringResource(if (done) R.string.noipa_step_done else R.string.noipa_step_pending),
            tint = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        )
        if (largeFont) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                Text(value, style = MaterialTheme.typography.titleSmall)
            }
        } else {
            Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(value, style = MaterialTheme.typography.titleSmall)
        }
    }
}

@Composable
internal fun DetailCard(
    title: String,
    rows: List<Pair<Int, String>>,
    hint: String? = null,
    help: com.nunziotech.koradest.core.designsystem.help.HelpText? = null,
) {
    val shown = rows.filter { it.second.isNotBlank() }
    if (shown.isEmpty()) return
    SurfaceCard {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (help != null) {
                    com.nunziotech.koradest.core.designsystem.help.InfoHelp(help)
                }
            }
            if (hint != null) Explanation(hint)
            shown.forEach { (label, value) -> LabelValue(stringResource(label), value) }
        }
    }
}

@Composable
internal fun TableCard(title: String, rows: List<String>) {
    SurfaceCard {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            rows.forEach { Text(it, style = MaterialTheme.typography.bodyLarge) }
        }
    }
}
