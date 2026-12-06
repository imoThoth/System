package com.personalsystem.core

/** What you plan for one of the 5 weeks. */
data class WeekPlan(val hours: Map<Part, Int>, val notes: String = "")

/** Everything the "New campaign" form fills in up front. */
data class CampaignDraft(
    val title: String,
    val subtitle: String,
    val startDay: Long,
    val weeks: List<WeekPlan>,
) {
    /** What stops it being saved; empty when it's fine. */
    fun problems(): List<String> = buildList {
        if (title.isBlank()) add("Give the campaign a title.")
        if (weeks.size != CampaignRules.WEEKS) add("A campaign has exactly ${CampaignRules.WEEKS} weeks.")
        if (weeks.any { w -> w.hours.values.any { it < 0 } }) add("Hours can't be negative.")
        if (weeks.isNotEmpty() && weeks.all { w -> w.hours.values.sum() == 0 }) add("Plan at least one hour.")
    }
}

/** A campaign's run: when it (re)started, and when it was archived or completed. Works for any source. */
data class CampaignRun(
    val campaignId: String,
    val startDay: Long? = null,
    val archivedOn: Long? = null,
    val completedOn: Long? = null,
) {
    val archived: Boolean get() = archivedOn != null
}

/** Turns a draft into the Timetable shape the screens already know. */
object CampaignBuilder {
    private val colors = listOf(0xFF1240E0, 0xFF7B3FE4, 0xFFE4572E, 0xFF2E9E5B, 0xFFD62F7F)
    private val names = listOf("Roadmap", "Foundations", "Build", "Review", "Share")

    val phases: List<Phase> = names.mapIndexed { i, name -> Phase("w${i + 1}", name, colors[i]) }

    fun build(id: String, draft: CampaignDraft): Timetable = Timetable(
        id = id,
        title = draft.title.trim(),
        subtitle = draft.subtitle.trim(),
        phases = phases,
        weeks = CampaignTemplate.stages.mapIndexed { i, stage ->
            val plan = draft.weeks.getOrNull(i)
            val notes = plan?.notes?.trim().orEmpty()
            Week(
                start = Dates.iso(draft.startDay + i * 7L),
                phaseKey = "w${i + 1}",
                title = stage.title,
                context = if (notes.isEmpty()) stage.context else "${stage.context}\n$notes",
                hours = plan?.hours.orEmpty(),
            )
        },
    )

    /** The same campaign moved to start on [startDay]. Used when one is brought back. */
    fun startingOn(t: Timetable, startDay: Long): Timetable =
        t.copy(weeks = t.weeks.mapIndexed { i, w -> w.copy(start = Dates.iso(startDay + i * 7L)) })
}