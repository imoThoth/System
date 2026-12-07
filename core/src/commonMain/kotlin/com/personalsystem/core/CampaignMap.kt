package com.personalsystem.core

object CampaignMap {
    /**
     * The index of the week [today] falls in, or null before the first week starts or after the last ends.
     * Each week runs for 7 days from its start date.
     */
    fun currentWeek(t: Timetable, today: Long): Int? {
        val starts = t.weeks.map { Dates.parseIso(it.start) ?: return null }
        return starts.indices.lastOrNull { starts[it] <= today && today < starts[it] + 7 }
    }

    fun firstDay(t: Timetable): Long? = t.weeks.firstOrNull()?.let { Dates.parseIso(it.start) }

    /** The stages to list: all of them, or only those in [phaseKey]. */
    fun visibleStages(t: Timetable, phaseKey: String?): List<Int> =
        t.weeks.indices.filter { phaseKey == null || t.weeks[it].phaseKey == phaseKey }
}