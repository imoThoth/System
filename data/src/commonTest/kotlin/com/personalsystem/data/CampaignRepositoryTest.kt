package com.personalsystem.data

import com.personalsystem.core.CampaignDraft
import com.personalsystem.core.Part
import com.personalsystem.core.WeekPlan
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CampaignRepositoryTest {
    private val db = DesktopDatabase.inMemory()
    private val campaigns = CampaignRepository(db)

    private val week = WeekPlan(mapOf(Part.THEORY to 3, Part.PRACTICAL to 4, Part.RESEARCH to 1), notes = "Read chapter 1")
    private val draft = CampaignDraft("Kotlin", "Coroutines in 5 weeks", startDay = 20_430, weeks = List(5) { week })

    @Test
    fun aCampaignComesBackAsATimetable() {
        campaigns.create("k", draft)
        val t = campaigns.campaigns().single()
        assertEquals("Kotlin", t.title)
        assertEquals(5, t.weeks.size)
        assertEquals(4, t.weeks[2].hours[Part.PRACTICAL])
        assertTrue(t.weeks[0].context.endsWith("Read chapter 1"))
        assertEquals(40, t.plannedHoursTotal)
    }

    @Test
    fun aBadDraftSavesNothing() {
        assertFailsWith<IllegalArgumentException> { campaigns.create("k", draft.copy(title = "")) }
        assertTrue(campaigns.campaigns().isEmpty())
    }

    @Test
    fun theSameIdCannotBeUsedTwice() {
        campaigns.create("k", draft)
        assertFails { campaigns.create("k", draft) }
    }

    @Test
    fun runStateWorksForAnyCampaignIdShippedOrNot() {
        campaigns.archive("courier", day = 100)
        assertEquals(100L, campaigns.runs()["courier"]?.archivedOn)

        campaigns.complete("kotlin", day = 120)
        campaigns.restart("courier", startDay = 130)

        val courier = campaigns.runs()["courier"]!!
        assertNull(courier.archivedOn)
        assertEquals(130L, courier.startDay)
        assertEquals(120L, campaigns.runs()["kotlin"]?.completedOn)
    }

    @Test
    fun reviewTicksAreSavedAndClearedOnRestart() {
        campaigns.setReview("courier", 3, true)
        campaigns.setReview("courier", 7, true)
        campaigns.setReview("courier", 7, false)
        assertEquals(setOf(3), campaigns.reviewChecks("courier"))

        campaigns.restart("courier", startDay = 200)
        assertTrue(campaigns.reviewChecks("courier").isEmpty())
    }
}