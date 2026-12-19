package com.nunziotech.koradest.feature.famiglia

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.component.ExpressiveSwitch
import com.nunziotech.koradest.core.designsystem.component.ExpressiveTextButton
import com.nunziotech.koradest.core.designsystem.help.LabelWithHelp
import com.nunziotech.koradest.core.designsystem.theme.Spacing

@Composable
internal fun FormDialog(
    title: String,
    onDismiss: () -> Unit,
    onConfirm: (() -> Unit)?,
    confirmLabel: String = stringResource(R.string.famiglia_confirm),
    dismissLabel: String = stringResource(R.string.famiglia_cancel),
    extraAction: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) { content() }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
                extraAction?.invoke()
                if (onConfirm != null) ExpressiveTextButton(onClick = onConfirm) { Text(confirmLabel) }
            }
        },
        dismissButton = { ExpressiveTextButton(onClick = onDismiss) { Text(dismissLabel) } },
    )
}

@Composable
internal fun HelpedLabel(@StringRes label: Int, @StringRes body: Int, @StringRes why: Int, modifier: Modifier = Modifier) {
    LabelWithHelp(
        label = stringResource(label),
        help = help(label, body, why),
        modifier = modifier.fillMaxWidth(),
        style = MaterialTheme.typography.labelLarge,
    )
}

@Composable
internal fun SwitchRow(
    @StringRes label: Int,
    @StringRes body: Int,
    @StringRes why: Int,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        LabelWithHelp(
            label = stringResource(label),
            help = help(label, body, why),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
        )
        ExpressiveSwitch(checked = checked, onCheckedChange = onChange)
    }
}
