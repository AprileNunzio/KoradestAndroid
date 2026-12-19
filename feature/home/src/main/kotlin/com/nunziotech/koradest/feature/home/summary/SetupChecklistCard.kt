package com.nunziotech.koradest.feature.home.summary

import androidx.compose.foundation.clickable
import com.nunziotech.koradest.core.designsystem.component.ExpressiveLinearProgress
import com.nunziotech.koradest.core.designsystem.component.ExpressiveTextButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.domain.usecase.Dashboard
import com.nunziotech.koradest.feature.home.HomeShortcut
import com.nunziotech.koradest.feature.home.R

private data class SetupStep(
    val labelRes: Int,
    val done: Boolean,
    val shortcut: HomeShortcut,
)

@Composable
internal fun SetupChecklistCard(
    dashboard: Dashboard,
    biometricEnabled: Boolean,
    onOpen: (HomeShortcut) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val steps = listOf(
        SetupStep(
            labelRes = R.string.home_setup_biometric,
            done = biometricEnabled,
            shortcut = HomeShortcut.SETTINGS,
        ),
        SetupStep(
            labelRes = R.string.home_setup_noipa,
            done = dashboard.credits.next != null || dashboard.credits.last != null || dashboard.userName.isNotBlank(),
            shortcut = HomeShortcut.NOIPA,
        ),
        SetupStep(
            labelRes = R.string.home_setup_career,
            done = dashboard.service != null,
            shortcut = HomeShortcut.CAREER,
        ),
        SetupStep(
            labelRes = R.string.home_setup_budget,
            done = dashboard.budgetStarted,
            shortcut = HomeShortcut.BUDGET,
        ),
    )
    val completed = steps.count { it.done }
    if (completed == steps.size) return

    SurfaceCard(modifier = modifier) {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.home_setup_title), style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = pluralStringResource(R.plurals.home_setup_progress, steps.size, completed, steps.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                ExpressiveTextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.home_setup_dismiss))
                }
            }
            ExpressiveLinearProgress(
                progress = { completed.toFloat() / steps.size },
                modifier = Modifier.fillMaxWidth(),
            )
            steps.forEach { step ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpen(step.shortcut) }
                        .padding(vertical = Spacing.Xxs),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (step.done) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (step.done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(step.labelRes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (step.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}
