package com.nunziotech.koradest.feature.privacy

import androidx.activity.compose.rememberLauncherForActivityResult
import com.nunziotech.koradest.core.designsystem.component.ExpressiveLoading
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
import com.nunziotech.koradest.core.designsystem.help.HelpText
import com.nunziotech.koradest.core.designsystem.help.HelpHeader
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.ChoiceField
import com.nunziotech.koradest.core.designsystem.component.KoradestPasswordField
import com.nunziotech.koradest.core.designsystem.component.SectionHeader
import com.nunziotech.koradest.core.designsystem.component.message
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.domain.usecase.ExportDataUseCase
import com.nunziotech.koradest.core.model.ExportFormat

@Composable
internal fun ExportSection(viewModel: ExportViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        viewModel.onEvent(ExportEvent.DestinationChosen(uri?.toString()))
    }
    LaunchedEffect(state.awaitingDestination) {
        state.awaitingDestination?.let { launcher.launch(it) }
    }
    HelpHeader(stringResource(R.string.privacy_export), HelpText(stringResource(R.string.privacy_export), stringResource(R.string.privacy_export_help_body), stringResource(R.string.privacy_export_help_why)))
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text(
            text = stringResource(R.string.export_description),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = Spacing.M),
        )
        ChoiceField(
            value = state.format,
            options = ExportFormat.entries,
            optionLabel = { stringResource(if (it == ExportFormat.JSON) R.string.export_format_json else R.string.export_format_pdf) },
            onSelect = { viewModel.onEvent(ExportEvent.FormatSelected(it)) },
            label = stringResource(R.string.export_format),
        )
        KoradestPasswordField(
            value = state.passphrase,
            onValueChange = { viewModel.onEvent(ExportEvent.PassphraseChanged(it)) },
            label = stringResource(R.string.export_passphrase),
            supportingText = stringResource(R.string.export_passphrase_hint),
            errorMessage = stringResource(R.string.export_error_passphrase).takeIf { ExportDataUseCase.PassphraseField in state.invalidFields },
        )
        KoradestPasswordField(
            value = state.confirmation,
            onValueChange = { viewModel.onEvent(ExportEvent.ConfirmationChanged(it)) },
            label = stringResource(R.string.export_passphrase_confirm),
            errorMessage = stringResource(R.string.export_error_confirmation).takeIf { ExportViewModel.ConfirmationField in state.invalidFields },
        )
        ExpressiveButton(
            onClick = { viewModel.onEvent(ExportEvent.ExportClicked) },
            enabled = !state.exporting,
            modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
        ) {
            if (state.exporting) ExpressiveLoading(modifier = Modifier.padding(end = Spacing.Xs))
            Text(stringResource(R.string.export_action))
        }
        val resultMessage = when {
            state.completed -> stringResource(R.string.export_done)
            state.failure != null -> state.failure?.message()
            else -> null
        }
        resultMessage?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = if (state.completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = Spacing.M),
            )
        }
    }
}
