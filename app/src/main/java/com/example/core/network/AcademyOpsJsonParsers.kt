package com.example.core.network

import org.json.JSONArray
import org.json.JSONObject

object AcademyOpsJsonParsers {

    fun buildStudentSelfRegistrationJson(req: StudentSelfRegistrationRequest): String {
        return JSONObject().apply {
            put("name", req.fullName.trim())
            put("fullName", req.fullName.trim())
            put("phone", req.phone.trim())
            put("dateOfBirth", req.dateOfBirth.trim())
            put("gender", JsonParsers.normalizeGenderForApi(req.gender))
            if (req.weightKg != null && req.weightKg > 0.0) {
                put("weightKg", req.weightKg)
            }
            put("emergencyContact", req.emergencyContact.trim())
            put("emergencyPhone", req.emergencyPhone.trim())
            put("password", req.password)
            if (req.preferredGroup.isNotBlank()) {
                put("preferredGroup", req.preferredGroup.trim())
            }
            if (req.notes.isNotBlank()) {
                put("notes", req.notes.trim())
            }
        }.toString()
    }

    fun buildPasswordRecoveryJson(req: PasswordRecoveryRequest): String {
        return JSONObject().apply {
            put("identifier", req.identifier.trim())
            if (req.identifier.contains("@")) {
                put("email", req.identifier.trim())
            } else {
                put("studentId", req.identifier.trim())
            }
            if (req.contactPhone.isNotBlank()) {
                put("phone", req.contactPhone.trim())
            }
            if (req.reason.isNotBlank()) {
                put("reason", req.reason.trim())
            }
        }.toString()
    }

    fun parsePasswordRecoveryResult(rawBody: String): PasswordRecoveryResult {
        val root = runCatching { JSONObject(rawBody.trim()) }.getOrNull()
        val msg = root?.optString("message", "")?.takeIf { it.isNotBlank() }
            ?: "Recovery request received. Please follow academy admin instructions."
        val accepted = root?.optBoolean("accepted", true) ?: true
        return PasswordRecoveryResult(accepted = accepted, message = msg)
    }

