package com.personalsystem.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CampaignMapTest {
    private val hours = mapOf(Part.THEORY to 3, Part.PRACTICAL to 5, Part.RESEARCH to 2)
    private val t = Timetable(
        id = "t", title = "T", subtitle = "", phases = emptyList(),
        weeks = listOf(Week("2026-12-07", "p", "One", "", hours), Week("2026-12-14", "p", "Two", "", hours)),
    )

    @Test
    fun beforeTheFirstWeekThereIsNoCurrentWeek() {
        assertNull(CampaignMap.currentWeek(t, Dates.fromCivil(2026, 12, 5)))
    }

    @Test
    fun eachWeekRunsSevenDaysFromItsStart() {
        assertEquals(0, CampaignMap.currentWeek(t, Dates.fromCivil(2026, 12, 7)))
        assertEquals(0, CampaignMap.currentWeek(t, Dates.fromCivil(2026, 12, 13)))
        assertEquals(1, CampaignMap.currentWeek(t, Dates.fromCivil(2026, 12, 14)))
    }

    @Test
    fun afterTheLastWeekThereIsNoCurrentWeek() {
        assertNull(CampaignMap.currentWeek(t, Dates.fromCivil(2026, 12, 21)))
    }

    @Test
    fun thePhaseFilterKeepsOnlyThatPhasesStages() {
        assertEquals(listOf(0, 1), CampaignMap.visibleStages(t, null))
        assertEquals(listOf(0, 1), CampaignMap.visibleStages(t, "p"))
        assertEquals(emptyList(), CampaignMap.visibleStages(t, "other"))
    }
}