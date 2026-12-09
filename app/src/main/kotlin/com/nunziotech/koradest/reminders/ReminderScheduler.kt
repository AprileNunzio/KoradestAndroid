package com.nunziotech.koradest.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.nunziotech.koradest.core.domain.calc.Reminder
import com.nunziotech.koradest.core.domain.calc.Reminders
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import javax.inject.Inject

class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val clock: Clock,
) {
    private val alarms: AlarmManager?
        get() = context.getSystemService(AlarmManager::class.java)

    fun replace(reminders: List<Reminder>) {
        cancelAll()
        val manager = alarms ?: return
        val nowMillis = clock.millis()
        reminders.take(Reminders.Maximum).forEachIndexed { slot, reminder ->
            val at = reminder.at.atZone(clock.zone).toInstant().toEpochMilli()
            if (at <= nowMillis) return@forEachIndexed
            val intent = intent(slot).putExtra(ReminderReceiver.ExtraKind, reminder.kind.name)
            runCatching {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending(slot, intent))
            }
        }
    }

    fun cancelAll() {
        val manager = alarms ?: return
        repeat(Reminders.Maximum) { slot ->
            runCatching { manager.cancel(pending(slot, intent(slot))) }
        }
    }

    private fun intent(slot: Int): Intent = Intent(context, ReminderReceiver::class.java)
        .setAction("${ReminderReceiver.Action}.$slot")

    private fun pending(slot: Int, intent: Intent): PendingIntent = PendingIntent.getBroadcast(
        context, slot, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}
