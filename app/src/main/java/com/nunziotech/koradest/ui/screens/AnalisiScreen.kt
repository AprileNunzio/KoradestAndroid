package com.nunziotech.koradest.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.data.model.DashboardOverview

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalisiScreen(
    overview: DashboardOverview,
    onIndietro: () -> Unit
) {
    val serv = overview.statisticheServizio
    val comp = overview.statisticheComporto
    val fin = overview.statisticheFinanziarie

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Analisi & Statistiche Globali",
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
                contentPadding = PaddingValues(vertical = 14.dp)
            ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Avanzamento Servizio Scolastico",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(
                                imageVector = if (serv.annoRiconosciutoPieno) Icons.Default.CheckCircle else Icons.Default.Warning,
                                contentDescription = null,
                                tint = if (serv.annoRiconosciutoPieno) Color(0xFF10B981) else Color(0xFFF59E0B)
                            )
                        }

                        Text(
                            text = "${serv.giorniServizioEffettuati} / ${serv.giorniRichiestiAnnoValido} giorni utili",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        LinearProgressIndicator(
                            progress = { (serv.percentualeAvanzamentoAnno / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp),
                            color = Color(0xFF3B82F6),
                            trackColor = MaterialTheme.colorScheme.surface
                        )

                        Text(
                            text = if (serv.annoRiconosciutoPieno) {
                                "Anno di servizio valido ai fini giuridici ed economici (soglia minima 180 giorni superata)."
                            } else {
                                "Mancano ancora ${180 - serv.giorniServizioEffettuati} giorni per la validita dell'anno intero."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Salute Comporto Triennale (540 gg)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = "${comp.giorniTotaliFruiti} giorni fruiti (${comp.giorniRimanentiComporto} residui)",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (comp.giorniTotaliFruiti > 270) Color(0xFFEF4444) else Color(0xFFEA580C)
                        )

                        LinearProgressIndicator(
                            progress = { (comp.percentualeComportoUsata / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp),
                            color = if (comp.giorniTotaliFruiti > 270) Color(0xFFEF4444) else Color(0xFFEA580C),
                            trackColor = MaterialTheme.colorScheme.surface
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("• Primi 9 Mesi (100% retribuzione): ${comp.giorniAlCentoPerCento} / 270 gg", style = MaterialTheme.typography.bodySmall)
                            Text("• Successivi 3 Mesi (90% retribuzione): ${comp.giorniAlNovantaPerCento} / 90 gg", style = MaterialTheme.typography.bodySmall)
                            Text("• Restanti 6 Mesi (50% retribuzione): ${comp.giorniAlCinquantaPerCento} / 180 gg", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                        Text(
                            text = "Quadro Finanziario & Risparmio",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Entrate Totali", style = MaterialTheme.typography.labelSmall)
                                Text(
                                    text = String.format(java.util.Locale.ITALIAN, "%.2f €", fin.totaleEntrateEuro),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF10B981)
                                )
                            }
                            Column {
                                Text("Uscite Totali", style = MaterialTheme.typography.labelSmall)
                                Text(
                                    text = String.format(java.util.Locale.ITALIAN, "%.2f €", fin.totaleUsciteEuro),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFEF4444)
                                )
                            }
                            Column {
                                Text("Tasso Risparmio", style = MaterialTheme.typography.labelSmall)
                                Text(
                                    text = "${String.format(java.util.Locale.ITALIAN, "%.1f", fin.tassoRisparmioPercentuale)}%",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (fin.tassoRisparmioPercentuale >= 0) Color(0xFF10B981) else Color(0xFFEF4444)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
}
