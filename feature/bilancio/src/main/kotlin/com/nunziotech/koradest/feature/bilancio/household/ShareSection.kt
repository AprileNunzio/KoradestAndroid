package com.nunziotech.koradest.feature.bilancio.household

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.core.designsystem.component.ExpressiveSwitch
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.GroupTitle
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.rich.appear
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.model.SyncShare
import com.nunziotech.koradest.feature.bilancio.BudgetEvent
import com.nunziotech.koradest.feature.bilancio.R

@Composable
internal fun ShareSection(shared: Set<SyncShare>, onEvent: (BudgetEvent) -> Unit) {
    Column(modifier = Modifier.appear(2), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
        GroupTitle(stringResource(R.string.share_title), Modifier.semantics { heading() })
        Explanation(stringResource(R.string.share_explain))
        SurfaceCard {
            Column(modifier = Modifier.padding(Spacing.S)) {
                SyncShare.entries.forEach { kind ->
                    ShareRow(kind, kind in shared) { onEvent(BudgetEvent.SyncShareToggled(kind)) }
                }
            }
        }
    }
}

@Composable
private fun ShareRow(kind: SyncShare, checked: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = { onToggle() }),
        horizontalArrangement = Arrangement.spacedBy(Spacing.S),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(kind.label()), style = MaterialTheme.typography.titleSmall)
            Text(
                stringResource(kind.hint()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        ExpressiveSwitch(checked = checked, onCheckedChange = null)
    }
}

private fun SyncShare.label(): Int = when (this) {
    SyncShare.ACCOUNTS -> R.string.share_accounts
    SyncShare.CARDS -> R.string.share_cards
    SyncShare.LOANS -> R.string.share_loans
    SyncShare.PLANNED_ITEMS -> R.string.share_items
    SyncShare.LEASES -> R.string.share_leases
}

private fun SyncShare.hint(): Int = when (this) {
    SyncShare.ACCOUNTS -> R.string.share_accounts_hint
    SyncShare.CARDS -> R.string.share_cards_hint
    SyncShare.LOANS -> R.string.share_loans_hint
    SyncShare.PLANNED_ITEMS -> R.string.share_items_hint
    SyncShare.LEASES -> R.string.share_leases_hint
}
