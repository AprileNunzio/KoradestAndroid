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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.designsystem.rich.HiddenAmount
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.domain.calc.AbsenceAlert
import com.nunziotech.koradest.core.domain.calc.AbsenceAlertKind
import com.nunziotech.koradest.core.domain.calc.AbsenceAlertSeverity
import com.nunziotech.koradest.core.domain.calc.AbsenceOutlook

@Composable
internal fun AbsenceOutlookCard(outlook: AbsenceOutlook, amountsHidden: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            Text(stringResource(R.string.absences_outlook_title), style = MaterialTheme.typography.titleMedium)
            outlook.alerts.forEach { alert ->
                Text(
                    text = alertText(alert, amountsHidden),
                    style = MaterialTheme.typography.bodyMedium,
                    color = severityColor(alert.severity),
                )
            }
            Text(
                text = stringResource(R.string.absences_outlook_disclaimer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun severityColor(severity: AbsenceAlertSeverity): Color = when (severity) {
    AbsenceAlertSeverity.CRITICAL -> MaterialTheme.colorScheme.error
    AbsenceAlertSeverity.WARNING -> MaterialTheme.colorScheme.tertiary
    AbsenceAlertSeverity.INFO -> MaterialTheme.colorScheme.onSurface
}

@Composable
private fun alertText(alert: AbsenceAlert, hidden: Boolean): String {
    val days = pluralStringResource(R.plurals.absences_outlook_days, alert.days, alert.days)
    val percent = "${alert.percent}%"
    val amount = if (hidden) HiddenAmount else MoneyFormatter.format(alert.amountCents)
    return when (alert.kind) {
        AbsenceAlertKind.SICK_FULL_PAY_LEFT -> stringResource(R.string.absences_outlook_sick_full, days)
        AbsenceAlertKind.SICK_NEXT_TIER -> stringResource(R.string.absences_outlook_sick_next, days, percent)
        AbsenceAlertKind.SICK_REDUCED_PAY -> stringResource(R.string.absences_outlook_sick_reduced, percent, days)
        AbsenceAlertKind.SICK_UNPAID -> stringResource(R.string.absences_outlook_sick_unpaid, days)
        AbsenceAlertKind.SICK_NEAR_CEILING -> stringResource(R.string.absences_outlook_sick_near, days)
        AbsenceAlertKind.SICK_CEILING_REACHED -> stringResource(R.string.absences_outlook_sick_reached)
        AbsenceAlertKind.SICK_SHORT_NEAR_CEILING -> stringResource(R.string.absences_outlook_sick_short, days)
        AbsenceAlertKind.SICK_COST_THIS_YEAR -> stringResource(R.string.absences_outlook_sick_cost, amount)
        AbsenceAlertKind.PARENTAL_REDUCED_PAY -> stringResource(R.string.absences_outlook_parental, days, percent, amount)
        AbsenceAlertKind.PARENTAL_NEAR_LIMIT -> stringResource(R.string.absences_outlook_parental_near, days)
        AbsenceAlertKind.LAW_104_MONTH_EXCEEDED -> stringResource(R.string.absences_outlook_104, days)
        AbsenceAlertKind.UNPAID_LEAVE_COST -> stringResource(R.string.absences_outlook_unpaid, amount)
    }
}
