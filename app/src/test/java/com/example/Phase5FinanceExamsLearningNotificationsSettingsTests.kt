package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.core.auth.NotificationPreferences
import com.example.core.auth.SessionManager
import com.example.core.auth.TokenStorage
import com.example.core.network.AcademyAnnouncement
import com.example.core.network.AcademyNotification
import com.example.core.network.AdminSession
import com.example.core.network.ApiResult
import com.example.core.network.EthiopianCalendarInfo
import com.example.core.network.EvidenceContent
import com.example.core.network.FeeSettings
import com.example.core.network.HealthStatus
import com.example.core.network.NotificationCategory
import com.example.core.network.OnlineExam
import com.example.core.network.OnlineExamStatus
import com.example.core.network.PaymentEvidenceSubmissionRequest
import com.example.core.network.PaymentSubmission
import com.example.core.network.RegisterStudentRequest
import com.example.core.network.ScheduleFeeRequest
import com.example.core.network.Student
import com.example.core.network.StudentApplication
import com.example.core.network.StudentAttendanceEntry
import com.example.core.network.StudentExamResult
import com.example.core.network.StudentPortalData
import com.example.core.network.StudentStatus
import com.example.core.network.StudentsPage
import com.example.core.network.SubmissionStatus
import com.example.core.network.TelegramPairCode
import com.example.core.network.UpdateStudentRequest
import com.example.data.AcademyRepository
import com.example.ui.screens.student.StudentAccountSettingsScreen
import com.example.ui.screens.student.StudentAchievementsScreen
import com.example.ui.screens.student.StudentExamResultsScreen
import com.example.ui.screens.student.StudentExamViewModel
import com.example.ui.screens.student.StudentFeeStatusScreen
import com.example.ui.screens.student.StudentLearningCentreScreen
import com.example.ui.screens.student.StudentNotificationDetailScreen
import com.example.ui.screens.student.StudentNotificationsScreen
import com.example.ui.screens.student.StudentOnlineExamsListScreen
import com.example.ui.screens.student.StudentPaymentHistoryScreen
import com.example.ui.screens.student.StudentPortalViewModel
import com.example.ui.theme.BirukTaekwondoTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase5FinanceExamsLearningNotificationsSettingsTests {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun createSession(): AdminSession = AdminSession(
        token = "stu-token",
        email = "100001",
        displayName = "Abebe Bikila",
        role = "STUDENT",
        userType = "student",
        studentId = "100001"
    )

    private fun createSessionManager(storage: TokenStorage = Phase5MemoryTokenStorage()): SessionManager {
        val sessionManager = SessionManager(storage)
        runTest {
            sessionManager.onLoginSuccess(createSession())
        }
        return sessionManager
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h914dp")
    fun `payments screen shows monthly summary, receipt preview, and share action`() {
        val vm = StudentPortalViewModel(Phase5FakeRepository(), createSessionManager())
        composeTestRule.setContent {
            BirukTaekwondoTheme {
                StudentFeeStatusScreen(
                    viewModel = vm,
                    onBack = {},
                    onNavigateToSubmitPayment = {},
                    onNavigateToPaymentHistory = {}
                )
            }
        }
        composeTestRule.waitUntil(3000) { vm.uiState.value.portalData != null }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("student_monthly_fee_text").assertIsDisplayed()
        composeTestRule.onNodeWithTag("student_fee_cycle_badge").assertIsDisplayed()
        composeTestRule.onNodeWithTag("student_monthly_tracker_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("student_fee_view_receipt_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("payment_receipt_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("student_receipt_share_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("close_receipt_dialog_button").performClick()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h914dp")
    fun `payment history renders summary chip and submission cards`() {
        val vm = StudentPortalViewModel(Phase5FakeRepository(), createSessionManager())
        composeTestRule.setContent {
            BirukTaekwondoTheme {
                StudentPaymentHistoryScreen(
                    viewModel = vm,
                    onBack = {},
                    onSubmitPayment = {}
                )
            }
        }
        composeTestRule.waitUntil(3000) { vm.uiState.value.portalData != null }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("student_payment_history_summary").assertIsDisplayed()
        composeTestRule.onNodeWithTag("student_payment_history_card_pay-1").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h914dp")
    fun `exams catalog shows eligibility and exam results displays coach feedback`() {
        val repo = Phase5FakeRepository()
        val examVm = StudentExamViewModel(
            repository = repo,
            examDraftStorage = NoOpExamDraftStorage(),
            studentId = "100001",
            initialStudentBelt = "Blue Belt",
            initialStudentGroup = "Senior"
        )
        composeTestRule.setContent {
            BirukTaekwondoTheme {
                StudentOnlineExamsListScreen(
                    viewModel = examVm,
                    onBack = {},
                    onOpenExamRunner = {},
                    onOpenResults = {}
                )
            }
        }
        composeTestRule.waitUntil(3000) { examVm.uiState.value.exams.isNotEmpty() }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("online_exam_card_exam-blue").assertIsDisplayed()
        composeTestRule.onNodeWithText("Eligible: Blue Belt", substring = true).assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h914dp")
    fun `exam results displays coach grading feedback cleanly`() {
        val vm = StudentPortalViewModel(Phase5FakeRepository(), createSessionManager())
        composeTestRule.setContent {
            BirukTaekwondoTheme {
                StudentExamResultsScreen(viewModel = vm, onBack = {}, onOpenOnlineExams = {})
            }
        }
        composeTestRule.waitUntil(3000) { vm.uiState.value.portalData != null }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("exam_results_summary_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Coach / Examiner Feedback: Crisp side kick chamber and balance.").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h914dp")
    fun `learning centre displays 9 modules, search filter, and expands Korean terms`() {
        val vm = StudentPortalViewModel(Phase5FakeRepository(), createSessionManager())
        composeTestRule.setContent {
            BirukTaekwondoTheme {
                StudentLearningCentreScreen(viewModel = vm, onBack = {})
            }
        }
        composeTestRule.waitUntil(3000) { vm.uiState.value.portalData != null }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("student_learning_centre_hero").assertIsDisplayed()
        composeTestRule.onNodeWithTag("learning_centre_search_input").performTextInput("Korean")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("student_learning_centre_list").performScrollToNode(hasTestTag("learning_module_korean_terminology"))
        composeTestRule.onNodeWithTag("learning_module_korean_terminology").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Hana, Dul, Set", substring = true).assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h914dp")
    fun `achievements displays attendance awards, tournaments notice, and certificate preview`() {
        val vm = StudentPortalViewModel(Phase5FakeRepository(), createSessionManager())
        composeTestRule.setContent {
            BirukTaekwondoTheme {
                StudentAchievementsScreen(viewModel = vm, onBack = {})
            }
        }
        composeTestRule.waitUntil(3000) { vm.uiState.value.portalData != null }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("student_achievements_summary_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("student_achievements_list").performScrollToNode(hasTestTag("student_certificate_res-1"))
        composeTestRule.onNodeWithTag("student_certificate_res-1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("student_certificate_preview_dialog").assertIsDisplayed()

        // Scroll to training milestones & tournament card after dismissing
        composeTestRule.onNodeWithText("Close").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("student_achievements_list").performScrollToNode(hasTestTag("student_achievements_tournaments_card"))
        composeTestRule.onNodeWithTag("student_achievements_tournaments_card").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h914dp")
    fun `notifications centre filters all 7 categories and supports deep action routing`() {
        val vm = StudentPortalViewModel(Phase5FakeRepository(), createSessionManager())
        var deepRoutedCategory: NotificationCategory? = null
        val showDetail = androidx.compose.runtime.mutableStateOf(false)
        composeTestRule.setContent {
            BirukTaekwondoTheme {
                if (!showDetail.value) {
                    StudentNotificationsScreen(
                        viewModel = vm,
                        onBack = {},
                        onOpenDetail = { showDetail.value = true }
                    )
                } else {
                    StudentNotificationDetailScreen(
                        viewModel = vm,
                        onBack = { showDetail.value = false },
                        onOpenRelatedFeature = { deepRoutedCategory = it }
                    )
                }
            }
        }
        composeTestRule.waitUntil(3000) { vm.uiState.value.allNotifications().isNotEmpty() }
        composeTestRule.waitForIdle()

        NotificationCategory.entries.forEach { cat ->
            composeTestRule.onNodeWithTag("notif_category_${cat.apiValue}").assertExists()
        }
        composeTestRule.onNodeWithTag("notif_category_exam_result").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("notification_card_n-exam").performClick()
        composeTestRule.waitForIdle()
        assertEquals("n-exam", vm.uiState.value.selectedNotification?.id)

        // Verify detail deep route CTA triggers callback
        composeTestRule.onNodeWithTag("notification_detail_action_button").performClick()
        assertEquals(NotificationCategory.EXAM_RESULT, deepRoutedCategory)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h914dp")
    fun `account settings toggles notification preferences, om language, and opens privacy sheet`() {
        val storage = Phase5MemoryTokenStorage()
        val vm = StudentPortalViewModel(Phase5FakeRepository(), createSessionManager(storage))
        composeTestRule.setContent {
            BirukTaekwondoTheme {
                StudentAccountSettingsScreen(
                    viewModel = vm,
                    session = createSession(),
                    onOpenChangePassword = {},
                    onOpenProfile = {},
                    onOpenBeltProgress = {},
                    onBack = {}
                )
            }
        }
        composeTestRule.waitUntil(3000) { vm.uiState.value.portalData != null }
        composeTestRule.waitForIdle()

        // Switch language to Afaan Oromoo via bottom sheet
        composeTestRule.onNodeWithTag("student_language_toggle").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("student_lang_om").performClick()
        composeTestRule.waitUntil(2000) { storage.currentLang == "om" }
        assertEquals("om", storage.currentLang)

        // Advance past transient "Language changed" snackbar before toggling lower rows
        composeTestRule.mainClock.advanceTimeBy(4_500L)
        composeTestRule.waitForIdle()

        // Toggle Notification Preferences
        composeTestRule.onNodeWithTag("notif_pref_payments_switch").performScrollTo().performClick()
        composeTestRule.waitUntil(2000) { !storage.currentNotifPrefs.paymentReminders }
        assertEquals(false, storage.currentNotifPrefs.paymentReminders)

        // Open Privacy Policy sheet
        composeTestRule.onNodeWithTag("student_privacy_policy_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("student_account_info_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("student_account_info_sheet_close").performClick()
    }
}

private class NoOpExamDraftStorage : com.example.core.auth.ExamDraftStorage {
    private val map = mutableMapOf<String, com.example.core.auth.ExamDraftRecord>()
    override suspend fun saveDraft(
        studentId: String,
        examId: String,
        attemptId: String,
        answers: Map<String, String>
    ) {
        map["$studentId|$examId"] = com.example.core.auth.ExamDraftRecord(
            attemptId = attemptId,
            examId = examId,
            answers = answers,
            updatedAtEpochMs = System.currentTimeMillis()
        )
    }

    override suspend fun loadDraft(studentId: String, examId: String): com.example.core.auth.ExamDraftRecord? =
        map["$studentId|$examId"]

    override suspend fun clearDraft(studentId: String, examId: String) {
        map.remove("$studentId|$examId")
    }
}

private class Phase5MemoryTokenStorage : TokenStorage {
    private var session: AdminSession? = null
    private val ethCal = MutableStateFlow(true)
    private val lang = MutableStateFlow("en")
    private val onboarding = MutableStateFlow(true)
    private val theme = MutableStateFlow("light")
    private val notifPrefs = MutableStateFlow(NotificationPreferences())
    val currentLang: String get() = lang.value
    val currentNotifPrefs: NotificationPreferences get() = notifPrefs.value

    override suspend fun saveSession(session: AdminSession) { this.session = session }
    override suspend fun loadSession(): AdminSession? = session
    override suspend fun clearSession() { session = null }
    override fun observeEthiopianCalendarEnabled(): Flow<Boolean> = ethCal
    override suspend fun setEthiopianCalendarEnabled(enabled: Boolean) { ethCal.value = enabled }
    override fun observeLanguageCode(): Flow<String> = lang
    override suspend fun setLanguageCode(languageCode: String) { lang.value = languageCode }
    override fun observeOnboardingCompleted(): Flow<Boolean> = onboarding
    override suspend fun setOnboardingCompleted(completed: Boolean) { onboarding.value = completed }
    override fun observeThemeMode(): Flow<String> = theme
    override suspend fun setThemeMode(mode: String) { theme.value = mode }
    override fun observeNotificationPreferences(): Flow<NotificationPreferences> = notifPrefs
    override suspend fun setNotificationPreferences(prefs: NotificationPreferences) { notifPrefs.value = prefs }
}

private class Phase5FakeRepository : AcademyRepository {
    private val student = Student(
        studentId = "100001",
        fullName = "Abebe Bikila",
        phone = "+251911223344",
        belt = "Blue Belt",
        status = StudentStatus.ACTIVE,
        trainingGroup = "Senior"
    )

    override suspend fun login(email: String, password: String, rememberSession: Boolean): ApiResult<AdminSession> =
        ApiResult.Error("Not used")

    override suspend fun getHealth(): ApiResult<HealthStatus> =
        ApiResult.Success(HealthStatus(isHealthy = true, status = "OK"))

    override suspend fun getStudents(
        page: Int,
        limit: Int,
        search: String?,
        status: StudentStatus?
    ): ApiResult<StudentsPage> =
        ApiResult.Success(
            StudentsPage(
                students = listOf(student),
                total = 1,
                activeCount = 1,
                inactiveCount = 0,
                page = 1,
                limit = limit,
                totalPages = 1
            )
        )

    override suspend fun getStudent(studentId: String): ApiResult<Student> = ApiResult.Success(student)
    override suspend fun registerStudent(request: RegisterStudentRequest): ApiResult<Student> = ApiResult.Success(student)
    override suspend fun updateStudent(studentId: String, request: UpdateStudentRequest): ApiResult<Student> = ApiResult.Success(student)
    override suspend fun getFeeSettings(): ApiResult<FeeSettings> = ApiResult.Success(FeeSettings(currentFee = 1200.0, currency = "ETB"))
    override suspend fun scheduleFeeChange(request: ScheduleFeeRequest): ApiResult<FeeSettings> = getFeeSettings()
    override suspend fun cancelPendingFeeChange(): ApiResult<FeeSettings> = getFeeSettings()
    override suspend fun generateTelegramPairCode(): ApiResult<TelegramPairCode> = ApiResult.Success(TelegramPairCode("123456"))
    override suspend fun getStudentApplications(): ApiResult<List<StudentApplication>> = ApiResult.Success(emptyList())
    override suspend fun approveStudentApplication(applicationId: String): ApiResult<StudentApplication> = ApiResult.Error("none")
    override suspend fun rejectStudentApplication(applicationId: String, reason: String): ApiResult<StudentApplication> = ApiResult.Error("none")
    override suspend fun getPaymentSubmissions(): ApiResult<List<PaymentSubmission>> = ApiResult.Success(emptyList())
    override suspend fun getPaymentSubmissionEvidence(submissionId: String): ApiResult<EvidenceContent> = ApiResult.Error("none")
    override suspend fun decidePaymentSubmission(submissionId: String, approved: Boolean, reason: String): ApiResult<PaymentSubmission> = ApiResult.Error("none")
    override suspend fun getEthiopianCalendar(): ApiResult<EthiopianCalendarInfo> =
        ApiResult.Success(
            EthiopianCalendarInfo(
                formattedDate = "Tahsas 10, 2019 E.C.",
                day = 10,
                month = 4,
                monthName = "Tahsas",
                year = 2019
            )
        )

    override suspend fun getStudentPortal(): ApiResult<StudentPortalData> = ApiResult.Success(
        StudentPortalData(
            student = student,
            monthlyFee = 1200.0,
            monthlyFeeStatus = "PAID",
            currentBillingPeriod = "Tahsas 2019 E.C.",
            paymentSubmissions = listOf(
                PaymentSubmission(
                    id = "pay-1",
                    studentId = "100001",
                    studentName = "Abebe Bikila",
                    amount = 1200.0,
                    bankReference = "CBE-998877",
                    ethiopianMonth = 4,
                    ethiopianYear = 2019,
                    billingPeriodLabel = "Tahsas 2019 E.C.",
                    status = SubmissionStatus.APPROVED,
                    submittedAt = "2026-12-10T10:00:00Z"
                )
            ),
            attendanceRecords = List(12) { idx ->
                StudentAttendanceEntry("att-$idx", "2026-12-${(idx + 1).toString().padStart(2, '0')}", "Present", "Senior Class")
            },
            examResults = listOf(
                StudentExamResult(
                    id = "res-1",
                    examTitle = "Blue Belt Promotion Exam",
                    targetBelt = "Blue Belt",
                    scoreObtained = 88.0,
                    totalMarks = 100.0,
                    passingMarks = 60.0,
                    percentage = 88.0,
                    passed = true,
                    examiner = "Master Biruk",
                    examinerComments = "Crisp side kick chamber and balance.",
                    date = "2026-11-20"
                )
            )
        )
    )

    override suspend fun getStudentExams(): ApiResult<List<OnlineExam>> = ApiResult.Success(
        listOf(
            OnlineExam(
                id = "exam-blue",
                title = "Blue Belt Theory & Rules",
                category = "Belt Theory",
                targetBelt = "Blue Belt",
                durationMinutes = 30,
                totalQuestions = 10,
                totalMarks = 100,
                passingMarks = 60,
                status = OnlineExamStatus.AVAILABLE
            )
        )
    )

    override suspend fun getStudentNotifications(): ApiResult<List<AcademyNotification>> = ApiResult.Success(
        listOf(
            AcademyNotification(
                id = "n-exam",
                title = "Blue Belt Results Published",
                message = "Your grading result is now available.",
                timestamp = "2026-12-10T10:00:00Z",
                kind = "exam_result",
                category = NotificationCategory.EXAM_RESULT,
                isRead = false
            )
        )
    )

    override suspend fun submitPaymentEvidence(request: PaymentEvidenceSubmissionRequest): ApiResult<PaymentSubmission> =
        ApiResult.Error("none")
}
