package com.personalsystem.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.personalsystem.core.Priority
import com.personalsystem.core.Progress
import com.personalsystem.core.Repeat
import com.personalsystem.core.Task
import com.personalsystem.core.TaskLink
import com.personalsystem.data.DesktopDatabase
import com.personalsystem.data.ProgressRepository
import com.personalsystem.data.TaskRepository
import java.util.UUID

/**
 * The app's single source of truth for quests and progress. Every change goes through core's rules,
 * is saved by the repositories, and then the state is reloaded, so the screen always shows what's stored.
 */
class QuestStore(
    private val tasks: TaskRepository,
    private val progressRepository: ProgressRepository,
) {
    var quests: List<Task> by mutableStateOf(tasks.all())
        private set

    var progress: Progress by mutableStateOf(progressRepository.progress())
        private set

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
    }

    companion object {
        fun newId(): String = UUID.randomUUID().toString()

        /** Opens the database in ~/.local/share/system-app/system.db. */
        fun open(): QuestStore {
            val db = DesktopDatabase.open()
            return QuestStore(TaskRepository(db) { System.currentTimeMillis() }, ProgressRepository(db))
        }
    }
}