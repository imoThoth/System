package com.personalsystem.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TimetableTest {
    @Test
    fun theStatusButtonCyclesThroughThreeStates() {
        assertEquals(PartStatus.IN_PROGRESS, PartStatus.TODO.next())
        assertEquals(PartStatus.DONE, PartStatus.IN_PROGRESS.next())
        assertEquals(PartStatus.TODO, PartStatus.DONE.next())
    }

    @Test
    fun aWeekIsDoneOnlyWhenAllThreePartsAreDone() {
        val almost = mapOf(Part.THEORY to PartStatus.DONE, Part.PRACTICAL to PartStatus.DONE, Part.RESEARCH to PartStatus.IN_PROGRESS)
        assertFalse(isWeekDone(almost))
        assertTrue(isWeekDone(almost + (Part.RESEARCH to PartStatus.DONE)))
    }
}
