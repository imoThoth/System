package com.personalsystem.core

import kotlin.math.max

/** How many minutes count towards each part of a timetable. */
object CampaignHours {
    /** Planned minutes of every stage where this part is marked Done. */
    fun doneMinutes(t: Timetable, part: Part, statuses: Map<Int, Map<Part, PartStatus>>): Long =
        t.weeks.indices
            .filter { statuses[it]?.get(part) == PartStatus.DONE }
            .sumOf { (t.weeks[it].hours[part] ?: 0) * 60L }

    /**
     * The part's total: the larger of its Done stages' planned time and the minutes from finished
     * quests linked to it. Taking the larger means work that was both ticked off and timed counts once.
     */
    fun partMinutes(t: Timetable, part: Part, statuses: Map<Int, Map<Part, PartStatus>>, questMinutes: Long): Long =
        max(doneMinutes(t, part, statuses), questMinutes)

    fun totalMinutes(t: Timetable, statuses: Map<Int, Map<Part, PartStatus>>, questMinutes: (Part) -> Long): Long =
        Part.entries.sumOf { partMinutes(t, it, statuses, questMinutes(it)) }
}