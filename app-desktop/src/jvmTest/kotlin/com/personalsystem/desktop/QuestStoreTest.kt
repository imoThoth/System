package com.personalsystem.desktop

import com.personalsystem.core.Part
import com.personalsystem.core.Priority
import com.personalsystem.core.Repeat
import com.personalsystem.core.TaskLink
import com.personalsystem.data.DesktopDatabase
import com.personalsystem.data.ProgressRepository
import com.personalsystem.data.TaskRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class QuestStoreTest {
    private val db = DesktopDatabase.inMemory()
    private fun newStore() = QuestStore(TaskRepository(db) { 1_000L }, ProgressRepository(db))

    private val practical = TaskLink.Timetable("courier-gxbiq", Part.PRACTICAL)

    @Test
    fun aCreatedQuestIsStoredAndListed() {
        val store = newStore()
        val quest = store.create("Shipment state transitions", practical, 45, 20_794, Priority.HIGH, Repeat.NONE, "")

        assertEquals(listOf(quest), store.quests)
        assertEquals(listOf(quest), newStore().quests) // a fresh store reads the same from the database
    }

    @Test
    fun editingDetailsKeepsTheLinkAndCountdown() {
        val store = newStore()
        val quest = store.create("Old name", practical, 45, null, Priority.LOW, Repeat.NONE, "")

        store.updateDetails(quest.copy(name = "New name", priority = Priority.HIGH, repeat = Repeat.WEEKLY, notes = "Notes"))

        val saved = newStore().quests.single()
        assertEquals("New name", saved.name)
        assertEquals(Priority.HIGH, saved.priority)
        assertEquals(Repeat.WEEKLY, saved.repeat)
        assertEquals(practical, saved.link)
        assertEquals(45 * 60_000, saved.countdown.lengthMillis)
    }

    @Test
    fun deletingAQuestRemovesIt() {
        val store = newStore()
        val quest = store.create("Plan next week", TaskLink.Standalone, 15, null, Priority.LOW, Repeat.NONE, "")
        store.delete(quest.id)

        assertTrue(store.quests.isEmpty())
        assertTrue(newStore().quests.isEmpty())
    }
}