package com.nunziotech.koradest.feature.gioco

import androidx.compose.ui.res.stringResource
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
internal fun LevelCard3D(
    level: GameLevel,
    unlocked: Boolean,
    stars: Int,
    bestScore: Int,
    onPlay: () -> Unit,
    onReadLesson: (() -> Unit)?,
) {
    val diffColor = when (level.difficultyLabel) {
        "Apprendista" -> GamePalette3D.NeonEmerald
        "Esperto" -> GamePalette3D.NeonCyan
        "Maestro" -> GamePalette3D.NeonViolet
        "Dirigente" -> GamePalette3D.NeonAmber
        else -> GamePalette3D.NeonMagenta
    }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (unlocked) Color(0xD915234B) else Color(0x880C1329),
        border = BorderStroke(
            width = if (unlocked) 1.5.dp else 1.dp,
            color = if (unlocked) diffColor.copy(alpha = 0.50f) else Color.White.copy(alpha = 0.12f),
        ),
        shadowElevation = if (unlocked) 8.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (unlocked) Modifier.clickable(onClick = onPlay) else Modifier),
    ) {
        Column(
            modifier = Modifier.padding(Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.M),
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (unlocked) {
                                Brush.verticalGradient(listOf(diffColor, diffColor.copy(alpha = 0.55f)))
                            } else {
                                Brush.verticalGradient(listOf(Color(0xFF1F2937), Color(0xFF111827)))
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (unlocked) {
                        Text(
                            text = level.number.toString(),
                            color = Color(0xFF06101F),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = stringResource(R.string.kora_game_bloccato),
                            tint = Color.White.copy(alpha = 0.45f),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = level.title,
                            color = if (unlocked) GamePalette3D.TextPrimary else GamePalette3D.TextSecondary.copy(alpha = 0.6f),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(diffColor.copy(alpha = 0.2f))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "${level.gridSize}×${level.gridSize}",
                                color = diffColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                    Text(
                        text = level.subtitle,
                        color = GamePalette3D.TextSecondary.copy(alpha = if (unlocked) 0.9f else 0.5f),
                        fontSize = 12.sp,
                        maxLines = 2,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                    ) {
                        Star3DRow(stars = stars, starSize = 18.dp)
                        Text(
                            text = if (bestScore > 0) "Record: $bestScore pt" else "${level.timeLimitSeconds}s · ${level.targetScore} pt",
                            color = GamePalette3D.TextSecondary,
                            fontSize = 11.sp,
                        )
                    }
                    val challengeAccent = when (level.challenge) {
                        LevelChallenge.BOSS_EXAM -> GamePalette3D.NeonGold
                        LevelChallenge.FROZEN_TILES -> Color(0xFF38BDF8)
                        LevelChallenge.SPEED_BLITZ -> GamePalette3D.NeonCoral
                        LevelChallenge.COMBO_FEVER -> GamePalette3D.NeonAmber
                        LevelChallenge.THEME_HUNTER -> GamePalette3D.NeonEmerald
                        LevelChallenge.LONG_WORDS -> GamePalette3D.NeonViolet
                        LevelChallenge.NO_HINTS -> GamePalette3D.NeonMagenta
                        LevelChallenge.CLASSIC -> GamePalette3D.NeonCyan
                    }
                    Text(
                        text = "${if (level.isBossLevel) "👑 " else "⚡ "}${level.challenge.label} · ${level.challenge.shortRule}",
                        color = challengeAccent.copy(alpha = if (unlocked) 0.95f else 0.45f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                    )
                }
                if (unlocked) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(GamePalette3D.NeonCyan)
                            .clickable(onClick = onPlay),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = stringResource(R.string.kora_game_gioca_livello, level.number),
                            tint = Color(0xFF041221),
                        )
                    }
                }
            }
            if (onReadLesson != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(GamePalette3D.NeonEmerald.copy(alpha = 0.14f))
                        .clickable(onClick = onReadLesson)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        tint = GamePalette3D.NeonEmerald,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.kora_game_rileggi_pillola, level.lesson.title),
                        color = GamePalette3D.NeonEmerald,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
