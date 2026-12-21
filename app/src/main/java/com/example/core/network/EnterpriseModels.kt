package com.example.core.network

enum class BillingCycleStatus(val label: String) {
    PAID("PAID"),
    PENDING("PENDING VERIFICATION"),
    UNPAID("UNPAID");

    companion object {
        fun fromRaw(raw: String?): BillingCycleStatus? {
            return when (raw?.trim()?.lowercase()) {
                "paid", "approved", "verified", "settled" -> PAID
                "pending", "pending_verification", "pending review", "under_review" -> PENDING
                "unpaid", "due", "overdue", "not_paid" -> UNPAID
                else -> null
            }
        }
    }
}

data class CurrentPeriodFeeState(
    val status: BillingCycleStatus,
    val periodLabel: String,
    val ethiopianMonth: Int?,
    val ethiopianYear: Int?,
    val feeAmount: Double?,
    val currency: String = "ETB",
    val matchingSubmission: PaymentSubmission? = null,
    val isPaymentLocked: Boolean,
    val statusMessage: String
)

enum class PaymentRecipientMode(val label: String) {
    SELF("Pay My Fee"),
    ANOTHER_STUDENT("Pay for Another Student")
}

data class BeneficiaryLookupResult(
    val studentId: String,
    val fullName: String,
    val belt: String = "White Belt",
    val status: StudentStatus = StudentStatus.ACTIVE,
    val isActive: Boolean = true,
    val currentBillingPeriod: String = "",
    val ethiopianMonth: Int? = null,
    val ethiopianYear: Int? = null,
    val monthlyFee: Double? = null,
    val currency: String = "ETB",
    val billingStatus: BillingCycleStatus = BillingCycleStatus.UNPAID,
    val eligibleForPayment: Boolean = true,
    val lockReason: String = "",
    val existingSubmissionSummary: String = ""
)

data class DuplicatePaymentAuditEntry(
    val id: String,
    val attemptedAt: String = "",
    val payerStudentId: String = "",
    val payerName: String = "",
    val beneficiaryStudentId: String = "",
    val beneficiaryName: String = "",
    val billingPeriodLabel: String = "",
    val bankReference: String = "",
    val reason: String = ""
)

enum class QuestionType(val apiValue: String, val label: String) {
    MCQ("MCQ", "Multiple Choice"),
    TRUE_FALSE("TRUE_FALSE", "True / False"),
    SHORT_ANSWER("SHORT_ANSWER", "Short Answer");

    companion object {
        fun fromRaw(raw: String?): QuestionType {
            return when (raw?.trim()?.uppercase()?.replace('-', '_')?.replace(' ', '_')) {
                "TRUE_FALSE", "BOOLEAN", "TF" -> TRUE_FALSE
                "SHORT_ANSWER", "TEXT", "ESSAY", "OPEN" -> SHORT_ANSWER
                else -> MCQ
            }
        }
    }
}

enum class OnlineExamStatus(val apiValue: String, val label: String) {
    AVAILABLE("available", "Available"),
    IN_PROGRESS("in_progress", "In Progress"),
    SUBMITTED("submitted", "Submitted"),
    UPCOMING("upcoming", "Upcoming"),
    CLOSED("closed", "Closed");

    companion object {
        fun fromRaw(raw: String?): OnlineExamStatus {
            return when (raw?.trim()?.lowercase()) {
                "in_progress", "started", "resumed" -> IN_PROGRESS
                "submitted", "completed", "graded", "expired" -> SUBMITTED
                "upcoming", "scheduled" -> UPCOMING
                "closed", "ended", "archived" -> CLOSED
                "available", "active", "open", "published" -> AVAILABLE
                else -> AVAILABLE
            }
        }
    }
}

