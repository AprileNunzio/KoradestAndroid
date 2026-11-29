package com.nunziotech.koradest.feature.noipa.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.domain.calc.SchoolPayment
import com.nunziotech.koradest.core.model.PaymentDetail
import com.nunziotech.koradest.feature.noipa.R
import java.time.LocalDate
import java.time.temporal.ChronoUnit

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
        days != null && days > 0 -> stringResource(R.string.noipa_due_in_days, shortDate(due), days)
        else -> stringResource(R.string.noipa_due_on, shortDate(due))
    }
    GradientCard(colors = Gradients.Ocean, modifier = modifier, watermark = Icons.Filled.Schedule, onClick = onClick) {
        Column(modifier = Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            Text(stringResource(R.string.noipa_upcoming_title), style = MaterialTheme.typography.labelLarge, color = OnGradient)
            Text(
                text = if (hidden) "•••••" else MoneyFormatter.format(payment.amountCents),
                style = MaterialTheme.typography.displaySmall,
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
    detail: PaymentDetail?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ScreenScaffold(title = stringResource(R.string.noipa_payment_detail), modifier = modifier, onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            item(key = "amount") {
                SummaryCard(
                    label = sentence(payment.description),
                    value = MoneyFormatter.format(detail?.netCents ?: payment.amountCents),
                    colors = Gradients.Ocean,
                    icon = Icons.Filled.Payments,
                    supporting = monthTitle(payment.paidIn),
                )
            }
            item(key = "order") {
                DetailCard(
                    title = stringResource(R.string.noipa_payment_data),
                    rows = listOf(
                        R.string.noipa_status to payment.status,
                        R.string.noipa_competence to monthTitle(payment.competence),
                        R.string.noipa_payable to detail?.payableOn?.let(::shortDate).orEmpty(),
                        R.string.noipa_collected to detail?.collectedOn?.let(::shortDate).orEmpty(),
                        R.string.noipa_irpef to detail?.irpefCents?.let { MoneyFormatter.format(it) }.orEmpty(),
                        R.string.noipa_order_number to detail?.orderNumber.orEmpty(),
                        R.string.noipa_office_code to detail?.officeCode.orEmpty(),
                        R.string.noipa_receipt to detail?.receipt.orEmpty(),
                    ),
                )
            }
            if (detail != null && (detail.bank.isNotBlank() || detail.accountLastFour.isNotBlank())) {
                item(key = "bank") {
                    DetailCard(
                        title = stringResource(R.string.noipa_credit_to),
                        rows = listOf(
                            R.string.noipa_method to detail.method,
                            R.string.noipa_bank to detail.bank,
                            R.string.noipa_branch to detail.branch,
                            R.string.noipa_account to detail.accountLastFour.takeIf { it.isNotBlank() }
                                ?.let { stringResource(R.string.noipa_account_ending, it) }.orEmpty(),
                        ),
                    )
                }
            }
            if (detail == null) {
                item(key = "missing") { Explanation(stringResource(R.string.noipa_detail_missing)) }
            }
        }
    }
}

@Composable
private fun DetailCard(title: String, rows: List<Pair<Int, String>>) {
    SurfaceCard {
        Column(modifier = Modifier.padding(Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            rows.filter { it.second.isNotBlank() }.forEach { (label, value) -> LabelValue(stringResource(label), value) }
        }
    }
}
