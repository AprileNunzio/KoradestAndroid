package com.nunziotech.koradest.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DailyPaymentCheckScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val clock: Clock,
) {
    private val alarms: AlarmManager
        get() = context.getSystemService(AlarmManager::class.java)

    fun scheduleNext() {
        val now = ZonedDateTime.now(clock)
        val todayRun = ZonedDateTime.of(LocalDate.now(clock), CheckTime, clock.zone)
        val nextRun = if (now.isBefore(todayRun)) todayRun else todayRun.plusDays(1)
        alarms.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            nextRun.toInstant().toEpochMilli(),
            pendingIntent(),
        )
    }

    fun cancel() {
        alarms.cancel(pendingIntent())
    }

    private fun pendingIntent(): PendingIntent = PendingIntent.getBroadcast(
        context,
        RequestCode,
        Intent(context, DailyPaymentCheckReceiver::class.java).setAction(DailyPaymentCheckReceiver.ActionDailyCheck),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private companion object {
        val CheckTime: LocalTime = LocalTime.of(9, 30)
        const val RequestCode = 9030
    }
}
