package com.nunziotech.koradest.feature.noipa.salary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.core.designsystem.component.AmountText
import com.nunziotech.koradest.core.designsystem.component.KpiCard
import com.nunziotech.koradest.core.designsystem.component.message
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.model.AnnualSalary
import com.nunziotech.koradest.core.model.MovementType
import com.nunziotech.koradest.core.model.SalaryComponent
import com.nunziotech.koradest.feature.noipa.R

private val WideLayoutThreshold = 600.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AnnualSalarySection(state: AnnualSalaryUiState, onEvent: (AnnualSalaryEvent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            state.years.forEach { candidate ->
                FilterChip(
                    selected = candidate == state.year,
                    onClick = { onEvent(AnnualSalaryEvent.YearSelected(candidate)) },
                    label = { Text(candidate.toString()) },
                    modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget),
                )
            }
        }
        val salary = state.salary
        when {
            state.loading -> CircularProgressIndicator()
            salary == null -> Text(
                text = state.failure?.message() ?: stringResource(R.string.noipa_salary_empty),
                style = MaterialTheme.typography.bodyMedium,
            )
            else -> SalaryContent(salary, onApply = { onEvent(AnnualSalaryEvent.ApplyToBudget) })
        }
    }
}

@Composable
private fun SalaryContent(salary: AnnualSalary, onApply: () -> Unit) {
    KpiCard(
        label = stringResource(R.string.noipa_salary_gross_year, salary.year),
        value = MoneyFormatter.format(salary.grossCents),
    )
    KpiCard(
        label = stringResource(R.string.noipa_salary_net_year, salary.year),
        value = MoneyFormatter.format(salary.netCents),
        supporting = stringResource(R.string.noipa_salary_net_monthly, MoneyFormatter.format(salary.averageNetMonthlyCents)),
    )
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        if (maxWidth >= WideLayoutThreshold) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
                ComponentColumn(R.string.noipa_salary_earnings, salary.earnings, MovementType.INCOME, Modifier.weight(1f))
                ComponentColumn(R.string.noipa_salary_withholdings, salary.withholdings, MovementType.EXPENSE, Modifier.weight(1f))
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                ComponentColumn(R.string.noipa_salary_earnings, salary.earnings, MovementType.INCOME, Modifier)
                ComponentColumn(R.string.noipa_salary_withholdings, salary.withholdings, MovementType.EXPENSE, Modifier)
            }
        }
    }
    Button(
        onClick = onApply,
        modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
    ) {
        Text(stringResource(R.string.noipa_salary_apply_budget))
    }
}

@Composable
private fun ComponentColumn(
    titleRes: Int,
    components: List<SalaryComponent>,
    type: MovementType,
    modifier: Modifier,
) {
    if (components.isEmpty()) return
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
        Text(stringResource(titleRes), style = MaterialTheme.typography.titleSmall)
        components.forEach { component ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.Xxs),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(component.key.label()),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f).padding(end = Spacing.S),
                )
                AmountText(cents = component.amountCents, type = type, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