data class OnlineExam(
    val id: String,
    val title: String,
    val category: String = "Belt Theory",
    val targetBelt: String = "",
    val instructions: String = "",
    val startAt: String = "",
    val closeAt: String = "",
    val durationMinutes: Int = 30,
    val totalQuestions: Int = 0,
    val totalMarks: Int = 100,
    val passingMarks: Int = 60,
    val status: OnlineExamStatus = OnlineExamStatus.AVAILABLE,
    val isPublished: Boolean = true,
    val attemptId: String = "",
    val remainingSeconds: Long = 0L,
    val hasSubmittedAttempt: Boolean = false,
    val isClosed: Boolean = false,
    val isArchived: Boolean = false,
    val eligibleGroups: String = "",
    val eligibleStudentIds: String = "",
    val attemptCount: Int = 0,
    val submittedCount: Int = 0,
    val inProgressCount: Int = 0,
    val eligibleCount: Int = 0,
    val serverEpochMs: Long? = null,
    val inlineQuestions: List<ExamQuestion> = emptyList()
) {
    fun effectiveStatus(nowMs: Long = System.currentTimeMillis()): OnlineExamStatus {
        if (hasSubmittedAttempt || status == OnlineExamStatus.SUBMITTED) {
            return OnlineExamStatus.SUBMITTED
        }
        if (isArchived || isClosed) {
            return OnlineExamStatus.CLOSED
        }
        val startMs = AnnouncementTimeUtils.parseTimestampEpochMs(startAt)
        val closeMs = AnnouncementTimeUtils.parseTimestampEpochMs(closeAt)
        if (startMs != null && nowMs < startMs) {
            return OnlineExamStatus.UPCOMING
        }
        if (closeMs != null && nowMs > closeMs) {
            return OnlineExamStatus.CLOSED
        }
        return status
    }

    fun hasClosed(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (isClosed || isArchived) return true
        val closeMs = AnnouncementTimeUtils.parseTimestampEpochMs(closeAt) ?: return true
        return nowMs >= closeMs
    }

    fun isBeltMatch(studentBelt: String): Boolean {
        val target = targetBelt.trim().lowercase()
        if (target.isBlank() || target == "all" || target == "all belts" || target == "any") {
            return true
        }
        val student = studentBelt.trim().lowercase()
        if (student.isBlank()) return true
        val normStudent = student.removeSuffix("belt").trim()
        val tokens = target.split(',', ';', '|').map { it.trim() }.filter { it.isNotBlank() }
        return tokens.any { tok ->
            if (tok == "all" || tok == "all belts" || tok == "any") return@any true
            val normTok = tok.removeSuffix("belt").trim()
            normTok == normStudent || tok.contains(normStudent) || student.contains(normTok)
        }
    }

    fun isStudentEligible(
        studentId: String = "",
        studentBelt: String = "",
        studentGroup: String = ""
    ): Boolean {
        if (hasSubmittedAttempt) return true
        val explicitIds = eligibleStudentIds
            .split(',', ';', ' ', '\n')
            .map { it.trim().lowercase() }
            .filter { it.isNotBlank() }
        if (explicitIds.isNotEmpty()) {
            val cleanId = studentId.trim().lowercase()
            if (cleanId.isNotBlank()) {
                return cleanId in explicitIds
            }
        }
        val groups = eligibleGroups
            .split(',', ';', '|')
            .map { it.trim().lowercase() }
            .filter { it.isNotBlank() && it != "all" && it != "all groups" }
        if (groups.isNotEmpty() && studentGroup.isNotBlank()) {
            val cleanGroup = studentGroup.trim().lowercase()
            if (groups.none { g -> cleanGroup == g || cleanGroup.contains(g) || g.contains(cleanGroup) }) {
                return false
            }
        }
        return isBeltMatch(studentBelt)
    }

    fun eligibilitySummary(): String {
        val parts = buildList {
            add(targetBelt.ifBlank { "All Belts" })
            if (eligibleGroups.isNotBlank()) add("Groups: $eligibleGroups")
            if (eligibleStudentIds.isNotBlank()) {
                val count = eligibleStudentIds.split(',', ';', ' ').count { it.isNotBlank() }
                add("$count Specific Student(s)")
            }
        }
        return parts.joinToString(" • ")
    }
}

data class ExamQuestion(
    val id: String,
    val orderIndex: Int = 0,
    val questionText: String,
    val type: QuestionType = QuestionType.MCQ,
    val options: List<String> = emptyList(),
    val marks: Int = 1,
    val selectedAnswer: String = ""
)

data class ExamAttemptSession(
    val attemptId: String,
    val exam: OnlineExam,
    val startedAt: String = "",
    val expiresAt: String = "",
    val expiresAtEpochMs: Long = 0L,
    val remainingSeconds: Long = 0L,
    val questions: List<ExamQuestion> = emptyList(),
    val savedAnswers: Map<String, String> = emptyMap(),
    val serverEpochMs: Long? = null
)

