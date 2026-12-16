package com.nunziotech.koradest.feature.home.advisor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import com.nunziotech.koradest.core.designsystem.component.KoradestTextField
import com.nunziotech.koradest.core.designsystem.rich.ChoiceChips
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.model.ExtraCuSource
import com.nunziotech.koradest.core.model.Filed730Record
import com.nunziotech.koradest.core.model.IseeProfile
import java.time.LocalDate
import kotlin.math.roundToLong

@Composable
internal fun IseeDialog(
    current: IseeProfile,
    onSave: (valueCents: Long?, year: Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    var valueText by remember {
        mutableStateOf(current.valueCents?.let { (it / 100.0).toString().replace('.', ',') } ?: "")
    }
    var yearText by remember {
        mutableStateOf((current.year ?: LocalDate.now().year).toString())
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Valore ISEE") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                Text(
                    text = "Inserisci il valore dell'attestazione ISEE (es. 16500) per calcolare Assegno Unico, Bonus Nido e agevolazioni.",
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
            TextButton(
                onClick = {
                    val cents = parseEuroToCents(valueText)
                    val yr = yearText.toIntOrNull()
                    onSave(cents, if (cents != null) yr else null)
                    onDismiss()
                },
            ) { Text("Salva") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annulla") } },
    )
}

@Composable
internal fun AddExtraCuDialog(
    defaultYear: Int,
    onSave: (year: Int, issuer: String, source: ExtraCuSource, incomeCents: Long, irpefCents: Long, integrativeCents: Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var yearText by remember { mutableStateOf(defaultYear.toString()) }
    var issuerText by remember { mutableStateOf("INPS - NASpI") }
    var source by remember { mutableStateOf(ExtraCuSource.INPS_NASPI) }
    var incomeText by remember { mutableStateOf("") }
    var irpefText by remember { mutableStateOf("") }
    var integrativeText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Aggiungi altra CU") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                Text(
                    text = "Aggiungi una Certificazione Unica diversa da NoiPA (es. NASpI INPS o altro lavoro) per calcolare il rischio conguaglio.",
                    style = MaterialTheme.typography.bodyMedium,
                )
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
            TextButton(
                onClick = {
                    val yr = yearText.toIntOrNull() ?: defaultYear
                    val income = parseEuroToCents(incomeText)
                    if (income == null || income <= 0L) {
                        error = "Inserisci un reddito valido"
                        return@TextButton
                    }
                    val irpef = parseEuroToCents(irpefText) ?: 0L
                    val integrative = parseEuroToCents(integrativeText) ?: 0L
                    onSave(yr, issuerText, source, income, irpef, integrative)
                    onDismiss()
                },
            ) { Text("Aggiungi") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annulla") } },
    )
}

@Composable
internal fun AddFiled730Dialog(
    defaultYear: Int,
    onSave: (Filed730Record) -> Unit,
    onDismiss: () -> Unit,
) {
    var yearText by remember { mutableStateOf(defaultYear.toString()) }
    var incomeText by remember { mutableStateOf("") }
    var deductionsText by remember { mutableStateOf("") }
    var outcomeText by remember { mutableStateOf("") }
    var isCredit by remember { mutableStateOf(true) }
    var notesText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Registra 730 presentato") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                Text(
                    text = "Salva i risultati dei tuoi 730 passati per confrontare tutta la tua storia fiscale anno per anno.",
                    style = MaterialTheme.typography.bodyMedium,
                )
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
            TextButton(
                onClick = {
                    val yr = yearText.toIntOrNull() ?: defaultYear
                    val income = parseEuroToCents(incomeText)
                    if (income == null || income <= 0L) {
                        error = "Inserisci il reddito complessivo"
                        return@TextButton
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
            ) { Text("Salva") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annulla") } },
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
