package com.personalsystem.desktop

import com.personalsystem.core.XpEvent
import com.personalsystem.data.DesktopDatabase
import com.personalsystem.data.ProgressRepository
import kotlin.test.Test
import kotlin.test.assertEquals

private const val DAY = 24 * 60 * 60_000L

class PlayerStoreTest {
    private val progress = ProgressRepository(DesktopDatabase.inMemory())
    private val notifications = mutableListOf<String>()
    private var now = 6 * DAY + 1_000

    private fun newStore() = PlayerStore(
        progress = progress,
        notifier = { title, _ -> notifications += title },
        clock = { now },
        epochDayOf = { Math.floorDiv(it, DAY) },
        startOfDay = { it * DAY },
    )

    private fun earnOn(day: Long) = progress.record(listOf(XpEvent("habit:read:$day", 10)), at = day * DAY + 500)

    @Test
    fun sevenDaysOfXpIsAStreakAndABadgeAnnouncedOnce() {
        (0L..6L).forEach(::earnOn)
        val store = newStore()
        assertEquals(7, store.streak)
        assertEquals(setOf("streak-7"), store.badges.keys)
        assertEquals(listOf("Badge unlocked: On a roll"), notifications)

        store.refresh()
        assertEquals(1, notifications.size) // not announced again
    }

    @Test
    fun theLogAndTodaysXpAreOnlyToday() {
        earnOn(5)
        earnOn(6)
        val store = newStore()
        assertEquals(listOf("habit:read:6"), store.todayLog.map { it.key })
        assertEquals(10, store.todayXp)
    }

    @Test
    fun aBadgeStaysEvenIfTheStreakBreaks() {
        (0L..6L).forEach(::earnOn)
        val store = newStore()
        now = 20 * DAY
        store.refresh()
        assertEquals(0, store.streak)
        assertEquals(setOf("streak-7"), store.badges.keys)
    }
}