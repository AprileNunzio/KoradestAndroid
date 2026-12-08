package com.nunziotech.koradest.feature.noipa.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AddCard
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.ChoiceChips
import com.nunziotech.koradest.core.designsystem.rich.DonutChart
import com.nunziotech.koradest.core.designsystem.rich.ExplainCard
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.designsystem.rich.GroupTitle
import com.nunziotech.koradest.core.designsystem.rich.LabelValue
import com.nunziotech.koradest.core.designsystem.rich.ListRow
import com.nunziotech.koradest.core.designsystem.rich.MonthBadge
import com.nunziotech.koradest.core.designsystem.rich.Slice
import com.nunziotech.koradest.core.designsystem.rich.SummaryCard
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.rich.appear
import com.nunziotech.koradest.core.designsystem.rich.monthTitle
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.domain.calc.SchoolRecords
import com.nunziotech.koradest.core.model.AnnualSalary
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.SalaryComponent
import com.nunziotech.koradest.feature.noipa.NoipaAnalysis
import com.nunziotech.koradest.feature.noipa.NoipaEvent
import com.nunziotech.koradest.feature.noipa.NoipaSection
import com.nunziotech.koradest.feature.noipa.NoipaUiState
import com.nunziotech.koradest.feature.noipa.R
import com.nunziotech.koradest.feature.noipa.salary.label
import java.time.LocalDate

internal fun payslipsContent(
    state: NoipaUiState,
    choice: Int,
    onChoice: (Int) -> Unit,
    onEvent: (NoipaEvent) -> Unit,
): LazyListScope.() -> Unit = {
    val years = state.snapshot.payslips.map { it.referenceMonth.year }.distinct().sortedDescending()
    if (years.isEmpty()) {
        emptySection(NoipaSection.PAYSLIPS)
    } else {
        val year = choice.takeIf { it in years } ?: years.first()
        val selected = state.snapshot.payslips.filter { it.referenceMonth.year == year }
        item(key = "analysis") { AnalysisButton { onEvent(NoipaEvent.AnalysisSelected(NoipaAnalysis.PAY)) } }
        item(key = "years") { ChoiceChips(years, year, { it.toString() }, onChoice) }
        item(key = "total") {
            SummaryCard(
                label = stringResource(R.string.noipa_year_net, year),
                value = MoneyFormatter.format(selected.sumOf { it.netCents }),
                colors = Gradients.Emerald,
                icon = Icons.AutoMirrored.Filled.ReceiptLong,
                supporting = pluralStringResource(R.plurals.noipa_payslip_count, selected.size, selected.size),
            )
        }
        val credits = SchoolRecords.creditDates(SchoolRecords.payments(state.archive.school), state.archive.payments)
        items(selected, key = { it.id }) { payslip ->
            PayslipItem(payslip, credits[payslip.referenceMonth to payslip.netCents], state.today) {
                onEvent(NoipaEvent.PayslipSelected(payslip.id))
            }
        }
    }
}

@Composable
private fun PayslipItem(payslip: Payslip, credit: LocalDate?, today: LocalDate, onClick: () -> Unit) {
    ListRow(
        icon = Icons.AutoMirrored.Filled.ReceiptLong,
        accent = Accent.PRIMARY,
        title = monthTitle(payslip.referenceMonth),
        leading = { MonthBadge(payslip.referenceMonth, Gradients.Emerald) },
        subtitle = payslip.issueType,
        highlight = credit?.let { creditLabel(it, today) },
        onClick = onClick,
    ) {
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = if (payslip.netCents > 0L) MoneyFormatter.format(payslip.netCents)
                else stringResource(R.string.noipa_amount_in_pdf),
                style = MaterialTheme.typography.titleMedium,
            )
            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
    }
}

private const val PaymentsTab = 0
private const val InstallmentsTab = 1
private const val YearFactor = 10

