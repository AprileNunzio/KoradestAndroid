package com.nunziotech.koradest.feature.korapet

import androidx.annotation.StringRes
import com.nunziotech.koradest.core.designsystem.component.ExpressiveLinearProgress
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveFilledTonalButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveOutlinedButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.theme.LocalReduceMotion
import com.nunziotech.koradest.feature.korapet.scene.PetScene
import kotlinx.coroutines.delay
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing

@Composable
fun PetRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PetViewModel = hiltViewModel(),
    assistantViewModel: KoraAssistantViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val chatState by assistantViewModel.state.collectAsStateWithLifecycle()
    var showAssistant by remember { mutableStateOf(false) }
    PetScreen(
        state = state,
        onBack = onBack,
        onAction = viewModel::perform,
        onStartQuiz = viewModel::startQuiz,
        onAnswer = viewModel::answer,
        onCloseQuiz = viewModel::closeQuiz,
        onDismissEvolution = viewModel::dismissEvolution,
        onDismissNotice = viewModel::dismissNotice,
        onOpenAssistant = { showAssistant = true },
        modifier = modifier,
    )
    if (showAssistant) {
        KoraAssistantSheet(
            state = chatState,
            onInputChanged = assistantViewModel::onInputChanged,
            onSend = { query, domain -> assistantViewModel.send(query, domain) },
            onConfirmAction = assistantViewModel::confirmAction,
            onCancelAction = assistantViewModel::cancelAction,
            onDismiss = {
                assistantViewModel.resetSession()
                showAssistant = false
            },
        )
    }
}

