package com.nunziotech.koradest.feature.anagrafica

import androidx.annotation.StringRes
import com.nunziotech.koradest.core.designsystem.component.ExpressiveIconButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveFilledTonalButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveTextButton
import com.nunziotech.koradest.core.designsystem.help.HelpText
import com.nunziotech.koradest.core.designsystem.help.HelpHeader
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.nunziotech.koradest.core.designsystem.component.ChoiceField
import com.nunziotech.koradest.core.designsystem.component.DateField
import com.nunziotech.koradest.core.designsystem.component.KoradestTextField
import com.nunziotech.koradest.core.designsystem.component.SectionHeader
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.ListRow
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.module.profile.DocumentType
import com.nunziotech.koradest.module.profile.IdentityDocument
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID

@Composable
internal fun DocumentsTabSection(
    state: AnagraficaUiState,
    onEvent: (AnagraficaEvent) -> Unit,
) {
    var showAddDialog by remember { mutableStateOf(false) }

    HelpHeader(stringResource(R.string.anagrafica_documents), HelpText(stringResource(R.string.anagrafica_documents), stringResource(R.string.anagrafica_documents_help_body), stringResource(R.string.anagrafica_documents_help_why)))
    if (state.expiredDocumentsCount > 0) {
        ListRow(
            icon = Icons.Filled.Warning,
            accent = Accent.TERTIARY,
            title = pluralStringResource(
                R.plurals.anagrafica_documents_expired_banner,
                state.expiredDocumentsCount,
                state.expiredDocumentsCount,
            ),
            subtitle = stringResource(R.string.anagrafica_documents_expired_hint),
        )
    }
    if (state.expiringDocumentsCount > 0) {
        ListRow(
            icon = Icons.Filled.Warning,
            accent = Accent.SECONDARY,
            title = pluralStringResource(
                R.plurals.anagrafica_documents_expiring_banner,
                state.expiringDocumentsCount,
                state.expiringDocumentsCount,
            ),
            subtitle = stringResource(R.string.anagrafica_documents_expiring_hint),
        )
    }

    ExpressiveFilledTonalButton(
        onClick = { showAddDialog = true },
        modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
    ) {
        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xs))
        Text(stringResource(R.string.anagrafica_add_document))
    }

    if (state.profile.documents.isEmpty()) {
        Explanation(stringResource(R.string.anagrafica_documents_empty))
    } else {
        state.profile.documents.sortedBy { it.expiresOn }.forEach { doc ->
            val daysLeft = ChronoUnit.DAYS.between(state.today, doc.expiresOn).toInt()
            val highlight = when {
                daysLeft < 0 -> stringResource(R.string.anagrafica_doc_status_expired)
                daysLeft <= 60 -> pluralStringResource(R.plurals.anagrafica_doc_status_expiring, daysLeft, daysLeft)
                else -> stringResource(R.string.anagrafica_doc_status_valid)
            }
            val accent = when {
                daysLeft < 0 -> Accent.TERTIARY
                daysLeft <= 60 -> Accent.SECONDARY
                else -> Accent.PRIMARY
            }
            val tail = doc.number.takeLast(4)
            ListRow(
                icon = Icons.Filled.Badge,
                accent = accent,
                title = stringResource(documentTypeLabel(doc.type)),
                highlight = highlight,
                subtitle = stringResource(
                    R.string.anagrafica_document_line,
                    tail,
                    shortDate(doc.expiresOn),
                    doc.issuer,
                ),
                trailing = {
                    ExpressiveIconButton(onClick = { onEvent(AnagraficaEvent.RemoveDocument(doc.id)) }) {
                        Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.anagrafica_delete))
                    }
                },
            )
        }
    }

    if (showAddDialog) {
        AddDocumentDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { doc ->
                onEvent(AnagraficaEvent.AddDocument(doc))
                showAddDialog = false
            },
        )
    }
}

@Composable
private fun AddDocumentDialog(
    onDismiss: () -> Unit,
    onAdd: (IdentityDocument) -> Unit,
) {
    var type by remember { mutableStateOf(DocumentType.IDENTITY_CARD) }
    var number by remember { mutableStateOf("") }
    var issuer by remember { mutableStateOf("") }
    var issuedOn by remember { mutableStateOf<LocalDate?>(null) }
    var expiresOn by remember { mutableStateOf<LocalDate?>(null) }
    val ready = number.isNotBlank() &&
        issuer.isNotBlank() &&
        issuedOn != null &&
        expiresOn != null &&
        !expiresOn!!.isBefore(issuedOn)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.anagrafica_add_document)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                ChoiceField(
                    value = type,
                    options = DocumentType.entries,
                    optionLabel = { stringResource(documentTypeLabel(it)) },
                    onSelect = { type = it },
                    label = stringResource(R.string.anagrafica_document_type),
                )
                KoradestTextField(
                    value = number,
                    onValueChange = { number = it.uppercase().take(30) },
                    label = stringResource(R.string.anagrafica_document_number),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                )
                KoradestTextField(
                    value = issuer,
                    onValueChange = { issuer = it },
                    label = stringResource(R.string.anagrafica_document_issuer),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                )
                DateField(
                    value = issuedOn,
                    onValueChange = { issuedOn = it },
                    label = stringResource(R.string.anagrafica_document_issued),
                )
                DateField(
                    value = expiresOn,
                    onValueChange = { expiresOn = it },
                    label = stringResource(R.string.anagrafica_document_expires),
                )
            }
        },
        confirmButton = {
            ExpressiveTextButton(
                enabled = ready,
                onClick = {
                    val issued = issuedOn ?: return@ExpressiveTextButton
                    val expires = expiresOn ?: return@ExpressiveTextButton
                    onAdd(
                        IdentityDocument(
                            id = UUID.randomUUID().toString(),
                            type = type,
                            number = number.trim(),
                            issuer = issuer.trim(),
                            issuedOn = issued,
                            expiresOn = expires,
                        ),
                    )
                },
            ) { Text(stringResource(R.string.anagrafica_confirm)) }
        },
        dismissButton = {
            ExpressiveTextButton(onClick = onDismiss) { Text(stringResource(R.string.anagrafica_cancel)) }
        },
    )
}

@StringRes
private fun documentTypeLabel(value: DocumentType): Int = when (value) {
    DocumentType.IDENTITY_CARD -> R.string.anagrafica_doc_identity_card
    DocumentType.PASSPORT -> R.string.anagrafica_doc_passport
    DocumentType.DRIVING_LICENCE -> R.string.anagrafica_doc_driving
    DocumentType.RESIDENCE_PERMIT -> R.string.anagrafica_doc_residence_permit
}
