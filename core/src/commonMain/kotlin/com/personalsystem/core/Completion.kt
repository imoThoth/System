package com.personalsystem.core

/** What the quest complete screen shows: the quest, its loot, and XP before and after. */
data class Completion(val task: Task, val reward: Reward, val xpBefore: Long, val xpAfter: Long) {
    val levelBefore: Long get() = Levels.level(xpBefore)
    val levelAfter: Long get() = Levels.level(xpAfter)
    val leveledUp: Boolean get() = levelAfter > levelBefore
}