package com.nunziotech.koradest.feature.gioco

import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.component.ExpressiveIconButton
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
internal fun ActivePlayContent(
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
            ExpressiveIconButton(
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
                ExpressiveButton(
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
            ExpressiveOutlinedButton(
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
            ExpressiveOutlinedButton(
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
