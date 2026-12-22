package com.example.core.network

enum class AttendanceStatus(val apiValue: String, val label: String) {
    PRESENT("PRESENT", "Present"),
    ABSENT("ABSENT", "Absent"),
    LATE("LATE", "Late"),
    EXCUSED("EXCUSED", "Excused");

    companion object {
        fun fromRaw(raw: String?): AttendanceStatus {
            return when (raw?.trim()?.uppercase()) {
                "ABSENT", "MISSED" -> ABSENT
                "LATE", "TARDY" -> LATE
                "EXCUSED", "LEAVE" -> EXCUSED
                else -> PRESENT
            }
        }
    }
}

data class AdminAttendanceEntry(
    val id: String = "",
    val studentId: String,
    val studentName: String = "",
    val belt: String = "",
    val date: String,
    val ethiopianDate: String = "",
    val sessionName: String = "",
    val status: AttendanceStatus = AttendanceStatus.PRESENT,
    val notes: String = "",
    val recordedBy: String = ""
)

data class AttendanceMarkItem(
    val studentId: String,
    val status: AttendanceStatus,
    val notes: String = ""
)

data class RecordAttendanceRequest(
    val date: String,
    val ethiopianDate: String = "",
    val sessionName: String,
    val records: List<AttendanceMarkItem>
)

data class StaffMemberRecord(
    val id: String,
    val name: String,
    val email: String,
    val phone: String = "",
    val role: AcademyRole = AcademyRole.COACH,
    val specialization: String = "",
    val isActive: Boolean = true,
    val createdAt: String = ""
)

data class StaffMemberRequest(
    val name: String,
    val email: String,
    val phone: String = "",
    val password: String = "",
    val role: AcademyRole = AcademyRole.COACH,
    val specialization: String = "",
    val isActive: Boolean = true
)

data class TrainingScheduleRequest(
    val dayOfWeek: String,
    val timeRange: String,
    val groupName: String,
    val coach: String = "",
    val location: String = "Main Dojang"
)

data class AuditLogEntry(
    val id: String,
    val timestamp: String = "",
    val actorEmail: String = "",
    val actorRole: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val details: String = ""
)

data class StudentSelfRegistrationRequest(
    val fullName: String,
    val phone: String,
    val dateOfBirth: String,
    val gender: String,
    val weightKg: Double? = null,
    val emergencyContact: String,
    val emergencyPhone: String,
    val preferredGroup: String = "",
    val notes: String = "",
    val password: String = ""
)

data class PasswordRecoveryRequest(
    val identifier: String,
    val contactPhone: String = "",
    val reason: String = ""
)

data class PasswordRecoveryResult(
    val accepted: Boolean,
    val message: String
)

data class BeltCountStat(
    val beltName: String,
    val count: Int
)

data class AcademyAnalyticsSummary(
    val totalStudents: Int,
    val activeStudents: Int,
    val inactiveStudents: Int,
    val terminatedStudents: Int,
    val maleStudents: Int,
    val femaleStudents: Int,
    val unspecifiedGenderStudents: Int,
    val beltCounts: List<BeltCountStat>
) {
    companion object {
        private val standardBeltOrder = listOf(
            "White",
            "Yellow",
            "Green",
            "Blue",
            "Red",
            "Black"
        )

        fun fromStudents(students: List<Student>): AcademyAnalyticsSummary {
            val active = students.count { it.status == StudentStatus.ACTIVE }
            val inactive = students.count { it.status == StudentStatus.INACTIVE }
            val terminated = students.count { it.status == StudentStatus.TERMINATED }

            val male = students.count { it.gender.trim().equals("MALE", ignoreCase = true) || it.gender.trim().equals("M", ignoreCase = true) }
            val female = students.count { it.gender.trim().equals("FEMALE", ignoreCase = true) || it.gender.trim().equals("F", ignoreCase = true) }
            val unspecified = (students.size - male - female).coerceAtLeast(0)

            val grouped = linkedMapOf<String, Int>()
            standardBeltOrder.forEach { grouped[it] = 0 }
            students.forEach { student ->
                val raw = student.belt.trim().ifBlank { "White" }
                val base = raw.removeSuffix("Belt").removeSuffix("belt").trim()
                val matchedKey = standardBeltOrder.firstOrNull { base.contains(it, ignoreCase = true) }
                    ?: raw
                grouped[matchedKey] = (grouped[matchedKey] ?: 0) + 1
            }

            val beltStats = grouped
                .filter { it.value > 0 || it.key in standardBeltOrder }
                .map { BeltCountStat(beltName = it.key, count = it.value) }

            return AcademyAnalyticsSummary(
                totalStudents = students.size,
                activeStudents = active,
                inactiveStudents = inactive,
                terminatedStudents = terminated,
                maleStudents = male,
                femaleStudents = female,
                unspecifiedGenderStudents = unspecified,
                beltCounts = beltStats
            )
        }
    }
}
