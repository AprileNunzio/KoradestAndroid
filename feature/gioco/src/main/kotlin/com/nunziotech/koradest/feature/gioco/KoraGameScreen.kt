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
fun KoraGameRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: KoraGameViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.pauseTimer() }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.resumeTimer() }
    ExitGuard(
        enabled = state.phase == KoraGamePhase.PLAYING,
        onExit = viewModel::returnToMap,
    )
    val reduced by viewModel.reducedEffects.collectAsStateWithLifecycle()
    CompositionLocalProvider(LocalReduceMotion provides (LocalReduceMotion.current || reduced)) {
        KoraGameScreen(
            state = state,
            onBack = onBack,
            onStartLevel = viewModel::startLevel,
            onReturnToMap = viewModel::returnToMap,
            onSwipeStart = viewModel::onTileSwipeStart,
            onSwipeEnter = viewModel::onTileSwipeEnter,
            onSwipeEnd = viewModel::onTileSwipeEnd,
            onUseHint = viewModel::useHint,
            onShuffle = viewModel::shuffleBoard,
            onFinishEarly = viewModel::finishRoundEarly,
            onOpenLesson = viewModel::openLessonReview,
            onCloseLesson = viewModel::closeLessonReview,
            modifier = modifier,
        )
    }
}

@Composable
fun KoraGameScreen(
    state: KoraGameUiState,
    onBack: () -> Unit,
    onStartLevel: (Int) -> Unit,
    onReturnToMap: () -> Unit,
    onSwipeStart: (Int) -> Unit,
    onSwipeEnter: (Int) -> Unit,
    onSwipeEnd: () -> Unit,
    onUseHint: () -> Unit,
    onShuffle: () -> Unit,
    onFinishEarly: () -> Unit,
    onOpenLesson: (GameLevel) -> Unit,
    onCloseLesson: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        Kora3DAmbientBackdrop()

        AnimatedContent(
            targetState = state.phase,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "kora_game_phase",
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) { phase ->
            when (phase) {
                KoraGamePhase.LEVEL_MAP -> LevelMapContent(
                    progress = state.progress,
                    onBack = onBack,
                    onStartLevel = onStartLevel,
                    onOpenLesson = onOpenLesson,
                )
                KoraGamePhase.PLAYING -> {
                    val round = state.round
                    if (round != null) {
                        ActivePlayContent(
                            round = round,
                            onBackToMap = onReturnToMap,
                            onSwipeStart = onSwipeStart,
                            onSwipeEnter = onSwipeEnter,
                            onSwipeEnd = onSwipeEnd,
                            onUseHint = onUseHint,
                            onShuffle = onShuffle,
                            onFinishEarly = onFinishEarly,
                        )
                    }
                }
                KoraGamePhase.VICTORY -> {
                    val round = state.round
                    if (round != null) {
                        VictoryContent(
                            round = round,
                            onNextLevel = {
                                val next = round.level.number + 1
                                if (next <= KoraGameCatalog.levels.size) onStartLevel(next) else onReturnToMap()
                            },
                            onReplay = { onStartLevel(round.level.number) },
                            onReturnToMap = onReturnToMap,
                        )
                    }
                }
                KoraGamePhase.TIME_UP -> {
                    val round = state.round
                    if (round != null) {
                        TimeUpContent(
                            round = round,
                            onReplay = { onStartLevel(round.level.number) },
                            onReturnToMap = onReturnToMap,
                        )
                    }
                }
            }
        }

        state.selectedLessonForReview?.let { level ->
            LessonReviewDialog(level = level, onDismiss = onCloseLesson)
        }
    }
}

