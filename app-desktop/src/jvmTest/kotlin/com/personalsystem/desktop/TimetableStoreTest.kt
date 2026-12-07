package com.personalsystem.desktop

import com.personalsystem.core.Part
import com.personalsystem.core.PartStatus
import com.personalsystem.core.isWeekDone
import com.personalsystem.data.DesktopDatabase
import com.personalsystem.data.ProgressRepository
import com.personalsystem.timetables.courier.Courier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TimetableStoreTest {
    private val db = DesktopDatabase.inMemory()
    private val courier = Courier.timetable
    private fun newStore() = TimetableStore(ProgressRepository(db)) { listOf(courier) }

    @Test
    fun aPartCyclesThroughItsStatusesAndIsSaved() {
        val store = newStore()
        assertEquals(PartStatus.TODO, store.statusOf(courier.id, 0, Part.THEORY))

        store.cycle(courier.id, 0, Part.THEORY)
        assertEquals(PartStatus.IN_PROGRESS, store.statusOf(courier.id, 0, Part.THEORY))
        assertEquals(PartStatus.IN_PROGRESS, newStore().statusOf(courier.id, 0, Part.THEORY))

        store.cycle(courier.id, 0, Part.THEORY)
        store.cycle(courier.id, 0, Part.THEORY)
        assertEquals(PartStatus.TODO, store.statusOf(courier.id, 0, Part.THEORY))
    }

    @Test
    fun aStageIsClearedOnlyWhenAllThreePartsAreDone() {
        val store = newStore()
        repeat(2) { store.cycle(courier.id, 0, Part.THEORY) }
        repeat(2) { store.cycle(courier.id, 0, Part.PRACTICAL) }
        assertFalse(isWeekDone(store.statuses[courier.id]?.get(0).orEmpty()))

        repeat(2) { store.cycle(courier.id, 0, Part.RESEARCH) }
        assertTrue(isWeekDone(store.statuses[courier.id]?.get(0).orEmpty()))
    }
}