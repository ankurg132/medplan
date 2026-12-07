package com.example.medplan.data

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object DoseTiming {
    const val WINDOW_MS = 30 * 60 * 1000L
    const val SNOOZE_MS = 10 * 60 * 1000L
    const val AFTER_SNOOZE_MS = 15 * 60 * 1000L
}

object DayClock {
    fun dateOf(epoch: Long, zone: ZoneId = ZoneId.systemDefault()): LocalDate =
        Instant.ofEpochMilli(epoch).atZone(zone).toLocalDate()

    fun planEnd(today: LocalDate = LocalDate.now()): LocalDate =
        YearMonth.from(today).plusMonths(1).atEndOfMonth()

    fun startOfDay(date: LocalDate, zone: ZoneId = ZoneId.systemDefault()): Long =
        date.atStartOfDay(zone).toInstant().toEpochMilli()

    fun atMinutes(date: LocalDate, minutes: Int, zone: ZoneId = ZoneId.systemDefault()): Long =
        date.atStartOfDay(zone).plusMinutes(minutes.toLong()).toInstant().toEpochMilli()

    fun minutesOf(epoch: Long, zone: ZoneId = ZoneId.systemDefault()): Int {
        val time = Instant.ofEpochMilli(epoch).atZone(zone).toLocalTime()
        return time.hour * 60 + time.minute
    }

    fun formatTime(epoch: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        val time = Instant.ofEpochMilli(epoch).atZone(zone)
        return DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()).format(time)
    }

    fun formatMinutes(minutes: Int): String {
        val time = LocalTime.of(minutes / 60, minutes % 60)
        return DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()).format(time)
    }

    fun formatDate(date: LocalDate): String =
        DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault()).format(date)

    fun greeting(epoch: Long, zone: ZoneId = ZoneId.systemDefault()): String = when (minutesOf(epoch, zone)) {
        in 5 * 60 until 12 * 60 -> "Good morning"
        in 12 * 60 until 17 * 60 -> "Good afternoon"
        in 17 * 60 until 21 * 60 -> "Good evening"
        else -> "Good night"
    }

    fun reminderLabel(minutes: Int): String = when (minutes) {
        60 -> "1 hour reminder"
        else -> "$minutes min reminder"
    }

    fun countdown(now: Long, target: Long): String {
        val minutes = ((target - now) / 60_000L).coerceAtLeast(0)
        val hours = minutes / 60
        val rest = minutes % 60
        return when {
            target <= now -> "Due now"
            hours == 0L -> "in ${rest}m"
            rest == 0L -> "in ${hours}h"
            else -> "in ${hours}h ${rest}m"
        }
    }
}
