package com.personalsystem.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CampaignBuilderTest {
    private val week = WeekPlan(mapOf(Part.THEORY to 3, Part.PRACTICAL to 4, Part.RESEARCH to 1))
    private val draft = CampaignDraft("Kotlin", "Coroutines in 5 weeks", startDay = 0, weeks = List(5) { week })

    @Test fun buildsFiveWeeksASevenDaysApart() {
        val t = CampaignBuilder.build("k", draft)
        assertEquals(5, t.weeks.size)
        assertEquals("1970-01-01", t.weeks[0].start)
        assertEquals("1970-01-08", t.weeks[1].start)
        assertEquals("Create Your Personal Roadmap", t.weeks[0].title)
        assertEquals(40, t.plannedHoursTotal)
    }

    @Test fun notesGoUnderTheTemplateText() {
        val t = CampaignBuilder.build("k", draft.copy(weeks = List(5) { week.copy(notes = "Read chapter 1") }))
        assertTrue(t.weeks[0].context.endsWith("\nRead chapter 1"))
    }

    @Test fun draftProblems() {
        assertTrue(draft.problems().isEmpty())
        assertEquals(1, draft.copy(title = " ").problems().size)
        assertEquals(1, draft.copy(weeks = List(4) { week }).problems().size)
    }

    @Test fun startingOnMovesEveryWeek() {
        val moved = CampaignBuilder.startingOn(CampaignBuilder.build("k", draft), 7)
        assertEquals("1970-01-08", moved.weeks[0].start)
        assertEquals("1970-02-05", moved.weeks[4].start)
    }
}