package com.personalsystem.core

enum class QuestView { ALL_OPEN, DUE_THIS_WEEK, COMPLETED }

/** Which quests each view shows, and in what order. */
object QuestBoard {
    /** Soonest due first (no due date last), then highest priority. */
    private val openOrder = compareBy<Task>({ it.dueEpochDay ?: Long.MAX_VALUE }, { -it.priority.ordinal })

    fun show(tasks: List<Task>, view: QuestView, today: Long): List<Task> = when (view) {
        QuestView.ALL_OPEN -> tasks.filter { !it.isDone }.sortedWith(openOrder)
        // Due by the end of this week, including anything overdue.
        QuestView.DUE_THIS_WEEK -> {
            val sunday = Dates.weekStart(today) + 6
            tasks.filter { !it.isDone && (it.dueEpochDay ?: Long.MAX_VALUE) <= sunday }.sortedWith(openOrder)
        }
        QuestView.COMPLETED -> tasks.filter { it.isDone }.sortedByDescending { it.countdown.finishedAt }
    }

    fun count(tasks: List<Task>, view: QuestView, today: Long): Int = show(tasks, view, today).size
}