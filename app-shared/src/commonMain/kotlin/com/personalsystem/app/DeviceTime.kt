package com.personalsystem.app

/** The device's clock and time zone. Each platform supplies these. */
expect fun deviceNow(): Long
expect fun deviceEpochDay(millis: Long): Long
expect fun deviceStartOfDay(epochDay: Long): Long
expect fun deviceHour(millis: Long): Int
expect fun deviceMinute(millis: Long): Int
expect fun deviceTimeOfDay(millis: Long): String

fun deviceToday(): Long = deviceEpochDay(deviceNow())
