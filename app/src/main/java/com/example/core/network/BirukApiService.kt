package com.example.core.network

import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.PartMap
import retrofit2.http.Path
import retrofit2.http.Query

import retrofit2.http.PUT

interface BirukApiService {

    @POST("auth/login")
    suspend fun login(@Body body: RequestBody): Response<ResponseBody>

    @POST("student/auth/login")
    suspend fun studentLogin(@Body body: RequestBody): Response<ResponseBody>

    @GET("student/me")
    suspend fun getStudentMe(): Response<ResponseBody>

    // Authenticated binary passport photo saved through Telegram.
    @GET("student/me/photo")
    suspend fun getStudentPhoto(): Response<ResponseBody>

    @GET("student/payment-recipient")
    suspend fun lookupPaymentRecipient(
        @Query("studentId") studentId: String,
        @Query("ethiopianMonth") ethiopianMonth: Int? = null,
        @Query("ethiopianYear") ethiopianYear: Int? = null,
        @retrofit2.http.Header("X-Skip-Auth-Expiry") skipAuthExpiry: String? = null
    ): Response<ResponseBody>

    @GET("student/beneficiary-lookup")
    suspend fun lookupBeneficiaryStudent(
        @Query("studentId") studentId: String,
        @Query("ethiopianMonth") ethiopianMonth: Int? = null,
        @Query("ethiopianYear") ethiopianYear: Int? = null,
        @retrofit2.http.Header("X-Skip-Auth-Expiry") skipAuthExpiry: String? = null
    ): Response<ResponseBody>

    @POST("student/payment-attempts")
    suspend fun startStudentPaymentAttempt(@Body body: RequestBody): Response<ResponseBody>

    @Multipart
    @POST("student/payment-evidence")
    suspend fun submitPaymentEvidenceMultipart(
        @Part file: MultipartBody.Part,
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>
    ): Response<ResponseBody>

    @POST("student/payment-evidence")
    suspend fun submitPaymentEvidenceJson(@Body body: RequestBody): Response<ResponseBody>

    @GET("student/exams")
    suspend fun getStudentExams(): Response<ResponseBody>

    @POST("student/exams/{examId}/start")
    suspend fun startStudentExam(
        @Path("examId") examId: String
    ): Response<ResponseBody>

    @PUT("student/exams/{examId}/attempts/{attemptId}/answers")
    suspend fun saveExamAnswers(
        @Path("examId") examId: String,
        @Path("attemptId") attemptId: String,
        @Body body: RequestBody
    ): Response<ResponseBody>

    @POST("student/exams/{examId}/attempts/{attemptId}/submit")
    suspend fun submitStudentExam(
        @Path("examId") examId: String,
        @Path("attemptId") attemptId: String,
        @Body body: RequestBody
    ): Response<ResponseBody>

    @GET("student/exam-results")
    suspend fun getStudentExamResults(): Response<ResponseBody>

    @GET("student/notifications")
    suspend fun getStudentNotifications(): Response<ResponseBody>

    @POST("student/notifications/{notificationId}/read")
    suspend fun markNotificationRead(
        @Path("notificationId") notificationId: String
    ): Response<ResponseBody>

    @POST("student/notifications/read-all")
    suspend fun markAllNotificationsRead(): Response<ResponseBody>

    @GET("students")
    suspend fun getStudents(
        @Query("page") page: Int? = null,
        @Query("limit") limit: Int? = null,
        @Query("search") search: String? = null,
        @Query("status") status: String? = null,
        @retrofit2.http.Header("X-Skip-Auth-Expiry") skipAuthExpiry: String? = null
    ): Response<ResponseBody>

    @POST("students")
    suspend fun registerStudent(@Body body: RequestBody): Response<ResponseBody>

    @GET("students/{studentId}")
    suspend fun getStudent(
        @Path("studentId") studentId: String,
        @retrofit2.http.Header("X-Skip-Auth-Expiry") skipAuthExpiry: String? = null
    ): Response<ResponseBody>

    @PATCH("students/{studentId}")
    suspend fun updateStudent(
        @Path("studentId") studentId: String,
        @Body body: RequestBody
    ): Response<ResponseBody>

