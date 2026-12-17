package com.nunziotech.koradest.feature.korapet

data class PetState(
    val satiety: Int = StartValue,
    val happiness: Int = StartValue,
    val energy: Int = StartValue,
    val hygiene: Int = StartValue,
    val xp: Int = 0,
    val quizAnswered: Int = 0,
    val quizCorrect: Int = 0,
    val lastUpdateMillis: Long = 0L,
) {
    val stage: PetStage get() = PetStage.forXp(xp)

    val mood: PetMood
        get() {
            val lowest = minOf(satiety, happiness, energy, hygiene)
            val average = (satiety + happiness + energy + hygiene) / StatCount
            return when {
                lowest < CriticalThreshold -> PetMood.Needy
                average >= HappyThreshold -> PetMood.Joyful
                else -> PetMood.Calm
            }
        }

    companion object {
        const val Max = 100
        const val StartValue = 80
        private const val StatCount = 4
        private const val CriticalThreshold = 25
        private const val HappyThreshold = 75
    }
}

enum class PetMood { Joyful, Calm, Needy }

enum class PetStage(val minXp: Int) {
    Chick(0),
    Young(100),
    Adult(300),
    Sage(700);

    companion object {
        fun forXp(xp: Int): PetStage = entries.last { xp >= it.minXp }
    }
}

enum class PetAction(val cost: Int) {
    Feed(12),
    Hotel(30),
    Train(18),
    Clean(8),
}

enum class PetBlock { TooTired, TooHungry }

object PetRules {

    private const val MillisPerHour = 3_600_000L
    private const val MaxOfflineHours = 48L
    private const val SatietyPerHour = 7
    private const val HappinessPerHour = 5
    private const val EnergyPerHour = 4
    private const val HygienePerHour = 4
    private const val FeedGain = 35
    private const val HotelEnergyGain = 70
    private const val HotelHygieneGain = 10
    private const val HotelHappinessGain = 5
    private const val CleanGain = 50
    private const val TrainXp = 15
    private const val TrainEnergyCost = 22
    private const val TrainSatietyCost = 12
    private const val TrainHygieneCost = 10
    private const val TrainHappinessGain = 6
    const val TrainMinEnergy = 25
    const val TrainMinSatiety = 20
    const val QuizCoinReward = 6
    private const val FeedHygieneCost = 5
    private const val CareXp = 5
    private const val NoCareXpAbove = 90
    private const val QuizHappinessGain = 15
    private const val QuizEnergyCost = 8
    const val QuizCorrectXp = 20
    const val QuizWrongXp = 4

    fun decay(state: PetState, nowMillis: Long): PetState {
        if (state.lastUpdateMillis == 0L) return state.copy(lastUpdateMillis = nowMillis)
        val elapsed = (nowMillis - state.lastUpdateMillis).coerceAtLeast(0L)
        val hours = (elapsed.toDouble() / MillisPerHour).coerceAtMost(MaxOfflineHours.toDouble())
        val satietyLoss = (hours * SatietyPerHour).toInt()
        val happinessLoss = (hours * HappinessPerHour).toInt()
        val energyLoss = (hours * EnergyPerHour).toInt()
        val hygieneLoss = (hours * HygienePerHour).toInt()
        if (satietyLoss == 0 && happinessLoss == 0 && energyLoss == 0 && hygieneLoss == 0) return state
        return state.copy(
            satiety = clamp(state.satiety - satietyLoss),
            happiness = clamp(state.happiness - happinessLoss),
            energy = clamp(state.energy - energyLoss),
            hygiene = clamp(state.hygiene - hygieneLoss),
            lastUpdateMillis = nowMillis,
        )
    }

    fun perform(state: PetState, action: PetAction): PetState = when (action) {
        PetAction.Feed -> state.copy(
            satiety = clamp(state.satiety + FeedGain),
            hygiene = clamp(state.hygiene - FeedHygieneCost),
            xp = state.xp + careXp(state.satiety),
        )
        PetAction.Hotel -> state.copy(
            energy = clamp(state.energy + HotelEnergyGain),
            hygiene = clamp(state.hygiene + HotelHygieneGain),
            happiness = clamp(state.happiness + HotelHappinessGain),
            xp = state.xp + careXp(state.energy),
        )
        PetAction.Train -> state.copy(
            energy = clamp(state.energy - TrainEnergyCost),
            satiety = clamp(state.satiety - TrainSatietyCost),
            hygiene = clamp(state.hygiene - TrainHygieneCost),
            happiness = clamp(state.happiness + TrainHappinessGain),
            xp = state.xp + TrainXp,
        )
        PetAction.Clean -> state.copy(
            hygiene = clamp(state.hygiene + CleanGain),
            happiness = clamp(state.happiness + FeedHygieneCost),
            xp = state.xp + careXp(state.hygiene),
        )
    }

    fun blockedBy(state: PetState, action: PetAction): PetBlock? = when {
        action != PetAction.Train -> null
        state.energy < TrainMinEnergy -> PetBlock.TooTired
        state.satiety < TrainMinSatiety -> PetBlock.TooHungry
        else -> null
    }

    fun answerQuiz(state: PetState, correct: Boolean): PetState = state.copy(
        happiness = clamp(state.happiness + if (correct) QuizHappinessGain else QuizHappinessGain / 3),
        energy = clamp(state.energy - QuizEnergyCost),
        xp = state.xp + if (correct) QuizCorrectXp else QuizWrongXp,
        quizAnswered = state.quizAnswered + 1,
        quizCorrect = state.quizCorrect + if (correct) 1 else 0,
    )

    fun stageUp(before: PetState, after: PetState): PetStage? =
        after.stage.takeIf { it.ordinal > before.stage.ordinal }

    private fun careXp(current: Int): Int = if (current >= NoCareXpAbove) 0 else CareXp

    private fun clamp(value: Int): Int = value.coerceIn(0, PetState.Max)
}