@Composable
private fun LevelMapContent(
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
                IconButton(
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
                            Button(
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

@Composable
private fun LevelCard3D(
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

@Composable
private fun ActivePlayContent(
    round: ActiveRoundState,
    onBackToMap: () -> Unit,
    onSwipeStart: (Int) -> Unit,
    onSwipeEnter: (Int) -> Unit,
    onSwipeEnd: () -> Unit,
    onUseHint: () -> Unit,
    onShuffle: () -> Unit,
    onFinishEarly: () -> Unit,
) {
    val currentWord = round.currentWord
    val isThemePreview = currentWord.isNotEmpty() &&
        round.level.themeWords.any { it.equals(currentWord, ignoreCase = true) } &&
        currentWord !in round.foundWordSet
    val isValidPreview = currentWord.isNotEmpty() &&
        currentWord !in round.foundWordSet &&
        (isThemePreview || KoraGameCatalog.isValidWord(currentWord, round.level))

    val timeLow = round.remainingSeconds <= 15
    val mins = round.remainingSeconds / 60
    val secs = round.remainingSeconds % 60
    val timeText = "$mins:${secs.toString().padStart(2, '0')}"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.M, vertical = Spacing.S),
        verticalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            IconButton(
                onClick = onBackToMap,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f)),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.kora_game_torna_alla_mappa),
                    tint = GamePalette3D.TextPrimary,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.kora_game_liv, round.level.number, round.level.title),
                    color = GamePalette3D.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = buildString {
                        append(round.level.challenge.label)
                        append(" · Min. ${round.level.minWordLength} let.")
                        if (round.level.requiredThemeWords > 0) {
                            append(" · Scuola ${round.foundThemeWordsCount}/${round.level.requiredThemeWords}")
                        }
                        if (round.frozenIndices.isNotEmpty()) {
                            append(" · ❄ ${round.frozenIndices.size}")
                        }
                    },
                    color = GamePalette3D.NeonCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(
                        if (timeLow) GamePalette3D.NeonCoral.copy(alpha = 0.25f) else Color(0x9916254D),
                    )
                    .border(
                        1.dp,
                        if (timeLow) GamePalette3D.NeonCoral else GamePalette3D.NeonCyan.copy(alpha = 0.5f),
                        CircleShape,
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Timer,
                    contentDescription = null,
                    tint = if (timeLow) GamePalette3D.NeonCoral else GamePalette3D.NeonCyan,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = timeText,
                    color = if (timeLow) GamePalette3D.NeonCoral else GamePalette3D.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                Text(
                    text = "${round.score} pt",
                    color = GamePalette3D.NeonGold,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                )
                if (round.comboCount >= 2) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(GamePalette3D.NeonAmber.copy(alpha = 0.22f))
                            .border(1.dp, GamePalette3D.NeonGold, CircleShape)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalFireDepartment,
                            contentDescription = null,
                            tint = GamePalette3D.NeonGold,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "×${round.comboMultiplier}",
                            color = GamePalette3D.NeonGold,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }
            if (round.currentStars >= 1) {
                Button(
                    onClick = onFinishEarly,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GamePalette3D.NeonEmerald,
                        contentColor = Color(0xFF041418),
                    ),
                    modifier = Modifier.height(34.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.kora_game_sblocca_pillola), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                }
            } else {
                Star3DRow(stars = round.currentStars, starSize = 20.dp)
            }
        }

        ScoreProgress3DBar(
            score = round.score,
            targetScore = round.level.targetScore,
            twoStarScore = round.level.twoStarScore,
            threeStarScore = round.level.threeStarScore,
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (currentWord.isNotEmpty()) {
                val pillColor = when {
                    isThemePreview -> GamePalette3D.NeonGold
                    isValidPreview -> GamePalette3D.NeonEmerald
                    else -> GamePalette3D.NeonCyan
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(pillColor.copy(alpha = 0.22f))
                        .border(1.5.dp, pillColor, CircleShape)
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = if (isThemePreview) "★ $currentWord ★" else currentWord,
                        color = GamePalette3D.TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 2.sp,
                    )
                }
            } else if (round.feedback != null) {
                val fb = round.feedback
                val fbColor = when (fb.kind) {
                    WordFeedbackKind.THEME_WORD -> GamePalette3D.NeonGold
                    WordFeedbackKind.VALID_WORD -> GamePalette3D.NeonEmerald
                    WordFeedbackKind.ALREADY_FOUND -> GamePalette3D.NeonAmber
                    WordFeedbackKind.TOO_SHORT, WordFeedbackKind.INVALID -> GamePalette3D.NeonCoral
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = fb.text,
                        color = fbColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    fb.subtext?.let { sub ->
                        Text(
                            text = sub,
                            color = GamePalette3D.TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            } else {
                Text(
                    text = stringResource(R.string.kora_game_trascina_il_dito_sulle_lettere),
                    color = GamePalette3D.TextSecondary.copy(alpha = 0.8f),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Kora3DWordGrid(
                gridSize = round.level.gridSize,
                tiles = round.tiles,
                selectedIndices = round.selectedIndices,
                hintIndices = round.highlightedHintIndices,
                frozenIndices = round.frozenIndices,
                isCurrentWordTheme = isThemePreview,
                isCurrentWordValid = isValidPreview,
                onSwipeStart = onSwipeStart,
                onSwipeEnter = onSwipeEnter,
                onSwipeEnd = onSwipeEnd,
                modifier = Modifier.widthIn(max = 420.dp),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            OutlinedButton(
                onClick = onUseHint,
                enabled = round.hintsRemaining > 0,
                border = BorderStroke(
                    1.dp,
                    if (round.hintsRemaining > 0) GamePalette3D.NeonGold else Color.White.copy(alpha = 0.15f),
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = Dimensions.MinTouchTarget),
            ) {
                Icon(
                    imageVector = Icons.Filled.Lightbulb,
                    contentDescription = null,
                    tint = if (round.hintsRemaining > 0) GamePalette3D.NeonGold else GamePalette3D.TextSecondary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.kora_game_indizio, round.hintsRemaining),
                    color = if (round.hintsRemaining > 0) GamePalette3D.NeonGold else GamePalette3D.TextSecondary,
                    fontWeight = FontWeight.Bold,
                )
            }
            OutlinedButton(
                onClick = onShuffle,
                enabled = round.shufflesRemaining > 0,
                border = BorderStroke(
                    1.dp,
                    if (round.shufflesRemaining > 0) GamePalette3D.NeonCyan else Color.White.copy(alpha = 0.15f),
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = Dimensions.MinTouchTarget),
            ) {
                Icon(
                    imageVector = Icons.Filled.Shuffle,
                    contentDescription = null,
                    tint = if (round.shufflesRemaining > 0) GamePalette3D.NeonCyan else GamePalette3D.TextSecondary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.kora_game_mescola, round.shufflesRemaining),
                    color = if (round.shufflesRemaining > 0) GamePalette3D.NeonCyan else GamePalette3D.TextSecondary,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        if (round.foundWords.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                round.foundWords.take(12).forEach { fw ->
                    val chipColor = if (fw.isThemeWord) GamePalette3D.NeonGold else GamePalette3D.NeonCyan
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(chipColor.copy(alpha = 0.18f))
                            .border(1.dp, chipColor.copy(alpha = 0.5f), CircleShape)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "${fw.word} +${fw.points}",
                            color = GamePalette3D.TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VictoryContent(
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
                Button(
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
                OutlinedButton(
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
                OutlinedButton(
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
private fun TimeUpContent(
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
        Button(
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
        OutlinedButton(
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
private fun SchoolLessonCard3D(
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
private fun LessonReviewDialog(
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
            Button(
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
private fun StatBadge3D(label: String, value: String, accent: Color) {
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
private fun ModePillTab(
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
