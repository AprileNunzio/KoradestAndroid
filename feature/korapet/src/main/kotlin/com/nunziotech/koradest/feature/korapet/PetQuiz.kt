package com.nunziotech.koradest.feature.korapet

import androidx.annotation.StringRes

data class PetQuestion(
    @StringRes val question: Int,
    val options: List<Int>,
    val correctIndex: Int,
    @StringRes val explanation: Int,
)

object PetQuiz {

    val questions: List<PetQuestion> = listOf(
        PetQuestion(R.string.pet_q1, listOf(R.string.pet_q1_a, R.string.pet_q1_b, R.string.pet_q1_c), 0, R.string.pet_q1_e),
        PetQuestion(R.string.pet_q2, listOf(R.string.pet_q2_a, R.string.pet_q2_b, R.string.pet_q2_c), 1, R.string.pet_q2_e),
        PetQuestion(R.string.pet_q3, listOf(R.string.pet_q3_a, R.string.pet_q3_b, R.string.pet_q3_c), 2, R.string.pet_q3_e),
        PetQuestion(R.string.pet_q4, listOf(R.string.pet_q4_a, R.string.pet_q4_b, R.string.pet_q4_c), 0, R.string.pet_q4_e),
        PetQuestion(R.string.pet_q5, listOf(R.string.pet_q5_a, R.string.pet_q5_b, R.string.pet_q5_c), 1, R.string.pet_q5_e),
        PetQuestion(R.string.pet_q6, listOf(R.string.pet_q6_a, R.string.pet_q6_b, R.string.pet_q6_c), 2, R.string.pet_q6_e),
        PetQuestion(R.string.pet_q7, listOf(R.string.pet_q7_a, R.string.pet_q7_b, R.string.pet_q7_c), 0, R.string.pet_q7_e),
        PetQuestion(R.string.pet_q8, listOf(R.string.pet_q8_a, R.string.pet_q8_b, R.string.pet_q8_c), 1, R.string.pet_q8_e),
        PetQuestion(R.string.pet_q9, listOf(R.string.pet_q9_a, R.string.pet_q9_b, R.string.pet_q9_c), 2, R.string.pet_q9_e),
        PetQuestion(R.string.pet_q10, listOf(R.string.pet_q10_a, R.string.pet_q10_b, R.string.pet_q10_c), 0, R.string.pet_q10_e),
        PetQuestion(R.string.pet_q11, listOf(R.string.pet_q11_a, R.string.pet_q11_b, R.string.pet_q11_c), 1, R.string.pet_q11_e),
        PetQuestion(R.string.pet_q12, listOf(R.string.pet_q12_a, R.string.pet_q12_b, R.string.pet_q12_c), 2, R.string.pet_q12_e),
    )

    fun next(previousIndex: Int?, random: kotlin.random.Random): Int {
        val candidates = questions.indices.filter { it != previousIndex }
        return candidates.random(random)
    }
}
