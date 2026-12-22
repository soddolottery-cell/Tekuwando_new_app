package com.example.ui.screens.student

import com.example.core.calendar.EthiopianCalendarHelper
import com.example.core.network.BillingCycleStatus
import com.example.core.network.CurrentPeriodFeeState
import com.example.core.network.EthiopianCalendarInfo
import com.example.core.network.PaymentSubmission
import com.example.core.network.PortalJsonParsers
import com.example.core.network.SubmissionStatus
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Shared sealed UI state contract for Progress & Payments screens.
 */
sealed interface AcademyScreenState<out T> {
    data object Loading : AcademyScreenState<Nothing>
    data class Content<T>(val data: T) : AcademyScreenState<T>
    data class Empty(val message: String) : AcademyScreenState<Nothing>
    data class Error(val message: String) : AcademyScreenState<Nothing>
    data class Offline<T>(val data: T?, val savedAgoLabel: String) : AcademyScreenState<T>
}

/**
 * Canonical student monthly fee state driving the single tonal status panel.
 */
enum class PaymentState {
    PAID,
    DUE,
    OVERDUE,
    UNDER_REVIEW,
    REJECTED,
    NO_FEE
}

/**
 * Clean, deterministic ETB currency formatter used across Payments, Receipts, and Progress.
 */
object EtbFormatter {
    fun format(amount: Double, currency: String = "ETB", showDecimalsIfNeeded: Boolean = true): String {
        val code = currency.trim().ifBlank { "ETB" }.uppercase(Locale.US)
        val hasFraction = showDecimalsIfNeeded && abs(amount - amount.roundToLong()) > 0.005
        val nf = NumberFormat.getNumberInstance(Locale.US).apply {
            isGroupingUsed = true
            minimumFractionDigits = if (hasFraction) 2 else 0
            maximumFractionDigits = if (hasFraction) 2 else 0
        }
        return "${nf.format(amount)} $code"
    }

    fun formatPlain(amount: Double): String {
        val hasFraction = abs(amount - amount.roundToLong()) > 0.005
        val nf = NumberFormat.getNumberInstance(Locale.US).apply {
            isGroupingUsed = true
            minimumFractionDigits = if (hasFraction) 2 else 0
            maximumFractionDigits = if (hasFraction) 2 else 0
        }
        return nf.format(amount)
    }

    fun formatProgressSummary(paidTotal: Double, expectedTotal: Double, currency: String = "ETB"): String {
        return "${formatPlain(paidTotal)} of ${format(expectedTotal, currency)} paid so far"
    }
}

/**
 * Formats bank/mobile-money transaction references without monospace fonts or '#' prefixes.
 * Example: "#4D3EFFCD" -> display "4D3E FFCD", raw copy value "4D3EFFCD".
 */
object ReferenceFormatter {
    fun normalize(raw: String): String =
        raw.trim().removePrefix("#").replace(Regex("\\s+"), "").uppercase(Locale.US)

    fun formatGrouped(raw: String): String {
        val clean = normalize(raw)
        if (clean.isEmpty()) return ""
        return clean.chunked(4).joinToString(" ")
    }

    fun isValid(raw: String): Boolean = normalize(raw).length >= 5

    fun pickBest(bankReference: String, submissionId: String): String {
        val ref = normalize(bankReference)
        if (ref.isNotBlank()) return ref
        val id = normalize(submissionId)
        return if (id.length > 12) id.take(8) else id
    }
}

/**
 * Single Ethiopian/Gregorian date formatter honoring the user's Settings calendar toggle.
 * Never exposes raw ISO-8601 strings ("2026-12-17") in the UI.
 */
object EthiopianDateFormatter {
    private val addisTz: TimeZone = TimeZone.getTimeZone("Africa/Addis_Ababa")
    private val gregMonthsShort = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

