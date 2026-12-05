package com.personalsystem.core

/** A learning timetable. Each one ships as its own module and is registered in the app. */
data class Timetable(
    val id: String,
    val title: String,
    val subtitle: String,
    val phases: List<Phase>,
    val weeks: List<Week>,
) {
    fun plannedHours(part: Part): Int = weeks.sumOf { it.hours[part] ?: 0 }
    val plannedHoursTotal: Int get() = Part.entries.sumOf { plannedHours(it) }
}

data class Phase(val key: String, val name: String, val colorHex: Long)

/** One week ("stage"). [start] is an ISO date of a Monday, such as 2026-12-07. */
data class Week(
    val start: String,
    val phaseKey: String,
    val title: String,
    val context: String,
    val hours: Map<Part, Int>,
)

enum class PartStatus {
    TODO, IN_PROGRESS, DONE;

    /** The status button: To do → In progress → Done → back to To do. */
    fun next(): PartStatus = entries[(ordinal + 1) % entries.size]
}

/** A week is done only when all three parts are done. */
fun isWeekDone(statuses: Map<Part, PartStatus>): Boolean = Part.entries.all { statuses[it] == PartStatus.DONE }
