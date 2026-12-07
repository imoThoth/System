package com.personalsystem.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PlayerTest {
    @Test fun ranksFollowTheLevel() {
        assertEquals("Learner", Ranks.title(1))
        assertEquals("Learner", Ranks.title(4))
        assertEquals("Apprentice", Ranks.title(5))
        assertEquals("Legend", Ranks.title(80))
        assertEquals(10L to "Adept", Ranks.next(7))
        assertNull(Ranks.next(50))
    }

    @Test fun theLongestStreakIsTheLongestRun() {
        assertEquals(0, Badges.longestStreak(emptySet()))
        assertEquals(3, Badges.longestStreak(setOf(1, 2, 3, 7, 8)))
    }

    @Test fun badgesComeWithTheLongestStreak() {
        val sevenDays = (10L..16L).toSet()
        assertEquals(listOf("streak-7"), Badges.earnedBy(sevenDays).map { it.id })
        assertEquals(listOf("streak-7", "streak-30"), Badges.earnedBy((1L..30L).toSet()).map { it.id })
    }

    @Test fun logLabelsReadLikeSentences() {
        val titles = mapOf("w" to "Water", "b" to "Atomic Habits", "k" to "Kotlin", "t1" to "Outbox")
        assertEquals("Quest: Outbox", XpLog.label("quest:t1", titles))
        assertEquals("Check-in: Water at 14:00", XpLog.label("habit:w:5:14", titles))
        assertEquals("Check-in: Water", XpLog.label("habit:w:5", titles))
        assertEquals("Streak bonus: Water", XpLog.label("streak:w:5", titles))
        assertEquals("Atomic Habits: step 3 done", XpLog.label("step:b:2", titles))
        assertEquals("Campaign complete: Kotlin", XpLog.label("campaign:k:100", titles))
        assertEquals("Campaign missed: Kotlin", XpLog.label("lost:k:100", titles))
    }
}