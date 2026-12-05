package com.personalsystem.core

/**
 * What the New quest form holds while you fill it in. Everything is kept as typed, and [check]
 * says either what's wrong or what to create. The rules live here so they can be tested without a screen.
 */
data class QuestDraft(
    val name: String = "",
    val linkKind: LinkKind = LinkKind.SIDE_QUEST,
    val timetableId: String? = null,
    val part: Part? = null,
    val itemId: String? = null,
    val minutesText: String = "25",
    val dueText: String = "",
    val priority: Priority = Priority.MEDIUM,
    val repeat: Repeat = Repeat.NONE,
    val notes: String = "",
) {
    enum class LinkKind { SIDE_QUEST, TIMETABLE, SELF_DEVELOPMENT }

    sealed interface Result {
        data class Ready(
            val name: String,
            val link: TaskLink,
            val minutes: Long,
            val dueEpochDay: Long?,
            val priority: Priority,
            val repeat: Repeat,
            val notes: String,
        ) : Result

        data class Problem(val message: String) : Result
    }

    /** The countdown in minutes, if what's typed is valid. */
    val minutes: Long? get() = minutesText.trim().toLongOrNull()?.takeIf { it in 1..MAX_MINUTES }

    fun check(): Result {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return Result.Problem("Give the quest a name.")

        val link = when (linkKind) {
            LinkKind.SIDE_QUEST -> TaskLink.Standalone
            LinkKind.TIMETABLE -> {
                val id = timetableId ?: return Result.Problem("Pick a campaign.")
                val p = part ?: return Result.Problem("Pick Theory, Practical or Research.")
                TaskLink.Timetable(id, p)
            }
            LinkKind.SELF_DEVELOPMENT -> TaskLink.SelfDevelopment(itemId ?: return Result.Problem("Pick a skill tree item."))
        }

        val minutes = minutes ?: return Result.Problem("The countdown must be between 1 and $MAX_MINUTES minutes.")

        val due = if (dueText.isBlank()) null
        else Dates.parseIso(dueText) ?: return Result.Problem("Write the due date as YYYY-MM-DD, for example 2026-12-07.")

        return Result.Ready(trimmed, link, minutes, due, priority, repeat, notes)
    }

    companion object {
        const val MAX_MINUTES = 600L
    }
}