@Composable
fun PetScreen(
    state: PetUiState,
    onBack: () -> Unit,
    onAction: (PetAction) -> Unit,
    onStartQuiz: () -> Unit,
    onAnswer: (Int) -> Unit,
    onCloseQuiz: () -> Unit,
    onDismissEvolution: () -> Unit,
    onDismissNotice: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenAssistant: (() -> Unit)? = null,
) {
    val reduced = state.reducedEffects || LocalReduceMotion.current
    ScreenScaffold(
        title = stringResource(R.string.pet_title),
        modifier = modifier,
        onBack = onBack,
    ) { padding ->
        BoxWithConstraints(modifier = Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            val wide = maxWidth >= Dimensions.CompactWidthLimit
            val header: @Composable () -> Unit = {
                PetHeader(state, reduced)
            }
            val controls: @Composable () -> Unit = {
                if (onOpenAssistant != null) {
                    ExpressiveFilledTonalButton(
                        onClick = onOpenAssistant,
                        modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.padding(end = Spacing.Xs),
                        )
                        Text(text = stringResource(R.string.kora_ai_open_button))
                    }
                }
                StatsCard(state.pet)
                NoticeBanner(state.notice, onDismissNotice)
                ActionGrid(state, onAction, onStartQuiz)
                Text(
                    text = stringResource(R.string.pet_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (wide) {
                Row(
                    modifier = Modifier.widthIn(max = Dimensions.MediumWidthLimit * 1.4f).fillMaxSize().padding(Spacing.M),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.M),
                ) {
                    Column(
                        modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(Spacing.S),
                    ) { header() }
                    Column(
                        modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(Spacing.S),
                    ) { controls() }
                }
            } else {
                Column(
                    modifier = Modifier
                        .widthIn(max = Dimensions.ContentMaxWidth)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(Spacing.M),
                    verticalArrangement = Arrangement.spacedBy(Spacing.S),
                ) {
                    header()
                    controls()
                }
            }
        }
    }
    state.quiz?.let { QuizDialog(it, onAnswer, onCloseQuiz) }
    state.evolvedTo?.let { EvolutionDialog(it, onDismissEvolution) }
}

@Composable
private fun PetHeader(state: PetUiState, reduced: Boolean) {
    val pet = state.pet
    val stage = stringResource(stageName(pet.stage))
    val moodText = stringResource(moodName(pet.mood))
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(Spacing.S),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            CoinChip(state.coins)
            PetScene(
                stage = pet.stage,
                mood = pet.mood,
                activity = state.activity,
                activityToken = state.activityToken,
                reducedEffects = reduced,
                description = stringResource(R.string.pet_avatar_description, stage, moodText),
                modifier = Modifier.fillMaxWidth().aspectRatio(SceneAspect),
            )
            state.activity?.let { activity ->
                Text(
                    text = stringResource(activityText(activity)),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            Text(text = stage, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                text = moodText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val next = PetStage.entries.getOrNull(pet.stage.ordinal + 1)
            if (next != null) {
                val span = next.minXp - pet.stage.minXp
                val progress = ((pet.xp - pet.stage.minXp).toFloat() / span).coerceIn(0f, 1f)
                val label = stringResource(R.string.pet_xp_progress, pet.xp, next.minXp)
                ExpressiveLinearProgress(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = label })
                Text(text = label, style = MaterialTheme.typography.bodySmall)
            } else {
                Text(text = stringResource(R.string.pet_max_stage), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun CoinChip(coins: Int) {
    val description = pluralStringResource(R.plurals.pet_wallet, coins, coins)
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        modifier = Modifier
            .heightIn(min = Dimensions.MinTouchTarget)
            .semantics(mergeDescendants = true) { contentDescription = description },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.M, vertical = Spacing.Xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            Icon(imageVector = Icons.Filled.MonetizationOn, contentDescription = null)
            Text(text = coins.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun NoticeBanner(notice: PetNotice?, onDismiss: () -> Unit) {
    if (notice == null) return
    LaunchedEffect(notice) {
        delay(NoticeMillis)
        onDismiss()
    }
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Text(
            text = stringResource(noticeText(notice)),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(Spacing.S),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActionGrid(state: PetUiState, onAction: (PetAction) -> Unit, onStartQuiz: () -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        maxItemsInEachRow = 2,
        horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
        verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
    ) {
        PetAction.entries.forEach { action ->
            ActionButton(
                icon = actionIcon(action),
                label = actionLabel(action),
                caption = pluralStringResource(R.plurals.pet_cost, action.cost, action.cost),
                affordable = state.coins >= action.cost,
                onClick = { onAction(action) },
                modifier = Modifier.weight(1f),
            )
        }
        ActionButton(
            icon = Icons.Filled.Quiz,
            label = R.string.pet_action_quiz,
            caption = pluralStringResource(R.plurals.pet_quiz_reward, PetRules.QuizCoinReward, PetRules.QuizCoinReward),
            affordable = true,
            onClick = onStartQuiz,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun StatsCard(pet: PetState) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            StatBar(R.string.pet_stat_satiety, pet.satiety)
            StatBar(R.string.pet_stat_happiness, pet.happiness)
            StatBar(R.string.pet_stat_energy, pet.energy)
            StatBar(R.string.pet_stat_hygiene, pet.hygiene)
        }
    }
}

@Composable
private fun StatBar(@StringRes label: Int, value: Int) {
    val name = stringResource(label)
    val description = stringResource(R.string.pet_stat_description, name, value)
    Column(modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = description }) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = name, style = MaterialTheme.typography.bodyMedium)
            Text(text = "$value%", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
        }
        ExpressiveLinearProgress(
            progress = { value / PetState.Max.toFloat() },
            modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun ActionButton(
    icon: ImageVector,
    @StringRes label: Int,
    caption: String,
    affordable: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val name = stringResource(label)
    ExpressiveFilledTonalButton(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = Dimensions.MinTouchTarget)
            .semantics { contentDescription = "$name. $caption" },
    ) {
        Icon(imageVector = icon, contentDescription = null)
        Column(modifier = Modifier.padding(start = Spacing.Xs)) {
            Text(text = name, style = MaterialTheme.typography.labelLarge)
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = if (affordable) LocalContentColor.current else MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun QuizDialog(quiz: QuizState, onAnswer: (Int) -> Unit, onClose: () -> Unit) {
    val question = PetQuiz.questions[quiz.questionIndex]
    AlertDialog(
        onDismissRequest = { if (quiz.answered) onClose() },
        title = { Text(stringResource(R.string.pet_quiz_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                Text(
                    text = stringResource(question.question),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                question.options.forEachIndexed { index, option ->
                    val chosen = quiz.chosenIndex == index
                    val isCorrect = index == question.correctIndex
                    val showResult = quiz.answered
                    val optionModifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget)
                    if (showResult && (chosen || isCorrect)) {
                        ExpressiveButton(onClick = {}, enabled = false, modifier = optionModifier) {
                            Text(stringResource(option))
                        }
                    } else {
                        ExpressiveOutlinedButton(
                            onClick = { onAnswer(index) },
                            enabled = !showResult,
                            modifier = optionModifier,
                        ) { Text(stringResource(option)) }
                    }
                }
                if (quiz.answered) {
                    val correct = quiz.chosenIndex == question.correctIndex
                    Text(
                        text = stringResource(if (correct) R.string.pet_quiz_correct else R.string.pet_quiz_wrong),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(text = stringResource(question.explanation), style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            if (quiz.answered) {
                ExpressiveButton(onClick = onClose, modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget)) {
                    Text(stringResource(R.string.pet_quiz_close))
                }
            }
        },
    )
}

@Composable
private fun EvolutionDialog(stage: PetStage, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.pet_evolution_title)) },
        text = { Text(stringResource(R.string.pet_evolution_message, stringResource(stageName(stage)))) },
        confirmButton = {
            ExpressiveButton(onClick = onDismiss, modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget)) {
                Text(stringResource(R.string.pet_quiz_close))
            }
        },
    )
}

@StringRes
private fun stageName(stage: PetStage): Int = when (stage) {
    PetStage.Chick -> R.string.pet_stage_chick
    PetStage.Young -> R.string.pet_stage_young
    PetStage.Adult -> R.string.pet_stage_adult
    PetStage.Sage -> R.string.pet_stage_sage
}

@StringRes
private fun moodName(mood: PetMood): Int = when (mood) {
    PetMood.Joyful -> R.string.pet_mood_joyful
    PetMood.Calm -> R.string.pet_mood_calm
    PetMood.Needy -> R.string.pet_mood_needy
}

private const val SceneAspect = 1.05f
private const val NoticeMillis = 3_500L

@StringRes
private fun actionLabel(action: PetAction): Int = when (action) {
    PetAction.Feed -> R.string.pet_action_feed
    PetAction.Hotel -> R.string.pet_action_hotel
    PetAction.Train -> R.string.pet_action_train
    PetAction.Clean -> R.string.pet_action_clean
}

@StringRes
private fun activityText(action: PetAction): Int = when (action) {
    PetAction.Feed -> R.string.pet_activity_feed
    PetAction.Hotel -> R.string.pet_activity_hotel
    PetAction.Train -> R.string.pet_activity_train
    PetAction.Clean -> R.string.pet_activity_clean
}

@StringRes
private fun noticeText(notice: PetNotice): Int = when (notice) {
    PetNotice.NotEnoughCoins -> R.string.pet_notice_coins
    PetNotice.TooTired -> R.string.pet_notice_tired
    PetNotice.TooHungry -> R.string.pet_notice_hungry
}

private fun actionIcon(action: PetAction): ImageVector = when (action) {
    PetAction.Feed -> Icons.Filled.Restaurant
    PetAction.Hotel -> Icons.Filled.Hotel
    PetAction.Train -> Icons.Filled.FitnessCenter
    PetAction.Clean -> Icons.Filled.CleaningServices
}