internal fun paymentsContent(
    state: NoipaUiState,
    choice: Int,
    onChoice: (Int) -> Unit,
    onEvent: (NoipaEvent) -> Unit,
): LazyListScope.() -> Unit = {
    val payments = SchoolRecords.payments(state.archive.school)
    val installments = SchoolRecords.installments(state.archive.school)
    val tab = choice % YearFactor
    val chosenYear = (choice % FilterFactor) / YearFactor
    val filterModeForYear = (choice / FilterFactor) % 3
    if (payments.isEmpty() && installments.isEmpty()) {
        emptySection(NoipaSection.PAYMENTS)
    } else {
        val details = state.archive.payments.associateBy { it.reference }
        val upcoming = payments.filter { it.isUpcoming(state.today, details[it.reference]) }.sortedBy { it.paidIn }
        items(upcoming.size, key = { "upcoming-$it" }) { index ->
            val payment = upcoming[index]
            UpcomingPaymentCard(
                payment = payment,
                detail = details[payment.reference],
                today = state.today,
                hidden = state.amountsHidden,
                modifier = Modifier.appear(index),
            ) { onEvent(NoipaEvent.PaymentSelected(payment.reference)) }
        }
        item(key = "analysis") { AnalysisButton { onEvent(NoipaEvent.AnalysisSelected(NoipaAnalysis.PAYMENTS)) } }
        item(key = "tabs") {
            ChoiceChips(
                options = listOf(PaymentsTab, InstallmentsTab),
                selected = tab,
                label = {
                    stringResource(if (it == PaymentsTab) R.string.noipa_payments_received else R.string.noipa_installments)
                },
                onSelected = { onChoice(it) },
            )
        }
        val hidden = state.amountsHidden
        val years = (if (tab == PaymentsTab) payments.map { it.paidIn.year } else installments.map { it.period.year })
            .distinct().sortedDescending()
        if (years.isEmpty()) {
            emptySection(NoipaSection.PAYMENTS)
        } else {
            val year = chosenYear.takeIf { it in years } ?: years.first()
            item(key = "years") {
                ChoiceChips(years, year, { it.toString() }) {
                    onChoice(filterModeForYear * FilterFactor + it * YearFactor + tab)
                }
            }
            if (tab == PaymentsTab) {
                val selected = payments.filter { it.paidIn.year == year }
                item(key = "total") {
                    SummaryCard(
                        label = stringResource(R.string.noipa_payments_total, year),
                        value = formatAmount(selected.sumOf { it.amountCents }, hidden),
                        colors = Gradients.Ocean,
                        icon = Icons.Filled.Payments,
                        supporting = pluralStringResource(R.plurals.noipa_payment_count, selected.size, selected.size),
                    )
                }
                selected.groupBy { it.paidIn }.forEach { (month, entries) ->
                    item(key = "month-$month") {
                        GroupTitle(monthTitle(month), trailing = formatAmount(entries.sumOf { it.amountCents }, hidden))
                    }
                    items(entries.size, key = { "payment-$month-$it" }) { index ->
                        val payment = entries[index]
                        ListRow(
                            icon = Icons.Filled.Payments,
                            accent = Accent.SECONDARY,
                            title = formatAmount(payment.amountCents, hidden),
                            subtitle = listOf(sentence(payment.description), payment.status)
                                .filter { it.isNotBlank() }.joinToString(" · "),
                            highlight = details[payment.reference]?.let { it.payableOn ?: it.collectedOn }
                                ?.let { creditLabel(it, state.today) }
                                ?: stringResource(R.string.noipa_credit_open),
                            onClick = payment.reference?.let { { onEvent(NoipaEvent.PaymentSelected(it)) } },
                        ) {
                            Icon(Icons.Filled.ChevronRight, contentDescription = null)
                        }
                    }
                }
            } else {
                val allReports = SchoolRecords.evaluateInstallments(
                    rows = state.archive.school,
                    paymentDetails = state.archive.payments,
                    payslips = state.snapshot.payslips,
                    today = state.today,
                )
                val allPending = allReports.filter { it.isPending }.sortedBy { it.period }
                val allPaidInYear = allReports.filter { it.isPaid && it.period.year == year }.sortedByDescending { it.period }
                val allBlockedInYear = allReports.filter {
                    it.stage == com.nunziotech.koradest.core.domain.calc.InstallmentStage.CANCELLED_OR_BLOCKED &&
                        it.period.year == year
                }.sortedByDescending { it.period }
                val filterMode = (choice / FilterFactor) % 3
                item(key = "installments-overview") {
                    SurfaceCard {
                        Column(
                            modifier = Modifier.padding(Spacing.S),
                            verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                        ) {
                            Text(
                                text = stringResource(R.string.noipa_installments_overview_title),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            val pendingTotal = allPending.sumOf { it.totalAmountCents }
                            val pendingValue = if (allPending.isEmpty()) {
                                stringResource(R.string.noipa_installments_none_pending)
                            } else if (pendingTotal > 0L) {
                                "${allPending.size} · ${formatAmount(pendingTotal, hidden)}"
                            } else {
                                pluralStringResource(R.plurals.noipa_pending_installments_count, allPending.size, allPending.size)
                            }
                            LabelValue(stringResource(R.string.noipa_installments_to_pay_label), pendingValue)
                            val paidTotal = allPaidInYear.sumOf { it.totalAmountCents }
                            LabelValue(
                                stringResource(R.string.noipa_installments_paid_year_label, year),
                                "${allPaidInYear.size} · ${formatAmount(paidTotal, hidden)}",
                            )
                            val oldestArrears = allPending.firstOrNull { it.isArrears }
                            if (oldestArrears != null) {
                                Explanation(
                                    stringResource(
                                        R.string.noipa_installments_arrears_notice,
                                        monthTitle(oldestArrears.period),
                                        stringResource(installmentStageLabel(oldestArrears.stage)),
                                    ),
                                )
                            }
                        }
                    }
                }
                item(key = "installments-filter") {
                    ChoiceChips(
                        options = listOf(FilterAll, FilterPending, FilterPaid),
                        selected = filterMode,
                        label = { mode ->
                            when (mode) {
                                FilterPending -> stringResource(R.string.noipa_installments_filter_pending, allPending.size)
                                FilterPaid -> stringResource(R.string.noipa_installments_filter_paid, allPaidInYear.size)
                                else -> stringResource(R.string.noipa_installments_filter_all)
                            }
                        },
                        onSelected = { mode -> onChoice(mode * FilterFactor + year * YearFactor + InstallmentsTab) },
                    )
                }
                item(key = "installments-hint") { Explanation(stringResource(R.string.noipa_installments_hint)) }

                if (filterMode != FilterPaid && allPending.isNotEmpty()) {
                    item(key = "group-pending") {
                        GroupTitle(
                            text = stringResource(R.string.noipa_installments_group_pending),
                            trailing = allPending.sumOf { it.totalAmountCents }
                                .takeIf { it > 0L }?.let { formatAmount(it, hidden) },
                        )
                    }
                    items(allPending, key = { "pending-${it.period}" }) { report ->
                        InstallmentReportRow(
                            report = report,
                            today = state.today,
                            hidden = hidden,
                            onClick = { onEvent(NoipaEvent.InstallmentSelected(report.period)) },
                        )
                    }
                }

                if (filterMode != FilterPending && allPaidInYear.isNotEmpty()) {
                    item(key = "group-paid") {
                        GroupTitle(
                            text = stringResource(R.string.noipa_installments_group_paid, year),
                            trailing = formatAmount(allPaidInYear.sumOf { it.totalAmountCents }, hidden),
                        )
                    }
                    items(allPaidInYear, key = { "paid-${it.period}" }) { report ->
                        InstallmentReportRow(
                            report = report,
                            today = state.today,
                            hidden = hidden,
                            onClick = { onEvent(NoipaEvent.InstallmentSelected(report.period)) },
                        )
                    }
                }

                if (filterMode == FilterAll && allBlockedInYear.isNotEmpty()) {
                    item(key = "group-blocked") {
                        GroupTitle(text = stringResource(R.string.noipa_installments_group_blocked))
                    }
                    items(allBlockedInYear, key = { "blocked-${it.period}" }) { report ->
                        InstallmentReportRow(
                            report = report,
                            today = state.today,
                            hidden = hidden,
                            onClick = { onEvent(NoipaEvent.InstallmentSelected(report.period)) },
                        )
                    }
                }
            }
        }
    }
}

private const val FilterFactor = 100_000
private const val FilterAll = 0
private const val FilterPending = 1
private const val FilterPaid = 2

internal fun installmentStageLabel(stage: com.nunziotech.koradest.core.domain.calc.InstallmentStage): Int = when (stage) {
    com.nunziotech.koradest.core.domain.calc.InstallmentStage.ELABORATING -> R.string.noipa_stage_elaborating
    com.nunziotech.koradest.core.domain.calc.InstallmentStage.SCHOOL_AUTHORIZED -> R.string.noipa_stage_school_auth
    com.nunziotech.koradest.core.domain.calc.InstallmentStage.WAITING_FUNDS -> R.string.noipa_stage_waiting_funds
    com.nunziotech.koradest.core.domain.calc.InstallmentStage.PAYMENT_AUTHORIZED -> R.string.noipa_stage_payment_auth
    com.nunziotech.koradest.core.domain.calc.InstallmentStage.PAID -> R.string.noipa_stage_paid
    com.nunziotech.koradest.core.domain.calc.InstallmentStage.CANCELLED_OR_BLOCKED -> R.string.noipa_stage_blocked
}

@Composable
private fun InstallmentReportRow(
    report: com.nunziotech.koradest.core.domain.calc.InstallmentStatusReport,
    today: LocalDate,
    hidden: Boolean,
    onClick: () -> Unit,
) {
    val stageText = stringResource(installmentStageLabel(report.stage))
    val date = report.collectedOn ?: report.payableOn
    val highlight = when {
        report.isPaid && date != null -> creditLabel(date, today)
        report.isArrears -> "${stringResource(R.string.noipa_installment_arrears_tag)} · $stageText"
        date != null -> "$stageText · ${creditLabel(date, today)}"
        else -> stageText
    }
    val subtitleParts = buildList {
        if (report.rawStatus.isNotBlank() && !report.rawStatus.equals(stageText, ignoreCase = true)) {
            add(report.rawStatus)
        }
        if (report.fundsAvailable == false) {
            add(stringResource(R.string.noipa_installment_funds_missing_short))
        } else if (report.schoolAccepted && !report.isPaid && report.fundsAvailable == null) {
            add(stringResource(R.string.noipa_installment_school_ok_short))
        }
        report.linkedPayments.firstOrNull()?.let { payment ->
            add(sentence(payment.description))
        } ?: report.linkedContracts.firstOrNull()?.let { contract ->
            if (contract.kind.isNotBlank()) add(contract.kind)
        }
    }.distinct()
    val subtitle = subtitleParts.joinToString(" · ").ifBlank { stringResource(R.string.noipa_installment_tap) }
    val amountText = if (report.totalAmountCents > 0L) {
        formatAmount(report.totalAmountCents, hidden)
    } else {
        stringResource(R.string.noipa_installment_amount_pending)
    }
    ListRow(
        icon = Icons.Filled.EventRepeat,
        accent = when {
            report.isPaid -> Accent.PRIMARY
            report.isArrears || report.stage == com.nunziotech.koradest.core.domain.calc.InstallmentStage.WAITING_FUNDS ->
                Accent.TERTIARY
            else -> Accent.SECONDARY
        },
        title = monthTitle(report.period),
        subtitle = subtitle,
        highlight = highlight,
        onClick = onClick,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.Xxs),
        ) {
            Text(text = amountText, style = MaterialTheme.typography.titleMedium)
            Icon(Icons.Filled.ChevronRight, contentDescription = null)
        }
    }
}

