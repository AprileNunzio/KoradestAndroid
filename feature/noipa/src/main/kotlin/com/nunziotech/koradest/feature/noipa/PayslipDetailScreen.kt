package com.nunziotech.koradest.feature.noipa

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.AmountText
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.help.DetailLevelToggle
import com.nunziotech.koradest.core.designsystem.help.HelpText
import com.nunziotech.koradest.core.designsystem.help.rememberDetailLevel
import com.nunziotech.koradest.core.designsystem.help.HelpHeader
import com.nunziotech.koradest.core.designsystem.component.message
import com.nunziotech.koradest.core.designsystem.rich.HiddenAmount
import com.nunziotech.koradest.core.designsystem.rich.LabelValue
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.rich.monthTitle
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.ResponsiveRowOrColumn
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.designsystem.theme.isLargeFontScale
import com.nunziotech.koradest.core.domain.calc.PayslipAnalyzer
import com.nunziotech.koradest.core.domain.calc.PayslipComparison
import com.nunziotech.koradest.core.domain.calc.PayslipPdfAnalysis
import com.nunziotech.koradest.core.domain.calc.PayslipPdfCategory
import com.nunziotech.koradest.core.model.MovementType
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.PayslipLine
import com.nunziotech.koradest.feature.noipa.payslips.OfficialPayslipMessagesCard
import com.nunziotech.koradest.feature.noipa.pdf.PdfViewerScreen
import com.nunziotech.koradest.feature.noipa.ui.NoipaAmountsToggle
import com.nunziotech.koradest.feature.noipa.ui.ResponsiveDetailContainer
import com.nunziotech.koradest.feature.noipa.ui.formatAmount
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs

@Composable
internal fun PayslipDetailRoute(
    payslip: Payslip,
    previousPayslip: Payslip?,
    lastYearPayslip: Payslip?,
    amountsHidden: Boolean,
    onToggleAmounts: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    sameMonthPayslips: List<Payslip> = listOf(payslip),
    linkedPayments: List<com.nunziotech.koradest.core.model.PaymentDetail> = emptyList(),
    onSelectPayslip: (String) -> Unit = {},
    autoOpenMessageId: String? = null,
    onAutoOpenConsumed: () -> Unit = {},
    viewModel: PayslipDetailViewModel = hiltViewModel(key = payslip.id),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val failure = state.failure?.message()
    val addedMessage = stringResource(R.string.noipa_added_to_budget)
    val description = stringResource(R.string.noipa_budget_description, monthLabel(payslip))
    val previousComparison = remember(payslip, previousPayslip) {
        previousPayslip?.let { PayslipAnalyzer.compare(payslip, it) }
    }
    val lastYearComparison = remember(payslip, lastYearPayslip) {
        lastYearPayslip?.let { PayslipAnalyzer.compare(payslip, it) }
    }
    LaunchedEffect(autoOpenMessageId) {
        if (!autoOpenMessageId.isNullOrBlank()) {
            viewModel.loadMessagePdf(payslip, autoOpenMessageId)
            onAutoOpenConsumed()
        }
    }
    LaunchedEffect(state.failure, state.addedToBudget) {
        when {
            failure != null -> snackbar.showSnackbar(failure)
            state.addedToBudget -> snackbar.showSnackbar(addedMessage)
        }
        if (failure != null || state.addedToBudget) viewModel.feedbackShown()
    }
    val document = state.pdf
    if (document != null) {
        PdfViewerScreen(
            title = monthLabel(payslip),
            document = document,
            onBack = viewModel::closePdf,
            modifier = modifier,
        )
        return
    }
    ScreenScaffold(
        title = monthLabel(payslip),
        modifier = modifier,
        onBack = onBack,
        snackbarHostState = snackbar,
        actions = { NoipaAmountsToggle(hidden = amountsHidden, onToggle = onToggleAmounts) },
    ) { padding ->
        PayslipDetailContent(
            payslip = payslip,
            sameMonthPayslips = sameMonthPayslips,
            linkedPayments = linkedPayments,
            previousComparison = previousComparison,
            lastYearComparison = lastYearComparison,
            amountsHidden = amountsHidden,
            state = state,
            onSelectPayslip = onSelectPayslip,
            onViewPdf = { viewModel.loadPdf(payslip) },
            onOpenMessagePdf = { messageId -> viewModel.loadMessagePdf(payslip, messageId) },
            onAddToBudget = { viewModel.addToBudget(payslip, description) },
            modifier = Modifier.padding(padding),
        )
    }
}

