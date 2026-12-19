package com.nunziotech.koradest.feature.gioco

import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveOutlinedButton
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.ExitGuard
import com.nunziotech.koradest.core.designsystem.rich.KoraMascotAvatar
import com.nunziotech.koradest.core.designsystem.rich.KoraMood
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.LocalReduceMotion
import com.nunziotech.koradest.core.designsystem.theme.Spacing

@Composable
internal fun VictoryContent(
    round: ActiveRoundState,
    onNextLevel: () -> Unit,
    onReplay: () -> Unit,
    onReturnToMap: () -> Unit,
) {
    val lesson = round.level.lesson
    val hasNext = round.level.number < KoraGameCatalog.levels.size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Spacing.M),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.M),
    ) {
        KoraMascotAvatar(mood = KoraMood.CELEBRATING, size = 86.dp, contentDescription = null)

        Text(
            text = stringResource(R.string.kora_game_livello_superato, round.level.number),
            color = GamePalette3D.NeonGold,
            fontSize = 24.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
        )

        Star3DRow(stars = round.earnedStars, starSize = 36.dp)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            StatBadge3D("Punteggio", "${round.score}", GamePalette3D.NeonGold)
            StatBadge3D("XP Guadagnati", "+${round.earnedXp}", GamePalette3D.NeonCyan)
            StatBadge3D("Parole", "${round.foundWords.size}", GamePalette3D.NeonEmerald)
        }

        SchoolLessonCard3D(
            levelNumber = round.level.number,
            lesson = lesson,
            badgeText = if (round.unlockedNewLesson) "NUOVA PILLOLA DI SCUOLA SBLOCCATA!" else "PILLOLA DI SCUOLA",
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            if (hasNext) {
                ExpressiveButton(
                    onClick = onNextLevel,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GamePalette3D.NeonEmerald,
                        contentColor = Color(0xFF041418),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimensions.MinTouchTarget),
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.kora_game_livello_2, round.level.number + 1), fontWeight = FontWeight.ExtraBold)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                ExpressiveOutlinedButton(
                    onClick = onReplay,
                    border = BorderStroke(1.dp, GamePalette3D.NeonCyan),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Dimensions.MinTouchTarget),
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = GamePalette3D.NeonCyan)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.kora_game_rigioca), color = GamePalette3D.NeonCyan, fontWeight = FontWeight.Bold)
                }
                ExpressiveOutlinedButton(
                    onClick = onReturnToMap,
                    border = BorderStroke(1.dp, GamePalette3D.GlassBorder),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Dimensions.MinTouchTarget),
                ) {
                    Text(stringResource(R.string.kora_game_mappa_livelli), color = GamePalette3D.TextPrimary, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
internal fun TimeUpContent(
    round: ActiveRoundState,
    onReplay: () -> Unit,
    onReturnToMap: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(Spacing.L),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        KoraMascotAvatar(mood = KoraMood.CONCERNED, size = 88.dp, contentDescription = null)
        Spacer(modifier = Modifier.height(Spacing.M))
        Text(
            text = stringResource(R.string.kora_game_tempo_scaduto),
            color = GamePalette3D.NeonCoral,
            fontSize = 24.sp,
            fontWeight = FontWeight.Black,
        )
        Spacer(modifier = Modifier.height(Spacing.Xs))
        Text(
            text = stringResource(R.string.kora_game_hai_totalizzato_punti_su_necessari, round.score, round.level.targetScore, round.level.number),
            color = GamePalette3D.TextSecondary,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(Spacing.L))
        ExpressiveButton(
            onClick = onReplay,
            colors = ButtonDefaults.buttonColors(
                containerColor = GamePalette3D.NeonCyan,
                contentColor = Color(0xFF041418),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Dimensions.MinTouchTarget),
        ) {
            Icon(Icons.Filled.Refresh, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.kora_game_riprova_subito), fontWeight = FontWeight.ExtraBold)
        }
        Spacer(modifier = Modifier.height(Spacing.S))
        ExpressiveOutlinedButton(
            onClick = onReturnToMap,
            border = BorderStroke(1.dp, GamePalette3D.GlassBorder),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Dimensions.MinTouchTarget),
        ) {
            Text(stringResource(R.string.kora_game_torna_alla_mappa_2), color = GamePalette3D.TextPrimary, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
internal fun SchoolLessonCard3D(
    levelNumber: Int,
    lesson: SchoolLesson,
    badgeText: String,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0xE6122146),
        border = BorderStroke(
            1.5.dp,
            Brush.linearGradient(listOf(GamePalette3D.NeonEmerald, GamePalette3D.NeonCyan)),
        ),
        shadowElevation = 10.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = GamePalette3D.NeonGold,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = badgeText,
                    color = GamePalette3D.NeonGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp,
                )
            }
            Text(
                text = stringResource(R.string.kora_game_livello, levelNumber, lesson.title),
                color = GamePalette3D.TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                text = lesson.lawReference,
                color = GamePalette3D.NeonCyan,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = lesson.summary,
                color = GamePalette3D.TextSecondary,
                fontSize = 13.sp,
                lineHeight = 19.sp,
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                lesson.keyPoints.forEach { point ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("•", color = GamePalette3D.NeonEmerald, fontWeight = FontWeight.Black)
                        Text(
                            text = point,
                            color = GamePalette3D.TextPrimary.copy(alpha = 0.92f),
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(GamePalette3D.NeonGold.copy(alpha = 0.14f))
                    .border(1.dp, GamePalette3D.NeonGold.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                    .padding(Spacing.S),
            ) {
                Text(
                    text = stringResource(R.string.kora_game_consiglio_di_kora, lesson.proTip),
                    color = GamePalette3D.NeonGold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 17.sp,
                )
            }
        }
    }
}

@Composable
internal fun LessonReviewDialog(
    level: GameLevel,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            SchoolLessonCard3D(
                levelNumber = level.number,
                lesson = level.lesson,
                badgeText = "QUADERNO DELLA SCUOLA",
            )
            ExpressiveButton(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GamePalette3D.NeonCyan,
                    contentColor = Color(0xFF041418),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Dimensions.MinTouchTarget),
            ) {
                Text(stringResource(R.string.kora_game_chiudi), fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
internal fun StatBadge3D(label: String, value: String, accent: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            color = accent,
            fontSize = 17.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        Text(
            text = label,
            color = GamePalette3D.TextSecondary,
            fontSize = 11.sp,
        )
    }
}

@Composable
internal fun ModePillTab(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) GamePalette3D.NeonCyan else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) Color(0xFF041418) else GamePalette3D.TextSecondary,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = if (selected) Color(0xFF041418) else GamePalette3D.TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
