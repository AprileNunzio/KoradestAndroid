package com.nunziotech.koradest.ui.genitori

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GenitoriReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val clock: Clock,
) {
    private val alarms: AlarmManager?
        get() = context.getSystemService(AlarmManager::class.java)

    fun scheduleMilestones(milestones: List<ProcedureMilestone>) {
        cancelAll()
        val manager = alarms ?: return
        val nowMillis = clock.millis()
        val morning = LocalTime.of(8, 30)

        var slot = 0
        milestones.forEach { milestone ->
            // Pianifica un promemoria 3 giorni prima e la mattina della scadenza
            val triggers = listOf(
                milestone.date.minusDays(3) to "Tra 3 giorni: ${milestone.title}",
                milestone.date to "Oggi: ${milestone.title}",
            )
            triggers.forEach { (date, title) ->
                if (slot >= MaxSlots) return
                val atMillis = date.atTime(morning).atZone(clock.zone).toInstant().toEpochMilli()
                if (atMillis > nowMillis) {
                    val intent = Intent(context, GenitoriReminderReceiver::class.java)
                        .setAction("${GenitoriReminderReceiver.Action}.$slot")
                        .putExtra(GenitoriReminderReceiver.ExtraTitle, title)
                        .putExtra(GenitoriReminderReceiver.ExtraDetail, milestone.detail)
                        .putExtra(GenitoriReminderReceiver.ExtraId, BaseNotificationId + slot)
                    val pending = PendingIntent.getBroadcast(
                        context,
                        RequestCodeBase + slot,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    )
                    runCatching {
                        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pending)
                    }
                    slot++
                }
            }
        }
    }

    fun cancelAll() {
        val manager = alarms ?: return
        repeat(MaxSlots) { slot ->
            val intent = Intent(context, GenitoriReminderReceiver::class.java)
                .setAction("${GenitoriReminderReceiver.Action}.$slot")
            val pending = PendingIntent.getBroadcast(
                context,
                RequestCodeBase + slot,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            runCatching { manager.cancel(pending) }
        }
    }

    private companion object {
        const val MaxSlots = 20
        const val RequestCodeBase = 9100
        const val BaseNotificationId = 9100
    }
}
