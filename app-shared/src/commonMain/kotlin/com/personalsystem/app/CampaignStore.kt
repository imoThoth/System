@file:OptIn(ExperimentalUuidApi::class)

package com.personalsystem.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.personalsystem.core.CampaignBuilder
import com.personalsystem.core.CampaignDraft
import com.personalsystem.core.CampaignMap
import com.personalsystem.core.CampaignRules
import com.personalsystem.core.CampaignRun
import com.personalsystem.core.CampaignSource
import com.personalsystem.core.CampaignState
import com.personalsystem.core.Part
import com.personalsystem.core.PartStatus
import com.personalsystem.core.Timetable
import com.personalsystem.data.CampaignRepository
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Collects campaigns from every adapter (shipped modules and the database) and applies the core rules.
 * Screens read [live] and [archived]; they never see where a campaign came from.
 */
class CampaignStore(
    private val sources: List<CampaignSource>,
    private val repo: CampaignRepository,
    private val statusesOf: (campaignId: String) -> Map<Int, Map<Part, PartStatus>>,
    private val clearStatuses: (campaignId: String) -> Unit,
    private val today: () -> Long,
    private val newId: () -> String = { "c-" + Uuid.random() },
    private val onCompleted: (campaignId: String, firstDay: Long) -> Unit = { _, _ -> },
    private val onArchived: (campaignId: String, firstDay: Long) -> Unit = { _, _ -> },
) {
    var live by mutableStateOf(emptyList<Timetable>()); private set
    var archived by mutableStateOf(emptyList<Timetable>()); private set

    var reviews by mutableStateOf(emptyMap<String, Set<Int>>()); private set
    private var runs: Map<String, CampaignRun> = emptyMap()

    init { refresh() }

    /** Archive campaigns past their deadline, record completions, then reload. Call after any status change. */
    fun refresh() {
        val day = today()
        val all = load(repo.runs())
        all.forEach { t ->
            val run = runs[t.id]
            if (run?.archived == true || run?.completedOn != null) return@forEach
            when (CampaignRules.state(t, statusesOf(t.id), day)) {
                CampaignState.COMPLETED -> { repo.complete(t.id, day); onCompleted(t.id, CampaignMap.firstDay(t) ?: day) }
                CampaignState.FAILED -> { repo.archive(t.id, day); onArchived(t.id, CampaignMap.firstDay(t) ?: day) }
                else -> Unit
            }
        }
        val reloaded = load(repo.runs())
        live = reloaded.filter { runs[it.id]?.archived != true }
        archived = reloaded.filter { runs[it.id]?.archived == true }
        reviews = reloaded.associate { it.id to repo.reviewChecks(it.id) }
    }

    /** Saves a new campaign. Returns the problems if the draft can't be saved. */
    fun create(draft: CampaignDraft): List<String> {
        val problems = draft.problems()
        if (problems.isNotEmpty()) return problems
        repo.create(newId(), draft)
        refresh()
        return emptyList()
    }

    fun stateOf(t: Timetable): CampaignState = CampaignRules.state(t, statusesOf(t.id), today())

    fun canBringBack(id: String): Boolean {
        val archivedOn = runs[id]?.archivedOn ?: return false
        return CampaignRules.canBringBack(archivedOn, runs.values.mapNotNull { it.completedOn })
    }

    /** Restarts an archived campaign from today, with every status back to To do. */
    fun bringBack(id: String) {
        if (!canBringBack(id)) return
        clearStatuses(id)
        repo.restart(id, today())
        refresh()
    }

    fun toggleReview(id: String, afterDays: Int) {
        repo.setReview(id, afterDays, afterDays !in reviews[id].orEmpty())
        refresh()
    }

    private fun load(newRuns: Map<String, CampaignRun>): List<Timetable> {
        runs = newRuns
        return sources.flatMap { it.campaigns() }.map { t ->
            runs[t.id]?.startDay?.let { CampaignBuilder.startingOn(t, it) } ?: t
        }
    }
}