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
internal fun ComparisonCard(title: String, comparison: PayslipComparison, hidden: Boolean) {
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
internal fun MissingComparisonCard(title: String, monthName: String) {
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
internal fun PayslipAuditCard(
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
internal fun PdfAnalysisCard(analysis: PayslipPdfAnalysis, hidden: Boolean) {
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

internal fun pdfCategoryLabel(category: PayslipPdfCategory): Int = when (category) {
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
internal fun TotalRow(label: String, cents: Long, type: MovementType?, hidden: Boolean) {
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
internal fun LineRow(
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

internal fun monthLabel(payslip: Payslip): String {
    val month = payslip.referenceMonth
    return month.month.getDisplayName(TextStyle.FULL, Locale.getDefault())
        .replaceFirstChar { it.titlecase() } + " " + month.year
}
