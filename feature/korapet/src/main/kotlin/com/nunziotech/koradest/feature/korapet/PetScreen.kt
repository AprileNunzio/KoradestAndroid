package com.nunziotech.koradest.feature.korapet

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.rich.KoraMascotAvatar
import com.nunziotech.koradest.core.designsystem.rich.KoraMood
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing

@Composable
fun PetRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PetViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    PetScreen(
        state = state,
        onBack = onBack,
        onAction = viewModel::perform,
        onStartQuiz = viewModel::startQuiz,
        onAnswer = viewModel::answer,
        onCloseQuiz = viewModel::closeQuiz,
        onDismissEvolution = viewModel::dismissEvolution,
        modifier = modifier,
    )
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
    modifier: Modifier = Modifier,
) {
    ScreenScaffold(
        title = stringResource(R.string.pet_title),
        modifier = modifier,
        onBack = onBack,
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .widthIn(max = Dimensions.ContentMaxWidth)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(Spacing.M),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                PetHeader(state.pet)
                StatsCard(state.pet)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                ) {
                    ActionButton(Icons.Filled.Restaurant, R.string.pet_action_feed) { onAction(PetAction.Feed) }
                    ActionButton(Icons.Filled.Bedtime, R.string.pet_action_sleep) { onAction(PetAction.Sleep) }
                    ActionButton(Icons.Filled.CleaningServices, R.string.pet_action_clean) { onAction(PetAction.Clean) }
                    ActionButton(Icons.Filled.Quiz, R.string.pet_action_quiz, onStartQuiz)
                }
                Text(
                    text = stringResource(R.string.pet_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    state.quiz?.let { QuizDialog(it, onAnswer, onCloseQuiz) }
    state.evolvedTo?.let { EvolutionDialog(it, onDismissEvolution) }
}

@Composable
private fun PetHeader(pet: PetState) {
    val mood = when (pet.mood) {
        PetMood.Joyful -> KoraMood.CELEBRATING
        PetMood.Calm -> KoraMood.HAPPY
        PetMood.Needy -> KoraMood.CONCERNED
    }
    val stage = stringResource(stageName(pet.stage))
    val moodText = stringResource(moodName(pet.mood))
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(Spacing.M),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            KoraMascotAvatar(
                mood = mood,
                size = (PetSizeBase + PetSizeStep * pet.stage.ordinal).dp,
                contentDescription = stringResource(R.string.pet_avatar_description, stage, moodText),
            )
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
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
                )
                Text(text = label, style = MaterialTheme.typography.bodySmall)
            } else {
                Text(text = stringResource(R.string.pet_max_stage), style = MaterialTheme.typography.bodySmall)
            }
        }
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
        LinearProgressIndicator(
            progress = { value / PetState.Max.toFloat() },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ActionButton(icon: ImageVector, @StringRes label: Int, onClick: () -> Unit) {
    FilledTonalButton(
        onClick = onClick,
        modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget),
    ) {
        Icon(imageVector = icon, contentDescription = null)
        Box(modifier = Modifier.padding(start = Spacing.Xs)) {
            Text(text = stringResource(label))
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
                        Button(onClick = {}, enabled = false, modifier = optionModifier) {
                            Text(stringResource(option))
                        }
                    } else {
                        OutlinedButton(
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
                Button(onClick = onClose, modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget)) {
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
            Button(onClick = onDismiss, modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget)) {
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

private const val PetSizeBase = 140
private const val PetSizeStep = 20
