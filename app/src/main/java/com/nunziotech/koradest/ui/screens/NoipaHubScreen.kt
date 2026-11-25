package com.nunziotech.koradest.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nunziotech.koradest.ui.viewmodel.KoradestViewModel

@Composable
fun NoipaHubScreen(
    viewModel: KoradestViewModel,
    onNavigaCedolini: () -> Unit,
    onNavigaEmissioni: () -> Unit,
    onNavigaCu: () -> Unit,
    onNavigaRipartizione: () -> Unit,
    onNavigaSimulatore: () -> Unit,
    onNavigaLoginSpid: () -> Unit,
    onIndietro: () -> Unit
) {
    val cedolini by viewModel.cedoliniState.collectAsState()
    val isLoading by viewModel.isCaricamentoNoipa.collectAsState()
    val ultimoCedolino = cedolini.firstOrNull()

    Scaffold(
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onIndietro) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "NoiPA Istituzionale",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Seleziona una sotto-applicazione",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = {
                            try {
                                viewModel.caricaDatiNoipa(forzaSyncRemoto = true)
                            } catch (_: Exception) {}
                        }
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Sync, contentDescription = "Sincronizza")
                        }
                    }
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
                contentPadding = PaddingValues(top = 14.dp, bottom = 32.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color(0xFF0284C7).copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (ultimoCedolino != null) "Ultimo Cedolino NoiPA" else "Stato Sincronizzazione NoiPA",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = ultimoCedolino?.getNettoFormattato() ?: "Nessun cedolino presente",
                                    fontSize = if (ultimoCedolino != null) 22.sp else 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (ultimoCedolino != null) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (ultimoCedolino != null) "${ultimoCedolino.mensilitaRiferimento} • ${ultimoCedolino.tipologiaEmissione}" else "Autenticati con SPID o CIE per scaricare i cedolini reali",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Button(
                                onClick = onNavigaLoginSpid,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0066CC))
                            ) {
                                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("SPID / CIE", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

            item {
                Text(
                    text = "SOTTO-APPLICAZIONI NOIPA",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.2.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                )
            }

            item {
                NoipaSubAppCard(
                    titolo = "Cedolini Digitali",
                    descrizione = "Archivio stipendi, dettaglio voci, competenze, ritenute e scarico PDF",
                    badge = "${cedolini.size} disponibili",
                    badgeColor = Color(0xFF0284C7),
                    icona = Icons.AutoMirrored.Filled.ReceiptLong,
                    coloreGradiente = listOf(Color(0xFF0284C7), Color(0xFF0369A1)),
                    onClick = onNavigaCedolini
                )
            }

            item {
                NoipaSubAppCard(
                    titolo = "Consultazione Emissioni & SIDI",
                    descrizione = "Ordini di pagamento, supplenze brevi, straordinari e calendario date di accredito",
                    badge = "Live SIDI",
                    badgeColor = Color(0xFF10B981),
                    icona = Icons.Default.Payments,
                    coloreGradiente = listOf(Color(0xFF059669), Color(0xFF047857)),
                    onClick = onNavigaEmissioni
                )
            }

            item {
                NoipaSubAppCard(
                    titolo = "Certificazione Unica (CU / 730)",
                    descrizione = "Riepilogo fiscale certificato con reddito imponibile, ritenute IRPEF e TFR",
                    badge = "Fisco & 730",
                    badgeColor = Color(0xFF8B5CF6),
                    icona = Icons.Default.Description,
                    coloreGradiente = listOf(Color(0xFF7C3AED), Color(0xFF6D28D9)),
                    onClick = onNavigaCu
                )
            }

            item {
                NoipaSubAppCard(
                    titolo = "Ripartizione Retributiva",
                    descrizione = "Grafici analitici proporzionali su stipendio lordo, netto, contributi e imposte",
                    badge = "Grafici & Trend",
                    badgeColor = Color(0xFFF59E0B),
                    icona = Icons.Default.PieChart,
                    coloreGradiente = listOf(Color(0xFFD97706), Color(0xFFB45309)),
                    onClick = onNavigaRipartizione
                )
            }

            item {
                NoipaSubAppCard(
                    titolo = "Simulatore Stipendio Netto 2026",
                    descrizione = "Calcolo netto con nuovi scaglioni IRPEF 23-35-43%, cuneo fiscale e rata cessione",
                    badge = "Calcolatore 2026",
                    badgeColor = Color(0xFFEC4899),
                    icona = Icons.Default.Calculate,
                    coloreGradiente = listOf(Color(0xFFDB2777), Color(0xFFBE185D)),
                    onClick = onNavigaSimulatore
                )
            }

            item {
                NoipaSubAppCard(
                    titolo = "Connessione Istituzionale SPID & CIE",
                    descrizione = "Login autenticato ai server NoiPA per scaricare in automatico tutti i documenti",
                    badge = "Sicurezza MEF",
                    badgeColor = Color(0xFF6366F1),
                    icona = Icons.Default.Security,
                    coloreGradiente = listOf(Color(0xFF4F46E5), Color(0xFF4338CA)),
                    onClick = onNavigaLoginSpid
                )
            }
        }
    }
}
}

@Composable
private fun NoipaSubAppCard(
    titolo: String,
    descrizione: String,
    badge: String,
    badgeColor: Color,
    icona: ImageVector,
    coloreGradiente: List<Color>,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                try {
                    onClick()
                } catch (_: Exception) {}
            },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.linearGradient(coloreGradiente)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icona, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = titolo,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = descrizione,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 15.sp,
                    maxLines = 2
                )

                Spacer(modifier = Modifier.height(6.dp))

                Surface(
                    shape = CircleShape,
                    color = badgeColor.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = badge,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Icon(
                Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
