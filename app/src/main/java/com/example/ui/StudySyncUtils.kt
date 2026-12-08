package com.example.ui

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object StudySyncUtils {
    val DAYS_OF_WEEK = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    val SUBJECT_CATEGORIES = listOf("Computer Science", "Mathematics", "Biology", "Writing")
    val TASK_CATEGORIES = listOf("All", "Study", "Assignment", "Examination", "Personal")
    val TASK_PRIORITIES = listOf("High", "Medium", "Low")

    fun greetingForName(fullName: String): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val prefix = when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
        val firstName = fullName.trim().split(" ").firstOrNull()?.takeIf { it.isNotEmpty() } ?: "Student"
        return "$prefix, $firstName!"
    }

    fun formattedTodayDate(): String {
        val sdf = SimpleDateFormat("EEEE, MMM d, yyyy", Locale.US)
        return sdf.format(Calendar.getInstance().time)
    }

    /** 0 = Mon .. 6 = Sun based on the device's real local calendar day. */
    fun todayDayIndex(): Int {
        return when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            Calendar.SUNDAY -> 6
            else -> 0
        }
    }

    fun todayShortDayName(): String = DAYS_OF_WEEK[todayDayIndex()]

    fun initialsFor(name: String): String {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return when {
            parts.isEmpty() -> "ST"
            parts.size == 1 -> parts[0].take(2).uppercase(Locale.US)
            else -> "${parts.first().first()}${parts.last().first()}".uppercase(Locale.US)
        }
    }

    fun toMinutes(hhmm: String): Int {
        val parts = hhmm.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return h * 60 + m
    }

    fun durationHours(start: String, end: String): Float {
        val mins = toMinutes(end) - toMinutes(start)
        return if (mins > 0) mins / 60f else 0f
    }

    fun formatTime12(hhmm: String): String {
        val parts = hhmm.split(":")
        val hRaw = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val mStr = parts.getOrNull(1)?.padStart(2, '0') ?: "00"
        val ampm = if (hRaw >= 12) "PM" else "AM"
        val h12 = (hRaw % 12).let { if (it == 0) 12 else it }
        return "$h12:$mStr $ampm"
    }

    fun formatCountdown(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val m = safe / 60
        val s = safe % 60
        return "%02d:%02d".format(Locale.US, m, s)
    }

    /**
     * Local calendar day index (days since 1970-01-01 in the user's local time zone),
     * compatible with minSdk 24 without java.time desugaring.
     */
    fun currentLocalEpochDay(): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val offsetMillis = cal.timeZone.getOffset(cal.timeInMillis)
        return (cal.timeInMillis + offsetMillis) / 86_400_000L
    }

    fun formatOffsetDate(offsetDays: Int): String {
        return when (offsetDays) {
            0 -> "Today"
            1 -> "Tomorrow"
            -1 -> "Yesterday"
            else -> {
                val cal = Calendar.getInstance()
                cal.add(Calendar.DAY_OF_YEAR, offsetDays)
                SimpleDateFormat("EEE, MMM d", Locale.US).format(cal.time)
            }
        }
    }

    const val HOURLY_REFRESH_THRESHOLD_MINUTES = 60
    const val HOURLY_REFRESH_MINUTES = 10

    /**
     * Number of mandatory 10-minute refresh periods triggered when a study/focus session exceeds 60 minutes.
     * E.g. 60m -> 0, 61..120m -> 1, 121..180m -> 2, etc.
     */
    fun hourlyRefreshCountForMinutes(minutes: Int): Int {
        return if (minutes > HOURLY_REFRESH_THRESHOLD_MINUTES) {
            (minutes - 1) / HOURLY_REFRESH_THRESHOLD_MINUTES
        } else {
            0
        }
    }

    fun formatDurationMinutes(minutes: Int): String {
        val safe = minutes.coerceAtLeast(0)
        val hours = safe / 60
        val rem = safe % 60
        return when {
            hours == 0 -> "${rem}m"
            rem == 0 -> "${hours}h"
            else -> "${hours}h ${rem}m"
        }
    }
}