    @Multipart
    @POST("students/{studentId}/photo")
    suspend fun uploadStudentPhotoMultipart(
        @Path("studentId") studentId: String,
        @Part file: MultipartBody.Part
    ): Response<ResponseBody>

    @POST("students/{studentId}/photo")
    suspend fun uploadStudentPhotoJson(
        @Path("studentId") studentId: String,
        @Body body: RequestBody
    ): Response<ResponseBody>

    @Multipart
    @POST("admin/students/{studentId}/photo")
    suspend fun uploadAdminStudentPhotoMultipart(
        @Path("studentId") studentId: String,
        @Part file: MultipartBody.Part
    ): Response<ResponseBody>

    @POST("admin/students/{studentId}/photo")
    suspend fun uploadAdminStudentPhotoJson(
        @Path("studentId") studentId: String,
        @Body body: RequestBody
    ): Response<ResponseBody>

    @DELETE("students/{studentId}/photo")
    suspend fun deleteStudentPhoto(
        @Path("studentId") studentId: String
    ): Response<ResponseBody>

    @DELETE("admin/students/{studentId}/photo")
    suspend fun deleteAdminStudentPhoto(
        @Path("studentId") studentId: String
    ): Response<ResponseBody>

    @GET("fees/settings")
    suspend fun getFeeSettings(
        @retrofit2.http.Header("X-Skip-Auth-Expiry") skipAuthExpiry: String? = null
    ): Response<ResponseBody>

    @PATCH("fees/settings")
    suspend fun updateFeeSettings(@Body body: RequestBody): Response<ResponseBody>

    @GET("student/bank-settings")
    suspend fun getStudentBankSettings(
        @retrofit2.http.Header("X-Skip-Auth-Expiry") skipAuthExpiry: String? = null
    ): Response<ResponseBody>

    @GET("admin/bank-settings")
    suspend fun getAdminBankSettings(): Response<ResponseBody>

    @PATCH("admin/bank-settings")
    suspend fun updateAdminBankSettings(@Body body: RequestBody): Response<ResponseBody>

    @GET("admin/payment-accounts")
    suspend fun getAdminPaymentAccounts(): Response<ResponseBody>

    @POST("admin/payment-accounts")
    suspend fun createAdminPaymentAccount(@Body body: RequestBody): Response<ResponseBody>

    @PATCH("admin/payment-accounts/{accountId}")
    suspend fun updateAdminPaymentAccount(
        @Path("accountId") accountId: String,
        @Body body: RequestBody
    ): Response<ResponseBody>

    @POST("admin/telegram/pair-code")
    suspend fun generateTelegramPairCode(@Body body: RequestBody): Response<ResponseBody>

    @GET("admin/student-applications")
    suspend fun getStudentApplications(): Response<ResponseBody>

    @POST("admin/student-applications/{applicationId}/approve")
    suspend fun approveStudentApplication(
        @Path("applicationId") applicationId: String,
        @Body body: RequestBody
    ): Response<ResponseBody>

    @POST("admin/student-applications/{applicationId}/reject")
    suspend fun rejectStudentApplication(
        @Path("applicationId") applicationId: String,
        @Body body: RequestBody
    ): Response<ResponseBody>

    @GET("admin/payment-submissions")
    suspend fun getPaymentSubmissions(): Response<ResponseBody>

    @GET("admin/payment-audit/duplicates")
    suspend fun getDuplicatePaymentAuditLogs(): Response<ResponseBody>

    @GET("admin/payment-submissions/{submissionId}/evidence")
    suspend fun getPaymentSubmissionEvidence(
        @Path("submissionId") submissionId: String
    ): Response<ResponseBody>

    @POST("admin/payment-submissions/{submissionId}/decision")
    suspend fun decidePaymentSubmission(
        @Path("submissionId") submissionId: String,
        @Body body: RequestBody
    ): Response<ResponseBody>

    @GET("admin/exams")
    suspend fun getAdminExams(): Response<ResponseBody>

    @POST("admin/exams")
    suspend fun createAdminExam(@Body body: RequestBody): Response<ResponseBody>

