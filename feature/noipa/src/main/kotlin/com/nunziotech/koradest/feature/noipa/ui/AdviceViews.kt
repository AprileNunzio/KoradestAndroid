package com.nunziotech.koradest.feature.noipa.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CreditScore
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.domain.calc.Advice
import com.nunziotech.koradest.core.domain.calc.AdviceInput
import com.nunziotech.koradest.core.domain.calc.AdviceKind
import com.nunziotech.koradest.core.domain.calc.NoipaInsights
import com.nunziotech.koradest.core.domain.calc.SchoolRecords
import com.nunziotech.koradest.feature.noipa.NoipaUiState
import com.nunziotech.koradest.feature.noipa.R

internal const val Hidden = "•••••"

internal fun adviceFor(state: NoipaUiState): List<Advice> = NoipaInsights.advice(
    AdviceInput(
        today = state.today,
        payslips = state.snapshot.payslips,
        payments = SchoolRecords.payments(state.archive.school),
        details = state.archive.payments,
        contracts = SchoolRecords.contracts(state.archive.school),
        salaries = state.archive.salaries,
        latestCertificateYear = state.snapshot.certificates.maxOfOrNull { it.taxYear },
    ),
)

private data class AdviceText(
    val icon: ImageVector,
    val accent: Accent,
    val title: String,
    val message: String,
    val more: String,
)

@Composable
private fun Advice.text(hidden: Boolean): AdviceText {
    val money = if (hidden) Hidden else MoneyFormatter.format(amountCents)
    val day = date?.let(::shortDate).orEmpty()
    return when (kind) {
        AdviceKind.NEXT_PAYMENT -> AdviceText(
            Icons.Filled.EventAvailable, Accent.PRIMARY, stringResource(R.string.noipa_advice_next_title),
            if (number >= 0) stringResource(R.string.noipa_advice_next, money, day, number)
            else stringResource(R.string.noipa_advice_next_month, money),
            stringResource(R.string.noipa_advice_next_more),
        )
        AdviceKind.CONTRACT_ENDING -> AdviceText(
            Icons.Filled.HourglassBottom, Accent.TERTIARY, stringResource(R.string.noipa_advice_ending_title),
            stringResource(R.string.noipa_advice_ending, day, number),
            stringResource(R.string.noipa_advice_ending_more),
        )
        AdviceKind.UNEMPLOYMENT_WINDOW -> AdviceText(
            Icons.Filled.SupportAgent, Accent.TERTIARY, stringResource(R.string.noipa_advice_naspi_title),
            stringResource(R.string.noipa_advice_naspi, day, number),
            stringResource(R.string.noipa_advice_naspi_more),
        )
        AdviceKind.PAY_UP -> AdviceText(
            Icons.AutoMirrored.Filled.TrendingUp, Accent.PRIMARY, stringResource(R.string.noipa_advice_up_title),
            stringResource(R.string.noipa_advice_up, number, money),
            stringResource(R.string.noipa_advice_change_more),
        )
        AdviceKind.PAY_DOWN -> AdviceText(
            Icons.AutoMirrored.Filled.TrendingDown, Accent.TERTIARY, stringResource(R.string.noipa_advice_down_title),
            stringResource(R.string.noipa_advice_down, number, money),
            stringResource(R.string.noipa_advice_change_more),
        )
        AdviceKind.LOAN_SHARE -> AdviceText(
            Icons.Filled.CreditScore, Accent.SECONDARY, stringResource(R.string.noipa_advice_loan_title),
            stringResource(R.string.noipa_advice_loan, money, number),
            stringResource(R.string.noipa_advice_loan_more),
        )
        AdviceKind.WITHHELD_SHARE -> AdviceText(
            Icons.Filled.Percent, Accent.SECONDARY, stringResource(R.string.noipa_advice_withheld_title),
            stringResource(R.string.noipa_advice_withheld, number, money),
            stringResource(R.string.noipa_advice_withheld_more),
        )
        AdviceKind.THIRTEENTH -> AdviceText(
            Icons.Filled.CardGiftcard, Accent.PRIMARY, stringResource(R.string.noipa_advice_thirteenth_title),
            stringResource(R.string.noipa_advice_thirteenth),
            stringResource(R.string.noipa_advice_thirteenth_more),
        )
        AdviceKind.CERTIFICATE_READY -> AdviceText(
            Icons.Filled.Description, Accent.SECONDARY, stringResource(R.string.noipa_advice_cu_title, number),
            stringResource(R.string.noipa_advice_cu),
            stringResource(R.string.noipa_advice_cu_more),
        )
    }
}

@Composable
internal fun AdviceCard(advice: Advice, hidden: Boolean, modifier: Modifier = Modifier) {
    val text = advice.text(hidden)
    ExplainCard(text.icon, text.accent, text.title, text.message, text.more, modifier)
}

@Composable
internal fun ExplainCard(
    icon: ImageVector,
    accent: Accent,
    title: String,
    message: String,
    more: String,
    modifier: Modifier = Modifier,
) {
    var open by rememberSaveable(title) { mutableStateOf(false) }
    SurfaceCard(modifier = modifier, onClick = { open = !open }) {
        Column(modifier = Modifier.padding(Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconBadge(icon, accent)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(message, style = MaterialTheme.typography.bodyMedium)
                }
                Icon(
                    imageVector = if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = stringResource(if (open) R.string.noipa_less else R.string.noipa_more),
                )
            }
            AnimatedVisibility(visible = open) { Explanation(more) }
        }
    }
}

@Composable
internal fun MentorHeader(count: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    GradientCard(colors = Gradients.Violet, modifier = modifier, watermark = Icons.Filled.Lightbulb, onClick = onClick) {
        Row(
            modifier = Modifier.padding(Spacing.L),
            horizontalArrangement = Arrangement.spacedBy(Spacing.M),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassBadge(Icons.Filled.Lightbulb)
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.noipa_mentor), style = MaterialTheme.typography.titleLarge, color = OnGradient)
                Text(
                    stringResource(R.string.noipa_mentor_hint, count),
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnGradient,
                )
            }
        }
    }
}

@Composable
internal fun AnalysisButton(modifier: Modifier = Modifier, onClick: () -> Unit) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
    ) {
        Icon(Icons.Filled.Insights, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xs))
        Text(stringResource(R.string.noipa_analysis_open))
    }
}
