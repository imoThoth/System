package com.personalsystem.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CampaignRulesTest {
    private val first = 100L

    @Test fun deadlineIsFiveWeeksAfterTheFirstDay() =
        assertEquals(135L, CampaignRules.deadline(first))

    @Test fun notStartedBeforeTheFirstDay() =
        assertEquals(CampaignState.NOT_STARTED, CampaignRules.state(first, complete = false, today = 99))

    @Test fun activeFromTheFirstDayToTheLastDay() {
        assertEquals(CampaignState.ACTIVE, CampaignRules.state(first, false, 100))
        assertEquals(CampaignState.ACTIVE, CampaignRules.state(first, false, 134))
    }

    @Test fun failsOnTheDeadlineIfNotComplete() =
        assertEquals(CampaignState.FAILED, CampaignRules.state(first, false, 135))

    @Test fun completeWins() =
        assertEquals(CampaignState.COMPLETED, CampaignRules.state(first, true, 140))

    @Test fun templateHasFiveWeeks() =
        assertEquals(CampaignRules.WEEKS, CampaignTemplate.stages.size)

    @Test fun bringBackNeedsACompletionAfterTheArchive() {
        assertFalse(CampaignRules.canBringBack(archivedOn = 135, completedOn = emptyList()))
        assertFalse(CampaignRules.canBringBack(135, listOf(120)))
        assertTrue(CampaignRules.canBringBack(135, listOf(120, 150)))
    }
}