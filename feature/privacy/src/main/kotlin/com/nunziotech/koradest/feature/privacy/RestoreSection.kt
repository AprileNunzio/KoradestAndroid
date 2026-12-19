package com.nunziotech.koradest.feature.privacy

import androidx.activity.compose.rememberLauncherForActivityResult
import com.nunziotech.koradest.core.designsystem.component.ExpressiveLoading
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveOutlinedButton
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.ConfirmDialog
import com.nunziotech.koradest.core.designsystem.component.KoradestPasswordField
import com.nunziotech.koradest.core.designsystem.component.SectionHeader
import com.nunziotech.koradest.core.designsystem.component.message
import com.nunziotech.koradest.core.designsystem.rich.LabelValue
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.BackupSummary
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun RestoreSection(viewModel: RestoreViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        viewModel.onEvent(RestoreEvent.FileChosen(uri?.toString()))
    }
    SectionHeader(stringResource(R.string.restore_title))
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text(
            text = stringResource(R.string.restore_description),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = Spacing.M),
        )
        ExpressiveOutlinedButton(
            onClick = { picker.launch(arrayOf("*/*")) },
            enabled = !state.busy,
            modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
        ) {
            Text(
                stringResource(
                    if (state.sourceUri == null) R.string.restore_pick_file else R.string.restore_change_file,
                ),
            )
        }
        if (state.sourceUri != null && state.preview == null) {
            Text(
                text = stringResource(R.string.restore_file_ready),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = Spacing.M),
            )
            KoradestPasswordField(
                value = state.passphrase,
                onValueChange = { viewModel.onEvent(RestoreEvent.PassphraseChanged(it)) },
                label = stringResource(R.string.restore_passphrase),
                errorMessage = stringResource(R.string.restore_error_empty).takeIf { state.invalidPassphrase },
            )
            ExpressiveButton(
                onClick = { viewModel.onEvent(RestoreEvent.InspectClicked) },
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
            ) {
                if (state.busy) ExpressiveLoading(modifier = Modifier.padding(end = Spacing.Xs))
                Text(stringResource(R.string.restore_inspect))
            }
        }
        state.preview?.let { summary ->
            BackupPreviewCard(summary)
            ExpressiveButton(
                onClick = { viewModel.onEvent(RestoreEvent.RestoreRequested) },
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
            ) {
                if (state.busy) ExpressiveLoading(modifier = Modifier.padding(end = Spacing.Xs))
                Text(stringResource(R.string.restore_action))
            }
            ExpressiveOutlinedButton(
                onClick = { viewModel.onEvent(RestoreEvent.ClearPreview) },
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
            ) {
                Text(stringResource(R.string.erasure_cancel))
            }
        }
        val feedback = when {
            state.restored != null -> stringResource(R.string.restore_done)
            state.failure == AppError.Security -> stringResource(R.string.restore_error_security)
            state.failure is AppError.Validation -> stringResource(R.string.restore_error_format)
            state.failure != null -> state.failure?.message()
            else -> null
        }
        feedback?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = if (state.restored != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = Spacing.M),
            )
        }
    }
    if (state.confirmOpen) {
        ConfirmDialog(
            title = stringResource(R.string.restore_confirm_title),
            message = stringResource(R.string.restore_confirm_message),
            confirmLabel = stringResource(R.string.restore_action),
            onConfirm = { viewModel.onEvent(RestoreEvent.RestoreConfirmed) },
            onDismiss = { viewModel.onEvent(RestoreEvent.RestoreDismissed) },
        )
    }
}

@Composable
private fun BackupPreviewCard(summary: BackupSummary) {
    val formatter = remember {
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM).withZone(ZoneId.systemDefault())
    }
    SurfaceCard {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            Text(stringResource(R.string.restore_preview_title), style = MaterialTheme.typography.titleSmall)
            LabelValue(stringResource(R.string.restore_preview_date), formatter.format(summary.generatedAt))
            LabelValue(stringResource(R.string.restore_preview_services), summary.servicesCount.toString())
            LabelValue(stringResource(R.string.restore_preview_titles), summary.titlesCount.toString())
            LabelValue(stringResource(R.string.restore_preview_absences), summary.absencesCount.toString())
            LabelValue(stringResource(R.string.restore_preview_movements), summary.movementsCount.toString())
            LabelValue(stringResource(R.string.restore_preview_payslips), summary.payslipsCount.toString())
            if (summary.vaultDocumentsCount > 0) {
                LabelValue(stringResource(R.string.restore_preview_vault), summary.vaultDocumentsCount.toString())
            }
            if (summary.cachedPdfsCount > 0) {
                LabelValue(stringResource(R.string.restore_preview_pdfs), summary.cachedPdfsCount.toString())
            }
        }
    }
}
