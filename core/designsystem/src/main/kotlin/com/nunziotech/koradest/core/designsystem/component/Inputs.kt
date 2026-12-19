package com.nunziotech.koradest.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import com.nunziotech.koradest.core.designsystem.R
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing

@Composable
fun KoradestTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    errorMessage: String? = null,
    supportingText: String? = null,
    singleLine: Boolean = true,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Dimensions.MinTouchTarget + Spacing.Xs)
            .semantics { if (errorMessage != null) error(errorMessage) },
        enabled = enabled,
        isError = errorMessage != null,
        singleLine = singleLine,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        supportingText = {
            val text = errorMessage ?: supportingText
            if (text != null) Text(text)
        },
    )
}

@Composable
fun LabeledProgress(
    label: String,
    valueText: String,
    progress: Float,
    modifier: Modifier = Modifier,
) {
    val clamped = progress.coerceIn(0f, 1f)
    val spoken = stringResource(R.string.ds_progress_spoken, label, valueText, (clamped * 100).toInt())
    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { contentDescription = spoken },
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.clearAndSetSemantics { },
        )
        LinearWavyProgressIndicator(
            progress = { clamped },
            modifier = Modifier
                .fillMaxWidth()
                .clearAndSetSemantics { },
        )
        Text(
            text = valueText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.clearAndSetSemantics { },
        )
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmLabel: String = stringResource(R.string.ds_confirm),
    dismissLabel: String = stringResource(R.string.ds_cancel),
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(message)
            }
        },
        confirmButton = { ExpressiveTextButton(onClick = onConfirm) { Text(confirmLabel) } },
        dismissButton = { ExpressiveTextButton(onClick = onDismiss) { Text(dismissLabel) } },
    )
}

@Composable
fun KoradestPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    errorMessage: String? = null,
    supportingText: String? = null,
) {
    val fieldState = rememberTextFieldState(value)
    LaunchedEffect(Unit) {
        snapshotFlow { fieldState.text.toString() }.collect { text -> if (text != value) onValueChange(text) }
    }
    LaunchedEffect(value) {
        if (fieldState.text.toString() != value) fieldState.setTextAndPlaceCursorAtEnd(value)
    }
    OutlinedSecureTextField(
        state = fieldState,
        label = { Text(label) },
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Dimensions.MinTouchTarget + Spacing.Xs)
            .semantics { if (errorMessage != null) error(errorMessage) },
        isError = errorMessage != null,
        supportingText = {
            val text = errorMessage ?: supportingText
            if (text != null) Text(text)
        },
    )
}
