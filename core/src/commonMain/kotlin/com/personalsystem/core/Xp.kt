package com.personalsystem.core

/**
 * XP earned outside quest minutes. The [key] makes each one count once:
 * the ledger ignores a key it has already seen, so nothing can be farmed.
 */
data class XpEvent(val key: String, val xp: Long)

/** How much XP everything is worth, and how the total is worked out. */
object XpRules {
    const val DAILY_CHECK_IN = 10L
    const val HOURLY_CHECK_IN = 2L
    const val STREAK_BONUS = 25L
    const val STREAK_EVERY = 7
    const val STEP_DONE = 25L
    const val CAMPAIGN_COMPLETE = 200L

    fun checkInKey(habit: Habit, day: Long, hour: Int = 0): String = when (habit.frequency) {
        Frequency.Daily -> "habit:${habit.id}:$day"
        is Frequency.Hourly -> "habit:${habit.id}:$day:$hour"
    }

    fun streakKey(habitId: String, day: Long): String = "streak:$habitId:$day"

    /**
     * The XP for checking [before] in on [day] (and [hour] for an hourly habit).
     * Nothing if it was already checked in. A streak bonus when this check-in completes
     * the day and the streak reaches a multiple of 7.
     */
    fun checkIn(before: Habit, day: Long, hour: Int = 0): List<XpEvent> {
        val after = before.checkIn(day, hour)
        if (after == before) return emptyList()
        val xp = if (before.frequency is Frequency.Hourly) HOURLY_CHECK_IN else DAILY_CHECK_IN
        val events = mutableListOf(XpEvent(checkInKey(before, day, hour), xp))
        val completedNow = !before.isDayComplete(day) && after.isDayComplete(day)
        val streak = after.streak(day)
        if (completedNow && streak > 0 && streak % STREAK_EVERY == 0) {
            events += XpEvent(streakKey(before.id, day), STREAK_BONUS)
        }
        return events
    }

    /** The ledger keys to remove when a check-in is undone: its own XP and that day's streak bonus. */
    fun undoKeys(habit: Habit, day: Long, hour: Int = 0): List<String> =
        listOf(checkInKey(habit, day, hour), streakKey(habit.id, day))

    fun stepDone(itemId: String, stepIndex: Int) = XpEvent("step:$itemId:$stepIndex", STEP_DONE)

    /** [firstDay] is part of the key, so a campaign that's brought back can earn the bonus again. */
    fun campaignComplete(campaignId: String, firstDay: Long) = XpEvent("campaign:$campaignId:$firstDay", CAMPAIGN_COMPLETE)

    /**
     * Archiving a campaign: the quest minutes linked to it that haven't been lost already.
     * The key includes [firstDay], so each run is lost once. Null when there's nothing to lose.
     */
    fun lossOnArchive(progress: Progress, campaignId: String, firstDay: Long, alreadyLost: Long): XpEvent? {
        val linked = Part.entries.sumOf { progress.minutesFor(campaignId, it) }
        val xp = linked - alreadyLost
        return if (xp > 0) XpEvent("lost:$campaignId:$firstDay", xp) else null
    }

    /** The real total: quest minutes, plus events, minus losses. */
    fun applyTo(progress: Progress, events: List<XpEvent>, losses: List<XpEvent>): Progress =
        progress.copy(xp = progress.xp + events.sumOf { it.xp } - losses.sumOf { it.xp })
}