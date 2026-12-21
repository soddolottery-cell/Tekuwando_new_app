package com.example

import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.core.auth.NotificationPreferences
import com.example.core.auth.SessionManager
import com.example.core.auth.TokenStorage
import com.example.core.network.AcademyAnnouncement
import com.example.core.network.AcademyNotification
import com.example.core.network.AcademyRole
import com.example.core.network.AdminSession
import com.example.core.network.ApiConfig
import com.example.core.network.ApiResult
import com.example.core.network.AuthInterceptor
import com.example.core.network.BirukApiService
import com.example.core.network.EthiopianCalendarInfo
import com.example.core.network.FeeSettings
import com.example.core.network.HealthStatus
import com.example.core.network.JsonParsers
import com.example.core.network.LinkedChildSummary
import com.example.core.network.OnlineExam
import com.example.core.network.ParentPortalData
import com.example.core.network.PaymentSubmission
import com.example.core.network.RegisterStudentRequest
import com.example.core.network.RolePermissions
import com.example.core.network.ScheduleFeeRequest
import com.example.core.network.Student
import com.example.core.network.StudentApplication
import com.example.core.network.StudentAttendanceEntry
import com.example.core.network.StudentExamResult
import com.example.core.network.StudentStatus
import com.example.core.network.StudentsPage
import com.example.core.network.SubmissionStatus
import com.example.core.network.TrainingScheduleItem
import com.example.core.network.UpdateStudentRequest
import com.example.data.AcademyRepository
import com.example.data.BirukAcademyRepository
import com.example.ui.navigation.AuthenticatedShell
import com.example.ui.navigation.staffTopLevelDestinations
import com.example.ui.screens.dashboard.DashboardScreen
import com.example.ui.screens.dashboard.DashboardViewModel
import com.example.ui.theme.BirukTaekwondoTheme
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import retrofit2.Retrofit
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase6ParentAndStaffDashboardTests {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun createParentSession(): AdminSession = AdminSession(
        token = "parent-jwt-123",
        email = "guardian@biruk.org",
        displayName = "Tigist Tadesse",
        role = "PARENT",
        userType = "parent",
        accountStatus = "active",
        isAccountActive = true
    )

    @Test
    fun `parent role parses cleanly, has read-only permissions, and blocks staff or student endpoints before HTTP`() = runTest {
        assertEquals(AcademyRole.PARENT, AcademyRole.fromRaw("PARENT", null))
        assertEquals(AcademyRole.PARENT, AcademyRole.fromRaw("GUARDIAN", null))
        assertEquals(AcademyRole.PARENT, AcademyRole.fromRaw(null, "parent"))

        val parsedParent = JsonParsers.parseLoginResponse(
            rawBody = """{"token":"jwt-p","user":{"email":"guardian@biruk.org","name":"Tigist Tadesse","role":"PARENT","userType":"parent","status":"active"}}""",
            fallbackEmail = "guardian@biruk.org"
        )
        assertEquals(AcademyRole.PARENT, parsedParent?.resolvedRole())
        assertTrue(parsedParent?.isAccountActiveAndVerified() == true)

        val perms = RolePermissions.forRole(AcademyRole.PARENT)
        assertTrue(perms.isParent)
        assertTrue(perms.canViewLinkedChildren)
        assertFalse(perms.canViewDashboard)
        assertFalse(perms.canViewStudents)
        assertFalse(perms.canRegisterStudents)
        assertFalse(perms.canManageStaff)
        assertFalse(perms.canSubmitPaymentEvidence)
        assertFalse(perms.isStudent)
        assertTrue(staffTopLevelDestinations(perms).isEmpty())

        val storage = Phase6MemoryTokenStorage()
        val sessionManager = SessionManager(storage)
        sessionManager.onLoginSuccess(createParentSession(), rememberSession = false)
        val httpCalls = AtomicInteger(0)
        val okHttp = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(sessionManager))
            .addInterceptor(Interceptor { chain ->
                httpCalls.incrementAndGet()
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("""{"success":true}""".toResponseBody("application/json".toMediaType()))
                    .build()
            })
            .build()
        val api = Retrofit.Builder().baseUrl(ApiConfig.BASE_URL).client(okHttp).build().create(BirukApiService::class.java)
        val repo = BirukAcademyRepository(api, sessionManager)

        assertEquals(403, (repo.getStudents() as ApiResult.Error).statusCode)
        assertEquals(403, (repo.getStudent("BTA-101") as ApiResult.Error).statusCode)
        assertEquals(403, (repo.getPaymentSubmissions() as ApiResult.Error).statusCode)
        assertEquals(403, (repo.getStudentPortal() as ApiResult.Error).statusCode)
        assertEquals(403, (repo.updateStudentStatus("BTA-101", StudentStatus.INACTIVE) as ApiResult.Error).statusCode)
        assertEquals(0, httpCalls.get())

        val parentRes = repo.getParentPortal()
        assertTrue(parentRes is ApiResult.Error)
        assertEquals(501, (parentRes as ApiResult.Error).statusCode)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h914dp")
    fun `parent session enters isolated parent shell and shows backend gap card when 501`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val storage = Phase6MemoryTokenStorage()
        val sessionManager = SessionManager(storage)
        val parentSession = createParentSession()
        runBlocking { sessionManager.onLoginSuccess(parentSession, rememberSession = false) }
        val container = AppContainer(
            context = context,
            customSessionManager = sessionManager,
            customRepository = Phase6FakeRepository(parentReturns501 = true)
        )

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                AuthenticatedShell(appContainer = container, session = parentSession)
            }
        }
        composeTestRule.waitUntil(3000) {
            composeTestRule.onAllNodesWithTag("parent_backend_gap_card").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("parent_nav_home").assertIsDisplayed()
        composeTestRule.onNodeWithTag("parent_nav_attendance").assertIsDisplayed()
        composeTestRule.onNodeWithTag("parent_nav_schedule").assertIsDisplayed()
        composeTestRule.onNodeWithTag("parent_nav_payments").assertIsDisplayed()
        composeTestRule.onNodeWithTag("parent_nav_account").assertIsDisplayed()
        composeTestRule.onAllNodesWithTag("nav_dashboard").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("student_nav_home").assertCountEquals(0)

        composeTestRule.onNodeWithTag("parent_backend_gap_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("parent_retry_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("parent_sign_out_button").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h914dp")
    fun `parent portal switches linked children and navigates attendance schedule payments and account`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val storage = Phase6MemoryTokenStorage()
        val sessionManager = SessionManager(storage)
        val parentSession = createParentSession()
        runBlocking { sessionManager.onLoginSuccess(parentSession, rememberSession = false) }
        val container = AppContainer(
            context = context,
            customSessionManager = sessionManager,
            customRepository = Phase6FakeRepository(parentReturns501 = false)
        )

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                AuthenticatedShell(appContainer = container, session = parentSession)
            }
        }
        composeTestRule.waitUntil(3000) {
            composeTestRule.onAllNodesWithTag("parent_child_hero_card").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()

        // First child visible
        composeTestRule.onNodeWithTag("parent_child_chip_BTA-101").assertIsDisplayed()
        composeTestRule.onNodeWithTag("parent_child_chip_BTA-102").assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithText("Abebe Bikila", substring = true).fetchSemanticsNodes().size >= 2)

        // Switch to second linked child
        composeTestRule.onNodeWithTag("parent_child_chip_BTA-102").performClick()
        composeTestRule.waitForIdle()
        assertTrue(composeTestRule.onAllNodesWithText("Dawit Mekonnen", substring = true).fetchSemanticsNodes().size >= 2)
        assertTrue(composeTestRule.onAllNodesWithText("Yellow Belt", substring = true).fetchSemanticsNodes().isNotEmpty())

        // Attendance tab (read-only)
        composeTestRule.onNodeWithTag("parent_nav_attendance").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("parent_attendance_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("parent_attendance_summary_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Read-Only").assertIsDisplayed()

        // Schedule tab
        composeTestRule.onNodeWithTag("parent_nav_schedule").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("parent_schedule_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("Tue / Thu • 16:30 - 17:45").assertIsDisplayed()

        // Payments tab + receipt dialog
        composeTestRule.onNodeWithTag("parent_nav_payments").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("parent_payments_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("parent_fee_status_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("parent_payment_card_pay-dawit").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("payment_receipt_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("close_receipt_dialog_button").performClick()
        composeTestRule.waitForIdle()

        // Account tab
        composeTestRule.onNodeWithTag("parent_nav_account").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("parent_account_sign_out_button").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h914dp")
    fun `staff dashboards display role hero card, role focus banner, and loading skeleton`() {
        val gate = CompletableDeferred<Unit>()
        val gatedRepo = Phase6FakeRepository(studentsGate = gate)
        val adminVm = DashboardViewModel(gatedRepo, RolePermissions.forRole(AcademyRole.ADMIN))

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                DashboardScreen(
                    viewModel = adminVm,
                    adminName = "Admin Biruk",
                    showEthiopianCalendar = true,
                    onNavigateToStudents = {},
                    onNavigateToRegister = {},
                    onNavigateToFees = {},
                    onNavigateToSettings = {},
                    onOpenStudentProfile = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("academy_dashboard_skeleton").assertIsDisplayed()

        gate.complete(Unit)
        composeTestRule.waitUntil(3000) { !adminVm.uiState.value.isLoading }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dashboard_role_hero_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Complete Academy Management").assertIsDisplayed()
        composeTestRule.onNodeWithText("pending applications", substring = true).assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h914dp")
    fun `accountant and coach role hero cards reflect finance and training responsibilities`() {
        val repo = Phase6FakeRepository()
        val acctVm = DashboardViewModel(repo, RolePermissions.forRole(AcademyRole.ACCOUNTANT))
        val role = androidx.compose.runtime.mutableStateOf(AcademyRole.ACCOUNTANT)
        val coachVm = DashboardViewModel(repo, RolePermissions.forRole(AcademyRole.COACH))

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                DashboardScreen(
                    viewModel = if (role.value == AcademyRole.ACCOUNTANT) acctVm else coachVm,
                    adminName = if (role.value == AcademyRole.ACCOUNTANT) "Kidist" else "Hanna",
                    showEthiopianCalendar = false,
                    onNavigateToStudents = {},
                    onNavigateToRegister = {},
                    onNavigateToFees = {},
                    onNavigateToSettings = {},
                    onOpenStudentProfile = {}
                )
            }
        }
        composeTestRule.waitUntil(3000) { !acctVm.uiState.value.isLoading }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Fees, Verification & Finance").assertIsDisplayed()
        composeTestRule.onNodeWithText("receipts to verify", substring = true).assertIsDisplayed()

        role.value = AcademyRole.COACH
        composeTestRule.waitUntil(3000) { !coachVm.uiState.value.isLoading }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Attendance, Training & Progress").assertIsDisplayed()
        composeTestRule.onNodeWithText("Class roster", substring = true).assertIsDisplayed()
    }
}

private class Phase6MemoryTokenStorage : TokenStorage {
    private var session: AdminSession? = null
    private val ethCal = MutableStateFlow(true)
    private val lang = MutableStateFlow("en")
    private val onboarding = MutableStateFlow(true)
    private val theme = MutableStateFlow("light")
    private val notifPrefs = MutableStateFlow(NotificationPreferences())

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

private class Phase6FakeRepository(
    private val parentReturns501: Boolean = false,
    private val studentsGate: CompletableDeferred<Unit>? = null
) : AcademyRepository {

    private val child1 = Student(
        studentId = "BTA-101",
        fullName = "Abebe Bikila",
        phone = "+251911000111",
        belt = "Blue Belt",
        status = StudentStatus.ACTIVE,
        trainingGroup = "Senior"
    )
    private val child2 = Student(
        studentId = "BTA-102",
        fullName = "Dawit Mekonnen",
        phone = "+251911000222",
        belt = "Yellow Belt",
        status = StudentStatus.ACTIVE,
        trainingGroup = "Junior",
        assignedCoach = "Coach Hanna"
    )

    override suspend fun login(email: String, password: String, rememberSession: Boolean): ApiResult<AdminSession> =
        ApiResult.Error("Unused")

    override suspend fun getHealth(): ApiResult<HealthStatus> =
        ApiResult.Success(HealthStatus(isHealthy = true, status = "ok"))

    override suspend fun getEthiopianCalendar(): ApiResult<EthiopianCalendarInfo> =
        ApiResult.Success(EthiopianCalendarInfo(formattedDate = "Tahsas 10, 2019 E.C."))

    override suspend fun getStudents(
        page: Int,
        limit: Int,
        search: String?,
        status: StudentStatus?
    ): ApiResult<StudentsPage> {
        studentsGate?.await()
        return ApiResult.Success(
            StudentsPage(
                students = listOf(child1, child2),
                total = 2,
                activeCount = 2,
                inactiveCount = 0,
                page = 1,
                limit = limit,
                totalPages = 1
            )
        )
    }

    override suspend fun getStudent(studentId: String): ApiResult<Student> = ApiResult.Success(child1)
    override suspend fun registerStudent(request: RegisterStudentRequest): ApiResult<Student> = ApiResult.Success(child1)
    override suspend fun updateStudent(studentId: String, request: UpdateStudentRequest): ApiResult<Student> = ApiResult.Success(child1)
    override suspend fun getFeeSettings(): ApiResult<FeeSettings> = ApiResult.Success(FeeSettings(currentFee = 1200.0, currency = "ETB"))
    override suspend fun scheduleFeeChange(request: ScheduleFeeRequest): ApiResult<FeeSettings> = getFeeSettings()
    override suspend fun cancelPendingFeeChange(): ApiResult<FeeSettings> = getFeeSettings()
    override suspend fun getStudentApplications(): ApiResult<List<StudentApplication>> = ApiResult.Success(emptyList())
    override suspend fun getPaymentSubmissions(): ApiResult<List<PaymentSubmission>> = ApiResult.Success(emptyList())
    override suspend fun getAdminExams(): ApiResult<List<OnlineExam>> = ApiResult.Success(emptyList())
    override suspend fun getStudentExams(): ApiResult<List<OnlineExam>> = ApiResult.Success(emptyList())
    override suspend fun getStudentExamResults(): ApiResult<List<StudentExamResult>> = ApiResult.Success(emptyList())
    override suspend fun getStudentNotifications(): ApiResult<List<AcademyNotification>> = ApiResult.Success(emptyList())

    override suspend fun getParentPortal(): ApiResult<ParentPortalData> {
        if (parentReturns501) {
            return ApiResult.Error(
                "Parent-child portal endpoints (GET /parent/me) are not yet enabled on the academy Cloudflare Worker API.",
                statusCode = 501
            )
        }
        return ApiResult.Success(
            ParentPortalData(
                parentName = "Tigist Tadesse",
                parentEmail = "guardian@biruk.org",
                children = listOf(
                    LinkedChildSummary(
                        student = child1,
                        monthlyFee = 1200.0,
                        monthlyFeeStatus = "PAID",
                        currentBillingPeriod = "Tahsas 2019 E.C.",
                        attendanceRecords = listOf(
                            StudentAttendanceEntry("a1", "2026-12-15", "Present", "Senior Class")
                        ),
                        trainingSchedule = listOf(
                            TrainingScheduleItem("s1", "Mon / Wed / Fri", "17:00 - 18:30", "Senior", "Master Biruk", "Main Dojang")
                        )
                    ),
                    LinkedChildSummary(
                        student = child2,
                        monthlyFee = 1200.0,
                        monthlyFeeStatus = "PENDING",
                        currentBillingPeriod = "Tahsas 2019 E.C.",
                        attendanceRecords = listOf(
                            StudentAttendanceEntry("a2", "2026-12-16", "Present", "Junior Class")
                        ),
                        trainingSchedule = listOf(
                            TrainingScheduleItem("s2", "Tue / Thu", "16:30 - 17:45", "Junior", "Coach Hanna", "Main Dojang")
                        ),
                        examResults = listOf(
                            StudentExamResult("r2", "Yellow Belt Grading", targetBelt = "Yellow Belt", passed = true, examinerComments = "Good focus")
                        ),
                        paymentSubmissions = listOf(
                            PaymentSubmission(
                                id = "pay-dawit",
                                studentId = "BTA-102",
                                studentName = "Dawit Mekonnen",
                                amount = 1200.0,
                                bankReference = "CBE-445566",
                                billingPeriodLabel = "Tahsas 2019 E.C.",
                                status = SubmissionStatus.PENDING
                            )
                        )
                    )
                ),
                announcements = listOf(
                    AcademyAnnouncement("ann-1", "Holiday Schedule", "Dojang open morning hours.")
                )
            )
        )
    }
}
