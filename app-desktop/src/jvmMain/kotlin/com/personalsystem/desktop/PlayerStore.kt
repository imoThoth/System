package com.personalsystem.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.personalsystem.core.Badges
import com.personalsystem.core.Notifier
import com.personalsystem.core.Streaks
import com.personalsystem.core.XpEntry
import com.personalsystem.data.ProgressRepository

/**
 * The player: streak (any day you earned XP), badges, and today's XP log.
 * Call [refresh] after XP changes; it awards new badges and announces them once.
 */
class PlayerStore(
    private val progress: ProgressRepository,
    private val notifier: Notifier,
    private val clock: () -> Long,
    private val epochDayOf: (millis: Long) -> Long,
    private val startOfDay: (epochDay: Long) -> Long,
) {
    var streak by mutableStateOf(0); private set
    var badges by mutableStateOf(emptyMap<String, Long>()); private set
    var todayLog by mutableStateOf(emptyList<XpEntry>()); private set

    val todayXp: Long get() = todayLog.sumOf { it.xp }

    init { refresh() }

    fun refresh() {
        val now = clock()
        val today = epochDayOf(now)
        val days = progress.activityTimes().map(epochDayOf).toSet()
        streak = Streaks.current(days, today)

        val fresh = progress.awardBadges(Badges.earnedBy(days).map { it.id }, now)
        fresh.mapNotNull { id -> Badges.all.firstOrNull { it.id == id } }
            .forEach { notifier.notify("Badge unlocked: ${it.name}", it.description) }

        badges = progress.earnedBadges()
        todayLog = progress.log(from = startOfDay(today))
    }
}