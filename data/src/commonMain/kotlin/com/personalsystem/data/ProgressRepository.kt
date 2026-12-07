package com.personalsystem.data

import com.personalsystem.core.Part
import com.personalsystem.core.PartStatus
import com.personalsystem.core.Progress
import com.personalsystem.core.Reward
import com.personalsystem.core.XpEntry
import com.personalsystem.core.XpEvent
import com.personalsystem.core.XpRules
import com.personalsystem.data.db.Part_status as PartStatusRow
import com.personalsystem.data.db.SystemDatabase

/** Reads progress from the reward ledger, and stores the timetable status buttons. */
class ProgressRepository(private val db: SystemDatabase) {

    /** Quest minutes, plus XP events, minus XP lost to archived campaigns. */
    fun progress(): Progress {
        val quests = db.rewardQueries.selectAll().executeAsList().fold(Progress()) { total, row ->
            total.add(Reward(linkFrom(LinkColumns(row.link_type, row.link_target, row.link_part)), row.minutes))
        }
        val events = db.xpEventQueries.selectAll().executeAsList().map { XpEvent(it.event_key, it.xp) }
        val losses = db.xpEventQueries.selectLosses().executeAsList().map { XpEvent(it.event_key, it.xp) }
        return XpRules.applyTo(quests, events, losses)
    }

    /** Records XP events once each; a key already in the ledger is ignored. */
    fun record(events: List<XpEvent>, at: Long) = db.transaction {
        events.forEach { db.xpEventQueries.insert(it.key, it.xp, at) }
    }

    /** Takes XP events off, such as when a check-in is undone. */
    fun remove(keys: List<String>) = db.transaction {
        keys.forEach { db.xpEventQueries.remove(it) }
    }

    /** A campaign was archived: its quest XP that isn't already lost comes off, once per run. */
    fun recordLoss(campaignId: String, firstDay: Long, at: Long) {
        val alreadyLost = db.xpEventQueries.selectLosses().executeAsList()
            .filter { it.campaign_id == campaignId }.sumOf { it.xp }
        val loss = XpRules.lossOnArchive(progress(), campaignId, firstDay, alreadyLost) ?: return
        db.xpEventQueries.insertLoss(loss.key, campaignId, loss.xp, at)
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

    /** When XP was earned from anything: finished quests and XP events. Losses don't count. */
    fun activityTimes(): List<Long> =
        rewardTimes() + db.xpEventQueries.selectAll().executeAsList().map { it.earned_at }

    /** Everything that earned or lost XP at or after [from] (epoch millis), newest first. */
    fun log(from: Long): List<XpEntry> {
        val quests = db.rewardQueries.selectAll().executeAsList().map { XpEntry(it.earned_at, "quest:${it.task_id}", it.minutes) }
        val events = db.xpEventQueries.selectAll().executeAsList().map { XpEntry(it.earned_at, it.event_key, it.xp) }
        val losses = db.xpEventQueries.selectLosses().executeAsList().map { XpEntry(it.lost_at, it.event_key, -it.xp) }
        return (quests + events + losses).filter { it.at >= from }.sortedByDescending { it.at }
    }

    /** Badge id to when it was earned. */
    fun earnedBadges(): Map<String, Long> =
        db.badgeQueries.selectAll().executeAsList().associate { it.badge_id to it.earned_at }

    /** Saves [ids] as earned. Returns only the ones that are new. */
    fun awardBadges(ids: List<String>, at: Long): List<String> {
        val fresh = ids - earnedBadges().keys
        db.transaction { fresh.forEach { db.badgeQueries.insert(it, at) } }
        return fresh
    }
}