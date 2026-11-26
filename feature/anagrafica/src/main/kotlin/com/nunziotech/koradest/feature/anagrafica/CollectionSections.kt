package com.nunziotech.koradest.feature.anagrafica

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import com.nunziotech.koradest.core.designsystem.component.ChoiceField
import com.nunziotech.koradest.core.designsystem.component.DateField
import com.nunziotech.koradest.core.designsystem.component.KoradestTextField
import com.nunziotech.koradest.core.designsystem.component.SectionHeader
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.module.profile.BankAccountRef
import com.nunziotech.koradest.module.profile.Dependent
import com.nunziotech.koradest.module.profile.DocumentType
import com.nunziotech.koradest.module.profile.EducationLevel
import com.nunziotech.koradest.module.profile.EducationTitle
import com.nunziotech.koradest.module.profile.IdentityDocument
import com.nunziotech.koradest.module.profile.ProfileValidator
import com.nunziotech.koradest.module.profile.Relationship
import java.time.LocalDate
import java.util.UUID

private enum class Dialog { DOCUMENT, EDUCATION, BANK, DEPENDENT }

@Composable
internal fun CollectionSections(state: AnagraficaUiState, onEvent: (AnagraficaEvent) -> Unit) {
    var dialog by remember { mutableStateOf<Dialog?>(null) }
    val delete = stringResource(R.string.anagrafica_delete)
    val profile = state.profile

    SectionHeader(stringResource(R.string.anagrafica_documents))
    profile.documents.forEach { document ->
        CollectionRow(
            title = stringResource(documentTypeLabel(document.type)),
            subtitle = stringResource(R.string.anagrafica_document_line, document.number.takeLast(4), document.expiresOn.toString()),
            deleteLabel = delete,
            onDelete = { onEvent(AnagraficaEvent.RemoveDocument(document.id)) },
        )
    }
    AddButton(stringResource(R.string.anagrafica_add_document)) { dialog = Dialog.DOCUMENT }

    SectionHeader(stringResource(R.string.anagrafica_education))
    profile.education.forEach { title ->
        CollectionRow(
            title = title.name,
            subtitle = stringResource(R.string.anagrafica_education_line, title.institution, title.year),
            deleteLabel = delete,
            onDelete = { onEvent(AnagraficaEvent.RemoveEducation(title.id)) },
        )
    }
    AddButton(stringResource(R.string.anagrafica_add_education)) { dialog = Dialog.EDUCATION }

    SectionHeader(stringResource(R.string.anagrafica_bank))
    profile.bankAccounts.forEach { account ->
        CollectionRow(
            title = account.holder,
            subtitle = stringResource(R.string.anagrafica_bank_line, account.iban.takeLast(4)),
            deleteLabel = delete,
            onDelete = { onEvent(AnagraficaEvent.RemoveBankAccount(account.id)) },
        )
    }
    AddButton(stringResource(R.string.anagrafica_add_bank)) { dialog = Dialog.BANK }

    SectionHeader(stringResource(R.string.anagrafica_dependents))
    profile.dependents.forEach { dependent ->
        CollectionRow(
            title = "${dependent.firstName} ${dependent.lastName}",
            subtitle = stringResource(relationshipLabel(dependent.relationship)),
            deleteLabel = delete,
            onDelete = { onEvent(AnagraficaEvent.RemoveDependent(dependent.id)) },
        )
    }
    AddButton(stringResource(R.string.anagrafica_add_dependent)) { dialog = Dialog.DEPENDENT }

    val close = { dialog = null }
    when (dialog) {
        Dialog.DOCUMENT -> DocumentDialog(close) { onEvent(AnagraficaEvent.AddDocument(it)); close() }
        Dialog.EDUCATION -> EducationDialog(close) { onEvent(AnagraficaEvent.AddEducation(it)); close() }
        Dialog.BANK -> BankDialog(close) { onEvent(AnagraficaEvent.AddBankAccount(it)); close() }
        Dialog.DEPENDENT -> DependentDialog(close) { onEvent(AnagraficaEvent.AddDependent(it)); close() }
        null -> Unit
    }
}

@Composable
private fun FormDialog(
    title: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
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
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.anagrafica_confirm)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.anagrafica_cancel)) } },
    )
}

