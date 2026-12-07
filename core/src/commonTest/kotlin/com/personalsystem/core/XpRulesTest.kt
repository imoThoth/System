package com.personalsystem.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class XpRulesTest {
    private val daily = Habit("read", "Read", Frequency.Daily)
    private val hourly = Habit("water", "Water", Frequency.Hourly(9, 11))

    @Test fun aDailyCheckInIsWorth10() =
        assertEquals(listOf(XpEvent("habit:read:5", 10)), XpRules.checkIn(daily, 5))

    @Test fun checkingInTwiceTheSameDayEarnsNothing() =
        assertTrue(XpRules.checkIn(daily.checkIn(5), 5).isEmpty())

    @Test fun anHourlyCheckInIsWorth2() =
        assertEquals(listOf(XpEvent("habit:water:5:9", 2)), XpRules.checkIn(hourly, 5, 9))

    @Test fun theSeventhDayInARowAddsTheStreakBonus() {
        val sixDays = (1L..6L).fold(daily) { h, d -> h.checkIn(d) }
        val events = XpRules.checkIn(sixDays, 7)
        assertEquals(listOf(10L, 25L), events.map { it.xp })
        assertEquals("streak:read:7", events[1].key)
    }

    @Test fun anHourlyStreakBonusComesOnlyWithTheLastHourOfTheDay() {
        val sixDays = (1L..6L).fold(hourly) { h, d -> h.checkIn(d, 9).checkIn(d, 10).checkIn(d, 11) }
        val twoHours = sixDays.checkIn(7, 9).checkIn(7, 10)
        assertEquals(1, XpRules.checkIn(sixDays, 7, 9).size)
        assertEquals(listOf(2L, 25L), XpRules.checkIn(twoHours, 7, 11).map { it.xp })
    }

    @Test fun undoRemovesTheCheckInAndThatDaysBonus() =
        assertEquals(listOf("habit:read:7", "streak:read:7"), XpRules.undoKeys(daily, 7))

    @Test fun stepsAndCampaignsHaveTheirOwnKeys() {
        assertEquals(XpEvent("step:book1:2", 25), XpRules.stepDone("book1", 2))
        assertEquals(XpEvent("campaign:k:100", 200), XpRules.campaignComplete("k", 100))
    }

    @Test fun theTotalAddsEventsAndTakesOffLosses() {
        val progress = Progress(xp = 100)
        val total = XpRules.applyTo(progress, listOf(XpEvent("a", 10), XpEvent("b", 25)), listOf(XpEvent("lost:c:1", 50)))
        assertEquals(85L, total.xp)
    }

    @Test fun aLossIsOnlyWhatHasNotBeenLostBefore() {
        val progress = Progress(timetableMinutes = mapOf("c" to mapOf(Part.THEORY to 30L, Part.PRACTICAL to 20L)), xp = 50)
        assertEquals(XpEvent("lost:c:1", 50), XpRules.lossOnArchive(progress, "c", firstDay = 1, alreadyLost = 0))
        assertEquals(XpEvent("lost:c:9", 15), XpRules.lossOnArchive(progress, "c", firstDay = 9, alreadyLost = 35))
        assertEquals(null, XpRules.lossOnArchive(progress, "c", firstDay = 9, alreadyLost = 50))
    }
}