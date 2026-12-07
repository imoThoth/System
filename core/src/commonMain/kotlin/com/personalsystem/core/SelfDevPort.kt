package com.personalsystem.core

/** Port: where self development types, items and check-ins come from and go to. */
interface SelfDevPort {
    /** The starting types plus any you added. */
    fun types(): List<ItemType>
    fun items(): List<SelfDevItem>

    /** Day → the hours checked in (0 for a daily habit). */
    fun checkIns(itemId: String): Map<Long, Set<Int>>

    fun saveType(type: ItemType)

    /** Creates the item, or updates it. Check-ins are kept. */
    fun saveItem(item: SelfDevItem)

    fun setCheckIn(itemId: String, day: Long, hour: Int, done: Boolean)
}