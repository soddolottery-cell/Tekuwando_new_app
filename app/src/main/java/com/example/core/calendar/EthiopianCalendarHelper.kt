package com.example.core.calendar

import com.example.core.network.EthiopianCalendarInfo
import com.example.core.network.PortalJsonParsers
import java.util.Calendar
import java.util.TimeZone

/**
 * Deterministic Gregorian <-> Ethiopian calendar converter using Julian Day Number (JDN)
 * anchored to Addis Ababa timezone (EAT, UTC+3) so dual calendar dates work offline & online.
 */
object EthiopianCalendarHelper {
    private const val ETHIOPIAN_EPOCH_OFFSET = 1723856L

    private val ethiopianWeekdays = listOf(
        Calendar.SUNDAY to "Ehud",
        Calendar.MONDAY to "Segno",
        Calendar.TUESDAY to "Maksegno",
        Calendar.WEDNESDAY to "Erob",
        Calendar.THURSDAY to "Hamus",
        Calendar.FRIDAY to "Arb",
        Calendar.SATURDAY to "Kidame"
    ).toMap()

    fun today(nowMillis: Long = System.currentTimeMillis()): EthiopianCalendarInfo {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Africa/Addis_Ababa")).apply {
            timeInMillis = nowMillis
        }
        val gYear = cal.get(Calendar.YEAR)
        val gMonth = cal.get(Calendar.MONTH) + 1
        val gDay = cal.get(Calendar.DAY_OF_MONTH)
        val dayOfWeekInt = cal.get(Calendar.DAY_OF_WEEK)
        val (eYear, eMonth, eDay) = gregorianToEthiopian(gYear, gMonth, gDay)
        val eMonthName = PortalJsonParsers.ethiopianMonthName(eMonth).ifBlank { "Meskerem" }
        val dayName = ethiopianWeekdays[dayOfWeekInt].orEmpty()
        val gregorianFormatted = String.format(java.util.Locale.US, "%04d-%02d-%02d", gYear, gMonth, gDay)
        return EthiopianCalendarInfo(
            formattedDate = "$eMonthName $eDay, $eYear E.C.",
            day = eDay,
            month = eMonth,
            monthName = eMonthName,
            year = eYear,
            dayOfWeek = dayName,
            gregorianDate = gregorianFormatted
        )
    }

    fun gregorianToEthiopian(year: Int, month: Int, day: Int): Triple<Int, Int, Int> {
        val jdn = gregorianToJdn(year, month, day)
        val r = (jdn - ETHIOPIAN_EPOCH_OFFSET).mod(1461L)
        val n = (r % 365L) + 365L * (r / 1460L)
        val ethYear = (4L * ((jdn - ETHIOPIAN_EPOCH_OFFSET) / 1461L) + r / 365L - r / 1460L).toInt()
        val ethMonth = (n / 30L).toInt() + 1
        val ethDay = (n % 30L).toInt() + 1
        return Triple(ethYear, ethMonth.coerceIn(1, 13), ethDay.coerceIn(1, 30))
    }

    fun ethiopianToGregorian(ethYear: Int, ethMonth: Int, ethDay: Int): Triple<Int, Int, Int> {
        val jdn = ethiopianToJdn(ethYear, ethMonth, ethDay)
        return jdnToGregorian(jdn)
    }

    fun isEthiopianLeapYear(ethYear: Int): Boolean = (ethYear % 4) == 3

    fun daysInEthiopianMonth(ethYear: Int, ethMonth: Int): Int =
        if (ethMonth == 13) (if (isEthiopianLeapYear(ethYear)) 6 else 5) else 30

    fun formatDualDate(isoDate: String): Pair<String, String>? {
        val parts = isoDate.trim().split("-")
        if (parts.size != 3) return null
        val gYear = parts[0].toIntOrNull() ?: return null
        val gMonth = parts[1].toIntOrNull() ?: return null
        val gDay = parts[2].toIntOrNull() ?: return null
        if (gMonth !in 1..12 || gDay !in 1..31) return null
        val months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val gregorianLabel = "${months[gMonth - 1]} $gDay, $gYear"
        val (eYear, eMonth, eDay) = gregorianToEthiopian(gYear, gMonth, gDay)
        val eMonthName = PortalJsonParsers.ethiopianMonthName(eMonth).ifBlank { "Meskerem" }
        val ethiopianLabel = "$eMonthName $eDay, $eYear E.C."
        return gregorianLabel to ethiopianLabel
    }

    private fun ethiopianToJdn(ethYear: Int, ethMonth: Int, ethDay: Int): Long {
        val y = ethYear.toLong()
        val m = ethMonth.toLong()
        val d = ethDay.toLong()
        return (ETHIOPIAN_EPOCH_OFFSET + 365L) +
            365L * (y - 1L) +
            (y / 4L) +
            30L * m +
            d - 31L
    }

    private fun jdnToGregorian(jdn: Long): Triple<Int, Int, Int> {
        val r = jdn + 68569L
        val n = (4L * r) / 146097L
        val r1 = r - (146097L * n + 3L) / 4L
        val i = (4000L * (r1 + 1L)) / 1461001L
        val r2 = r1 - (1461L * i) / 4L + 31L
        val j = (80L * r2) / 2447L
        val day = (r2 - (2447L * j) / 80L).toInt()
        val r3 = j / 11L
        val month = (j + 2L - 12L * r3).toInt()
        val year = (100L * (n - 49L) + i + r3).toInt()
        return Triple(year, month, day)
    }

    private fun gregorianToJdn(year: Int, month: Int, day: Int): Long {
        val a = (14 - month) / 12
        val y = year + 4800 - a
        val m = month + 12 * a - 3
        return day.toLong() +
            ((153L * m + 2L) / 5L) +
            365L * y +
            (y / 4L) -
            (y / 100L) +
            (y / 400L) -
            32045L
    }
}
