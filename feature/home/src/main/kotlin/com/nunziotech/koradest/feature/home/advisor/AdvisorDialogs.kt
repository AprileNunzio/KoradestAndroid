package com.nunziotech.koradest.feature.home.advisor

import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.component.ExpressiveFilledTonalButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveTextButton
import com.nunziotech.koradest.feature.home.R
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import com.nunziotech.koradest.core.designsystem.component.KoradestTextField
import com.nunziotech.koradest.core.designsystem.rich.ChoiceChips
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.domain.calc.FiscalPdfParser
import com.nunziotech.koradest.core.model.ExtraCuSource
import com.nunziotech.koradest.core.model.Filed730Record
import com.nunziotech.koradest.core.model.IseeProfile
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToLong

@Composable
internal fun IseeDialog(
    current: IseeProfile,
    onSave: (valueCents: Long?, year: Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    var valueText by remember {
        mutableStateOf(current.valueCents?.let(::formatCentsInput) ?: "")
    }
    var yearText by remember {
        mutableStateOf((current.year ?: LocalDate.now().year).toString())
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.advisor_ui_valore_isee)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                Text(
                    text = stringResource(R.string.advisor_ui_inserisci_il_valore_dell_attestazione),
                    style = MaterialTheme.typography.bodyMedium,
                )
                KoradestTextField(
                    value = valueText,
                    onValueChange = { valueText = it },
                    label = "ISEE in € (lascia vuoto per rimuovere)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                KoradestTextField(
                    value = yearText,
                    onValueChange = { yearText = it.filter(Char::isDigit).take(4) },
                    label = "Anno attestazione",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }
        },
        confirmButton = {
            ExpressiveTextButton(
                onClick = {
                    val cents = parseEuroToCents(valueText)
                    val yr = yearText.toIntOrNull()
                    onSave(cents, if (cents != null) yr else null)
                    onDismiss()
                },
            ) { Text(stringResource(R.string.advisor_ui_salva)) }
        },
        dismissButton = { ExpressiveTextButton(onClick = onDismiss) { Text(stringResource(R.string.advisor_ui_annulla)) } },
    )
}

