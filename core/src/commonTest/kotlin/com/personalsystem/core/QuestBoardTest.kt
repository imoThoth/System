package com.personalsystem.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class QuestBoardTest {
    @Test
    fun datesConvertBothWays() {
        assertEquals(20_794, Dates.fromCivil(2026, 12, 7))
        assertEquals(CivilDate(2026, 12, 7), Dates.toCivil(20_794))
        assertEquals(CivilDate(2024, 2, 29), Dates.toCivil(19_782))
        assertEquals("Mon 7 Dec", Dates.short(20_794))
        assertEquals("Thu 1 Jan", Dates.short(0))
    }

    @Test
    fun isoDatesRoundTripAndBadDatesAreRefused() {
        assertEquals("2026-12-07", Dates.iso(20_794))
        assertEquals(20_794, Dates.parseIso(" 2026-12-07 "))
        assertNull(Dates.parseIso("2026-02-30"))
        assertNull(Dates.parseIso("7 Dec"))
    }

    @Test
    fun theWeekStartsOnMonday() {
        // Saturday 5 Dec 2026 is in the week that started Monday 30 Nov.
        assertEquals(Dates.fromCivil(2026, 11, 30), Dates.weekStart(20_792))
    }

    private val sat5Dec = 20_792L
    private fun quest(id: String, due: Long?, priority: Priority = Priority.MEDIUM) =
        Task.create(id, id, TaskLink.Standalone, minutes = 15, dueEpochDay = due, priority = priority)

    @Test
    fun openQuestsAreSoonestFirstThenHighestPriority() {
        val board = QuestBoard.show(
            listOf(quest("later", 20_800), quest("none", null), quest("soonLow", 20_794, Priority.LOW), quest("soonHigh", 20_794, Priority.HIGH)),
            QuestView.ALL_OPEN, sat5Dec,
        )
        assertEquals(listOf("soonHigh", "soonLow", "later", "none"), board.map { it.id })
    }

    @Test
    fun dueThisWeekIncludesOverdueButNotNextWeek() {
        val board = QuestBoard.show(
            listOf(quest("overdue", 20_780), quest("sunday", 20_793), quest("nextMonday", 20_794), quest("none", null)),
            QuestView.DUE_THIS_WEEK, sat5Dec,
        )
        assertEquals(listOf("overdue", "sunday"), board.map { it.id })
    }

    @Test
    fun completedQuestsOnlyShowInCompleted() {
        val (done, _) = quest("done", null).start("s", 0).tick(15 * 60_000)
        val all = listOf(done, quest("open", null))
        assertEquals(listOf("open"), QuestBoard.show(all, QuestView.ALL_OPEN, sat5Dec).map { it.id })
        assertEquals(listOf("done"), QuestBoard.show(all, QuestView.COMPLETED, sat5Dec).map { it.id })
    }
}