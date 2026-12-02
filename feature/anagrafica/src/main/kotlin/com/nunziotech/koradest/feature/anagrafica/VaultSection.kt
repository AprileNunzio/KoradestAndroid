package com.nunziotech.koradest.feature.anagrafica

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.ChoiceField
import com.nunziotech.koradest.core.designsystem.component.DateField
import com.nunziotech.koradest.core.designsystem.component.KoradestTextField
import com.nunziotech.koradest.core.designsystem.component.SectionHeader
import com.nunziotech.koradest.core.designsystem.component.message
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.model.VaultCategory
import com.nunziotech.koradest.core.model.VaultDocument
import java.time.temporal.ChronoUnit

@Composable
internal fun VaultSection(viewModel: VaultViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        viewModel.onEvent(VaultEvent.FilePicked(uri?.toString()))
    }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
        viewModel.onEvent(VaultEvent.ExportTargetChosen(uri?.toString()))
    }
    LaunchedEffect(state.exportingDocId) {
        val doc = state.documents.firstOrNull { it.id == state.exportingDocId } ?: return@LaunchedEffect
        val ext = if ("pdf" in doc.mimeType) "pdf" else "bin"
        exporter.launch("${doc.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(40)}.$ext")
    }
    SectionHeader(stringResource(R.string.vault_title))
    Text(
        text = stringResource(R.string.vault_description),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    OutlinedButton(
        onClick = { picker.launch(arrayOf("application/pdf", "image/*")) },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xs))
        Text(stringResource(R.string.vault_add))
    }
    state.documents.forEach { doc ->
        VaultRow(
            doc = doc,
            today = state.today,
            onExport = { viewModel.onEvent(VaultEvent.ExportRequested(doc.id)) },
            onDelete = { viewModel.onEvent(VaultEvent.DeleteClicked(doc.id)) },
        )
    }
    val notice = when {
        state.savedNotice -> stringResource(R.string.vault_saved)
        state.exportedNotice -> stringResource(R.string.vault_exported)
        state.failure != null -> state.failure?.message()
        else -> null
    }
    notice?.let {
        Text(
            text = it,
            style = MaterialTheme.typography.bodySmall,
            color = if (state.failure != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        )
    }
    if (state.dialogOpen) {
        AlertDialog(
            onDismissRequest = { viewModel.onEvent(VaultEvent.DialogDismissed) },
            title = { Text(stringResource(R.string.vault_add_dialog_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
                    KoradestTextField(
                        value = state.title,
                        onValueChange = { viewModel.onEvent(VaultEvent.TitleChanged(it)) },
                        label = stringResource(R.string.vault_field_title),
                    )
                    ChoiceField(
                        value = state.category,
                        options = VaultCategory.entries,
                        optionLabel = { stringResource(vaultCategoryLabel(it)) },
                        onSelect = { viewModel.onEvent(VaultEvent.CategorySelected(it)) },
                        label = stringResource(R.string.vault_field_category),
                    )
                    DateField(
                        value = state.expiresOn,
                        onValueChange = { viewModel.onEvent(VaultEvent.ExpiryChanged(it)) },
                        label = stringResource(R.string.vault_field_expiry),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    KoradestTextField(
                        value = state.notes,
                        onValueChange = { viewModel.onEvent(VaultEvent.NotesChanged(it)) },
                        label = stringResource(R.string.anagrafica_notes),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.onEvent(VaultEvent.SaveClicked) },
                    enabled = !state.busy && state.title.isNotBlank(),
                ) {
                    Text(stringResource(R.string.anagrafica_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.onEvent(VaultEvent.DialogDismissed) }) {
                    Text(stringResource(R.string.anagrafica_cancel))
                }
            },
        )
    }
}

@Composable
private fun VaultRow(
    doc: VaultDocument,
    today: java.time.LocalDate,
    onExport: () -> Unit,
    onDelete: () -> Unit,
) {
    val expiryNote = doc.expiresOn?.let { exp ->
        val days = ChronoUnit.DAYS.between(today, exp)
        when {
            days < 0L -> stringResource(R.string.vault_expired, shortDate(exp))
            days <= 60L -> stringResource(R.string.vault_expiring, shortDate(exp))
            else -> stringResource(R.string.vault_valid_until, shortDate(exp))
        }
    }
    SurfaceCard {
        Row(
            modifier = Modifier.fillMaxWidth().padding(Spacing.S),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                Text(doc.title, style = MaterialTheme.typography.titleSmall)
                Text(
                    stringResource(vaultCategoryLabel(doc.category)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                expiryNote?.let {
                    val urgent = doc.expiresOn?.let { d -> ChronoUnit.DAYS.between(today, d) <= 60L } == true
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (urgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(onClick = onExport) {
                Icon(Icons.Filled.Download, contentDescription = stringResource(R.string.vault_export_copy))
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.anagrafica_delete))
            }
        }
    }
}

private fun vaultCategoryLabel(category: VaultCategory): Int = when (category) {
    VaultCategory.CONTRACT -> R.string.vault_cat_contract
    VaultCategory.SERVICE_CERTIFICATE -> R.string.vault_cat_certificate
    VaultCategory.DIPLOMA_TITLE -> R.string.vault_cat_title
    VaultCategory.ID_DOCUMENT -> R.string.vault_cat_id
    VaultCategory.MEDICAL -> R.string.vault_cat_medical
    VaultCategory.RECEIPT_730 -> R.string.vault_cat_730
    VaultCategory.OTHER -> R.string.vault_cat_other
}
