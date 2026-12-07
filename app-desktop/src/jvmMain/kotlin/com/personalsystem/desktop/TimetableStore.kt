package com.personalsystem.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.personalsystem.core.Part
import com.personalsystem.core.PartStatus
import com.personalsystem.core.Timetable
import com.personalsystem.data.ProgressRepository

/** Timetable id → week index → part → status. A part that was never pressed is To do. */
typealias Statuses = Map<String, Map<Int, Map<Part, PartStatus>>>

/** The status buttons of every campaign, saved as you press them. */
class TimetableStore(
    private val progressRepository: ProgressRepository,
    private val timetables: () -> List<Timetable>,
) {
    var statuses: Statuses by mutableStateOf(load())
        private set

    fun statusOf(timetableId: String, weekIndex: Int, part: Part): PartStatus =
        statuses[timetableId]?.get(weekIndex)?.get(part) ?: PartStatus.TODO

    /** The status button: To do → In progress → Done → back to To do. */
    fun cycle(timetableId: String, weekIndex: Int, part: Part) {
        progressRepository.setPartStatus(timetableId, weekIndex, part, statusOf(timetableId, weekIndex, part).next())
        reload()
    }

    fun reload() {
        statuses = load()
    }

    private fun load(): Statuses = timetables().associate { it.id to progressRepository.partStatuses(it.id) }
}