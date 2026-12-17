package com.nunziotech.koradest.feature.korapet

import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.coins.CoinWallet
import com.nunziotech.koradest.core.games.GameIds
import com.nunziotech.koradest.core.games.GameSettingsRepository
import com.nunziotech.koradest.core.games.GameStatsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class QuizState(
    val questionIndex: Int,
    val chosenIndex: Int? = null,
) {
    val answered: Boolean get() = chosenIndex != null
}

data class PetUiState(
    val pet: PetState = PetState(),
    val quiz: QuizState? = null,
    val evolvedTo: PetStage? = null,
    val coins: Int = 0,
    val reducedEffects: Boolean = false,
    val activity: PetAction? = null,
    val activityToken: Int = 0,
    val notice: PetNotice? = null,
)

enum class PetNotice { NotEnoughCoins, TooTired, TooHungry }

@HiltViewModel
class PetViewModel @Inject constructor(
    @ApplicationContext context: Context,
    private val stats: GameStatsRepository,
    private val wallet: CoinWallet,
    settings: GameSettingsRepository,
) : ViewModel() {

    private val prefs: SharedPreferences = context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
    private val random = Random(System.nanoTime())
    private var lastQuestion: Int? = null
    private var sessionStartMillis = System.currentTimeMillis()

    private val mutableState = MutableStateFlow(PetUiState(pet = PetRules.decay(load(), System.currentTimeMillis())))
    val state: StateFlow<PetUiState> = combine(mutableState, wallet.state, settings.settings) { ui, coins, game ->
        ui.copy(coins = coins.balance, reducedEffects = game.reducedEffects)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(StopTimeoutMillis), mutableState.value)

    init {
        save(mutableState.value.pet)
        viewModelScope.launch {
            while (isActive) {
                delay(TickMillis)
                mutate { it.copy(pet = PetRules.decay(it.pet, System.currentTimeMillis())) }
            }
        }
    }

    fun perform(action: PetAction) {
        val before = mutableState.value.pet
        val block = PetRules.blockedBy(before, action)
        if (block != null) {
            mutate { it.copy(notice = if (block == PetBlock.TooTired) PetNotice.TooTired else PetNotice.TooHungry) }
            return
        }
        viewModelScope.launch {
            if (!wallet.spend(action.cost)) {
                mutate { it.copy(notice = PetNotice.NotEnoughCoins) }
                return@launch
            }
            mutate { current ->
                val updated = PetRules.perform(current.pet, action)
                current.copy(
                    pet = updated,
                    evolvedTo = PetRules.stageUp(current.pet, updated),
                    notice = null,
                    activity = action,
                    activityToken = current.activityToken + 1,
                )
            }
        }
    }

    fun dismissNotice() = mutate { it.copy(notice = null) }

    fun startQuiz() {
        val index = PetQuiz.next(lastQuestion, random)
        lastQuestion = index
        mutate { it.copy(quiz = QuizState(index)) }
    }

    fun answer(optionIndex: Int) {
        val current = mutableState.value
        val quiz = current.quiz ?: return
        if (quiz.answered) return
        val correct = PetQuiz.questions[quiz.questionIndex].correctIndex == optionIndex
        mutate { state ->
            val updated = PetRules.answerQuiz(state.pet, correct)
            state.copy(
                pet = updated,
                quiz = quiz.copy(chosenIndex = optionIndex),
                evolvedTo = PetRules.stageUp(state.pet, updated),
            )
        }
        if (correct) viewModelScope.launch { wallet.earn(PetRules.QuizCoinReward) }
        stats.record(
            gameId = GameIds.Tamagotchi,
            score = if (correct) PetRules.QuizCorrectXp else 0,
            won = correct,
            playSeconds = elapsedSessionSeconds(),
        )
    }

    fun closeQuiz() = mutate { it.copy(quiz = null) }

    fun dismissEvolution() = mutate { it.copy(evolvedTo = null) }

    private fun elapsedSessionSeconds(): Int {
        val now = System.currentTimeMillis()
        val seconds = ((now - sessionStartMillis) / MillisPerSecond).toInt()
        sessionStartMillis = now
        return seconds
    }

    private inline fun mutate(transform: (PetUiState) -> PetUiState) {
        val next = transform(mutableState.value)
        mutableState.value = next
        save(next.pet)
    }

    private fun load(): PetState = PetState(
        satiety = prefs.getInt(KeySatiety, PetState.StartValue),
        happiness = prefs.getInt(KeyHappiness, PetState.StartValue),
        energy = prefs.getInt(KeyEnergy, PetState.StartValue),
        hygiene = prefs.getInt(KeyHygiene, PetState.StartValue),
        xp = prefs.getInt(KeyXp, 0).coerceAtLeast(0),
        quizAnswered = prefs.getInt(KeyAnswered, 0).coerceAtLeast(0),
        quizCorrect = prefs.getInt(KeyCorrect, 0).coerceAtLeast(0),
        lastUpdateMillis = prefs.getLong(KeyLastUpdate, 0L),
    )

    private fun save(pet: PetState) {
        prefs.edit().apply {
            putInt(KeySatiety, pet.satiety)
            putInt(KeyHappiness, pet.happiness)
            putInt(KeyEnergy, pet.energy)
            putInt(KeyHygiene, pet.hygiene)
            putInt(KeyXp, pet.xp)
            putInt(KeyAnswered, pet.quizAnswered)
            putInt(KeyCorrect, pet.quizCorrect)
            putLong(KeyLastUpdate, pet.lastUpdateMillis)
            apply()
        }
    }

    private companion object {
        const val PrefsName = "koradest_kora_pet"
        const val KeySatiety = "satiety"
        const val KeyHappiness = "happiness"
        const val KeyEnergy = "energy"
        const val KeyHygiene = "hygiene"
        const val KeyXp = "xp"
        const val KeyAnswered = "quiz_answered"
        const val KeyCorrect = "quiz_correct"
        const val KeyLastUpdate = "last_update"
        const val TickMillis = 60_000L
        const val StopTimeoutMillis = 5_000L
        const val MillisPerSecond = 1_000L
    }
}