    fun parseAdminAttendanceList(rawBody: String): List<AdminAttendanceEntry> {
        val trimmed = rawBody.trim()
        if (trimmed.isBlank()) return emptyList()
        val arr = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            val root = JSONObject(trimmed)
            val dataObj = root.optJSONObject("data")
            root.optJSONArray("attendance")
                ?: root.optJSONArray("records")
                ?: dataObj?.optJSONArray("attendance")
                ?: dataObj?.optJSONArray("records")
                ?: JSONArray()
        }
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    AdminAttendanceEntry(
                        id = o.optString("id", i.toString()),
                        studentId = o.optString("studentId", o.optString("student_id", "")),
                        studentName = o.optString("studentName", o.optString("fullName", "")),
                        belt = o.optString("belt", o.optString("currentBelt", "")),
                        date = o.optString("date", o.optString("sessionDate", "")),
                        ethiopianDate = o.optString("ethiopianDate", ""),
                        sessionName = o.optString("sessionName", o.optString("className", "")),
                        status = AttendanceStatus.fromRaw(o.optString("status", "PRESENT")),
                        notes = o.optString("notes", ""),
                        recordedBy = o.optString("recordedBy", o.optString("coach", ""))
                    )
                )
            }
        }
    }

    fun buildRecordAttendanceJson(req: RecordAttendanceRequest): String {
        val arr = JSONArray()
        req.records.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("studentId", item.studentId.trim())
                    put("status", item.status.apiValue)
                    if (item.notes.isNotBlank()) put("notes", item.notes.trim())
                }
            )
        }
        return JSONObject().apply {
            put("date", req.date.trim())
            if (req.ethiopianDate.isNotBlank()) put("ethiopianDate", req.ethiopianDate.trim())
            put("sessionName", req.sessionName.trim())
            put("records", arr)
        }.toString()
    }

    fun parseStaffList(rawBody: String): List<StaffMemberRecord> {
        val trimmed = rawBody.trim()
        if (trimmed.isBlank()) return emptyList()
        val arr = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            val root = JSONObject(trimmed)
            val dataObj = root.optJSONObject("data")
            root.optJSONArray("staff")
                ?: root.optJSONArray("coaches")
                ?: root.optJSONArray("users")
                ?: dataObj?.optJSONArray("staff")
                ?: dataObj?.optJSONArray("users")
                ?: JSONArray()
        }
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(parseSingleStaffObject(o, fallbackId = "staff_$i"))
            }
        }
    }

    fun parseSingleStaff(rawBody: String): StaffMemberRecord {
        val root = JSONObject(rawBody.trim())
        val obj = root.optJSONObject("staff")
            ?: root.optJSONObject("user")
            ?: root.optJSONObject("data")?.optJSONObject("staff")
            ?: root.optJSONObject("data")
            ?: root
        return parseSingleStaffObject(obj)
    }

    private fun parseSingleStaffObject(o: JSONObject, fallbackId: String = ""): StaffMemberRecord {
        return StaffMemberRecord(
            id = o.optString("id", o.optString("uid", fallbackId)),
            name = o.optString("name", o.optString("displayName", o.optString("fullName", "Academy Staff"))),
            email = o.optString("email", ""),
            phone = o.optString("phone", ""),
            role = AcademyRole.fromRaw(o.optString("role", "COACH")),
            specialization = o.optString("specialization", o.optString("notes", "")),
            isActive = o.optBoolean("isActive", o.optString("status", "ACTIVE").equals("ACTIVE", ignoreCase = true)),
            createdAt = o.optString("createdAt", "")
        )
    }

    fun buildStaffMemberJson(req: StaffMemberRequest): String {
        return JSONObject().apply {
            put("name", req.name.trim())
            put("displayName", req.name.trim())
            put("email", req.email.trim())
            if (req.phone.isNotBlank()) put("phone", req.phone.trim())
            if (req.password.isNotBlank()) put("password", req.password)
            put("role", req.role.apiLabel)
            if (req.specialization.isNotBlank()) put("specialization", req.specialization.trim())
            put("isActive", req.isActive)
            put("status", if (req.isActive) "ACTIVE" else "INACTIVE")
        }.toString()
    }

    fun parseScheduleList(rawBody: String): List<TrainingScheduleItem> {
        val trimmed = rawBody.trim()
        if (trimmed.isBlank()) return emptyList()
        val arr = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            val root = JSONObject(trimmed)
            val dataObj = root.optJSONObject("data")
            root.optJSONArray("schedule")
                ?: root.optJSONArray("sessions")
                ?: root.optJSONArray("timetable")
                ?: dataObj?.optJSONArray("schedule")
                ?: dataObj?.optJSONArray("sessions")
                ?: JSONArray()
        }
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    TrainingScheduleItem(
                        id = o.optString("id", i.toString()),
                        dayOfWeek = o.optString("dayOfWeek", o.optString("day", "")),
                        timeRange = o.optString("timeRange", o.optString("time", "")),
                        groupName = o.optString("groupName", o.optString("group", "")),
                        coach = o.optString("coach", o.optString("instructor", "")),
                        location = o.optString("location", o.optString("hall", "Main Dojang"))
                    )
                )
            }
        }
    }

    fun buildScheduleJson(req: TrainingScheduleRequest): String {
        return JSONObject().apply {
            put("dayOfWeek", req.dayOfWeek.trim())
            put("timeRange", req.timeRange.trim())
            put("groupName", req.groupName.trim())
            put("coach", req.coach.trim())
            put("location", req.location.trim().ifBlank { "Main Dojang" })
        }.toString()
    }

    fun parseAuditLogs(rawBody: String): List<AuditLogEntry> {
        val trimmed = rawBody.trim()
        if (trimmed.isBlank()) return emptyList()
        val arr = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            val root = JSONObject(trimmed)
            val dataObj = root.optJSONObject("data")
            root.optJSONArray("logs")
                ?: root.optJSONArray("auditLogs")
                ?: dataObj?.optJSONArray("logs")
                ?: dataObj?.optJSONArray("auditLogs")
                ?: JSONArray()
        }
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    AuditLogEntry(
                        id = o.optString("id", i.toString()),
                        timestamp = o.optString("timestamp", o.optString("createdAt", "")),
                        actorEmail = o.optString("actorEmail", o.optString("adminEmail", "")),
                        actorRole = o.optString("actorRole", o.optString("role", "")),
                        action = o.optString("action", o.optString("event", "")),
                        targetType = o.optString("targetType", ""),
                        targetId = o.optString("targetId", ""),
                        details = o.optString("details", o.optString("reason", ""))
                    )
                )
            }
        }
    }
}
