package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.core.auth.ExamDraftRecord
import com.example.core.auth.ExamDraftStorage
import com.example.core.auth.SessionManager
import com.example.core.auth.TokenStorage
import com.example.core.network.AcademyRole
import com.example.core.network.AdminCreateNotificationRequest
import com.example.core.network.AdminExamDraft
import com.example.core.network.AdminQuestionDraft
import com.example.core.network.AdminSession
import com.example.core.network.ApiConfig
import com.example.core.network.ApiResult
import com.example.core.network.AuthInterceptor
import com.example.core.network.BillingCycleStatus
import com.example.core.network.BirukApiService
import com.example.core.network.EnterpriseJsonParsers
import com.example.core.network.NotificationCategory
import com.example.core.network.PaymentRecipientMode
import com.example.core.network.PortalJsonParsers
import com.example.core.network.QuestionType
import com.example.core.network.RolePermissions
import com.example.data.BirukAcademyRepository
import com.example.ui.screens.admin.exams.AdminExamsScreen
import com.example.ui.screens.admin.exams.AdminExamsViewModel
import com.example.ui.screens.admin.payments.AdminPaymentReviewScreen
import com.example.ui.screens.admin.payments.AdminPaymentReviewViewModel
import com.example.ui.screens.admin.payments.PaymentReviewFilter
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertCountEquals
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.network.AnnouncementTimeUtils
import com.example.core.network.JsonParsers
import com.example.core.network.OnlineExam
import com.example.core.network.OnlineExamStatus
import com.example.ui.screens.fees.FeeSettingsScreen
import com.example.ui.screens.fees.FeeSettingsViewModel
import com.example.ui.screens.profile.StudentProfileViewModel
import com.example.ui.screens.register.RegisterStudentViewModel
import com.example.ui.screens.student.LiveAnnouncementHeaderBanner
import com.example.ui.screens.student.StudentAnnouncementsScreen
import com.example.ui.screens.student.StudentExamResultsScreen
import com.example.ui.screens.student.StudentExamRunnerScreen
import com.example.ui.screens.student.StudentExamViewModel
import com.example.ui.screens.student.StudentFeeStatusScreen
import com.example.ui.screens.student.StudentNotificationDetailScreen
import com.example.ui.screens.student.StudentNotificationsScreen
import com.example.ui.screens.student.StudentPortalViewModel
import com.example.ui.screens.student.SubmitPaymentEvidenceScreen
import com.example.ui.theme.BirukTaekwondoTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EnterpriseUpgradeTests {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun awaitCondition(reason: String, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 6_000L
        while (!condition()) {
            if (System.currentTimeMillis() >= deadline) {
                throw AssertionError("Timed out waiting for: $reason")
            }
            ShadowLooper.idleMainLooper()
            composeTestRule.waitForIdle()
            Thread.sleep(10)
        }
        composeTestRule.waitForIdle()
    }

    @Test
    fun `smart monthly fee status locks self payments when PAID or PENDING and surfaces 409 conflict`() = runTest {
        val storage = UpgradeTestTokenStorage()
        val sessionManager = SessionManager(storage)
        sessionManager.onLoginSuccess(
            AdminSession(token = "stu-jwt", email = "BTA-101", displayName = "Abebe Bikila", role = "STUDENT", userType = "student", studentId = "BTA-101")
        )

        var currentSubmissionStatus = "approved"
        var return409OnSubmit = true

        val repo = buildMockRepository(sessionManager) { req ->
            val path = req.url.encodedPath
            when {
                path.endsWith("/student/me") -> okJson(
                    req,
                    """
                    {
                      "student": {"studentId":"BTA-101","fullName":"Abebe Bikila","belt":"Green Belt","status":"active"},
                      "monthlyFee": 1200,
                      "currency": "ETB",
                      "currentBillingPeriod": "Hidar 2019 E.C.",
                      "paymentSubmissions": [
                        {
                          "id": "pay-hidar",
                          "studentId": "BTA-101",
                          "studentName": "Abebe Bikila",
                          "beneficiaryStudentId": "BTA-101",
                          "beneficiaryName": "Abebe Bikila",
                          "ethiopianMonth": 3,
                          "ethiopianYear": 2019,
                          "billingPeriodLabel": "Hidar 2019 E.C.",
                          "amount": 1200,
                          "bankReference": "FT-HIDAR-01",
                          "status": "$currentSubmissionStatus"
                        }
                      ]
                    }
                    """.trimIndent()
                )
                path.endsWith("/calendar/ethiopian") -> okJson(
                    req,
                    """{"ethiopianDate":{"formattedDate":"Hidar 12, 2019 E.C.","month":3,"monthName":"Hidar","year":2019,"day":12}}"""
                )
                path.endsWith("/health") -> okJson(req, """{"ok":true}""")
                path.endsWith("/student/payment-evidence") && return409OnSubmit -> jsonError(
                    req,
                    409,
                    """{"success":false,"error":"Duplicate payment blocked: Abebe Bikila has already PAID for Hidar 2019 E.C."}"""
                )
                else -> okJson(req, """{}""")
            }
        }

        val vm = StudentPortalViewModel(repo, sessionManager)
        awaitCondition("portal loaded with PAID status") { !vm.uiState.value.isLoading }

        assertEquals(BillingCycleStatus.PAID, vm.uiState.value.currentBillingState().status)
        assertTrue(vm.uiState.value.currentBillingState().isPaymentLocked)

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                StudentFeeStatusScreen(
                    viewModel = vm,
                    onNavigateToSubmitPayment = {},
                    onNavigateToPaymentHistory = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("student_fee_status_text")
            .assertTextContains("Hidar is paid")
        composeTestRule.onNodeWithTag("student_fee_paid_lock_banner").assertIsDisplayed()
        // Self-pay CTA is locked; Pay for Another Student remains active
        assertTrue(composeTestRule.onAllNodesWithTag("student_fee_submit_cta").fetchSemanticsNodes().isEmpty())
        composeTestRule.onNodeWithTag("student_payments_list")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("student_pay_for_other_cta"))
        composeTestRule.onNodeWithTag("student_pay_for_other_cta").assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithTag("student_monthly_tracker_card").fetchSemanticsNodes().isEmpty())

        // Backend 409 defense-in-depth surfaces duplicate conflict message
        val conflict = repo.submitPaymentEvidence(
            com.example.core.network.PaymentEvidenceSubmissionRequest(
                fileBytes = byteArrayOf(1, 2, 3),
                fileName = "receipt.jpg",
                mimeType = "image/jpeg",
                bankReference = "FT-DUP",
                paymentAttemptId = "test-attempt-enterprise",
                amount = 1200.0,
                ethiopianMonth = 3,
                ethiopianYear = 2019
            )
        )
        assertTrue(conflict is ApiResult.Error && conflict.statusCode == 409)

        // Switch underlying submission to PENDING -> pending lock banner
        currentSubmissionStatus = "pending"
        vm.loadPortal(isRefresh = true)
        awaitCondition("reloaded pending status") { vm.uiState.value.currentBillingState().status == BillingCycleStatus.PENDING }
        composeTestRule.onNodeWithTag("student_payments_list")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("student_fee_pending_lock_banner"))
        composeTestRule.onNodeWithTag("student_fee_pending_lock_banner").assertIsDisplayed()
    }

    @Test
    fun `third party beneficiary lookup blocks paid students and submits eligible beneficiary to admin review`() = runTest {
        val storage = UpgradeTestTokenStorage()
        val sessionManager = SessionManager(storage)
        sessionManager.onLoginSuccess(
            AdminSession(token = "stu-jwt", email = "BTA-101", displayName = "Abebe Bikila", role = "STUDENT", userType = "student", studentId = "BTA-101")
        )

        val submittedJsonBodies = mutableListOf<String>()
        var ben103Paid = false

        val repo = buildMockRepository(sessionManager) { req ->
            val path = req.url.encodedPath
            when {
                path.endsWith("/student/me") -> okJson(
                    req,
                    """
                    {
                      "student": {"studentId":"BTA-101","fullName":"Abebe Bikila","belt":"Green Belt","status":"active"},
                      "monthlyFee": 1200,
                      "currentBillingPeriod": "Hidar 2019 E.C.",
                      "paymentSubmissions": []
                    }
                    """.trimIndent()
                )
                path.endsWith("/calendar/ethiopian") -> okJson(
                    req,
                    """{"ethiopianDate":{"formattedDate":"Hidar 12, 2019 E.C.","month":3,"monthName":"Hidar","year":2019,"day":12}}"""
                )
                path.endsWith("/student/beneficiary-lookup") -> {
                    val qId = req.url.queryParameter("studentId").orEmpty()
                    if (qId.equals("BTA-102", ignoreCase = true)) {
                        okJson(
                            req,
                            """
                            {
                              "beneficiary": {
                                "studentId": "BTA-102",
                                "fullName": "Tigist Haile",
                                "belt": "Blue Belt",
                                "ethiopianMonth": 3,
                                "ethiopianYear": 2019,
                                "currentBillingPeriod": "Hidar 2019 E.C.",
                                "monthlyFee": 1200,
                                "billingStatus": "PAID",
                                "eligibleForPayment": false,
                                "lockReason": "Tigist Haile has already PAID for Hidar 2019 E.C."
                              }
                            }
                            """.trimIndent()
                        )
                    } else {
                        okJson(
                            req,
                            """
                            {
                              "beneficiary": {
                                "studentId": "BTA-103",
                                "fullName": "Dawit Bekele",
                                "belt": "Yellow Belt",
                                "ethiopianMonth": 3,
                                "ethiopianYear": 2019,
                                "currentBillingPeriod": "Hidar 2019 E.C.",
                                "monthlyFee": 1200,
                                "billingStatus": "${if (ben103Paid) "PAID" else "UNPAID"}",
                                "eligibleForPayment": ${!ben103Paid}
                              }
                            }
                            """.trimIndent()
                        )
                    }
                }
                path.endsWith("/student/payment-evidence") -> {
                    val buf = okio.Buffer()
                    req.body?.writeTo(buf)
                    submittedJsonBodies.add(buf.readUtf8())
                    ben103Paid = true
                    okJson(
                        req,
                        """
                        {
                          "submission": {
                            "id": "pay-3p-1",
                            "payerStudentId": "BTA-101",
                            "payerName": "Abebe Bikila",
                            "beneficiaryStudentId": "BTA-103",
                            "beneficiaryName": "Dawit Bekele",
                            "isThirdPartyPayment": true,
                            "amount": 1200,
                            "bankReference": "FT-3P-9988",
                            "ethiopianMonth": 3,
                            "ethiopianYear": 2019,
                            "billingPeriodLabel": "Hidar 2019 E.C.",
                            "status": "pending"
                          }
                        }
                        """.trimIndent()
                    )
                }
                path.endsWith("/admin/payment-submissions") -> okJson(
                    req,
                    """
                    {
                      "submissions": [
                        {
                          "id": "pay-3p-1",
                          "payerStudentId": "BTA-101",
                          "payerName": "Abebe Bikila",
                          "beneficiaryStudentId": "BTA-103",
                          "beneficiaryName": "Dawit Bekele",
                          "isThirdPartyPayment": true,
                          "amount": 1200,
                          "bankReference": "FT-3P-9988",
                          "billingPeriodLabel": "Hidar 2019 E.C.",
                          "status": "pending"
                        }
                      ]
                    }
                    """.trimIndent()
                )
                else -> okJson(req, """{}""")
            }
        }

        val vm = StudentPortalViewModel(repo, sessionManager)
        awaitCondition("portal ready") { !vm.uiState.value.isLoading }

        var activeScreen by mutableStateOf("submit")
        var adminPayVmState by mutableStateOf<AdminPaymentReviewViewModel?>(null)

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                val adminVm = adminPayVmState
                if (activeScreen == "submit" || adminVm == null) {
                    SubmitPaymentEvidenceScreen(viewModel = vm, onBack = {}, onNavigateToHistory = {})
                } else {
                    AdminPaymentReviewScreen(viewModel = adminVm, onBack = {})
                }
            }
        }
        composeTestRule.waitForIdle()

        // 1. Toggle to Pay for Another Student and lookup already-PAID beneficiary BTA-102
        composeTestRule.onNodeWithTag("recipient_mode_other").performClick()
        vm.onBeneficiaryIdInputChange("BTA-102")
        composeTestRule.onNodeWithTag("verify_beneficiary_button").performClick()
        awaitCondition("beneficiary BTA-102 verified") { vm.uiState.value.paymentForm.verifiedBeneficiary?.studentId == "BTA-102" }

        composeTestRule.onNodeWithTag("beneficiary_verified_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("beneficiary_paid_status_badge", useUnmergedTree = true).assertTextContains("PAID")
        composeTestRule.onNodeWithTag("payment_period_lock_banner").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("academy_bank_transfer_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("confirm_i_have_paid_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("submit_payment_evidence_button").assertDoesNotExist()

        // 2. Lookup eligible UNPAID beneficiary BTA-103 -> shows bank account + "I Have Paid" -> tap it -> upload receipt & submit
        vm.onBeneficiaryIdInputChange("BTA-103")
        vm.lookupBeneficiaryStudent()
        awaitCondition("beneficiary BTA-103 verified") { vm.uiState.value.paymentForm.verifiedBeneficiary?.studentId == "BTA-103" }

        composeTestRule.onNodeWithTag("academy_bank_transfer_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_i_have_paid_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("submit_payment_evidence_button").assertDoesNotExist()

        composeTestRule.onNodeWithTag("confirm_i_have_paid_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("payment_proof_dialog").assertIsDisplayed()

        vm.onEvidenceFileSelected("receipt_dawit.jpg", "image/jpeg", byteArrayOf(1, 2, 3, 4))
        vm.onBankReferenceChange("FT-3P-9988")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("confirm_payment_submit_button").performClick()
        awaitCondition("submission succeeded") { vm.uiState.value.paymentForm.submitSuccess != null }

        assertTrue(vm.uiState.value.paymentForm.submitSuccess?.contains("Dawit Bekele") == true)
        assertTrue(submittedJsonBodies.last().contains("BTA-103"))

        // 3. Admin Payment Review renders Payer vs Beneficiary distinction and Third-Party filter
        val adminRepo = buildMockRepository(sessionManager.apply {
            onLoginSuccess(AdminSession(token = "adm-jwt", email = "admin@biruk.org", role = "ADMIN"))
        }) { req ->
            when {
                req.url.encodedPath.endsWith("/admin/payment-submissions") -> okJson(
                    req,
                    """
                    {
                      "submissions": [
                        {
                          "id": "pay-3p-1",
                          "payerStudentId": "BTA-101",
                          "payerName": "Abebe Bikila",
                          "beneficiaryStudentId": "BTA-103",
                          "beneficiaryName": "Dawit Bekele",
                          "isThirdPartyPayment": true,
                          "amount": 1200,
                          "bankReference": "FT-3P-9988",
                          "billingPeriodLabel": "Hidar 2019 E.C.",
                          "status": "pending"
                        }
                      ]
                    }
                    """.trimIndent()
                )
                else -> okJson(req, """{}""")
            }
        }
        val adminPayVm = AdminPaymentReviewViewModel(adminRepo, RolePermissions.forRole(AcademyRole.ADMIN))
        awaitCondition("admin payments loaded") { adminPayVm.uiState.value.submissions.isNotEmpty() }
        adminPayVm.onFilterChange(PaymentReviewFilter.THIRD_PARTY)
        adminPayVm.onSearchQueryChange("Dawit")
        assertEquals(1, adminPayVm.uiState.value.filteredSubmissions.size)

        adminPayVmState = adminPayVm
        activeScreen = "admin"
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_third_party_badge_pay-3p-1").assertIsDisplayed()
    }

    @Test
    fun `online exam runner supports MCQ, TrueFalse, ShortAnswer, local draft restore, unanswered check, and blocks 409 resubmit`() = runTest {
        val storage = UpgradeTestTokenStorage()
        val sessionManager = SessionManager(storage)
        sessionManager.onLoginSuccess(
            AdminSession(token = "stu-jwt", email = "BTA-101", displayName = "Abebe Bikila", role = "STUDENT", userType = "student", studentId = "BTA-101")
        )
        val draftStorage = InMemoryExamDraftStorage()
        var alreadySubmitted = false

        val repo = buildMockRepository(sessionManager) { req ->
            val path = req.url.encodedPath
            when {
                path.endsWith("/student/exams") -> okJson(
                    req,
                    """
                    {
                      "exams": [
                        {
                          "id": "ex-1",
                          "title": "Green Belt Theory Exam",
                          "category": "Belt Theory",
                          "targetBelt": "Green Belt",
                          "durationMinutes": 25,
                          "totalQuestions": 3,
                          "totalMarks": 15,
                          "passingMarks": 10,
                          "status": "available"
                        }
                      ]
                    }
                    """.trimIndent()
                )
                path.endsWith("/student/exams/ex-1/start") -> okJson(
                    req,
                    """
                    {
                      "attempt": {
                        "attemptId": "att-101",
                        "remainingSeconds": 1500,
                        "exam": {"id": "ex-1", "title": "Green Belt Theory Exam", "category": "Belt Theory", "durationMinutes": 25},
                        "questions": [
                          {"id": "q1", "orderIndex": 1, "type": "MCQ", "questionText": "What is Taegeuk Il Jang?", "options": ["Form 1", "Form 2", "Spars"], "marks": 5},
                          {"id": "q2", "orderIndex": 2, "type": "TRUE_FALSE", "questionText": "Courtesy is a core tenet of Taekwondo.", "options": ["True", "False"], "marks": 5},
                          {"id": "q3", "orderIndex": 3, "type": "SHORT_ANSWER", "questionText": "Name the Korean word for Attention stance.", "marks": 5}
                        ]
                      }
                    }
                    """.trimIndent()
                )
                path.endsWith("/answers") -> okJson(req, """{"success":true}""")
                path.contains("/student/exams/ex-1/") && path.endsWith("/submit") -> {
                    if (alreadySubmitted) {
                        jsonError(req, 409, """{"success":false,"error":"Exam already submitted"}""")
                    } else {
                        alreadySubmitted = true
                        okJson(
                            req,
                            """
                            {
                              "receipt": {
                                "attemptId": "att-101",
                                "examId": "ex-1",
                                "submittedAt": "2026-11-22T10:15:00Z",
                                "status": "submitted",
                                "published": false,
                                "message": "Submitted cleanly. Awaiting examiner publication."
                              }
                            }
                            """.trimIndent()
                        )
                    }
                }
                else -> okJson(req, """{}""")
            }
        }

        val examVm = StudentExamViewModel(repo, draftStorage, "BTA-101")
        awaitCondition("exams loaded") { examVm.uiState.value.exams.isNotEmpty() }

        examVm.startOrResumeExam("ex-1", enableCountdownTimer = false)
        awaitCondition("attempt session started") { examVm.uiState.value.activeSession != null }

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                StudentExamRunnerScreen(viewModel = examVm, onExitToExams = {}, onOpenResults = {})
            }
        }
        composeTestRule.waitForIdle()

        // Answer Q1 (MCQ)
        composeTestRule.onNodeWithTag("exam_option_q1_0").performScrollTo().performClick()
        awaitCondition("Q1 saved in draftStorage") { draftStorage.records["BTA-101:ex-1"]?.answers?.get("q1") == "Form 1" }

        // Next to Q2 (True/False), answer True
        composeTestRule.onNodeWithTag("exam_next_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("exam_option_q2_0").performScrollTo().performClick()
        awaitCondition("Q2 saved") { examVm.uiState.value.answers["q2"] == "True" }

        // Simulate app/screen restart: fresh ViewModel restores Q1 & Q2 answers from local draft storage!
        val restoredVm = StudentExamViewModel(repo, draftStorage, "BTA-101")
        restoredVm.startOrResumeExam("ex-1", enableCountdownTimer = false)
        awaitCondition("restored answers loaded") { restoredVm.uiState.value.answers["q1"] == "Form 1" }
        assertEquals("True", restoredVm.uiState.value.answers["q2"])

        // Leave Q3 unanswered on original examVm and trigger Review & Submit -> shows unanswered warning (#3)
        composeTestRule.onNodeWithTag("exam_next_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("exam_review_submit_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("exam_unanswered_warning").assertIsDisplayed()
        composeTestRule.onNodeWithTag("exam_submit_confirm_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("Review Answers").performClick()
        composeTestRule.waitForIdle()

        // Complete Short Answer on Q3 and submit cleanly
        composeTestRule.onNodeWithTag("exam_short_answer_q3").performScrollTo().performTextInput("Charyeot")
        composeTestRule.onNodeWithTag("exam_review_submit_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("confirm_exam_submit_button").performClick()
        awaitCondition("receipt shown") { examVm.uiState.value.submissionReceipt != null }

        composeTestRule.onNodeWithTag("exam_submission_receipt_card").assertIsDisplayed()
        // Duplicate submit attempt directly on repository returns 409 Conflict
        val dup = repo.submitStudentExam("ex-1", "att-101", mapOf("q1" to "Form 1"))
        assertTrue(dup is ApiResult.Error && dup.statusCode == 409)
    }

    @Test
    fun `exam results hide unpublished grades and show published grades, plus categorized notification center`() = runTest {
        val storage = UpgradeTestTokenStorage()
        val sessionManager = SessionManager(storage)
        sessionManager.onLoginSuccess(
            AdminSession(token = "stu-jwt", email = "BTA-101", displayName = "Abebe Bikila", role = "STUDENT", userType = "student", studentId = "BTA-101")
        )

        val readCalled = mutableListOf<String>()
        var readAllCalled = false

        val repo = buildMockRepository(sessionManager) { req ->
            val path = req.url.encodedPath
            when {
                path.endsWith("/student/me") -> okJson(
                    req,
                    """{"student":{"studentId":"BTA-101","fullName":"Abebe Bikila","belt":"Green Belt","status":"active"}}"""
                )
                path.endsWith("/student/exam-results") -> okJson(
                    req,
                    """
                    {
                      "examResults": [
                        {
                          "id": "res-hidden",
                          "examTitle": "Hidden Unpublished Test",
                          "scoreObtained": 95,
                          "totalMarks": 100,
                          "published": false
                        },
                        {
                          "id": "res-pub",
                          "examTitle": "Green Belt Theory Exam",
                          "examCategory": "Belt Theory",
                          "targetBelt": "Green Belt",
                          "studentName": "Abebe Bikila",
                          "studentId": "BTA-101",
                          "date": "2026-11-22",
                          "scoreObtained": 85,
                          "totalMarks": 100,
                          "passingMarks": 60,
                          "percentage": 85,
                          "passed": true,
                          "examiner": "Sabumnim Biruk",
                          "examinerComments": "Strong mastery of poomsae terminology.",
                          "published": true,
                          "publishedAt": "2026-11-22"
                        }
                      ]
                    }
                    """.trimIndent()
                )
                path.endsWith("/student/notifications") -> okJson(
                    req,
                    """
                    {
                      "notifications": [
                        {"id":"n-pay","title":"Payment Approved","message":"Hidar payment approved.","category":"payment","isRead":false,"timestamp":"2026-11-22T09:00:00Z"},
                        {"id":"n-ex","title":"Belt Exam Notice","message":"Theory test opens Friday.","category":"exam_notice","isRead":false,"timestamp":"2026-11-22T08:00:00Z"}
                      ]
                    }
                    """.trimIndent()
                )
                path.contains("/student/notifications/") && path.endsWith("/read") -> {
                    readCalled.add(path)
                    okJson(req, """{"success":true}""")
                }
                path.endsWith("/student/notifications/read-all") -> {
                    readAllCalled = true
                    okJson(req, """{"success":true}""")
                }
                else -> okJson(req, """{}""")
            }
        }

        val portalVm = StudentPortalViewModel(repo, sessionManager)
        awaitCondition("portal & results loaded") { !portalVm.uiState.value.isLoading }

        // Only published result is visible; unpublished attempt is strictly filtered out
        val visibleResults = portalVm.uiState.value.allExamResults()
        assertEquals(1, visibleResults.size)
        assertEquals("res-pub", visibleResults.first().id)
        assertEquals(2, portalVm.uiState.value.unreadNotificationCount())

        var activeSection by mutableStateOf("results")
        var showingDetail by mutableStateOf(false)

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                when {
                    activeSection == "results" -> {
                        StudentExamResultsScreen(viewModel = portalVm, onBack = {}, onOpenOnlineExams = {})
                    }
                    !showingDetail -> {
                        StudentNotificationsScreen(viewModel = portalVm, onBack = {}, onOpenDetail = { showingDetail = true })
                    }
                    else -> {
                        StudentNotificationDetailScreen(viewModel = portalVm, onBack = { showingDetail = false })
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("exam_result_card_res-pub").assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithText("Hidden Unpublished Test").fetchSemanticsNodes().isEmpty())

        // Switch to Notification Center category filter, detail mark-read & Mark All Read
        activeSection = "notifications"
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("notif_category_payment").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("notification_card_n-pay").assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithTag("notification_card_n-ex").fetchSemanticsNodes().isEmpty())

        composeTestRule.onNodeWithTag("mark_read_button_n-pay").performClick()
        awaitCondition("n-pay marked read") { portalVm.uiState.value.unreadNotificationCount() == 1 }
        assertTrue(readCalled.any { it.contains("n-pay") })

        composeTestRule.onNodeWithTag("notif_category_all").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mark_all_notifications_read_button").performClick()
        awaitCondition("all marked read") { portalVm.uiState.value.unreadNotificationCount() == 0 && readAllCalled }
    }

    @Test
    fun `admin exams RBAC blocks COACH and STUDENT while ADMIN creates exam, adds questions, grades, publishes, and sends notification`() = runTest {
        val storage = UpgradeTestTokenStorage()
        val sessionManager = SessionManager(storage)
        sessionManager.onLoginSuccess(
            AdminSession(token = "adm-jwt", email = "admin@biruk.org", displayName = "Biruk", role = "ADMIN")
        )

        var createdExamCount = 0
        var publishedResult = false
        var sentNotifTitle = ""

        val repo = buildMockRepository(sessionManager) { req ->
            val path = req.url.encodedPath
            when {
                req.method == "GET" && path.endsWith("/admin/exams") -> okJson(
                    req,
                    """{"exams":[{"id":"ex-adm-1","title":"Red Belt Test","category":"Belt Theory","targetBelt":"Red Belt","durationMinutes":30,"totalQuestions":1,"totalMarks":100,"passingMarks":60,"isPublished":true}]}"""
                )
                req.method == "POST" && path.endsWith("/admin/exams") -> {
                    createdExamCount += 1
                    okJson(req, """{"exam":{"id":"ex-adm-new","title":"Blue Belt Theory","category":"Belt Theory","targetBelt":"Blue Belt","durationMinutes":20,"totalMarks":50,"passingMarks":30,"isPublished":true}}""")
                }
                path.endsWith("/questions") -> okJson(req, """{"success":true}""")
                path.endsWith("/attempts") -> okJson(
                    req,
                    """{"attempts":[{"attemptId":"att-1","examId":"ex-adm-1","studentId":"BTA-101","studentName":"Abebe Bikila","status":"submitted","autoScore":80,"totalMarks":100,"passingMarks":60,"published":false}]}"""
                )
                path.endsWith("/grade-publish") -> {
                    publishedResult = true
                    okJson(req, """{"success":true}""")
                }
                path.endsWith("/admin/notifications") -> {
                    val buf = okio.Buffer()
                    req.body?.writeTo(buf)
                    sentNotifTitle = buf.readUtf8()
                    okJson(req, """{"success":true}""")
                }
                else -> okJson(req, """{}""")
            }
        }

        // 1. COACH role is strictly blocked from AdminExamsViewModel
        val coachVm = AdminExamsViewModel(repo, RolePermissions.forRole(AcademyRole.COACH))
        assertFalse(coachVm.uiState.value.canManageExams)
        coachVm.createExam(AdminExamDraft("Unauthorized", "Belt", "White", "None"))
        assertEquals(0, createdExamCount)

        // 2. ADMIN role creates exam, adds question, grades & publishes attempt, sends notification
        val adminVm = AdminExamsViewModel(repo, RolePermissions.forRole(AcademyRole.ADMIN))
        awaitCondition("admin exams loaded") { adminVm.uiState.value.exams.isNotEmpty() }

        adminVm.createExam(AdminExamDraft("Blue Belt Theory", "Belt Theory", "Blue Belt", "Read carefully", durationMinutes = 20, totalMarks = 50, passingMarks = 30, isPublished = true))
        awaitCondition("exam created") { createdExamCount == 1 && adminVm.uiState.value.exams.size == 2 }

        adminVm.addQuestion("ex-adm-new", "What color follows Green Belt?", QuestionType.MCQ, "Blue Belt\nRed Belt", "Blue Belt", 10)
        awaitCondition("question added") { adminVm.uiState.value.successMessage?.contains("Question added") == true }

        val attempt = adminVm.uiState.value.attempts.first()
        adminVm.gradeAndPublishAttempt(attempt, "88", "Well done!")
        awaitCondition("attempt graded & published") { publishedResult && adminVm.uiState.value.attempts.first().published }

        adminVm.onNotifCategoryChange(NotificationCategory.EXAM_RESULT)
        adminVm.onNotifTitleChange("Results Released")
        adminVm.onNotifMessageChange("Your belt grading score is now published.")
        adminVm.sendNotification()
        awaitCondition("notification sent") { sentNotifTitle.contains("Results Released") }

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                AdminExamsScreen(viewModel = coachVm, onBack = {})
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Administrator Access Required").assertIsDisplayed()
    }

    @Test
    fun `enterprise json parsers handle billing states and hide unpublished attempts`() {
        val benJson = """
            {"beneficiary":{"studentId":"BTA-200","fullName":"Dawit","belt":"Red Belt","ethiopianMonth":4,"ethiopianYear":2019,"monthlyFee":1500,"billingStatus":"PENDING","eligibleForPayment":false}}
        """.trimIndent()
        val ben = EnterpriseJsonParsers.parseBeneficiaryLookup(benJson)
        assertEquals(BillingCycleStatus.PENDING, ben.billingStatus)
        assertFalse(ben.eligibleForPayment)
        assertEquals("Tahsas 2019 E.C.", ben.currentBillingPeriod)

        val resArrJson = """
            {
              "examResults": [
                {"id":"1","examTitle":"Draft Exam","published":false},
                {"id":"2","examTitle":"Official Exam","published":true,"scoreObtained":90,"totalMarks":100,"passed":true}
              ]
            }
        """.trimIndent()
        val parsed = EnterpriseJsonParsers.parseDetailedExamResultsList(resArrJson)
        assertEquals(1, parsed.size)
        assertEquals("Official Exam", parsed.first().examTitle)
    }

    @Test
    fun `payment submission screen hides other months and displays only the current month to be paid`() = runTest {
        val storage = UpgradeTestTokenStorage()
        val sessionManager = SessionManager(storage)
        sessionManager.onLoginSuccess(
            AdminSession(token = "stu-jwt", email = "BTA-101", displayName = "Abebe Bikila", role = "STUDENT", userType = "student", studentId = "BTA-101")
        )
        val repo = buildMockRepository(sessionManager) { req ->
            val path = req.url.encodedPath
            when {
                path.endsWith("/student/me") -> okJson(
                    req,
                    """
                    {
                      "student": {"studentId":"BTA-101","fullName":"Abebe Bikila","belt":"Green Belt","status":"active"},
                      "monthlyFee": 1200,
                      "currentBillingPeriod": "Hidar 2019 E.C.",
                      "paymentSubmissions": [
                        {"id":"pay-1","studentId":"BTA-101","beneficiaryStudentId":"BTA-101","ethiopianMonth":1,"ethiopianYear":2019,"status":"approved"},
                        {"id":"pay-3","studentId":"BTA-101","beneficiaryStudentId":"BTA-101","ethiopianMonth":3,"ethiopianYear":2019,"status":"approved"}
                      ]
                    }
                    """.trimIndent()
                )
                path.endsWith("/calendar/ethiopian") -> okJson(
                    req,
                    """{"ethiopianDate":{"formattedDate":"Hidar 12, 2019 E.C.","month":3,"monthName":"Hidar","year":2019,"day":12}}"""
                )
                else -> okJson(req, """{}""")
            }
        }
        val vm = StudentPortalViewModel(repo, sessionManager)
        awaitCondition("portal ready") { !vm.uiState.value.isLoading }

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                SubmitPaymentEvidenceScreen(viewModel = vm, onBack = {}, onNavigateToHistory = {})
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("payment_period_lock_banner").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("academy_bank_transfer_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("confirm_i_have_paid_button").assertDoesNotExist()
    }

    @Test
    fun `academy bank name and account number configured by admin are displayed to students on fee and payment screens`() = runTest {
        // 1. Parser coverage for flat and nested bank settings payloads
        val parsedFee = JsonParsers.parseFeeSettings(
            """
            {
              "currentFee": 1500,
              "currency": "ETB",
              "bankName": "Commercial Bank of Ethiopia",
              "bankAccountNumber": "1000234567891",
              "bankAccountHolder": "Biruk Taekwondo Academy"
            }
            """.trimIndent()
        )
        assertEquals("Commercial Bank of Ethiopia", parsedFee.bankName)
        assertEquals("1000234567891", parsedFee.bankAccountNumber)
        assertEquals("Biruk Taekwondo Academy", parsedFee.bankAccountHolder)

        val storage = UpgradeTestTokenStorage()
        val sessionManager = SessionManager(storage)
        sessionManager.onLoginSuccess(
            AdminSession(token = "adm-jwt", email = "admin@biruk.org", displayName = "Biruk", role = "ADMIN")
        )

        var savedBankBody = ""
        val repo = buildMockRepository(sessionManager) { req ->
            val path = req.url.encodedPath
            when {
                req.method == "GET" && path.endsWith("/fees/settings") -> okJson(
                    req,
                    """{"currentFee": 1500, "currency": "ETB", "auditHistory": []}"""
                )
                req.method == "GET" && path.endsWith("/admin/bank-settings") -> okJson(
                    req,
                    """{"bankName": "Awash Bank", "bankAccountNumber": "0132004567800", "bankAccountHolder": "Biruk Academy"}"""
                )
                req.method == "PATCH" && path.endsWith("/admin/bank-settings") -> {
                    val buf = okio.Buffer()
                    req.body?.writeTo(buf)
                    savedBankBody = buf.readUtf8()
                    okJson(
                        req,
                        """{"success": true, "bankName": "Commercial Bank of Ethiopia", "bankAccountNumber": "1000987654321", "bankAccountHolder": "Biruk Taekwondo Academy"}"""
                    )
                }
                req.method == "GET" && path.endsWith("/student/me") -> okJson(
                    req,
                    """
                    {
                      "student": {"studentId":"BTA-101","fullName":"Abebe Bikila","belt":"Green Belt","status":"active"},
                      "monthlyFee": 1500,
                      "bankName": "Commercial Bank of Ethiopia",
                      "bankAccountNumber": "1000987654321",
                      "bankAccountHolder": "Biruk Taekwondo Academy",
                      "paymentSubmissions": []
                    }
                    """.trimIndent()
                )
                req.method == "GET" && path.endsWith("/calendar/ethiopian") -> okJson(
                    req,
                    """{"ethiopianDate":{"formattedDate":"Hidar 12, 2019 E.C.","month":3,"monthName":"Hidar","year":2019,"day":12}}"""
                )
                else -> okJson(req, """{}""")
            }
        }

        // 2. Admin saves updated Academy Bank Name & Account Number
        val adminFeeVm = FeeSettingsViewModel(repo, permissions = RolePermissions.forRole(AcademyRole.ADMIN))
        awaitCondition("admin fee settings loaded") { !adminFeeVm.uiState.value.isLoading }
        assertEquals("Awash Bank", adminFeeVm.uiState.value.bankNameInput)

        adminFeeVm.onBankNameChange("Commercial Bank of Ethiopia")
        adminFeeVm.onBankAccountNumberChange("1000987654321")
        adminFeeVm.onBankAccountHolderChange("Biruk Taekwondo Academy")
        adminFeeVm.saveAcademyBankAccount()
        awaitCondition("bank saved") { !adminFeeVm.uiState.value.isSavingBank && adminFeeVm.uiState.value.bankSuccessMessage != null }
        assertTrue(savedBankBody.contains("Commercial Bank of Ethiopia"))
        assertTrue(savedBankBody.contains("1000987654321"))

        // 3. Switch to Student and verify Bank Transfer Card appears on both StudentFeeStatusScreen & SubmitPaymentEvidenceScreen
        sessionManager.onLoginSuccess(
            AdminSession(token = "stu-jwt", email = "BTA-101", displayName = "Abebe Bikila", role = "STUDENT", userType = "student", studentId = "BTA-101")
        )
        val studentVm = StudentPortalViewModel(repo, sessionManager)
        awaitCondition("student portal loaded") { !studentVm.uiState.value.isLoading }

        var showPaymentScreen by mutableStateOf(false)
        composeTestRule.setContent {
            BirukTaekwondoTheme {
                if (!showPaymentScreen) {
                    StudentFeeStatusScreen(
                        viewModel = studentVm,
                        onBack = {},
                        onNavigateToSubmitPayment = { showPaymentScreen = true },
                        onNavigateToPaymentHistory = {}
                    )
                } else {
                    SubmitPaymentEvidenceScreen(
                        viewModel = studentVm,
                        onBack = {},
                        onNavigateToHistory = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("academy_bank_transfer_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("student_fee_submit_cta").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("academy_bank_transfer_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("academy_bank_name_text", useUnmergedTree = true).assertTextContains("Commercial Bank of Ethiopia")
        composeTestRule.onNodeWithTag("academy_bank_account_number_text", useUnmergedTree = true).assertTextContains("1000987654321")
        composeTestRule.onNodeWithTag("copy_bank_account_button").assertIsDisplayed()

        // Switch to SubmitPaymentEvidenceScreen and verify bank details are shown there too
        showPaymentScreen = true
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("academy_bank_transfer_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("academy_bank_account_number_text", useUnmergedTree = true).assertTextContains("1000987654321")
    }

    @Test
    fun `admin saved bank details display for students even when student bank-settings returns 404 and fees-settings returns 401`() = runTest {
        val storage = UpgradeTestTokenStorage()
        val sessionManager = SessionManager(storage)
        sessionManager.onLoginSuccess(
            AdminSession(token = "adm-jwt", email = "admin@biruk.org", displayName = "Biruk", role = "ADMIN")
        )
        val repo = buildMockRepository(sessionManager) { req ->
            val path = req.url.encodedPath
            when {
                req.method == "GET" && path.endsWith("/fees/settings") -> {
                    val auth = req.header("Authorization").orEmpty()
                    if (auth.contains("stu-jwt")) {
                        jsonError(req, 401, """{"error":"Authentication token required"}""")
                    } else {
                        okJson(req, """{"currentFee": 200, "currency": "ETB"}""")
                    }
                }
                path.endsWith("/admin/bank-settings") || path.endsWith("/student/bank-settings") ->
                    jsonError(req, 404, """{"error":"Endpoint not found"}""")
                req.method == "PATCH" && path.endsWith("/fees/settings") ->
                    jsonError(req, 400, """{"error":"Effective date required"}""")
                req.method == "GET" && path.endsWith("/student/me") -> okJson(
                    req,
                    """{"student":{"studentId":"10001","fullName":"Ambesa Girma","belt":"White Belt","status":"active"},"monthlyFee":200,"paymentSubmissions":[]}"""
                )
                req.method == "GET" && path.endsWith("/calendar/ethiopian") -> okJson(
                    req,
                    """{"ethiopianDate":{"formattedDate":"Hidar 15, 2019 E.C.","month":3,"monthName":"Hidar","year":2019,"day":15}}"""
                )
                else -> okJson(req, """{}""")
            }
        }

        val adminVm = FeeSettingsViewModel(repo, permissions = RolePermissions.forRole(AcademyRole.ADMIN))
        awaitCondition("admin loaded") { !adminVm.uiState.value.isLoading }
        adminVm.onBankNameChange("Commercial Bank of Ethiopia")
        adminVm.onBankAccountNumberChange("1000555666777")
        adminVm.onBankAccountHolderChange("Biruk Taekwondo Academy")
        adminVm.saveAcademyBankAccount()
        awaitCondition("admin bank saved") { !adminVm.uiState.value.isSavingBank && adminVm.uiState.value.bankSuccessMessage != null }

        sessionManager.onLoginSuccess(
            AdminSession(token = "stu-jwt", email = "10001", displayName = "Ambesa Girma", role = "STUDENT", userType = "student", studentId = "10001")
        )
        val studentVm = StudentPortalViewModel(repo, sessionManager)
        awaitCondition("student loaded") { !studentVm.uiState.value.isLoading }

        assertEquals("Commercial Bank of Ethiopia", studentVm.uiState.value.effectiveBankName())
        assertEquals("1000555666777", studentVm.uiState.value.effectiveBankAccountNumber())
        assertEquals("Biruk Taekwondo Academy", studentVm.uiState.value.effectiveBankAccountHolder())
    }

    @Test
    fun `student beneficiary search works for own id and falls back to students endpoint when beneficiary-lookup returns 404`() = runTest {
        val storage = UpgradeTestTokenStorage()
        val sessionManager = SessionManager(storage)
        sessionManager.onLoginSuccess(
            AdminSession(token = "stu-jwt", email = "10001", displayName = "Ambesa Girma", role = "STUDENT", userType = "student", studentId = "10001")
        )
        val repo = buildMockRepository(sessionManager) { req ->
            val path = req.url.encodedPath
            when {
                path.endsWith("/student/me") -> okJson(
                    req,
                    """{"student":{"studentId":"10001","fullName":"Ambesa Girma","belt":"White Belt","status":"active"},"monthlyFee":200,"paymentSubmissions":[]}"""
                )
                path.endsWith("/calendar/ethiopian") -> okJson(
                    req,
                    """{"ethiopianDate":{"formattedDate":"Hidar 15, 2019 E.C.","month":3,"monthName":"Hidar","year":2019,"day":15}}"""
                )
                path.endsWith("/student/payment-recipient") || path.endsWith("/student/beneficiary-lookup") ->
                    jsonError(req, 404, """{"success":false,"error":"Endpoint not found"}""")
                path.endsWith("/students/10002") -> okJson(
                    req,
                    """{"student":{"studentId":"10002","fullName":"Dawit Bekele","belt":"Yellow Belt","status":"active"}}"""
                )
                else -> okJson(req, """{}""")
            }
        }

        val vm = StudentPortalViewModel(repo, sessionManager)
        awaitCondition("portal loaded") { !vm.uiState.value.isLoading }

        // 1. Searching own ID 10001 verifies locally and displays name
        vm.onRecipientModeChange(PaymentRecipientMode.ANOTHER_STUDENT)
        vm.onBeneficiaryIdInputChange("10001")
        vm.lookupBeneficiaryStudent()
        assertEquals("Ambesa Girma", vm.uiState.value.paymentForm.verifiedBeneficiary?.fullName)

        // 2. Searching peer ID 10002 falls back from 404 /student/beneficiary-lookup to /students/10002
        vm.onBeneficiaryIdInputChange("10002")
        vm.lookupBeneficiaryStudent()
        awaitCondition("peer 10002 verified") { vm.uiState.value.paymentForm.verifiedBeneficiary?.studentId == "10002" }
        assertEquals("Dawit Bekele", vm.uiState.value.paymentForm.verifiedBeneficiary?.fullName)
    }

    @Test
    fun `live announcement banner appears on student header for 5 minutes and hides after expiry or dismissal`() = runTest {
        val baseEpochMs = 1_795_000_000_000L
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val freshTimestampIso = fmt.format(Date(baseEpochMs))
        var simulatedNowMs = baseEpochMs + 120_000L // +2 minutes -> 3:00 remaining in 5-minute window

        val storage = UpgradeTestTokenStorage()
        val sessionManager = SessionManager(storage)
        sessionManager.onLoginSuccess(
            AdminSession(token = "stu-jwt", email = "BTA-101", displayName = "Abebe Bikila", role = "STUDENT", userType = "student", studentId = "BTA-101")
        )

        val repo = buildMockRepository(sessionManager) { req ->
            val path = req.url.encodedPath
            when {
                path.endsWith("/student/me") -> okJson(
                    req,
                    """{"student":{"studentId":"BTA-101","fullName":"Abebe Bikila","belt":"Green Belt","status":"active"}}"""
                )
                path.endsWith("/student/notifications") -> okJson(
                    req,
                    """
                    {
                      "notifications": [
                        {
                          "id": "ann-live-1",
                          "title": "Belt Grading Seminar Today",
                          "message": "Bring full dobok and belt at 5:00 PM.",
                          "category": "important",
                          "isRead": false,
                          "timestamp": "$freshTimestampIso"
                        }
                      ]
                    }
                    """.trimIndent()
                )
                else -> okJson(req, """{}""")
            }
        }

        val vm = StudentPortalViewModel(repo, sessionManager, currentTimeProvider = { simulatedNowMs })
        awaitCondition("portal & announcements loaded") { !vm.uiState.value.isLoading && vm.uiState.value.notifications.isNotEmpty() }

        val activeAtTwoMin = vm.uiState.value.activeHeaderAnnouncement()
        assertNotNull(activeAtTwoMin)
        assertEquals("ann-live-1", activeAtTwoMin!!.id)
        assertEquals(180L, activeAtTwoMin.remainingSeconds)
        assertEquals("3:00", AnnouncementTimeUtils.formatRemainingBannerTime(activeAtTwoMin.remainingSeconds))

        composeTestRule.setContent {
            val state by vm.uiState.collectAsStateWithLifecycle()
            val banner = state.activeHeaderAnnouncement()
            BirukTaekwondoTheme {
                Column {
                    if (banner != null) {
                        LiveAnnouncementHeaderBanner(
                            banner = banner,
                            onOpen = {},
                            onDismiss = { vm.dismissHeaderAnnouncement(banner.id) }
                        )
                    }
                    StudentAnnouncementsScreen(viewModel = vm, onBack = null)
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("live_announcement_header_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("live_announcement_countdown", useUnmergedTree = true).assertTextContains("3:00 left")
        composeTestRule.onNodeWithTag("announcement_card_ann-live-1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("announcement_live_badge_ann-live-1", useUnmergedTree = true).assertTextContains("NEW • 3:00")

        // Advance past 5 minutes (+301s): banner must auto-expire while card remains in Announcements screen
        simulatedNowMs = baseEpochMs + 301_000L
        vm.updateClock(simulatedNowMs)
        composeTestRule.waitForIdle()

        assertNull(vm.uiState.value.activeHeaderAnnouncement())
        composeTestRule.onAllNodesWithTag("live_announcement_header_banner").assertCountEquals(0)
        composeTestRule.onNodeWithTag("announcement_card_ann-live-1").assertIsDisplayed()

        // Rewind into window and verify manual dismiss removes header banner immediately
        simulatedNowMs = baseEpochMs + 150_000L
        vm.updateClock(simulatedNowMs)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("live_announcement_header_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dismiss_live_announcement_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithTag("live_announcement_header_banner").assertCountEquals(0)
    }

    @Test
    fun `online exam window, belt eligibility, admin edit or delete question, and close-time result gate behave cleanly`() = runTest {
        val now = 1_800_000_000_000L
        val pastIso = "2020-01-01T10:00:00Z"
        val futureStartIso = "2099-01-01T10:00:00Z"
        val futureCloseIso = "2099-01-02T10:00:00Z"

        val upcomingExam = OnlineExam(id = "e1", title = "Future", targetBelt = "Blue Belt", startAt = futureStartIso, closeAt = futureCloseIso)
        val closedExam = OnlineExam(id = "e2", title = "Closed", targetBelt = "All Belts", startAt = pastIso, closeAt = "2021-01-01T10:00:00Z")
        val openExam = OnlineExam(id = "e3", title = "Open", targetBelt = "Green Belt", startAt = pastIso, closeAt = futureCloseIso)

        assertEquals(OnlineExamStatus.UPCOMING, upcomingExam.effectiveStatus(now))
        assertEquals(OnlineExamStatus.CLOSED, closedExam.effectiveStatus(now))
        assertEquals(OnlineExamStatus.AVAILABLE, openExam.effectiveStatus(now))
        assertFalse(openExam.hasClosed(now))
        assertTrue(closedExam.hasClosed(now))
        assertTrue(openExam.isBeltMatch("Green Belt"))
        assertFalse(openExam.isBeltMatch("Yellow Belt"))
        assertTrue(closedExam.isBeltMatch("Yellow Belt"))

        // Student parser includes email and trainingGroup; question bank parser decodes MCQ/TF
        val studentParsed = JsonParsers.parseSingleStudent(
            """{"student":{"studentId":"10245","fullName":"Liya Tadesse","phone":"0911223344","email":"liya@academy.et","trainingGroup":"Evening Seniors","belt":"Green Belt","status":"active"}}"""
        )
        assertEquals("liya@academy.et", studentParsed.email)
        assertEquals("Evening Seniors", studentParsed.trainingGroup)

        val qsParsed = EnterpriseJsonParsers.parseAdminExamQuestions(
            """{"questions":[{"id":"q-1","orderIndex":1,"questionText":"Kibon 1 count?","type":"MCQ","options":["16","20","24","28"],"marks":5}]}"""
        )
        assertEquals(1, qsParsed.size)
        assertEquals(4, qsParsed.first().options.size)

        val storage = UpgradeTestTokenStorage()
        val sessionManager = SessionManager(storage)
        sessionManager.onLoginSuccess(AdminSession(token = "adm-jwt", email = "admin@biruk.org", displayName = "Biruk", role = "ADMIN"))

        var patchedTitle = ""
        var deletedQuestionId = ""
        val repo = buildMockRepository(sessionManager) { req ->
            val path = req.url.encodedPath
            when {
                req.method == "GET" && path.endsWith("/admin/exams") -> okJson(
                    req,
                    """{"exams":[{"id":"ex-open","title":"Open Belt Exam","category":"Belt Theory","targetBelt":"Green Belt","startAt":"$pastIso","closeAt":"$futureCloseIso","durationMinutes":30,"totalQuestions":2,"totalMarks":100,"passingMarks":60,"isPublished":true}]}"""
                )
                req.method == "PATCH" && path.endsWith("/admin/exams/ex-open") -> {
                    patchedTitle = "Open Belt Exam Updated"
                    okJson(
                        req,
                        """{"exam":{"id":"ex-open","title":"Open Belt Exam Updated","category":"Belt Theory","targetBelt":"Green Belt","startAt":"$pastIso","closeAt":"$futureCloseIso","durationMinutes":45,"totalQuestions":2,"totalMarks":100,"passingMarks":60,"isPublished":true}}"""
                    )
                }
                req.method == "GET" && path.endsWith("/admin/exams/ex-open/questions") -> okJson(
                    req,
                    """{"questions":[{"id":"q-del-1","orderIndex":1,"questionText":"Stance?","type":"MCQ","options":["A","B","C","D"],"marks":5},{"id":"q-keep-2","orderIndex":2,"questionText":"Tenet?","type":"TRUE_FALSE","options":["True","False"],"marks":5}]}"""
                )
                req.method == "DELETE" && path.endsWith("/admin/exams/ex-open/questions/q-del-1") -> {
                    deletedQuestionId = "q-del-1"
                    okJson(req, """{"success":true}""")
                }
                path.endsWith("/attempts") -> okJson(
                    req,
                    """{"attempts":[{"attemptId":"att-open-1","examId":"ex-open","studentId":"10245","studentName":"Liya Tadesse","status":"submitted","autoScore":85,"totalMarks":100,"passingMarks":60,"published":false}]}"""
                )
                else -> okJson(req, """{}""")
            }
        }

        val adminVm = AdminExamsViewModel(repo, RolePermissions.forRole(AcademyRole.ADMIN))
        awaitCondition("admin open exam loaded") { adminVm.uiState.value.exams.isNotEmpty() && adminVm.uiState.value.attempts.isNotEmpty() }

        // Cannot publish result before closeAt
        val openAttempt = adminVm.uiState.value.attempts.first()
        adminVm.gradeAndPublishAttempt(openAttempt, "90", "Good")
        assertTrue(adminVm.uiState.value.errorMessage?.contains("after the exam closes", ignoreCase = true) == true)

        // Cannot add > 6 MCQ options
        adminVm.addQuestion("ex-open", "Too many options?", QuestionType.MCQ, "1,2,3,4,5,6,7", "1", 5)
        assertTrue(adminVm.uiState.value.errorMessage?.contains("2 to 6", ignoreCase = true) == true)

        // Update exam works
        adminVm.updateExam("ex-open", AdminExamDraft("Open Belt Exam Updated", "Belt Theory", "Green Belt", "Updated", pastIso, futureCloseIso, 45, 100, 60, true))
        awaitCondition("exam updated") { patchedTitle.isNotBlank() && adminVm.uiState.value.exams.first().title == "Open Belt Exam Updated" }

        // Load and delete question updates state cleanly
        adminVm.loadExamQuestions("ex-open")
        awaitCondition("questions loaded") { adminVm.uiState.value.editingExamQuestions.size == 2 }
        adminVm.deleteExamQuestion("ex-open", "q-del-1")
        awaitCondition("question deleted") { deletedQuestionId == "q-del-1" && adminVm.uiState.value.editingExamQuestions.size == 1 }
    }

    @Test
    fun `admin student profile viewmodel loads filtered payment history for selected student`() = runTest {
        val storage = UpgradeTestTokenStorage()
        val sessionManager = SessionManager(storage)
        sessionManager.onLoginSuccess(AdminSession(token = "adm-jwt", email = "admin@biruk.org", displayName = "Biruk", role = "ADMIN"))

        val repo = buildMockRepository(sessionManager) { req ->
            val path = req.url.encodedPath
            when {
                path.endsWith("/students/10245") -> okJson(
                    req,
                    """{"student":{"studentId":"10245","fullName":"Liya Tadesse","phone":"0911223344","email":"liya@academy.et","trainingGroup":"Senior Class","belt":"Blue Belt","status":"active"}}"""
                )
                path.endsWith("/admin/payment-submissions") -> okJson(
                    req,
                    """
                    {
                      "submissions": [
                        {"id":"p1","studentId":"10245","beneficiaryStudentId":"10245","amount":1200,"billingPeriodLabel":"Hidar 2019 E.C.","status":"approved"},
                        {"id":"p2","studentId":"99999","beneficiaryStudentId":"99999","amount":1200,"billingPeriodLabel":"Hidar 2019 E.C.","status":"pending"}
                      ]
                    }
                    """.trimIndent()
                )
                else -> okJson(req, """{}""")
            }
        }

        val vm = StudentProfileViewModel("10245", repo, RolePermissions.forRole(AcademyRole.ADMIN))
        awaitCondition("student & payment history loaded") { vm.uiState.value.student != null && !vm.uiState.value.isLoadingRecords && vm.uiState.value.paymentHistory.isNotEmpty() }

        assertEquals("Senior Class", vm.uiState.value.student?.trainingGroup)
        assertEquals(1, vm.uiState.value.paymentHistory.size)
        assertEquals("p1", vm.uiState.value.paymentHistory.first().id)
    }

    @Test
    fun `register and profile viewmodels enforce strict ISO date, name length, and trim inputs`() = runTest {
        val storage = UpgradeTestTokenStorage()
        val sessionManager = SessionManager(storage)
        sessionManager.onLoginSuccess(AdminSession(token = "adm-jwt", email = "admin@biruk.org", displayName = "Biruk", role = "ADMIN"))

        var submittedRegisterBody = ""
        var patchedProfileBody = ""
        val repo = buildMockRepository(sessionManager) { req ->
            val path = req.url.encodedPath
            when {
                req.method == "POST" && path.endsWith("/students") -> {
                    val buf = okio.Buffer()
                    req.body?.writeTo(buf)
                    submittedRegisterBody = buf.readUtf8()
                    okJson(req, """{"student":{"studentId":"BTA-505","fullName":"Abel Tesfaye","phone":"0911000011","dateOfBirth":"2008-05-14","gender":"MALE","status":"active"}}""")
                }
                req.method == "GET" && path.endsWith("/students/BTA-505") -> okJson(
                    req,
                    """{"student":{"studentId":"BTA-505","fullName":"Abel Tesfaye","phone":"0911000011","dateOfBirth":"2008-05-14","gender":"MALE","belt":"Yellow Belt","status":"active"}}"""
                )
                req.method == "PATCH" && path.endsWith("/students/BTA-505") -> {
                    val buf = okio.Buffer()
                    req.body?.writeTo(buf)
                    patchedProfileBody = buf.readUtf8()
                    okJson(req, """{"student":{"studentId":"BTA-505","fullName":"Abel T. Bekele","phone":"0911000011","dateOfBirth":"2008-05-14","gender":"MALE","belt":"Green Belt","status":"active"}}""")
                }
                else -> okJson(req, """{}""")
            }
        }

        val registerVm = RegisterStudentViewModel(repo, RolePermissions.forRole(AcademyRole.ADMIN))
        registerVm.onFullNameChange("  Abel Tesfaye  ")
        registerVm.onPhoneChange(" 0911000011 ")
        registerVm.onEmergencyContactChange(" Marta ")
        registerVm.onEmergencyPhoneChange(" 0911222333 ")

        // Invalid leap/non-existent calendar date must be rejected
        registerVm.onDateOfBirthChange("2008-02-30")
        registerVm.submit()
        assertEquals("Enter a valid date of birth (YYYY-MM-DD).", registerVm.uiState.value.errorMessage)
        assertEquals("", submittedRegisterBody)

        // Wrong format must be rejected
        registerVm.onDateOfBirthChange("14/05/2008")
        registerVm.submit()
        assertEquals("Enter a valid date of birth (YYYY-MM-DD).", registerVm.uiState.value.errorMessage)
        assertEquals("", submittedRegisterBody)

        // Valid DOB submits trimmed fields
        registerVm.onDateOfBirthChange(" 2008-05-14 ")
        registerVm.submit()
        awaitCondition("student registered") { registerVm.uiState.value.registeredStudent != null }
        assertTrue(submittedRegisterBody.contains("\"fullName\":\"Abel Tesfaye\""))
        assertTrue(submittedRegisterBody.contains("\"phone\":\"0911000011\""))
        assertTrue(submittedRegisterBody.contains("\"dateOfBirth\":\"2008-05-14\""))

        // Profile editing validation & trimming
        val profileVm = StudentProfileViewModel("BTA-505", repo, RolePermissions.forRole(AcademyRole.ADMIN))
        awaitCondition("profile loaded") { profileVm.uiState.value.student != null }
        profileVm.startEditing()

        profileVm.updateDraft { it.copy(fullName = "A") }
        profileVm.saveChanges()
        assertEquals("Student name must be 2–100 characters.", profileVm.uiState.value.errorMessage)

        profileVm.updateDraft { it.copy(fullName = "  Abel T. Bekele  ", dateOfBirth = "2008-02-30") }
        profileVm.saveChanges()
        assertEquals("Enter a valid date of birth (YYYY-MM-DD).", profileVm.uiState.value.errorMessage)

        profileVm.updateDraft { it.copy(dateOfBirth = "2008-05-14", belt = " Green Belt ") }
        profileVm.saveChanges()
        awaitCondition("profile saved") { patchedProfileBody.isNotBlank() && !profileVm.uiState.value.isEditing }
        assertTrue(patchedProfileBody.contains("\"name\":\"Abel T. Bekele\""))
        assertTrue(patchedProfileBody.contains("\"currentBelt\":\"Green Belt\""))
    }

    @Test
    fun `admin exams viewmodel validates MCQ answer membership and normalizes TRUE_FALSE casing`() = runTest {
        val storage = UpgradeTestTokenStorage()
        val sessionManager = SessionManager(storage)
        sessionManager.onLoginSuccess(AdminSession(token = "adm-jwt", email = "admin@biruk.org", displayName = "Biruk", role = "ADMIN"))

        val postedBodies = mutableListOf<String>()
        val repo = buildMockRepository(sessionManager) { req ->
            val path = req.url.encodedPath
            when {
                req.method == "GET" && path.endsWith("/admin/exams") -> okJson(
                    req,
                    """{"exams":[{"id":"ex-1","title":"Belt Quiz","category":"Theory","targetBelt":"Green Belt","startAt":"2020-01-01T10:00:00Z","closeAt":"2099-01-01T10:00:00Z","durationMinutes":20,"totalQuestions":0,"totalMarks":10,"passingMarks":5,"isPublished":false}]}"""
                )
                req.method == "POST" && path.endsWith("/admin/exams/ex-1/questions") -> {
                    val buf = okio.Buffer()
                    req.body?.writeTo(buf)
                    postedBodies.add(buf.readUtf8())
                    okJson(req, """{"question":{"id":"q-new","orderIndex":1,"questionText":"Sample","type":"MCQ","options":["Chon-Ji","Dan-Gun"],"marks":5}}""")
                }
                else -> okJson(req, """{}""")
            }
        }

        val vm = AdminExamsViewModel(repo, RolePermissions.forRole(AcademyRole.ADMIN))
        awaitCondition("exams loaded") { vm.uiState.value.exams.isNotEmpty() }

        // MCQ answer not in options -> error
        vm.addQuestion("ex-1", "First pattern?", QuestionType.MCQ, "Chon-Ji, Dan-Gun", "Won-Hyo", 5)
        assertTrue(vm.uiState.value.errorMessage?.contains("match one of the provided options", ignoreCase = true) == true)
        assertEquals(0, postedBodies.size)

        // MCQ answer matching case-insensitively -> normalized to option exact casing
        vm.addQuestion("ex-1", "First pattern?", QuestionType.MCQ, "Chon-Ji, Dan-Gun", "chon-ji", 5)
        awaitCondition("mcq added") { postedBodies.size == 1 }
        assertTrue(postedBodies[0].contains("\"correctAnswer\":\"Chon-Ji\""))

        // TRUE_FALSE invalid answer -> error
        vm.addQuestion("ex-1", "Courtesy is a tenet.", QuestionType.TRUE_FALSE, "", "Maybe", 5)
        assertTrue(vm.uiState.value.errorMessage?.contains("True or False", ignoreCase = true) == true)
        assertEquals(1, postedBodies.size)

        // TRUE_FALSE lowercase -> normalized to True
        vm.addQuestion("ex-1", "Courtesy is a tenet.", QuestionType.TRUE_FALSE, "", "true", 5)
        awaitCondition("tf added") { postedBodies.size == 2 }
        assertTrue(postedBodies[1].contains("\"correctAnswer\":\"True\""))
    }

    @Test
    fun `pay for another student covers all 10 lookup, validation, auth, network, inactive, and attribution cases`() = runTest {
        val storage = UpgradeTestTokenStorage()
        val sessionManager = SessionManager(storage)
        sessionManager.onLoginSuccess(
            AdminSession(
                token = "firebase-payer-jwt",
                email = "20001",
                displayName = "Abebe Bikila",
                role = "STUDENT",
                userType = "student",
                studentId = "20001"
            )
        )

        var simulateNetworkFailure = false
        var simulateUnauthorized = false
        var simulateUnupdatedBackend = false
        val capturedAuthHeaders = mutableListOf<String>()
        val capturedSubmitBodies = mutableListOf<String>()

        val repo = buildMockRepository(sessionManager) { req ->
            val path = req.url.encodedPath
            if (path.contains("payment-recipient") || path.contains("beneficiary-lookup") || path.contains("students")) {
                capturedAuthHeaders.add(req.header("Authorization").orEmpty())
                if (simulateNetworkFailure) {
                    throw java.io.IOException("Simulated network drop")
                }
                if (simulateUnauthorized) {
                    return@buildMockRepository jsonError(req, 401, """{"success":false,"error":"Authentication token required"}""")
                }
                if (simulateUnupdatedBackend) {
                    return@buildMockRepository if (path.contains("students")) {
                        jsonError(req, 401, """{"success":false,"error":"Authentication token required"}""")
                    } else {
                        jsonError(req, 404, """{"success":false,"error":"Endpoint not found"}""")
                    }
                }
            }

            when {
                path.endsWith("/student/me") -> okJson(
                    req,
                    """{"student":{"studentId":"20001","fullName":"Abebe Bikila","belt":"Green Belt","status":"active"},"monthlyFee":200,"currentBillingPeriod":"Hidar 2019 E.C.","paymentSubmissions":[]}"""
                )
                path.endsWith("/calendar/ethiopian") -> okJson(
                    req,
                    """{"ethiopianDate":{"formattedDate":"Hidar 15, 2019 E.C.","month":3,"monthName":"Hidar","year":2019,"day":15}}"""
                )
                path.endsWith("/student/payment-recipient") -> {
                    when (val qId = req.url.queryParameter("studentId").orEmpty()) {
                        "10001" -> okJson(
                            req,
                            """
                            {
                              "success": true,
                              "recipient": {
                                "studentId": "10001",
                                "fullName": "Ambesa Girma",
                                "belt": "White Belt",
                                "status": "active",
                                "isActive": true,
                                "ethiopianMonth": 3,
                                "ethiopianYear": 2019,
                                "currentBillingPeriod": "Hidar 2019 E.C.",
                                "monthlyFee": 200,
                                "currency": "ETB",
                                "billingStatus": "UNPAID",
                                "eligibleForPayment": true
                              }
                            }
                            """.trimIndent()
                        )
                        "10002" -> okJson(
                            req,
                            """
                            {
                              "success": true,
                              "recipient": {
                                "studentId": "10002",
                                "fullName": "Dawit Bekele",
                                "belt": "Yellow Belt",
                                "status": "active",
                                "isActive": true,
                                "ethiopianMonth": 3,
                                "ethiopianYear": 2019,
                                "currentBillingPeriod": "Hidar 2019 E.C.",
                                "monthlyFee": 250,
                                "currency": "ETB",
                                "billingStatus": "UNPAID",
                                "eligibleForPayment": true
                              }
                            }
                            """.trimIndent()
                        )
                        "10009" -> jsonError(
                            req,
                            422,
                            """{"success":false,"code":"INACTIVE_STUDENT","error":"Student Sara Tadesse (10009) is inactive and cannot receive fee payments."}"""
                        )
                        else -> jsonError(
                            req,
                            404,
                            """{"success":false,"error":"No student found with ID $qId."}"""
                        )
                    }
                }
                path.endsWith("/student/payment-evidence") -> {
                    val buf = okio.Buffer()
                    req.body?.writeTo(buf)
                    val rawBody = buf.readUtf8()
                    capturedSubmitBodies.add(rawBody)
                    okJson(
                        req,
                        """
                        {
                          "success": true,
                          "submission": {
                            "id": "pay-10001-3",
                            "studentId": "10001",
                            "studentName": "Ambesa Girma",
                            "payerStudentId": "20001",
                            "payerName": "Abebe Bikila",
                            "beneficiaryStudentId": "10001",
                            "beneficiaryName": "Ambesa Girma",
                            "isThirdPartyPayment": true,
                            "amount": 200,
                            "bankReference": "FT-10001-OK",
                            "ethiopianMonth": 3,
                            "ethiopianYear": 2019,
                            "billingPeriodLabel": "Hidar 2019 E.C.",
                            "status": "pending"
                          }
                        }
                        """.trimIndent()
                    )
                }
                else -> okJson(req, """{}""")
            }
        }

        val vm = StudentPortalViewModel(repo, sessionManager)
        awaitCondition("portal ready") { !vm.uiState.value.isLoading }

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                SubmitPaymentEvidenceScreen(viewModel = vm, onBack = {}, onNavigateToHistory = {})
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("recipient_mode_other").performClick()
        composeTestRule.waitForIdle()

        // Case 5: Empty ID
        vm.onBeneficiaryIdInputChange("   ")
        composeTestRule.onNodeWithTag("verify_beneficiary_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals("Enter a Student ID to verify.", vm.uiState.value.paymentForm.beneficiaryLookupError)
        assertNull(vm.uiState.value.paymentForm.verifiedBeneficiary)
        composeTestRule.onNodeWithTag("confirm_i_have_paid_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("submit_payment_evidence_button").assertDoesNotExist()

        // Case 6: Invalid ID format
        vm.onBeneficiaryIdInputChange("10001!!")
        vm.lookupBeneficiaryStudent()
        assertTrue(vm.uiState.value.paymentForm.beneficiaryLookupError?.contains("Invalid Student ID format") == true)
        assertNull(vm.uiState.value.paymentForm.verifiedBeneficiary)

        // Case 3: Nonexistent ID (99999)
        vm.onBeneficiaryIdInputChange("99999")
        vm.lookupBeneficiaryStudent()
        awaitCondition("nonexistent error shown") {
            vm.uiState.value.paymentForm.beneficiaryLookupError?.contains("99999") == true
        }
        assertNull(vm.uiState.value.paymentForm.verifiedBeneficiary)

        // Case 4: Inactive student (10009)
        vm.onBeneficiaryIdInputChange("10009")
        vm.lookupBeneficiaryStudent()
        awaitCondition("inactive student rejected") {
            vm.uiState.value.paymentForm.beneficiaryLookupError?.contains("inactive", ignoreCase = true) == true
        }
        assertNull(vm.uiState.value.paymentForm.verifiedBeneficiary)
        composeTestRule.onNodeWithTag("confirm_i_have_paid_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("submit_payment_evidence_button").assertDoesNotExist()

        // Case 7: Network failure
        simulateNetworkFailure = true
        vm.onBeneficiaryIdInputChange("10001")
        vm.lookupBeneficiaryStudent()
        awaitCondition("network failure surfaced") {
            !vm.uiState.value.paymentForm.isLookingUpBeneficiary &&
                vm.uiState.value.paymentForm.beneficiaryLookupError != null
        }
        assertFalse(vm.uiState.value.paymentForm.beneficiaryLookupError!!.contains("directory route"))
        simulateNetworkFailure = false

        // Case 8: Unauthorized request (401 on dedicated route itself)
        simulateUnauthorized = true
        vm.onBeneficiaryIdInputChange("10001")
        vm.lookupBeneficiaryStudent()
        awaitCondition("401 unauthorized surfaced") {
            vm.uiState.value.paymentForm.beneficiaryLookupError == "Authentication required. Please sign in again."
        }
        simulateUnauthorized = false

        // Case 8b: Un-updated Worker (404 Endpoint not found on student lookup + 401 on admin /students fallback)
        simulateUnupdatedBackend = true
        vm.onBeneficiaryIdInputChange("10003")
        vm.lookupBeneficiaryStudent()
        awaitCondition("unupdated backend surfaced without false re-auth") {
            !vm.uiState.value.paymentForm.isLookingUpBeneficiary &&
                vm.uiState.value.paymentForm.beneficiaryLookupError != null
        }
        val unupdatedErr = vm.uiState.value.paymentForm.beneficiaryLookupError!!
        assertFalse(unupdatedErr.contains("Authentication required"))
        assertFalse(unupdatedErr.contains("directory route"))
        assertTrue(unupdatedErr.contains("backend", ignoreCase = true) || unupdatedErr.contains("server", ignoreCase = true))
        simulateUnupdatedBackend = false

        // Case 2: Another valid ID (10002) with custom fee 250 ETB
        vm.onBeneficiaryIdInputChange("10002")
        vm.lookupBeneficiaryStudent()
        awaitCondition("10002 verified") { vm.uiState.value.paymentForm.verifiedBeneficiary?.studentId == "10002" }
        assertEquals("Dawit Bekele", vm.uiState.value.paymentForm.verifiedBeneficiary?.fullName)
        assertEquals("250", vm.uiState.value.paymentForm.amountInput)

        // Case 1: Existing ID 10001 verified -> shows name + UNPAID status + account -> confirm "I Have Paid" -> upload receipt & submit
        vm.onBeneficiaryIdInputChange("10001")
        composeTestRule.onNodeWithTag("verify_beneficiary_button").performScrollTo().performClick()
        awaitCondition("10001 verified") { vm.uiState.value.paymentForm.verifiedBeneficiary?.studentId == "10001" }
        assertEquals("Ambesa Girma", vm.uiState.value.paymentForm.verifiedBeneficiary?.fullName)
        assertEquals("200", vm.uiState.value.paymentForm.amountInput)
        assertTrue(capturedAuthHeaders.any { it == "Bearer firebase-payer-jwt" })
        composeTestRule.onNodeWithTag("beneficiary_verified_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("beneficiary_paid_status_badge", useUnmergedTree = true).assertTextContains("UNPAID")
        composeTestRule.onNodeWithTag("academy_bank_transfer_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_i_have_paid_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("payment_proof_dialog").assertIsDisplayed()

        // Cases 9 & 10: Submit payment for 10001 and verify recipient attribution + PENDING status
        vm.onEvidenceFileSelected("receipt_10001.jpg", "image/jpeg", byteArrayOf(10, 20, 30))
        vm.onBankReferenceChange("FT-10001-OK")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("confirm_payment_submit_button").performClick()
        awaitCondition("payment submitted for 10001") { vm.uiState.value.paymentForm.submitSuccess != null }

        assertTrue(vm.uiState.value.paymentForm.submitSuccess!!.contains("Ambesa Girma (10001)"))
        assertTrue(vm.uiState.value.paymentForm.submitSuccess!!.contains("PENDING"))

        val submittedPayload = capturedSubmitBodies.last()
        assertTrue(submittedPayload.contains("name=\"payerStudentId\"") && submittedPayload.contains("20001"))
        assertTrue(submittedPayload.contains("name=\"beneficiaryStudentId\"") && submittedPayload.contains("10001"))
        assertTrue(submittedPayload.contains("name=\"recipientStudentId\"") && submittedPayload.contains("10001"))
        assertTrue(submittedPayload.contains("name=\"isThirdPartyPayment\"") && submittedPayload.contains("true"))
    }

    private fun buildMockRepository(
        sessionManager: SessionManager,
        handler: (Request) -> Response
    ): BirukAcademyRepository {
        val okHttp = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(sessionManager))
            .addInterceptor(Interceptor { chain -> handler(chain.request()) })
            .build()
        val api = retrofit2.Retrofit.Builder()
            .baseUrl(ApiConfig.BASE_URL)
            .client(okHttp)
            .build()
            .create(BirukApiService::class.java)
        return BirukAcademyRepository(api, sessionManager)
    }

    private fun okJson(req: Request, body: String): Response {
        return Response.Builder()
            .request(req)
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body(body.toResponseBody("application/json".toMediaType()))
            .build()
    }

    private fun jsonError(req: Request, code: Int, body: String): Response {
        return Response.Builder()
            .request(req)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("Error")
            .body(body.toResponseBody("application/json".toMediaType()))
            .build()
    }
}

private class UpgradeTestTokenStorage : TokenStorage {
    private var saved: AdminSession? = null
    private val calFlow = MutableStateFlow(true)
    private var bankConfig: com.example.core.network.AcademyBankAccountRequest? = null
    override suspend fun saveSession(session: AdminSession) { saved = session }
    override suspend fun loadSession(): AdminSession? = saved
    override suspend fun clearSession() { saved = null }
    override fun observeEthiopianCalendarEnabled(): Flow<Boolean> = calFlow
    override suspend fun setEthiopianCalendarEnabled(enabled: Boolean) { calFlow.value = enabled }
    override suspend fun saveAcademyBankConfig(config: com.example.core.network.AcademyBankAccountRequest) { bankConfig = config }
    override suspend fun loadAcademyBankConfig(): com.example.core.network.AcademyBankAccountRequest? = bankConfig
}

private class InMemoryExamDraftStorage : ExamDraftStorage {
    val records = mutableMapOf<String, ExamDraftRecord>()
    override suspend fun saveDraft(studentId: String, examId: String, attemptId: String, answers: Map<String, String>) {
        records["$studentId:$examId"] = ExamDraftRecord(attemptId, examId, answers.toMap(), System.currentTimeMillis())
    }
    override suspend fun loadDraft(studentId: String, examId: String): ExamDraftRecord? = records["$studentId:$examId"]
    override suspend fun clearDraft(studentId: String, examId: String) {
        records.remove("$studentId:$examId")
    }
}
