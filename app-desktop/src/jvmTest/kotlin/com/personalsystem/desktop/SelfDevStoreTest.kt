package com.personalsystem.desktop

import com.personalsystem.core.Frequency
import com.personalsystem.core.ItemType
import com.personalsystem.core.Measure
import com.personalsystem.core.PartStatus
import com.personalsystem.core.SelfDevItem
import com.personalsystem.core.Step
import com.personalsystem.data.DesktopDatabase
import com.personalsystem.data.SelfDevRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SelfDevStoreTest {
    private val ledger = mutableMapOf<String, Long>()
    private var day = 10L
    private var hour = 10
    private var ids = 0

    private val store = SelfDevStore(
        port = SelfDevRepository(DesktopDatabase.inMemory()),
        recordXp = { events -> events.forEach { ledger.putIfAbsent(it.key, it.xp) } },
        removeXp = { keys -> keys.forEach { ledger.remove(it) } },
        today = { day },
        hourNow = { hour },
        newId = { "$it${ids++}" },
    )

    private fun xp() = ledger.values.sum()

    @Test
    fun aNewItemGetsAnId() {
        assertTrue(store.saveItem(SelfDevItem("", "habits", "Read", frequency = Frequency.Daily)).isEmpty())
        assertEquals("i0", store.items.single().id)
    }

    @Test
    fun aBadItemIsRefused() {
        assertEquals(1, store.saveItem(SelfDevItem("", "books", "No chapters")).size)
        assertTrue(store.items.isEmpty())
    }

    @Test
    fun checkingInAndUndoing() {
        store.saveItem(SelfDevItem("h", "habits", "Read", frequency = Frequency.Daily))
        store.toggleCheckIn("h")
        assertEquals(10, xp())
        assertEquals(1, store.habitOf(store.items.single())!!.checkInsOn(day))

        store.toggleCheckIn("h")
        assertEquals(0, xp())
        assertEquals(0, store.habitOf(store.items.single())!!.checkInsOn(day))
    }

    @Test
    fun aFutureHourCannotBeCheckedIn() {
        store.saveItem(SelfDevItem("w", "habits", "Water", frequency = Frequency.Hourly(9, 12)))
        val item = store.items.single()
        assertTrue(store.canCheckIn(item, 10))
        assertFalse(store.canCheckIn(item, 11))
        store.toggleCheckIn("w", 11)
        assertEquals(0, xp())
    }

    @Test
    fun aStepReachingDoneEarnsXpOnce() {
        store.saveItem(SelfDevItem("b", "books", "Atomic Habits", steps = listOf(Step("One"))))
        repeat(2) { store.cycleStep("b", 0) }       // To do → In progress → Done
        assertEquals(PartStatus.DONE, store.items.single().steps[0].status)
        repeat(3) { store.cycleStep("b", 0) }       // → To do → In progress → Done again
        assertEquals(25, xp())
    }

    @Test
    fun aTypeYouAddIsListed() {
        val problems = store.createType(ItemType("", "Podcasts", Measure.STEPS, 0xFF00838F, "Episode"))
        assertTrue(problems.isEmpty())
        assertEquals("Podcasts", store.types.last().name)
    }
}