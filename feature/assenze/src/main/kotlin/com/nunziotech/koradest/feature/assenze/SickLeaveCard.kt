package com.nunziotech.koradest.feature.assenze

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.component.LabeledProgress
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.Pill
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.domain.calc.SickLeaveRegime
import com.nunziotech.koradest.core.domain.calc.SickLeaveStats

@Composable
internal fun SickLeaveCard(stats: SickLeaveStats) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            Text(stringResource(R.string.absences_sick_title), style = MaterialTheme.typography.titleMedium)
            when (stats.regime) {
                SickLeaveRegime.PERMANENT -> Pill(stringResource(R.string.absences_sick_regime_permanent), Accent.PRIMARY)
                SickLeaveRegime.FIXED_TERM -> Pill(stringResource(R.string.absences_sick_regime_fixed), Accent.SECONDARY)
                SickLeaveRegime.SHORT_SUBSTITUTION -> Pill(stringResource(R.string.absences_sick_regime_short), Accent.TERTIARY)
                SickLeaveRegime.UNKNOWN -> Text(
                    text = stringResource(R.string.absences_sick_not_applicable),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            val windowLabel = if (stats.regime == SickLeaveRegime.SHORT_SUBSTITUTION) {
                R.string.absences_sick_window_year
            } else {
                R.string.absences_sick_window
            }
            LabeledProgress(
                label = stringResource(windowLabel),
                valueText = stringResource(R.string.absences_leave_ratio, stats.daysInWindow, stats.ceilingDays),
                progress = stats.progress,
            )
            if (stats.tiersApplicable) {
                if (stats.fullPayLimit > 0) {
                    Text(
                        stringResource(R.string.absences_tier_full, stats.daysAtFullPay, stats.fullPayLimit),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                if (stats.ninetyPercentLimit > 0) {
                    Text(
                        stringResource(R.string.absences_tier_ninety, stats.daysAtNinetyPercent, stats.ninetyPercentLimit),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                if (stats.fiftyPercentLimit > 0) {
                    Text(
                        stringResource(R.string.absences_tier_fifty, stats.daysAtFiftyPercent, stats.fiftyPercentLimit),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                if (stats.daysUnpaid > 0) {
                    Text(
                        stringResource(R.string.absences_tier_unpaid, stats.daysUnpaid),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Text(
                    text = pluralStringResource(R.plurals.absences_remaining, stats.daysRemaining, stats.daysRemaining),
                    style = MaterialTheme.typography.titleSmall,
                )
            }
        }
    }
}
