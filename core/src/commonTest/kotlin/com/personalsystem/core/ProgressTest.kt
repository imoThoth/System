package com.personalsystem.core

import kotlin.test.Test
import kotlin.test.assertEquals

class ProgressTest {
    @Test
    fun timetableTimeGoesToTheWholeTimetablesPartTotal() {
        val p = Progress()
            .add(Reward(TaskLink.Timetable("courier", Part.PRACTICAL), 45))
            .add(Reward(TaskLink.Timetable("courier", Part.PRACTICAL), 30))
        assertEquals(75, p.minutesFor("courier", Part.PRACTICAL))
        assertEquals(0, p.minutesFor("courier", Part.THEORY))
    }

    @Test
    fun everyFinishedMinuteIsOneXpIncludingSideQuests() {
        val p = Progress()
            .add(Reward(TaskLink.Standalone, 15))
            .add(Reward(TaskLink.SelfDevelopment("book"), 30))
        assertEquals(45, p.xp)
        assertEquals(30, p.selfDevelopmentMinutes["book"])
    }

    @Test
    fun levelsAreEvery100Xp() {
        assertEquals(1, Levels.level(0))
        assertEquals(4, Levels.level(455))
        assertEquals(45, Levels.xpToNextLevel(455))
        assertEquals(5, Levels.level(500))
    }
}
