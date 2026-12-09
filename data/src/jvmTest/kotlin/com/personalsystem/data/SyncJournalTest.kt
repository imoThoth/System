package com.personalsystem.data

import com.personalsystem.core.Part
import com.personalsystem.core.PartStatus
import com.personalsystem.core.XpEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** The sync bookkeeping: every change is marked for pushing, except changes being applied from a pull. */
class SyncJournalTest {
    private val db = DesktopDatabase.inMemory()
    private val sync = db.syncQueries
    private val progress = ProgressRepository(db)

    private fun dirty() = sync.dirty(100L).executeAsList().map { it.type to it.id }

    @Test
    fun aNewDatabaseHasItsOwnDeviceId() {
        val id = sync.stateValue("deviceId").executeAsOneOrNull()
        assertNotNull(id)
        assertEquals(16, id.length)
    }

    @Test
    fun changesAreMarkedForPushing() {
        progress.setPartStatus("courier-gxbiq", 2, Part.THEORY, PartStatus.DONE)
        progress.record(listOf(XpEvent("habit:read:5", 10)), at = 1)
        val marked = dirty()
        assertTrue("part.status" to "courier-gxbiq:2:THEORY" in marked)
        assertTrue("xp.event" to "habit:read:5" in marked)
    }

    @Test
    fun changesFromAPullAreNotPushedBack() {
        db.transaction {
            sync.startApplying()
            progress.awardBadges(listOf("streak-7"), at = 1)
            sync.stopApplying()
        }
        assertTrue(dirty().isEmpty())
    }

    @Test
    fun markCleanClearsOnlyWhatWasPushed() {
        progress.awardBadges(listOf("streak-7"), at = 1)
        val entry = sync.dirty(10L).executeAsList().single()
        sync.markClean(entry.type, entry.id, entry.updated_at)
        assertTrue(dirty().isEmpty())
    }
}