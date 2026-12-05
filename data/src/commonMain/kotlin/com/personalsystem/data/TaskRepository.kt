package com.personalsystem.data

import com.personalsystem.core.Task
import com.personalsystem.data.db.SystemDatabase
import com.personalsystem.data.db.Reward as RewardRow

/**
 * Stores tasks and their sessions. The rules live in core; this only writes down the result.
 * [clock] gives the current time in epoch milliseconds, so tests can control it.
 */
class TaskRepository(private val db: SystemDatabase, private val clock: () -> Long) {

    fun all(): List<Task> =
        db.taskQueries.selectAll().executeAsList().map { it.toTask(sessionRows(it.id)) }

    fun get(id: String): Task? =
        db.taskQueries.selectById(id).executeAsOneOrNull()?.let { it.toTask(sessionRows(it.id)) }

    /** Saves a new task, or brings a stored one up to date with [task], in one transaction. */
    fun save(task: Task) = db.transaction {
        val stored = db.taskQueries.selectById(task.id).executeAsOneOrNull()
        if (stored == null) {
            db.taskQueries.insert(task.toRow(createdAt = clock()))
        } else {
            check(stored.linkColumns() == task.link.toColumns() && stored.length_millis == task.countdown.lengthMillis) {
                "A task's link and countdown can't change after it's created."
            }
            db.taskQueries.updateDetails(task.name, task.dueEpochDay, task.priority.name, task.repeat.name, task.notes, task.id)
        }

        val storedSessions = sessionRows(task.id).associateBy { it.id }
        val currentSessions = task.countdown.sessions.associateBy { it.id }

        // Sessions that core deleted: their time goes back on the countdown.
        (storedSessions.keys - currentSessions.keys).forEach { db.sessionQueries.delete(it) }

        currentSessions.values.forEach { s ->
            val old = storedSessions[s.id]
            when {
                old == null -> db.sessionQueries.insert(s.toRow(task.id))
                old.ended_at == null && s.endedAt != null -> db.sessionQueries.end(s.endedAt, s.id)
            }
        }

        task.countdown.finishedAt?.let { finishedAt ->
            db.taskQueries.markFinished(finishedAt, task.id)
            // Time moves on finish: the whole countdown goes to the parent, once.
            val link = task.link.toColumns()
            db.rewardQueries.insert(
                RewardRow(task.id, link.type, link.target, link.part, task.reward.minutes, earned_at = finishedAt),
            )
        }
    }

    fun delete(id: String) {
        db.taskQueries.delete(id)
    }

    private fun sessionRows(taskId: String) = db.sessionQueries.selectForTask(taskId).executeAsList()
}