@Composable
internal fun AddExtraCuDialog(
    defaultYear: Int,
    onSave: (year: Int, issuer: String, source: ExtraCuSource, incomeCents: Long, irpefCents: Long, integrativeCents: Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var yearText by remember { mutableStateOf(defaultYear.toString()) }
    var issuerText by remember { mutableStateOf("INPS - NASpI") }
    var source by remember { mutableStateOf(ExtraCuSource.INPS_NASPI) }
    var incomeText by remember { mutableStateOf("") }
    var irpefText by remember { mutableStateOf("") }
    var integrativeText by remember { mutableStateOf("") }
    var importNote by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val bytes = runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
        if (bytes == null || bytes.isEmpty()) {
            importNote = "Impossibile leggere il PDF selezionato."
            return@rememberLauncherForActivityResult
        }
        val parsed = FiscalPdfParser.parseExtraCu(bytes)
        parsed.taxYear?.let { yearText = it.toString() }
        issuerText = parsed.issuerName
        source = parsed.sourceType
        parsed.employmentIncomeCents?.let { incomeText = formatCentsInput(it) }
        parsed.irpefWithheldCents?.let { irpefText = formatCentsInput(it) }
        parsed.integrativeTreatmentCents?.let { integrativeText = formatCentsInput(it) }
        importNote = if (parsed.employmentIncomeCents != null) {
            "Dati estratti dal PDF (100% offline). Controlla i valori e tocca Aggiungi."
        } else {
            "PDF letto ma alcuni importi non sono stati riconosciuti automaticamente: completali qui sotto."
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.advisor_ui_aggiungi_altra_cu)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                Text(
                    text = stringResource(R.string.advisor_ui_importa_il_pdf_della_cu),
                    style = MaterialTheme.typography.bodyMedium,
                )
                ExpressiveFilledTonalButton(
                    onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.advisor_ui_importa_automaticamente_da_pdf_cu)) }
                if (importNote != null) {
                    Text(
                        text = importNote!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                ChoiceChips(
                    options = ExtraCuSource.entries,
                    selected = source,
                    label = { src ->
                        when (src) {
                            ExtraCuSource.INPS_NASPI -> "INPS / NASpI"
                            ExtraCuSource.OTHER_EMPLOYMENT -> "Altro lavoro"
                            ExtraCuSource.SELF_EMPLOYMENT -> "Autonomo"
                            ExtraCuSource.PENSION -> "Pensione"
                            ExtraCuSource.OTHER -> "Altro"
                        }
                    },
                    onSelected = {
                        source = it
                        if (it == ExtraCuSource.INPS_NASPI && issuerText.isBlank()) issuerText = "INPS - NASpI"
                    },
                )
                KoradestTextField(
                    value = yearText,
                    onValueChange = { yearText = it.filter(Char::isDigit).take(4) },
                    label = "Anno d'imposta (es. 2025)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                KoradestTextField(
                    value = issuerText,
                    onValueChange = { issuerText = it },
                    label = "Ente / Datore di lavoro",
                )
                KoradestTextField(
                    value = incomeText,
                    onValueChange = { incomeText = it },
                    label = "Reddito lordo CU (casella 1/2) in €",
                    errorMessage = error,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                KoradestTextField(
                    value = irpefText,
                    onValueChange = { irpefText = it },
                    label = "Ritenute IRPEF (casella 21) in €",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                KoradestTextField(
                    value = integrativeText,
                    onValueChange = { integrativeText = it },
                    label = "Trattamento integrativo (opzionale) in €",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
            }
        },
        confirmButton = {
            ExpressiveTextButton(
                onClick = {
                    val yr = yearText.toIntOrNull() ?: defaultYear
                    val income = parseEuroToCents(incomeText)
                    if (income == null || income <= 0L) {
                        error = "Inserisci un reddito valido"
                        return@ExpressiveTextButton
                    }
                    val irpef = parseEuroToCents(irpefText) ?: 0L
                    val integrative = parseEuroToCents(integrativeText) ?: 0L
                    onSave(yr, issuerText, source, income, irpef, integrative)
                    onDismiss()
                },
            ) { Text(stringResource(R.string.advisor_ui_aggiungi)) }
        },
        dismissButton = { ExpressiveTextButton(onClick = onDismiss) { Text(stringResource(R.string.advisor_ui_annulla)) } },
    )
}

@Composable
internal fun AddFiled730Dialog(
    defaultYear: Int,
    onSave: (Filed730Record) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var yearText by remember { mutableStateOf(defaultYear.toString()) }
    var incomeText by remember { mutableStateOf("") }
    var deductionsText by remember { mutableStateOf("") }
    var outcomeText by remember { mutableStateOf("") }
    var isCredit by remember { mutableStateOf(true) }
    var notesText by remember { mutableStateOf("") }
    var importNote by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val bytes = runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
        if (bytes == null || bytes.isEmpty()) {
            importNote = "Impossibile leggere il PDF selezionato."
            return@rememberLauncherForActivityResult
        }
        val parsed = FiscalPdfParser.parse730(bytes)
        parsed.taxYear?.let { yearText = it.toString() }
        parsed.totalIncomeCents?.let { incomeText = formatCentsInput(it) }
        parsed.totalDeductionsCents?.let { deductionsText = formatCentsInput(it) }
        parsed.outcomeCents?.let { out ->
            isCredit = out >= 0L
            outcomeText = formatCentsInput(abs(out))
        }
        importNote = if (parsed.totalIncomeCents != null || parsed.outcomeCents != null) {
            "Dati estratti dal PDF 730 (100% offline). Verifica e tocca Salva."
        } else {
            "PDF letto ma alcuni righi non sono stati riconosciuti automaticamente: completali qui sotto."
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.advisor_ui_registra_730_presentato)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                Text(
                    text = stringResource(R.string.advisor_ui_importa_il_pdf_del_tuo),
                    style = MaterialTheme.typography.bodyMedium,
                )
                ExpressiveFilledTonalButton(
                    onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.advisor_ui_importa_automaticamente_da_pdf_730)) }
                if (importNote != null) {
                    Text(
                        text = importNote!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                KoradestTextField(
                    value = yearText,
                    onValueChange = { yearText = it.filter(Char::isDigit).take(4) },
                    label = "Anno d'imposta del 730",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                KoradestTextField(
                    value = incomeText,
                    onValueChange = { incomeText = it },
                    label = "Reddito complessivo (rigo 11) in €",
                    errorMessage = error,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                KoradestTextField(
                    value = deductionsText,
                    onValueChange = { deductionsText = it },
                    label = "Totale detrazioni/deduzioni in €",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                ChoiceChips(
                    options = listOf(true, false),
                    selected = isCredit,
                    label = { if (it) "A credito (rimborso)" else "A debito (da pagare)" },
                    onSelected = { isCredit = it },
                )
                KoradestTextField(
                    value = outcomeText,
                    onValueChange = { outcomeText = it },
                    label = "Importo saldo finale in €",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                KoradestTextField(
                    value = notesText,
                    onValueChange = { notesText = it },
                    label = "Note (es. CAF, precompilato, rateizzato)",
                )
            }
        },
        confirmButton = {
            ExpressiveTextButton(
                onClick = {
                    val yr = yearText.toIntOrNull() ?: defaultYear
                    val income = parseEuroToCents(incomeText)
                    if (income == null || income <= 0L) {
                        error = "Inserisci il reddito complessivo"
                        return@ExpressiveTextButton
                    }
                    val ded = parseEuroToCents(deductionsText) ?: 0L
                    val rawOutcome = parseEuroToCents(outcomeText) ?: 0L
                    val signedOutcome = if (isCredit) rawOutcome else -rawOutcome
                    onSave(
                        Filed730Record(
                            taxYear = yr,
                            totalIncomeCents = income,
                            totalDeductionsCents = ded,
                            outcomeCents = signedOutcome,
                            notes = notesText.trim(),
                        ),
                    )
                    onDismiss()
                },
            ) { Text(stringResource(R.string.advisor_ui_salva)) }
        },
        dismissButton = { ExpressiveTextButton(onClick = onDismiss) { Text(stringResource(R.string.advisor_ui_annulla)) } },
    )
}

private enum class MedicalReceiptKind(val label: String, val cashAllowed: Boolean, val defaultDesc: String) {
    PHARMACY("Farmaco / Dispositivo CE", true, "Farmacia (scontrino parlante)"),
    SSN_TICKET("Ticket / Ospedale SSN", true, "Ticket SSN"),
    PRIVATE_VISIT("Visita privata / Dentista", false, "Visita specialistica privata"),
}

@Composable
internal fun QuickMedicalExpenseDialog(
    selectedYear: Int,
    onSave: (description: String, amountCents: Long, date: LocalDate, paidInCash: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var kind by remember { mutableStateOf(MedicalReceiptKind.PHARMACY) }
    var description by remember { mutableStateOf(MedicalReceiptKind.PHARMACY.defaultDesc) }
    var amountText by remember { mutableStateOf("") }
    var paidInCash by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.advisor_ui_aggiungi_spesa_medica_farmaco)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                Text(stringResource(R.string.advisor_ui_tipologia_spesa), style = MaterialTheme.typography.labelLarge)
                ChoiceChips(
                    options = MedicalReceiptKind.entries,
                    selected = kind,
                    label = { it.label },
                    onSelected = {
                        kind = it
                        description = it.defaultDesc
                    },
                )
                KoradestTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = "Descrizione",
                )
                KoradestTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = "Importo in € (es. 24,50)",
                    errorMessage = error,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                Text(stringResource(R.string.advisor_ui_metodo_di_pagamento), style = MaterialTheme.typography.labelLarge)
                ChoiceChips(
                    options = listOf(false, true),
                    selected = paidInCash,
                    label = { if (it) "Contanti" else "Carta / Bancomat / Bonifico" },
                    onSelected = { paidInCash = it },
                )
                val (advice, isWarning) = when {
                    paidInCash && !kind.cashAllowed ->
                        "Attenzione: le visite private pagate in contanti NON sono detraibili sul 730 (L. 160/2019). Paga con carta o bonifico." to true
                    paidInCash && kind.cashAllowed ->
                        "Ammesso! Farmaci, dispositivi CE e ticket SSN sono detraibili anche in contanti con scontrino parlante (Codice Fiscale)." to false
                    else ->
                        "Ottimo! Pagamento tracciabile ammesso al 19% sul 730 oltre la franchigia di 129,11 €." to false
                }
                Text(
                    text = advice,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isWarning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                )
            }
        },
        confirmButton = {
            ExpressiveTextButton(
                onClick = {
                    val cents = parseEuroToCents(amountText)
                    if (cents == null || cents <= 0L) {
                        error = "Inserisci un importo valido"
                        return@ExpressiveTextButton
                    }
                    val today = LocalDate.now()
                    val date = if (selectedYear == today.year) today else LocalDate.of(selectedYear, 6, 15)
                    onSave(description.trim().ifBlank { kind.defaultDesc }, cents, date, paidInCash)
                    onDismiss()
                },
            ) { Text(stringResource(R.string.advisor_ui_salva_nel_730)) }
        },
        dismissButton = { ExpressiveTextButton(onClick = onDismiss) { Text(stringResource(R.string.advisor_ui_annulla)) } },
    )
}

internal fun parseEuroToCents(raw: String): Long? {
    val cleaned = raw.trim().replace("€", "").replace(" ", "")
    if (cleaned.isEmpty()) return null
    val normalized = if (',' in cleaned && '.' in cleaned) {
        cleaned.replace(".", "").replace(',', '.')
    } else {
        cleaned.replace(',', '.')
    }
    return normalized.toDoubleOrNull()?.let { (it * 100.0).roundToLong() }
}

private fun formatCentsInput(cents: Long): String {
    val whole = cents / 100L
    val dec = (cents % 100L).toString().padStart(2, '0')
    return "$whole,$dec"
}
