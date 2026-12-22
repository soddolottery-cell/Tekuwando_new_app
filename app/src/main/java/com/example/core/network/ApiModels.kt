package com.example.core.network

sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class Error(
        val message: String,
        val statusCode: Int? = null,
        val isUnauthorized: Boolean = false
    ) : ApiResult<Nothing>()
}

enum class AcademyRole(val apiLabel: String, val displayLabel: String) {
    SUPER_ADMIN("SUPER_ADMIN", "Super Admin"),
    ACADEMY_ADMIN("ACADEMY_ADMIN", "Academy Admin"),
    ADMIN("ADMIN", "Administrator"),
    MASTER("MASTER", "Master / Head Coach"),
    REGISTRATION_OFFICER("REGISTRATION_OFFICER", "Registration Officer"),
    STUDENT_ADMIN("STUDENT_ADMIN", "Student Administrator"),
    COACH("COACH", "Coach / Instructor"),
    ACCOUNTANT("ACCOUNTANT", "Accountant"),
    STUDENT("STUDENT", "Student"),
    PARENT("PARENT", "Parent / Guardian"),
    UNKNOWN("UNKNOWN", "Restricted User");

    companion object {
        fun fromRaw(raw: String?, userType: String? = null): AcademyRole {
            if (userType.equals("student", ignoreCase = true)) {
                return STUDENT
            }
            if (userType.equals("parent", ignoreCase = true) || userType.equals("guardian", ignoreCase = true)) {
                return PARENT
            }
            return when (raw?.trim()?.uppercase()?.replace('-', '_')?.replace(' ', '_')) {
                "SUPER_ADMIN", "SUPERADMIN" -> SUPER_ADMIN
                "ACADEMY_ADMIN", "ACADEMYADMIN" -> ACADEMY_ADMIN
                "ADMIN", "ADMINISTRATOR" -> ADMIN
                "MASTER", "HEAD_COACH", "GRANDMASTER" -> MASTER
                "REGISTRATION_OFFICER", "REGISTRATION", "REGISTRAR" -> REGISTRATION_OFFICER
                "STUDENT_ADMIN", "STUDENTADMIN" -> STUDENT_ADMIN
                "COACH", "INSTRUCTOR", "TRAINER" -> COACH
                "ACCOUNTANT", "FINANCE", "FINANCE_OFFICER", "TREASURER", "CASHIER" -> ACCOUNTANT
                "STUDENT", "MEMBER" -> STUDENT
                "PARENT", "GUARDIAN", "PARENT_GUARDIAN", "FAMILY" -> PARENT
                else -> UNKNOWN
            }
        }
    }
}

