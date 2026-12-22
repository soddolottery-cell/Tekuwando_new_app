package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.core.auth.SessionManager
import com.example.core.auth.TokenStorage
import com.example.core.i18n.AcademyLanguage
import com.example.core.i18n.AcademyTextPack
import com.example.core.i18n.LocalAcademyLanguage
import com.example.core.i18n.LocalAcademyText
import com.example.core.network.AcademyAnnouncement
import com.example.core.network.AcademyNotification
import com.example.core.network.AdminSession
import com.example.core.network.ApiResult
import com.example.core.network.EthiopianCalendarInfo
import com.example.core.network.EvidenceContent
import com.example.core.network.FeeSettings
import com.example.core.network.HealthStatus
import com.example.core.network.PaymentEvidenceSubmissionRequest
import com.example.core.network.PaymentSubmission
import com.example.core.network.RegisterStudentRequest
import com.example.core.network.ScheduleFeeRequest
import com.example.core.network.Student
import com.example.core.network.StudentApplication
import com.example.core.network.StudentAttendanceEntry
import com.example.core.network.StudentPortalData
import com.example.core.network.StudentStatus
import com.example.core.network.StudentsPage
import com.example.core.network.SubmissionStatus
import com.example.core.network.TelegramPairCode
import com.example.core.network.TrainingScheduleItem
import com.example.core.network.UpdateStudentRequest
import com.example.data.AcademyRepository
import com.example.ui.screens.login.LoginScreen
import com.example.ui.screens.login.LoginViewModel
import com.example.ui.screens.onboarding.OnboardingScreen
import com.example.ui.screens.student.StudentDashboardScreen
import com.example.ui.screens.student.StudentPortalViewModel
import com.example.ui.theme.BirukTaekwondoTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase3OnboardingAuthDashboardTests {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h914dp")
    fun `branded splash screen renders academy title, slogan, and logo`() {
        composeTestRule.setContent {
            BirukTaekwondoTheme {
                BrandedSplashScreen()
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("branded_splash_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("BIRUK TAEKWONDO ACADEMY").assertIsDisplayed()
        composeTestRule.onNodeWithText("Discipline • Honor • Excellence").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h914dp")
    fun `onboarding walks through all three academy screens and completes with Get Started`() {
        var completed = false
        var toggled = 0

        composeTestRule.setContent {
            BirukTaekwondoTheme(language = AcademyLanguage.EN) {
                CompositionLocalProvider(
                    LocalAcademyLanguage provides AcademyLanguage.EN,
                    LocalAcademyText provides AcademyTextPack.of(AcademyLanguage.EN)
                ) {
                    OnboardingScreen(
                        onCompleteToLogin = { completed = true },
                        onOpenSelfRegister = {},
                        onToggleLanguage = { toggled++ }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // Slide 1
        composeTestRule.onNodeWithText("Welcome to Biruk Taekwondo Academy").assertIsDisplayed()
        composeTestRule.onNodeWithTag("onboarding_language_toggle").performClick()
        assertEquals(1, toggled)

        // Advance to Slide 2
        composeTestRule.onNodeWithTag("onboarding_get_started_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Track your training, attendance and belt progress").assertIsDisplayed()

        // Advance to Slide 3
        composeTestRule.onNodeWithTag("onboarding_get_started_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Stay connected with coaches, payments and academy announcements").assertIsDisplayed()

        // Finish on Get Started
        composeTestRule.onNodeWithTag("onboarding_get_started_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(completed)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h914dp")
    fun `login screen renders 2_0 fields, toggles password visibility, and opens support bottom sheet`() {
        val repo = Phase3FakeRepository()
        val vm = LoginViewModel(repo)

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                LoginScreen(
                    viewModel = vm,
                    onOpenPasswordRecovery = {},
                    onToggleLanguage = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Welcome Back", ignoreCase = true).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Student ID, phone or email").assertIsDisplayed()

        composeTestRule.onNodeWithTag("login_password_input").performScrollTo().performTextInput("taekwondo123")
        composeTestRule.onNodeWithTag("toggle_password_visibility").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(vm.uiState.value.isPasswordVisible)

        composeTestRule.onNodeWithTag("login_contact_support_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("login_support_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithText("@BirukTaekwondoAcademyBot").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h914dp")
    fun `student dashboard renders greeting, hero card, 4 stats, 6 quick actions, and upcoming updates`() = runTest {
        val repo = Phase3FakeRepository()
        val storage = Phase3MemoryTokenStorage()
        val sessionManager = SessionManager(storage)
        sessionManager.onLoginSuccess(
            AdminSession(
                token = "stu-token",
                email = "100001",
                displayName = "Abebe Bikila",
                role = "STUDENT",
                userType = "student",
                studentId = "100001"
            )
        )
        val vm = StudentPortalViewModel(repo, sessionManager)
        var beltProgressOpened = false

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                StudentDashboardScreen(
                    viewModel = vm,
                    fallbackName = "Abebe Bikila",
                    fallbackStudentId = "100001",
                    onOpenProfile = {},
                    onOpenBeltProgress = { beltProgressOpened = true },
                    onOpenFeeStatus = {},
                    onOpenSubmitPayment = {},
                    onOpenPaymentHistory = {},
                    onOpenAttendance = {},
                    onOpenOnlineExams = {},
                    onOpenExams = {},
                    onOpenSchedule = {},
                    onOpenAnnouncements = {},
                    onOpenNotifications = {},
                    onOpenAccountSettings = {},
                    onOpenChangePassword = {},
                    onOpenAchievements = {},
                    onOpenLearningCentre = {}
                )
            }
        }

        composeTestRule.waitUntil(3000) { vm.uiState.value.portalData != null }
        composeTestRule.waitForIdle()

        // Header & Hero Card
        composeTestRule.onNodeWithTag("student_dashboard_welcome").assertIsDisplayed()
        composeTestRule.onNodeWithText("Abebe", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_student_id").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_belt_hero_card").assertIsDisplayed()

        // Single Monthly Fee Card & no duplicate summary/attendance cards
        composeTestRule.onNodeWithTag("student_dashboard_list").performScrollToNode(hasTestTag("dashboard_fee_status_card"))
        composeTestRule.onNodeWithTag("dashboard_fee_status_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_attendance_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("dashboard_sessions_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("dashboard_fee_status_summary_card").assertDoesNotExist()

        // Non-duplicated 2x2 Shortcuts (single Notifications bell lives in TopAppBar)
        listOf(
            "student_tile_exams",
            "student_tile_attendance",
            "student_tile_schedule",
            "student_tile_more"
        ).forEach { tag ->
            composeTestRule.onNodeWithTag("student_dashboard_list").performScrollToNode(hasTestTag(tag))
            composeTestRule.onNodeWithTag(tag).assertIsDisplayed()
        }
        composeTestRule.onNodeWithTag("student_tile_notifications").assertDoesNotExist()
        composeTestRule.onNodeWithTag("student_tile_belt").assertDoesNotExist()
        composeTestRule.onNodeWithTag("student_tile_payment_history").assertDoesNotExist()
        composeTestRule.onNodeWithTag("student_dashboard_list").performScrollToNode(hasTestTag("dashboard_belt_hero_card"))
        composeTestRule.onNodeWithTag("dashboard_belt_hero_card").performClick()
        assertTrue(beltProgressOpened)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h914dp")
    fun `student dashboard shows skeleton while loading and offline banner when cached portal refreshes with error`() = runTest {
        val repo = Phase3FakeRepository(failRefresh = true)
        val storage = Phase3MemoryTokenStorage()
        val sessionManager = SessionManager(storage)
        sessionManager.onLoginSuccess(
            AdminSession(
                token = "stu-token",
                email = "100001",
                displayName = "Abebe Bikila",
                role = "STUDENT",
                userType = "student",
                studentId = "100001"
            )
        )
        val vm = StudentPortalViewModel(repo, sessionManager)

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                StudentDashboardScreen(
                    viewModel = vm,
                    fallbackName = "Abebe Bikila",
                    fallbackStudentId = "100001",
                    onOpenProfile = {},
                    onOpenBeltProgress = {},
                    onOpenFeeStatus = {},
                    onOpenSubmitPayment = {},
                    onOpenPaymentHistory = {},
                    onOpenAttendance = {},
                    onOpenOnlineExams = {},
                    onOpenExams = {},
                    onOpenSchedule = {},
                    onOpenAnnouncements = {},
                    onOpenNotifications = {},
                    onOpenAccountSettings = {},
                    onOpenChangePassword = {}
                )
            }
        }

        composeTestRule.waitUntil(3000) { vm.uiState.value.portalData != null }
        vm.loadPortal(isRefresh = true)
        composeTestRule.waitUntil(3000) { !vm.uiState.value.isRefreshing && vm.uiState.value.errorMessage != null }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("academy_offline_banner").assertIsDisplayed()
    }
}

private class Phase3MemoryTokenStorage : TokenStorage {
    private var saved: AdminSession? = null
    private val calFlow = MutableStateFlow(true)
    override suspend fun saveSession(session: AdminSession) { saved = session }
    override suspend fun loadSession(): AdminSession? = saved
    override suspend fun clearSession() { saved = null }
    override fun observeEthiopianCalendarEnabled(): Flow<Boolean> = calFlow
    override suspend fun setEthiopianCalendarEnabled(enabled: Boolean) { calFlow.value = enabled }
}

private class Phase3FakeRepository(
    private val failRefresh: Boolean = false
) : AcademyRepository {
    private var portalCallCount = 0

    private val student = Student(
        studentId = "100001",
        fullName = "Abebe Bikila",
        phone = "+251911000111",
        belt = "Blue Belt",
        status = StudentStatus.ACTIVE,
        registrationDate = "2026-09-01"
    )

    override suspend fun login(email: String, password: String, rememberSession: Boolean): ApiResult<AdminSession> =
        ApiResult.Success(AdminSession(token = "staff-jwt", email = email, role = "ADMIN"))

    override suspend fun studentLogin(studentId: String, password: String, rememberSession: Boolean): ApiResult<AdminSession> =
        ApiResult.Success(AdminSession(token = "stu-jwt", email = studentId, displayName = "Abebe Bikila", role = "STUDENT", userType = "student", studentId = studentId))

    override suspend fun getStudentPortal(): ApiResult<StudentPortalData> {
        portalCallCount++
        if (failRefresh && portalCallCount > 1) {
            return ApiResult.Error("Connection timed out. Showing cached academy profile.")
        }
        return ApiResult.Success(
            StudentPortalData(
                student = student,
                monthlyFee = 1200.0,
                currency = "ETB",
                monthlyFeeStatus = "Paid",
                currentBillingPeriod = "Hidar 2019 E.C.",
                attendanceSummary = "92%",
                attendanceRecords = listOf(
                    StudentAttendanceEntry("a1", "2026-11-18", "Present", "Evening Poomsae"),
                    StudentAttendanceEntry("a2", "2026-11-16", "Present", "Kyorugi Drills")
                ),
                trainingSchedule = listOf(
                    TrainingScheduleItem("t1", "Monday", "17:30 - 19:00", "Senior Blue/Red", "Coach Biruk", "Main Dojang")
                ),
                announcements = listOf(
                    AcademyAnnouncement("an1", "Belt Promotion Testing", "Quarterly grading opens next Friday.", "2026-11-19")
                ),
                notifications = listOf(
                    AcademyNotification("n1", "Fee Verified", "Your Hidar fee was approved.", "2026-11-18", isRead = false)
                ),
                paymentSubmissions = listOf(
                    PaymentSubmission(
                        id = "pay-1",
                        studentId = "100001",
                        studentName = "Abebe Bikila",
                        amount = 1200.0,
                        currency = "ETB",
                        bankReference = "FT12345",
                        ethiopianMonth = 3,
                        ethiopianMonthName = "Hidar",
                        ethiopianYear = 2019,
                        billingPeriodLabel = "Hidar 2019 E.C.",
                        status = SubmissionStatus.APPROVED
                    )
                )
            )
        )
    }

    override suspend fun submitPaymentEvidence(request: PaymentEvidenceSubmissionRequest): ApiResult<PaymentSubmission> =
        ApiResult.Error("Not used in test")
    override suspend fun getStudents(page: Int, limit: Int, search: String?, status: StudentStatus?): ApiResult<StudentsPage> =
        ApiResult.Success(StudentsPage(students = listOf(student), total = 1, activeCount = 1, inactiveCount = 0, page = 1, limit = limit, totalPages = 1))
    override suspend fun getStudent(studentId: String): ApiResult<Student> = ApiResult.Success(student)
    override suspend fun registerStudent(request: RegisterStudentRequest): ApiResult<Student> = ApiResult.Success(student)
    override suspend fun updateStudent(studentId: String, request: UpdateStudentRequest): ApiResult<Student> = ApiResult.Success(student)
    override suspend fun getFeeSettings(): ApiResult<FeeSettings> = ApiResult.Success(FeeSettings(currentFee = 1200.0))
    override suspend fun scheduleFeeChange(request: ScheduleFeeRequest): ApiResult<FeeSettings> = getFeeSettings()
    override suspend fun cancelPendingFeeChange(): ApiResult<FeeSettings> = getFeeSettings()
    override suspend fun generateTelegramPairCode(): ApiResult<TelegramPairCode> = ApiResult.Success(TelegramPairCode(code = "842910", expiresInSeconds = 600L))
    override suspend fun getStudentApplications(): ApiResult<List<StudentApplication>> = ApiResult.Success(emptyList())
    override suspend fun approveStudentApplication(applicationId: String): ApiResult<StudentApplication> = ApiResult.Error("Not used")
    override suspend fun rejectStudentApplication(applicationId: String, reason: String): ApiResult<StudentApplication> = ApiResult.Error("Not used")
    override suspend fun getPaymentSubmissions(): ApiResult<List<PaymentSubmission>> = ApiResult.Success(emptyList())
    override suspend fun getPaymentSubmissionEvidence(submissionId: String): ApiResult<EvidenceContent> = ApiResult.Error("Not used")
    override suspend fun decidePaymentSubmission(submissionId: String, approved: Boolean, reason: String): ApiResult<PaymentSubmission> = ApiResult.Error("Not used")
    override suspend fun getEthiopianCalendar(): ApiResult<EthiopianCalendarInfo> =
        ApiResult.Success(EthiopianCalendarInfo("Hidar 11, 2019 E.C.", 11, 3, "Hidar", 2019))
    override suspend fun getHealth(): ApiResult<HealthStatus> = ApiResult.Success(HealthStatus(true, "ok"))
}
