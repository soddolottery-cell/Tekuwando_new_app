package com.example.core.network

import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject

object PortalJsonParsers {

    val ethiopianMonths = listOf(
        1 to "Meskerem",
        2 to "Tikimt",
        3 to "Hidar",
        4 to "Tahsas",
        5 to "Tir",
        6 to "Yekatit",
        7 to "Megabit",
        8 to "Miazia",
        9 to "Ginbot",
        10 to "Sene",
        11 to "Hamle",
        12 to "Nehase",
        13 to "Pagume"
    )

    fun ethiopianMonthName(month: Int?): String {
        return ethiopianMonths.firstOrNull { it.first == month }?.second ?: ""
    }

    fun buildStudentLoginJson(studentId: String, password: String): String {
        val cleanId = studentId.trim()
        return JSONObject().apply {
            put("studentId", cleanId)
            put("password", password)
        }.toString()
    }

    fun parseStudentLoginResponse(rawBody: String, fallbackStudentId: String): AdminSession? {
        val root = runCatching { JSONObject(rawBody.trim()) }.getOrNull() ?: return null
        val dataObj = root.optJSONObject("data") ?: root
        val studentObj = dataObj.optJSONObject("student")
            ?: dataObj.optJSONObject("user")
            ?: root.optJSONObject("student")
            ?: root.optJSONObject("user")

        val token = dataObj.firstNonBlank(
            "token", "studentToken", "accessToken", "access_token", "idToken", "sessionToken", "jwt"
        ) ?: root.firstNonBlank(
            "token", "studentToken", "accessToken", "access_token", "idToken", "sessionToken", "jwt"
        ) ?: studentObj?.firstNonBlank("token", "accessToken", "idToken")
            ?: return null

        val parsedStudent = studentObj?.let { JsonParsers.parseStudentObject(it) }
        val resolvedStudentId = parsedStudent?.studentId?.takeIf { it.isNotBlank() }
            ?: dataObj.firstNonBlank("studentId", "student_id")
            ?: root.firstNonBlank("studentId", "student_id")
            ?: fallbackStudentId.trim()
        if (resolvedStudentId.isBlank()) return null

        val displayName = parsedStudent?.fullName?.takeIf { it != "Unnamed Student" && it.isNotBlank() }
            ?: studentObj?.firstNonBlank("fullName", "name", "displayName")
            ?: dataObj.firstNonBlank("fullName", "name", "displayName")
            ?: resolvedStudentId

        val email = studentObj?.firstNonBlank("email")
            ?: dataObj.firstNonBlank("email")
            ?: resolvedStudentId

        val rawStatus = studentObj?.firstNonBlank("accountStatus", "account_status", "status")
            ?: dataObj.firstNonBlank("accountStatus", "account_status", "status")
            ?: root.firstNonBlank("accountStatus", "account_status", "status")
            ?: parsedStudent?.status?.apiValue
            ?: "active"
        val studentActive = parsedStudent?.status == null || parsedStudent.status == StudentStatus.ACTIVE
        val normalizedStatus = rawStatus.trim().lowercase()
        val isActive = studentActive && normalizedStatus !in setOf(
            "inactive", "disabled", "suspended", "terminated", "archived", "blocked", "locked", "revoked", "false", "0"
        )

        val expiresInSeconds = dataObj.optLong("expiresIn", 0L).takeIf { it > 0L }
            ?: root.optLong("expiresIn", 0L).takeIf { it > 0L }
        val expiresAtMillis = expiresInSeconds?.let { System.currentTimeMillis() + (it * 1000L) }

        return AdminSession(
            token = token,
            email = email,
            displayName = displayName,
            role = AcademyRole.STUDENT.apiLabel,
            expiresAtMillis = expiresAtMillis,
            userType = "student",
            studentId = resolvedStudentId,
            accountStatus = rawStatus,
            isAccountActive = isActive
        )
    }

