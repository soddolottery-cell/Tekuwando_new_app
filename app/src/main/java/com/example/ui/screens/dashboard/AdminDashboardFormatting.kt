package com.example.ui.screens.dashboard

import com.example.core.calendar.EthiopianCalendarHelper
import com.example.core.network.AnnouncementTimeUtils
import com.example.core.network.PortalJsonParsers
import com.example.core.network.TrainingScheduleItem
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Pure formatting, grouping, calendar, and currency helpers for the Admin Dashboard.
 * Never returns raw ISO dates for user-visible copy.
 */
object AdminDashboardFormatting {

    private val eatTimeZone: TimeZone = TimeZone.getTimeZone("Africa/Addis_Ababa")

    fun formatEtb(amount: Double, currency: String = "ETB", showSymbolAfter: Boolean = true): String {
        val formatter = NumberFormat.getIntegerInstance(Locale.US)
        val formatted = formatter.format(kotlin.math.round(amount).toLong())
        return if (showSymbolAfter) "$formatted $currency" else formatted
    }

    fun formatEtbPlain(amount: Double): String {
        return NumberFormat.getIntegerInstance(Locale.US).format(kotlin.math.round(amount).toLong())
    }

    fun formatEffectiveDate(rawDate: String, useEthiopian: Boolean): String {
        val iso = rawDate.trim().substringBefore('T').take(10)
        val parts = iso.split("-")
        if (parts.size == 3) {
            val y = parts[0].toIntOrNull()
            val m = parts[1].toIntOrNull()
            val d = parts[2].toIntOrNull()
            if (y != null && m != null && d != null && m in 1..12 && d in 1..31) {
                if (useEthiopian) {
                    val (_, ethM, ethD) = EthiopianCalendarHelper.gregorianToEthiopian(y, m, d)
                    val monthName = PortalJsonParsers.ethiopianMonthName(ethM).ifBlank { "Meskerem" }
                    return "$monthName $ethD"
                }
                val months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
                return "${months[m - 1]} $d"
            }
        }
        return rawDate.trim().ifBlank { "upcoming cycle" }
    }

