package com.nunziotech.koradest.feature.scopa

import androidx.annotation.StringRes

data class ScopaLevel(val number: Int, val aiTier: Int, val targetPoints: Int)

object ScopaLevels {

    const val Count = 10

    fun of(number: Int): ScopaLevel {
        val level = number.coerceIn(1, Count)
        val tier = when {
            level <= 2 -> 1
            level <= 6 -> 2
            else -> 3
        }
        val target = if (level % 2 == 0) LongMatchPoints else ShortMatchPoints
        return ScopaLevel(level, tier, target)
    }

    private const val ShortMatchPoints = 11
    private const val LongMatchPoints = 15
}

data class ScopaLesson(
    @StringRes val title: Int,
    @StringRes val body: Int,
)

object ScopaLessons {

    private val lessons = listOf(
        ScopaLesson(R.string.scopa_lesson_1_title, R.string.scopa_lesson_1_body),
        ScopaLesson(R.string.scopa_lesson_2_title, R.string.scopa_lesson_2_body),
        ScopaLesson(R.string.scopa_lesson_3_title, R.string.scopa_lesson_3_body),
        ScopaLesson(R.string.scopa_lesson_4_title, R.string.scopa_lesson_4_body),
        ScopaLesson(R.string.scopa_lesson_5_title, R.string.scopa_lesson_5_body),
        ScopaLesson(R.string.scopa_lesson_6_title, R.string.scopa_lesson_6_body),
    )

    val count: Int get() = lessons.size

    fun forLevel(level: Int): ScopaLesson = lessons[((level - 1) % lessons.size + lessons.size) % lessons.size]
}
