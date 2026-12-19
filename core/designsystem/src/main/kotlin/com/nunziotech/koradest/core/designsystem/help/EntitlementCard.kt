package com.nunziotech.koradest.core.designsystem.help

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.core.designsystem.R
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.designsystem.rich.HiddenAmount
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.theme.FittedSingleLineText
import com.nunziotech.koradest.core.designsystem.theme.Spacing

@Immutable
data class Entitlement(
    val title: String,
    val amountCents: Long,
    val dateText: String,
    val reason: String,
    val repayCents: Long,
    val repayReason: String?,
    val certainty: Certainty,
    val amountHelp: HelpText,
    val reasonHelp: HelpText,
    val repayHelp: HelpText,
    val certaintyHelp: HelpText,
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EntitlementCard(entitlement: Entitlement, detailed: Boolean, modifier: Modifier = Modifier, hidden: Boolean = false) {
    val amount = remember(entitlement.amountCents, hidden) {
        if (hidden) HiddenAmount else MoneyFormatter.format(entitlement.amountCents)
    }
    SurfaceCard(modifier = modifier) {
        Column(modifier = Modifier.padding(Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            LabelWithHelp(
                label = entitlement.title,
                help = entitlement.amountHelp,
                style = MaterialTheme.typography.titleMedium,
            )
            FittedSingleLineText(
                text = amount,
                style = MaterialTheme.typography.displaySmallEmphasized,
                fontWeight = FontWeight.Bold,
            )
            Text(entitlement.dateText, style = MaterialTheme.typography.bodyMedium)
            if (detailed) {
                LabelWithHelp(
                    label = entitlement.reason,
                    help = entitlement.reasonHelp,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            RepayRow(entitlement, hidden)
            Row(verticalAlignment = Alignment.CenterVertically) {
                CertaintyChip(entitlement.certainty)
                InfoHelp(entitlement.certaintyHelp)
            }
        }
    }
}

@Composable
private fun RepayRow(entitlement: Entitlement, hidden: Boolean) {
    val due = entitlement.repayCents > 0L
    val text = if (due) {
        stringResource(R.string.ds_ent_repay_due, if (hidden) HiddenAmount else MoneyFormatter.format(entitlement.repayCents))
    } else {
        stringResource(R.string.ds_ent_repay_none)
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
        Icon(
            imageVector = if (due) Icons.Filled.Warning else Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = if (due) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text, style = MaterialTheme.typography.titleSmall)
            val reason = entitlement.repayReason
            if (due && reason != null) Text(reason, style = MaterialTheme.typography.bodySmall)
        }
        InfoHelp(entitlement.repayHelp)
    }
}
