package com.personalsystem.core

/** Game ranks by level. */
object Ranks {
    private val ranks = listOf(1L to "Learner", 5L to "Apprentice", 10L to "Adept", 15L to "Expert", 25L to "Master", 50L to "Legend")

    fun title(level: Long): String = ranks.last { level >= it.first }.second

    /** The next rank and the level it starts at; null at the top. */
    fun next(level: Long): Pair<Long, String>? = ranks.firstOrNull { it.first > level }
}

data class Badge(val id: String, val name: String, val description: String, val days: Int)

/** Badges earned once and kept. For now: streaks. */
object Badges {
    val all = listOf(
        Badge("streak-7", "On a roll", "7 days in a row", 7),
        Badge("streak-30", "Unstoppable", "30 days in a row", 30),
        Badge("streak-100", "Legendary streak", "100 days in a row", 100),
    )

    /** The longest run of consecutive days in [days]. */
    fun longestStreak(days: Set<Long>): Int {
        var best = 0
        days.forEach { d ->
            if (d - 1 !in days) {          // the start of a run
                var len = 1
                while (d + len in days) len++
                if (len > best) best = len
            }
        }
        return best
    }

    /** Every badge [days] has earned so far. */
    fun earnedBy(days: Set<Long>): List<Badge> {
        val longest = longestStreak(days)
        return all.filter { it.days <= longest }
    }
}

/** One line of the XP log. [xp] is negative for a loss. [at] is epoch millis. */
data class XpEntry(val at: Long, val key: String, val xp: Long)

/** Turns ledger keys into readable lines. [titles] maps quest, item and campaign ids to names. */
object XpLog {
    fun label(key: String, titles: Map<String, String>): String {
        val p = key.split(":")
        fun title(id: String, fallback: String) = titles[id] ?: fallback
        return when (p.firstOrNull()) {
            "quest" -> "Quest: ${title(p[1], "a finished quest")}"
            "habit" -> if (p.size >= 4) "Check-in: ${title(p[1], "a habit")} at ${p[3]}:00" else "Check-in: ${title(p[1], "a habit")}"
            "streak" -> "Streak bonus: ${title(p[1], "a habit")}"
            "step" -> "${title(p[1], "An item")}: step ${p[2].toInt() + 1} done"
            "campaign" -> "Campaign complete: ${title(p[1], "a campaign")}"
            "lost" -> "Campaign missed: ${title(p[1], "a campaign")}"
            else -> key
        }
    }
}