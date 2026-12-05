package com.personalsystem.core

import kotlin.test.Test
import kotlin.test.assertEquals

class StreaksTest {
    @Test
    fun todayCountsOnceItHasSomething() {
        assertEquals(3, Streaks.current(setOf(8, 9, 10), today = 10))
        assertEquals(2, Streaks.current(setOf(8, 9), today = 10)) // nothing yet today: still 2
    }

    @Test
    fun aMissedDayEndsTheStreak() {
        assertEquals(0, Streaks.current(setOf(5, 6), today = 10))
        assertEquals(1, Streaks.current(setOf(5, 6, 10), today = 10))
    }
}