data class RolePermissions(
    val role: AcademyRole,
    val canViewDashboard: Boolean,
    val canViewStudents: Boolean,
    val canRegisterStudents: Boolean,
    val canEditStudents: Boolean,
    val canToggleStudentStatus: Boolean,
    val canViewFeeSettings: Boolean,
    val canManageFeeSettings: Boolean,
    val canPairAdminTelegram: Boolean,
    val canReviewPayments: Boolean,
    val canReviewApplications: Boolean,
    val canRecordAttendance: Boolean = false,
    val canManageBelts: Boolean = false,
    val canManageExams: Boolean = false,
    val canManageStaff: Boolean = false,
    val canManageSchedule: Boolean = false,
    val canPublishAnnouncements: Boolean = false,
    val canViewReports: Boolean = false,
    val canViewAuditTrail: Boolean = false,
    val isStudent: Boolean = false,
    val canViewOwnPortal: Boolean = false,
    val canSubmitPaymentEvidence: Boolean = false,
    val isParent: Boolean = false,
    val canViewLinkedChildren: Boolean = false
) {
    companion object {
        fun forRole(role: AcademyRole): RolePermissions {
            return when (role) {
                AcademyRole.SUPER_ADMIN,
                AcademyRole.ACADEMY_ADMIN,
                AcademyRole.ADMIN -> RolePermissions(
                    role = role,
                    canViewDashboard = true,
                    canViewStudents = true,
                    canRegisterStudents = true,
                    canEditStudents = true,
                    canToggleStudentStatus = true,
                    canViewFeeSettings = true,
                    canManageFeeSettings = true,
                    canPairAdminTelegram = true,
                    canReviewPayments = true,
                    canReviewApplications = true,
                    canRecordAttendance = true,
                    canManageBelts = true,
                    canManageExams = true,
                    canManageStaff = true,
                    canManageSchedule = true,
                    canPublishAnnouncements = true,
                    canViewReports = true,
                    canViewAuditTrail = true
                )
                AcademyRole.MASTER -> RolePermissions(
                    role = role,
                    canViewDashboard = true,
                    canViewStudents = true,
                    canRegisterStudents = false,
                    canEditStudents = false,
                    canToggleStudentStatus = false,
                    canViewFeeSettings = true,
                    canManageFeeSettings = false,
                    canPairAdminTelegram = false,
                    canReviewPayments = false,
                    canReviewApplications = false,
                    canRecordAttendance = true,
                    canManageBelts = true,
                    canManageExams = true,
                    canManageStaff = false,
                    canManageSchedule = true,
                    canPublishAnnouncements = true,
                    canViewReports = true,
                    canViewAuditTrail = false
                )
                AcademyRole.REGISTRATION_OFFICER -> RolePermissions(
                    role = role,
                    canViewDashboard = true,
                    canViewStudents = true,
                    canRegisterStudents = true,
                    canEditStudents = false,
                    canToggleStudentStatus = false,
                    canViewFeeSettings = true,
                    canManageFeeSettings = false,
                    canPairAdminTelegram = false,
                    canReviewPayments = false,
                    canReviewApplications = false,
                    canRecordAttendance = false,
                    canManageBelts = false,
                    canManageExams = false,
                    canManageStaff = false,
                    canManageSchedule = false,
                    canPublishAnnouncements = false,
                    canViewReports = false,
                    canViewAuditTrail = false
                )
                AcademyRole.STUDENT_ADMIN -> RolePermissions(
                    role = role,
                    canViewDashboard = false,
                    canViewStudents = true,
                    canRegisterStudents = true,
                    canEditStudents = true,
                    canToggleStudentStatus = false,
                    canViewFeeSettings = false,
                    canManageFeeSettings = false,
                    canPairAdminTelegram = false,
                    canReviewPayments = false,
                    canReviewApplications = false
                )
                AcademyRole.COACH -> RolePermissions(
                    role = role,
                    canViewDashboard = true,
                    canViewStudents = true,
                    canRegisterStudents = false,
                    canEditStudents = false,
                    canToggleStudentStatus = false,
                    canViewFeeSettings = true,
                    canManageFeeSettings = false,
                    canPairAdminTelegram = false,
                    canReviewPayments = false,
                    canReviewApplications = false,
                    canRecordAttendance = true,
                    canManageBelts = false,
                    canManageExams = false,
                    canManageStaff = false,
                    canManageSchedule = false,
                    canPublishAnnouncements = true,
                    canViewReports = false,
                    canViewAuditTrail = false
                )
                AcademyRole.ACCOUNTANT -> RolePermissions(
                    role = role,
                    canViewDashboard = true,
                    canViewStudents = true,
                    canRegisterStudents = false,
                    canEditStudents = false,
                    canToggleStudentStatus = false,
                    canViewFeeSettings = true,
                    canManageFeeSettings = true,
                    canPairAdminTelegram = false,
                    canReviewPayments = true,
                    canReviewApplications = false,
                    canRecordAttendance = false,
                    canManageBelts = false,
                    canManageExams = false,
                    canManageStaff = false,
                    canManageSchedule = false,
                    canPublishAnnouncements = false,
                    canViewReports = true,
                    canViewAuditTrail = true
                )
                AcademyRole.STUDENT -> RolePermissions(
                    role = role,
                    canViewDashboard = false,
                    canViewStudents = false,
                    canRegisterStudents = false,
                    canEditStudents = false,
                    canToggleStudentStatus = false,
                    canViewFeeSettings = false,
                    canManageFeeSettings = false,
                    canPairAdminTelegram = false,
                    canReviewPayments = false,
                    canReviewApplications = false,
                    isStudent = true,
                    canViewOwnPortal = true,
                    canSubmitPaymentEvidence = true
                )
                AcademyRole.PARENT -> RolePermissions(
                    role = role,
                    canViewDashboard = false,
                    canViewStudents = false,
                    canRegisterStudents = false,
                    canEditStudents = false,
                    canToggleStudentStatus = false,
                    canViewFeeSettings = false,
                    canManageFeeSettings = false,
                    canPairAdminTelegram = false,
                    canReviewPayments = false,
                    canReviewApplications = false,
                    isParent = true,
                    canViewLinkedChildren = true
                )
                AcademyRole.UNKNOWN -> RolePermissions(
                    role = role,
                    canViewDashboard = false,
                    canViewStudents = false,
                    canRegisterStudents = false,
                    canEditStudents = false,
                    canToggleStudentStatus = false,
                    canViewFeeSettings = false,
                    canManageFeeSettings = false,
                    canPairAdminTelegram = false,
                    canReviewPayments = false,
                    canReviewApplications = false,
                    canRecordAttendance = false,
                    canManageBelts = false,
                    canManageExams = false,
                    canManageStaff = false,
                    canManageSchedule = false,
                    canPublishAnnouncements = false,
                    canViewReports = false,
                    canViewAuditTrail = false,
                    isStudent = false,
                    canViewOwnPortal = false,
                    canSubmitPaymentEvidence = false,
                    isParent = false,
                    canViewLinkedChildren = false
                )
            }
        }
    }
}

