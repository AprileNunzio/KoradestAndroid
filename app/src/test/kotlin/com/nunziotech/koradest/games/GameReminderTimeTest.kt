package com.nunziotech.koradest.games

import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class GameReminderTimeTest {

    private val zone = ZoneId.of("Europe/Rome")

    @Test
    fun scheduleTodayWhenTimeIsStillAhead() {
        val now = ZonedDateTime.of(2026, 12, 17, 10, 0, 0, 0, zone)
        assertEquals(ZonedDateTime.of(2026, 12, 17, 18, 30, 0, 0, zone), nextReminderTime(now, 18, 30))
    }

    @Test
    fun scheduleTomorrowWhenTimeAlreadyPassed() {
        val now = ZonedDateTime.of(2026, 12, 17, 19, 0, 0, 0, zone)
        assertEquals(ZonedDateTime.of(2026, 12, 18, 18, 30, 0, 0, zone), nextReminderTime(now, 18, 30))
    }

    @Test
    fun exactlyNowMovesToTomorrow() {
        val now = ZonedDateTime.of(2026, 12, 17, 18, 30, 0, 0, zone)
        assertEquals(ZonedDateTime.of(2026, 12, 18, 18, 30, 0, 0, zone), nextReminderTime(now, 18, 30))
    }
}
