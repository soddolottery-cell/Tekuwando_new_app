package com.example.data

import com.example.core.auth.SessionManager
import com.example.core.network.AcademyBankAccountRequest
import com.example.core.network.AcademyNotification
import com.example.core.network.AcademyOpsJsonParsers
import com.example.core.network.AcademyRole
import com.example.core.network.AdminAttendanceEntry
import com.example.core.network.AdminCreateNotificationRequest
import com.example.core.network.AdminExamAttemptSummary
import com.example.core.network.AdminExamDraft
import com.example.core.network.AdminExamMonitoringReport
import com.example.core.network.AdminQuestionDraft
import com.example.core.network.AdminSession
import com.example.core.network.ApiResult
import com.example.core.network.AuditLogEntry
import com.example.core.network.BankAccountItem
import com.example.core.network.BankAccountRequest
import com.example.core.network.BeneficiaryLookupResult
import com.example.core.network.BillingCycleStatus
import com.example.core.network.BirukApiService
import com.example.core.network.DuplicatePaymentAuditEntry
import com.example.core.network.EnterpriseJsonParsers
import com.example.core.network.EthiopianCalendarInfo
import com.example.core.network.EvidenceContent
import com.example.core.network.ExamAttemptSession
import com.example.core.network.ExamQuestion
import com.example.core.network.ExamSubmissionReceipt
import com.example.core.network.FeeAuditEntry
import com.example.core.network.FeeSettings
import com.example.core.network.HealthStatus
import com.example.core.network.JsonParsers
import com.example.core.network.OnlineExam
import com.example.core.network.ParentPortalData
import com.example.core.network.PasswordRecoveryRequest
import com.example.core.network.PasswordRecoveryResult
import com.example.core.network.PaymentAttempt
import com.example.core.network.PaymentEvidenceSubmissionRequest
import com.example.core.network.PaymentSubmission
import com.example.core.network.PortalJsonParsers
import com.example.core.network.RecordAttendanceRequest
import com.example.core.network.RegisterStudentRequest
import com.example.core.network.ScheduleFeeRequest
import com.example.core.network.StaffMemberRecord
import com.example.core.network.StaffMemberRequest
import com.example.core.network.Student
import com.example.core.network.StudentApplication
import com.example.core.network.StudentExamResult
import com.example.core.network.StudentPortalData
import com.example.core.network.StudentSelfRegistrationRequest
import com.example.core.network.StudentStatus
import com.example.core.network.StudentsPage
import com.example.core.network.TelegramPairCode
import com.example.core.network.TrainingScheduleItem
import com.example.core.network.TrainingScheduleRequest
import com.example.core.network.UpdateStudentRequest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody
import org.json.JSONObject
import retrofit2.Response
import kotlinx.coroutines.CancellationException
import java.io.IOException
import java.net.SocketTimeoutException

interface AcademyRepository {
    suspend fun login(email: String, password: String, rememberSession: Boolean = true): ApiResult<AdminSession>
    suspend fun studentLogin(
        studentId: String,
        password: String,
        rememberSession: Boolean = true
    ): ApiResult<AdminSession> {
        return ApiResult.Error("Student authentication not configured in repository.")
    }

    suspend fun getStudentPortal(): ApiResult<StudentPortalData> {
        return ApiResult.Error("Student portal not configured in repository.")
    }

    suspend fun getStudentPhoto(): ApiResult<String> {
        return ApiResult.Error("Student photo retrieval not configured in repository.")
    }

    suspend fun getParentPortal(): ApiResult<ParentPortalData> {
        return ApiResult.Error(
            "Parent-child portal endpoints (GET /parent/me) are not yet enabled on the academy Cloudflare Worker API.",
            statusCode = 501
        )
    }

    suspend fun updateOwnStudentProfile(
        phone: String,
        emergencyContact: String,
        emergencyPhone: String
    ): ApiResult<Student> {
        return ApiResult.Error(
            "Self-service profile updates require backend PATCH /student/me support. Contact Academy Administration to update official contact records.",
            statusCode = 501
        )
    }

    suspend fun startStudentPaymentAttempt(request: com.example.core.network.StartPaymentAttemptRequest): ApiResult<PaymentAttempt> {
        return ApiResult.Error("Payment attempt creation is not configured in repository.")
    }

    suspend fun submitPaymentEvidence(request: PaymentEvidenceSubmissionRequest): ApiResult<PaymentSubmission> {
        return ApiResult.Error("Payment evidence submission not configured in repository.")
    }

    suspend fun getStudents(
        page: Int = 1,
        limit: Int = 15,
        search: String? = null,
        status: StudentStatus? = null
    ): ApiResult<StudentsPage>
    suspend fun getStudent(studentId: String): ApiResult<Student>
    suspend fun registerStudent(request: RegisterStudentRequest): ApiResult<Student>
    suspend fun updateStudent(studentId: String, request: UpdateStudentRequest): ApiResult<Student>
    suspend fun updateStudentStatus(studentId: String, status: StudentStatus): ApiResult<Student> {
        val existing = (getStudent(studentId) as? ApiResult.Success)?.data
        return updateStudent(
            studentId = studentId,
            request = UpdateStudentRequest(
                fullName = existing?.fullName.orEmpty(),
                phone = existing?.phone.orEmpty(),
                dateOfBirth = existing?.dateOfBirth.orEmpty(),
                gender = existing?.gender.orEmpty(),
                belt = existing?.belt.orEmpty(),
                status = status,
                emergencyContact = existing?.emergencyContact.orEmpty(),
                emergencyPhone = existing?.emergencyPhone.orEmpty(),
                notes = existing?.notes.orEmpty()
            )
        )
    }

    suspend fun uploadStudentPhoto(
        studentId: String,
        fileBytes: ByteArray,
        fileName: String,
        mimeType: String
    ): ApiResult<String> {
        return ApiResult.Error(
            "Student photo upload endpoint is not configured in repository.",
            statusCode = 501
        )
    }

    suspend fun removeStudentPhoto(studentId: String): ApiResult<Unit> {
        return ApiResult.Error(
            "Student photo removal endpoint is not configured in repository.",
            statusCode = 501
        )
    }
    suspend fun getFeeSettings(): ApiResult<FeeSettings>
    suspend fun getFeeSettingsWithAudit(): ApiResult<Pair<FeeSettings, List<FeeAuditEntry>>> {
        return when (val res = getFeeSettings()) {
            is ApiResult.Success -> ApiResult.Success(res.data to emptyList())
            is ApiResult.Error -> res
        }
    }
    suspend fun scheduleFeeChange(request: ScheduleFeeRequest): ApiResult<FeeSettings>
    suspend fun cancelPendingFeeChange(): ApiResult<FeeSettings>
    suspend fun getStudentBankSettings(): ApiResult<FeeSettings> {
        return ApiResult.Error("Bank settings endpoint not configured.", statusCode = 501)
    }
    suspend fun getAdminBankSettings(): ApiResult<FeeSettings> {
        return getFeeSettings()
    }
    suspend fun updateAcademyBankAccount(request: AcademyBankAccountRequest): ApiResult<FeeSettings> {
        return ApiResult.Error("Bank account update endpoint not configured.", statusCode = 501)
    }
    suspend fun getAdminPaymentAccounts(): ApiResult<List<BankAccountItem>> {
        return when (val res = getAdminBankSettings()) {
            is ApiResult.Success -> {
                val items = res.data.activeBankAccounts.ifEmpty {
                    if (res.data.bankName.isNotBlank() || res.data.bankAccountNumber.isNotBlank()) {
                        listOf(
                            BankAccountItem(
                                id = "default",
                                bankName = res.data.bankName,
                                accountNumber = res.data.bankAccountNumber,
                                accountHolder = res.data.bankAccountHolder,
                                isActive = true
                            )
                        )
                    } else emptyList()
                }
                ApiResult.Success(items)
            }
            is ApiResult.Error -> res
        }
    }
    suspend fun createAdminPaymentAccount(request: BankAccountRequest): ApiResult<BankAccountItem> {
        return ApiResult.Error("Bank account creation endpoint not configured.", statusCode = 501)
    }
    suspend fun updateAdminPaymentAccount(accountId: String, request: BankAccountRequest): ApiResult<BankAccountItem> {
        return ApiResult.Error("Bank account update endpoint not configured.", statusCode = 501)
    }
    suspend fun generateTelegramPairCode(): ApiResult<TelegramPairCode> {
        return ApiResult.Error("Telegram pairing not configured in repository.")
    }
    suspend fun getStudentApplications(): ApiResult<List<StudentApplication>> {
        return ApiResult.Error("Student applications not configured in repository.")
    }
    suspend fun approveStudentApplication(applicationId: String): ApiResult<StudentApplication> {
        return ApiResult.Error("Application approval not configured in repository.")
    }
    suspend fun rejectStudentApplication(applicationId: String, reason: String = ""): ApiResult<StudentApplication> {
        return ApiResult.Error("Application rejection not configured in repository.")
    }
    suspend fun getPaymentSubmissions(): ApiResult<List<PaymentSubmission>> {
        return ApiResult.Error("Payment submissions not configured in repository.")
    }
    suspend fun getPaymentSubmissionEvidence(submissionId: String): ApiResult<EvidenceContent> {
        return ApiResult.Error("Payment evidence viewer not configured in repository.")
    }
    suspend fun decidePaymentSubmission(
        submissionId: String,
        approved: Boolean,
        reason: String = ""
    ): ApiResult<PaymentSubmission> {
        return ApiResult.Error("Payment review not configured in repository.")
    }
    suspend fun getEthiopianCalendar(): ApiResult<EthiopianCalendarInfo>
    suspend fun getHealth(): ApiResult<HealthStatus>

    // Enterprise Upgrade: Beneficiary Lookup & Duplicate Audit
    suspend fun lookupBeneficiaryStudent(
        studentId: String,
        ethiopianMonth: Int? = null,
        ethiopianYear: Int? = null
    ): ApiResult<BeneficiaryLookupResult> {
        return ApiResult.Error("Beneficiary verification is not enabled on the academy server yet.", statusCode = 501)
    }

    suspend fun getDuplicatePaymentAuditLogs(): ApiResult<List<DuplicatePaymentAuditEntry>> {
        return ApiResult.Success(emptyList())
    }

    // Enterprise Upgrade: Online Exams & Results
    suspend fun getStudentExams(): ApiResult<List<OnlineExam>> {
        return ApiResult.Success(emptyList())
    }

    suspend fun startStudentExam(examId: String): ApiResult<ExamAttemptSession> {
        return ApiResult.Error("Online examination module is not enabled on the academy server yet.", statusCode = 501)
    }

    suspend fun saveExamAnswers(
        examId: String,
        attemptId: String,
        answers: Map<String, String>
    ): ApiResult<Unit> {
        return ApiResult.Error("Online examination autosave is not enabled on the server.", statusCode = 501)
    }