data class AdminSession(
    val token: String,
    val email: String,
    val displayName: String = "Academy Admin",
    val role: String = "admin",
    val expiresAtMillis: Long? = null,
    val userType: String = "staff",
    val studentId: String = "",
    val accountStatus: String = "active",
    val isAccountActive: Boolean = true
) {
    fun resolvedRole(): AcademyRole = AcademyRole.fromRaw(role, userType)
    fun permissions(): RolePermissions = RolePermissions.forRole(resolvedRole())
    fun isStudentSession(): Boolean = resolvedRole() == AcademyRole.STUDENT
    fun isParentSession(): Boolean = resolvedRole() == AcademyRole.PARENT

    fun isAccountActiveStatus(): Boolean {
        if (!isAccountActive) return false
        val normalized = accountStatus.trim().lowercase()
        return normalized !in INACTIVE_ACCOUNT_STATUSES
    }

    fun hasVerifiedIdentity(): Boolean {
        if (token.isBlank()) return false
        return when {
            isStudentSession() -> studentId.isNotBlank() || email.isNotBlank()
            isParentSession() -> email.isNotBlank() || studentId.isNotBlank()
            else -> email.isNotBlank()
        }
    }

    fun isAccountActiveAndVerified(): Boolean {
        val resolved = resolvedRole()
        return resolved != AcademyRole.UNKNOWN &&
            hasVerifiedIdentity() &&
            isAccountActiveStatus()
    }

    companion object {
        private val INACTIVE_ACCOUNT_STATUSES = setOf(
            "inactive",
            "disabled",
            "suspended",
            "terminated",
            "archived",
            "blocked",
            "locked",
            "revoked",
            "expelled",
            "withdrawn",
            "dismissed",
            "false",
            "0"
        )
    }
}

data class TelegramPairCode(
    val code: String,
    val expiresAt: String = "",
    val expiresInSeconds: Long? = null,
    val botUsername: String = "@BirukTaekwondoAcademyBot",
    val instruction: String = ""
)

enum class StudentStatus(val apiValue: String, val label: String) {
    ACTIVE("active", "Active"),
    INACTIVE("inactive", "Inactive"),
    TERMINATED("terminated", "Terminated");

