package com.nunziotech.koradest.core.games

data class GameSettings(
    val remindersEnabled: Boolean = false,
    val reminderHour: Int = DefaultReminderHour,
    val reminderMinute: Int = DefaultReminderMinute,
    val reducedEffects: Boolean = false,
) {
    companion object {
        const val DefaultReminderHour = 18
        const val DefaultReminderMinute = 30
    }
}
