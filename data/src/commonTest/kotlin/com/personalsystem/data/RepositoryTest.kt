package com.personalsystem.data

import com.personalsystem.core.Part
import com.personalsystem.core.PartStatus
import com.personalsystem.core.Priority
import com.personalsystem.core.Task
import com.personalsystem.core.TaskLink
import com.personalsystem.core.XpEvent
import com.personalsystem.data.db.Task as TaskRow
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val MIN = 60_000L

class RepositoryTest {
    private val db = DesktopDatabase.inMemory()
    private var now = 1_000L
    private val tasks = TaskRepository(db) { now }
    private val progress = ProgressRepository(db)

    private val courierPractical = TaskLink.Timetable("courier-gxbiq", Part.PRACTICAL)
    private fun newTask(id: String = "t1") = Task.create(
        id, "Shipment state transitions", courierPractical, minutes = 45,
        dueEpochDay = 20_430, priority = Priority.HIGH, notes = "Use a sealed interface",
    )

    @Test
    fun aTaskAndItsSessionsComeBackExactlyAsSaved() {
        val task = newTask().start("s1", 0).pause(18 * MIN).start("s2", 30 * MIN)
        tasks.save(task)
        assertEquals(task, tasks.get("t1"))
    }

    @Test
    fun aDeletedSessionIsGoneAndItsTimeIsBackOnTheCountdown() {
        val paused = newTask().start("s1", 0).pause(20 * MIN)
        tasks.save(paused)
        tasks.save(paused.deleteSession("s1"))

        val loaded = tasks.get("t1")!!
        assertTrue(loaded.countdown.sessions.isEmpty())
        assertEquals(45 * MIN, loaded.countdown.remaining(now))
    }

    @Test
    fun finishingATaskRecordsItsRewardOnce() {
        val (done, _) = newTask().start("s1", 0).tick(45 * MIN)
        tasks.save(done)
        tasks.save(done) // saving again must not double the reward

        val p = progress.progress()
        assertEquals(45, p.minutesFor("courier-gxbiq", Part.PRACTICAL))
        assertEquals(45, p.xp)
        assertTrue(tasks.get("t1")!!.isDone)
    }

    @Test
    fun anUnfinishedTaskAddsNothing() {
        tasks.save(newTask().start("s1", 0).pause(44 * MIN))
        assertEquals(0, progress.progress().xp)
    }

    @Test
    fun rewardsStayWhenTheTaskIsDeleted() {
        val (done, _) = newTask().start("s1", 0).tick(45 * MIN)
        tasks.save(done)
        tasks.delete("t1")

        assertNull(tasks.get("t1"))
        assertEquals(45, progress.progress().xp)
    }

    @Test
    fun deletingATaskDeletesItsSessions() {
        tasks.save(newTask().start("s1", 0).pause(10 * MIN))
        tasks.delete("t1")
        assertTrue(db.sessionQueries.selectForTask("t1").executeAsList().isEmpty())
    }

    @Test
    fun theLinkAndCountdownCannotChange() {
        tasks.save(newTask())
        assertFailsWith<IllegalStateException> {
            tasks.save(newTask().copy(link = TaskLink.Standalone))
        }
    }

    @Test
    fun theDatabaseRefusesATimetableLinkWithNoPart() {
        assertFails {
            db.taskQueries.insert(
                TaskRow("bad", "Bad", "TIMETABLE", "courier-gxbiq", null, 45 * MIN, null, null, "LOW", "NONE", "", 0),
            )
        }
    }

    @Test
    fun partStatusesAreSavedAndReplaced() {
        progress.setPartStatus("courier-gxbiq", 0, Part.THEORY, PartStatus.IN_PROGRESS)
        progress.setPartStatus("courier-gxbiq", 0, Part.THEORY, PartStatus.DONE)
        progress.setPartStatus("courier-gxbiq", 3, Part.RESEARCH, PartStatus.IN_PROGRESS)

        val statuses = progress.partStatuses("courier-gxbiq")
        assertEquals(PartStatus.DONE, statuses[0]?.get(Part.THEORY))
        assertEquals(PartStatus.IN_PROGRESS, statuses[3]?.get(Part.RESEARCH))
        assertNull(statuses[1])
    }

