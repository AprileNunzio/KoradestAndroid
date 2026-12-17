package com.nunziotech.koradest.core.games

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

@Singleton
class GameSettingsRepository @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<GameSettings> = _settings.asStateFlow()

    fun setRemindersEnabled(enabled: Boolean) {
        edit { putBoolean(KeyReminders, enabled) }
        _settings.update { it.copy(remindersEnabled = enabled) }
    }

    fun setReminderTime(hour: Int, minute: Int) {
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        edit { putInt(KeyHour, safeHour).putInt(KeyMinute, safeMinute) }
        _settings.update { it.copy(reminderHour = safeHour, reminderMinute = safeMinute) }
    }

    fun setReducedEffects(enabled: Boolean) {
        edit { putBoolean(KeyReduced, enabled) }
        _settings.update { it.copy(reducedEffects = enabled) }
    }

    private inline fun edit(block: SharedPreferences.Editor.() -> Unit) {
        prefs.edit().apply {
            block()
            apply()
        }
    }

    private fun load(): GameSettings = GameSettings(
        remindersEnabled = prefs.getBoolean(KeyReminders, false),
        reminderHour = prefs.getInt(KeyHour, GameSettings.DefaultReminderHour).coerceIn(0, 23),
        reminderMinute = prefs.getInt(KeyMinute, GameSettings.DefaultReminderMinute).coerceIn(0, 59),
        reducedEffects = prefs.getBoolean(KeyReduced, false),
    )

    private companion object {
        const val PrefsName = "koradest_games_settings"
        const val KeyReminders = "reminders_enabled"
        const val KeyHour = "reminder_hour"
        const val KeyMinute = "reminder_minute"
        const val KeyReduced = "reduced_effects"
    }
}