    companion object {
        fun fromApi(raw: String?, isActive: Boolean? = null): StudentStatus {
            if (isActive != null && raw.isNullOrBlank()) {
                return if (isActive) ACTIVE else INACTIVE
            }
            return when (raw?.trim()?.lowercase()) {
                "terminated", "expelled", "withdrawn", "dismissed" -> TERMINATED
                "inactive", "disabled", "suspended", "archived", "false", "0" -> INACTIVE
                "active", "enabled", "true", "1" -> ACTIVE
                else -> if (isActive == false) INACTIVE else ACTIVE
            }
        }
    }
}

data class Student(
    val studentId: String,
    val fullName: String,
    val phone: String,
    val dateOfBirth: String = "",
    val gender: String = "",
    val belt: String = "White Belt",
    val status: StudentStatus = StudentStatus.ACTIVE,
    val emergencyContact: String = "",
    val emergencyPhone: String = "",
    val notes: String = "",
    val registrationDate: String = "",
    val telegramLinked: Boolean = false,
    val telegramUsername: String = "",
    val telegramChatId: String = "",
    val updatedAt: String = "",
    val email: String = "",
    val trainingGroup: String = "",
    val weightKg: Double? = null,
    val photoUrl: String = "",
    val assignedCoach: String = "",
    val parentContact: String = "",
    val parentPhone: String = "",
    val lastPromotionDate: String = "",
    val photoSource: String = ""
)

data class StudentsPage(
    val students: List<Student>,
    val total: Int,
    val activeCount: Int,
    val inactiveCount: Int,
    val terminatedCount: Int = 0,
    val page: Int,
    val limit: Int,
    val totalPages: Int
)

data class RegisterStudentRequest(
    val fullName: String,
    val phone: String,
    val dateOfBirth: String,
    val gender: String,
    val emergencyContact: String,
    val emergencyPhone: String,
    val notes: String,
    val weightKg: Double? = null
)

data class UpdateStudentRequest(
    val fullName: String,
    val phone: String,
    val dateOfBirth: String,
    val gender: String,
    val belt: String,
    val status: StudentStatus,
    val emergencyContact: String,
    val emergencyPhone: String,
    val notes: String,
    val trainingGroup: String = "",
    val weightKg: Double? = null
)

data class BankAccountItem(
    val id: String = "",
    val bankName: String,
    val accountNumber: String,
    val accountHolder: String = "",
    val isActive: Boolean = true,
    val updatedAt: String = "",
    val updatedBy: String = ""
)

data class BankAccountRequest(
    val bankName: String,
    val accountNumber: String,
    val accountHolder: String = "",
    val isActive: Boolean = true
)

data class PendingFeeChange(
    val newFee: Double,
    val effectiveDate: String,
    val scheduledAt: String = "",
    val reason: String = "",
    val status: String = "pending"
)

data class FeeSettings(
    val currentFee: Double,
    val currency: String = "ETB",
    val updatedAt: String = "",
    val updatedBy: String = "",
    val pendingChange: PendingFeeChange? = null,
    val bankName: String = "",
    val bankAccountNumber: String = "",
    val bankAccountHolder: String = "",
    val activeBankAccounts: List<BankAccountItem> = emptyList()
)

data class AcademyBankAccountRequest(
    val bankName: String,
    val bankAccountNumber: String,
    val bankAccountHolder: String = ""
)

data class ScheduleFeeRequest(
    val newFee: Double,
    val effectiveDate: String,
    val reason: String = ""
)

data class FeeAuditEntry(
    val id: String = "",
    val previousFee: Double? = null,
    val newFee: Double,
    val effectiveDate: String = "",
    val scheduledAt: String = "",
    val actionAt: String = "",
    val status: String = "",
    val reason: String = "",
    val adminEmail: String = "",
    val adminName: String = ""
)

data class EthiopianCalendarInfo(
    val formattedDate: String,
    val day: Int? = null,
    val month: Int? = null,
    val monthName: String = "",
    val year: Int? = null,
    val dayOfWeek: String = "",
    val gregorianDate: String = "",
    val isHoliday: Boolean = false,
    val holidayName: String = ""
)

data class HealthStatus(
    val isHealthy: Boolean,
    val status: String,
    val service: String = "Biruk Taekwondo API",
    val timestamp: String = "",
    val version: String = ""
)
