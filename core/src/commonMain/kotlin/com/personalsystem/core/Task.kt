package com.personalsystem.core

/** What a finished task hands to its parent: its whole countdown, in minutes. Also its XP. */
data class Reward(val link: TaskLink, val minutes: Long)

/**
 * A to-do task (a "quest"). Its link and countdown length are set at creation and can't change.
 * The task is done only when its countdown reaches 0.
 */
data class Task(
    val id: String,
    val name: String,
    val link: TaskLink,
    val countdown: Countdown,
    val dueEpochDay: Long? = null,
    val priority: Priority = Priority.MEDIUM,
    val repeat: Repeat = Repeat.NONE,
    val notes: String = "",
) {
    val isDone: Boolean get() = countdown.isFinished

    /** The reward this task gives when it finishes. */
    val reward: Reward get() = Reward(link, countdown.lengthMillis / 60_000)

    fun start(sessionId: String, now: Long) = copy(countdown = countdown.start(sessionId, now))
    fun pause(now: Long) = copy(countdown = countdown.pause(now))
    fun deleteSession(sessionId: String) = copy(countdown = countdown.deleteSession(sessionId))

    /** Returns the updated task, plus the reward if this tick is the one that reached 0. */
    fun tick(now: Long): Pair<Task, Reward?> {
        val wasDone = isDone
        val next = copy(countdown = countdown.tick(now))
        return next to if (!wasDone && next.isDone) next.reward else null
    }

    companion object {
        fun create(id: String, name: String, link: TaskLink, minutes: Long, dueEpochDay: Long? = null,
                   priority: Priority = Priority.MEDIUM, repeat: Repeat = Repeat.NONE, notes: String = "") =
            Task(id, name.trim().also { require(it.isNotEmpty()) { "A task needs a name." } }, link,
                Countdown(minutes * 60_000), dueEpochDay, priority, repeat, notes)
    }
}

/** The free timer: a plain countdown with no task and no reward. */
data class FreeTimer(val countdown: Countdown) {
    companion object {
        val QUICK_PICKS_MINUTES = listOf(15L, 25L, 45L, 60L)
        fun create(minutes: Long) = FreeTimer(Countdown(minutes * 60_000))
    }
}
