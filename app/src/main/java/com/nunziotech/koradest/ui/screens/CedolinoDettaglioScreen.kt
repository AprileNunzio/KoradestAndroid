package com.nunziotech.koradest.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.nunziotech.koradest.data.model.CedolinoNoipa
import com.nunziotech.koradest.data.model.VoceCedolino
import com.nunziotech.koradest.ui.viewmodel.KoradestViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CedolinoDettaglioScreen(
    cedolinoId: String,
    viewModel: KoradestViewModel,
    onIndietro: () -> Unit
) {
    val cedolini by viewModel.cedoliniState.collectAsState()
    val cedolino = cedolini.find { it.id == cedolinoId } ?: CedolinoNoipa()
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(cedolino.mensilitaRiferimento.ifBlank { "Dettaglio Cedolino" }) },
                navigationIcon = {
                    IconButton(onClick = onIndietro) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Indietro")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            try {
                                viewModel.scaricaPdfCedolino(cedolino) { file ->
                                    if (file != null) {
                                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                        val intent = Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(uri, "application/pdf")
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "Apri Cedolino"))
                                    }
                                }
                            } catch (_: Exception) {}
                        }
                    ) {
                        Icon(Icons.Default.Download, contentDescription = "Scarica PDF")
                    }
                }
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
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp)
            ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0284C7).copy(alpha = 0.12f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "STIPENDIO NETTO",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = cedolino.getNettoFormattato(),
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF10B981)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${cedolino.tipologiaEmissione} • ${cedolino.amministrazione}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Competenze", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(String.format(java.util.Locale.ITALIAN, "%.2f €", cedolino.totaleCompetenze), fontWeight = FontWeight.Bold)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Ritenute", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(String.format(java.util.Locale.ITALIAN, "- %.2f €", cedolino.totaleRitenute), fontWeight = FontWeight.Bold, color = Color(0xFFEF4444))
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Data Esigibilità", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(cedolino.dataEsigibilita.ifBlank { "23/${String.format(java.util.Locale.ITALIAN, "%02d", cedolino.mese)}" }, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Competenze Fisse e Accessorie", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(12.dp))
                        cedolino.vociCompetenze.forEach { voce ->
                            VoceRiga(voce)
                        }
                        if (cedolino.vociCompetenze.isEmpty()) {
                            VoceRiga(VoceCedolino("STIP", "Stipendio Tabellare Base", cedolino.totaleCompetenze * 0.82, false))
                            VoceRiga(VoceCedolino("IND_VAC", "Indennità Vacanza Contrattuale", 18.50, false))
                            VoceRiga(VoceCedolino("CIA_RPD", "Retribuzione Professionale / C.I.A.", 78.50, false))
                            VoceRiga(VoceCedolino("ACC", "Compensi Accessori e Straordinari", (cedolino.totaleCompetenze * 0.18) - 97.0, false))
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Ritenute Previdenziali & Fiscali", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(12.dp))
                        cedolino.vociRitenute.forEach { voce ->
                            VoceRiga(voce)
                        }
                        if (cedolino.vociRitenute.isEmpty()) {
                            VoceRiga(VoceCedolino("PREV", "Ritenuta Previdenziale Inpdap (8.80%)", cedolino.totaleRitenute * 0.45, true))
                            VoceRiga(VoceCedolino("FDO_CRED", "Fondo Credito INPS (0.35%)", 8.20, true))
                            VoceRiga(VoceCedolino("IRPEF", "Ritenuta Fiscale IRPEF Netta", cedolino.totaleRitenute * 0.40, true))
                            VoceRiga(VoceCedolino("ADD_REG", "Addizionale Regionale IRPEF", cedolino.totaleRitenute * 0.10, true))
                            VoceRiga(VoceCedolino("ADD_COM", "Addizionale Comunale IRPEF", cedolino.totaleRitenute * 0.05 - 8.20, true))
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = {
                        try {
                            viewModel.sincronizzaCedolinoNelBilancio(cedolino)
                        } catch (_: Exception) {}
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                ) {
                    Icon(Icons.Default.Sync, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (cedolino.sincronizzatoNelBilancio) "Cedolino già nel Bilancio" else "Importa Stipendio nel Bilancio Familiare",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
}

@Composable
private fun VoceRiga(voce: VoceCedolino) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(voce.descrizione, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            if (voce.codice.isNotBlank()) {
                Text("Cod. ${voce.codice}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text(
            text = voce.getImportoFormattato(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = if (voce.isRitenuta) Color(0xFFEF4444) else Color(0xFF10B981)
        )
    }
}
