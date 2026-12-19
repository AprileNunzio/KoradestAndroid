package com.nunziotech.koradest.feature.bilancio.ui

import androidx.compose.foundation.layout.Arrangement
import com.nunziotech.koradest.core.designsystem.component.ExpressiveLinearProgress
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.Pill
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.rich.entranceProgress
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.designsystem.theme.isLargeFontScale
import com.nunziotech.koradest.core.domain.calc.MonthPicture
import com.nunziotech.koradest.feature.bilancio.R
import kotlin.math.abs

private val ComparisonBarHeight = 10.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RealVsProjectedCard(
    picture: MonthPicture,
    hidden: Boolean,
    modifier: Modifier = Modifier,
) {
    val realCents = picture.availableCents
    val projectedCents = picture.projectedEndOfMonthCents
    val scaleMax = maxOf(abs(realCents), abs(projectedCents), 1L).toFloat()
    val realRatio = (abs(realCents) / scaleMax).coerceIn(0f, 1f)
    val projectedRatio = (abs(projectedCents) / scaleMax).coerceIn(0f, 1f)
    val entrance = entranceProgress("real-vs-projected-${picture.month}")
    val spoken = stringResource(
        R.string.budget_real_vs_projected_spoken,
        money(realCents, hidden),
        money(projectedCents, hidden),
    )

    SurfaceCard(modifier = modifier.semantics(mergeDescendants = true) { contentDescription = spoken }) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.S),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = stringResource(R.string.budget_real_vs_projected_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            Explanation(stringResource(R.string.budget_real_vs_projected_hint))
            ComparisonBarRow(
                label = stringResource(R.string.budget_real_today_label),
                amountText = money(realCents, hidden),
                progress = realRatio * entrance,
                color = if (realCents < 0L) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            )
            ComparisonBarRow(
                label = stringResource(R.string.budget_projected_eom_label),
                amountText = money(projectedCents, hidden),
                progress = projectedRatio * entrance,
                color = if (projectedCents < 0L) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
            ) {
                if (picture.expectedCents > 0L) {
                    val incomingText = picture.nextExpectedIncomeDate?.let { date ->
                        stringResource(
                            R.string.budget_real_vs_projected_incoming_date,
                            money(picture.expectedCents, hidden),
                            shortDate(date),
                        )
                    } ?: stringResource(R.string.budget_real_vs_projected_incoming, money(picture.expectedCents, hidden))
                    Pill(incomingText, Accent.PRIMARY)
                }
                if (picture.toPayCents > 0L) {
                    Pill(
                        stringResource(R.string.budget_real_vs_projected_due, money(picture.toPayCents, hidden)),
                        Accent.TERTIARY,
                    )
                }
            }
        }
    }
}

@Composable
private fun ComparisonBarRow(
    label: String,
    amountText: String,
    progress: Float,
    color: Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
        if (isLargeFontScale()) {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                Text(label, style = MaterialTheme.typography.bodyMedium)
                Text(amountText, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = color)
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Text(amountText, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = color)
            }
        }
        ExpressiveLinearProgress(
            wavy = false,
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(ComparisonBarHeight),
            color = color,
        )
    }
}
