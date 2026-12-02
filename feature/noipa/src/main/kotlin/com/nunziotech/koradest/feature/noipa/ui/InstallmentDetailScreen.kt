package com.nunziotech.koradest.feature.noipa.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.ExplainCard
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.designsystem.rich.GroupTitle
import com.nunziotech.koradest.core.designsystem.rich.ListRow
import com.nunziotech.koradest.core.designsystem.rich.SummaryCard
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.rich.monthTitle
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.domain.calc.SchoolInstallment
import com.nunziotech.koradest.core.domain.calc.SchoolPayment
import com.nunziotech.koradest.core.domain.calc.SchoolRecords
import com.nunziotech.koradest.core.model.PaymentDetail
import com.nunziotech.koradest.feature.noipa.NoipaEvent
import com.nunziotech.koradest.feature.noipa.NoipaUiState
import com.nunziotech.koradest.feature.noipa.R
import java.time.LocalDate
import java.time.YearMonth

@Composable
internal fun InstallmentDetailScreen(
    period: YearMonth,
    state: NoipaUiState,
    snackbar: SnackbarHostState,
    onEvent: (NoipaEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hidden = state.amountsHidden
    val entries = SchoolRecords.installments(state.archive.school).filter { it.period == period }
    val allPayments = SchoolRecords.payments(state.archive.school)
    val linked = SchoolRecords.paymentsForInstallment(period, allPayments)
    val details = state.archive.payments.associateBy { it.reference }
    val contracts = SchoolRecords.contractsForPeriod(period, SchoolRecords.contracts(state.archive.school))
    val primary = linked.firstOrNull()
    val primaryDetail = primary?.reference?.let { details[it] }
        ?: entries.firstNotNullOfOrNull { it.reference?.let(details::get) }
    val totalCents = entries.sumOf { it.amountCents }
    val payMonths = (linked.map { it.paidIn } + period).distinct()
    val payslips = state.snapshot.payslips.filter { it.referenceMonth in payMonths }
    val reversed = linked.any { payment ->
        val item = details[payment.reference]
        item != null && (item.cancelled || item.reversalDate.isNotBlank())
    }
    val statusText = installmentStatusLabel(entries, primary)
    val summarySupporting = when {
        primary != null && primaryDetail != null -> dueSentence(primary, primaryDetail, state.today)
        primary != null && statusText.isNotBlank() -> statusText
        primary != null -> stringResource(R.string.noipa_installment_authorized_waiting)
        statusText.isNotBlank() -> statusText
        else -> stringResource(R.string.noipa_installment_pending)
    }
    ScreenScaffold(
        title = stringResource(R.string.noipa_installment_detail),
        modifier = modifier,
        onBack = { onEvent(NoipaEvent.InstallmentSelected(null)) },
        snackbarHostState = snackbar,
        actions = { NoipaAmountsToggle(hidden) { onEvent(NoipaEvent.AmountsToggled) } },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            item(key = "summary") {
                SummaryCard(
                    label = stringResource(R.string.noipa_installment_competence, monthTitle(period)),
                    value = formatAmount(totalCents, hidden),
                    colors = Gradients.Ocean,
                    icon = Icons.Filled.EventRepeat,
                    supporting = summarySupporting,
                )
            }
            if (state.detailLoading) {
                item(key = "loading") { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
            }
            if (reversed) {
                item(key = "warning") {
                    ListRow(
                        icon = Icons.Filled.Warning,
                        accent = Accent.TERTIARY,
                        title = stringResource(R.string.noipa_reversed_title),
                        subtitle = stringResource(R.string.noipa_reversed_message),
                    )
                }
            }
            item(key = "timeline") {
                InstallmentTimeline(
                    period = period,
                    statusText = statusText,
                    hasOrder = primary != null,
                    detail = primaryDetail,
                    today = state.today,
                )
            }
            if (linked.isEmpty()) {
                item(key = "no-order") {
                    ExplainCard(
                        icon = Icons.Filled.Info,
                        accent = Accent.SECONDARY,
                        title = stringResource(R.string.noipa_installment_no_order_title),
                        message = stringResource(R.string.noipa_installment_no_order_message),
                        more = stringResource(R.string.noipa_installment_no_order_more),
                    )
                }
            } else if (linked.size == 1 && primary != null) {
                item(key = "amounts") {
                    val net = primaryDetail?.netCents ?: primary.amountCents
                    DetailCard(
                        title = stringResource(R.string.noipa_amounts),
                        hint = stringResource(R.string.noipa_amounts_hint),
                        rows = listOf(
                            R.string.noipa_installment_amount to formatAmount(totalCents, hidden),
                            R.string.noipa_net to formatAmount(net, hidden),
                            R.string.noipa_irpef to primaryDetail?.irpefCents?.let { formatAmount(it, hidden) }.orEmpty(),
                        ),
                    )
                }
                item(key = "order") {
                    DetailCard(
                        title = stringResource(R.string.noipa_payment_data),
                        rows = listOf(
                            R.string.noipa_status to primary.status,
                            R.string.noipa_emission_type to sentence(primary.description),
                            R.string.noipa_paid_month to monthTitle(primary.paidIn),
                            R.string.noipa_competence to monthTitle(primary.competence),
                            R.string.noipa_emission_month to primaryDetail?.emissionMonth.orEmpty(),
                            R.string.noipa_emission_number to primary.reference?.emission.orEmpty(),
                            R.string.noipa_enrolment to primary.reference?.enrolment.orEmpty(),
                        ),
                    )
                }
                if (primaryDetail != null) {
                    item(key = "bank") { PaymentBankCard(primaryDetail) }
                    item(key = "accounting") { PaymentAccountingCard(primaryDetail) }
                    if (primaryDetail.contracts.isNotEmpty()) {
                        item(key = "order-contracts") {
                            TableCard(
                                title = stringResource(R.string.noipa_related_contracts),
                                rows = primaryDetail.contracts.map { it.joinToString(" \u00b7 ") },
                            )
                        }
                    }
                    if (primaryDetail.reductions.isNotEmpty()) {
                        item(key = "order-reductions") {
                            TableCard(
                                title = stringResource(R.string.noipa_reductions),
                                rows = primaryDetail.reductions.map { it.joinToString(" \u00b7 ") },
                            )
                        }
                    }
                }
                primary.reference?.let { ref ->
                    item(key = "open-order") {
                        ListRow(
                            icon = Icons.Filled.Payments,
                            accent = Accent.SECONDARY,
                            title = stringResource(R.string.noipa_installment_open_order),
                            subtitle = listOf(sentence(primary.description), primary.status)
                                .filter { it.isNotBlank() }.joinToString(" \u00b7 "),
                            onClick = { onEvent(NoipaEvent.PaymentSelected(ref)) },
                        ) { Icon(Icons.Filled.ChevronRight, contentDescription = null) }
                    }
                }
            } else {
                item(key = "orders-title") { GroupTitle(stringResource(R.string.noipa_installment_linked_orders)) }
                items(linked.size, key = { "order-$it" }) { index ->
                    val payment = linked[index]
                    val detail = details[payment.reference]
                    ListRow(
                        icon = Icons.Filled.Payments,
                        accent = Accent.SECONDARY,
                        title = formatAmount(detail?.netCents ?: payment.amountCents, hidden),
                        subtitle = listOf(sentence(payment.description), payment.status, monthTitle(payment.paidIn))
                            .filter { it.isNotBlank() }.joinToString(" \u00b7 "),
                        highlight = detail?.let { it.collectedOn ?: it.payableOn }
                            ?.let { creditLabel(it, state.today) }
                            ?: stringResource(R.string.noipa_credit_open),
                        onClick = payment.reference?.let { ref -> { onEvent(NoipaEvent.PaymentSelected(ref)) } },
                    ) { Icon(Icons.Filled.ChevronRight, contentDescription = null) }
                }
            }
            val extraRows = entries.map { item ->
                (listOf(formatAmount(item.amountCents, hidden)) + item.details).joinToString(" \u00b7 ")
            }
            if (entries.size > 1 || entries.any { it.details.isNotEmpty() }) {
                item(key = "entries") {
                    TableCard(
                        title = stringResource(R.string.noipa_installment_entries),
                        rows = extraRows,
                    )
                }
            }
            if (contracts.isNotEmpty()) {
                item(key = "contracts-title") { GroupTitle(stringResource(R.string.noipa_installment_contracts)) }
                items(contracts.size, key = { "contract-$it" }) { index ->
                    val contract = contracts[index]
                    ListRow(
                        icon = Icons.Filled.School,
                        accent = Accent.PRIMARY,
                        title = contract.kind.ifBlank { contract.schoolCode },
                        subtitle = listOf(
                            stringResource(R.string.noipa_period, shortDate(contract.start), shortDate(contract.end)),
                            contract.schoolCode,
                            contract.weeklyHours,
                        ).filter { it.isNotBlank() }.joinToString(" \u00b7 "),
                        highlight = contract.status.takeIf { it.isNotBlank() },
                    )
                }
            }
            if (payslips.isNotEmpty()) {
                items(payslips.size, key = { "payslip-${payslips[it].id}" }) { index ->
                    val payslip = payslips[index]
                    ListRow(
                        icon = Icons.Filled.PictureAsPdf,
                        accent = Accent.PRIMARY,
                        title = stringResource(R.string.noipa_related_payslip),
                        subtitle = listOf(monthTitle(payslip.referenceMonth), payslip.issueType)
                            .filter { it.isNotBlank() }.joinToString(" \u00b7 "),
                        onClick = { onEvent(NoipaEvent.PayslipSelected(payslip.id)) },
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                            if (payslip.netCents > 0L) {
                                Text(formatAmount(payslip.netCents, hidden), style = MaterialTheme.typography.titleSmall)
                            }
                            Icon(Icons.Filled.ChevronRight, contentDescription = null)
                        }
                    }
                }
            }
            val missingDetail = linked.isEmpty() || linked.any { it.reference != null && details[it.reference] == null }
            if (missingDetail && !state.detailLoading) {
                item(key = "missing") { Explanation(stringResource(R.string.noipa_detail_missing)) }
                item(key = "update") {
                    Button(
                        onClick = { onEvent(NoipaEvent.RefreshClicked) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
                    ) { Text(stringResource(R.string.noipa_update)) }
                }
            }
        }
    }
}

private fun installmentStatusLabel(entries: List<SchoolInstallment>, primary: SchoolPayment?): String {
    val paymentStatus = primary?.let {
        listOf(it.status, sentence(it.description)).filter { part -> part.isNotBlank() }.joinToString(" \u00b7 ")
    }.orEmpty()
    if (paymentStatus.isNotBlank()) return paymentStatus
    return entries.firstOrNull { it.status.isNotBlank() }?.status.orEmpty()
}

@Composable
private fun InstallmentTimeline(
    period: YearMonth,
    statusText: String,
    hasOrder: Boolean,
    detail: PaymentDetail?,
    today: LocalDate,
) {
    val due = detail?.payableOn
    val collected = detail?.collectedOn
    SurfaceCard {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            Text(stringResource(R.string.noipa_installment_progress), style = MaterialTheme.typography.titleMedium)
            Step(
                done = true,
                title = stringResource(R.string.noipa_step_accrued),
                value = monthTitle(period),
            )
            Step(
                done = hasOrder || statusText.isNotBlank(),
                title = stringResource(R.string.noipa_step_authorization),
                value = statusText.ifBlank { stringResource(R.string.noipa_not_issued_yet) },
            )
            Step(
                done = collected != null || (due != null && !due.isAfter(today)),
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