    @PATCH("admin/exams/{examId}")
    suspend fun updateAdminExam(
        @Path("examId") examId: String,
        @Body body: RequestBody
    ): Response<ResponseBody>

    @DELETE("admin/exams/{examId}")
    suspend fun deleteAdminExam(
        @Path("examId") examId: String
    ): Response<ResponseBody>

    @POST("admin/exams/{examId}/archive")
    suspend fun archiveAdminExam(
        @Path("examId") examId: String
    ): Response<ResponseBody>

    @POST("admin/exams/{examId}/open")
    suspend fun openAdminExam(
        @Path("examId") examId: String
    ): Response<ResponseBody>

    @POST("admin/exams/{examId}/close")
    suspend fun closeAdminExam(
        @Path("examId") examId: String
    ): Response<ResponseBody>

    @GET("admin/exams/{examId}/questions")
    suspend fun getAdminExamQuestions(
        @Path("examId") examId: String
    ): Response<ResponseBody>

    @POST("admin/exams/{examId}/questions")
    suspend fun addAdminExamQuestion(
        @Path("examId") examId: String,
        @Body body: RequestBody
    ): Response<ResponseBody>

    @PATCH("admin/exams/{examId}/questions/{questionId}")
    suspend fun updateAdminExamQuestion(
        @Path("examId") examId: String,
        @Path("questionId") questionId: String,
        @Body body: RequestBody
    ): Response<ResponseBody>

    @DELETE("admin/exams/{examId}/questions/{questionId}")
    suspend fun deleteAdminExamQuestion(
        @Path("examId") examId: String,
        @Path("questionId") questionId: String
    ): Response<ResponseBody>

    @POST("admin/exams/{examId}/publish")
    suspend fun publishAdminExam(
        @Path("examId") examId: String,
        @Body body: RequestBody
    ): Response<ResponseBody>

    @GET("admin/exams/{examId}/attempts")
    suspend fun getAdminExamAttempts(
        @Path("examId") examId: String
    ): Response<ResponseBody>

    @POST("admin/exams/{examId}/publish-results")
    suspend fun publishAllExamResults(
        @Path("examId") examId: String
    ): Response<ResponseBody>

    @POST("admin/exam-attempts/{attemptId}/grade-publish")
    suspend fun gradeAndPublishExamAttempt(
        @Path("attemptId") attemptId: String,
        @Body body: RequestBody
    ): Response<ResponseBody>

    @POST("admin/notifications")
    suspend fun createAdminNotification(@Body body: RequestBody): Response<ResponseBody>

    @POST("student/applications")
    suspend fun submitStudentApplication(@Body body: RequestBody): Response<ResponseBody>

    @POST("auth/forgot-password")
    suspend fun requestPasswordRecovery(@Body body: RequestBody): Response<ResponseBody>

    @GET("admin/attendance")
    suspend fun getAdminAttendance(
        @Query("date") date: String? = null
    ): Response<ResponseBody>

    @POST("admin/attendance")
    suspend fun recordAdminAttendance(@Body body: RequestBody): Response<ResponseBody>

    @GET("admin/staff")
    suspend fun getStaffMembers(): Response<ResponseBody>

    @POST("admin/staff")
    suspend fun createStaffMember(@Body body: RequestBody): Response<ResponseBody>

    @PATCH("admin/staff/{staffId}")
    suspend fun updateStaffMember(
        @Path("staffId") staffId: String,
        @Body body: RequestBody
    ): Response<ResponseBody>

    @GET("admin/schedule")
    suspend fun getAdminSchedule(): Response<ResponseBody>

    @POST("admin/schedule")
    suspend fun createAdminScheduleItem(@Body body: RequestBody): Response<ResponseBody>

    @DELETE("admin/schedule/{scheduleId}")
    suspend fun deleteAdminScheduleItem(
        @Path("scheduleId") scheduleId: String
    ): Response<ResponseBody>

    @GET("admin/audit-logs")
    suspend fun getAdminAuditLogs(): Response<ResponseBody>

    @GET("calendar/ethiopian")
    suspend fun getEthiopianCalendar(): Response<ResponseBody>

    @GET("health")
    suspend fun getHealth(): Response<ResponseBody>
}
