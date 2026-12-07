package com.personalsystem.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RemindersTest {
    private val water = SelfDevItem("w", "habits", "Water", frequency = Frequency.Hourly(9, 17))
    private val read = SelfDevItem("r", "habits", "Read", frequency = Frequency.Daily)
    private val book = SelfDevItem("b", "books", "Atomic Habits", steps = listOf(Step("One")))

    private fun keys(checkIns: Map<String, Map<Long, Set<Int>>> = emptyMap(), hour: Int, minute: Int) =
        Reminders.due(listOf(water, read, book), checkIns, day = 5, hour = hour, minute = minute).map { it.key }

    @Test fun anHourlyHabitIsRemindedAtTheStartOfTheHour() =
        assertEquals(listOf("hour:w:5:14"), keys(hour = 14, minute = 0))

    @Test fun thenALastCallAt50() =
        assertEquals(listOf("last:w:5:14"), keys(hour = 14, minute = 52))

    @Test fun nothingOnceTheHourIsCheckedIn() =
        assertTrue(keys(mapOf("w" to mapOf(5L to setOf(14))), hour = 14, minute = 52).isEmpty())

    @Test fun nothingOutsideTheWindow() =
        assertTrue(keys(hour = 18, minute = 0).isEmpty())

    @Test fun aDailyHabitIsRemindedFrom20() {
        assertTrue(keys(hour = 19, minute = 59).none { it.startsWith("daily") })
        assertEquals(listOf("daily:r:5"), keys(mapOf("w" to mapOf(5L to (9..17).toSet())), hour = 20, minute = 0))
    }
}