    /**
     * Parses ISO date/timestamp strings (with or without time/offset) into epoch millis.
     */
    fun parseEpochMillis(raw: String): Long? {
        val s = raw.trim()
        if (s.isEmpty()) return null
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd HH:mm",
            "yyyy-MM-dd"
        )
        for (p in patterns) {
            val fmt = SimpleDateFormat(p, Locale.US).apply {
                isLenient = false
                timeZone = if (p.endsWith("'Z'")) TimeZone.getTimeZone("UTC") else addisTz
            }
            val parsed = runCatching { fmt.parse(s) }.getOrNull()
            if (parsed != null) return parsed.time
        }
        val dateOnly = s.take(10)
        if (dateOnly.length == 10 && dateOnly[4] == '-' && dateOnly[7] == '-') {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                isLenient = false
                timeZone = addisTz
            }
            return runCatching { fmt.parse(dateOnly)?.time }.getOrNull()
        }
        return null
    }

    /**
     * Returns (primaryDate, secondaryDate) formatted for the chosen calendar setting.
     * Example (useEthiopian = true): ("Tahsas 8, 2019 E.C.", "Dec 17, 2026")
     */
    fun formatDatePair(rawIsoOrTimestamp: String, useEthiopian: Boolean): Pair<String, String>? {
        val millis = parseEpochMillis(rawIsoOrTimestamp) ?: return null
        val cal = Calendar.getInstance(addisTz).apply { timeInMillis = millis }
        val gy = cal.get(Calendar.YEAR)
        val gm = cal.get(Calendar.MONTH) + 1
        val gd = cal.get(Calendar.DAY_OF_MONTH)
        val greg = "${gregMonthsShort.getOrElse(gm - 1) { "Jan" }} $gd, $gy"
        val (ey, em, ed) = EthiopianCalendarHelper.gregorianToEthiopian(gy, gm, gd)
        val eMonthName = PortalJsonParsers.ethiopianMonthName(em).ifBlank { "Meskerem" }
        val eth = "$eMonthName $ed, $ey E.C."
        return if (useEthiopian) eth to greg else greg to eth
    }

    fun formatPrimaryDate(rawIsoOrTimestamp: String, useEthiopian: Boolean, fallback: String = "Date unavailable"): String =
        formatDatePair(rawIsoOrTimestamp, useEthiopian)?.first ?: fallback

    fun formatShortMonthDay(rawIsoOrTimestamp: String, useEthiopian: Boolean): String {
        val millis = parseEpochMillis(rawIsoOrTimestamp) ?: return ""
        val cal = Calendar.getInstance(addisTz).apply { timeInMillis = millis }
        val gy = cal.get(Calendar.YEAR)
        val gm = cal.get(Calendar.MONTH) + 1
        val gd = cal.get(Calendar.DAY_OF_MONTH)
        return if (useEthiopian) {
            val (_, em, ed) = EthiopianCalendarHelper.gregorianToEthiopian(gy, gm, gd)
            val mName = PortalJsonParsers.ethiopianMonthName(em).ifBlank { "Meskerem" }
            "$mName $ed"
        } else {
            "${gregMonthsShort.getOrElse(gm - 1) { "Jan" }} $gd"
        }
    }

    fun formatDateTime(rawIsoOrTimestamp: String, useEthiopian: Boolean): Pair<String, String>? {
        val millis = parseEpochMillis(rawIsoOrTimestamp) ?: return null
        val pair = formatDatePair(rawIsoOrTimestamp, useEthiopian) ?: return null
        val hasTime = rawIsoOrTimestamp.contains("T") || rawIsoOrTimestamp.contains(":")
        if (!hasTime) return pair
        val timeFmt = SimpleDateFormat("h:mm a", Locale.US).apply { timeZone = addisTz }
        val timeText = timeFmt.format(millis)
        return "${pair.first} · $timeText" to "${pair.second} · $timeText"
    }

    fun monthName(ethiopianMonth: Int): String =
        PortalJsonParsers.ethiopianMonthName(ethiopianMonth.coerceIn(1, 13)).ifBlank { "Month $ethiopianMonth" }

    fun monthShortName(ethiopianMonth: Int): String = when (ethiopianMonth) {
        1 -> "Mes"
        2 -> "Tik"
        3 -> "Hid"
        4 -> "Tah"
        5 -> "Tir"
        6 -> "Yek"
        7 -> "Meg"
        8 -> "Miy"
        9 -> "Gin"
        10 -> "Sen"
        11 -> "Ham"
        12 -> "Neh"
        else -> "Pag"
    }

    fun extractPaymentMethod(submission: PaymentSubmission): String {
        val hay = "${submission.notes} ${submission.bankReference} ${submission.fileName}".lowercase(Locale.US)
        return when {
            "telebirr" in hay -> "Telebirr"
            "cbe birr" in hay || "cbebirr" in hay -> "CBE Birr"
            "cbe" in hay || "commercial bank" in hay -> "CBE transfer"
            "awash" in hay -> "Awash Bank"
            "abyssinia" in hay || "boa" in hay -> "Bank of Abyssinia"
            "dashen" in hay -> "Dashen Bank"
            "cash" in hay -> "Cash"
            else -> "Bank transfer"
        }
    }

    fun computeDaysUntilEthDay(current: EthiopianCalendarInfo?, targetYear: Int, targetMonth: Int, targetDay: Int): Int? {
        val curYear = current?.year ?: return null
        val curMonth = current.month ?: return null
        val curDay = current.day ?: return null
        val (cgY, cgM, cgD) = EthiopianCalendarHelper.ethiopianToGregorian(curYear, curMonth, curDay)
        val (tgY, tgM, tgD) = EthiopianCalendarHelper.ethiopianToGregorian(targetYear, targetMonth, targetDay)
        val cCal = Calendar.getInstance(addisTz).apply { clear(); set(cgY, cgM - 1, cgD, 12, 0, 0) }
        val tCal = Calendar.getInstance(addisTz).apply { clear(); set(tgY, tgM - 1, tgD, 12, 0, 0) }
        return ((tCal.timeInMillis - cCal.timeInMillis) / 86_400_000L).toInt()
    }

    fun resolvePaymentState(
        billing: CurrentPeriodFeeState,
        rejectedSubmission: PaymentSubmission?,
        currentCalendar: EthiopianCalendarInfo?
    ): PaymentState {
        if (billing.feeAmount != null && billing.feeAmount <= 0.0) return PaymentState.NO_FEE
        return when (billing.status) {
            BillingCycleStatus.PAID -> PaymentState.PAID
            BillingCycleStatus.PENDING -> PaymentState.UNDER_REVIEW
            BillingCycleStatus.UNPAID -> {
                when {
                    rejectedSubmission != null && rejectedSubmission.status == SubmissionStatus.REJECTED -> PaymentState.REJECTED
                    billing.feeAmount == null -> PaymentState.NO_FEE
                    else -> {
                        val day = currentCalendar?.day ?: 1
                        if (day > 10) PaymentState.OVERDUE else PaymentState.DUE
                    }
                }
            }
        }
    }

    fun maskStudentName(fullName: String): String {
        val parts = fullName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        return when {
            parts.isEmpty() -> "Student"
            parts.size == 1 -> parts[0]
            else -> "${parts[0]} ${parts[1].first().uppercaseChar()}."
        }
    }
}

/**
 * Optional read-only provider interface for promotion requirement breakdowns.
 * Return empty list when the backend does not supply requirement breakdowns (never invent in production).
 */
data class BeltRequirementItem(
    val id: String,
    val label: String,
    val detail: String,
    val met: Boolean,
    val progressFraction: Float? = null,
    val actionLabel: String? = null
)

interface BeltRequirementProvider {
    fun requirementsFor(currentBelt: String, nextBelt: String): List<BeltRequirementItem>
}

object NoOpBeltRequirementProvider : BeltRequirementProvider {
    override fun requirementsFor(currentBelt: String, nextBelt: String): List<BeltRequirementItem> = emptyList()
}
