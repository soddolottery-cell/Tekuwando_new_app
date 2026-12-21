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
