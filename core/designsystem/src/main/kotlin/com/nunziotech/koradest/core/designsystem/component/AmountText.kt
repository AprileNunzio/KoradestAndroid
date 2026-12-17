package com.nunziotech.koradest.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.core.designsystem.R
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.model.MovementType

@Composable
fun AmountText(
    cents: Long,
    modifier: Modifier = Modifier,
    type: MovementType? = null,
    style: TextStyle = MaterialTheme.typography.titleMedium,
) {
    val number = remember(cents) { MoneyFormatter.formatNumber(cents) }
    val spoken = when (type) {
        MovementType.INCOME -> stringResource(R.string.ds_amount_income_spoken, number)
        MovementType.EXPENSE -> stringResource(R.string.ds_amount_expense_spoken, number)
        null -> stringResource(R.string.ds_amount_neutral_spoken, number)
    }
    val label = remember(cents, type) { MoneyFormatter.formatSigned(cents, type) }
    Row(
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = spoken },
        horizontalArrangement = Arrangement.spacedBy(Spacing.Xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when (type) {
            MovementType.INCOME -> Icon(
                imageVector = Icons.Filled.ArrowDownward,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            MovementType.EXPENSE -> Icon(
                imageVector = Icons.Filled.ArrowUpward,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.error,
            )
            null -> Unit
        }
        Text(
            text = label,
            style = style,
            maxLines = 1,
            softWrap = false,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            modifier = Modifier.clearAndSetSemantics { },
        )
    }
}
