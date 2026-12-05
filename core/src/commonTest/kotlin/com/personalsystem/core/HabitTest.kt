package com.personalsystem.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HabitTest {
    @Test
    fun aDailyHabitCountsWithOneCheckIn() {
        val h = Habit("read", "Read", Frequency.Daily).checkIn(10)
        assertTrue(h.isDayComplete(10))
    }

    @Test
    fun anHourlyHabitNeedsEveryHour() {
        var h = Habit("water", "Water", Frequency.Hourly(8, 20))
        assertEquals(13, h.requiredPerDay)
        for (hour in 8..19) h = h.checkIn(10, hour)
        assertFalse(h.isDayComplete(10))
        h = h.checkIn(10, 20)
        assertTrue(h.isDayComplete(10))
    }

    @Test
    fun hoursOutsideTheWindowAreRefused() {
        assertFailsWith<IllegalArgumentException> { Habit("w", "W", Frequency.Hourly(8, 20)).checkIn(1, 7) }
    }

    @Test
    fun theStreakRunsToYesterdayUntilTodayIsComplete() {
        var h = Habit("read", "Read", Frequency.Daily)
        for (day in 5L..9L) h = h.checkIn(day)
        assertEquals(5, h.streak(today = 10))
        assertEquals(6, h.checkIn(10).streak(today = 10))
    }

    @Test
    fun aMissedDayRestartsTheStreak() {
        var h = Habit("read", "Read", Frequency.Daily)
        for (day in listOf(1L, 2L, 4L, 5L)) h = h.checkIn(day)
        assertEquals(2, h.streak(today = 6))
    }
}
