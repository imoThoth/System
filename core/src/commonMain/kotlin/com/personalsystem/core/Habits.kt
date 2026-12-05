package com.personalsystem.core

/** How often a habit needs a check-in. */
sealed interface Frequency {
    /** One check-in a day. */
    data object Daily : Frequency

    /** One check-in every hour from [fromHour] to [untilHour], both included. Every hour must count. */
    data class Hourly(val fromHour: Int, val untilHour: Int) : Frequency {
        init {
            require(fromHour in 0..23 && untilHour in 0..23 && fromHour <= untilHour) { "Hours must be 0 to 23, with from before until." }
        }
        val hours: IntRange get() = fromHour..untilHour
    }
}

/**
 * A habit and its check-ins. Days are epoch days. For a daily habit the hour is ignored.
 */
data class Habit(
    val id: String,
    val name: String,
    val frequency: Frequency,
    val checkIns: Map<Long, Set<Int>> = emptyMap(),
) {
    fun checkIn(day: Long, hour: Int = 0): Habit {
        val h = when (val f = frequency) {
            Frequency.Daily -> 0
            is Frequency.Hourly -> hour.also { require(it in f.hours) { "Hour $it is outside this habit's hours." } }
        }
        return copy(checkIns = checkIns + (day to (checkIns[day].orEmpty() + h)))
    }

    fun undo(day: Long, hour: Int = 0): Habit {
        val h = if (frequency is Frequency.Daily) 0 else hour
        return copy(checkIns = checkIns + (day to (checkIns[day].orEmpty() - h)))
    }

    fun checkInsOn(day: Long): Int = checkIns[day]?.size ?: 0

    val requiredPerDay: Int
        get() = when (val f = frequency) {
            Frequency.Daily -> 1
            is Frequency.Hourly -> f.hours.count()
        }

    /** A day counts only when every required check-in is there. */
    fun isDayComplete(day: Long): Boolean = checkInsOn(day) >= requiredPerDay

    /**
     * Full days in a row. Today counts if it's already complete; if not, the streak runs up to
     * yesterday, because today isn't over yet.
     */
    fun streak(today: Long): Int {
        var day = if (isDayComplete(today)) today else today - 1
        var count = 0
        while (isDayComplete(day)) {
            count++
            day--
        }
        return count
    }
}