    fun parseStudentPortalData(rawBody: String): StudentPortalData {
        val root = JSONObject(rawBody.trim())
        val dataObj = root.optJSONObject("data") ?: root
        val studentObj = dataObj.optJSONObject("student")
            ?: root.optJSONObject("student")
            ?: dataObj.optJSONObject("profile")
            ?: root.optJSONObject("profile")
            ?: dataObj

        val student = JsonParsers.parseStudentObject(studentObj)
        val rawPortalPhoto = studentObj.firstNonBlank(
            "photoUrl", "photo_url", "profilePhotoUrl", "profilePhoto", "avatarUrl", "imageUrl"
        ) ?: dataObj.firstNonBlank("photoUrl", "photo_url", "profilePhotoUrl", "imageUrl") ?: ""
        val profilePhotoUrl = JsonParsers.normalizePhotoUrl(rawPortalPhoto).ifBlank { student.photoUrl }

        val feeObj = dataObj.optJSONObject("feeStatus")
            ?: dataObj.optJSONObject("monthlyFeeStatus")
            ?: dataObj.optJSONObject("fee")
            ?: dataObj.optJSONObject("billing")
            ?: root.optJSONObject("feeStatus")
            ?: root.optJSONObject("fee")

        val monthlyFee = feeObj?.optDoubleOrNull(
            "amount", "monthlyFee", "currentMonthlyFee", "fee", "monthlyFeeETB", "monthlyFeeEtb", "currentMonthlyFeeETB"
        ) ?: dataObj.optDoubleOrNull(
            "monthlyFee", "currentMonthlyFee", "feeAmount", "monthlyFeeETB", "monthlyFeeEtb", "currentMonthlyFeeETB"
        )

        val currency = feeObj?.firstNonBlank("currency")
            ?: dataObj.firstNonBlank("currency")
            ?: "ETB"

        val feeStatusLabel = feeObj?.firstNonBlank("status", "paymentStatus", "label")
            ?: dataObj.firstNonBlank("monthlyFeeStatus", "feeStatus", "paymentStatus")
            ?: ""

        val billingPeriod = feeObj?.firstNonBlank("period", "billingPeriod", "ethiopianPeriod")
            ?: dataObj.firstNonBlank("currentBillingPeriod", "billingPeriod")
            ?: ""

        val submissionsArr = dataObj.optJSONArray("paymentSubmissions")
            ?: dataObj.optJSONArray("payments")
            ?: dataObj.optJSONArray("paymentEvidence")
            ?: dataObj.optJSONArray("paymentHistory")
            ?: root.optJSONArray("paymentSubmissions")
            ?: root.optJSONArray("payments")
            ?: JSONArray()
        val submissions = parsePaymentSubmissionsArray(submissionsArr)

        val attendanceObj = dataObj.optJSONObject("attendance") ?: root.optJSONObject("attendance")
        val attendanceSummary = attendanceObj?.firstNonBlank("summary", "rate", "status")
            ?: dataObj.firstNonBlank("attendanceSummary")
            ?: ""
        val attendanceArr = dataObj.optJSONArray("attendanceHistory")
            ?: attendanceObj?.optJSONArray("records")
            ?: dataObj.optJSONArray("attendanceRecords")
            ?: JSONArray()
        val attendanceRecords = parseAttendanceArray(attendanceArr)

        val examsArr = dataObj.optJSONArray("exams")
            ?: dataObj.optJSONArray("examResults")
            ?: root.optJSONArray("exams")
            ?: JSONArray()
        val examResults = parseExamResultsArray(examsArr)

        val availableExamsArr = dataObj.optJSONArray("availableExams")
            ?: dataObj.optJSONArray("onlineExams")
            ?: root.optJSONArray("availableExams")
            ?: JSONArray()
        val availableExams = EnterpriseJsonParsers.parseOnlineExamsArray(availableExamsArr)

        val scheduleArr = dataObj.optJSONArray("schedule")
            ?: dataObj.optJSONArray("trainingSchedule")
            ?: root.optJSONArray("schedule")
            ?: JSONArray()
        val trainingSchedule = parseScheduleArray(scheduleArr)

        val announcementsArr = dataObj.optJSONArray("announcements")
            ?: root.optJSONArray("announcements")
            ?: JSONArray()
        val announcements = parseAnnouncementsArray(announcementsArr)

        val notificationsArr = dataObj.optJSONArray("notifications")
            ?: root.optJSONArray("notifications")
            ?: JSONArray()
        val notifications = parseNotificationsArray(notificationsArr)
        val unreadCount = dataObj.optIntOrNull("unreadNotificationCount", "unreadCount")
            ?: notifications.count { !it.isRead }

        val academyObj = dataObj.optJSONObject("academy")
            ?: dataObj.optJSONObject("academySettings")
            ?: dataObj.optJSONObject("feeSettings")
            ?: dataObj.optJSONObject("paymentSettings")
            ?: dataObj.optJSONObject("settings")
            ?: root.optJSONObject("academy")
            ?: root.optJSONObject("feeSettings")
            ?: root.optJSONObject("settings")

        val bankObj = dataObj.optJSONObject("bankAccount")
            ?: dataObj.optJSONObject("academyBank")
            ?: dataObj.optJSONObject("paymentAccount")
            ?: dataObj.optJSONObject("bankDetails")
            ?: dataObj.optJSONObject("bankInfo")
            ?: dataObj.optJSONObject("bank")
            ?: feeObj?.optJSONObject("bankAccount")
            ?: feeObj?.optJSONObject("academyBank")
            ?: academyObj?.optJSONObject("bankAccount")
            ?: academyObj?.optJSONObject("academyBank")
            ?: root.optJSONObject("bankAccount")
            ?: root.optJSONObject("academyBank")
            ?: root.optJSONObject("bankDetails")
            ?: root.optJSONObject("bankInfo")

        val bankNameKeys = arrayOf("bankName", "bank_name", "academyBankName", "academy_bank_name", "paymentBankName")
        val bankNumberKeys = arrayOf(
            "bankAccountNumber", "bank_account_number", "accountNumber", "account_number",
            "academyAccountNumber", "academy_account_number", "accountNo", "account_no",
            "bankNumber", "bank_number", "iban"
        )
        val bankHolderKeys = arrayOf(
            "bankAccountHolder", "bank_account_holder", "accountHolder", "account_holder",
            "accountName", "account_name", "beneficiaryName", "holderName"
        )

        val bankName = bankObj?.firstNonBlank(*bankNameKeys)
            ?: academyObj?.firstNonBlank(*bankNameKeys)
            ?: feeObj?.firstNonBlank(*bankNameKeys)
            ?: dataObj.firstNonBlank(*bankNameKeys)
            ?: root.firstNonBlank(*bankNameKeys)
            ?: ""
        val bankAccountNumber = bankObj?.firstNonBlank(*bankNumberKeys)
            ?: academyObj?.firstNonBlank(*bankNumberKeys)
            ?: feeObj?.firstNonBlank(*bankNumberKeys)
            ?: dataObj.firstNonBlank(*bankNumberKeys)
            ?: root.firstNonBlank(*bankNumberKeys)
            ?: ""
        val bankAccountHolder = bankObj?.firstNonBlank(*bankHolderKeys)
            ?: academyObj?.firstNonBlank(*bankHolderKeys)
            ?: feeObj?.firstNonBlank(*bankHolderKeys)
            ?: dataObj.firstNonBlank(*bankHolderKeys)
            ?: root.firstNonBlank(*bankHolderKeys)
            ?: ""

        val parsedActiveAccounts = JsonParsers.parseBankAccountsList(rawBody).filter { it.isActive }
        val resolvedAccounts = if (parsedActiveAccounts.isNotEmpty()) {
            parsedActiveAccounts
        } else if (bankName.isNotBlank() || bankAccountNumber.isNotBlank()) {
            listOf(
                BankAccountItem(
                    id = "primary",
                    bankName = bankName,
                    accountNumber = bankAccountNumber,
                    accountHolder = bankAccountHolder,
                    isActive = true
                )
            )
        } else {
            emptyList()
        }
        val firstActive = resolvedAccounts.firstOrNull()

        return StudentPortalData(
            student = student,
            profilePhotoUrl = profilePhotoUrl,
            monthlyFee = monthlyFee,
            currency = currency,
            monthlyFeeStatus = feeStatusLabel,
            currentBillingPeriod = billingPeriod,
            bankName = bankName.ifBlank { firstActive?.bankName.orEmpty() },
            bankAccountNumber = bankAccountNumber.ifBlank { firstActive?.accountNumber.orEmpty() },
            bankAccountHolder = bankAccountHolder.ifBlank { firstActive?.accountHolder.orEmpty() },
            activeBankAccounts = resolvedAccounts,
            attendanceSummary = attendanceSummary,
            paymentSubmissions = submissions,
            attendanceRecords = attendanceRecords,
            examResults = examResults,
            availableExams = availableExams,
            trainingSchedule = trainingSchedule,
            announcements = announcements,
            notifications = notifications,
            unreadNotificationCount = unreadCount
        )
    }

