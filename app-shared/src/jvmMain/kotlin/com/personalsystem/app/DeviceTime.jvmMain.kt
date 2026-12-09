package com.personalsystem.app

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val hhmm = DateTimeFormatter.ofPattern("HH:mm")
private fun zoned(millis: Long) = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())

actual fun deviceNow(): Long = System.currentTimeMillis()
actual fun deviceEpochDay(millis: Long): Long = zoned(millis).toLocalDate().toEpochDay()
actual fun deviceStartOfDay(epochDay: Long): Long =
    LocalDate.ofEpochDay(epochDay).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
actual fun deviceHour(millis: Long): Int = zoned(millis).hour
actual fun deviceMinute(millis: Long): Int = zoned(millis).minute
actual fun deviceTimeOfDay(millis: Long): String = zoned(millis).format(hhmm)
