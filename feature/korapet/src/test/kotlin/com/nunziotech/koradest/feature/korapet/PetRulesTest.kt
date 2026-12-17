package com.nunziotech.koradest.feature.korapet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PetRulesTest {

    private val hour = 3_600_000L

    @Test
    fun statsDecayWithTimeAndAreCapped() {
        val start = PetState(lastUpdateMillis = 1_000L)
        val later = PetRules.decay(start, 1_000L + 2 * hour)
        assertEquals(PetState.StartValue - 14, later.satiety)
        assertEquals(PetState.StartValue - 10, later.happiness)
        val longAbsence = PetRules.decay(start, 1_000L + 500 * hour)
        assertTrue(longAbsence.satiety in 0..PetState.Max)
        assertEquals(0, longAbsence.satiety)
    }

    @Test
    fun shortIntervalsAccumulateInsteadOfBeingLost() {
        var state = PetState(lastUpdateMillis = 1_000L)
        var now = 1_000L
        repeat(30) {
            now += 60_000L
            state = PetRules.decay(state, now)
        }
        assertTrue(state.satiety < PetState.StartValue)
        assertTrue(state.satiety >= PetState.StartValue - 3)
    }

    @Test
    fun firstOpenOnlyStampsTheTime() {
        val stamped = PetRules.decay(PetState(), 5_000L)
        assertEquals(5_000L, stamped.lastUpdateMillis)
        assertEquals(PetState.StartValue, stamped.satiety)
    }

    @Test
    fun careActionsRaiseStatsButNeverAboveMax() {
        val hungry = PetState(satiety = 10)
        val fed = PetRules.perform(hungry, PetAction.Feed)
        assertEquals(45, fed.satiety)
        assertTrue(fed.xp > 0)
        val full = PetRules.perform(PetState(satiety = 95), PetAction.Feed)
        assertEquals(PetState.Max, full.satiety)
        assertEquals(0, full.xp)
    }

    @Test
    fun correctQuizGivesMoreExperienceAndTriggersEvolution() {
        val before = PetState(xp = 95)
        val after = PetRules.answerQuiz(before, correct = true)
        assertEquals(1, after.quizCorrect)
        assertEquals(PetStage.Young, PetRules.stageUp(before, after))
        assertNull(PetRules.stageUp(after, PetRules.answerQuiz(after, correct = false)))
        assertNotNull(PetQuiz.questions.firstOrNull())
    }

    @Test
    fun moodReflectsNeeds() {
        assertEquals(PetMood.Joyful, PetState(80, 80, 80, 80).mood)
        assertEquals(PetMood.Needy, PetState(10, 80, 80, 80).mood)
        assertEquals(PetMood.Calm, PetState(60, 60, 60, 60).mood)
    }

    @Test
    fun everyQuestionHasAValidCorrectOption() {
        PetQuiz.questions.forEach { assertTrue(it.correctIndex in it.options.indices) }
    }

    @Test
    fun hotelRestoresEnergyAndCostsCoins() {
        val tired = PetState(energy = 10)
        val rested = PetRules.perform(tired, PetAction.Hotel)
        assertEquals(80, rested.energy)
        assertTrue(PetAction.Hotel.cost > PetAction.Feed.cost)
    }

    @Test
    fun trainingNeedsEnergyAndFood() {
        assertEquals(PetBlock.TooTired, PetRules.blockedBy(PetState(energy = 10), PetAction.Train))
        assertEquals(PetBlock.TooHungry, PetRules.blockedBy(PetState(satiety = 5), PetAction.Train))
        assertNull(PetRules.blockedBy(PetState(), PetAction.Train))
        assertNull(PetRules.blockedBy(PetState(energy = 0), PetAction.Feed))
        val trained = PetRules.perform(PetState(), PetAction.Train)
        assertEquals(15, trained.xp)
        assertTrue(trained.energy < PetState.StartValue)
    }

    @Test
    fun everyActionHasAPositiveCost() {
        PetAction.entries.forEach { assertTrue(it.cost > 0) }
    }
}