    fun parseStudentApplicationsList(rawBody: String): List<StudentApplication> {
        val trimmed = rawBody.trim()
        if (trimmed.isBlank()) return emptyList()
        val arr = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            val root = JSONObject(trimmed)
            val dataObj = root.optJSONObject("data")
            root.optJSONArray("applications")
                ?: root.optJSONArray("studentApplications")
                ?: root.optJSONArray("items")
                ?: dataObj?.optJSONArray("applications")
                ?: dataObj?.optJSONArray("studentApplications")
                ?: dataObj?.optJSONArray("items")
                ?: root.optJSONArray("data")
                ?: JSONArray()
        }
        val result = ArrayList<StudentApplication>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            result.add(parseApplicationObject(obj))
        }
        return result
    }

    fun parseSingleApplication(rawBody: String): StudentApplication {
        val trimmed = rawBody.trim()
        if (trimmed.isEmpty()) {
            return StudentApplication(id = "", fullName = "Applicant", status = SubmissionStatus.PENDING)
        }
        val root = JSONObject(trimmed)
        val obj = root.optJSONObject("application")
            ?: root.optJSONObject("data")?.optJSONObject("application")
            ?: root.optJSONObject("data")
            ?: root
        val parsed = parseApplicationObject(obj)
        val rootStatus = root.firstNonBlank("status", "decision", "applicationStatus")
        return if (parsed.status == SubmissionStatus.PENDING && !rootStatus.isNullOrBlank()) {
            parsed.copy(status = SubmissionStatus.fromRaw(rootStatus))
        } else {
            parsed
        }
    }

    private fun parseApplicationObject(obj: JSONObject): StudentApplication {
        val id = obj.firstNonBlank("id", "applicationId", "application_id") ?: ""
        val fullName = obj.firstNonBlank("fullName", "name", "studentName", "applicantName") ?: "Applicant"
        val phone = obj.firstNonBlank("phone", "phoneNumber", "mobile") ?: ""
        val dob = obj.firstNonBlank("dateOfBirth", "dob", "birthDate") ?: ""
        val gender = obj.firstNonBlank("gender", "sex") ?: ""
        val emergencyContact = obj.firstNonBlank("emergencyContact", "emergencyContactName") ?: ""
        val emergencyPhone = obj.firstNonBlank("emergencyPhone", "emergencyContactPhone") ?: ""
        val notes = obj.firstNonBlank("notes", "note", "remarks") ?: ""
        val status = SubmissionStatus.fromRaw(obj.firstNonBlank("status", "applicationStatus"))
        val submittedAt = obj.firstNonBlank("submittedAt", "createdAt", "appliedAt", "timestamp") ?: ""
        val reviewedAt = obj.firstNonBlank("reviewedAt", "approvedAt", "rejectedAt", "updatedAt") ?: ""
        val reviewedBy = obj.firstNonBlank("reviewedBy", "approvedBy", "adminEmail") ?: ""
        val rejectionReason = obj.firstNonBlank("rejectionReason", "reason") ?: ""
        val studentId = obj.firstNonBlank("studentId", "student_id") ?: ""
        return StudentApplication(
            id = id,
            fullName = fullName,
            phone = phone,
            dateOfBirth = dob,
            gender = gender,
            emergencyContact = emergencyContact,
            emergencyPhone = emergencyPhone,
            notes = notes,
            status = status,
            submittedAt = submittedAt,
            reviewedAt = reviewedAt,
            reviewedBy = reviewedBy,
            rejectionReason = rejectionReason,
            studentId = studentId
        )
    }

    fun parsePaymentSubmissionsList(rawBody: String): List<PaymentSubmission> {
        val trimmed = rawBody.trim()
        if (trimmed.isBlank()) return emptyList()
        val arr = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            val root = JSONObject(trimmed)
            val dataObj = root.optJSONObject("data")
            root.optJSONArray("submissions")
                ?: root.optJSONArray("paymentSubmissions")
                ?: root.optJSONArray("payments")
                ?: root.optJSONArray("items")
                ?: dataObj?.optJSONArray("submissions")
                ?: dataObj?.optJSONArray("paymentSubmissions")
                ?: dataObj?.optJSONArray("payments")
                ?: root.optJSONArray("data")
                ?: JSONArray()
        }
        return parsePaymentSubmissionsArray(arr)
    }

    fun parseSinglePaymentSubmission(rawBody: String): PaymentSubmission {
        val trimmed = rawBody.trim()
        if (trimmed.isEmpty()) {
            return PaymentSubmission(id = "")
        }
        val root = JSONObject(trimmed)
        val dataObj = root.optJSONObject("data")
        val obj = root.optJSONObject("submission")
            ?: root.optJSONObject("paymentSubmission")
            ?: root.optJSONObject("payment")
            ?: dataObj?.optJSONObject("submission")
            ?: dataObj?.optJSONObject("paymentSubmission")
            ?: dataObj
            ?: root
        val parsed = parsePaymentSubmissionObject(obj)
        val rootId = root.firstNonBlank("submissionId", "submission_id", "id", "_id", "paymentId", "documentId")
        val rootStatus = root.firstNonBlank("status", "decision", "reviewStatus")
        return parsed.copy(
            id = parsed.id.ifBlank { rootId.orEmpty() },
            status = if (parsed.status == SubmissionStatus.PENDING && !rootStatus.isNullOrBlank()) {
                SubmissionStatus.fromRaw(rootStatus)
            } else {
                parsed.status
            }
        )
    }

    private fun parsePaymentSubmissionsArray(arr: JSONArray): List<PaymentSubmission> {
        val result = ArrayList<PaymentSubmission>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            result.add(parsePaymentSubmissionObject(obj))
        }
        return result
    }

    private fun parsePaymentSubmissionObject(obj: JSONObject): PaymentSubmission {
        val studentObj = obj.optJSONObject("student")
            ?: obj.optJSONObject("member")
            ?: obj.optJSONObject("payer")
        val ethDateObj = obj.optJSONObject("ethiopianDate")
            ?: obj.optJSONObject("billingPeriodObj")
            ?: obj.optJSONObject("billing")

        val id = obj.firstNonBlank(
            "submissionId", "submission_id", "id", "_id", "paymentId", "documentId"
        ) ?: ""
        val studentId = obj.firstNonBlank("studentId", "student_id", "studentCode", "memberId")
            ?: studentObj?.firstNonBlank("studentId", "student_id", "code", "id")
            ?: ""
        val studentName = obj.firstNonBlank(
            "studentName", "studentFullName", "student_name", "fullName", "name", "payerName"
        ) ?: studentObj?.firstNonBlank("fullName", "full_name", "name", "studentName")
            ?: ""
        val amount = obj.optDoubleOrNull(
            "amountETB",
            "amountEtb",
            "amount",
            "amount_etb",
            "amountInEtb",
            "feeAmount",
            "monthlyFeeETB",
            "monthlyFeeEtb",
            "monthlyFee",
            "feeETB",
            "paidAmountETB",
            "paidAmount",
            "submittedAmount",
            "expectedAmount",
            "totalAmount",
            "paymentAmountETB",
            "paymentAmount",
            "etbAmount"
        )
        val currency = obj.firstNonBlank("currency", "currencyCode") ?: "ETB"
        val bankRef = obj.firstNonBlank(
            "bankReference",
            "bank_reference",
            "referenceNumber",
            "reference_number",
            "reference",
            "transactionRef",
            "transactionReference",
            "txRef",
            "receiptRef",
            "bankRef",
            "bankTransactionId",
            "paymentReference",
            "receiptReference",
            "refNumber"
        ) ?: ""
        val rawMonthText = obj.firstNonBlank("ethiopianMonth", "ethiopian_month", "ethMonth", "billingMonth", "month")
            ?: ethDateObj?.firstNonBlank("month", "ethiopianMonth")
        val ethMonth = obj.optIntOrNull("ethiopianMonth", "ethiopian_month", "ethMonth", "billingMonth", "month", "forMonth")
            ?: ethDateObj?.optIntOrNull("month", "ethiopianMonth")
            ?: rawMonthText?.let { text ->
                ethiopianMonths.firstOrNull { it.second.equals(text.trim(), ignoreCase = true) }?.first
            }
        val ethMonthName = obj.firstNonBlank(
            "ethiopianMonthName", "ethiopian_month_name", "monthName", "billingMonthName"
        ) ?: ethDateObj?.firstNonBlank("monthName", "ethiopianMonthName")
            ?: ethiopianMonthName(ethMonth)
        val ethYear = obj.optIntOrNull("ethiopianYear", "ethiopian_year", "ethYear", "billingYear", "year", "forYear")
            ?: ethDateObj?.optIntOrNull("year", "ethiopianYear")
        val billingLabel = obj.firstNonBlank(
            "ethiopianBillingPeriod",
            "billingPeriodLabel",
            "billingPeriod",
            "billing_period",
            "periodLabel",
            "period",
            "monthLabel"
        ) ?: ethDateObj?.firstNonBlank("formatted", "label", "billingPeriod")
            ?: buildString {
                if (ethMonthName.isNotBlank()) append(ethMonthName)
                else if (ethMonth != null) append("Month $ethMonth")
                if (ethYear != null) {
                    if (isNotEmpty()) append(" ")
                    append("$ethYear E.C.")
                }
            }
        val status = SubmissionStatus.fromRaw(obj.firstNonBlank("status", "decision", "reviewStatus"))
        val submittedAt = obj.firstNonBlank(
            "submittedAt",
            "submitted_at",
            "submissionDate",
            "dateSubmitted",
            "createdAt",
            "created_at",
            "uploadedAt",
            "uploaded_at",
            "paidAt",
            "timestamp"
        ) ?: ""
        val reviewedAt = obj.firstNonBlank("reviewedAt", "decidedAt", "updatedAt") ?: ""
        val reviewedBy = obj.firstNonBlank("reviewedBy", "decidedBy", "adminEmail") ?: ""
        val rejectionReason = obj.firstNonBlank("rejectionReason", "reason", "decisionNote") ?: ""
        val evidenceUrl = obj.firstNonBlank("evidenceUrl", "receiptUrl", "fileUrl", "imageUrl") ?: ""
        val fileName = obj.firstNonBlank("fileName", "receiptFileName", "originalName") ?: ""
        val mimeType = obj.firstNonBlank("mimeType", "contentType", "fileType") ?: ""
        val notes = obj.firstNonBlank("notes", "note", "studentNote") ?: ""

        val payerObj = obj.optJSONObject("payer")
        val beneficiaryObj = obj.optJSONObject("beneficiary")

        val beneficiaryId = obj.firstNonBlank("beneficiaryStudentId", "beneficiary_student_id")
            ?: beneficiaryObj?.firstNonBlank("studentId", "student_id", "id")
            ?: studentId
        val beneficiaryName = obj.firstNonBlank("beneficiaryName", "beneficiary_name")
            ?: beneficiaryObj?.firstNonBlank("fullName", "name")
            ?: studentName
        val payerId = obj.firstNonBlank("payerStudentId", "payer_student_id")
            ?: payerObj?.firstNonBlank("studentId", "student_id", "id")
            ?: studentId
        val payerName = obj.firstNonBlank("payerName", "payer_name")
            ?: payerObj?.firstNonBlank("fullName", "name")
            ?: studentName
        val isThirdParty = obj.optBoolean(
            "isThirdPartyPayment",
            obj.optInt("is_third_party", 0) == 1 ||
                (payerId.isNotBlank() && beneficiaryId.isNotBlank() && !payerId.equals(beneficiaryId, ignoreCase = true))
        )

        return PaymentSubmission(
            id = id,
            studentId = studentId.ifBlank { beneficiaryId },
            studentName = studentName.ifBlank { beneficiaryName },
            payerStudentId = payerId,
            payerName = payerName,
            beneficiaryStudentId = beneficiaryId,
            beneficiaryName = beneficiaryName,
            isThirdPartyPayment = isThirdParty,
            amount = amount,
            currency = currency,
            bankReference = bankRef,
            ethiopianMonth = ethMonth,
            ethiopianMonthName = ethMonthName,
            ethiopianYear = ethYear,
            billingPeriodLabel = billingLabel,
            status = status,
            submittedAt = submittedAt,
            reviewedAt = reviewedAt,
            reviewedBy = reviewedBy,
            rejectionReason = rejectionReason,
            evidenceUrl = evidenceUrl,
            fileName = fileName,
            mimeType = mimeType,
            notes = notes
        )
    }

    fun parseEvidenceFromJson(submissionId: String, rawBody: String): EvidenceContent {
        val root = JSONObject(rawBody.trim())
        val dataObj = root.optJSONObject("evidence")
            ?: root.optJSONObject("data")
            ?: root
        val imageUrl = dataObj.firstNonBlank("url", "signedUrl", "evidenceUrl", "receiptUrl", "fileUrl", "imageUrl")
        val mimeType = dataObj.firstNonBlank("mimeType", "contentType", "fileType") ?: "image/jpeg"
        val fileName = dataObj.firstNonBlank("fileName", "name") ?: "receipt_$submissionId"
        val rawBase64 = dataObj.firstNonBlank("base64", "dataBase64", "fileBase64", "content", "imageBase64")
        val cleanedBase64 = rawBase64?.substringAfter("base64,", rawBase64)
        val decodedBytes = cleanedBase64?.let {
            runCatching { Base64.decode(it, Base64.DEFAULT) }.getOrNull()
        }
        return EvidenceContent(
            submissionId = submissionId,
            imageUrl = imageUrl,
            base64Data = cleanedBase64,
            rawBytes = decodedBytes,
            mimeType = mimeType,
            fileName = fileName
        )
    }

    fun buildPaymentEvidenceJson(req: PaymentEvidenceSubmissionRequest): String {
        val base64 = Base64.encodeToString(req.fileBytes, Base64.NO_WRAP)
        val monthName = ethiopianMonthName(req.ethiopianMonth)
        return JSONObject().apply {
            put("paymentAttemptId", req.paymentAttemptId.trim())
            put("attemptId", req.paymentAttemptId.trim())
            put("bankReference", req.bankReference.trim())
            put("referenceNumber", req.bankReference.trim())
            put("reference", req.bankReference.trim())
            if (req.amount != null) {
                val cleanAmt: Any = if (req.amount % 1.0 == 0.0) req.amount.toLong() else req.amount
                put("amount", cleanAmt)
            }
            put("ethiopianMonth", req.ethiopianMonth)
            put("ethiopianMonthName", monthName)
            put("ethiopianYear", req.ethiopianYear)
            put("billingPeriod", "$monthName ${req.ethiopianYear}")
            if (req.notes.isNotBlank()) {
                put("notes", req.notes.trim())
            }
            if (!req.payerStudentId.isNullOrBlank()) {
                put("payerStudentId", req.payerStudentId.trim())
            }
            if (!req.beneficiaryStudentId.isNullOrBlank()) {
                put("beneficiaryStudentId", req.beneficiaryStudentId.trim())
                put("recipientStudentId", req.beneficiaryStudentId.trim())
                put("isThirdPartyPayment", req.isThirdPartyPayment)
            }
            if (!req.beneficiaryName.isNullOrBlank()) {
                put("beneficiaryName", req.beneficiaryName.trim())
            }
            put("fileName", req.fileName)
            put("mimeType", req.mimeType)
            put("contentType", req.mimeType)
            put("fileBase64", base64)
            put("evidenceBase64", base64)
            put("receiptBase64", base64)
        }.toString()
    }

    fun buildApplicationDecisionJson(reason: String = "", approved: Boolean? = null): String {
        val cleanReason = reason.trim()
        return JSONObject().apply {
            when (approved) {
                true -> {
                    put("decision", "APPROVE")
                    put("action", "APPROVE")
                }
                false -> {
                    put("decision", "REJECT")
                    put("action", "REJECT")
                }
                null -> Unit
            }
            put("reason", cleanReason)
            put("note", cleanReason)
            if (cleanReason.isNotBlank() || approved == false) {
                put("rejectionReason", cleanReason)
            }
        }.toString()
    }

    fun buildPaymentDecisionJson(approved: Boolean, reason: String = ""): String {
        val decision = if (approved) "APPROVE" else "REJECT"
        val status = if (approved) "approved" else "rejected"
        val cleanReason = reason.trim()
        return JSONObject().apply {
            put("decision", decision)
            put("action", decision)
            put("status", status)
            put("approved", approved)
            put("reason", cleanReason)
            put("note", cleanReason)
            put("adminNote", cleanReason)
            if (!approved) {
                put("rejectionReason", cleanReason)
            }
        }.toString()
    }

    private fun parseAttendanceArray(arr: JSONArray): List<StudentAttendanceEntry> {
        val list = ArrayList<StudentAttendanceEntry>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            list.add(
                StudentAttendanceEntry(
                    id = obj.firstNonBlank("id") ?: i.toString(),
                    date = obj.firstNonBlank("date", "ethiopianDate", "sessionDate") ?: "",
                    status = obj.firstNonBlank("status") ?: "Recorded",
                    sessionName = obj.firstNonBlank("sessionName", "className", "title") ?: "",
                    notes = obj.firstNonBlank("notes", "note") ?: ""
                )
            )
        }
        return list
    }

    fun parseExamResultsArray(arr: JSONArray): List<StudentExamResult> {
        val list = ArrayList<StudentExamResult>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val pubKeyPresent = when {
                obj.has("published") && !obj.isNull("published") -> "published"
                obj.has("isPublished") && !obj.isNull("isPublished") -> "isPublished"
                obj.has("is_published") && !obj.isNull("is_published") -> "is_published"
                else -> null
            }
            val rawStatus = obj.firstNonBlank("status", "publishStatus")?.lowercase().orEmpty()
            val statusBlocksRelease = rawStatus in setOf(
                "in_progress", "started", "submitted", "pending", "ungraded", "draft", "awaiting_publish"
            )
            val isPublished = if (pubKeyPresent != null) {
                val rawPub = obj.opt(pubKeyPresent)
                rawPub == true || rawPub == 1 || rawPub?.toString().equals("true", ignoreCase = true) || rawPub?.toString() == "1"
            } else {
                !statusBlocksRelease
            }
            if (!isPublished) continue

            val scoreObtained = obj.optDoubleOrNull("scoreObtained", "finalScore", "autoScore")
            val totalMarks = obj.optDoubleOrNull("totalMarks", "maxMarks")
            val passingMarks = obj.optDoubleOrNull("passingMarks", "passMarks")
            val percentage = obj.optDoubleOrNull("percentage")
                ?: if (scoreObtained != null && totalMarks != null && totalMarks > 0) {
                    (scoreObtained / totalMarks) * 100.0
                } else null
            val passedFlag: Boolean? = when {
                obj.has("passed") && !obj.isNull("passed") -> {
                    val v = obj.opt("passed")
                    v == true || v == 1 || v?.toString().equals("true", ignoreCase = true) || v?.toString() == "1"
                }
                scoreObtained != null && passingMarks != null -> scoreObtained >= passingMarks
                else -> null
            }
            val resultStr = obj.firstNonBlank("result", "status")
                ?: when (passedFlag) {
                    true -> "PASS"
                    false -> "FAIL"
                    null -> ""
                }
            val scoreStr = obj.firstNonBlank("score", "grade")
                ?: if (scoreObtained != null && totalMarks != null) {
                    val s = if (scoreObtained % 1.0 == 0.0) scoreObtained.toInt().toString() else scoreObtained.toString()
                    val t = if (totalMarks % 1.0 == 0.0) totalMarks.toInt().toString() else totalMarks.toString()
                    "$s/$t"
                } else ""

            list.add(
                StudentExamResult(
                    id = obj.firstNonBlank("id", "attemptId") ?: i.toString(),
                    examTitle = obj.firstNonBlank("title", "examTitle", "beltTest") ?: "Belt Examination",
                    examCategory = obj.firstNonBlank("examCategory", "category") ?: "Belt Grading",
                    targetBelt = obj.firstNonBlank("targetBelt", "belt", "rank") ?: "",
                    studentName = obj.firstNonBlank("studentName", "fullName") ?: "",
                    studentId = obj.firstNonBlank("studentId", "student_id") ?: "",
                    date = obj.firstNonBlank("date", "examDate", "submittedAt") ?: "",
                    score = scoreStr,
                    result = resultStr,
                    examiner = obj.firstNonBlank("examiner", "coach", "publishedBy") ?: "",
                    scoreObtained = scoreObtained,
                    totalMarks = totalMarks,
                    passingMarks = passingMarks,
                    percentage = percentage,
                    passed = passedFlag,
                    examinerComments = obj.firstNonBlank("examinerComments", "comments") ?: "",
                    published = true,
                    publishedAt = obj.firstNonBlank("publishedAt", "published_at") ?: ""
                )
            )
        }
        return list
    }

    private fun parseScheduleArray(arr: JSONArray): List<TrainingScheduleItem> {
        val list = ArrayList<TrainingScheduleItem>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val isCancelled = obj.optBoolean("cancelled", false) || obj.optBoolean("isCancelled", false)
            val statusRaw = obj.firstNonBlank("status", "sessionStatus")
                ?: if (isCancelled) "cancelled" else "scheduled"
            list.add(
                TrainingScheduleItem(
                    id = obj.firstNonBlank("id") ?: i.toString(),
                    dayOfWeek = obj.firstNonBlank("day", "dayOfWeek") ?: "",
                    timeRange = obj.firstNonBlank("time", "timeRange", "hours") ?: "",
                    groupName = obj.firstNonBlank("group", "groupName", "level", "title") ?: "",
                    coach = obj.firstNonBlank("coach", "instructor") ?: "",
                    location = obj.firstNonBlank("location", "dojang", "hall") ?: "",
                    category = obj.firstNonBlank("category", "trainingCategory", "focus", "type") ?: "",
                    status = statusRaw,
                    changeNote = obj.firstNonBlank("changeNote", "note", "reason", "updateMessage") ?: ""
                )
            )
        }
        return list
    }

    private fun parseAnnouncementsArray(arr: JSONArray): List<AcademyAnnouncement> {
        val list = ArrayList<AcademyAnnouncement>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val catRaw = obj.firstNonBlank("category", "kind", "type")
            list.add(
                AcademyAnnouncement(
                    id = obj.firstNonBlank("id") ?: i.toString(),
                    title = obj.firstNonBlank("title", "subject") ?: "Announcement",
                    body = obj.firstNonBlank("body", "message", "content") ?: "",
                    publishedAt = obj.firstNonBlank("publishedAt", "published_at", "createdAt", "created_at", "timestamp", "date") ?: "",
                    author = obj.firstNonBlank("author", "postedBy", "createdBy", "created_by") ?: "",
                    category = NotificationCategory.fromRaw(catRaw)
                )
            )
        }
        return list
    }

    fun parseNotificationsArray(arr: JSONArray): List<AcademyNotification> {
        val list = ArrayList<AcademyNotification>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val kind = obj.firstNonBlank("category", "kind", "type") ?: "general"
            val isRead = when {
                obj.has("isRead") && !obj.isNull("isRead") -> obj.optBoolean("isRead")
                obj.has("read") && !obj.isNull("read") -> obj.optBoolean("read")
                !obj.firstNonBlank("readAt", "read_at").isNullOrBlank() -> true
                else -> false
            }
            list.add(
                AcademyNotification(
                    id = obj.firstNonBlank("id") ?: i.toString(),
                    title = obj.firstNonBlank("title") ?: "Notification",
                    message = obj.firstNonBlank("message", "body") ?: "",
                    timestamp = obj.firstNonBlank("timestamp", "createdAt", "created_at", "date") ?: "",
                    kind = kind,
                    category = NotificationCategory.fromRaw(kind),
                    isRead = isRead,
                    readAt = obj.firstNonBlank("readAt", "read_at") ?: "",
                    actionRoute = obj.firstNonBlank("actionRoute", "action_route") ?: ""
                )
            )
        }
        return list
    }

    private fun JSONObject.firstNonBlank(vararg keys: String): String? {
        for (key in keys) {
            if (has(key) && !isNull(key)) {
                val raw = opt(key)
                if (raw is JSONObject || raw is JSONArray) continue
                val value = raw?.toString()?.trim()
                if (!value.isNullOrBlank() && value != "null") {
                    return value
                }
            }
        }
        return null
    }

    private fun JSONObject.optIntOrNull(vararg keys: String): Int? {
        for (key in keys) {
            if (has(key) && !isNull(key)) {
                val raw = opt(key)
                when (raw) {
                    is Number -> return raw.toInt()
                    is String -> raw.toIntOrNull()?.let { return it }
                }
            }
        }
        return null
    }

    private fun JSONObject.optDoubleOrNull(vararg keys: String): Double? {
        for (key in keys) {
            if (has(key) && !isNull(key)) {
                val raw = opt(key)
                when (raw) {
                    is Number -> return raw.toDouble()
                    is String -> raw.toDoubleOrNull()?.let { return it }
                }
            }
        }
        return null
    }
}
