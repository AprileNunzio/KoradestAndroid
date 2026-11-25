package com.nunziotech.koradest.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nunziotech.koradest.data.model.CedolinoNoipa
import com.nunziotech.koradest.data.model.DashboardOverview
import com.nunziotech.koradest.data.model.ScuolaInfo

@Composable
fun HomeScreen(
    scuola: ScuolaInfo,
    overview: DashboardOverview,
    ultimoCedolino: CedolinoNoipa?,
    onNavigaScuola: () -> Unit,
    onNavigaAssenze: () -> Unit,
    onNavigaBilancio: () -> Unit,
    onNavigaNoipa: () -> Unit,
    onNavigaAnalisi: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 36.dp)
        ) {
            item {
                HeaderExpressive(
                    nomeScuola = scuola.nomeIstituto.ifBlank { "Istituto Scolastico Non Impostato" },
                    profilo = scuola.profiloSpecifico.ifBlank { "Personale Scolastico" }
                )
            }

        item {
            KpiPillsRow(overview = overview)
        }

        item {
            Text(
                text = "APPLICATIVI & MODULI",
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.2.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
            )
        }

        item {
            NoipaHeroCard(
                ultimoCedolino = ultimoCedolino,
                onClick = onNavigaNoipa
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppGridTile(
                    titolo = "Presa Servizio",
                    sottotitolo = "Scuola & Anzianità",
                    badge = if (scuola.isValid()) "Configurata" else "Da Impostare",
                    badgeColor = if (scuola.isValid()) Color(0xFF10B981) else Color(0xFFF59E0B),
                    icona = Icons.Default.School,
                    iconBg = Color(0xFF3B82F6),
                    modifier = Modifier.weight(1f),
                    onClick = onNavigaScuola
                )
                AppGridTile(
                    titolo = "Assenze CCNL",
                    sottotitolo = "Malattia & Visite",
                    badge = "${overview.totaleAssenzeRegistrate} registrate",
                    badgeColor = Color(0xFFEA580C),
                    icona = Icons.Default.EventBusy,
                    iconBg = Color(0xFFEA580C),
                    modifier = Modifier.weight(1f),
                    onClick = onNavigaAssenze
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppGridTile(
                    titolo = "Bilancio Familiare",
                    sottotitolo = "Entrate & Cessione",
                    badge = "${overview.totaleMovimentiRegistrati} movimenti",
                    badgeColor = Color(0xFF10B981),
                    icona = Icons.Default.AccountBalanceWallet,
                    iconBg = Color(0xFF10B981),
                    modifier = Modifier.weight(1f),
                    onClick = onNavigaBilancio
                )
                AppGridTile(
                    titolo = "Analisi Globale",
                    sottotitolo = "Report & Trend",
                    badge = "Dashboard",
                    badgeColor = Color(0xFF8B5CF6),
                    icona = Icons.Default.QueryStats,
                    iconBg = Color(0xFF8B5CF6),
                    modifier = Modifier.weight(1f),
                    onClick = onNavigaAnalisi
                )
            }
        }
    }
}
}

@Composable
private fun HeaderExpressive(nomeScuola: String, profilo: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF6366F1), Color(0xFF0284C7))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Person,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Bentornato,",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = profilo,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = nomeScuola,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun KpiPillsRow(overview: DashboardOverview) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        KpiChip(
            etichetta = "Servizio",
            valore = "${overview.statisticheServizio.giorniServizioEffettuati} gg",
            colore = Color(0xFF3B82F6),
            modifier = Modifier.weight(1f)
        )
        KpiChip(
            etichetta = "Comporto",
            valore = "${overview.statisticheComporto.giorniRimanentiComporto} gg",
            colore = Color(0xFFEA580C),
            modifier = Modifier.weight(1f)
        )
        KpiChip(
            etichetta = "Cassa",
            valore = String.format(java.util.Locale.ITALIAN, "%.0f €", overview.statisticheFinanziarie.saldoCassaEuro),
            colore = Color(0xFF10B981),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun KpiChip(etichetta: String, valore: String, colore: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = colore.copy(alpha = 0.1f),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(etichetta, fontSize = 11.sp, color = colore, fontWeight = FontWeight.SemiBold)
            Text(valore, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun NoipaHeroCard(ultimoCedolino: CedolinoNoipa?, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable {
                try {
                    onClick()
                } catch (_: Exception) {}
            },
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF0369A1), Color(0xFF0284C7), Color(0xFF0EA5E9))
                    )
                )
                .padding(20.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ReceiptLong,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "NoiPA Istituzionale",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = "Cedolini, Emissioni, CU & SIDI",
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.22f)
                    ) {
                        Text(
                            text = "6 Sotto-App",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Black.copy(alpha = 0.2f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (ultimoCedolino != null) "Ultimo Netto (${ultimoCedolino.mensilitaRiferimento})" else "NoiPA Cedolini",
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                            Text(
                                text = ultimoCedolino?.getNettoFormattato() ?: "Da Sincronizzare",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (ultimoCedolino != null) Color(0xFF6EE7B7) else Color.White
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Apri Hub",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Icon(
                                Icons.Default.ArrowForward,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppGridTile(
    titolo: String,
    sottotitolo: String,
    badge: String,
    badgeColor: Color,
    icona: ImageVector,
    iconBg: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .height(148.dp)
            .clickable {
                try {
                    onClick()
                } catch (_: Exception) {}
            },
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconBg.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        icona,
                        contentDescription = null,
                        tint = iconBg,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = badgeColor.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = badge,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }

            Column {
                Text(
                    text = titolo,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = sottotitolo,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}
