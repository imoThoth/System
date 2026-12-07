package com.personalsystem.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.personalsystem.core.Priority
import com.personalsystem.core.Progress
import com.personalsystem.core.Repeat
import com.personalsystem.core.Task
import com.personalsystem.core.TaskLink
import com.personalsystem.core.Reward
import com.personalsystem.core.Completion
import com.personalsystem.data.DesktopDatabase
import com.personalsystem.data.ProgressRepository
import com.personalsystem.data.TaskRepository
import com.personalsystem.core.Streaks
import com.personalsystem.data.db.SystemDatabase

import java.util.UUID

/**
 * The app's single source of truth for quests and progress. Every change goes through core's rules,
 * is saved by the repositories, and then the state is reloaded, so the screen always shows what's stored.
 */
class QuestStore(
    private val tasks: TaskRepository,
    private val progressRepository: ProgressRepository,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val epochDayOf: (Long) -> Long = { ms ->
        java.time.Instant.ofEpochMilli(ms).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toEpochDay()
    },
) {
    var quests: List<Task> by mutableStateOf(tasks.all())
        private set

    var progress: Progress by mutableStateOf(progressRepository.progress())
        private set

    /** Set when a quest reaches 0, until the quest complete screen is closed. */
    var completion: Completion? by mutableStateOf(null)
        private set

    /** Days in a row with at least one finished quest. */
    var streakDays: Int by mutableStateOf(0)
        private set

    init {
        streakDays = computeStreak()
    }

    private fun computeStreak(): Int =
        Streaks.current(progressRepository.rewardTimes().map(epochDayOf).toSet(), epochDayOf(clock()))

    /** The quest whose countdown is running, if any. Only one runs at a time. */
    val running: Task? get() = quests.firstOrNull { it.countdown.isRunning }

    fun start(taskId: String) {
        val now = clock()
        running?.takeIf { it.id != taskId }?.let { tasks.save(it.pause(now)) }
        save(find(taskId).start(newId(), now))
    }

    fun pause(taskId: String) = save(find(taskId).pause(clock()))

    /** Puts the session's time back on the countdown. Core refuses this once the quest is done. */
    fun deleteSession(taskId: String, sessionId: String) = save(find(taskId).deleteSession(sessionId))

    /** Call about once a second. When the running quest reaches 0, it's finished and its loot is saved. */
    fun tick() {
        val task = running ?: return
        val xpBefore = progress.xp
        val (next, reward) = task.tick(clock())
        if (reward == null) return
        save(next)
        completion = Completion(next, reward, xpBefore, progress.xp)
    }

    /** Re-reads XP after something outside the quests changed it: a campaign bonus or loss, a check-in. */
    fun reloadProgress() {
        progress = progressRepository.progress()
    }

    fun dismissCompletion() {
        completion = null
    }

    private fun find(id: String): Task = quests.first { it.id == id }

    private fun save(task: Task) {
        tasks.save(task)
        reload()
    }

    fun create(
        name: String,
        link: TaskLink,
        minutes: Long,
        dueEpochDay: Long?,
        priority: Priority,
        repeat: Repeat,
        notes: String,
    ): Task {
        val task = Task.create(newId(), name, link, minutes, dueEpochDay, priority, repeat, notes)
        tasks.save(task)
        reload()
        return task
    }

    /** Saves edits to the details a task is allowed to change: name, due date, priority, repeat, notes. */
    fun updateDetails(task: Task) {
        tasks.save(task)
        reload()
    }

    fun delete(id: String) {
        tasks.delete(id)
        reload()
    }

    private fun reload() {
        quests = tasks.all()
        progress = progressRepository.progress()
        streakDays = computeStreak()
    }

    companion object {
        fun newId(): String = UUID.randomUUID().toString()
        /** Opens the database in ~/.local/share/system-app/system.db. */
        /** Builds the store on an already-open database. */
        fun open(db: SystemDatabase): QuestStore {
            val clock = { System.currentTimeMillis() }
            return QuestStore(TaskRepository(db, clock), ProgressRepository(db), clock)
        }
    }
}
