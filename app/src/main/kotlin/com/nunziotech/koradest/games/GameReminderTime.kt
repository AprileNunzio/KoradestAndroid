package com.nunziotech.koradest.games

import java.time.ZonedDateTime

internal fun nextReminderTime(now: ZonedDateTime, hour: Int, minute: Int): ZonedDateTime {
    val today = now.withHour(hour.coerceIn(0, 23)).withMinute(minute.coerceIn(0, 59)).withSecond(0).withNano(0)
    return if (today.isAfter(now)) today else today.plusDays(1)
}
