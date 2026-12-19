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
