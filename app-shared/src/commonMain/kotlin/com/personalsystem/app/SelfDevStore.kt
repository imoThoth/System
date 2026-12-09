@file:OptIn(ExperimentalUuidApi::class)

package com.personalsystem.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.personalsystem.core.Frequency
import com.personalsystem.core.Habit
import com.personalsystem.core.ItemType
import com.personalsystem.core.SelfDev
import com.personalsystem.core.SelfDevItem
import com.personalsystem.core.SelfDevPort
import com.personalsystem.core.XpEvent
import com.personalsystem.core.XpRules
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Self development for the screens: types, items and check-ins from the port, with core's rules applied.
 * XP goes out through [recordXp] and [removeXp]; App sends it to the ledger and reloads the level.
 */
class SelfDevStore(
    private val port: SelfDevPort,
    private val recordXp: (List<XpEvent>) -> Unit,
    private val removeXp: (List<String>) -> Unit,
    private val today: () -> Long,
    private val hourNow: () -> Int,
    private val newId: (prefix: String) -> String = { "$it-" + Uuid.random() },
) {
    var types by mutableStateOf(emptyList<ItemType>()); private set
    var items by mutableStateOf(emptyList<SelfDevItem>()); private set

    /** Item id → day → hours checked in. */
    var checkIns by mutableStateOf(emptyMap<String, Map<Long, Set<Int>>>()); private set

    init { reload() }

    fun typeOf(item: SelfDevItem): ItemType = types.first { it.id == item.typeId }

    fun habitOf(item: SelfDevItem): Habit? = SelfDev.habitOf(item, checkIns[item.id].orEmpty())

    /** Adds a type. Returns the problems if it can't be saved. */
    fun createType(type: ItemType): List<String> {
        val withId = if (type.id.isBlank()) type.copy(id = newId("t")) else type
        val problems = withId.problems()
        if (problems.isNotEmpty()) return problems
        port.saveType(withId)
        reload()
        return emptyList()
    }

    /** Creates or updates an item. A blank id means new. Returns the problems if it can't be saved. */
    fun saveItem(item: SelfDevItem): List<String> {
        val withId = if (item.id.isBlank()) item.copy(id = newId("i")) else item
        val type = types.firstOrNull { it.id == withId.typeId } ?: return listOf("Pick a type.")
        val problems = SelfDev.problems(withId, type)
        if (problems.isNotEmpty()) return problems
        port.saveItem(withId)
        reload()
        return emptyList()
    }

    /** The step button. Reaching Done earns the step's XP, once. */
    fun cycleStep(itemId: String, index: Int) {
        val item = items.firstOrNull { it.id == itemId } ?: return
        val (updated, xp) = SelfDev.cycleStep(item, index)
        port.saveItem(updated)
        xp?.let { recordXp(listOf(it)) }
        reload()
    }

    /** What you wrote about a step. */
    fun saveRecord(itemId: String, index: Int, record: String) {
        val item = items.firstOrNull { it.id == itemId } ?: return
        port.saveItem(item.copy(steps = item.steps.toMutableList().also { it[index] = it[index].copy(record = record) }))
        reload()
    }

    /** Whether [hour] can be checked in or undone right now: today only, and never a future hour. */
    fun canCheckIn(item: SelfDevItem, hour: Int = 0): Boolean = when (val f = item.frequency) {
        null -> false
        Frequency.Daily -> true
        is Frequency.Hourly -> hour in f.hours && hour <= hourNow()
    }

    /** Check in, or undo the check-in, for today (and [hour] for an hourly habit). */
    fun toggleCheckIn(itemId: String, hour: Int = 0) {
        val item = items.firstOrNull { it.id == itemId } ?: return
        val habit = habitOf(item) ?: return
        if (!canCheckIn(item, hour)) return
        val h = if (habit.frequency is Frequency.Daily) 0 else hour
        val day = today()
        if (h in habit.checkIns[day].orEmpty()) {
            port.setCheckIn(itemId, day, h, done = false)
            removeXp(XpRules.undoKeys(habit, day, h))
        } else {
            val events = XpRules.checkIn(habit, day, h)
            port.setCheckIn(itemId, day, h, done = true)
            recordXp(events)
        }
        reload()
    }

    private fun reload() {
        types = port.types()
        items = port.items()
        checkIns = items.associate { it.id to port.checkIns(it.id) }
    }
}