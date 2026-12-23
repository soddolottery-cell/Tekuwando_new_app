package com.example.core.network

enum class SubmissionStatus(val apiValue: String, val label: String) {
    PENDING("pending", "Pending"),
    APPROVED("approved", "Approved"),
    REJECTED("rejected", "Rejected");

    companion object {
        fun fromRaw(raw: String?): SubmissionStatus {
            return when (raw?.trim()?.lowercase()) {
                "approved", "verified", "accepted", "confirmed", "paid" -> APPROVED
                "rejected", "declined", "denied", "failed" -> REJECTED
                else -> PENDING
            }
        }
    }
}

data class StudentApplication(
    val id: String,
    val fullName: String,
    val phone: String = "",
    val dateOfBirth: String = "",
    val gender: String = "",
    val emergencyContact: String = "",
    val emergencyPhone: String = "",
    val notes: String = "",
    val status: SubmissionStatus = SubmissionStatus.PENDING,
    val submittedAt: String = "",
    val reviewedAt: String = "",
    val reviewedBy: String = "",
    val rejectionReason: String = "",
    val studentId: String = ""
)

data class PaymentAttempt(
    val attemptId: String,
    val createdAt: String = "",
    val expiresAt: String = "",
    val expiresAtEpochMs: Long = 0L,
    val amount: Double? = null,
    val currency: String = "ETB",
    val beneficiaryStudentId: String = "",
    val ethiopianMonth: Int = 0,
    val ethiopianYear: Int = 0
)

data class StartPaymentAttemptRequest(
    val beneficiaryStudentId: String,
    val ethiopianMonth: Int,
    val ethiopianYear: Int
)

data class PaymentSubmission(
    val id: String,
    val studentId: String = "",
    val studentName: String = "",
    val payerStudentId: String = "",
    val payerName: String = "",
    val beneficiaryStudentId: String = "",
    val beneficiaryName: String = "",
    val isThirdPartyPayment: Boolean = false,
    val amount: Double? = null,
    val currency: String = "ETB",
    val bankReference: String = "",
    val ethiopianMonth: Int? = null,
    val ethiopianMonthName: String = "",
    val ethiopianYear: Int? = null,
    val billingPeriodLabel: String = "",
    val status: SubmissionStatus = SubmissionStatus.PENDING,
    val submittedAt: String = "",
    val reviewedAt: String = "",
    val reviewedBy: String = "",
    val rejectionReason: String = "",
    val evidenceUrl: String = "",
    val fileName: String = "",
    val mimeType: String = "",
    val notes: String = ""
) {
    fun effectiveBeneficiaryId(): String = beneficiaryStudentId.ifBlank { studentId }
    fun effectiveBeneficiaryName(): String = beneficiaryName.ifBlank { studentName }
}

data class EvidenceContent(
    val submissionId: String,
    val imageUrl: String? = null,
    val base64Data: String? = null,
    val rawBytes: ByteArray? = null,
    val mimeType: String = "image/jpeg",
    val fileName: String = "receipt"
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is EvidenceContent) return false
        return submissionId == other.submissionId &&
            imageUrl == other.imageUrl &&
            base64Data == other.base64Data &&
            rawBytes.contentEquals(other.rawBytes) &&
            mimeType == other.mimeType &&
            fileName == other.fileName
    }

    override fun hashCode(): Int {
        var result = submissionId.hashCode()
        result = 31 * result + (imageUrl?.hashCode() ?: 0)
        result = 31 * result + (base64Data?.hashCode() ?: 0)
        result = 31 * result + (rawBytes?.contentHashCode() ?: 0)
        result = 31 * result + mimeType.hashCode()
        result = 31 * result + fileName.hashCode()
        return result
    }
}

