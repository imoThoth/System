package com.personalsystem.core

import kotlin.math.max

/**
 * Where finished time ends up. Only rewards from finished tasks are added, so deleted sessions and
 * unfinished tasks never reach a parent. XP is 1 per finished minute, from every task.
 */
data class Progress(
    val timetableMinutes: Map<String, Map<Part, Long>> = emptyMap(),
    val selfDevelopmentMinutes: Map<String, Long> = emptyMap(),
    val xp: Long = 0,
) {
    fun add(reward: Reward): Progress {
        val withXp = copy(xp = xp + reward.minutes)
        return when (val link = reward.link) {
            TaskLink.Standalone -> withXp
            is TaskLink.Timetable -> {
                val parts = timetableMinutes[link.timetableId].orEmpty()
                val updated = parts + (link.part to (parts[link.part] ?: 0) + reward.minutes)
                withXp.copy(timetableMinutes = timetableMinutes + (link.timetableId to updated))
            }
            is TaskLink.SelfDevelopment -> withXp.copy(
                selfDevelopmentMinutes = selfDevelopmentMinutes +
                    (link.itemId to (selfDevelopmentMinutes[link.itemId] ?: 0) + reward.minutes),
            )
        }
    }

    fun minutesFor(timetableId: String, part: Part): Long = timetableMinutes[timetableId]?.get(part) ?: 0
}

/** Levels: every 100 XP is a level, starting at level 1. */
object Levels {
    const val XP_PER_LEVEL = 100L
    fun level(xp: Long): Long = max(1, xp / XP_PER_LEVEL)
    fun xpToNextLevel(xp: Long): Long = XP_PER_LEVEL - (xp % XP_PER_LEVEL)
    fun progressInLevel(xp: Long): Float = (xp % XP_PER_LEVEL) / XP_PER_LEVEL.toFloat()
}
