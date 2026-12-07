package com.personalsystem.data

import com.personalsystem.core.CampaignBuilder
import com.personalsystem.core.CampaignDraft
import com.personalsystem.core.CampaignRun
import com.personalsystem.core.CampaignSource
import com.personalsystem.core.Part
import com.personalsystem.core.Timetable
import com.personalsystem.core.WeekPlan
import com.personalsystem.data.db.SystemDatabase

/**
 * Adapter: campaigns made in the app, stored in SQLite, handed to core through [CampaignSource].
 * Also stores the run state (archived, completed, restarted) for every campaign, shipped ones included.
 */
class CampaignRepository(private val db: SystemDatabase) : CampaignSource {
    private val q = db.campaignQueries

    override fun campaigns(): List<Timetable> = q.selectCampaigns().executeAsList().map { c ->
        val weeks = q.weeksFor(c.id).executeAsList().map {
            WeekPlan(
                hours = mapOf(
                    Part.THEORY to it.theory_hours.toInt(),
                    Part.PRACTICAL to it.practical_hours.toInt(),
                    Part.RESEARCH to it.research_hours.toInt(),
                ),
                notes = it.notes,
            )
        }
        CampaignBuilder.build(c.id, CampaignDraft(c.title, c.subtitle, c.start_day, weeks))
    }

    /** Saves a new campaign and its 5 weeks together, or nothing at all. */
    fun create(id: String, draft: CampaignDraft) {
        val problems = draft.problems()
        require(problems.isEmpty()) { problems.joinToString(" ") }
        db.transaction {
            q.insertCampaign(id, draft.title.trim(), draft.subtitle.trim(), draft.startDay)
            draft.weeks.forEachIndexed { i, w ->
                q.insertWeek(
                    id, i.toLong(), w.notes.trim(),
                    (w.hours[Part.THEORY] ?: 0).toLong(),
                    (w.hours[Part.PRACTICAL] ?: 0).toLong(),
                    (w.hours[Part.RESEARCH] ?: 0).toLong(),
                )
            }
        }
    }

    fun runs(): Map<String, CampaignRun> = q.runs().executeAsList().associate {
        it.campaign_id to CampaignRun(it.campaign_id, it.start_day, it.archived_on, it.completed_on)
    }

    fun archive(id: String, day: Long) = db.transaction { q.ensureRun(id); q.setArchived(day, id) }

    fun complete(id: String, day: Long) = db.transaction { q.ensureRun(id); q.setCompleted(day, id) }

    fun restart(id: String, startDay: Long) = db.transaction { q.ensureRun(id); q.restart(startDay, id); q.clearReviews(id) }

    fun reviewChecks(id: String): Set<Int> = q.reviewChecks(id).executeAsList().map { it.toInt() }.toSet()

    fun setReview(id: String, afterDays: Int, done: Boolean) {
        if (done) q.checkReview(id, afterDays.toLong()) else q.uncheckReview(id, afterDays.toLong())
    }
}