package com.nunziotech.koradest.feature.noipa.ui

import androidx.compose.foundation.layout.Arrangement
import com.nunziotech.koradest.core.designsystem.component.ExpressiveLinearProgress
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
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
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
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
import com.nunziotech.koradest.core.model.AnnualSalary
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.SalaryComponent
import com.nunziotech.koradest.feature.noipa.NoipaAnalysis
import com.nunziotech.koradest.feature.noipa.NoipaEvent
import com.nunziotech.koradest.feature.noipa.NoipaSection
import com.nunziotech.koradest.feature.noipa.NoipaUiState
import com.nunziotech.koradest.feature.noipa.R
import com.nunziotech.koradest.feature.noipa.delegations.DelegationsCard
import com.nunziotech.koradest.feature.noipa.delegations.FiscalYearBadgeCard
import com.nunziotech.koradest.feature.noipa.salary.label
import java.time.LocalDate

internal fun payslipsContent(
    state: NoipaUiState,
    choice: Int,
    onChoice: (Int) -> Unit,
    onEvent: (NoipaEvent) -> Unit,
): LazyListScope.() -> Unit = {
    val years = (state.snapshot.payslips.map { it.referenceMonth.year } + state.archive.payslipYears)
        .distinct().sortedDescending()
    if (years.isEmpty()) {
        emptySection(NoipaSection.PAYSLIPS)
    } else {
        val year = choice.takeIf { it in years } ?: years.first()
        val selected = state.snapshot.payslips.filter { it.referenceMonth.year == year }
        item(key = "analysis") { AnalysisButton { onEvent(NoipaEvent.AnalysisSelected(NoipaAnalysis.PAY)) } }
        item(key = "forecast") { ForecastButton { onEvent(NoipaEvent.AnalysisSelected(NoipaAnalysis.FORECAST)) } }
        item(key = "years") {
            ChoiceChips(years, year, { it.toString() }) { picked ->
                onChoice(picked)
                onEvent(NoipaEvent.PayslipYearSelected(picked))
            }
        }
        if (state.payslipYearLoading == year) {
            item(key = "year-loading") {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                    Text(
                        text = stringResource(R.string.noipa_payslip_loading_year, year),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    ExpressiveLinearProgress(modifier = Modifier.fillMaxWidth())
                }
            }
        }
        item(key = "total") {
            SummaryCard(
                label = stringResource(R.string.noipa_year_net, year),
                value = MoneyFormatter.format(selected.sumOf { it.netCents }),
                colors = Gradients.Emerald,
                icon = Icons.AutoMirrored.Filled.ReceiptLong,
                supporting = pluralStringResource(R.plurals.noipa_payslip_count, selected.size, selected.size),
            )
        }
        val credits = state.derived.creditDates
        items(selected, key = { it.id }) { payslip ->
            PayslipItem(
                payslip = payslip,
                credit = credits[payslip.referenceMonth to payslip.netCents],
                today = state.today,
                onClick = { onEvent(NoipaEvent.PayslipSelected(payslip.id)) },
                onMessageClick = {
                    val firstId = payslip.messageIds.firstOrNull()
                    if (firstId != null) {
                        onEvent(NoipaEvent.PayslipMessageSelected(payslip.id, firstId))
                    } else {
                        onEvent(NoipaEvent.PayslipSelected(payslip.id))
                    }
                },
            )
        }
    }
}