    suspend fun submitStudentExam(
        examId: String,
        attemptId: String,
        answers: Map<String, String>
    ): ApiResult<ExamSubmissionReceipt> {
        return ApiResult.Error("Online examination submission is not enabled on the academy server yet.", statusCode = 501)
    }

    suspend fun getStudentExamResults(): ApiResult<List<StudentExamResult>> {
        return ApiResult.Success(emptyList())
    }

    // Enterprise Upgrade: Notifications Center
    suspend fun getStudentNotifications(): ApiResult<List<AcademyNotification>> {
        return ApiResult.Success(emptyList())
    }

    suspend fun markNotificationRead(notificationId: String): ApiResult<Unit> {
        return ApiResult.Success(Unit)
    }

    suspend fun markAllNotificationsRead(): ApiResult<Unit> {
        return ApiResult.Success(Unit)
    }

    // Enterprise Upgrade: Admin Exams, Grading, Notifications
    suspend fun getAdminExams(): ApiResult<List<OnlineExam>> {
        return ApiResult.Success(emptyList())
    }

    suspend fun createAdminExam(draft: AdminExamDraft): ApiResult<OnlineExam> {
        return ApiResult.Error("Exam management endpoint is not enabled on the academy server yet.", statusCode = 501)
    }

    suspend fun updateAdminExam(examId: String, draft: AdminExamDraft): ApiResult<OnlineExam> {
        return ApiResult.Error("Exam editing endpoint is not enabled on the academy server yet.", statusCode = 501)
    }

    suspend fun deleteAdminExam(examId: String): ApiResult<Unit> {
        return ApiResult.Error("Exam deletion endpoint is not enabled on the academy server yet.", statusCode = 501)
    }

    suspend fun archiveAdminExam(examId: String): ApiResult<Unit> {
        return ApiResult.Error("Exam archive endpoint is not enabled on the academy server yet.", statusCode = 501)
    }

    suspend fun setAdminExamClosed(examId: String, closed: Boolean): ApiResult<OnlineExam> {
        return ApiResult.Error("Exam window control endpoint is not enabled on the academy server yet.", statusCode = 501)
    }

    suspend fun getAdminExamQuestions(examId: String): ApiResult<List<ExamQuestion>> {
        return ApiResult.Success(emptyList())
    }

    suspend fun addAdminExamQuestion(examId: String, question: AdminQuestionDraft): ApiResult<Unit> {
        return ApiResult.Error("Question bank endpoint is not enabled on the academy server yet.", statusCode = 501)
    }

    suspend fun updateAdminExamQuestion(
        examId: String,
        questionId: String,
        question: AdminQuestionDraft
    ): ApiResult<ExamQuestion> {
        return ApiResult.Error("Question update endpoint is not enabled on the academy server yet.", statusCode = 501)
    }

    suspend fun deleteAdminExamQuestion(examId: String, questionId: String): ApiResult<Unit> {
        return ApiResult.Error("Question delete endpoint is not enabled on the academy server yet.", statusCode = 501)
    }

    suspend fun publishAdminExam(examId: String, published: Boolean): ApiResult<Unit> {
        return ApiResult.Error("Exam publish endpoint is not enabled on the academy server yet.", statusCode = 501)
    }

    suspend fun getAdminExamAttempts(examId: String): ApiResult<List<AdminExamAttemptSummary>> {
        return ApiResult.Success(emptyList())
    }

    suspend fun getAdminExamMonitoring(examId: String): ApiResult<Pair<List<AdminExamAttemptSummary>, AdminExamMonitoringReport>> {
        return when (val res = getAdminExamAttempts(examId)) {
            is ApiResult.Success -> ApiResult.Success(
                res.data to EnterpriseJsonParsers.parseAdminExamMonitoring("", examId, res.data)
            )
            is ApiResult.Error -> res
        }
    }

    suspend fun publishAllExamResults(examId: String): ApiResult<Int> {
        return ApiResult.Error("Batch result publication is not enabled on the academy server yet.", statusCode = 501)
    }

    suspend fun gradeAndPublishExamAttempt(
        attemptId: String,
        scoreObtained: Double?,
        examinerComments: String,
        publish: Boolean
    ): ApiResult<Unit> {
        return ApiResult.Error("Exam grading endpoint is not enabled on the academy server yet.", statusCode = 501)
    }

    suspend fun createAdminNotification(request: AdminCreateNotificationRequest): ApiResult<Unit> {
        return ApiResult.Error("Notification dispatch endpoint is not enabled on the academy server yet.", statusCode = 501)
    }

    suspend fun submitStudentApplication(request: StudentSelfRegistrationRequest): ApiResult<StudentApplication> {
        return ApiResult.Error("Online student registration endpoint is not enabled on the academy server yet.", statusCode = 501)
    }

    suspend fun requestPasswordRecovery(request: PasswordRecoveryRequest): ApiResult<PasswordRecoveryResult> {
        return ApiResult.Error("Password recovery endpoint is not enabled on the academy server yet.", statusCode = 501)
    }

    suspend fun getAdminAttendance(date: String? = null): ApiResult<List<AdminAttendanceEntry>> {
        return ApiResult.Success(emptyList())
    }

    suspend fun recordAdminAttendance(request: RecordAttendanceRequest): ApiResult<Unit> {
        return ApiResult.Error("Attendance endpoint is not enabled on the academy server yet.", statusCode = 501)
    }

    suspend fun getStaffMembers(): ApiResult<List<StaffMemberRecord>> {
        return ApiResult.Success(emptyList())
    }

    suspend fun createStaffMember(request: StaffMemberRequest): ApiResult<StaffMemberRecord> {
        return ApiResult.Error("Staff management endpoint is not enabled on the academy server yet.", statusCode = 501)
    }

    suspend fun updateStaffMember(staffId: String, request: StaffMemberRequest): ApiResult<StaffMemberRecord> {
        return ApiResult.Error("Staff management endpoint is not enabled on the academy server yet.", statusCode = 501)
    }

    suspend fun getAdminSchedule(): ApiResult<List<TrainingScheduleItem>> {
        return ApiResult.Success(emptyList())
    }

    suspend fun createAdminScheduleItem(request: TrainingScheduleRequest): ApiResult<TrainingScheduleItem> {
        return ApiResult.Error("Training schedule endpoint is not enabled on the academy server yet.", statusCode = 501)
    }

    suspend fun deleteAdminScheduleItem(scheduleId: String): ApiResult<Unit> {
        return ApiResult.Error("Training schedule endpoint is not enabled on the academy server yet.", statusCode = 501)
    }

    suspend fun getAdminAuditLogs(): ApiResult<List<AuditLogEntry>> {
        return ApiResult.Success(emptyList())
    }
}

