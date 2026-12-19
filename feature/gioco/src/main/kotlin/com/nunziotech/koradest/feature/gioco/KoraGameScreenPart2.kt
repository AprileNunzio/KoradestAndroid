package com.nunziotech.koradest.feature.gioco

import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.component.ExpressiveIconButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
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
internal fun LevelMapContent(
    progress: PlayerGameProgress,
    onBack: () -> Unit,
    onStartLevel: (Int) -> Unit,
    onOpenLesson: (GameLevel) -> Unit,
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val currentChapterDefault = ((progress.highestUnlockedLevel - 1) / 10 + 1).coerceIn(1, KoraGameCatalog.chapters.size)
    var selectedChapter by rememberSaveable { mutableIntStateOf(currentChapterDefault) }
    val unlockedLessons = KoraGameCatalog.levels.filter { (progress.levelStars[it.number] ?: 0) > 0 }
    val chapterLevels = KoraGameCatalog.levels.filter { it.chapter == selectedChapter }
    val activeChapter = KoraGameCatalog.chapters.first { it.number == selectedChapter }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = Spacing.M, vertical = Spacing.S),
        verticalArrangement = Arrangement.spacedBy(Spacing.M),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                ExpressiveIconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(Dimensions.MinTouchTarget)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f)),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.kora_game_torna_indietro),
                        tint = GamePalette3D.TextPrimary,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.kora_game_kora_parole_100_livelli),
                        color = GamePalette3D.TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.kora_game_10_capitoli_sfide_sempre_nuove),
                        color = GamePalette3D.TextSecondary,
                        fontSize = 12.sp,
                        maxLines = 2,
                    )
                }
            }
        }

        item {
            val xpFraction = (progress.totalXp.toFloat() / progress.nextRankXp.toFloat()).coerceIn(0f, 1f)
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xCC132046),
                border = BorderStroke(
                    1.5.dp,
                    Brush.linearGradient(
                        listOf(GamePalette3D.NeonCyan.copy(alpha = 0.6f), GamePalette3D.NeonViolet.copy(alpha = 0.5f)),
                    ),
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
                        horizontalArrangement = Arrangement.spacedBy(Spacing.M),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(GamePalette3D.NeonCyan.copy(alpha = 0.35f), Color(0xFF0A1430)),
                                    ),
                                )
                                .border(1.5.dp, GamePalette3D.NeonCyan.copy(alpha = 0.7f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            KoraMascotAvatar(mood = KoraMood.HAPPY, size = 56.dp, contentDescription = null)
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = progress.rankTitle,
                                color = GamePalette3D.NeonGold,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = stringResource(R.string.kora_game_xp_livello, progress.totalXp, progress.highestUnlockedLevel, KoraGameCatalog.levels.size),
                                color = GamePalette3D.TextSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.12f)),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(xpFraction.coerceAtLeast(0.05f))
                                        .height(8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(GamePalette3D.NeonCyan, GamePalette3D.NeonGold),
                                            ),
                                        ),
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        StatBadge3D(
                            label = "Stelle",
                            value = "${progress.totalStars}/${KoraGameCatalog.levels.size * 3}",
                            accent = GamePalette3D.NeonGold,
                        )
                        StatBadge3D(
                            label = "Parole",
                            value = progress.totalWordsFound.toString(),
                            accent = GamePalette3D.NeonCyan,
                        )
                        StatBadge3D(
                            label = "Pillole",
                            value = "${unlockedLessons.size}/${KoraGameCatalog.levels.size}",
                            accent = GamePalette3D.NeonEmerald,
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0x990D1633))
                    .border(1.dp, GamePalette3D.GlassBorder, RoundedCornerShape(18.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ModePillTab(
                    label = "Mappa (100)",
                    icon = Icons.Filled.EmojiEvents,
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier.weight(1f),
                )
                ModePillTab(
                    label = "Quaderno (${unlockedLessons.size})",
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        if (selectedTab == 0) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        KoraGameCatalog.chapters.forEach { ch ->
                            val isSelected = ch.number == selectedChapter
                            val firstLevelOfChapter = (ch.number - 1) * 10 + 1
                            val chapterUnlocked = progress.highestUnlockedLevel >= firstLevelOfChapter
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isSelected -> GamePalette3D.NeonCyan
                                            chapterUnlocked -> Color(0xCC16254D)
                                            else -> Color(0x880B1228)
                                        },
                                    )
                                    .border(
                                        1.dp,
                                        if (isSelected) GamePalette3D.NeonCyan else GamePalette3D.GlassBorder,
                                        CircleShape,
                                    )
                                    .clickable { selectedChapter = ch.number }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.kora_game_cap, ch.number),
                                    color = when {
                                        isSelected -> Color(0xFF041418)
                                        chapterUnlocked -> GamePalette3D.TextPrimary
                                        else -> GamePalette3D.TextSecondary.copy(alpha = 0.55f)
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xB3122044),
                        border = BorderStroke(1.dp, GamePalette3D.NeonCyan.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = Spacing.M, vertical = Spacing.S)) {
                            Text(
                                text = stringResource(R.string.kora_game_capitolo, activeChapter.number, activeChapter.title),
                                color = GamePalette3D.NeonCyan,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = stringResource(R.string.kora_game_livelli, activeChapter.subtitle, (activeChapter.number - 1) * 10 + 1, activeChapter.number * 10),
                                color = GamePalette3D.TextSecondary,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            }

            items(chapterLevels, key = { it.number }) { level ->
                val unlocked = level.number <= progress.highestUnlockedLevel
                val stars = progress.levelStars[level.number] ?: 0
                val best = progress.levelBestScores[level.number] ?: 0
                LevelCard3D(
                    level = level,
                    unlocked = unlocked,
                    stars = stars,
                    bestScore = best,
                    onPlay = { onStartLevel(level.number) },
                    onReadLesson = if (stars > 0) ({ onOpenLesson(level) }) else null,
                )
            }
        } else {
            if (unlockedLessons.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color(0xB3121E42),
                        border = BorderStroke(1.dp, GamePalette3D.GlassBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(Spacing.L),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(Spacing.S),
                        ) {
                            KoraMascotAvatar(mood = KoraMood.THINKING, size = 64.dp, contentDescription = null)
                            Text(
                                text = stringResource(R.string.kora_game_nessuna_pillola_di_scuola_ancora),
                                color = GamePalette3D.TextPrimary,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = stringResource(R.string.kora_game_supera_il_livello_1_per),
                                color = GamePalette3D.TextSecondary,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                            )
                            ExpressiveButton(
                                onClick = { onStartLevel(1) },
                                colors = ButtonDefaults.buttonColors(containerColor = GamePalette3D.NeonTeal),
                            ) {
                                Text(stringResource(R.string.kora_game_gioca_livello_1), fontWeight = FontWeight.Bold, color = Color(0xFF04101B))
                            }
                        }
                    }
                }
            } else {
                items(unlockedLessons, key = { "lesson_${it.number}" }) { level ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xCC13234B),
                        border = BorderStroke(1.dp, GamePalette3D.NeonEmerald.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenLesson(level) },
                    ) {
                        Row(
                            modifier = Modifier.padding(Spacing.M),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.M),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(GamePalette3D.NeonEmerald.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.School,
                                    contentDescription = null,
                                    tint = GamePalette3D.NeonEmerald,
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = stringResource(R.string.kora_game_livello, level.number, level.lesson.title),
                                    color = GamePalette3D.TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                )
                                Text(
                                    text = level.lesson.lawReference,
                                    color = GamePalette3D.NeonCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(Spacing.Xl)) }
    }
}