    @Test
    fun everythingSurvivesClosingAndReopeningTheFile() {
        val file = Files.createTempFile("system-app", ".db").toFile().apply { delete(); deleteOnExit() }
        val (done, _) = newTask().start("s1", 0).tick(45 * MIN)

        TaskRepository(DesktopDatabase.open(file)) { now }.save(done)

        val reopened = DesktopDatabase.open(file)
        assertTrue(TaskRepository(reopened) { now }.get("t1")!!.isDone)
        assertEquals(45, ProgressRepository(reopened).progress().xp)
    }

    @Test
    fun clearingStatusesPutsEveryPartBackToTodo() {
        progress.setPartStatus("courier-gxbiq", 0, Part.THEORY, PartStatus.DONE)
        progress.clearPartStatuses("courier-gxbiq")
        assertTrue(progress.partStatuses("courier-gxbiq").isEmpty())
    }

    @Test
    fun xpEventsCountOnce() {
        progress.record(listOf(XpEvent("habit:read:5", 10), XpEvent("step:book:1", 25)), at = 1)
        progress.record(listOf(XpEvent("habit:read:5", 10)), at = 2) // same key again
        assertEquals(35, progress.progress().xp)
    }

    @Test
    fun removingAnEventTakesItsXpOff() {
        progress.record(listOf(XpEvent("habit:read:5", 10), XpEvent("streak:read:5", 25)), at = 1)
        progress.remove(listOf("habit:read:5", "streak:read:5"))
        assertEquals(0, progress.progress().xp)
    }

    @Test
    fun anArchivedCampaignLosesItsQuestXpOnceAndKeepsItLost() {
        val (done, _) = newTask().start("s1", 0).tick(45 * MIN) // 45 min linked to courier-gxbiq
        tasks.save(done)
        progress.record(listOf(XpEvent("habit:read:5", 10)), at = 1)

        progress.recordLoss("courier-gxbiq", firstDay = 100, at = 2)
        progress.recordLoss("courier-gxbiq", firstDay = 100, at = 3) // the same run again: nothing more
        assertEquals(10, progress.progress().xp)
        assertEquals(45, progress.progress().minutesFor("courier-gxbiq", Part.PRACTICAL)) // history kept

        // Brought back, then archived again with no new quests: nothing new to lose.
        progress.recordLoss("courier-gxbiq", firstDay = 200, at = 4)
        assertEquals(10, progress.progress().xp)
    }

    @Test
    fun activityCountsQuestsAndXpEventsButNotLosses() {
        val (done, _) = newTask().start("s1", 0).tick(45 * MIN)
        tasks.save(done)
        val questAt = progress.rewardTimes().single()
        progress.record(listOf(XpEvent("habit:read:5", 10)), at = questAt + 10)
        progress.recordLoss("courier-gxbiq", firstDay = 100, at = questAt + 20)
        assertEquals(listOf(questAt, questAt + 10), progress.activityTimes().sorted())
    }

    @Test
    fun theLogShowsGainsAndLossesNewestFirst() {
        val (done, _) = newTask().start("s1", 0).tick(45 * MIN)
        tasks.save(done)
        val questAt = progress.rewardTimes().single()
        progress.record(listOf(XpEvent("habit:read:5", 10)), at = questAt + 10)
        progress.recordLoss("courier-gxbiq", firstDay = 100, at = questAt + 20)

        val all = progress.log(from = questAt)
        assertEquals(listOf("lost:courier-gxbiq:100", "habit:read:5", "quest:t1"), all.map { it.key })
        assertEquals(listOf(-45L, 10L, 45L), all.map { it.xp })

        val later = progress.log(from = questAt + 1)
        assertEquals(listOf("lost:courier-gxbiq:100", "habit:read:5"), later.map { it.key })
    }

    @Test
    fun aBadgeIsAwardedOnce() {
        assertEquals(listOf("streak-7"), progress.awardBadges(listOf("streak-7"), at = 1))
        assertEquals(emptyList(), progress.awardBadges(listOf("streak-7"), at = 2))
        assertEquals(mapOf("streak-7" to 1L), progress.earnedBadges())
    }

    @Test
    fun aNewFileIsStampedWithTheSchemaVersion() {
        val file = Files.createTempFile("system-app", ".db").toFile().apply { delete(); deleteOnExit() }
        DesktopDatabase.open(file)

        val raw = app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}")
        val version = raw.executeQuery(
            identifier = null,
            sql = "PRAGMA user_version",
            mapper = { c -> app.cash.sqldelight.db.QueryResult.Value(if (c.next().value) c.getLong(0) else null) },
            parameters = 0,
        ).value
        assertEquals(com.personalsystem.data.db.SystemDatabase.Schema.version, version)
    }
}