data class PaymentEvidenceSubmissionRequest(
    val fileBytes: ByteArray,
    val fileName: String,
    val mimeType: String,
    val bankReference: String,
    val paymentAttemptId: String,
    val amount: Double?,
    val ethiopianMonth: Int,
    val ethiopianYear: Int,
    val notes: String = "",
    val payerStudentId: String? = null,
    val beneficiaryStudentId: String? = null,
    val beneficiaryName: String? = null,
    val isThirdPartyPayment: Boolean = false
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is PaymentEvidenceSubmissionRequest) return false
        return fileBytes.contentEquals(other.fileBytes) &&
            fileName == other.fileName &&
            mimeType == other.mimeType &&
            bankReference == other.bankReference &&
            paymentAttemptId == other.paymentAttemptId &&
            amount == other.amount &&
            ethiopianMonth == other.ethiopianMonth &&
            ethiopianYear == other.ethiopianYear &&
            notes == other.notes &&
            payerStudentId == other.payerStudentId &&
            beneficiaryStudentId == other.beneficiaryStudentId &&
            beneficiaryName == other.beneficiaryName &&
            isThirdPartyPayment == other.isThirdPartyPayment
    }

    override fun hashCode(): Int {
        var result = fileBytes.contentHashCode()
        result = 31 * result + fileName.hashCode()
        result = 31 * result + mimeType.hashCode()
        result = 31 * result + bankReference.hashCode()
        result = 31 * result + paymentAttemptId.hashCode()
        result = 31 * result + (amount?.hashCode() ?: 0)
        result = 31 * result + ethiopianMonth
        result = 31 * result + ethiopianYear
        result = 31 * result + notes.hashCode()
        result = 31 * result + (payerStudentId?.hashCode() ?: 0)
        result = 31 * result + (beneficiaryStudentId?.hashCode() ?: 0)
        result = 31 * result + (beneficiaryName?.hashCode() ?: 0)
        result = 31 * result + isThirdPartyPayment.hashCode()
        return result
    }
}

data class StudentAttendanceEntry(
    val id: String,
    val date: String,
    val status: String,
    val sessionName: String = "",
    val notes: String = ""
)

data class StudentExamResult(
    val id: String,
    val examTitle: String,
    val examCategory: String = "Belt Grading",
    val targetBelt: String = "",
    val studentName: String = "",
    val studentId: String = "",
    val date: String = "",
    val score: String = "",
    val result: String = "",
    val examiner: String = "",
    val scoreObtained: Double? = null,
    val totalMarks: Double? = null,
    val passingMarks: Double? = null,
    val percentage: Double? = null,
    val passed: Boolean? = null,
    val examinerComments: String = "",
    val published: Boolean = true,
    val publishedAt: String = ""
)

data class TrainingScheduleItem(
    val id: String,
    val dayOfWeek: String,
    val timeRange: String,
    val groupName: String = "",
    val coach: String = "",
    val location: String = "",
    val category: String = "",
    val status: String = "scheduled",
    val changeNote: String = ""
)

data class AcademyAnnouncement(
    val id: String,
    val title: String,
    val body: String,
    val publishedAt: String = "",
    val author: String = "",
    val category: NotificationCategory = NotificationCategory.GENERAL
)

data class AcademyNotification(
    val id: String,
    val title: String,
    val message: String,
    val timestamp: String = "",
    val kind: String = "info",
    val category: NotificationCategory = NotificationCategory.fromRaw(kind),
    val isRead: Boolean = false,
    val readAt: String = "",
    val actionRoute: String = ""
)

data class StudentPortalData(
    val student: Student,
    val profilePhotoUrl: String = "",
    val monthlyFee: Double? = null,
    val currency: String = "ETB",
    val monthlyFeeStatus: String = "",
    val currentBillingPeriod: String = "",
    val bankName: String = "",
    val bankAccountNumber: String = "",
    val bankAccountHolder: String = "",
    val activeBankAccounts: List<BankAccountItem> = emptyList(),
    val attendanceSummary: String = "",
    val paymentSubmissions: List<PaymentSubmission> = emptyList(),
    val attendanceRecords: List<StudentAttendanceEntry> = emptyList(),
    val examResults: List<StudentExamResult> = emptyList(),
    val availableExams: List<OnlineExam> = emptyList(),
    val trainingSchedule: List<TrainingScheduleItem> = emptyList(),
    val announcements: List<AcademyAnnouncement> = emptyList(),
    val notifications: List<AcademyNotification> = emptyList(),
    val billingState: CurrentPeriodFeeState? = null,
    val unreadNotificationCount: Int = 0
)

data class LinkedChildSummary(
    val student: Student,
    val monthlyFee: Double? = null,
    val currency: String = "ETB",
    val monthlyFeeStatus: String = "",
    val currentBillingPeriod: String = "",
    val attendanceRecords: List<StudentAttendanceEntry> = emptyList(),
    val trainingSchedule: List<TrainingScheduleItem> = emptyList(),
    val examResults: List<StudentExamResult> = emptyList(),
    val paymentSubmissions: List<PaymentSubmission> = emptyList()
)

data class ParentPortalData(
    val parentName: String = "",
    val parentPhone: String = "",
    val parentEmail: String = "",
    val children: List<LinkedChildSummary> = emptyList(),
    val announcements: List<AcademyAnnouncement> = emptyList()
)
