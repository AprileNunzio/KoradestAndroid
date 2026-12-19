package com.nunziotech.koradest.feature.bilancio.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.core.designsystem.component.ExpressiveSwitch
import com.nunziotech.koradest.feature.bilancio.BudgetEvent
import com.nunziotech.koradest.feature.bilancio.R

@Composable
internal fun HomeDetailToggle(detailed: Boolean, onEvent: (BudgetEvent) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(
                value = detailed,
                role = Role.Switch,
                onValueChange = { onEvent(BudgetEvent.HomeDetailToggled) },
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(if (detailed) R.string.budget_view_detailed else R.string.budget_view_simple),
            style = MaterialTheme.typography.labelLarge,
        )
        ExpressiveSwitch(checked = detailed, onCheckedChange = null)
    }
}
