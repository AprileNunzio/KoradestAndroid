package com.nunziotech.koradest.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.data.model.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BilancioScreen(
    movimenti: List<MovimentoBilancio>,
    stipendio: ConfigurazioneStipendio,
    statistiche: StatisticheFinanziarie,
    onAggiungiMovimento: (MovimentoBilancio) -> Unit,
    onRimuoviMovimento: (String) -> Unit,
    onAggiornaStipendio: (ConfigurazioneStipendio) -> Unit,
    onIndietro: () -> Unit
) {
    var mostraDialogMovimento by remember { mutableStateOf(false) }
    var mostraDialogStipendio by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Bilancio & Stipendio NoiPA",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onIndietro) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Indietro"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { mostraDialogStipendio = true }) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Configura Stipendio",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = { mostraDialogMovimento = true }) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Nuovo Movimento",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { mostraDialogMovimento = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Registra Spesa/Entrata") },
                containerColor = MaterialTheme.colorScheme.primary
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(top = 10.dp, bottom = 80.dp)
            ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    ),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Netto Stipendio NoiPA Disponibile",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stipendio.getNettoFormattato(),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (stipendio.rataCessioneQuinto > 0L) {
                            val rataEuro = stipendio.rataCessioneQuinto / 100.0
                            Text(
                                text = "Trattenuta Cessione del Quinto: -${String.format(java.util.Locale.ITALIAN, "%.2f €", rataEuro)} (TAN: ${stipendio.tanPercentuale}% · TAEG: ${stipendio.taegPercentuale}%)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Totale Entrate", style = MaterialTheme.typography.labelSmall)
                                Text(
                                    text = String.format(java.util.Locale.ITALIAN, "%.2f €", statistiche.totaleEntrateEuro),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF10B981)
                                )
                            }
                            Column {
                                Text("Totale Uscite", style = MaterialTheme.typography.labelSmall)
                                Text(
                                    text = String.format(java.util.Locale.ITALIAN, "%.2f €", statistiche.totaleUsciteEuro),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFEF4444)
                                )
                            }
                            Column {
                                Text("Saldo Cassa", style = MaterialTheme.typography.labelSmall)
                                Text(
                                    text = String.format(java.util.Locale.ITALIAN, "%.2f €", statistiche.saldoCassaEuro),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (statistiche.saldoCassaEuro >= 0) MaterialTheme.colorScheme.primary else Color(0xFFEF4444)
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Movimenti e Spese (${movimenti.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (movimenti.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Savings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Nessun movimento registrato",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(movimenti, key = { it.id }) { mov ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mov.descrizione,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${mov.categoria.etichetta} · ${mov.data}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = mov.getImportoFormattato(),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (mov.tipo == TipoMovimento.ENTRATA) Color(0xFF10B981) else Color(0xFFEF4444)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                IconButton(
                                    onClick = {
                                        try {
                                            onRimuoviMovimento(mov.id)
                                        } catch (_: Exception) {}
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Elimina",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

        if (mostraDialogStipendio) {
            DialogConfiguraStipendio(
                stipendioAttuale = stipendio,
                onConferma = {
                    try {
                        onAggiornaStipendio(it)
                        mostraDialogStipendio = false
                    } catch (_: Exception) {}
                },
                onAnnulla = { mostraDialogStipendio = false }
            )
        }

        if (mostraDialogMovimento) {
            DialogNuovoMovimento(
                onConferma = {
                    try {
                        onAggiungiMovimento(it)
                        mostraDialogMovimento = false
                    } catch (_: Exception) {}
                },
                onAnnulla = { mostraDialogMovimento = false }
            )
        }
    }
}

@Composable
fun DialogConfiguraStipendio(
    stipendioAttuale: ConfigurazioneStipendio,
    onConferma: (ConfigurazioneStipendio) -> Unit,
    onAnnulla: () -> Unit
) {
    var nettoEuroStr by remember { mutableStateOf(String.format(java.util.Locale.US, "%.2f", stipendioAttuale.stipendioNettoStimato / 100.0)) }
    var cessioneEuroStr by remember { mutableStateOf(String.format(java.util.Locale.US, "%.2f", stipendioAttuale.rataCessioneQuinto / 100.0)) }
    var tanStr by remember { mutableStateOf(stipendioAttuale.tanPercentuale.toString()) }
    var taegStr by remember { mutableStateOf(stipendioAttuale.taegPercentuale.toString()) }

    AlertDialog(
        onDismissRequest = onAnnulla,
        title = { Text("Parametri Stipendio NoiPA", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = nettoEuroStr,
                    onValueChange = { nettoEuroStr = it },
                    label = { Text("Stipendio Netto Stimato (€)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = cessioneEuroStr,
                    onValueChange = { cessioneEuroStr = it },
                    label = { Text("Rata Cessione del Quinto (€)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = tanStr,
                        onValueChange = { tanStr = it },
                        label = { Text("TAN (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = taegStr,
                        onValueChange = { taegStr = it },
                        label = { Text("TAEG (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    try {
                        val nettoVal = (nettoEuroStr.toDoubleOrNull() ?: 1520.0) * 100.0
                        val cessioneVal = (cessioneEuroStr.toDoubleOrNull() ?: 0.0) * 100.0
                        val tanVal = tanStr.toDoubleOrNull() ?: 0.0
                        val taegVal = taegStr.toDoubleOrNull() ?: 0.0
                        val aggiornato = stipendioAttuale.copy(
                            stipendioNettoStimato = nettoVal.toLong(),
                            rataCessioneQuinto = cessioneVal.toLong(),
                            tanPercentuale = tanVal,
                            taegPercentuale = taegVal
                        )
                        onConferma(aggiornato)
                    } catch (_: Exception) {}
                }
            ) {
                Text("Salva")
            }
        },
        dismissButton = {
            TextButton(onClick = onAnnulla) {
                Text("Annulla")
            }
        }
    )
}

@Composable
fun DialogNuovoMovimento(
    onConferma: (MovimentoBilancio) -> Unit,
    onAnnulla: () -> Unit
) {
    var tipo by remember { mutableStateOf(TipoMovimento.USCITA) }
    var categoria by remember { mutableStateOf(CategoriaBilancio.ALIMENTARI) }
    var descrizione by remember { mutableStateOf("") }
    var importoEuroStr by remember { mutableStateOf("") }
    var dataStr by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onAnnulla,
        title = { Text("Nuova Spesa o Entrata", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = tipo == TipoMovimento.USCITA,
                        onClick = { tipo = TipoMovimento.USCITA },
                        label = { Text("Uscita") }
                    )
                    FilterChip(
                        selected = tipo == TipoMovimento.ENTRATA,
                        onClick = { tipo = TipoMovimento.ENTRATA },
                        label = { Text("Entrata") }
                    )
                }

                OutlinedTextField(
                    value = descrizione,
                    onValueChange = { descrizione = it },
                    label = { Text("Descrizione") },
                    placeholder = { Text("es. Spesa Supermercato, Benzina, Affitto") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = importoEuroStr,
                    onValueChange = { importoEuroStr = it },
                    label = { Text("Importo (€)") },
                    placeholder = { Text("es. 45.50") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = dataStr,
                    onValueChange = { dataStr = it },
                    label = { Text("Data (YYYY-MM-DD)") },
                    placeholder = { Text("2026-11-25") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    try {
                        val imp = ((importoEuroStr.toDoubleOrNull() ?: 0.0) * 100.0).toLong()
                        val mov = MovimentoBilancio(
                            descrizione = descrizione,
                            importoCentesimi = imp,
                            tipo = tipo,
                            categoria = categoria,
                            data = if (dataStr.isNotBlank()) dataStr else "2026-11-25"
                        )
                        onConferma(mov)
                    } catch (_: Exception) {}
                }
            ) {
                Text("Salva")
            }
        },
        dismissButton = {
            TextButton(onClick = onAnnulla) {
                Text("Annulla")
            }
        }
    )
}