@Composable
private fun PayslipDetailContent(
    payslip: Payslip,
    sameMonthPayslips: List<Payslip>,
    linkedPayments: List<com.nunziotech.koradest.core.model.PaymentDetail>,
    previousComparison: PayslipComparison?,
    lastYearComparison: PayslipComparison?,
    amountsHidden: Boolean,
    state: PayslipDetailState,
    onSelectPayslip: (String) -> Unit,
    onViewPdf: () -> Unit,
    onOpenMessagePdf: (String) -> Unit,
    onAddToBudget: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var explained by remember { mutableStateOf<Pair<PayslipLine, MovementType>?>(null) }
    val detail = rememberDetailLevel("payslip_detail")
    val auditFindings = remember(payslip, previousComparison, state.pdfAnalysis) {
        com.nunziotech.koradest.core.domain.calc.PayslipAuditor.audit(
            payslip = payslip,
            previousPayslip = null,
            pdfAnalysis = state.pdfAnalysis,
        ).let { base ->
            if (previousComparison != null && previousComparison.previousNetCents > 0L && payslip.netCents > 0L) {
                val dropPercent = (-previousComparison.netDeltaCents * 100L) / previousComparison.previousNetCents
                if (dropPercent >= 15L && base.none { it.code == com.nunziotech.koradest.core.domain.calc.PayslipAuditCode.NET_DROP_ANOMALY }) {
                    base + com.nunziotech.koradest.core.domain.calc.PayslipAuditFinding(
                        code = com.nunziotech.koradest.core.domain.calc.PayslipAuditCode.NET_DROP_ANOMALY,
                        severity = com.nunziotech.koradest.core.domain.calc.AuditSeverity.WARNING,
                        deltaCents = previousComparison.netDeltaCents,
                        detail = "$dropPercent%",
                    )
                } else {
                    base
                }
            } else {
                base
            }
        }
    }
    ResponsiveDetailContainer(modifier = modifier) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            if (sameMonthPayslips.size > 1) {
                item(key = "same-month") {
                    SameMonthPayslipsCard(
                        current = payslip,
                        sameMonth = sameMonthPayslips,
                        amountsHidden = amountsHidden,
                        onSelectPayslip = onSelectPayslip,
                    )
                }
            }
            if (payslip.hasOfficialMessages) {
                item(key = "official-payslip-messages") {
                    OfficialPayslipMessagesCard(
                        payslip = payslip,
                        loadingMessageId = state.loadingMessageId,
                        disabled = state.pdfLoading || state.pdf != null,
                        onOpenMessagePdf = onOpenMessagePdf,
                    )
                }
            }
            item(key = "noipa-messages") {
                NoipaMessagesCard(
                    linkedPayments = linkedPayments,
                    pdfMessages = state.pdfAnalysis?.messages.orEmpty(),
                )
            }
        item(key = "totals") {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
                TotalRow(stringResource(R.string.noipa_net), payslip.netCents, MovementType.INCOME, amountsHidden)
                if (payslip.hasBreakdown) {
                    TotalRow(stringResource(R.string.noipa_gross), payslip.grossCents, null, amountsHidden)
                    TotalRow(stringResource(R.string.noipa_deductions), payslip.deductionsCents, MovementType.EXPENSE, amountsHidden)
                }
            }
        }
        item(key = "actions") {
            ResponsiveRowOrColumn(
                horizontalSpacing = Spacing.S,
                first = { itemModifier ->
                    Button(
                        onClick = onViewPdf,
                        enabled = !state.pdfLoading && state.pdf == null,
                        modifier = itemModifier.heightIn(min = Dimensions.MinTouchTarget),
                    ) {
                        if (state.pdfLoading) CircularProgressIndicator(modifier = Modifier.padding(end = Spacing.Xs).padding(2.dp))
                        else Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xs))
                        Text(stringResource(R.string.noipa_view_pdf))
                    }
                },
                second = { itemModifier ->
                    OutlinedButton(
                        onClick = onAddToBudget,
                        modifier = itemModifier.heightIn(min = Dimensions.MinTouchTarget),
                    ) {
                        Icon(Icons.Filled.Savings, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xs))
                        Text(stringResource(R.string.noipa_add_to_budget))
                    }
                },
            )
        }
        item(key = "detail-toggle") { DetailLevelToggle(detail) }
        if (detail.detailed) item(key = "comparison-prev-month") {
            val expectedMonth = payslip.referenceMonth.minusMonths(1)
            if (previousComparison != null) {
                ComparisonCard(
                    title = stringResource(
                        R.string.noipa_payslip_compare_prev_month_title,
                        monthTitle(previousComparison.previousMonth),
                    ),
                    comparison = previousComparison,
                    hidden = amountsHidden,
                )
            } else {
                MissingComparisonCard(
                    title = stringResource(R.string.noipa_payslip_compare_prev_month_title, monthTitle(expectedMonth)),
                    monthName = monthTitle(expectedMonth),
                )
            }
        }
        if (detail.detailed) item(key = "comparison-last-year") {
            val expectedLastYear = payslip.referenceMonth.minusYears(1)
            if (lastYearComparison != null) {
                ComparisonCard(
                    title = stringResource(
                        R.string.noipa_payslip_compare_last_year_title,
                        monthTitle(lastYearComparison.previousMonth),
                    ),
                    comparison = lastYearComparison,
                    hidden = amountsHidden,
                )
            } else {
                MissingComparisonCard(
                    title = stringResource(R.string.noipa_payslip_compare_last_year_title, monthTitle(expectedLastYear)),
                    monthName = monthTitle(expectedLastYear),
                )
            }
        }
        if (auditFindings.isNotEmpty()) {
            item(key = "payslip-audit") { PayslipAuditCard(auditFindings, amountsHidden) }
        }
        state.pdfAnalysis?.takeIf { detail.detailed && it.items.isNotEmpty() }?.let { analysis ->
            item(key = "pdf-analysis") { PdfAnalysisCard(analysis, amountsHidden) }
        }
        if (payslip.earnings.isNotEmpty() || payslip.deductions.isNotEmpty()) {
            item(key = "lines-hint") {
                Text(
                    text = stringResource(R.string.noipa_line_tap_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (payslip.earnings.isNotEmpty()) {
            item(key = "earnings-header") {
                HelpHeader(
                    text = stringResource(R.string.noipa_earnings),
                    help = HelpText(
                        title = stringResource(R.string.noipa_earnings),
                        body = stringResource(R.string.noipa_help_earnings_body),
                        why = stringResource(R.string.noipa_help_earnings_why),
                    ),
                )
            }
            itemsIndexed(payslip.earnings, key = { index, line -> "e-$index-${line.code}-${line.description}" }) { _, line ->
                LineRow(line, MovementType.INCOME, amountsHidden) { explained = line to MovementType.INCOME }
            }
        }
        if (payslip.deductions.isNotEmpty()) {
            item(key = "deductions-header") {
                HelpHeader(
                    text = stringResource(R.string.noipa_deductions),
                    help = HelpText(
                        title = stringResource(R.string.noipa_deductions),
                        body = stringResource(R.string.noipa_help_deductions_body),
                        why = stringResource(R.string.noipa_help_deductions_why),
                    ),
                )
            }
            itemsIndexed(payslip.deductions, key = { index, line -> "d-$index-${line.code}-${line.description}" }) { _, line ->
                LineRow(line, MovementType.EXPENSE, amountsHidden) { explained = line to MovementType.EXPENSE }
            }
        }
    }
    }
    explained?.let { (line, type) ->
        PayslipLineExplainDialog(
            line = line,
            type = type,
            hidden = amountsHidden,
            onDismiss = { explained = null },
        )
    }
}

@Composable
private fun ComparisonCard(title: String, comparison: PayslipComparison, hidden: Boolean) {
    val deltaText = when {
        hidden -> HiddenAmount
        comparison.netDeltaCents > 0L -> "+${formatAmount(comparison.netDeltaCents, false)}"
        comparison.netDeltaCents < 0L -> "−${formatAmount(abs(comparison.netDeltaCents), false)}"
        else -> formatAmount(0L, false)
    }
    val refNetText = if (hidden) HiddenAmount else formatAmount(comparison.previousNetCents, false)
    SurfaceCard {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            LabelValue(
                stringResource(R.string.noipa_payslip_compare_ref_net, monthTitle(comparison.previousMonth)),
                refNetText,
            )
            LabelValue(stringResource(R.string.noipa_payslip_net_delta), deltaText)
            if (comparison.topChanges.isNotEmpty()) {
                comparison.topChanges.forEach { change ->
                    val sign = if (change.deltaCents > 0L) "+" else "−"
                    val amount = if (hidden) HiddenAmount else "$sign${formatAmount(abs(change.deltaCents), false)}"
                    LabelValue(change.description, amount)
                }
            } else {
                Text(
                    stringResource(R.string.noipa_payslip_compare_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun MissingComparisonCard(title: String, monthName: String) {
    SurfaceCard {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                stringResource(R.string.noipa_payslip_compare_missing, monthName),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PayslipAuditCard(
    findings: List<com.nunziotech.koradest.core.domain.calc.PayslipAuditFinding>,
    hidden: Boolean,
) {
    SurfaceCard {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            Text(stringResource(R.string.noipa_audit_title), style = MaterialTheme.typography.titleSmall)
            findings.forEach { finding ->
                val title = when (finding.code) {
                    com.nunziotech.koradest.core.domain.calc.PayslipAuditCode.BRUNETTA_EXEMPT_CHECK ->
                        stringResource(R.string.noipa_audit_brunetta)
                    com.nunziotech.koradest.core.domain.calc.PayslipAuditCode.MISSING_RPD_OR_CIA ->
                        stringResource(R.string.noipa_audit_rpd_cia)
                    com.nunziotech.koradest.core.domain.calc.PayslipAuditCode.NET_DROP_ANOMALY ->
                        stringResource(R.string.noipa_audit_net_drop, finding.detail)
                    com.nunziotech.koradest.core.domain.calc.PayslipAuditCode.TAX_ADJUSTMENT_DETECTED ->
                        stringResource(R.string.noipa_audit_tax_adj)
                    com.nunziotech.koradest.core.domain.calc.PayslipAuditCode.LOAN_OR_ESPERO_DETECTED ->
                        stringResource(R.string.noipa_audit_loan_espero)
                }
                val value = finding.deltaCents?.let { cents ->
                    if (hidden) HiddenAmount else formatAmount(abs(cents), false)
                } ?: finding.detail
                if (value.isNotEmpty()) {
                    LabelValue(title, value)
                } else {
                    Text(title, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun PdfAnalysisCard(analysis: PayslipPdfAnalysis, hidden: Boolean) {
    SurfaceCard {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            Text(stringResource(R.string.noipa_pdf_analysis_title), style = MaterialTheme.typography.titleSmall)
            analysis.items.forEach { item ->
                val value = if (hidden) {
                    HiddenAmount
                } else {
                    val prefix = if (item.isDeduction) "−" else ""
                    "$prefix${formatAmount(item.amountCents, false)}"
                }
                LabelValue(stringResource(pdfCategoryLabel(item.category)), value)
            }
        }
    }
}

private fun pdfCategoryLabel(category: PayslipPdfCategory): Int = when (category) {
    PayslipPdfCategory.BASE_PAY -> R.string.noipa_pdf_cat_base
    PayslipPdfCategory.ALLOWANCE -> R.string.noipa_pdf_cat_allowance
    PayslipPdfCategory.ARREARS -> R.string.noipa_pdf_cat_arrears
    PayslipPdfCategory.SOCIAL_SECURITY -> R.string.noipa_pdf_cat_social
    PayslipPdfCategory.IRPEF -> R.string.noipa_pdf_cat_irpef
    PayslipPdfCategory.REGIONAL_TAX -> R.string.noipa_pdf_cat_regional
    PayslipPdfCategory.MUNICIPAL_TAX -> R.string.noipa_pdf_cat_municipal
    PayslipPdfCategory.TAX_CREDIT -> R.string.noipa_pdf_cat_credit
    PayslipPdfCategory.LOAN_OR_UNION -> R.string.noipa_pdf_cat_other
    PayslipPdfCategory.NET -> R.string.noipa_net
}

@Composable
private fun TotalRow(label: String, cents: Long, type: MovementType?, hidden: Boolean) {
    if (isLargeFontScale()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
        ) {
            Text(label, style = MaterialTheme.typography.titleMedium)
            if (hidden) {
                Text(HiddenAmount, style = MaterialTheme.typography.titleLarge)
            } else {
                AmountText(cents = cents, type = type, style = MaterialTheme.typography.titleLarge)
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            if (hidden) {
                Text(HiddenAmount, style = MaterialTheme.typography.titleLarge)
            } else {
                AmountText(cents = cents, type = type, style = MaterialTheme.typography.titleLarge)
            }
        }
    }
}

@Composable
private fun LineRow(
    line: PayslipLine,
    type: MovementType,
    hidden: Boolean,
    onClick: () -> Unit,
) {
    androidx.compose.material3.Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.S, vertical = Spacing.Xs),
            horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                line.description,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f).padding(end = Spacing.S),
            )
            if (hidden) {
                Text(HiddenAmount, style = MaterialTheme.typography.bodyMedium)
            } else {
                AmountText(cents = line.amountCents, type = type, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

private fun monthLabel(payslip: Payslip): String {
    val month = payslip.referenceMonth
    return month.month.getDisplayName(TextStyle.FULL, Locale.getDefault())
        .replaceFirstChar { it.titlecase() } + " " + month.year
}