data class ExamSubmissionReceipt(
    val attemptId: String,
    val examId: String,
    val submittedAt: String = "",
    val status: String = "submitted",
    val published: Boolean = false,
    val scoreObtained: Double? = null,
    val totalMarks: Double? = null,
    val passingMarks: Double? = null,
    val percentage: Double? = null,
    val passed: Boolean? = null,
    val message: String = "Examination submitted. Official results will appear once published."
)

data class AdminExamDraft(
    val title: String,
    val category: String,
    val targetBelt: String,
    val instructions: String,
    val startAt: String = "",
    val closeAt: String = "",
    val durationMinutes: Int = 30,
    val totalMarks: Int = 100,
    val passingMarks: Int = 60,
    val isPublished: Boolean = false,
    val eligibleGroups: String = "",
    val eligibleStudentIds: String = "",
    val isClosed: Boolean = false
)

data class AdminQuestionDraft(
    val questionText: String,
    val type: QuestionType,
    val options: List<String> = emptyList(),
    val correctAnswer: String,
    val marks: Int = 1,
    val orderIndex: Int = 0
)

data class AdminExamAttemptSummary(
    val attemptId: String,
    val examId: String,
    val studentId: String,
    val studentName: String,
    val status: String = "",
    val submittedAt: String = "",
    val autoScore: Double? = null,
    val finalScore: Double? = null,
    val totalMarks: Double = 100.0,
    val passingMarks: Double = 60.0,
    val percentage: Double? = null,
    val passed: Boolean? = null,
    val examinerComments: String = "",
    val published: Boolean = false,
    val publishedAt: String = "",
    val startedAt: String = "",
    val expiresAt: String = ""
)

data class AdminNonParticipantStudent(
    val studentId: String,
    val fullName: String,
    val belt: String = "",
    val trainingGroup: String = ""
)

data class AdminExamMonitoringReport(
    val examId: String,
    val totalRegistered: Int = 0,
    val eligibleCount: Int = 0,
    val startedCount: Int = 0,
    val inProgressCount: Int = 0,
    val submittedCount: Int = 0,
    val notParticipatedCount: Int = 0,
    val publishedCount: Int = 0,
    val passedCount: Int = 0,
    val failedCount: Int = 0,
    val nonParticipants: List<AdminNonParticipantStudent> = emptyList()
) {
    fun completionPercent(): Int {
        val denom = eligibleCount.takeIf { it > 0 } ?: startedCount
        if (denom <= 0) return 0
        return ((submittedCount.toDouble() / denom.toDouble()) * 100.0).toInt().coerceIn(0, 100)
    }

    fun passRatePercent(): Int? {
        val gradedTotal = passedCount + failedCount
        if (gradedTotal <= 0) return null
        return ((passedCount.toDouble() / gradedTotal.toDouble()) * 100.0).toInt().coerceIn(0, 100)
    }
}

enum class NotificationCategory(val apiValue: String, val label: String) {
    ALL("all", "All"),
    GENERAL("general", "General"),
    PAYMENT("payment", "Payments"),
    EXAM_NOTICE("exam_notice", "Exams"),
    EXAM_RESULT("exam_result", "Results"),
    TRAINING_SCHEDULE("training_schedule", "Schedule"),
    IMPORTANT("important", "Important");

    companion object {
        fun fromRaw(raw: String?): NotificationCategory {
            return when (raw?.trim()?.lowercase()?.replace('-', '_')?.replace(' ', '_')) {
                "payment", "payments", "fee", "approved", "rejected", "pending" -> PAYMENT
                "exam_notice", "exam", "exams", "examination" -> EXAM_NOTICE
                "exam_result", "exam_results", "result", "results" -> EXAM_RESULT
                "training_schedule", "schedule", "timetable" -> TRAINING_SCHEDULE
                "important", "urgent", "notice", "alert" -> IMPORTANT
                else -> GENERAL
            }
        }
    }
}

data class AdminCreateNotificationRequest(
    val category: NotificationCategory,
    val title: String,
    val message: String,
    val recipientStudentId: String? = null
)

