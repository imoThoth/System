package com.personalsystem.core

object Streaks {
    /**
     * Days in a row with something done. Today counts once it has something; until then the
     * streak runs to yesterday, because today isn't over yet.
     */
    fun current(activeDays: Set<Long>, today: Long): Int {
        var day = if (today in activeDays) today else today - 1
        var count = 0
        while (day in activeDays) {
            count++
            day--
        }
        return count
    }
}