internal fun certificatesContent(state: NoipaUiState, onEvent: (NoipaEvent) -> Unit): LazyListScope.() -> Unit = {
    val certificates = state.snapshot.certificates
    if (certificates.isEmpty()) {
        emptySection(NoipaSection.CERTIFICATES)
    } else {
        item(key = "help") {
            ExplainCard(
                icon = Icons.Filled.Lightbulb,
                accent = Accent.SECONDARY,
                title = stringResource(R.string.noipa_help_cu_title),
                message = stringResource(R.string.noipa_help_cu),
                more = stringResource(R.string.noipa_advice_cu_more),
            )
        }
        items(certificates, key = { it.id }) { certificate ->
            ListRow(
                icon = Icons.Filled.PictureAsPdf,
                accent = Accent.PRIMARY,
                title = stringResource(R.string.noipa_cu_title, certificate.taxYear),
                subtitle = stringResource(R.string.noipa_cu_subtitle, certificate.taxYear, certificate.certificationYear),
                onClick = { onEvent(NoipaEvent.CertificateSelected(certificate.id)) },
            ) {
                Icon(Icons.Filled.ChevronRight, contentDescription = null)
            }
        }
    }
}

internal fun salaryContent(
    state: NoipaUiState,
    choice: Int,
    onChoice: (Int) -> Unit,
    onEvent: (NoipaEvent) -> Unit,
): LazyListScope.() -> Unit = {
    val salaries = state.archive.salaries
    if (salaries.isEmpty()) {
        emptySection(NoipaSection.SALARY)
    } else {
        val salary = salaries.firstOrNull { it.year == choice } ?: salaries.first()
        item(key = "years") { ChoiceChips(salaries.map { it.year }, salary.year, { it.toString() }, onChoice) }
        item(key = "chart") { SalaryOverview(salary) }
        item(key = "analysis") { AnalysisButton { onEvent(NoipaEvent.AnalysisSelected(NoipaAnalysis.SALARY)) } }
        if (salary.earnings.isNotEmpty()) {
            item(key = "earnings") {
                ComponentCard(R.string.noipa_salary_earnings, R.string.noipa_earnings_hint, salary.earnings, true)
            }
        }
        if (salary.withholdings.isNotEmpty()) {
            item(key = "withholdings") {
                ComponentCard(R.string.noipa_salary_withholdings, R.string.noipa_withholdings_hint, salary.withholdings, false)
            }
        }
        item(key = "apply") {
            Button(
                onClick = { onEvent(NoipaEvent.SalaryApplied(salary)) },
                modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
            ) {
                Icon(Icons.Filled.AddCard, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xs))
                Text(stringResource(R.string.noipa_salary_apply_budget))
            }
        }
    }
}

