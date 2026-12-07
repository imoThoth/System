package com.personalsystem.core

/**
 * Port: anything that can hand campaigns to the app.
 * Shipped modules (like Courier) and the database both plug in here.
 */
fun interface CampaignSource {
    fun campaigns(): List<Timetable>
}

enum class CampaignState { NOT_STARTED, ACTIVE, COMPLETED, FAILED }

/** The five fixed weeks every campaign follows. */
object CampaignTemplate {
    data class Stage(val title: String, val context: String)

    val stages = listOf(
        Stage("Create Your Personal Roadmap", "Set your goals, map the topics and plan your sessions."),
        Stage("Learn the Foundations", "Read foundational material daily, quiz yourself after each session and review your errors."),
        Stage("Use What You've Learned & Build", "Practise after each lesson. Apply it through real examples or mini-projects."),
        Stage("Review & Test Your Knowledge", "Spaced reviews of everything so far. Test yourself to find the gaps."),
        Stage("Share & Gain Interaction", "Teach what you've learned and share it with others."),
    )

    /** Week 4's review checkpoints, in days. */
    val reviewDays = listOf(3, 7, 14)

    data class Review(val afterDays: Int, val what: String)

    /** Week 4's review calendar. */
    val reviews = listOf(
        Review(3, "Review all concepts from week 2"),
        Review(7, "Review weeks 1 and 2 with practice problems"),
        Review(14, "Full review of everything, with self-testing on the key ideas"),
    )}

/** Core rules: a campaign has 35 days from its first day. Miss that and it fails, and its XP is lost. */
object CampaignRules {
    const val WEEKS = 5
    const val DAYS = WEEKS * 7

    /** The first day the campaign has failed: first day + 35. */
    fun deadline(firstDay: Long): Long = firstDay + DAYS

    fun deadline(t: Timetable): Long? = CampaignMap.firstDay(t)?.let(::deadline)

    fun isComplete(t: Timetable, statuses: Map<Int, Map<Part, PartStatus>>): Boolean =
        t.weeks.indices.all { isWeekDone(statuses[it].orEmpty()) }

    fun state(firstDay: Long?, complete: Boolean, today: Long): CampaignState = when {
        complete -> CampaignState.COMPLETED
        firstDay == null || today < firstDay -> CampaignState.NOT_STARTED
        today >= deadline(firstDay) -> CampaignState.FAILED
        else -> CampaignState.ACTIVE
    }

    fun state(t: Timetable, statuses: Map<Int, Map<Part, PartStatus>>, today: Long): CampaignState =
        state(CampaignMap.firstDay(t), isComplete(t, statuses), today)

    /** An archived campaign comes back only once you've completed another campaign after it was archived. */
    fun canBringBack(archivedOn: Long, completedOn: List<Long>): Boolean =
        completedOn.any { it > archivedOn }
}