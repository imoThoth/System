package com.personalsystem.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class QuestDraftTest {
    private val base = QuestDraft(name = "Write the GLOSSARY.md terms")

    private fun problem(d: QuestDraft) = assertIs<QuestDraft.Result.Problem>(d.check()).message

    @Test
    fun aSideQuestNeedsOnlyANameAndALength() {
        val ready = assertIs<QuestDraft.Result.Ready>(base.check())
        assertEquals(TaskLink.Standalone, ready.link)
        assertEquals(25, ready.minutes)
    }

    @Test
    fun aCampaignQuestNeedsACampaignAndAPart() {
        val campaign = base.copy(linkKind = QuestDraft.LinkKind.TIMETABLE)
        assertEquals("Pick a campaign.", problem(campaign))
        assertEquals("Pick Theory, Practical or Research.", problem(campaign.copy(timetableId = "courier-gxbiq")))

        val ready = assertIs<QuestDraft.Result.Ready>(campaign.copy(timetableId = "courier-gxbiq", part = Part.PRACTICAL, minutesText = "45").check())
        assertEquals(TaskLink.Timetable("courier-gxbiq", Part.PRACTICAL), ready.link)
        assertEquals(45, ready.minutes)
    }

    @Test
    fun badInputIsExplained() {
        assertEquals("Give the quest a name.", problem(base.copy(name = "  ")))
        assertEquals("The countdown must be between 1 and 600 minutes.", problem(base.copy(minutesText = "0")))
        assertEquals("The countdown must be between 1 and 600 minutes.", problem(base.copy(minutesText = "ten")))
        assertEquals("Write the due date as YYYY-MM-DD, for example 2026-12-07.", problem(base.copy(dueText = "next week")))
    }
}