@Composable
private fun DocumentDialog(onDismiss: () -> Unit, onConfirm: (IdentityDocument) -> Unit) {
    var type by remember { mutableStateOf(DocumentType.IDENTITY_CARD) }
    var number by remember { mutableStateOf("") }
    var issuer by remember { mutableStateOf("") }
    var issued by remember { mutableStateOf<LocalDate?>(null) }
    var expires by remember { mutableStateOf<LocalDate?>(null) }
    var invalid by remember { mutableStateOf(false) }
    val error = stringResource(R.string.anagrafica_error_invalid).takeIf { invalid }
    FormDialog(
        title = stringResource(R.string.anagrafica_add_document),
        onDismiss = onDismiss,
        onConfirm = {
            val issuedOn = issued
            val expiresOn = expires
            val candidate = if (issuedOn != null && expiresOn != null) {
                IdentityDocument(UUID.randomUUID().toString(), type, number.trim(), issuer.trim(), issuedOn, expiresOn)
            } else {
                null
            }
            if (candidate == null || ProfileValidator.document(candidate) != null) invalid = true else onConfirm(candidate)
        },
    ) {
        ChoiceField(
            value = type,
            options = DocumentType.entries,
            optionLabel = { stringResource(documentTypeLabel(it)) },
            onSelect = { type = it },
            label = stringResource(R.string.anagrafica_document_type),
        )
        KoradestTextField(number, { number = it.uppercase().take(30) }, stringResource(R.string.anagrafica_document_number), errorMessage = error.takeIf { number.isBlank() })
        KoradestTextField(issuer, { issuer = it }, stringResource(R.string.anagrafica_document_issuer), errorMessage = error.takeIf { issuer.isBlank() })
        DateField(issued, { issued = it }, stringResource(R.string.anagrafica_document_issued), errorMessage = error.takeIf { issued == null })
        DateField(expires, { expires = it }, stringResource(R.string.anagrafica_document_expires), errorMessage = error.takeIf { expires == null })
    }
}

