package com.personalsystem.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val MIN = 60_000L

class CountdownTest {
    private val task = Task.create("t1", "Shipment state transitions", TaskLink.Timetable("courier", Part.PRACTICAL), minutes = 45)

    @Test
    fun runsOverSeveralSessions() {
        val t = task.start("s1", 0).pause(18 * MIN).start("s2", 100 * MIN)
        assertEquals(33 * MIN, t.countdown.elapsed(115 * MIN))
        assertEquals(12 * MIN, t.countdown.remaining(115 * MIN))
        assertFalse(t.isDone)
    }

    @Test
    fun onlyReachingZeroFinishesTheTaskAndGivesTheFullReward() {
        val running = task.start("s1", 0)
        val (notYet, noReward) = running.tick(44 * MIN)
        assertFalse(notYet.isDone)
        assertNull(noReward)

        val (done, reward) = running.tick(50 * MIN)
        assertTrue(done.isDone)
        assertEquals(45 * MIN, done.countdown.sessions.single().endedAt)
        assertEquals(Reward(TaskLink.Timetable("courier", Part.PRACTICAL), 45), reward)
    }

    @Test
    fun theRewardIsGivenOnlyOnce() {
        val (done, _) = task.start("s1", 0).tick(45 * MIN)
        val (_, again) = done.tick(60 * MIN)
        assertNull(again)
    }

    @Test
    fun deletingASessionPutsItsTimeBackOnTheCountdown() {
        val t = task.start("s1", 0).pause(20 * MIN).deleteSession("s1")
        assertEquals(45 * MIN, t.countdown.remaining(30 * MIN))
    }

    @Test
    fun sessionsAreLockedOnceTheTaskIsDone() {
        val (done, _) = task.start("s1", 0).tick(45 * MIN)
        assertFailsWith<IllegalStateException> { done.deleteSession("s1") }
    }

    @Test
    fun aRunningSessionCannotBeDeleted() {
        assertFailsWith<IllegalStateException> { task.start("s1", 0).deleteSession("s1") }
    }

    @Test
    fun aDoneTaskCannotBeStartedAgain() {
        val (done, _) = task.start("s1", 0).tick(45 * MIN)
        assertFailsWith<IllegalStateException> { done.start("s2", 50 * MIN) }
    }

    @Test
    fun aCountdownNeedsALength() {
        assertFailsWith<IllegalArgumentException> { Task.create("t", "x", TaskLink.Standalone, minutes = 0) }
    }

    @Test
    fun theFreeTimerStopsAtZero() {
        val free = FreeTimer.create(25)
        val c = free.countdown.start("f1", 0).tick(30 * MIN)
        assertTrue(c.isFinished)
        assertEquals(0, c.remaining(30 * MIN))
    }
}
