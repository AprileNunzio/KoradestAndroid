package com.nunziotech.koradest.ui.screens.noipa

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nunziotech.koradest.ui.viewmodel.KoradestViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoipaSimulatoreScreen(
    viewModel: KoradestViewModel,
    onIndietro: () -> Unit
) {
    var stipendioLordo by remember { mutableStateOf("25000") }
    var rataCessione by remember { mutableStateOf("0") }
    var aliquotaPrevidenziale by remember { mutableStateOf("9.15") }

    val lordo = stipendioLordo.toDoubleOrNull() ?: 25000.0
    val rata = rataCessione.toDoubleOrNull() ?: 0.0
    val prevPerc = aliquotaPrevidenziale.toDoubleOrNull() ?: 9.15

    val previdenzaAnnua = lordo * (prevPerc / 100.0)
    val imponibileFiscale = (lordo - previdenzaAnnua).coerceAtLeast(0.0)

    val irpefLorda = if (imponibileFiscale <= 28000.0) {
        imponibileFiscale * 0.23
    } else if (imponibileFiscale <= 50000.0) {
        (28000.0 * 0.23) + ((imponibileFiscale - 28000.0) * 0.35)
    } else {
        (28000.0 * 0.23) + (22000.0 * 0.35) + ((imponibileFiscale - 50000.0) * 0.43)
    }

    val detrazioneLavoro = if (imponibileFiscale <= 15000.0) {
        1955.0
    } else if (imponibileFiscale <= 28000.0) {
        1910.0 + (1190.0 * ((28000.0 - imponibileFiscale) / 13000.0))
    } else if (imponibileFiscale <= 50000.0) {
        1910.0 * ((50000.0 - imponibileFiscale) / 22000.0)
    } else {
        0.0
    }

    val irpefNetta = (irpefLorda - detrazioneLavoro).coerceAtLeast(0.0)
    val nettoAnnuo = imponibileFiscale - irpefNetta
    val nettoMensileBase = nettoAnnuo / 13.0
    val nettoEffettivo = (nettoMensileBase - rata).coerceAtLeast(0.0)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Simulatore Stipendio Netto 2026", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Text("Aliquote IRPEF 23-35-43% e cessione quinto", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onIndietro) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro")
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
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text("Parametri di Calcolo Retributivo", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(14.dp))

                        OutlinedTextField(
                            value = stipendioLordo,
                            onValueChange = { stipendioLordo = it },
                            label = { Text("Stipendio Lordo Annuo (€)") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = rataCessione,
                            onValueChange = { rataCessione = it },
                            label = { Text("Rata Cessione del Quinto Mensile (€)") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Netto Base", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(String.format(java.util.Locale.ITALIAN, "%.2f €", nettoMensileBase), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            }
                            Column {
                                Text("Trattenuta Cessione", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(String.format(java.util.Locale.ITALIAN, "- %.2f €", rata), fontWeight = FontWeight.SemiBold, color = Color(0xFFEF4444), fontSize = 14.sp)
                            }
                            Column {
                                Text("Netto Effettivo", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(String.format(java.util.Locale.ITALIAN, "%.2f €", nettoEffettivo), fontWeight = FontWeight.Bold, color = Color(0xFF10B981), fontSize = 16.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
}
