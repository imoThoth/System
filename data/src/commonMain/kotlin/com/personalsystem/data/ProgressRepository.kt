package com.personalsystem.data

import com.personalsystem.core.Part
import com.personalsystem.core.PartStatus
import com.personalsystem.core.Progress
import com.personalsystem.core.Reward
import com.personalsystem.data.db.Part_status as PartStatusRow
import com.personalsystem.data.db.SystemDatabase

/** Reads progress from the reward ledger, and stores the timetable status buttons. */
class ProgressRepository(private val db: SystemDatabase) {

    /** Every finished task's reward, added up: hours per timetable part, minutes per item, and XP. */
    fun progress(): Progress =
        db.rewardQueries.selectAll().executeAsList().fold(Progress()) { total, row ->
            total.add(Reward(linkFrom(LinkColumns(row.link_type, row.link_target, row.link_part)), row.minutes))
        }

    /** Week index → part → status. Parts never touched are missing, which means To do. */
    fun partStatuses(timetableId: String): Map<Int, Map<Part, PartStatus>> =
        db.partStatusQueries.selectForTimetable(timetableId).executeAsList()
            .groupBy({ it.week_index.toInt() }, { Part.valueOf(it.part) to PartStatus.valueOf(it.status) })
            .mapValues { (_, pairs) -> pairs.toMap() }

    fun setPartStatus(timetableId: String, weekIndex: Int, part: Part, status: PartStatus) {
        db.partStatusQueries.set(PartStatusRow(timetableId, weekIndex.toLong(), part.name, status.name))
    }

    /** Every part back to To do. Used when an archived campaign is brought back. */
    fun clearPartStatuses(timetableId: String) {
        db.partStatusQueries.clearForTimetable(timetableId)
    }

    /** When each reward was earned, in epoch milliseconds. Used for the streak. */
    fun rewardTimes(): List<Long> = db.rewardQueries.selectAll().executeAsList().map { it.earned_at }
}