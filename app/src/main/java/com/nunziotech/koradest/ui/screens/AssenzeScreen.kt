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
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.data.model.Assenza
import com.nunziotech.koradest.data.model.CategoriaAssenza
import com.nunziotech.koradest.data.model.StatisticheComporto

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssenzeScreen(
    assenze: List<Assenza>,
    comporto: StatisticheComporto,
    onAggiungiAssenza: (Assenza) -> Unit,
    onRimuoviAssenza: (String) -> Unit,
    onIndietro: () -> Unit
) {
    var mostraDialogAggiunta by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Assenze, Malattia & Congedi",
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
                    IconButton(onClick = { mostraDialogAggiunta = true }) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Nuova Assenza",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { mostraDialogAggiunta = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Registra Assenza") },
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
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                    ),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Periodo di Comporto CCNL (Triennio)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${comporto.giorniTotaliFruiti} / 540 gg",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (comporto.giorniTotaliFruiti > 270) Color(0xFFEF4444) else MaterialTheme.colorScheme.primary
                            )
                        }

                        LinearProgressIndicator(
                            progress = { (comporto.giorniTotaliFruiti.toFloat() / 540f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp),
                            color = if (comporto.giorniTotaliFruiti > 270) Color(0xFFEF4444) else Color(0xFFEA580C),
                            trackColor = MaterialTheme.colorScheme.surface
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Fascia 100%: ${comporto.giorniAlCentoPerCento}/270 gg",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Fascia 90%: ${comporto.giorniAlNovantaPerCento}/90 gg",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Fascia 50%: ${comporto.giorniAlCinquantaPerCento}/180 gg",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Orari visita fiscale Scuola: 09:00-13:00 e 15:00-18:00 tutti i giorni",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Storico Assenze Registrate (${assenze.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (assenze.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.EventBusy,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Nessuna assenza inserita finora",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(assenze, key = { it.id }) { assenza ->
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
                                    text = assenza.categoria.etichetta,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Dal ${assenza.dataInizio} al ${assenza.dataFine} (${assenza.giorni} gg)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (assenza.protocolloCertificato.isNotBlank()) {
                                    Text(
                                        text = "Prot. INPS: ${assenza.protocolloCertificato}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            IconButton(
                                onClick = {
                                    try {
                                        onRimuoviAssenza(assenza.id)
                                    } catch (_: Exception) {}
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Rimuovi",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }

        if (mostraDialogAggiunta) {
            DialogNuovaAssenza(
                onConferma = {
                    try {
                        onAggiungiAssenza(it)
                        mostraDialogAggiunta = false
                    } catch (_: Exception) {}
                },
                onAnnulla = { mostraDialogAggiunta = false }
            )
        }
    }
}

@Composable
fun DialogNuovaAssenza(
    onConferma: (Assenza) -> Unit,
    onAnnulla: () -> Unit
) {
    var categoria by remember { mutableStateOf(CategoriaAssenza.MALATTIA) }
    var dataInizio by remember { mutableStateOf("") }
    var dataFine by remember { mutableStateOf("") }
    var giorniStr by remember { mutableStateOf("1") }
    var protocollo by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onAnnulla,
        title = { Text("Registra Nuova Assenza", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = dataInizio,
                    onValueChange = { dataInizio = it },
                    label = { Text("Data Inizio (YYYY-MM-DD)") },
                    placeholder = { Text("2026-11-25") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dataFine,
                    onValueChange = { dataFine = it },
                    label = { Text("Data Fine (YYYY-MM-DD)") },
                    placeholder = { Text("2026-11-26") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = giorniStr,
                    onValueChange = { giorniStr = it },
                    label = { Text("Numero Giorni") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = protocollo,
                    onValueChange = { protocollo = it },
                    label = { Text("Protocollo Certificato INPS / Medico") },
                    placeholder = { Text("es. 83921094") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    try {
                        val gg = giorniStr.toIntOrNull() ?: 1
                        val nuova = Assenza(
                            categoria = categoria,
                            dataInizio = dataInizio,
                            dataFine = dataFine,
                            giorni = gg,
                            protocolloCertificato = protocollo
                        )
                        onConferma(nuova)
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
