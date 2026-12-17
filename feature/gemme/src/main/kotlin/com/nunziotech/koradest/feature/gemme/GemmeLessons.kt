package com.nunziotech.koradest.feature.gemme

import androidx.annotation.StringRes

data class GemmeLesson(
    @StringRes val title: Int,
    @StringRes val body: Int,
)

object GemmeLessons {

    private val lessons = listOf(
        GemmeLesson(R.string.gemme_lesson_1_title, R.string.gemme_lesson_1_body),
        GemmeLesson(R.string.gemme_lesson_2_title, R.string.gemme_lesson_2_body),
        GemmeLesson(R.string.gemme_lesson_3_title, R.string.gemme_lesson_3_body),
        GemmeLesson(R.string.gemme_lesson_4_title, R.string.gemme_lesson_4_body),
        GemmeLesson(R.string.gemme_lesson_5_title, R.string.gemme_lesson_5_body),
        GemmeLesson(R.string.gemme_lesson_6_title, R.string.gemme_lesson_6_body),
        GemmeLesson(R.string.gemme_lesson_7_title, R.string.gemme_lesson_7_body),
        GemmeLesson(R.string.gemme_lesson_8_title, R.string.gemme_lesson_8_body),
    )

    val count: Int get() = lessons.size

    fun forLevel(level: Int): GemmeLesson = lessons[((level - 1) % lessons.size + lessons.size) % lessons.size]
}