@Composable
private fun PayslipItem(
    payslip: Payslip,
    credit: LocalDate?,
    today: LocalDate,
    onClick: () -> Unit,
    onMessageClick: () -> Unit,
) {
    val messageBadge = if (payslip.hasOfficialMessages) {
        val count = payslip.messageIds.size.coerceAtLeast(1)
        pluralStringResource(R.plurals.noipa_payslip_message_count, count, count)
    } else {
        null
    }
    val subtitle = listOfNotNull(
        payslip.issueType.takeIf { it.isNotBlank() },
        messageBadge,
        payslip.messageSummary.takeIf { it.isNotBlank() }?.take(64),
    ).joinToString(" · ")
    ListRow(
        icon = Icons.AutoMirrored.Filled.ReceiptLong,
        accent = Accent.PRIMARY,
        title = monthTitle(payslip.referenceMonth),
        leading = { MonthBadge(payslip.referenceMonth, Gradients.Emerald) },
        subtitle = subtitle,
        highlight = credit?.let { creditLabel(it, today) },
        onClick = onClick,
        stackTrailingOnLargeFont = true,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (payslip.hasOfficialMessages) {
                FilledTonalIconButton(onClick = onMessageClick) {
                    Icon(
                        imageVector = Icons.Filled.MarkEmailUnread,
                        contentDescription = stringResource(R.string.noipa_payslip_open_message_pdf),
                        tint = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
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
}

internal fun paymentsContent(
    state: NoipaUiState,
    choice: Int,
    onChoice: (Int) -> Unit,
    onEvent: (NoipaEvent) -> Unit,
): LazyListScope.() -> Unit = {
    val payments = state.derived.payments
    val declarations = state.archive.selfDeclarations
    if (payments.isEmpty() && declarations.isEmpty()) {
        emptySection(NoipaSection.PAYMENTS)
    } else {
        val details = state.derived.paymentDetailsByRef
        val hidden = state.amountsHidden
        val upcoming = payments.filter { it.isUpcoming(state.today, details[it.reference]) }.sortedBy { it.paidIn }
        items(upcoming.size, key = { "upcoming-$it" }) { index ->
            val payment = upcoming[index]
            UpcomingPaymentCard(
                payment = payment,
                detail = details[payment.reference],
                today = state.today,
                hidden = hidden,
                modifier = Modifier.appear(index),
            ) { onEvent(NoipaEvent.PaymentSelected(payment.reference)) }
        }
        if (payments.isNotEmpty()) {
            item(key = "analysis") { AnalysisButton { onEvent(NoipaEvent.AnalysisSelected(NoipaAnalysis.PAYMENTS)) } }
            val years = payments.map { it.paidIn.year }.distinct().sortedDescending()
            val year = choice.takeIf { it in years } ?: years.first()
            item(key = "years") { ChoiceChips(years, year, { it.toString() }, onChoice) }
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
        }
        if (declarations.isNotEmpty()) {
            item(key = "self-declarations-title") {
                GroupTitle(stringResource(R.string.noipa_self_declarations_title))
            }
            items(declarations, key = { "decl-${it.id}" }) { declaration ->
                ListRow(
                    icon = Icons.Filled.Description,
                    accent = Accent.TERTIARY,
                    title = declaration.title.ifBlank { declaration.periodLabel },
                    subtitle = listOfNotNull(
                        declaration.periodLabel.takeIf { it.isNotBlank() && it != declaration.title },
                        declaration.amountCents.takeIf { it > 0L }?.let { formatAmount(it, hidden) },
                    ).joinToString(" · ").ifBlank { stringResource(R.string.noipa_self_declaration_open_pdf) },
                    onClick = if (declaration.available) {
                        { onEvent(NoipaEvent.SelfDeclarationSelected(declaration.id)) }
                    } else {
                        null
                    },
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

internal fun installmentStageLabel(stage: com.nunziotech.koradest.core.domain.calc.InstallmentStage): Int = when (stage) {
    com.nunziotech.koradest.core.domain.calc.InstallmentStage.ELABORATING -> R.string.noipa_stage_elaborating
    com.nunziotech.koradest.core.domain.calc.InstallmentStage.SCHOOL_AUTHORIZED -> R.string.noipa_stage_school_auth
    com.nunziotech.koradest.core.domain.calc.InstallmentStage.WAITING_FUNDS -> R.string.noipa_stage_waiting_funds
    com.nunziotech.koradest.core.domain.calc.InstallmentStage.PAYMENT_AUTHORIZED -> R.string.noipa_stage_payment_auth
    com.nunziotech.koradest.core.domain.calc.InstallmentStage.PAID -> R.string.noipa_stage_paid
    com.nunziotech.koradest.core.domain.calc.InstallmentStage.CANCELLED_OR_BLOCKED -> R.string.noipa_stage_blocked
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
    val fiscalYear = state.archive.fiscalYearInfo
    val delegations = state.archive.delegations
    if (salaries.isEmpty() && fiscalYear == null && delegations.isEmpty()) {
        emptySection(NoipaSection.SALARY)
    } else {
        if (fiscalYear != null) {
            item(key = "fiscal-year") { FiscalYearBadgeCard(fiscalYear) }
        }
        if (salaries.isNotEmpty()) {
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
            if (salary.withholdingDistribution.isNotEmpty()) {
                item(key = "withholding-distribution") {
                    SurfaceCard {
                        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
                            Text(
                                stringResource(R.string.noipa_salary_withholding_distribution),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Explanation(stringResource(R.string.noipa_salary_withholding_distribution_hint))
                            salary.withholdingDistribution.forEach { entry ->
                                val title = if (entry.code.isNotBlank() && entry.code != entry.label) {
                                    "${entry.code} · ${entry.label}"
                                } else {
                                    entry.label
                                }
                                LabelValue(title, MoneyFormatter.format(entry.amountCents))
                            }
                        }
                    }
                }
            }
            if (salary.monthlyTrend.isNotEmpty()) {
                item(key = "monthly-trend") {
                    SurfaceCard {
                        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
                            Text(stringResource(R.string.noipa_salary_monthly_trend), style = MaterialTheme.typography.titleMedium)
                            Explanation(stringResource(R.string.noipa_salary_monthly_trend_hint))
                            salary.monthlyTrend.forEach { point ->
                                LabelValue(point.month, MoneyFormatter.format(point.grossCents))
                            }
                        }
                    }
                }
            }
            val yearDelegations = delegations.filter { it.year == 0 || it.year == salary.year }.ifEmpty { delegations }
            if (yearDelegations.isNotEmpty()) {
                item(key = "salary-delegations") { DelegationsCard(yearDelegations, state.amountsHidden) }
            }
            item(key = "apply") {
                ExpressiveButton(
                    onClick = { onEvent(NoipaEvent.SalaryApplied(salary)) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
                ) {
                    Icon(Icons.Filled.AddCard, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xs))
                    Text(stringResource(R.string.noipa_salary_apply_budget))
                }
            }
        } else if (delegations.isNotEmpty()) {
            item(key = "salary-delegations") { DelegationsCard(delegations, state.amountsHidden) }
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
                    ExpressiveLinearProgress(
                        progress = { (component.amountCents.toFloat() / highest).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                        color = color,
                    )
                }
            }
        }
    }
}
