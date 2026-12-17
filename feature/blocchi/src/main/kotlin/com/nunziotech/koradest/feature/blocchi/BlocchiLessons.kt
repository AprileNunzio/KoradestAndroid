package com.nunziotech.koradest.feature.blocchi

import androidx.annotation.StringRes

data class BlocchiLesson(
    @StringRes val title: Int,
    @StringRes val body: Int,
)

object BlocchiLessons {

    private val lessons = listOf(
        BlocchiLesson(R.string.blocchi_lesson_1_title, R.string.blocchi_lesson_1_body),
        BlocchiLesson(R.string.blocchi_lesson_2_title, R.string.blocchi_lesson_2_body),
        BlocchiLesson(R.string.blocchi_lesson_3_title, R.string.blocchi_lesson_3_body),
        BlocchiLesson(R.string.blocchi_lesson_4_title, R.string.blocchi_lesson_4_body),
        BlocchiLesson(R.string.blocchi_lesson_5_title, R.string.blocchi_lesson_5_body),
        BlocchiLesson(R.string.blocchi_lesson_6_title, R.string.blocchi_lesson_6_body),
        BlocchiLesson(R.string.blocchi_lesson_7_title, R.string.blocchi_lesson_7_body),
        BlocchiLesson(R.string.blocchi_lesson_8_title, R.string.blocchi_lesson_8_body),
    )

    val count: Int get() = lessons.size

    fun forLevel(level: Int): BlocchiLesson = lessons[((level - 2) % lessons.size + lessons.size) % lessons.size]
}
