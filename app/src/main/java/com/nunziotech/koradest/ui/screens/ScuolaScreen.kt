package com.nunziotech.koradest.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.data.model.ScuolaInfo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScuolaScreen(
    scuolaAttuale: ScuolaInfo,
    onSalva: (ScuolaInfo) -> Unit,
    onIndietro: () -> Unit
) {
    var nomeIstituto by remember { mutableStateOf(scuolaAttuale.nomeIstituto) }
    var codiceMeccanografico by remember { mutableStateOf(scuolaAttuale.codiceMeccanografico) }
    var citta by remember { mutableStateOf(scuolaAttuale.citta) }
    var provincia by remember { mutableStateOf(scuolaAttuale.provincia) }
    var tipologiaProfilo by remember { mutableStateOf(scuolaAttuale.tipologiaProfilo) }
    var profiloSpecifico by remember { mutableStateOf(scuolaAttuale.profiloSpecifico) }
    var tipologiaContratto by remember { mutableStateOf(scuolaAttuale.tipologiaContratto) }
    var dataPresaServizio by remember { mutableStateOf(scuolaAttuale.dataPresaServizio) }
    var dataFineContratto by remember { mutableStateOf(scuolaAttuale.dataFineContratto) }
    var oreSettimanali by remember { mutableStateOf(scuolaAttuale.oreSettimanali.toString()) }
    var sedePlesso by remember { mutableStateOf(scuolaAttuale.sedePlesso) }
    var protocolloPresaServizio by remember { mutableStateOf(scuolaAttuale.protocolloPresaServizio) }
    var snackbarVisible by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Scuola & Servizi",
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
                    IconButton(
                        onClick = {
                            try {
                                val ore = oreSettimanali.toIntOrNull() ?: 36
                                val nuova = ScuolaInfo(
                                    nomeIstituto = nomeIstituto,
                                    codiceMeccanografico = codiceMeccanografico.uppercase().trim(),
                                    citta = citta,
                                    provincia = provincia.uppercase().trim(),
                                    tipologiaProfilo = tipologiaProfilo,
                                    profiloSpecifico = profiloSpecifico,
                                    tipologiaContratto = tipologiaContratto,
                                    dataPresaServizio = dataPresaServizio,
                                    dataFineContratto = dataFineContratto,
                                    oreSettimanali = ore,
                                    sedePlesso = sedePlesso,
                                    protocolloPresaServizio = protocolloPresaServizio
                                )
                                onSalva(nuova)
                                snackbarVisible = true
                            } catch (_: Exception) {}
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Save,
                            contentDescription = "Salva",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        },
        snackbarHost = {
            if (snackbarVisible) {
                Snackbar(
                    modifier = Modifier.padding(16.dp),
                    action = {
                        TextButton(onClick = { snackbarVisible = false }) {
                            Text("OK")
                        }
                    }
                ) {
                    Text("Dati della scuola e presa di servizio salvati!")
                }
            }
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
                contentPadding = PaddingValues(vertical = 14.dp)
            ) {
            item {
                Text(
                    text = "Istituzione Scolastica & Sede",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            item {
                OutlinedTextField(
                    value = nomeIstituto,
                    onValueChange = { nomeIstituto = it },
                    label = { Text("Nome Istituto / Scuola") },
                    placeholder = { Text("es. I.C. Alessandro Manzoni") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = codiceMeccanografico,
                        onValueChange = { codiceMeccanografico = it },
                        label = { Text("Cod. Meccanografico") },
                        placeholder = { Text("es. NAIC81200R") },
                        modifier = Modifier.weight(1.3f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = provincia,
                        onValueChange = { provincia = it },
                        label = { Text("Provincia") },
                        placeholder = { Text("es. NA") },
                        modifier = Modifier.weight(0.7f),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = citta,
                    onValueChange = { citta = it },
                    label = { Text("Città") },
                    placeholder = { Text("es. Napoli") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            item {
                OutlinedTextField(
                    value = sedePlesso,
                    onValueChange = { sedePlesso = it },
                    label = { Text("Sede / Plesso di Assegnazione") },
                    placeholder = { Text("es. Sede Centrale / Succursale Via Roma") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Inquadramento & Tipologia Contratto",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = tipologiaProfilo == "Personale ATA",
                        onClick = { tipologiaProfilo = "Personale ATA" },
                        label = { Text("Personale ATA") }
                    )
                    FilterChip(
                        selected = tipologiaProfilo == "Docente",
                        onClick = { tipologiaProfilo = "Docente" },
                        label = { Text("Corpo Docente") }
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = profiloSpecifico,
                    onValueChange = { profiloSpecifico = it },
                    label = { Text("Profilo Professionale / Classe di Concorso") },
                    placeholder = { Text("es. Collaboratore Scolastico, AA, A-22") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            item {
                OutlinedTextField(
                    value = tipologiaContratto,
                    onValueChange = { tipologiaContratto = it },
                    label = { Text("Tipologia Contratto") },
                    placeholder = { Text("es. T.D. 30 Giugno / 31 Agosto / Ruolo") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = dataPresaServizio,
                        onValueChange = { dataPresaServizio = it },
                        label = { Text("Presa Servizio (YYYY-MM-DD)") },
                        placeholder = { Text("2026-09-01") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = dataFineContratto,
                        onValueChange = { dataFineContratto = it },
                        label = { Text("Scadenza (YYYY-MM-DD)") },
                        placeholder = { Text("2027-06-30") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = oreSettimanali,
                        onValueChange = { oreSettimanali = it },
                        label = { Text("Ore Settimanali") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = protocolloPresaServizio,
                        onValueChange = { protocolloPresaServizio = it },
                        label = { Text("Prot. Presa di Servizio") },
                        placeholder = { Text("es. 1042/2026") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        try {
                            val ore = oreSettimanali.toIntOrNull() ?: 36
                            val nuova = ScuolaInfo(
                                nomeIstituto = nomeIstituto,
                                codiceMeccanografico = codiceMeccanografico.uppercase().trim(),
                                citta = citta,
                                provincia = provincia.uppercase().trim(),
                                tipologiaProfilo = tipologiaProfilo,
                                profiloSpecifico = profiloSpecifico,
                                tipologiaContratto = tipologiaContratto,
                                dataPresaServizio = dataPresaServizio,
                                dataFineContratto = dataFineContratto,
                                oreSettimanali = ore,
                                sedePlesso = sedePlesso,
                                protocolloPresaServizio = protocolloPresaServizio
                            )
                            onSalva(nuova)
                            snackbarVisible = true
                        } catch (_: Exception) {}
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(imageVector = Icons.Default.Save, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Salva Informazioni di Servizio", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
}