@Composable
private fun SalaryOverview(salary: AnnualSalary) {
    val colors = MaterialTheme.colorScheme
    val withheld = (salary.grossCents - salary.netCents).coerceAtLeast(0L)
    val gross = MoneyFormatter.format(salary.grossCents)
    val net = MoneyFormatter.format(salary.netCents)
    SurfaceCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.M),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            DonutChart(
                slices = listOf(Slice(salary.netCents, colors.primary), Slice(withheld, colors.error)),
                description = stringResource(R.string.noipa_salary_chart, salary.year, net, gross),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.noipa_in_your_pocket), style = MaterialTheme.typography.labelLarge)
                    Text(net, style = MaterialTheme.typography.headlineMedium, color = colors.primary)
                }
            }
            LabelValue(stringResource(R.string.noipa_gross_explained), gross)
            LabelValue(stringResource(R.string.noipa_net_monthly), MoneyFormatter.format(salary.averageNetMonthlyCents))
        }
    }
}

@Composable
private fun ComponentCard(titleRes: Int, hintRes: Int, components: List<SalaryComponent>, positive: Boolean) {
    val shown = components.filter { it.amountCents != 0L }.sortedByDescending { it.amountCents }
    val highest = shown.maxOfOrNull { it.amountCents }?.coerceAtLeast(1L) ?: 1L
    val color = if (positive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
    SurfaceCard {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            Text(stringResource(titleRes), style = MaterialTheme.typography.titleMedium)
            Explanation(stringResource(hintRes))
            shown.forEach { component ->
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        Text(stringResource(component.key.label()), modifier = Modifier.weight(1f))
                        Text(MoneyFormatter.format(component.amountCents), style = MaterialTheme.typography.titleSmall)
                    }
                    LinearProgressIndicator(
                        progress = { (component.amountCents.toFloat() / highest).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                        color = color,
                        drawStopIndicator = {},
                    )
                }
            }
        }
    }
}