data class ActiveHeaderAnnouncement(
    val id: String,
    val title: String,
    val message: String,
    val category: NotificationCategory,
    val author: String,
    val timestamp: String,
    val publishedAtMs: Long,
    val expiresAtMs: Long,
    val remainingSeconds: Long,
    val sourceNotification: AcademyNotification? = null
)

object AnnouncementTimeUtils {
    const val HEADER_ANNOUNCEMENT_WINDOW_MS: Long = 5L * 60L * 1000L
    private const val MAX_FUTURE_SKEW_MS: Long = 60L * 1000L

    private val timestampPatterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd'T'HH:mm:ss",
        "yyyy-MM-dd HH:mm:ss"
    )

    fun parseTimestampEpochMs(raw: String): Long? {
        val clean = raw.trim()
        if (clean.isBlank()) return null
        clean.toLongOrNull()?.let { numeric ->
            return if (numeric < 10_000_000_000L) numeric * 1000L else numeric
        }
        val utc = java.util.TimeZone.getTimeZone("UTC")
        for (pattern in timestampPatterns) {
            val parsed = runCatching {
                java.text.SimpleDateFormat(pattern, java.util.Locale.US).apply {
                    isLenient = false
                    timeZone = utc
                }.parse(clean)?.time
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return null
    }

    fun remainingDisplaySeconds(
        timestamp: String,
        nowMs: Long,
        windowMs: Long = HEADER_ANNOUNCEMENT_WINDOW_MS
    ): Long {
        val publishedMs = parseTimestampEpochMs(timestamp) ?: return 0L
        if (publishedMs - nowMs > MAX_FUTURE_SKEW_MS) return 0L
        val elapsedMs = (nowMs - publishedMs).coerceAtLeast(0L)
        if (elapsedMs >= windowMs) return 0L
        val remainingMs = windowMs - elapsedMs
        return ((remainingMs + 999L) / 1000L).coerceAtLeast(1L)
    }

    fun isWithinDisplayWindow(
        timestamp: String,
        nowMs: Long,
        windowMs: Long = HEADER_ANNOUNCEMENT_WINDOW_MS
    ): Boolean = remainingDisplaySeconds(timestamp, nowMs, windowMs) > 0L

    fun formatRemainingBannerTime(remainingSeconds: Long): String {
        val clamped = remainingSeconds.coerceAtLeast(0L)
        val mins = clamped / 60L
        val secs = clamped % 60L
        return String.format(java.util.Locale.US, "%d:%02d", mins, secs)
    }

    fun formatDisplayTimestamp(raw: String): String {
        val clean = raw.trim()
        if (clean.isBlank()) return ""
        return if (clean.length >= 16 && clean.contains("T")) {
            clean.take(16).replace('T', ' ')
        } else {
            clean.take(19)
        }
    }

    fun formatReadableDate(raw: String): String {
        val clean = raw.trim()
        if (clean.isBlank()) return ""
        val iso = clean.substringBefore('T').take(10)
        return runCatching {
            val parser = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply { isLenient = false }
            val formatter = java.text.SimpleDateFormat("MMM d, yyyy", java.util.Locale.US)
            parser.parse(iso)?.let { formatter.format(it) } ?: iso
        }.getOrDefault(iso)
    }

    fun formatReadableDateTime(raw: String): String {
        val clean = raw.trim()
        if (clean.isBlank()) return ""
        val dateLabel = formatReadableDate(clean)
        val timePart = if (clean.contains("T")) {
            clean.substringAfter('T').take(5)
        } else if (clean.contains(" ") && clean.length >= 16) {
            clean.substringAfter(' ').take(5)
        } else {
            ""
        }
        return if (timePart.length == 5 && timePart.contains(':')) {
            "$dateLabel · $timePart"
        } else {
            dateLabel
        }
    }
}

object BillingPeriodResolver {
    fun resolve(
        portal: StudentPortalData?,
        ethCal: EthiopianCalendarInfo?
    ): CurrentPeriodFeeState {
        if (portal?.billingState != null) {
            return portal.billingState
        }

        val currentMonth = ethCal?.month?.takeIf { it in 1..13 }
        val currentYear = ethCal?.year?.takeIf { it > 2000 }
        val derivedPeriod = portal?.currentBillingPeriod?.takeIf { it.isNotBlank() }
            ?: if (currentMonth != null && currentYear != null) {
                "${PortalJsonParsers.ethiopianMonthName(currentMonth)} $currentYear E.C."
            } else {
                ethCal?.formattedDate?.takeIf { it.isNotBlank() } ?: "Current Ethiopian Month"
            }

        val ownId = portal?.student?.studentId?.trim().orEmpty()
        val ownSubmissions = portal?.paymentSubmissions.orEmpty().filter { sub ->
            val benId = sub.beneficiaryStudentId.trim()
            benId.isBlank() || ownId.isBlank() || benId.equals(ownId, ignoreCase = true)
        }

        val periodMatches = ownSubmissions.filter { sub ->
            matchesBillingPeriod(sub, currentMonth, currentYear, derivedPeriod)
        }

        val approvedForPeriod = periodMatches.firstOrNull { it.status == SubmissionStatus.APPROVED }
        val pendingForPeriod = periodMatches.firstOrNull { it.status == SubmissionStatus.PENDING }

        val serverRawStatus = BillingCycleStatus.fromRaw(portal?.monthlyFeeStatus)
        val status = when {
            approvedForPeriod != null -> BillingCycleStatus.PAID
            pendingForPeriod != null -> BillingCycleStatus.PENDING
            serverRawStatus == BillingCycleStatus.PAID && !portal?.monthlyFeeStatus.isNullOrBlank() ->
                BillingCycleStatus.PAID
            ownSubmissions.any { it.status == SubmissionStatus.PENDING } && currentMonth == null ->
                BillingCycleStatus.PENDING
            else -> BillingCycleStatus.UNPAID
        }

        val matchingSub = approvedForPeriod ?: pendingForPeriod
        val suffixDot = if (derivedPeriod.endsWith(".")) "" else "."
        val message = when (status) {
            BillingCycleStatus.PAID -> "You have paid your school fee for $derivedPeriod$suffixDot"
            BillingCycleStatus.PENDING -> "Waiting for admin approval."
            BillingCycleStatus.UNPAID -> "Fee due for $derivedPeriod$suffixDot"
        }

        return CurrentPeriodFeeState(
            status = status,
            periodLabel = derivedPeriod,
            ethiopianMonth = currentMonth,
            ethiopianYear = currentYear,
            feeAmount = portal?.monthlyFee,
            currency = portal?.currency ?: "ETB",
            matchingSubmission = matchingSub,
            isPaymentLocked = status == BillingCycleStatus.PAID || status == BillingCycleStatus.PENDING,
            statusMessage = message
        )
    }

    fun matchesPeriod(
        submission: PaymentSubmission,
        targetMonth: Int,
        targetYear: Int,
        targetBeneficiaryId: String
    ): Boolean {
        val benId = submission.beneficiaryStudentId.ifBlank { submission.studentId }
        val sameBeneficiary = targetBeneficiaryId.isBlank() ||
            benId.isBlank() ||
            benId.equals(targetBeneficiaryId.trim(), ignoreCase = true)
        if (!sameBeneficiary) return false
        if (submission.ethiopianMonth != null && submission.ethiopianYear != null) {
            return submission.ethiopianMonth == targetMonth && submission.ethiopianYear == targetYear
        }
        val monthName = PortalJsonParsers.ethiopianMonthName(targetMonth)
        return submission.billingPeriodLabel.contains(monthName, ignoreCase = true) &&
            submission.billingPeriodLabel.contains(targetYear.toString())
    }

    private fun matchesBillingPeriod(
        sub: PaymentSubmission,
        currentMonth: Int?,
        currentYear: Int?,
        derivedPeriod: String
    ): Boolean {
        if (currentMonth != null && currentYear != null) {
            if (sub.ethiopianMonth != null && sub.ethiopianYear != null) {
                return sub.ethiopianMonth == currentMonth && sub.ethiopianYear == currentYear
            }
            val monthName = PortalJsonParsers.ethiopianMonthName(currentMonth)
            return sub.billingPeriodLabel.contains(monthName, ignoreCase = true) &&
                sub.billingPeriodLabel.contains(currentYear.toString())
        }
        return sub.billingPeriodLabel.equals(derivedPeriod, ignoreCase = true)
    }
}
