package com.nunziotech.koradest.ui.genitori

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PregnantWoman
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.core.designsystem.rich.GlassPill
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.designsystem.rich.OnGradient
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

internal val ItalianDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ITALIAN)

@Composable
internal fun ImmersiveBabyAuraCard(
    progress: PregnancyProgress?,
    weekInfo: PregnancyWeekInfo,
    childName: String,
    journeyMode: JourneyMode,
    birthDate: LocalDate?,
    onPickDate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "baby_aura")
    val pulse by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )

    val gradientColors = if (journeyMode == JourneyMode.PREGNANCY) {
        listOf(Color(0xFF7B2CBF), Color(0xFFC77DFF), Color(0xFFE05780))
    } else {
        Gradients.Ocean
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(Brush.linearGradient(gradientColors))
            .padding(Spacing.M),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (journeyMode == JourneyMode.PREGNANCY) {
                            Icons.Filled.PregnantWoman
                        } else {
                            Icons.Filled.ChildCare
                        },
                        contentDescription = null,
                        tint = OnGradient,
                    )
                    Text(
                        text = when {
                            childName.isNotBlank() -> childName
                            journeyMode == JourneyMode.PREGNANCY -> "Il tuo percorso gravidanza"
                            else -> "Il tuo bambino"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = OnGradient,
                    )
                }
                GlassPill(
                    text = if (journeyMode == JourneyMode.PREGNANCY) {
                        "${weekInfo.trimester}° Trimestre"
                    } else {
                        "Post-nascita"
                    },
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.M),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.size(116.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val fraction = progress?.progressFraction ?: 1f
                    Canvas(modifier = Modifier.size(116.dp)) {
                        val strokeWidth = 10.dp.toPx()
                        val radius = size.minDimension / 2f
                        drawCircle(
                            color = Color.White.copy(alpha = 0.16f * pulse),
                            radius = radius * pulse * 0.92f,
                        )
                        drawArc(
                            color = Color.White.copy(alpha = 0.25f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f),
                            size = Size(size.width - strokeWidth, size.height - strokeWidth),
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                        )
                        drawArc(
                            color = Color.White,
                            startAngle = -90f,
                            sweepAngle = 360f * fraction,
                            useCenter = false,
                            topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f),
                            size = Size(size.width - strokeWidth, size.height - strokeWidth),
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = null,
                            tint = Color(0xFFFFD6E0),
                            modifier = Modifier.size((20f * pulse).dp),
                        )
                        Text(
                            text = if (journeyMode == JourneyMode.PREGNANCY) {
                                "${weekInfo.week}ª sett."
                            } else {
                                birthDate?.let {
                                    val months = java.time.temporal.ChronoUnit.MONTHS.between(it, LocalDate.now()).coerceAtLeast(0)
                                    if (months < 24) "$months mesi" else "${months / 12} anni"
                                } ?: "Nato!"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = OnGradient,
                        )
                        if (progress != null && journeyMode == JourneyMode.PREGNANCY) {
                            Text(
                                text = "+${progress.dayOfWeek} gg",
                                style = MaterialTheme.typography.labelSmall,
                                color = OnGradient.copy(alpha = 0.85f),
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                ) {
                    if (journeyMode == JourneyMode.PREGNANCY) {
                        Text(
                            text = "Grande come: ${weekInfo.sizeComparison}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = OnGradient,
                        )
                        Text(
                            text = "Lunghezza ${weekInfo.lengthLabel} · Peso ${weekInfo.weightLabel}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnGradient.copy(alpha = 0.92f),
                        )
                        val countdownText = when {
                            progress == null -> "Inserisci la data prevista del parto"
                            progress.daysRemaining > 0 -> "Mancano ${progress.daysRemaining} giorni al parto"
                            progress.daysRemaining == 0 -> "Oggi è la data prevista del parto!"
                            else -> "Oltre la data prevista di ${-progress.daysRemaining} giorni"
                        }
                        Text(
                            text = countdownText,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFFFFE5EC),
                        )
                    } else {
                        Text(
                            text = birthDate?.let { "Nato il ${it.format(ItalianDateFormatter)}" }
                                ?: "Imposta la data di nascita",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = OnGradient,
                        )
                        Text(
                            text = "Segui crescita, congedi, malattia bambino e bonus INPS aggiornati.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnGradient.copy(alpha = 0.92f),
                        )
                    }
                    Spacer(modifier = Modifier.height(Spacing.Xxs))
                    OutlinedButton(
                        onClick = onPickDate,
                        colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                            contentColor = OnGradient,
                        ),
                    ) {
                        Text(
                            if (journeyMode == JourneyMode.PREGNANCY) {
                                if (progress == null) "Inserisci data prevista parto" else "Cambia data parto"
                            } else {
                                "Cambia data nascita"
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun KickCounterCard(
    kickCount: Int,
    onAddKick: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(Spacing.M),
            horizontalArrangement = Arrangement.spacedBy(Spacing.S),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                Text(
                    text = "Contacalci di oggi",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Text(
                    text = "$kickCount movimenti registrati oggi (ideale dal 3° trimestre: almeno 10 in 2 ore di attività).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                )
            }
            IconButton(onClick = onReset) {
                Icon(Icons.Filled.Refresh, contentDescription = "Azzera contacalci")
            }
            Button(onClick = onAddKick) {
                Icon(Icons.Filled.TouchApp, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(Spacing.Xxs))
                Text("+1")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun ParentalRightDetailSheet(
    right: ParentalRightItem,
    selectedContract: SchoolContractKind,
    onDismiss: () -> Unit,
    onAskKora: (String) -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.M, vertical = Spacing.S),
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = right.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Chiudi")
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                    Text(
                        text = right.payBadge,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.tertiaryContainer) {
                    Text(
                        text = "Per: ${right.targetParent.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
            Text(
                text = right.sourceTag,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = right.summary,
                style = MaterialTheme.typography.bodyMedium,
            )

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(Spacing.S),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                ) {
                    Text(
                        text = "Regola per il tuo contratto (${selectedContract.label})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = right.contractRules[selectedContract].orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(Spacing.S),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                ) {
                    Text(
                        text = "Novità ARAN & INPS",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = right.aranInpsUpdates,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }

            Text(
                text = "Come fare in pratica",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            right.practicalSteps.forEachIndexed { index, step ->
                Text(
                    text = "${index + 1}. $step",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            Button(
                onClick = {
                    onDismiss()
                    onAskKora(right.koraPrompt)
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(Spacing.Xs))
                Text("Chiedi a Kora AI sul tuo caso")
            }
            Spacer(modifier = Modifier.height(Spacing.L))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GenitoriDatePickerDialog(
    initialDate: LocalDate,
    onConfirm: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val initialMillis = initialDate.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
    val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = state.selectedDateMillis
                    if (millis != null) {
                        val picked = Instant.ofEpochMilli(millis).atZone(ZoneId.of("UTC")).toLocalDate()
                        onConfirm(picked)
                    }
                    onDismiss()
                },
            ) {
                Text("Conferma")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annulla")
            }
        },
    ) {
        DatePicker(state = state)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun GenitoriSettingsSheet(
    state: GenitoriProfileState,
    autoDetectedHint: String?,
    onUseAutoProfileChange: (Boolean) -> Unit,
    onParentRoleChange: (ParentRole) -> Unit,
    onStaffRoleChange: (SchoolStaffRole) -> Unit,
    onContractChange: (SchoolContractKind) -> Unit,
    onApplicantNameChange: (String) -> Unit,
    onSchoolNameChange: (String) -> Unit,
    onAutoSyncChange: (Boolean) -> Unit,
    onSyncNow: () -> Unit,
    onResetDates: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.M, vertical = Spacing.S),
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Impostazioni Mamme e Papà",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Chiudi")
                }
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(Spacing.S),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Adatta automaticamente da Profilo e Ultimo Servizio",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Imposta automaticamente Mamma/Papà in base al sesso del profilo e ruolo/contratto/scuola dall'ultimo servizio.",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        androidx.compose.material3.Switch(
                            checked = state.useAutoProfile,
                            onCheckedChange = onUseAutoProfileChange,
                        )
                    }
                    if (autoDetectedHint != null) {
                        Text(
                            text = "Rilevato: $autoDetectedHint",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            Text("Ruolo Genitore", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                ParentRole.entries.forEach { role ->
                    androidx.compose.material3.FilterChip(
                        selected = state.parentRole == role,
                        onClick = { onParentRoleChange(role) },
                        label = { Text(role.label) },
                    )
                }
            }

            Text("Profilo Scolastico", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                SchoolStaffRole.entries.forEach { staff ->
                    androidx.compose.material3.FilterChip(
                        selected = state.staffRole == staff,
                        onClick = { onStaffRoleChange(staff) },
                        label = { Text(staff.shortLabel) },
                    )
                }
            }

            Text("Contratto", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                SchoolContractKind.entries.forEach { contract ->
                    androidx.compose.material3.FilterChip(
                        selected = state.contractKind == contract,
                        onClick = { onContractChange(contract) },
                        label = { Text(contract.label) },
                    )
                }
            }

            androidx.compose.material3.OutlinedTextField(
                value = state.applicantFullName,
                onValueChange = onApplicantNameChange,
                label = { Text("Nome e Cognome (per le istanze)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            androidx.compose.material3.OutlinedTextField(
                value = state.schoolName,
                onValueChange = onSchoolNameChange,
                label = { Text("Istituto Scolastico di servizio") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Sincronizza scadenze con Calendario & Notifiche",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                androidx.compose.material3.Switch(
                    checked = state.autoSyncEnabled,
                    onCheckedChange = onAutoSyncChange,
                )
            }
            if (state.autoSyncEnabled) {
                OutlinedButton(onClick = onSyncNow, modifier = Modifier.fillMaxWidth()) {
                    Text("Sincronizza ora Calendario & Promemoria")
                }
            }
            OutlinedButton(
                onClick = {
                    onResetDates()
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Azzera date gravidanza / nascita impostate")
            }
            Spacer(modifier = Modifier.height(Spacing.L))
        }
    }
}
