package com.personalsystem.core

/** Port: shows a notification on the device. Desktop and Android each have their own adapter. */
fun interface Notifier {
    fun notify(title: String, message: String)
}

/** A reminder to show. [key] makes it show once. */
data class Reminder(val key: String, val title: String, val message: String)

object Reminders {
    /** Daily habits are reminded from this hour if not checked in. */
    const val DAILY_HOUR = 20

    /** From this minute, an hourly habit not yet checked in gets a last call. */
    const val LAST_CALL_MINUTE = 50

    /** The reminders due at [hour]:[minute] on [day]. [checkIns] is item id → day → hours. */
    fun due(
        items: List<SelfDevItem>,
        checkIns: Map<String, Map<Long, Set<Int>>>,
        day: Long,
        hour: Int,
        minute: Int,
    ): List<Reminder> = items.mapNotNull { item ->
        val done = checkIns[item.id]?.get(day).orEmpty()
        when (val f = item.frequency) {
            null -> null
            Frequency.Daily ->
                if (hour >= DAILY_HOUR && 0 !in done)
                    Reminder("daily:${item.id}:$day", item.title, "You haven't checked in today. Keep the streak going!")
                else null
            is Frequency.Hourly -> when {
                hour !in f.hours || hour in done -> null
                minute >= LAST_CALL_MINUTE ->
                    Reminder("last:${item.id}:$day:$hour", item.title, "Last call: check in for $hour:00 before the hour ends.")
                else ->
                    Reminder("hour:${item.id}:$day:$hour", item.title, "Time to check in for $hour:00.")
            }
        }
    }
}