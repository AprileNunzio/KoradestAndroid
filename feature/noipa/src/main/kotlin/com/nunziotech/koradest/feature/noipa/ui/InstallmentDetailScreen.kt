package com.nunziotech.koradest.feature.noipa.ui

import androidx.compose.foundation.layout.Arrangement
import com.nunziotech.koradest.core.designsystem.component.ExpressiveLinearProgress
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
    val periodKey = SchoolRecords.periodKey(period)
    val installmentDetail = state.derived.installmentDetailsByKey[periodKey]
    val details = state.derived.paymentDetailsByRef
    val report = state.derived.installmentReports.firstOrNull { it.period == period }
        ?: SchoolRecords.evaluateInstallment(
            period = period,
            entries = state.derived.installments.filter { it.period == period },
            allPayments = state.derived.payments,
            detailsByRef = details,
            payslips = state.snapshot.payslips,
            allContracts = state.derived.contracts,
            today = state.today,
            installmentDetail = installmentDetail,
        )
    val entries = report.entries
    val linked = report.linkedPayments
    val contracts = report.linkedContracts
    val primary = linked.firstOrNull()
    val primaryDetail = primary?.reference?.let { details[it] }
        ?: entries.firstNotNullOfOrNull { it.reference?.let(details::get) }
    val totalCents = report.totalAmountCents
        .takeIf { it > 0L }
        ?: installmentDetail?.estimatedNetCents
        ?: installmentDetail?.grossCents
        ?: 0L
    val payMonths = (linked.map { it.paidIn } + period).distinct()
    val payslips = state.snapshot.payslips.filter { it.referenceMonth in payMonths }
    val reversed = linked.any { payment ->
        val item = details[payment.reference]
        item != null && (item.cancelled || item.reversalDate.isNotBlank())
    }
    val statusText = installmentDetail?.processingStatus?.takeIf { it.isNotBlank() }
        ?: installmentStatusLabel(entries, primary)
    val stageText = stringResource(installmentStageLabel(report.stage))
    val summarySupporting = when {
        report.isPaid && report.collectedOn != null -> stringResource(R.string.noipa_collected_on, shortDate(report.collectedOn!!))
        primary != null && primaryDetail != null -> dueSentence(primary, primaryDetail, state.today)
        installmentDetail?.schoolAuthDate != null -> stringResource(
            R.string.noipa_installment_school_auth_on,
            stageText,
            shortDate(installmentDetail.schoolAuthDate!!),
        )
        report.isArrears -> "${stringResource(R.string.noipa_installment_arrears_tag)} · $stageText"
        statusText.isNotBlank() -> "$stageText · $statusText"
        else -> stageText
    }
    val summaryAmount = if (totalCents > 0L) {
        formatAmount(totalCents, hidden)
    } else {
        stringResource(R.string.noipa_installment_amount_pending)
    }
    ScreenScaffold(
        title = stringResource(R.string.noipa_installment_detail),
        modifier = modifier,
        onBack = { onEvent(NoipaEvent.InstallmentSelected(null)) },
        snackbarHostState = snackbar,
        actions = { NoipaAmountsToggle(hidden) { onEvent(NoipaEvent.AmountsToggled) } },
    ) { padding ->
        ResponsiveDetailContainer(modifier = Modifier.padding(padding)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(Spacing.M),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
            item(key = "summary") {
                SummaryCard(
                    label = stringResource(R.string.noipa_installment_competence, monthTitle(period)),
                    value = summaryAmount,
                    colors = if (report.isArrears) Gradients.Sunset else Gradients.Ocean,
                    icon = Icons.Filled.EventRepeat,
                    supporting = summarySupporting,
                )
            }
            if (state.detailLoading) {
                item(key = "loading") { ExpressiveLinearProgress(modifier = Modifier.fillMaxWidth()) }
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
                    report = report,
                    schoolAuthDate = installmentDetail?.schoolAuthDate,
                    today = state.today,
                )
            }
            if (installmentDetail != null) {
                val effectivePayableOn = primaryDetail?.payableOn ?: report.payableOn ?: installmentDetail.payableOn
                val hasPositiveGross = (installmentDetail.grossCents ?: 0L) > 0L
                val nonZeroAmount: (Long?) -> String = { cents ->
                    cents?.takeIf { it != 0L }?.let { formatAmount(it, hidden) }.orEmpty()
                }
                item(key = "rata-header-data") {
                    DetailCard(
                        title = stringResource(R.string.noipa_rata_data_title, periodKey),
                        rows = listOf(
                            R.string.noipa_rata_contract to installmentDetail.contractCode,
                            R.string.noipa_rata_period_from to installmentDetail.periodStart?.let(::shortDate).orEmpty(),
                            R.string.noipa_rata_period_to to installmentDetail.periodEnd?.let(::shortDate).orEmpty(),
                            R.string.noipa_rata_processing_status to installmentDetail.processingStatus,
                            R.string.noipa_rata_payable_on to effectivePayableOn?.let(::shortDate).orEmpty(),
                            R.string.noipa_rata_school_auth_date to installmentDetail.schoolAuthDate?.let(::shortDate).orEmpty(),
                            R.string.noipa_rata_expense_auth_date to installmentDetail.expenseAuthDate?.let(::shortDate).orEmpty(),
                            R.string.noipa_rata_spending_code to installmentDetail.spendingCode,
                            R.string.noipa_rata_budget_chapter to installmentDetail.budgetChapter,
                            R.string.noipa_rata_gross to nonZeroAmount(installmentDetail.grossCents),
                            R.string.noipa_rata_prev_employee to nonZeroAmount(installmentDetail.employeeSocialCents),
                            R.string.noipa_rata_prev_employer to nonZeroAmount(installmentDetail.employerSocialCents),
                            R.string.noipa_rata_irap to nonZeroAmount(installmentDetail.irapCents),
                            R.string.noipa_rata_fiscal to nonZeroAmount(installmentDetail.taxWithholdingCents),
                            R.string.noipa_rata_adjustment to nonZeroAmount(installmentDetail.adjustmentCents),
                            R.string.noipa_rata_estimated_net to if (hasPositiveGross) {
                                installmentDetail.estimatedNetCents?.let { formatAmount(it, hidden) }.orEmpty()
                            } else {
                                ""
                            },
                        ),
                    )
                }
                val nonZeroEarnings = installmentDetail.earnings.filter { it.amountCents != 0L }
                    .ifEmpty { installmentDetail.earnings }
                if (nonZeroEarnings.isNotEmpty()) {
                    item(key = "rata-earnings") {
                        InstallmentLinesCard(
                            title = stringResource(R.string.noipa_rata_voci_retribuite),
                            lines = nonZeroEarnings,
                            hidden = hidden,
                        )
                    }
                }
                val nonZeroWithholdings = installmentDetail.withholdings.filter { it.amountCents != 0L }
                    .ifEmpty { installmentDetail.withholdings }
                if (nonZeroWithholdings.isNotEmpty()) {
                    item(key = "rata-withholdings") {
                        InstallmentLinesCard(
                            title = stringResource(R.string.noipa_rata_ritenute),
                            lines = nonZeroWithholdings,
                            hidden = hidden,
                        )
                    }
                }
                val nonZeroReductions = installmentDetail.reductions.filter { it.amountCents != 0L }
                    .ifEmpty { installmentDetail.reductions }
                if (nonZeroReductions.isNotEmpty()) {
                    item(key = "rata-reductions") {
                        InstallmentLinesCard(
                            title = stringResource(R.string.noipa_rata_riduzioni),
                            lines = nonZeroReductions,
                            hidden = hidden,
                        )
                    }
                }
                val nonZeroAdjustments = installmentDetail.adjustments.filter { it.amountCents != 0L }
                    .ifEmpty { installmentDetail.adjustments }
                if (nonZeroAdjustments.isNotEmpty()) {
                    item(key = "rata-adjustments") {
                        InstallmentLinesCard(
                            title = stringResource(R.string.noipa_rata_conguagli),
                            lines = nonZeroAdjustments,
                            hidden = hidden,
                        )
                    }
                }
            }
            if (linked.isEmpty() && primaryDetail == null) {
                item(key = "no-order") {
                    ExplainCard(
                        icon = Icons.Filled.Info,
                        accent = Accent.SECONDARY,
                        title = stringResource(R.string.noipa_installment_no_order_title),
                        message = stringResource(R.string.noipa_installment_no_order_message),
                        more = stringResource(R.string.noipa_installment_no_order_more),
                    )
                }
            } else if (linked.isEmpty() && primaryDetail != null) {
                item(key = "amounts") {
                    DetailCard(
                        title = stringResource(R.string.noipa_amounts),
                        hint = stringResource(R.string.noipa_amounts_hint),
                        rows = listOf(
                            R.string.noipa_net to formatAmount(primaryDetail.netCents, hidden),
                            R.string.noipa_irpef to primaryDetail.irpefCents?.let { formatAmount(it, hidden) }.orEmpty(),
                        ),
                    )
                }
                item(key = "order") {
                    DetailCard(
                        title = stringResource(R.string.noipa_payment_data),
                        rows = listOf(
                            R.string.noipa_competence to monthTitle(period),
                            R.string.noipa_emission_month to primaryDetail.emissionMonth,
                            R.string.noipa_emission_number to primaryDetail.reference.emission,
                            R.string.noipa_enrolment to primaryDetail.reference.enrolment,
                        ),
                    )
                }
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
                item(key = "open-order") {
                    ListRow(
                        icon = Icons.Filled.Payments,
                        accent = Accent.SECONDARY,
                        title = stringResource(R.string.noipa_installment_open_order),
                        subtitle = listOf(monthTitle(period), primaryDetail.orderNumber)
                            .filter { it.isNotBlank() }.joinToString(" \u00b7 "),
                        onClick = { onEvent(NoipaEvent.PaymentSelected(primaryDetail.reference)) },
                    ) { Icon(Icons.Filled.ChevronRight, contentDescription = null) }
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
            val missingDetail = (linked.isEmpty() && primaryDetail == null) ||
                linked.any { it.reference != null && details[it.reference] == null }
            if (missingDetail && !state.detailLoading) {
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

private fun installmentStatusLabel(entries: List<SchoolInstallment>, primary: SchoolPayment?): String {
    val paymentStatus = primary?.let {
        listOf(it.status, sentence(it.description)).filter { part -> part.isNotBlank() }.joinToString(" \u00b7 ")
    }.orEmpty()
    if (paymentStatus.isNotBlank()) return paymentStatus
    return entries.firstOrNull { it.status.isNotBlank() }?.status.orEmpty()
}

@Composable
private fun InstallmentTimeline(
    report: com.nunziotech.koradest.core.domain.calc.InstallmentStatusReport,
    schoolAuthDate: LocalDate?,
    today: LocalDate,
) {
    val due = report.payableOn
    val collected = report.collectedOn
    val schoolAccepted = report.schoolAccepted || schoolAuthDate != null
    val schoolValue = when {
        schoolAuthDate != null -> stringResource(R.string.noipa_step_school_accepted_on, shortDate(schoolAuthDate))
        schoolAccepted -> stringResource(R.string.noipa_step_school_accepted)
        else -> stringResource(R.string.noipa_step_school_waiting)
    }
    val fundsValue = when (report.fundsAvailable) {
        true -> stringResource(R.string.noipa_step_funds_ok)
        false -> stringResource(R.string.noipa_step_funds_waiting)
        null -> if (report.approved) {
            stringResource(R.string.noipa_step_funds_checking)
        } else {
            stringResource(R.string.noipa_waiting)
        }
    }
    SurfaceCard {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            Text(stringResource(R.string.noipa_installment_progress), style = MaterialTheme.typography.titleMedium)
            if (report.rawStatus.isNotBlank()) {
                Explanation(stringResource(R.string.noipa_installment_official_status, report.rawStatus))
            }
            Step(
                done = true,
                title = stringResource(R.string.noipa_step_accrued),
                value = if (report.isArrears) {
                    "${monthTitle(report.period)} · ${stringResource(R.string.noipa_installment_arrears_tag)}"
                } else {
                    monthTitle(report.period)
                },
            )
            Step(
                done = schoolAccepted,
                title = stringResource(R.string.noipa_step_school),
                value = schoolValue,
            )
            Step(
                done = report.fundsAvailable == true,
                title = stringResource(R.string.noipa_step_funds),
                value = fundsValue,
            )
            Step(
                done = report.isPaid || (due != null && !due.isAfter(today)),
                title = stringResource(R.string.noipa_step_payable),
                value = due?.let(::shortDate) ?: stringResource(R.string.noipa_date_unknown),
            )
            Step(
                done = report.isPaid,
                title = stringResource(R.string.noipa_step_collected),
                value = when {
                    collected != null -> shortDate(collected)
                    report.isPaid -> stringResource(R.string.noipa_stage_paid)
                    else -> stringResource(R.string.noipa_step_not_paid_yet)
                },
            )
        }
    }
}

@Composable
private fun InstallmentLinesCard(
    title: String,
    lines: List<com.nunziotech.koradest.core.model.InstallmentDetailLine>,
    hidden: Boolean,
) {
    SurfaceCard {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            lines.forEach { line ->
                com.nunziotech.koradest.core.designsystem.rich.LabelValue(
                    label = line.description,
                    value = formatAmount(line.amountCents, hidden),
                )
            }
        }
    }
}
