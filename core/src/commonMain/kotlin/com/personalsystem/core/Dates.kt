package com.personalsystem.core

data class CivilDate(val year: Int, val month: Int, val day: Int)

/** Dates are stored as epoch days (days since 1 Jan 1970). These turn them into calendar dates and back. */
object Dates {
    private val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    private val WEEKDAYS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    fun toCivil(epochDay: Long): CivilDate {
        val z = epochDay + 719_468
        val era = (if (z >= 0) z else z - 146_096) / 146_097
        val doe = z - era * 146_097
        val yoe = (doe - doe / 1_460 + doe / 36_524 - doe / 146_096) / 365
        val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
        val mp = (5 * doy + 2) / 153
        val day = doy - (153 * mp + 2) / 5 + 1
        val month = if (mp < 10) mp + 3 else mp - 9
        val year = yoe + era * 400 + if (month <= 2) 1 else 0
        return CivilDate(year.toInt(), month.toInt(), day.toInt())
    }

    fun fromCivil(year: Int, month: Int, day: Int): Long {
        val y = (if (month <= 2) year - 1 else year).toLong()
        val era = (if (y >= 0) y else y - 399) / 400
        val yoe = y - era * 400
        val mp = (month + 9) % 12
        val doy = (153 * mp + 2) / 5 + day - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146_097 + doe - 719_468
    }

    /** 0 = Monday ... 6 = Sunday. */
    fun weekday(epochDay: Long): Int = (((epochDay + 3) % 7 + 7) % 7).toInt()

    /** The Monday of the week containing [epochDay]. */
    fun weekStart(epochDay: Long): Long = epochDay - weekday(epochDay)

    /** "Mon 7 Dec" */
    fun short(epochDay: Long): String {
        val c = toCivil(epochDay)
        return "${WEEKDAYS[weekday(epochDay)]} ${c.day} ${MONTHS[c.month - 1]}"
    }

    /** "2026-12-07" */
    fun iso(epochDay: Long): String {
        val c = toCivil(epochDay)
        return "${c.year}-${c.month.toString().padStart(2, '0')}-${c.day.toString().padStart(2, '0')}"
    }

    /** Reads "2026-12-07". Returns null for anything that isn't a real date, such as 2026-02-30. */
    fun parseIso(text: String): Long? {
        val m = Regex("""(\d{4})-(\d{2})-(\d{2})""").matchEntire(text.trim()) ?: return null
        val (y, mo, d) = m.destructured.toList().map { it.toInt() }
        if (mo !in 1..12 || d !in 1..31) return null
        val day = fromCivil(y, mo, d)
        return if (toCivil(day) == CivilDate(y, mo, d)) day else null
    }
}