@Composable
private fun EducationDialog(onDismiss: () -> Unit, onConfirm: (EducationTitle) -> Unit) {
    var level by remember { mutableStateOf(EducationLevel.HIGH_SCHOOL_DIPLOMA) }
    var name by remember { mutableStateOf("") }
    var institution by remember { mutableStateOf("") }
    var year by remember { mutableStateOf("") }
    var grade by remember { mutableStateOf("") }
    var invalid by remember { mutableStateOf(false) }
    val error = stringResource(R.string.anagrafica_error_invalid).takeIf { invalid }
    FormDialog(
        title = stringResource(R.string.anagrafica_add_education),
        onDismiss = onDismiss,
        onConfirm = {
            val candidate = EducationTitle(UUID.randomUUID().toString(), level, name.trim(), institution.trim(), year.toIntOrNull() ?: 0, grade.trim())
            if (ProfileValidator.education(candidate, LocalDate.now()) != null) invalid = true else onConfirm(candidate)
        },
    ) {
        ChoiceField(
            value = level,
            options = EducationLevel.entries,
            optionLabel = { stringResource(educationLevelLabel(it)) },
            onSelect = { level = it },
            label = stringResource(R.string.anagrafica_education_level),
        )
        KoradestTextField(name, { name = it }, stringResource(R.string.anagrafica_education_name), errorMessage = error.takeIf { name.isBlank() })
        KoradestTextField(institution, { institution = it }, stringResource(R.string.anagrafica_education_institution), errorMessage = error.takeIf { institution.isBlank() })
        KoradestTextField(
            year,
            { year = it.filter(Char::isDigit).take(4) },
            stringResource(R.string.anagrafica_education_year),
            errorMessage = error.takeIf { year.toIntOrNull() == null },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        KoradestTextField(grade, { grade = it.take(20) }, stringResource(R.string.anagrafica_education_grade))
    }
}

@Composable
private fun BankDialog(onDismiss: () -> Unit, onConfirm: (BankAccountRef) -> Unit) {
    var holder by remember { mutableStateOf("") }
    var iban by remember { mutableStateOf("") }
    var bank by remember { mutableStateOf("") }
    var invalid by remember { mutableStateOf(false) }
    val error = stringResource(R.string.anagrafica_error_invalid).takeIf { invalid }
    FormDialog(
        title = stringResource(R.string.anagrafica_add_bank),
        onDismiss = onDismiss,
        onConfirm = {
            val candidate = BankAccountRef(UUID.randomUUID().toString(), holder.trim(), iban, bank.trim())
            if (ProfileValidator.bankAccount(candidate) != null) invalid = true else onConfirm(candidate)
        },
    ) {
        KoradestTextField(holder, { holder = it }, stringResource(R.string.anagrafica_bank_holder), errorMessage = error.takeIf { holder.isBlank() })
        KoradestTextField(
            iban,
            { iban = it.uppercase().filter(Char::isLetterOrDigit).take(27) },
            stringResource(R.string.anagrafica_iban),
            errorMessage = error.takeIf { iban.length != 27 },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
        )
        KoradestTextField(bank, { bank = it }, stringResource(R.string.anagrafica_bank_name))
    }
}

@Composable
private fun DependentDialog(onDismiss: () -> Unit, onConfirm: (Dependent) -> Unit) {
    var first by remember { mutableStateOf("") }
    var last by remember { mutableStateOf("") }
    var birth by remember { mutableStateOf<LocalDate?>(null) }
    var relationship by remember { mutableStateOf(Relationship.CHILD) }
    var fiscal by remember { mutableStateOf("") }
    var invalid by remember { mutableStateOf(false) }
    val error = stringResource(R.string.anagrafica_error_invalid).takeIf { invalid }
    FormDialog(
        title = stringResource(R.string.anagrafica_add_dependent),
        onDismiss = onDismiss,
        onConfirm = {
            val birthDate = birth
            val candidate = if (birthDate != null) {
                Dependent(UUID.randomUUID().toString(), first.trim(), last.trim(), birthDate, relationship, fiscal, false)
            } else {
                null
            }
            if (candidate == null || ProfileValidator.dependent(candidate, LocalDate.now()) != null) invalid = true else onConfirm(candidate)
        },
    ) {
        KoradestTextField(first, { first = it }, stringResource(R.string.anagrafica_first_name), errorMessage = error.takeIf { first.isBlank() })
        KoradestTextField(last, { last = it }, stringResource(R.string.anagrafica_last_name), errorMessage = error.takeIf { last.isBlank() })
        DateField(birth, { birth = it }, stringResource(R.string.anagrafica_birth_date), errorMessage = error.takeIf { birth == null })
        ChoiceField(
            value = relationship,
            options = Relationship.entries,
            optionLabel = { stringResource(relationshipLabel(it)) },
            onSelect = { relationship = it },
            label = stringResource(R.string.anagrafica_relationship),
        )
        KoradestTextField(
            fiscal,
            { fiscal = it.uppercase().filter(Char::isLetterOrDigit).take(16) },
            stringResource(R.string.anagrafica_fiscal_code),
            errorMessage = error.takeIf { fiscal.isNotEmpty() && fiscal.length != 16 },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
        )
    }
}

@StringRes
private fun documentTypeLabel(value: DocumentType): Int = when (value) {
    DocumentType.IDENTITY_CARD -> R.string.anagrafica_doc_identity_card
    DocumentType.PASSPORT -> R.string.anagrafica_doc_passport
    DocumentType.DRIVING_LICENCE -> R.string.anagrafica_doc_driving
    DocumentType.RESIDENCE_PERMIT -> R.string.anagrafica_doc_residence_permit
}

@StringRes
private fun educationLevelLabel(value: EducationLevel): Int = when (value) {
    EducationLevel.MIDDLE_SCHOOL -> R.string.anagrafica_edu_middle
    EducationLevel.PROFESSIONAL_QUALIFICATION -> R.string.anagrafica_edu_qualification
    EducationLevel.HIGH_SCHOOL_DIPLOMA -> R.string.anagrafica_edu_diploma
    EducationLevel.BACHELOR -> R.string.anagrafica_edu_bachelor
    EducationLevel.MASTER -> R.string.anagrafica_edu_master
    EducationLevel.POSTGRADUATE -> R.string.anagrafica_edu_postgraduate
}

@StringRes
private fun relationshipLabel(value: Relationship): Int = when (value) {
    Relationship.SPOUSE -> R.string.anagrafica_rel_spouse
    Relationship.CHILD -> R.string.anagrafica_rel_child
    Relationship.PARENT -> R.string.anagrafica_rel_parent
    Relationship.OTHER -> R.string.anagrafica_rel_other
}
