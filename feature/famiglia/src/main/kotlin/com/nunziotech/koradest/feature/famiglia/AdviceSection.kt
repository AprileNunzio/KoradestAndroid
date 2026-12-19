package com.nunziotech.koradest.feature.famiglia

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.component.AmountText
import com.nunziotech.koradest.core.designsystem.component.KpiCard
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.designsystem.help.HelpHeader
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.module.family.AdviceLevel
import com.nunziotech.koradest.module.family.FamilyDashboard
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun MonthExtras(dashboard: FamilyDashboard) {
    val summary = dashboard.summary
    if (summary.dueExpenseCents > 0L) {
        KpiCard(
            label = stringResource(R.string.famiglia_due_expense),
            value = MoneyFormatter.format(summary.dueExpenseCents),
            supporting = if (summary.overdueCount > 0) pluralStringResource(R.plurals.famiglia_overdue_count, summary.overdueCount, summary.overdueCount) else null,
        )
    }
    if (summary.dueIncomeCents > 0L) {
        KpiCard(label = stringResource(R.string.famiglia_due_income), value = MoneyFormatter.format(summary.dueIncomeCents))
    }
    if (summary.expenseByMethod.isNotEmpty()) {
        HelpHeader(
            stringResource(R.string.famiglia_by_method),
            help(R.string.famiglia_by_method, R.string.famiglia_by_method_help_body, R.string.famiglia_by_method_help_why),
        )
        summary.expenseByMethod.entries.sortedByDescending { it.value }.forEach { (method, cents) ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Text(stringResource(methodLabel(method)), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                AmountText(cents = cents)
            }
        }
    }
}

@Composable
internal fun AdviceSection(dashboard: FamilyDashboard, onOpen: (String) -> Unit) {
    val advice = dashboard.advice
    val dateFormatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    HelpHeader(
        stringResource(R.string.famiglia_advice),
        help(R.string.famiglia_advice, R.string.famiglia_advice_help_body, R.string.famiglia_advice_help_why),
    )
    val message = when (advice.level) {
        AdviceLevel.NOTHING_DUE -> stringResource(R.string.famiglia_advice_nothing)
        AdviceLevel.COMFORTABLE -> stringResource(R.string.famiglia_advice_comfortable, MoneyFormatter.format(advice.monthlyToReserveCents))
        AdviceLevel.TIGHT -> stringResource(
            R.string.famiglia_advice_tight,
            MoneyFormatter.format(advice.monthlyToReserveCents),
            MoneyFormatter.format(advice.monthlySurplusCents),
        )
        AdviceLevel.SHORTFALL -> stringResource(R.string.famiglia_advice_shortfall, MoneyFormatter.format(advice.monthlyToReserveCents))
    }
    Text(
        message,
        style = MaterialTheme.typography.bodyLarge,
        color = if (advice.level == AdviceLevel.SHORTFALL) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
    )
    advice.upcoming.forEach { item ->
        Column(
            Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget).clickable { onOpen(item.transactionId) },
            verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
        ) {
            Text(item.description, style = MaterialTheme.typography.bodyLarge)
            Text(
                stringResource(
                    if (item.overdue) R.string.famiglia_upcoming_overdue else R.string.famiglia_upcoming_due,
                    item.dueDate.format(dateFormatter),
                    MoneyFormatter.format(item.remainingCents),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = if (item.overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                if (item.toReserveCents == 0L) {
                    stringResource(R.string.famiglia_upcoming_reserved_all)
                } else {
                    stringResource(
                        R.string.famiglia_upcoming_to_reserve,
                        MoneyFormatter.format(item.reservedCents),
                        MoneyFormatter.format(item.toReserveCents),
                        MoneyFormatter.format(item.suggestedMonthlyCents),
                    )
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
