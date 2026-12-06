package com.personalsystem.core

import kotlin.test.Test
import kotlin.test.assertEquals

class CampaignHoursTest {
    private val hours = mapOf(Part.THEORY to 3, Part.PRACTICAL to 5, Part.RESEARCH to 2)
    private val t = Timetable(
        id = "t", title = "T", subtitle = "", phases = emptyList(),
        weeks = listOf(Week("2026-12-07", "p", "One", "", hours), Week("2026-12-14", "p", "Two", "", hours)),
    )
    private val bothPracticalDone = mapOf(
        0 to mapOf(Part.PRACTICAL to PartStatus.DONE),
        1 to mapOf(Part.PRACTICAL to PartStatus.DONE, Part.THEORY to PartStatus.IN_PROGRESS),
    )

    @Test
    fun donePartsCountTheirPlannedHours() {
        assertEquals(600, CampaignHours.doneMinutes(t, Part.PRACTICAL, bothPracticalDone)) // 5 h + 5 h
        assertEquals(0, CampaignHours.doneMinutes(t, Part.THEORY, bothPracticalDone))     // in progress doesn't count
    }

    @Test
    fun thePartCountsTheLargerOfDoneAndQuestTime() {
        assertEquals(600, CampaignHours.partMinutes(t, Part.PRACTICAL, bothPracticalDone, questMinutes = 45))
        assertEquals(700, CampaignHours.partMinutes(t, Part.PRACTICAL, bothPracticalDone, questMinutes = 700))
        assertEquals(45, CampaignHours.partMinutes(t, Part.THEORY, bothPracticalDone, questMinutes = 45))
    }

    @Test
    fun theTotalAddsUpEveryPart() {
        val quests = mapOf(Part.THEORY to 45L, Part.RESEARCH to 0L, Part.PRACTICAL to 0L)
        assertEquals(645, CampaignHours.totalMinutes(t, bothPracticalDone) { quests.getValue(it) })
    }
}