class BirukAcademyRepository(
    private val apiService: BirukApiService,
    private val sessionManager: SessionManager
) : AcademyRepository {

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val textMediaType = "text/plain; charset=utf-8".toMediaType()

    private fun <T> requirePermission(
        allowed: (com.example.core.network.RolePermissions) -> Boolean,
        deniedMessage: String
    ): ApiResult<T>? {
        val session = sessionManager.currentSession()
        if (session == null) {
            return ApiResult.Error(
                message = "Authentication required. Please sign in again.",
                statusCode = 401,
                isUnauthorized = true
            )
        }
        if (!session.isAccountActiveAndVerified()) {
            return ApiResult.Error(
                message = if (!session.isAccountActiveStatus()) {
                    "Account is ${session.accountStatus.ifBlank { "inactive" }}. Access denied."
                } else {
                    "Access denied: unrecognized or unverified account role."
                },
                statusCode = 403,
                isUnauthorized = false
            )
        }
        val perms = session.permissions()
        if (!allowed(perms)) {
            return ApiResult.Error(
                message = deniedMessage,
                statusCode = 403,
                isUnauthorized = false
            )
        }
        return null
    }

    override suspend fun login(
        email: String,
        password: String,
        rememberSession: Boolean
    ): ApiResult<AdminSession> {
        val body = JsonParsers.buildLoginJson(email, password).toRequestBody(jsonMediaType)
        val result = execute(skipAuthExpiry = true, call = { apiService.login(body) }) { raw ->
            JsonParsers.parseLoginResponse(raw, email.trim())
                ?: throw IllegalStateException("Login succeeded but no authentication token was returned.")
        }
        return when (result) {
            is ApiResult.Success -> {
                val session = result.data
                when {
                    !session.isAccountActiveStatus() -> ApiResult.Error(
                        message = "Account is ${session.accountStatus.ifBlank { "inactive" }}. Contact Academy Administration.",
                        statusCode = 403
                    )
                    session.resolvedRole() == AcademyRole.UNKNOWN || !session.hasVerifiedIdentity() -> ApiResult.Error(
                        message = "Access denied: unrecognized or unverified account role.",
                        statusCode = 403
                    )
                    else -> {
                        sessionManager.onLoginSuccess(session, rememberSession = rememberSession)
                        result
                    }
                }
            }
            is ApiResult.Error -> result
        }
    }

    override suspend fun studentLogin(
        studentId: String,
        password: String,
        rememberSession: Boolean
    ): ApiResult<AdminSession> {
        val body = PortalJsonParsers.buildStudentLoginJson(studentId, password).toRequestBody(jsonMediaType)
        val result = execute(skipAuthExpiry = true, call = { apiService.studentLogin(body) }) { raw ->
            PortalJsonParsers.parseStudentLoginResponse(raw, studentId.trim())
                ?: throw IllegalStateException("Student login succeeded but no authentication token was returned.")
        }
        return when (result) {
            is ApiResult.Success -> {
                val session = result.data
                when {
                    !session.isAccountActiveStatus() -> ApiResult.Error(
                        message = "Student account is ${session.accountStatus.ifBlank { "inactive" }}. Contact Academy Administration.",
                        statusCode = 403
                    )
                    session.resolvedRole() != AcademyRole.STUDENT || !session.hasVerifiedIdentity() -> ApiResult.Error(
                        message = "Access denied: unverified student identity.",
                        statusCode = 403
                    )
                    else -> {
                        sessionManager.onLoginSuccess(session, rememberSession = rememberSession)
                        result
                    }
                }
            }
            is ApiResult.Error -> result
        }
    }

    override suspend fun getStudentPortal(): ApiResult<StudentPortalData> {
        requirePermission<StudentPortalData>(
            allowed = { it.isStudent },
            deniedMessage = "Access denied. Only student accounts can load the student portal."
        )?.let { return it }
        return execute(call = { apiService.getStudentMe() }) { raw ->
            PortalJsonParsers.parseStudentPortalData(raw)
        }
    }

    override suspend fun getStudentPhoto(): ApiResult<String> {
        requirePermission<String>(
            allowed = { it.isStudent },
            deniedMessage = "Access denied. Only student accounts can retrieve their passport photo."
        )?.let { return it }
        return try {
            val response = apiService.getStudentPhoto()
            if (response.isSuccessful) {
                val body = response.body()
                    ?: return ApiResult.Error("The academy server returned an empty passport photo.")
                val mimeType = response.headers()["Content-Type"]
                    ?.substringBefore(";")?.trim()?.takeIf { it.startsWith("image/") }
                    ?: "image/jpeg"
                val bytes = body.bytes()
                if (bytes.isEmpty()) {
                    ApiResult.Error("The saved passport photo is empty.")
                } else {
                    val encoded = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
                    ApiResult.Success("data:$mimeType;base64,$encoded")
                }
            } else {
                val isUnauthorized = response.code() == 401
                if (isUnauthorized) sessionManager.onTokenExpired()
                val message = JsonParsers.extractErrorMessage(response.errorBody()?.string(), response.code())
                ApiResult.Error(message, statusCode = response.code(), isUnauthorized = isUnauthorized)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: SocketTimeoutException) {
            ApiResult.Error("Request timed out while loading your passport photo.")
        } catch (e: IOException) {
            ApiResult.Error("Unable to load your passport photo. Check your internet connection.")
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Unable to load your passport photo.")
        }
    }

    override suspend fun getParentPortal(): ApiResult<ParentPortalData> {
        requirePermission<ParentPortalData>(
            allowed = { it.isParent && it.canViewLinkedChildren },
            deniedMessage = "Access denied. Parent/Guardian account required."
        )?.let { return it }
        return ApiResult.Error(
            "Parent-child linking endpoints (GET /parent/me) are not yet enabled on the Cloudflare Worker server. View student records through the Student Portal or contact Academy Administration.",
            statusCode = 501
        )
    }

    override suspend fun startStudentPaymentAttempt(
        request: com.example.core.network.StartPaymentAttemptRequest
    ): ApiResult<PaymentAttempt> {
        requirePermission<PaymentAttempt>(
            allowed = { it.canSubmitPaymentEvidence },
            deniedMessage = "Only an active student can start a payment."
        )?.let { return it }
        if (request.beneficiaryStudentId.isBlank() || request.ethiopianMonth !in 1..13 || request.ethiopianYear < 2010) {
            return ApiResult.Error("Invalid payment period or beneficiary.", statusCode = 400)
        }
        val body = JSONObject().apply {
            put("beneficiaryStudentId", request.beneficiaryStudentId.trim())
            put("ethiopianMonth", request.ethiopianMonth)
            put("ethiopianYear", request.ethiopianYear)
        }.toString().toRequestBody(jsonMediaType)
        return execute(call = { apiService.startStudentPaymentAttempt(body) }) { raw ->
            val root = JSONObject(raw)
            val data = root.optJSONObject("data") ?: root.optJSONObject("attempt") ?: root
            val attemptId = data.optString("attemptId").ifBlank { data.optString("id") }
            require(attemptId.isNotBlank()) { "Payment attempt response did not include an attempt ID." }
            PaymentAttempt(
                attemptId = attemptId,
                createdAt = data.optString("createdAt"),
                expiresAt = data.optString("expiresAt"),
                expiresAtEpochMs = data.optLong("expiresAtEpochMs", 0L),
                amount = if (data.has("amount")) data.optDouble("amount") else null,
                currency = data.optString("currency", "ETB"),
                beneficiaryStudentId = data.optString("beneficiaryStudentId", request.beneficiaryStudentId),
                ethiopianMonth = data.optInt("ethiopianMonth", request.ethiopianMonth),
                ethiopianYear = data.optInt("ethiopianYear", request.ethiopianYear)
            )
        }
    }

    override suspend fun submitPaymentEvidence(
        request: PaymentEvidenceSubmissionRequest
    ): ApiResult<PaymentSubmission> {
        requirePermission<PaymentSubmission>(
            allowed = { it.canSubmitPaymentEvidence },
            deniedMessage = "Access denied. Only student accounts can submit payment evidence."
        )?.let { return it }
        val mediaType = request.mimeType.toMediaTypeOrNull() ?: "application/octet-stream".toMediaType()
        val filePart = MultipartBody.Part.createFormData(
            name = "file",
            filename = request.fileName,
            body = request.fileBytes.toRequestBody(mediaType)
        )
        val monthName = PortalJsonParsers.ethiopianMonthName(request.ethiopianMonth)
        val fields = mutableMapOf<String, RequestBody>(
            "paymentAttemptId" to request.paymentAttemptId.trim().toRequestBody(textMediaType),
            "attemptId" to request.paymentAttemptId.trim().toRequestBody(textMediaType),
            "bankReference" to request.bankReference.trim().toRequestBody(textMediaType),
            "referenceNumber" to request.bankReference.trim().toRequestBody(textMediaType),
            "ethiopianMonth" to request.ethiopianMonth.toString().toRequestBody(textMediaType),
            "ethiopianMonthName" to monthName.toRequestBody(textMediaType),
            "ethiopianYear" to request.ethiopianYear.toString().toRequestBody(textMediaType),
            "billingPeriod" to "$monthName ${request.ethiopianYear}".toRequestBody(textMediaType)
        )
        if (request.amount != null) {
            val amtText = if (request.amount % 1.0 == 0.0) {
                request.amount.toLong().toString()
            } else {
                request.amount.toString()
            }
            fields["amount"] = amtText.toRequestBody(textMediaType)
        }
        if (request.notes.isNotBlank()) {
            fields["notes"] = request.notes.trim().toRequestBody(textMediaType)
        }
        if (!request.payerStudentId.isNullOrBlank()) {
            fields["payerStudentId"] = request.payerStudentId.trim().toRequestBody(textMediaType)
        }
        if (!request.beneficiaryStudentId.isNullOrBlank()) {
            val cleanTargetId = request.beneficiaryStudentId.trim()
            fields["beneficiaryStudentId"] = cleanTargetId.toRequestBody(textMediaType)
            fields["recipientStudentId"] = cleanTargetId.toRequestBody(textMediaType)
            fields["isThirdPartyPayment"] = request.isThirdPartyPayment.toString().toRequestBody(textMediaType)
        }
        if (!request.beneficiaryName.isNullOrBlank()) {
            fields["beneficiaryName"] = request.beneficiaryName.trim().toRequestBody(textMediaType)
        }

        val multipartResult = execute(call = {
            apiService.submitPaymentEvidenceMultipart(filePart, fields)
        }) { raw ->
            PortalJsonParsers.parseSinglePaymentSubmission(raw)
        }

        if (multipartResult is ApiResult.Success) {
            return multipartResult
        }

        val err = multipartResult as ApiResult.Error
        val shouldTryJsonFallback = err.statusCode in listOf(400, 415) &&
            !err.message.contains("authentication", ignoreCase = true)
        if (!shouldTryJsonFallback) {
            return multipartResult
        }

        val jsonBody = PortalJsonParsers.buildPaymentEvidenceJson(request).toRequestBody(jsonMediaType)
        return execute(call = { apiService.submitPaymentEvidenceJson(jsonBody) }) { raw ->
            PortalJsonParsers.parseSinglePaymentSubmission(raw)
        }
    }

    override suspend fun getStudents(
        page: Int,
        limit: Int,
        search: String?,
        status: StudentStatus?
    ): ApiResult<StudentsPage> {
        requirePermission<StudentsPage>(
            allowed = {
                it.canViewStudents || it.canRecordAttendance || it.canManageBelts ||
                    it.canViewReports || it.canRegisterStudents
            },
            deniedMessage = "Access denied. Staff permission required to view student records."
        )?.let { return it }
        return execute(call = {
            apiService.getStudents(
                page = page,
                limit = limit,
                search = search?.takeIf { it.isNotBlank() },
                status = status?.apiValue
            )
        }) { raw ->
            JsonParsers.parseStudentsPage(raw, requestedPage = page, requestedLimit = limit)
        }
    }

    override suspend fun getStudent(studentId: String): ApiResult<Student> {
        requirePermission<Student>(
            allowed = { it.canViewStudents || it.canRecordAttendance || it.canManageBelts },
            deniedMessage = "Access denied. Students and unauthorized roles cannot access other student profiles."
        )?.let { return it }
        return execute(call = { apiService.getStudent(studentId) }) { raw ->
            JsonParsers.parseSingleStudent(raw)
        }
    }

    override suspend fun registerStudent(request: RegisterStudentRequest): ApiResult<Student> {
        requirePermission<Student>(
            allowed = { it.canRegisterStudents },
            deniedMessage = "Access denied. Only Admin or Registration Officer can register students."
        )?.let { return it }
        val body = JsonParsers.buildRegisterStudentJson(request).toRequestBody(jsonMediaType)
        return execute(call = { apiService.registerStudent(body) }) { raw ->
            JsonParsers.parseSingleStudent(raw)
        }
    }

    override suspend fun updateStudent(studentId: String, request: UpdateStudentRequest): ApiResult<Student> {
        requirePermission<Student>(
            allowed = { it.canEditStudents || it.canManageBelts || it.canToggleStudentStatus },
            deniedMessage = "Access denied. Your role cannot modify student records."
        )?.let { return it }
        val body = JsonParsers.buildUpdateStudentJson(request, includeStatus = false).toRequestBody(jsonMediaType)
        return execute(call = { apiService.updateStudent(studentId, body) }) { raw ->
            JsonParsers.parseSingleStudent(raw)
        }
    }

    override suspend fun updateStudentStatus(studentId: String, status: StudentStatus): ApiResult<Student> {
        requirePermission<Student>(
            allowed = { it.canToggleStudentStatus },
            deniedMessage = "Access denied. Only ADMIN accounts can change student membership status."
        )?.let { return it }
        val body = JsonParsers.buildUpdateStudentStatusJson(status).toRequestBody(jsonMediaType)
        return execute(call = { apiService.updateStudent(studentId, body) }) { raw ->
            JsonParsers.parseSingleStudent(raw)
        }
    }

    override suspend fun uploadStudentPhoto(
        studentId: String,
        fileBytes: ByteArray,
        fileName: String,
        mimeType: String
    ): ApiResult<String> {
        requirePermission<String>(
            allowed = { it.canEditStudents },
            deniedMessage = "Access denied. Only ADMIN accounts can set student passport photos."
        )?.let { return it }

        val cleanId = studentId.trim()
        if (cleanId.isBlank()) {
            return ApiResult.Error("Student ID is required.", statusCode = 400)
        }
        if (fileBytes.isEmpty()) {
            return ApiResult.Error("Selected image is empty.", statusCode = 400)
        }
        if (fileBytes.size > 5 * 1024 * 1024) {
            return ApiResult.Error("Passport photo must be 5 MB or smaller.", statusCode = 413)
        }
        val normalizedMime = mimeType.substringBefore(";").trim().lowercase()
        if (normalizedMime !in setOf("image/jpeg", "image/jpg", "image/png", "image/webp")) {
            return ApiResult.Error("Only JPG, PNG, or WEBP passport images are supported.", statusCode = 415)
        }

        val mediaType = normalizedMime.toMediaTypeOrNull() ?: "image/jpeg".toMediaType()
        val filePart = MultipartBody.Part.createFormData(
            name = "file",
            filename = fileName.ifBlank { "passport.jpg" },
            body = fileBytes.toRequestBody(mediaType)
        )

        val primaryMultipart = execute(call = { apiService.uploadStudentPhotoMultipart(cleanId, filePart) }) { raw ->
            JsonParsers.parseStudentPhotoUrl(raw, cleanId)
        }
        if (primaryMultipart is ApiResult.Success) return primaryMultipart

        var lastError = primaryMultipart as ApiResult.Error
        if (lastError.statusCode in listOf(404, 405)) {
            val adminMultipart = execute(call = { apiService.uploadAdminStudentPhotoMultipart(cleanId, filePart) }) { raw ->
                JsonParsers.parseStudentPhotoUrl(raw, cleanId)
            }
            if (adminMultipart is ApiResult.Success) return adminMultipart
            lastError = adminMultipart as ApiResult.Error
        }

        if (lastError.statusCode in listOf(400, 415)) {
            val jsonBody = JsonParsers.buildStudentPhotoJson(fileBytes, fileName.ifBlank { "passport.jpg" }, normalizedMime)
                .toRequestBody(jsonMediaType)
            val primaryJson = execute(call = { apiService.uploadStudentPhotoJson(cleanId, jsonBody) }) { raw ->
                JsonParsers.parseStudentPhotoUrl(raw, cleanId)
            }
            if (primaryJson is ApiResult.Success) return primaryJson
            lastError = primaryJson as ApiResult.Error
            if (lastError.statusCode in listOf(404, 405)) {
                val adminJson = execute(call = { apiService.uploadAdminStudentPhotoJson(cleanId, jsonBody) }) { raw ->
                    JsonParsers.parseStudentPhotoUrl(raw, cleanId)
                }
                if (adminJson is ApiResult.Success) return adminJson
                lastError = adminJson as ApiResult.Error
            }
        }

        return if (lastError.statusCode in listOf(404, 405)) {
            ApiResult.Error(
                message = "Passport photo upload endpoint is not enabled on the academy server yet.",
                statusCode = lastError.statusCode
            )
        } else {
            lastError
        }
    }

    override suspend fun removeStudentPhoto(studentId: String): ApiResult<Unit> {
        requirePermission<Unit>(
            allowed = { it.canEditStudents },
            deniedMessage = "Access denied. Only ADMIN accounts can remove student passport photos."
        )?.let { return it }

        val cleanId = studentId.trim()
        if (cleanId.isBlank()) {
            return ApiResult.Error("Student ID is required.", statusCode = 400)
        }

        val primary = execute(call = { apiService.deleteStudentPhoto(cleanId) }) { Unit }
        if (primary is ApiResult.Success) return primary

        val err = primary as ApiResult.Error
        if (err.statusCode in listOf(404, 405)) {
            val adminRes = execute(call = { apiService.deleteAdminStudentPhoto(cleanId) }) { Unit }
            if (adminRes is ApiResult.Success) return adminRes
            val adminErr = adminRes as ApiResult.Error
            if (adminErr.statusCode in listOf(404, 405)) {
                return ApiResult.Error(
                    message = "Passport photo removal endpoint is not enabled on the academy server yet.",
                    statusCode = adminErr.statusCode
                )
            }
            return adminErr
        }
        return err
    }

    override suspend fun getFeeSettings(): ApiResult<FeeSettings> {
        requirePermission<FeeSettings>(
            allowed = { it.canViewFeeSettings || it.canViewReports },
            deniedMessage = "Access denied. Staff fee permission required."
        )?.let { return it }
        val res = execute(call = { apiService.getFeeSettings() }) { raw ->
            JsonParsers.parseFeeSettings(raw)
        }
        return when (res) {
            is ApiResult.Success -> ApiResult.Success(cacheAndMergeBankSettings(res.data))
            is ApiResult.Error -> res
        }
    }

    override suspend fun getFeeSettingsWithAudit(): ApiResult<Pair<FeeSettings, List<FeeAuditEntry>>> {
        requirePermission<Pair<FeeSettings, List<FeeAuditEntry>>>(
            allowed = { it.canViewFeeSettings || it.canViewReports },
            deniedMessage = "Access denied. Staff fee permission required."
        )?.let { return it }
        val res = execute(call = { apiService.getFeeSettings() }) { raw ->
            JsonParsers.parseFeeSettings(raw) to JsonParsers.parseFeeAuditEntries(raw)
        }
        return when (res) {
            is ApiResult.Success -> {
                val merged = cacheAndMergeBankSettings(res.data.first)
                ApiResult.Success(merged to res.data.second)
            }
            is ApiResult.Error -> res
        }
    }

    override suspend fun scheduleFeeChange(request: ScheduleFeeRequest): ApiResult<FeeSettings> {
        requirePermission<FeeSettings>(
            allowed = { it.canManageFeeSettings },
            deniedMessage = "Access denied. Only Admin or Accountant can manage academy fees."
        )?.let { return it }
        val body = JsonParsers.buildScheduleFeeJson(request).toRequestBody(jsonMediaType)
        return execute(call = { apiService.updateFeeSettings(body) }) { raw ->
            JsonParsers.parseFeeSettings(raw)
        }
    }

    override suspend fun cancelPendingFeeChange(): ApiResult<FeeSettings> {
        requirePermission<FeeSettings>(
            allowed = { it.canManageFeeSettings },
            deniedMessage = "Access denied. Only Admin or Accountant can manage academy fees."
        )?.let { return it }
        val body = JsonParsers.buildCancelPendingFeeJson().toRequestBody(jsonMediaType)
        return execute(call = { apiService.updateFeeSettings(body) }) { raw ->
            JsonParsers.parseFeeSettings(raw)
        }
    }

    override suspend fun getStudentBankSettings(): ApiResult<FeeSettings> {
        requirePermission<FeeSettings>(
            allowed = { it.isStudent || it.canViewFeeSettings },
            deniedMessage = "Access denied. Sign in with an active academy account."
        )?.let { return it }
        val primary = execute(skipAuthExpiry = true, call = { apiService.getStudentBankSettings("true") }) { raw ->
            JsonParsers.parseFeeSettings(raw)
        }
        val primaryHasBank = primary is ApiResult.Success &&
            (primary.data.bankName.isNotBlank() || primary.data.bankAccountNumber.isNotBlank())
        if (primaryHasBank) {
            val data = (primary as ApiResult.Success).data
            sessionManager.saveAcademyBankConfig(data.bankName, data.bankAccountNumber, data.bankAccountHolder)
            return primary
        }

        val shouldFallback = (primary is ApiResult.Error && primary.statusCode in listOf(401, 403, 404, 405, 501)) ||
            (primary is ApiResult.Success && !primaryHasBank)
        if (!shouldFallback) return primary

        val feeFallback = runCatching {
            val response = apiService.getFeeSettings("true")
            if (response.isSuccessful) {
                val raw = response.body()?.string().orEmpty()
                ApiResult.Success(JsonParsers.parseFeeSettings(raw))
            } else null
        }.getOrNull()

        if (feeFallback != null &&
            (feeFallback.data.bankName.isNotBlank() || feeFallback.data.bankAccountNumber.isNotBlank())
        ) {
            sessionManager.saveAcademyBankConfig(
                feeFallback.data.bankName,
                feeFallback.data.bankAccountNumber,
                feeFallback.data.bankAccountHolder
            )
            return feeFallback
        }

        val cached = sessionManager.loadAcademyBankConfig()
        if (cached != null) {
            return ApiResult.Success(
                FeeSettings(
                    currentFee = feeFallback?.data?.currentFee ?: (primary as? ApiResult.Success)?.data?.currentFee ?: 0.0,
                    currency = feeFallback?.data?.currency ?: "ETB",
                    bankName = cached.bankName,
                    bankAccountNumber = cached.bankAccountNumber,
                    bankAccountHolder = cached.bankAccountHolder,
                    activeBankAccounts = listOf(
                        BankAccountItem(
                            id = "cached",
                            bankName = cached.bankName,
                            accountNumber = cached.bankAccountNumber,
                            accountHolder = cached.bankAccountHolder,
                            isActive = true
                        )
                    )
                )
            )
        }
        return primary
    }

    override suspend fun getAdminBankSettings(): ApiResult<FeeSettings> {
        requirePermission<FeeSettings>(
            allowed = { it.canViewFeeSettings || it.canViewReports },
            deniedMessage = "Access denied. Staff fee permission required."
        )?.let { return it }
        val adminRes = execute(call = { apiService.getAdminBankSettings() }) { raw ->
            JsonParsers.parseFeeSettings(raw)
        }
        val resolved = if (adminRes is ApiResult.Error && adminRes.statusCode in listOf(404, 405, 501)) {
            getFeeSettings()
        } else {
            adminRes
        }
        return when (resolved) {
            is ApiResult.Success -> ApiResult.Success(cacheAndMergeBankSettings(resolved.data))
            is ApiResult.Error -> resolved
        }
    }

    override suspend fun updateAcademyBankAccount(request: AcademyBankAccountRequest): ApiResult<FeeSettings> {
        requirePermission<FeeSettings>(
            allowed = { it.canManageFeeSettings },
            deniedMessage = "Access denied. Only Admin or Accountant can manage academy bank accounts."
        )?.let { return it }
        val cleanName = request.bankName.trim()
        val cleanNum = request.bankAccountNumber.trim()
        val cleanHolder = request.bankAccountHolder.trim()
        val body = JsonParsers.buildUpdateBankAccountJson(request).toRequestBody(jsonMediaType)
        val primary = execute(call = { apiService.updateAdminBankSettings(body) }) { raw ->
            JsonParsers.parseFeeSettings(raw)
        }
        if (primary is ApiResult.Success) {
            val savedName = primary.data.bankName.ifBlank { cleanName }
            val savedNum = primary.data.bankAccountNumber.ifBlank { cleanNum }
            val savedHolder = primary.data.bankAccountHolder.ifBlank { cleanHolder }
            sessionManager.saveAcademyBankConfig(savedName, savedNum, savedHolder)
            return ApiResult.Success(
                primary.data.copy(
                    bankName = savedName,
                    bankAccountNumber = savedNum,
                    bankAccountHolder = savedHolder
                )
            )
        }
        if (primary is ApiResult.Error && primary.statusCode !in listOf(404, 405, 501)) {
            return primary
        }

        val fallback = execute(call = { apiService.updateFeeSettings(body) }) { raw ->
            JsonParsers.parseFeeSettings(raw)
        }
        if (fallback is ApiResult.Success) {
            val savedName = fallback.data.bankName.ifBlank { cleanName }
            val savedNum = fallback.data.bankAccountNumber.ifBlank { cleanNum }
            val savedHolder = fallback.data.bankAccountHolder.ifBlank { cleanHolder }
            sessionManager.saveAcademyBankConfig(savedName, savedNum, savedHolder)
            return ApiResult.Success(
                fallback.data.copy(
                    bankName = savedName,
                    bankAccountNumber = savedNum,
                    bankAccountHolder = savedHolder
                )
            )
        }
        if (fallback is ApiResult.Error && fallback.statusCode in listOf(400, 404, 405, 501)) {
            sessionManager.saveAcademyBankConfig(cleanName, cleanNum, cleanHolder)
            return ApiResult.Success(
                FeeSettings(
                    currentFee = 0.0,
                    bankName = cleanName,
                    bankAccountNumber = cleanNum,
                    bankAccountHolder = cleanHolder
                )
            )
        }
        if (fallback is ApiResult.Error && fallback.isUnauthorized) {
            sessionManager.onTokenExpired()
        }
        return fallback
    }

    override suspend fun getAdminPaymentAccounts(): ApiResult<List<BankAccountItem>> {
        requirePermission<List<BankAccountItem>>(
            allowed = { it.canViewFeeSettings || it.canReviewPayments },
            deniedMessage = "Access denied. Staff finance permission required."
        )?.let { return it }
        val primary = execute(call = { apiService.getAdminPaymentAccounts() }) { raw ->
            JsonParsers.parseBankAccountsList(raw)
        }
        if (primary is ApiResult.Success) {
            return primary
        }
        if (primary is ApiResult.Error && primary.statusCode !in listOf(404, 405, 501)) {
            return primary
        }
        return when (val legacy = getAdminBankSettings()) {
            is ApiResult.Success -> {
                val items = legacy.data.activeBankAccounts.ifEmpty {
                    if (legacy.data.bankName.isNotBlank() || legacy.data.bankAccountNumber.isNotBlank()) {
                        listOf(
                            BankAccountItem(
                                id = "default",
                                bankName = legacy.data.bankName,
                                accountNumber = legacy.data.bankAccountNumber,
                                accountHolder = legacy.data.bankAccountHolder,
                                isActive = true,
                                updatedAt = legacy.data.updatedAt,
                                updatedBy = legacy.data.updatedBy
                            )
                        )
                    } else emptyList()
                }
                ApiResult.Success(items)
            }
            is ApiResult.Error -> legacy
        }
    }

    override suspend fun createAdminPaymentAccount(request: BankAccountRequest): ApiResult<BankAccountItem> {
        requirePermission<BankAccountItem>(
            allowed = { it.canManageFeeSettings },
            deniedMessage = "Access denied. Only Admin or Accountant can manage payment bank accounts."
        )?.let { return it }
        val cleanName = request.bankName.trim()
        val cleanNum = request.accountNumber.trim()
        val cleanHolder = request.accountHolder.trim()
        val body = JsonParsers.buildBankAccountJson(request).toRequestBody(jsonMediaType)
        val primary = execute(call = { apiService.createAdminPaymentAccount(body) }) { raw ->
            JsonParsers.parseSingleBankAccount(raw) ?: BankAccountItem(
                id = "",
                bankName = cleanName,
                accountNumber = cleanNum,
                accountHolder = cleanHolder,
                isActive = request.isActive
            )
        }
        if (primary is ApiResult.Success) {
            if (primary.data.isActive) {
                sessionManager.saveAcademyBankConfig(
                    primary.data.bankName.ifBlank { cleanName },
                    primary.data.accountNumber.ifBlank { cleanNum },
                    primary.data.accountHolder.ifBlank { cleanHolder }
                )
            }
            return primary
        }
        if (primary is ApiResult.Error && primary.statusCode !in listOf(404, 405, 501)) {
            return primary
        }
        return when (
            val legacy = updateAcademyBankAccount(
                AcademyBankAccountRequest(
                    bankName = cleanName,
                    bankAccountNumber = cleanNum,
                    bankAccountHolder = cleanHolder
                )
            )
        ) {
            is ApiResult.Success -> ApiResult.Success(
                BankAccountItem(
                    id = "default",
                    bankName = legacy.data.bankName.ifBlank { cleanName },
                    accountNumber = legacy.data.bankAccountNumber.ifBlank { cleanNum },
                    accountHolder = legacy.data.bankAccountHolder.ifBlank { cleanHolder },
                    isActive = request.isActive
                )
            )
            is ApiResult.Error -> legacy
        }
    }

    override suspend fun updateAdminPaymentAccount(
        accountId: String,
        request: BankAccountRequest
    ): ApiResult<BankAccountItem> {
        requirePermission<BankAccountItem>(
            allowed = { it.canManageFeeSettings },
            deniedMessage = "Access denied. Only Admin or Accountant can manage payment bank accounts."
        )?.let { return it }
        val cleanName = request.bankName.trim()
        val cleanNum = request.accountNumber.trim()
        val cleanHolder = request.accountHolder.trim()
        val body = JsonParsers.buildBankAccountJson(request).toRequestBody(jsonMediaType)
        val primary = execute(call = { apiService.updateAdminPaymentAccount(accountId, body) }) { raw ->
            JsonParsers.parseSingleBankAccount(raw)?.let { item ->
                if (item.id.isBlank()) item.copy(id = accountId) else item
            } ?: BankAccountItem(
                id = accountId,
                bankName = cleanName,
                accountNumber = cleanNum,
                accountHolder = cleanHolder,
                isActive = request.isActive
            )
        }
        if (primary is ApiResult.Success) {
            if (primary.data.isActive) {
                sessionManager.saveAcademyBankConfig(
                    primary.data.bankName.ifBlank { cleanName },
                    primary.data.accountNumber.ifBlank { cleanNum },
                    primary.data.accountHolder.ifBlank { cleanHolder }
                )
            }
            return primary
        }
        if (primary is ApiResult.Error && primary.statusCode !in listOf(404, 405, 501)) {
            return primary
        }
        return when (
            val legacy = updateAcademyBankAccount(
                AcademyBankAccountRequest(
                    bankName = cleanName,
                    bankAccountNumber = cleanNum,
                    bankAccountHolder = cleanHolder
                )
            )
        ) {
            is ApiResult.Success -> ApiResult.Success(
                BankAccountItem(
                    id = accountId.ifBlank { "default" },
                    bankName = legacy.data.bankName.ifBlank { cleanName },
                    accountNumber = legacy.data.bankAccountNumber.ifBlank { cleanNum },
                    accountHolder = legacy.data.bankAccountHolder.ifBlank { cleanHolder },
                    isActive = request.isActive
                )
            )
            is ApiResult.Error -> legacy
        }
    }

    private suspend fun cacheAndMergeBankSettings(settings: FeeSettings): FeeSettings {
        val hasServerBank = settings.bankName.isNotBlank() || settings.bankAccountNumber.isNotBlank()
        if (hasServerBank) {
            sessionManager.saveAcademyBankConfig(
                settings.bankName,
                settings.bankAccountNumber,
                settings.bankAccountHolder
            )
            return settings
        }
        val cached = sessionManager.loadAcademyBankConfig() ?: return settings
        return settings.copy(
            bankName = cached.bankName,
            bankAccountNumber = cached.bankAccountNumber,
            bankAccountHolder = cached.bankAccountHolder
        )
    }

    override suspend fun generateTelegramPairCode(): ApiResult<TelegramPairCode> {
        requirePermission<TelegramPairCode>(
            allowed = { it.canPairAdminTelegram },
            deniedMessage = "Access denied. Only Admin accounts can generate Telegram pairing codes."
        )?.let { return it }
        val body = "{}".toRequestBody(jsonMediaType)
        return execute(call = { apiService.generateTelegramPairCode(body) }) { raw ->
            JsonParsers.parseTelegramPairCode(raw)
                ?: throw IllegalStateException("Pairing code response did not contain a valid code.")
        }
    }

    override suspend fun getStudentApplications(): ApiResult<List<StudentApplication>> {
        requirePermission<List<StudentApplication>>(
            allowed = { it.canReviewApplications },
            deniedMessage = "Access denied. Only Admin accounts can review student applications."
        )?.let { return it }
        return execute(call = { apiService.getStudentApplications() }) { raw ->
            PortalJsonParsers.parseStudentApplicationsList(raw)
        }
    }

    override suspend fun approveStudentApplication(applicationId: String): ApiResult<StudentApplication> {
        requirePermission<StudentApplication>(
            allowed = { it.canReviewApplications },
            deniedMessage = "Access denied. Only Admin accounts can approve student applications."
        )?.let { return it }
        val body = PortalJsonParsers.buildApplicationDecisionJson(approved = true).toRequestBody(jsonMediaType)
        return execute(call = { apiService.approveStudentApplication(applicationId, body) }) { raw ->
            PortalJsonParsers.parseSingleApplication(raw)
        }
    }

    override suspend fun rejectStudentApplication(
        applicationId: String,
        reason: String
    ): ApiResult<StudentApplication> {
        requirePermission<StudentApplication>(
            allowed = { it.canReviewApplications },
            deniedMessage = "Access denied. Only Admin accounts can reject student applications."
        )?.let { return it }
        val body = PortalJsonParsers.buildApplicationDecisionJson(
            reason = reason,
            approved = false
        ).toRequestBody(jsonMediaType)
        val firstResult = execute(call = { apiService.rejectStudentApplication(applicationId, body) }) { raw ->
            PortalJsonParsers.parseSingleApplication(raw)
        }
        if (firstResult is ApiResult.Error && reason.isBlank() &&
            (firstResult.statusCode == 400 || firstResult.statusCode == 500 ||
                firstResult.message.contains("reason", ignoreCase = true) ||
                firstResult.message.contains("reject", ignoreCase = true))
        ) {
            val fallbackBody = PortalJsonParsers.buildApplicationDecisionJson(
                reason = "Rejected by administrator",
                approved = false
            ).toRequestBody(jsonMediaType)
            return execute(call = { apiService.rejectStudentApplication(applicationId, fallbackBody) }) { raw ->
                PortalJsonParsers.parseSingleApplication(raw)
            }
        }
        return firstResult
    }

    override suspend fun getPaymentSubmissions(): ApiResult<List<PaymentSubmission>> {
        requirePermission<List<PaymentSubmission>>(
            allowed = { it.canReviewPayments },
            deniedMessage = "Access denied. Only Admin or Accountant can review payment submissions."
        )?.let { return it }
        return execute(call = { apiService.getPaymentSubmissions() }) { raw ->
            PortalJsonParsers.parsePaymentSubmissionsList(raw)
        }
    }

    override suspend fun getPaymentSubmissionEvidence(submissionId: String): ApiResult<EvidenceContent> {
        requirePermission<EvidenceContent>(
            allowed = { it.canReviewPayments },
            deniedMessage = "Access denied. Only Admin or Accountant can view payment receipt evidence."
        )?.let { return it }
        return try {
            val response = apiService.getPaymentSubmissionEvidence(submissionId)
            if (response.isSuccessful) {
                val body = response.body()
                val contentType = body?.contentType()?.toString()
                    ?: response.headers()["Content-Type"]
                    ?: "application/octet-stream"
                val bytes = body?.bytes() ?: ByteArray(0)
                val evidence = if (contentType.contains("json", ignoreCase = true) ||
                    (bytes.isNotEmpty() && bytes.first().toInt().toChar() == '{')
                ) {
                    PortalJsonParsers.parseEvidenceFromJson(submissionId, bytes.decodeToString())
                } else {
                    EvidenceContent(
                        submissionId = submissionId,
                        rawBytes = bytes,
                        mimeType = contentType.substringBefore(';').trim(),
                        fileName = "receipt_$submissionId"
                    )
                }
                ApiResult.Success(evidence)
            } else {
                val errorRaw = response.errorBody()?.string()
                val isUnauthorized = response.code() == 401
                if (isUnauthorized) {
                    sessionManager.onTokenExpired()
                }
                ApiResult.Error(
                    message = JsonParsers.extractErrorMessage(errorRaw, response.code()),
                    statusCode = response.code(),
                    isUnauthorized = isUnauthorized
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: SocketTimeoutException) {
            ApiResult.Error("Request timed out while loading receipt evidence.")
        } catch (e: IOException) {
            ApiResult.Error("Unable to load receipt evidence. Check your internet connection.")
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Unexpected error loading receipt evidence.")
        }
    }

    override suspend fun decidePaymentSubmission(
        submissionId: String,
        approved: Boolean,
        reason: String
    ): ApiResult<PaymentSubmission> {
        requirePermission<PaymentSubmission>(
            allowed = { it.canReviewPayments },
            deniedMessage = "Access denied. Only Admin or Accountant can decide payment submissions."
        )?.let { return it }
        val body = PortalJsonParsers.buildPaymentDecisionJson(approved, reason).toRequestBody(jsonMediaType)
        return execute(call = { apiService.decidePaymentSubmission(submissionId, body) }) { raw ->
            PortalJsonParsers.parseSinglePaymentSubmission(raw)
        }
    }

    override suspend fun getEthiopianCalendar(): ApiResult<EthiopianCalendarInfo> {
        return execute(skipAuthExpiry = true, call = { apiService.getEthiopianCalendar() }) { raw ->
            JsonParsers.parseEthiopianCalendar(raw)
        }
    }

    override suspend fun getHealth(): ApiResult<HealthStatus> {
        return try {
            val response = apiService.getHealth()
            val raw = response.body()?.string() ?: response.errorBody()?.string().orEmpty()
            if (response.isSuccessful) {
                ApiResult.Success(JsonParsers.parseHealthStatus(raw, response.code()))
            } else {
                ApiResult.Error(
                    message = JsonParsers.extractErrorMessage(raw, response.code()),
                    statusCode = response.code()
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: SocketTimeoutException) {
            ApiResult.Error("Connection timed out while checking server health.")
        } catch (e: IOException) {
            ApiResult.Error("Network unavailable. Check your internet connection.")
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Unexpected health check error.")
        }
    }

    override suspend fun lookupBeneficiaryStudent(
        studentId: String,
        ethiopianMonth: Int?,
        ethiopianYear: Int?
    ): ApiResult<BeneficiaryLookupResult> {
        requirePermission<BeneficiaryLookupResult>(
            allowed = { it.canSubmitPaymentEvidence || it.canReviewPayments || it.canViewStudents },
            deniedMessage = "Access denied. Sign in with an active academy account to verify a recipient."
        )?.let { return it }
        val cleanId = studentId.trim()
        if (cleanId.isBlank()) {
            return ApiResult.Error("Enter a Student ID to verify.", statusCode = 400)
        }
        if (!Regex("^[A-Za-z0-9_-]{3,24}$").matches(cleanId)) {
            return ApiResult.Error(
                "Invalid Student ID format. Use 3–24 letters, numbers, '-' or '_'.",
                statusCode = 400
            )
        }

        suspend fun probeDedicatedRoute(
            call: suspend () -> Response<ResponseBody>
        ): Pair<Boolean, ApiResult<BeneficiaryLookupResult>> {
            val res = execute(skipAuthExpiry = true, call = call) { raw ->
                EnterpriseJsonParsers.parseBeneficiaryLookup(raw)
            }
            if (res is ApiResult.Success) {
                val r = res.data
                if (r.studentId.isBlank()) {
                    return true to ApiResult.Error("No student found with ID $cleanId.", statusCode = 404)
                }
                if (!r.isActive || r.status == StudentStatus.INACTIVE) {
                    val label = r.fullName.takeIf { it.isNotBlank() && it != "Verified Student" } ?: cleanId
                    return false to ApiResult.Error(
                        r.lockReason.ifBlank { "Student $label ($cleanId) is inactive and cannot receive fee payments." },
                        statusCode = 422
                    )
                }
                return false to res
            }
            val err = res as ApiResult.Error
            if (err.statusCode == null) {
                return false to err // Network or timeout failure
            }
            if (err.statusCode == 401 || err.isUnauthorized) {
                return false to ApiResult.Error(
                    "Authentication required. Please sign in again.",
                    statusCode = 401,
                    isUnauthorized = true
                )
            }
            if (err.statusCode == 422) {
                return false to err
            }
            val isExplicitStudentNotFound = err.statusCode == 404 &&
                (err.message.contains("student", ignoreCase = true) ||
                    err.message.contains("recipient", ignoreCase = true) ||
                    err.message.contains("beneficiary", ignoreCase = true)) &&
                !err.message.contains("endpoint", ignoreCase = true)
            if (isExplicitStudentNotFound) {
                return false to ApiResult.Error("No student found with ID $cleanId.", statusCode = 404)
            }
            val isRouteMissing = err.statusCode in listOf(404, 405, 501) ||
                err.message.contains("endpoint not found", ignoreCase = true)
            return isRouteMissing to err
        }

        // Primary 1: Dedicated masked endpoint GET /student/payment-recipient
        val (tryLegacyLookup, recipientRes) = probeDedicatedRoute {
            apiService.lookupPaymentRecipient(cleanId, ethiopianMonth, ethiopianYear, skipAuthExpiry = "true")
        }
        if (!tryLegacyLookup) return recipientRes

        // Primary 2: Legacy alias GET /student/beneficiary-lookup
        val (tryDirectoryFallback, legacyRes) = probeDedicatedRoute {
            apiService.lookupBeneficiaryStudent(cleanId, ethiopianMonth, ethiopianYear, skipAuthExpiry = "true")
        }
        if (!tryDirectoryFallback) return legacyRes

        val periodLabel = if (ethiopianMonth != null && ethiopianYear != null) {
            "${PortalJsonParsers.ethiopianMonthName(ethiopianMonth)} $ethiopianYear E.C."
        } else ""

        // Fallback 1: GET /students/{studentId}
        val singleStudentRes = execute(skipAuthExpiry = true, call = {
            apiService.getStudent(cleanId, skipAuthExpiry = "true")
        }) { raw ->
            JsonParsers.parseSingleStudent(raw)
        }
        when (singleStudentRes) {
            is ApiResult.Success -> {
                val s = singleStudentRes.data
                if (s.fullName.isNotBlank() && s.fullName != "Unnamed Student") {
                    if (s.status != StudentStatus.ACTIVE) {
                        return ApiResult.Error(
                            "Student ${s.fullName} (${s.studentId.ifBlank { cleanId }}) is ${s.status.label.lowercase()} and cannot receive fee payments.",
                            statusCode = 422
                        )
                    }
                    return ApiResult.Success(
                        BeneficiaryLookupResult(
                            studentId = s.studentId.ifBlank { cleanId },
                            fullName = s.fullName,
                            belt = s.belt.ifBlank { "White Belt" },
                            status = StudentStatus.ACTIVE,
                            isActive = true,
                            currentBillingPeriod = periodLabel,
                            ethiopianMonth = ethiopianMonth,
                            ethiopianYear = ethiopianYear,
                            billingStatus = BillingCycleStatus.UNPAID,
                            eligibleForPayment = true
                        )
                    )
                }
            }
            is ApiResult.Error -> {
                if (singleStudentRes.statusCode == null) {
                    return singleStudentRes
                }
            }
        }

        // Fallback 2: GET /students?search={studentId}
        val searchRes = execute(skipAuthExpiry = true, call = {
            apiService.getStudents(page = 1, limit = 10, search = cleanId, skipAuthExpiry = "true")
        }) { raw ->
            JsonParsers.parseStudentsPage(raw, requestedPage = 1, requestedLimit = 10)
        }
        when (searchRes) {
            is ApiResult.Success -> {
                val matched = searchRes.data.students.firstOrNull {
                    it.studentId.equals(cleanId, ignoreCase = true)
                }
                if (matched != null) {
                    if (matched.status != StudentStatus.ACTIVE) {
                        return ApiResult.Error(
                            "Student ${matched.fullName} (${matched.studentId.ifBlank { cleanId }}) is ${matched.status.label.lowercase()} and cannot receive fee payments.",
                            statusCode = 422
                        )
                    }
                    return ApiResult.Success(
                        BeneficiaryLookupResult(
                            studentId = matched.studentId.ifBlank { cleanId },
                            fullName = matched.fullName,
                            belt = matched.belt.ifBlank { "White Belt" },
                            status = StudentStatus.ACTIVE,
                            isActive = true,
                            currentBillingPeriod = periodLabel,
                            ethiopianMonth = ethiopianMonth,
                            ethiopianYear = ethiopianYear,
                            billingStatus = BillingCycleStatus.UNPAID,
                            eligibleForPayment = true
                        )
                    )
                }
                return ApiResult.Error("No student found with ID $cleanId.", statusCode = 404)
            }
            is ApiResult.Error -> {
                if (searchRes.statusCode == null) {
                    return searchRes
                }
                val adminDirectoryRestricted = searchRes.statusCode in listOf(401, 403) ||
                    (singleStudentRes is ApiResult.Error && singleStudentRes.statusCode in listOf(401, 403))
                if (adminDirectoryRestricted) {
                    return ApiResult.Error(
                        message = "Peer ID verification is not available on the server yet. Ask admin to deploy the updated payment lookup endpoint.",
                        statusCode = 501,
                        isUnauthorized = false
                    )
                }
                return ApiResult.Error(
                    message = searchRes.message.ifBlank { "Unable to verify Student ID $cleanId." },
                    statusCode = searchRes.statusCode
                )
            }
        }
    }

    override suspend fun getDuplicatePaymentAuditLogs(): ApiResult<List<DuplicatePaymentAuditEntry>> {
        requirePermission<List<DuplicatePaymentAuditEntry>>(
            allowed = { it.canReviewPayments },
            deniedMessage = "Access denied. Only Admin or Accountant can view duplicate payment audit logs."
        )?.let { return it }
        return execute(call = { apiService.getDuplicatePaymentAuditLogs() }) { raw ->
            EnterpriseJsonParsers.parseDuplicateAuditLogs(raw)
        }
    }

    override suspend fun getStudentExams(): ApiResult<List<OnlineExam>> {
        requirePermission<List<OnlineExam>>(
            allowed = { it.isStudent },
            deniedMessage = "Access denied. Student account required for online student exams."
        )?.let { return it }
        return execute(call = { apiService.getStudentExams() }) { raw ->
            EnterpriseJsonParsers.parseOnlineExamsList(raw)
        }
    }

    override suspend fun startStudentExam(examId: String): ApiResult<ExamAttemptSession> {
        requirePermission<ExamAttemptSession>(
            allowed = { it.isStudent },
            deniedMessage = "Access denied. Student account required to start an exam."
        )?.let { return it }
        return execute(call = { apiService.startStudentExam(examId) }) { raw ->
            EnterpriseJsonParsers.parseExamAttemptSession(raw)
        }
    }

    override suspend fun saveExamAnswers(
        examId: String,
        attemptId: String,
        answers: Map<String, String>
    ): ApiResult<Unit> {
        requirePermission<Unit>(
            allowed = { it.isStudent },
            deniedMessage = "Access denied. Student account required to save exam answers."
        )?.let { return it }
        val body = EnterpriseJsonParsers.buildExamAnswersJson(answers).toRequestBody(jsonMediaType)
        return execute(call = { apiService.saveExamAnswers(examId, attemptId, body) }) { Unit }
    }

    override suspend fun submitStudentExam(
        examId: String,
        attemptId: String,
        answers: Map<String, String>
    ): ApiResult<ExamSubmissionReceipt> {
        requirePermission<ExamSubmissionReceipt>(
            allowed = { it.isStudent },
            deniedMessage = "Access denied. Student account required to submit an exam."
        )?.let { return it }
        val body = EnterpriseJsonParsers.buildExamAnswersJson(answers).toRequestBody(jsonMediaType)
        return execute(call = { apiService.submitStudentExam(examId, attemptId, body) }) { raw ->
            EnterpriseJsonParsers.parseExamSubmissionReceipt(raw, examId, attemptId)
        }
    }

    override suspend fun getStudentExamResults(): ApiResult<List<StudentExamResult>> {
        requirePermission<List<StudentExamResult>>(
            allowed = { it.isStudent },
            deniedMessage = "Access denied. Student account required for student exam results."
        )?.let { return it }
        return execute(call = { apiService.getStudentExamResults() }) { raw ->
            EnterpriseJsonParsers.parseDetailedExamResultsList(raw)
        }
    }

    override suspend fun getStudentNotifications(): ApiResult<List<AcademyNotification>> {
        requirePermission<List<AcademyNotification>>(
            allowed = { it.isStudent },
            deniedMessage = "Access denied. Student account required for student notifications."
        )?.let { return it }
        return execute(call = { apiService.getStudentNotifications() }) { raw ->
            EnterpriseJsonParsers.parseNotificationsResponse(raw)
        }
    }

    override suspend fun markNotificationRead(notificationId: String): ApiResult<Unit> {
        requirePermission<Unit>(
            allowed = { it.isStudent },
            deniedMessage = "Access denied. Student account required."
        )?.let { return it }
        return execute(call = { apiService.markNotificationRead(notificationId) }) { Unit }
    }

    override suspend fun markAllNotificationsRead(): ApiResult<Unit> {
        requirePermission<Unit>(
            allowed = { it.isStudent },
            deniedMessage = "Access denied. Student account required."
        )?.let { return it }
        return execute(call = { apiService.markAllNotificationsRead() }) { Unit }
    }

    override suspend fun getAdminExams(): ApiResult<List<OnlineExam>> {
        requirePermission<List<OnlineExam>>(
            allowed = { it.canManageExams },
            deniedMessage = "Access denied. Only Admin or Master accounts can manage exams."
        )?.let { return it }
        return execute(call = { apiService.getAdminExams() }) { raw ->
            EnterpriseJsonParsers.parseOnlineExamsList(raw)
        }
    }

    override suspend fun createAdminExam(draft: AdminExamDraft): ApiResult<OnlineExam> {
        requirePermission<OnlineExam>(
            allowed = { it.canManageExams },
            deniedMessage = "Access denied. Only Admin or Master accounts can create exams."
        )?.let { return it }
        val body = EnterpriseJsonParsers.buildAdminExamDraftJson(draft).toRequestBody(jsonMediaType)
        return execute(call = { apiService.createAdminExam(body) }) { raw ->
            val root = org.json.JSONObject(raw)
            val obj = root.optJSONObject("exam") ?: root.optJSONObject("data") ?: root
            val parsed = EnterpriseJsonParsers.parseOnlineExamObject(obj)
            val fallbackId = parsed.id.ifBlank { root.optString("id", "").ifBlank { root.optString("examId", "") } }
            parsed.copy(
                id = fallbackId,
                title = parsed.title.ifBlank { draft.title.trim() },
                category = parsed.category.ifBlank { draft.category.trim() },
                targetBelt = parsed.targetBelt.ifBlank { draft.targetBelt.trim() },
                instructions = parsed.instructions.ifBlank { draft.instructions.trim() },
                startAt = parsed.startAt.ifBlank { draft.startAt.trim() },
                closeAt = parsed.closeAt.ifBlank { draft.closeAt.trim() },
                eligibleGroups = parsed.eligibleGroups.ifBlank { draft.eligibleGroups.trim() },
                eligibleStudentIds = parsed.eligibleStudentIds.ifBlank { draft.eligibleStudentIds.trim() }
            )
        }
    }

    override suspend fun updateAdminExam(examId: String, draft: AdminExamDraft): ApiResult<OnlineExam> {
        requirePermission<OnlineExam>(
            allowed = { it.canManageExams },
            deniedMessage = "Access denied. Only Admin or Master accounts can edit exams."
        )?.let { return it }
        val body = EnterpriseJsonParsers.buildAdminExamDraftJson(draft).toRequestBody(jsonMediaType)
        return execute(call = { apiService.updateAdminExam(examId, body) }) { raw ->
            val root = org.json.JSONObject(raw)
            val obj = root.optJSONObject("exam") ?: root.optJSONObject("data") ?: root
            val parsed = EnterpriseJsonParsers.parseOnlineExamObject(obj)
            if (parsed.id.isBlank()) parsed.copy(id = examId) else parsed
        }
    }

    override suspend fun deleteAdminExam(examId: String): ApiResult<Unit> {
        requirePermission<Unit>(
            allowed = { it.canManageExams },
            deniedMessage = "Access denied. Only Admin or Master accounts can delete exams."
        )?.let { return it }
        return execute(call = { apiService.deleteAdminExam(examId) }) { Unit }
    }

    override suspend fun archiveAdminExam(examId: String): ApiResult<Unit> {
        requirePermission<Unit>(
            allowed = { it.canManageExams },
            deniedMessage = "Access denied. Only Admin or Master accounts can archive exams."
        )?.let { return it }
        return execute(call = { apiService.archiveAdminExam(examId) }) { Unit }
    }

    override suspend fun setAdminExamClosed(examId: String, closed: Boolean): ApiResult<OnlineExam> {
        requirePermission<OnlineExam>(
            allowed = { it.canManageExams },
            deniedMessage = "Access denied. Only Admin or Master accounts can open/close exams."
        )?.let { return it }
        return execute(call = {
            if (closed) apiService.closeAdminExam(examId) else apiService.openAdminExam(examId)
        }) { raw ->
            val trimmed = raw.trim()
            if (trimmed.isBlank()) {
                OnlineExam(id = examId, title = "Examination", isClosed = closed)
            } else {
                val root = org.json.JSONObject(trimmed)
                val obj = root.optJSONObject("exam") ?: root.optJSONObject("data") ?: root
                val parsed = EnterpriseJsonParsers.parseOnlineExamObject(obj)
                parsed.copy(
                    id = parsed.id.ifBlank { examId },
                    isClosed = closed
                )
            }
        }
    }

    override suspend fun getAdminExamQuestions(examId: String): ApiResult<List<ExamQuestion>> {
        requirePermission<List<ExamQuestion>>(
            allowed = { it.canManageExams },
            deniedMessage = "Access denied. Only Admin or Master accounts can view exam questions."
        )?.let { return it }
        return execute(call = { apiService.getAdminExamQuestions(examId) }) { raw ->
            EnterpriseJsonParsers.parseAdminExamQuestions(raw)
        }
    }

    override suspend fun addAdminExamQuestion(examId: String, question: AdminQuestionDraft): ApiResult<Unit> {
        requirePermission<Unit>(
            allowed = { it.canManageExams },
            deniedMessage = "Access denied. Only Admin or Master accounts can add exam questions."
        )?.let { return it }
        val body = EnterpriseJsonParsers.buildAdminQuestionDraftJson(question).toRequestBody(jsonMediaType)
        return execute(call = { apiService.addAdminExamQuestion(examId, body) }) { Unit }
    }

    override suspend fun updateAdminExamQuestion(
        examId: String,
        questionId: String,
        question: AdminQuestionDraft
    ): ApiResult<ExamQuestion> {
        requirePermission<ExamQuestion>(
            allowed = { it.canManageExams },
            deniedMessage = "Access denied. Only Admin or Master accounts can update exam questions."
        )?.let { return it }
        val body = EnterpriseJsonParsers.buildAdminQuestionDraftJson(question).toRequestBody(jsonMediaType)
        return execute(call = { apiService.updateAdminExamQuestion(examId, questionId, body) }) { raw ->
            val trimmed = raw.trim()
            val parsed = if (trimmed.isNotBlank()) {
                val root = org.json.JSONObject(trimmed)
                val qObj = root.optJSONObject("question") ?: root.optJSONObject("data") ?: root
                EnterpriseJsonParsers.parseAdminExamQuestions(
                    org.json.JSONObject().put("questions", org.json.JSONArray().put(qObj)).toString()
                ).firstOrNull()
            } else null
            parsed ?: ExamQuestion(
                id = questionId,
                orderIndex = question.orderIndex,
                questionText = question.questionText.trim(),
                type = question.type,
                options = question.options,
                marks = question.marks,
                selectedAnswer = question.correctAnswer.trim()
            )
        }
    }

    override suspend fun deleteAdminExamQuestion(examId: String, questionId: String): ApiResult<Unit> {
        requirePermission<Unit>(
            allowed = { it.canManageExams },
            deniedMessage = "Access denied. Only Admin or Master accounts can delete exam questions."
        )?.let { return it }
        return execute(call = { apiService.deleteAdminExamQuestion(examId, questionId) }) { Unit }
    }

    override suspend fun publishAdminExam(examId: String, published: Boolean): ApiResult<Unit> {
        requirePermission<Unit>(
            allowed = { it.canManageExams },
            deniedMessage = "Access denied. Only Admin or Master accounts can publish exams."
        )?.let { return it }
        val body = """{"published":$published}""".toRequestBody(jsonMediaType)
        return execute(call = { apiService.publishAdminExam(examId, body) }) { Unit }
    }

    override suspend fun getAdminExamAttempts(examId: String): ApiResult<List<AdminExamAttemptSummary>> {
        requirePermission<List<AdminExamAttemptSummary>>(
            allowed = { it.canManageExams },
            deniedMessage = "Access denied. Only Admin or Master accounts can monitor exam attempts."
        )?.let { return it }
        return execute(call = { apiService.getAdminExamAttempts(examId) }) { raw ->
            EnterpriseJsonParsers.parseAdminExamAttempts(raw, examId)
        }
    }

    override suspend fun getAdminExamMonitoring(examId: String): ApiResult<Pair<List<AdminExamAttemptSummary>, AdminExamMonitoringReport>> {
        requirePermission<Pair<List<AdminExamAttemptSummary>, AdminExamMonitoringReport>>(
            allowed = { it.canManageExams },
            deniedMessage = "Access denied. Only Admin or Master accounts can monitor exams."
        )?.let { return it }
        return execute(call = { apiService.getAdminExamAttempts(examId) }) { raw ->
            val attempts = EnterpriseJsonParsers.parseAdminExamAttempts(raw, examId)
            val monitoring = EnterpriseJsonParsers.parseAdminExamMonitoring(raw, examId, attempts)
            attempts to monitoring
        }
    }

    override suspend fun publishAllExamResults(examId: String): ApiResult<Int> {
        requirePermission<Int>(
            allowed = { it.canManageExams },
            deniedMessage = "Access denied. Only Admin or Master accounts can publish exam results."
        )?.let { return it }
        return execute(call = { apiService.publishAllExamResults(examId) }) { raw ->
            if (raw.isBlank()) 0 else {
                val root = org.json.JSONObject(raw)
                root.optInt("publishedCount", root.optInt("count", 0))
            }
        }
    }

    override suspend fun gradeAndPublishExamAttempt(
        attemptId: String,
        scoreObtained: Double?,
        examinerComments: String,
        publish: Boolean
    ): ApiResult<Unit> {
        requirePermission<Unit>(
            allowed = { it.canManageExams },
            deniedMessage = "Access denied. Only Admin or Master accounts can grade exam attempts."
        )?.let { return it }
        val body = EnterpriseJsonParsers.buildGradePublishJson(scoreObtained, examinerComments, publish)
            .toRequestBody(jsonMediaType)
        return execute(call = { apiService.gradeAndPublishExamAttempt(attemptId, body) }) { Unit }
    }

    override suspend fun createAdminNotification(request: AdminCreateNotificationRequest): ApiResult<Unit> {
        requirePermission<Unit>(
            allowed = { it.canManageExams || it.canPublishAnnouncements },
            deniedMessage = "Access denied. Staff announcement permission required."
        )?.let { return it }
        val body = EnterpriseJsonParsers.buildAdminNotificationJson(request).toRequestBody(jsonMediaType)
        return execute(call = { apiService.createAdminNotification(body) }) { Unit }
    }

    override suspend fun submitStudentApplication(request: StudentSelfRegistrationRequest): ApiResult<StudentApplication> {
        val body = AcademyOpsJsonParsers.buildStudentSelfRegistrationJson(request).toRequestBody(jsonMediaType)
        return execute(skipAuthExpiry = true, call = { apiService.submitStudentApplication(body) }) { raw ->
            PortalJsonParsers.parseSingleApplication(raw)
        }
    }

    override suspend fun requestPasswordRecovery(request: PasswordRecoveryRequest): ApiResult<PasswordRecoveryResult> {
        val body = AcademyOpsJsonParsers.buildPasswordRecoveryJson(request).toRequestBody(jsonMediaType)
        return execute(skipAuthExpiry = true, call = { apiService.requestPasswordRecovery(body) }) { raw ->
            AcademyOpsJsonParsers.parsePasswordRecoveryResult(raw)
        }
    }

    override suspend fun getAdminAttendance(date: String?): ApiResult<List<AdminAttendanceEntry>> {
        requirePermission<List<AdminAttendanceEntry>>(
            allowed = { it.canRecordAttendance },
            deniedMessage = "Access denied. Only Admin, Master, or Coach accounts can view attendance."
        )?.let { return it }
        return execute(call = { apiService.getAdminAttendance(date) }) { raw ->
            AcademyOpsJsonParsers.parseAdminAttendanceList(raw)
        }
    }

    override suspend fun recordAdminAttendance(request: RecordAttendanceRequest): ApiResult<Unit> {
        requirePermission<Unit>(
            allowed = { it.canRecordAttendance },
            deniedMessage = "Access denied. Only Admin, Master, or Coach accounts can record attendance."
        )?.let { return it }
        val body = AcademyOpsJsonParsers.buildRecordAttendanceJson(request).toRequestBody(jsonMediaType)
        return execute(call = { apiService.recordAdminAttendance(body) }) { Unit }
    }

    override suspend fun getStaffMembers(): ApiResult<List<StaffMemberRecord>> {
        requirePermission<List<StaffMemberRecord>>(
            allowed = { it.canManageStaff },
            deniedMessage = "Access denied. Only Admin accounts can view staff management."
        )?.let { return it }
        return execute(call = { apiService.getStaffMembers() }) { raw ->
            AcademyOpsJsonParsers.parseStaffList(raw)
        }
    }

    override suspend fun createStaffMember(request: StaffMemberRequest): ApiResult<StaffMemberRecord> {
        requirePermission<StaffMemberRecord>(
            allowed = { it.canManageStaff },
            deniedMessage = "Access denied. Only Admin accounts can create staff accounts."
        )?.let { return it }
        val body = AcademyOpsJsonParsers.buildStaffMemberJson(request).toRequestBody(jsonMediaType)
        return execute(call = { apiService.createStaffMember(body) }) { raw ->
            AcademyOpsJsonParsers.parseSingleStaff(raw)
        }
    }

    override suspend fun updateStaffMember(
        staffId: String,
        request: StaffMemberRequest
    ): ApiResult<StaffMemberRecord> {
        requirePermission<StaffMemberRecord>(
            allowed = { it.canManageStaff },
            deniedMessage = "Access denied. Only Admin accounts can update staff accounts."
        )?.let { return it }
        val body = AcademyOpsJsonParsers.buildStaffMemberJson(request).toRequestBody(jsonMediaType)
        return execute(call = { apiService.updateStaffMember(staffId, body) }) { raw ->
            AcademyOpsJsonParsers.parseSingleStaff(raw)
        }
    }

    override suspend fun getAdminSchedule(): ApiResult<List<TrainingScheduleItem>> {
        requirePermission<List<TrainingScheduleItem>>(
            allowed = { it.canManageSchedule || it.canRecordAttendance },
            deniedMessage = "Access denied. Only Admin, Master, or Coach accounts can view the training schedule."
        )?.let { return it }
        return execute(call = { apiService.getAdminSchedule() }) { raw ->
            AcademyOpsJsonParsers.parseScheduleList(raw)
        }
    }

    override suspend fun createAdminScheduleItem(request: TrainingScheduleRequest): ApiResult<TrainingScheduleItem> {
        requirePermission<TrainingScheduleItem>(
            allowed = { it.canManageSchedule },
            deniedMessage = "Access denied. Only Admin or Master Head Coach can edit the training schedule."
        )?.let { return it }
        val body = AcademyOpsJsonParsers.buildScheduleJson(request).toRequestBody(jsonMediaType)
        return execute(call = { apiService.createAdminScheduleItem(body) }) { raw ->
            AcademyOpsJsonParsers.parseScheduleList(raw).firstOrNull() ?: TrainingScheduleItem(
                id = "",
                dayOfWeek = request.dayOfWeek,
                timeRange = request.timeRange,
                groupName = request.groupName,
                coach = request.coach,
                location = request.location
            )
        }
    }

    override suspend fun deleteAdminScheduleItem(scheduleId: String): ApiResult<Unit> {
        requirePermission<Unit>(
            allowed = { it.canManageSchedule },
            deniedMessage = "Access denied. Only Admin or Master Head Coach can delete schedule items."
        )?.let { return it }
        return execute(call = { apiService.deleteAdminScheduleItem(scheduleId) }) { Unit }
    }

    override suspend fun getAdminAuditLogs(): ApiResult<List<AuditLogEntry>> {
        requirePermission<List<AuditLogEntry>>(
            allowed = { it.canViewAuditTrail },
            deniedMessage = "Access denied. Only Admin or Accountant accounts can view audit logs."
        )?.let { return it }
        return execute(call = { apiService.getAdminAuditLogs() }) { raw ->
            AcademyOpsJsonParsers.parseAuditLogs(raw)
        }
    }

    private suspend inline fun <T> execute(
        skipAuthExpiry: Boolean = false,
        call: suspend () -> Response<ResponseBody>,
        parser: (String) -> T
    ): ApiResult<T> {
        return try {
            val response = call()
            if (response.isSuccessful) {
                val raw = response.body()?.string().orEmpty()
                ApiResult.Success(parser(raw))
            } else {
                val errorRaw = response.errorBody()?.string()
                val isUnauthorized = response.code() == 401
                if (isUnauthorized && !skipAuthExpiry) {
                    sessionManager.onTokenExpired()
                }
                val message = JsonParsers.extractErrorMessage(errorRaw, response.code())
                ApiResult.Error(
                    message = message,
                    statusCode = response.code(),
                    isUnauthorized = isUnauthorized
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: SocketTimeoutException) {
            ApiResult.Error("Request timed out. The academy server took too long to respond.")
        } catch (e: IOException) {
            ApiResult.Error("Unable to reach the academy server. Please check your internet connection.")
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "An unexpected error occurred.")
        }
    }
}
