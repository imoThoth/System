package com.personalsystem.desktop

import com.personalsystem.core.Timetable
import com.personalsystem.timetables.courier.Courier

/**
 * The timetables shipped in this build. Each one lives in its own module under timetables/.
 * Add a line to ship one; remove the line and the module to retire it.
 */
object TimetableRegistry {
    val all: List<Timetable> = listOf(
        Courier.timetable,
    )
}
