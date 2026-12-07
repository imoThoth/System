package com.personalsystem.desktop

import com.personalsystem.core.CampaignBuilder
import com.personalsystem.core.CampaignDraft
import com.personalsystem.core.CampaignSource
import com.personalsystem.core.CampaignState
import com.personalsystem.core.Part
import com.personalsystem.core.PartStatus
import com.personalsystem.core.WeekPlan
import com.personalsystem.data.CampaignRepository
import com.personalsystem.data.DesktopDatabase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CampaignStoreTest {
    private val week = WeekPlan(mapOf(Part.THEORY to 1, Part.PRACTICAL to 1, Part.RESEARCH to 1))
    private fun draft(start: Long) = CampaignDraft("Test", "", start, List(5) { week })

    private val shipped = CampaignSource { listOf(CampaignBuilder.build("a", draft(100)), CampaignBuilder.build("b", draft(100))) }
    private val repo = CampaignRepository(DesktopDatabase.inMemory())
    private val statuses = mutableMapOf<String, Map<Int, Map<Part, PartStatus>>>()
    private var day = 100L
    private var ids = 0

    private val store = CampaignStore(
        sources = listOf(shipped, repo),
        repo = repo,
        statusesOf = { statuses[it].orEmpty() },
        clearStatuses = { statuses.remove(it) },
        today = { day },
        newId = { "new-${ids++}" },
    )

    private fun finish(id: String) {
        statuses[id] = (0 until 5).associateWith { Part.entries.associateWith { PartStatus.DONE } }
    }

    @Test
    fun aCampaignPastItsDeadlineIsArchived() {
        day = 135
        store.refresh()
        assertEquals(listOf("a", "b"), store.archived.map { it.id })
        assertTrue(store.live.isEmpty())
    }

    @Test
    fun aFinishedCampaignIsCompletedAndStaysLive() {
        finish("a")
        store.refresh()
        day = 200
        store.refresh()
        assertEquals(listOf("a"), store.live.map { it.id })
        assertEquals(CampaignState.COMPLETED, store.stateOf(store.live.single()))
    }

    @Test
    fun bringingBackNeedsALaterCompletionThenRestartsFromToday() {
        day = 135
        store.refresh()                       // a and b archived on day 135
        assertFalse(store.canBringBack("a"))

        store.create(draft(140)).also { assertTrue(it.isEmpty()) }
        day = 150
        finish("new-0")
        store.refresh()                       // new-0 completed on day 150
        assertTrue(store.canBringBack("a"))

        statuses["a"] = mapOf(0 to mapOf(Part.THEORY to PartStatus.DONE))
        store.bringBack("a")
        val a = store.live.single { it.id == "a" }
        assertEquals(CampaignState.ACTIVE, store.stateOf(a))
        assertTrue(statuses["a"] == null)     // old statuses cleared
    }

    @Test
    fun aBadDraftIsRefusedWithItsProblems() {
        assertEquals(1, store.create(draft(100).copy(title = "")).size)
        assertEquals(2, store.live.size)
    }

    @Test
    fun completingAndArchivingAreReportedWithTheirFirstDay() {
        val seen = mutableListOf<String>()
        val s = CampaignStore(
            sources = listOf(shipped), repo = repo,
            statusesOf = { statuses[it].orEmpty() }, clearStatuses = { statuses.remove(it) },
            today = { day },
            onCompleted = { id, first -> seen += "done:$id:$first" },
            onArchived = { id, first -> seen += "lost:$id:$first" },
        )
        finish("a")
        day = 135
        s.refresh()
        assertEquals(listOf("done:a:100", "lost:b:100"), seen)
    }
}