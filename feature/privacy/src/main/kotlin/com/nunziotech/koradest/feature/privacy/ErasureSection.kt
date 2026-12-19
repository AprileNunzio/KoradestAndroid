package com.nunziotech.koradest.feature.privacy

import androidx.compose.foundation.layout.Arrangement
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveTextButton
import com.nunziotech.koradest.core.designsystem.help.HelpText
import com.nunziotech.koradest.core.designsystem.help.HelpHeader
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.KoradestTextField
import com.nunziotech.koradest.core.designsystem.component.SectionHeader
import com.nunziotech.koradest.core.designsystem.component.message
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing

@Composable
internal fun ErasureSection(onErased: () -> Unit, viewModel: ErasureViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.erased) {
        if (state.erased) onErased()
    }
    HelpHeader(stringResource(R.string.privacy_erasure), HelpText(stringResource(R.string.privacy_erasure), stringResource(R.string.privacy_erasure_help_body), stringResource(R.string.privacy_erasure_help_why)))
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text(
            text = stringResource(R.string.erasure_description),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = Spacing.M),
        )
        ExpressiveButton(
            onClick = { viewModel.onEvent(ErasureEvent.Open) },
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError,
            ),
            modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
        ) { Text(stringResource(R.string.erasure_action)) }
        state.failure?.let {
            Text(
                text = it.message(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = Spacing.M),
            )
        }
    }
    if (state.dialogOpen) {
        AlertDialog(
            onDismissRequest = { viewModel.onEvent(ErasureEvent.Dismiss) },
            title = { Text(stringResource(R.string.erasure_dialog_title)) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(Spacing.S),
                ) {
                    Text(stringResource(R.string.erasure_dialog_message, ErasureViewModel.ConfirmationWord))
                    KoradestTextField(
                        value = state.confirmation,
                        onValueChange = { viewModel.onEvent(ErasureEvent.ConfirmationChanged(it)) },
                        label = stringResource(R.string.erasure_confirmation_label),
                    )
                }
            },
            confirmButton = {
                ExpressiveTextButton(
                    onClick = { viewModel.onEvent(ErasureEvent.Confirm) },
                    enabled = state.confirmed && !state.erasing,
                ) { Text(stringResource(R.string.erasure_confirm)) }
            },
            dismissButton = {
                ExpressiveTextButton(onClick = { viewModel.onEvent(ErasureEvent.Dismiss) }, enabled = !state.erasing) {
                    Text(stringResource(R.string.erasure_cancel))
                }
            },
        )
    }
}
