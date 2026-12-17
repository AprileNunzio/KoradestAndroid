package com.nunziotech.koradest.games

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.nunziotech.koradest.core.games.GameSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GameReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val clock: Clock,
) {
    private val alarms: AlarmManager?
        get() = context.getSystemService(AlarmManager::class.java)

    fun apply(settings: GameSettings) {
        if (settings.remindersEnabled) schedule(settings) else cancel()
    }

    fun schedule(settings: GameSettings) {
        val manager = alarms ?: return
        val next = nextReminderTime(ZonedDateTime.now(clock), settings.reminderHour, settings.reminderMinute)
        runCatching {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.toInstant().toEpochMilli(), pending())
        }
    }

    fun cancel() {
        runCatching { alarms?.cancel(pending()) }
    }

    private fun pending(): PendingIntent = PendingIntent.getBroadcast(
        context,
        RequestCode,
        Intent(context, GameReminderReceiver::class.java).setAction(GameReminderReceiver.Action),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private companion object {
        const val RequestCode = 9140
    }
}