    fun formatActivityDate(
        rawTimestamp: String,
        useEthiopian: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<String, String> {
        val epochMs = AnnouncementTimeUtils.parseTimestampEpochMs(rawTimestamp)
            ?: parseIsoDateMidnight(rawTimestamp)
            ?: return "Earlier" to "Recent"

        val diffMs = (nowMillis - epochMs).coerceAtLeast(0L)
        val minutes = diffMs / 60_000L
        val hours = diffMs / 3_600_000L
        val days = daysBetweenEat(epochMs, nowMillis)

        val relative = when {
            minutes < 2L -> "Just now"
            minutes < 60L -> "$minutes m ago"
            hours < 24L && days == 0 -> "$hours h ago"
            days == 1 -> "Yesterday"
            days in 2..6 -> "$days d ago"
            else -> formatCalendarLabel(epochMs, useEthiopian)
        }

        val group = when {
            days <= 0 -> "Today"
            days == 1 -> "Yesterday"
            else -> "Earlier"
        }
        return group to relative
    }

    fun formatShortEventDate(
        rawTimestamp: String,
        useEthiopian: Boolean
    ): String {
        val epochMs = AnnouncementTimeUtils.parseTimestampEpochMs(rawTimestamp)
            ?: parseIsoDateMidnight(rawTimestamp)
            ?: return ""
        return formatCalendarLabel(epochMs, useEthiopian)
    }

    fun daysUntil(rawTimestamp: String, nowMillis: Long = System.currentTimeMillis()): Int? {
        val epochMs = AnnouncementTimeUtils.parseTimestampEpochMs(rawTimestamp)
            ?: parseIsoDateMidnight(rawTimestamp)
            ?: return null
        return daysBetweenEat(nowMillis, epochMs)
    }

    fun formatCalendarLabel(epochMs: Long, useEthiopian: Boolean): String {
        val cal = Calendar.getInstance(eatTimeZone).apply { timeInMillis = epochMs }
        val gy = cal.get(Calendar.YEAR)
        val gm = cal.get(Calendar.MONTH) + 1
        val gd = cal.get(Calendar.DAY_OF_MONTH)
        return if (useEthiopian) {
            val (_, em, ed) = EthiopianCalendarHelper.gregorianToEthiopian(gy, gm, gd)
            val mName = PortalJsonParsers.ethiopianMonthName(em).ifBlank { "Meskerem" }
            "$mName $ed"
        } else {
            SimpleDateFormat("MMM d", Locale.US).apply { timeZone = eatTimeZone }.format(cal.time)
        }
    }

    fun formatSavedAgo(lastSyncedMs: Long, nowMillis: Long = System.currentTimeMillis()): String {
        if (lastSyncedMs <= 0L) return "earlier"
        val mins = ((nowMillis - lastSyncedMs).coerceAtLeast(0L) / 60_000L).toInt()
        return when {
            mins < 1 -> "just now"
            mins < 60 -> "$mins min ago"
            else -> "${mins / 60} h ago"
        }
    }

    fun initialsFor(name: String): String {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        return when {
            parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
            parts.size == 1 -> parts[0].take(2).uppercase(Locale.US)
            else -> "BT"
        }
    }

    fun matchesDayOfWeek(scheduleDay: String, calendarDayOfWeek: Int): Boolean {
        val d = scheduleDay.trim().lowercase(Locale.US)
        if (d.isBlank()) return false
        return when (calendarDayOfWeek) {
            Calendar.SUNDAY -> d.startsWith("sun") || d.contains("ehud")
            Calendar.MONDAY -> d.startsWith("mon") || d.contains("segno")
            Calendar.TUESDAY -> d.startsWith("tue") || d.contains("maksegno")
            Calendar.WEDNESDAY -> d.startsWith("wed") || d.contains("erob")
            Calendar.THURSDAY -> d.startsWith("thu") || d.contains("hamus")
            Calendar.FRIDAY -> d.startsWith("fri") || d.contains("arb")
            Calendar.SATURDAY -> d.startsWith("sat") || d.contains("kidame")
            else -> false
        }
    }

    fun findNextClassSummary(
        schedule: List<TrainingScheduleItem>,
        todayDayOfWeek: Int
    ): String? {
        if (schedule.isEmpty()) return null
        val order = (1..7).map { offset -> ((todayDayOfWeek - 1 + offset) % 7) + 1 }
        for (day in order) {
            val match = schedule.firstOrNull { matchesDayOfWeek(it.dayOfWeek, day) }
            if (match != null) {
                val startTime = match.timeRange.substringBefore("-").substringBefore("–").trim()
                return "${match.dayOfWeek.trim()} $startTime".trim()
            }
        }
        val fallback = schedule.first()
        val startTime = fallback.timeRange.substringBefore("-").substringBefore("–").trim()
        return "${fallback.dayOfWeek.trim()} $startTime".trim()
    }

    /**
     * Parses raw ISO date string or timestamp into start-of-day EAT milliseconds.
     */
    private fun parseIsoDateMidnight(raw: String): Long? {
        val dateOnly = raw.trim().substringBefore('T').take(10)
        if (dateOnly.length != 10 || dateOnly[4] != '-' || dateOnly[7] != '-') return null
        val y = dateOnly.substring(0, 4).toIntOrNull() ?: return null
        val m = dateOnly.substring(5, 7).toIntOrNull() ?: return null
        val d = dateOnly.substring(8, 10).toIntOrNull() ?: return null
        if (m !in 1..12 || d !in 1..31) return null
        return Calendar.getInstance(eatTimeZone).apply {
            clear()
            set(y, m - 1, d, 0, 0, 0)
        }.timeInMillis
    }

    private fun daysBetweenEat(startMs: Long, endMs: Long): Int {
        val startCal = Calendar.getInstance(eatTimeZone).apply {
            timeInMillis = startMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val endCal = Calendar.getInstance(eatTimeZone).apply {
            timeInMillis = endMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return ((endCal.timeInMillis - startCal.timeInMillis) / 86_400_000L).toInt()
    }
}
