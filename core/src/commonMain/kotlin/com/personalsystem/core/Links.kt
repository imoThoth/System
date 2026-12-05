package com.personalsystem.core

/** The three kinds of work in every timetable week. */
enum class Part { THEORY, PRACTICAL, RESEARCH }

/** What a task is connected to. Chosen when the task is created and never changed. */
sealed interface TaskLink {
    /** A task on its own (a "side quest"). Earns XP, adds no hours anywhere. */
    data object Standalone : TaskLink

    /** Linked to a whole timetable and one part. No week is chosen: time goes to the timetable's total for that part. */
    data class Timetable(val timetableId: String, val part: Part) : TaskLink

    /** Linked to one self development item (a book, a habit, a goal...). */
    data class SelfDevelopment(val itemId: String) : TaskLink
}

enum class Priority { LOW, MEDIUM, HIGH }

enum class Repeat { NONE, DAILY, WEEKDAYS, WEEKLY }
