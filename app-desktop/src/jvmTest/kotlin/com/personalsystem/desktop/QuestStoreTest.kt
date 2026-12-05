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
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class QuestStoreTest {
    private val db = DesktopDatabase.inMemory()
    private fun newStore() = QuestStore(TaskRepository(db) { 1_000L }, ProgressRepository(db))

    private val practical = TaskLink.Timetable("courier-gxbiq", Part.PRACTICAL)
    private var now = 0L
    private fun timedStore() = QuestStore(TaskRepository(db) { now }, ProgressRepository(db), { now }) { ms -> Math.floorDiv(ms, DAY) }
    private val DAY = 24 * 60 * 60_000L
    private val MIN = 60_000L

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

    @Test
    fun startingAndPausingSavesASession() {
        val store = timedStore()
        val q = store.create("Fight", practical, 45, null, Priority.MEDIUM, Repeat.NONE, "")
        store.start(q.id)
        now = 18 * MIN
        store.pause(q.id)

        val saved = timedStore().quests.single()
        assertEquals(1, saved.countdown.sessions.size)
        assertEquals(27 * MIN, saved.countdown.remaining(now))
        assertNull(store.running)
    }

    @Test
    fun onlyOneQuestRunsAtATime() {
        val store = timedStore()
        val a = store.create("A", practical, 45, null, Priority.MEDIUM, Repeat.NONE, "")
        val b = store.create("B", TaskLink.Standalone, 15, null, Priority.MEDIUM, Repeat.NONE, "")
        store.start(a.id)
        now = 5 * MIN
        store.start(b.id)

        assertEquals(b.id, store.running?.id)
        assertEquals(40 * MIN, store.quests.first { it.id == a.id }.countdown.remaining(now))
    }

    @Test
    fun reachingZeroCompletesTheQuestAndPaysTheLoot() {
        val store = timedStore()
        val q = store.create("Fight", practical, 45, null, Priority.MEDIUM, Repeat.NONE, "")
        store.start(q.id)
        now = 44 * MIN
        store.tick()
        assertNull(store.completion)

        now = 45 * MIN
        store.tick()
        val done = assertNotNull(store.completion)
        assertEquals(45, done.reward.minutes)
        assertEquals(0, done.xpBefore)
        assertEquals(45, done.xpAfter)
        assertEquals(45, store.progress.minutesFor("courier-gxbiq", Part.PRACTICAL))
        assertNull(store.running)
    }

    @Test
    fun deletingASessionPutsItsTimeBack() {
        val store = timedStore()
        val q = store.create("Fight", practical, 45, null, Priority.MEDIUM, Repeat.NONE, "")
        store.start(q.id)
        now = 20 * MIN
        store.pause(q.id)
        store.deleteSession(q.id, store.quests.single().countdown.sessions.single().id)

        assertEquals(45 * MIN, store.quests.single().countdown.remaining(now))
    }

    @Test
    fun aQuestThatHitZeroWhileTheAppWasClosedFinishesOnNextRun() {
        val q = timedStore().run {
            create("Fight", practical, 45, null, Priority.MEDIUM, Repeat.NONE, "").also { start(it.id) }
        }
        now = 3 * 60 * MIN // the app was closed for three hours
        val reopened = timedStore()
        reopened.tick()

        val saved = reopened.quests.single { it.id == q.id }
        assertTrue(saved.isDone)
        assertEquals(45 * MIN, saved.countdown.finishedAt)
    }

    @Test
    fun crossing200XpIsALevelUp() {
        val store = timedStore()
        val big = store.create("Big", TaskLink.Standalone, 199, null, Priority.MEDIUM, Repeat.NONE, "")
        store.start(big.id); now += 199 * MIN; store.tick()
        assertEquals(false, store.completion?.leveledUp)

        val last = store.create("Last", TaskLink.Standalone, 1, null, Priority.MEDIUM, Repeat.NONE, "")
        store.start(last.id); now += 1 * MIN; store.tick()
        val done = assertNotNull(store.completion)
        assertTrue(done.leveledUp)
        assertEquals(1, done.levelBefore)
        assertEquals(2, done.levelAfter)
    }

    @Test
    fun theStreakCountsDaysWithAFinishedQuest() {
        val store = timedStore()
        fun finishOne() {
            val q = store.create("Q", TaskLink.Standalone, 1, null, Priority.MEDIUM, Repeat.NONE, "")
            store.start(q.id); now += MIN; store.tick()
        }
        finishOne()                 // day 0
        now = DAY + 1_000; finishOne() // day 1
        assertEquals(2, store.streakDays)

        now = 3 * DAY + 1_000       // day 3, nothing done on day 2
        assertEquals(0, timedStore().streakDays)
    }
}