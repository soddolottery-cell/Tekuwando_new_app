package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.core.auth.AuthState
import com.example.core.auth.NotificationPreferences
import com.example.core.auth.SessionManager
import com.example.core.auth.TokenStorage
import com.example.core.network.AcademyBankAccountRequest
import com.example.core.network.AcademyRole
import com.example.core.network.AdminSession
import com.example.core.network.ApiConfig
import com.example.core.network.ApiResult
import com.example.core.network.AttendanceMarkItem
import com.example.core.network.AttendanceStatus
import com.example.core.network.AuthInterceptor
import com.example.core.network.BirukApiService
import com.example.core.network.EthiopianCalendarInfo
import com.example.core.network.FeeSettings
import com.example.core.network.HealthStatus
import com.example.core.network.LinkedChildSummary
import com.example.core.network.ParentPortalData
import com.example.core.network.PaymentEvidenceSubmissionRequest
import com.example.core.network.PaymentSubmission
import com.example.core.network.RecordAttendanceRequest
import com.example.core.network.RegisterStudentRequest
import com.example.core.network.RolePermissions
import com.example.core.network.ScheduleFeeRequest
import com.example.core.network.StaffMemberRequest
import com.example.core.network.Student
import com.example.core.network.StudentApplication
import com.example.core.network.StudentAttendanceEntry
import com.example.core.network.StudentStatus
import com.example.core.network.StudentsPage
import com.example.core.network.SubmissionStatus
import com.example.core.network.TrainingScheduleItem
import com.example.core.network.TrainingScheduleRequest
import com.example.core.network.UpdateStudentRequest
import com.example.data.AcademyRepository
import com.example.data.BirukAcademyRepository
import com.example.ui.screens.admin.applications.AdminApplicationsScreen
import com.example.ui.screens.admin.applications.AdminApplicationsViewModel
import com.example.ui.screens.admin.payments.AdminPaymentReviewScreen
import com.example.ui.screens.admin.payments.AdminPaymentReviewViewModel
import com.example.ui.screens.fees.FeeSettingsScreen
import com.example.ui.screens.fees.FeeSettingsViewModel
import com.example.ui.screens.parent.ParentOverviewScreen
import com.example.ui.screens.parent.ParentPaymentsScreen
import com.example.ui.screens.parent.ParentPortalViewModel
import com.example.ui.screens.students.StudentsScreen
import com.example.ui.screens.students.StudentsViewModel
import com.example.ui.theme.BirukTaekwondoTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import retrofit2.Retrofit
import java.io.IOException
import java.net.SocketTimeoutException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase7BackendAndOfflineUxTests {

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

    private fun adminSession() = AdminSession(
        token = "admin-jwt-phase7",
        email = "admin@biruk.org",
        displayName = "Biruk Tesfa",
        role = "ADMIN",
        userType = "admin",
        accountStatus = "active",
        isAccountActive = true
    )

    private fun studentSession() = AdminSession(
        token = "student-jwt-phase7",
        email = "BTA-2026-001",
        displayName = "Abebe Bikila",
        role = "STUDENT",
        userType = "student",
        studentId = "BTA-2026-001",
        accountStatus = "active",
        isAccountActive = true
    )

    private fun parentSession() = AdminSession(
        token = "parent-jwt-phase7",
        email = "parent@biruk.org",
        displayName = "Tigist Tadesse",
        role = "PARENT",
        userType = "parent",
        accountStatus = "active",
        isAccountActive = true
    )

    private fun buildClientRepo(
        storage: TokenStorage,
        handler: (Request) -> Response
    ): Pair<SessionManager, BirukAcademyRepository> {
        val sessionManager = SessionManager(storage)
        val okHttp = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(sessionManager))
            .addInterceptor(Interceptor { chain -> handler(chain.request()) })
            .build()
        val api = Retrofit.Builder()
            .baseUrl(ApiConfig.BASE_URL)
            .client(okHttp)
            .build()
            .create(BirukApiService::class.java)
        return sessionManager to BirukAcademyRepository(api, sessionManager)
    }

    @Test
    fun `401 expires protected sessions, clears token storage, and spares public or skip-expiry fallback calls`() = runTest {
        val storage = Phase7MemoryTokenStorage()
        val capturedAuthHeaders = mutableListOf<Pair<String, String?>>()
        val (sessionManager, repo) = buildClientRepo(storage) { req ->
            capturedAuthHeaders += req.url.encodedPath to req.header("Authorization")
            val path = req.url.encodedPath
            when {
                path.endsWith("/calendar/ethiopian") ||
                    path.endsWith("/auth/login") ||
                    path.endsWith("/student/bank-settings") ||
                    path.endsWith("/fees/settings") ||
                    path.endsWith("/admin/bank-settings") ||
                    path.endsWith("/students") -> Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(401)
                    .message("Unauthorized")
                    .body("""{"error":"Token expired"}""".toResponseBody("application/json".toMediaType()))
                    .build()
                else -> Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("""{}""".toResponseBody("application/json".toMediaType()))
                    .build()
            }
        }

        // 1. Student optional bank fallback uses X-Skip-Auth-Expiry: true and must NOT log out on 401
        sessionManager.onLoginSuccess(studentSession(), rememberSession = true)
        val studentBankRes = repo.getStudentBankSettings()
        assertTrue(studentBankRes is ApiResult.Error)
        assertTrue(sessionManager.authState.value is AuthState.Authenticated)
        assertEquals("student-jwt-phase7", sessionManager.currentToken())

        // 2. Public routes (calendar / login) omit Authorization header and never trigger expiry
        val calRes = repo.getEthiopianCalendar()
        assertTrue(calRes is ApiResult.Error)
        val calHeader = capturedAuthHeaders.lastOrNull { it.first.endsWith("/calendar/ethiopian") }
        assertNull(calHeader?.second)
        assertTrue(sessionManager.authState.value is AuthState.Authenticated)

        val loginRes = repo.login("bad@biruk.org", "wrongpass", rememberSession = true)
        assertTrue(loginRes is ApiResult.Error)
        val loginHeader = capturedAuthHeaders.lastOrNull { it.first.endsWith("/auth/login") }
        assertNull(loginHeader?.second)
        assertTrue(sessionManager.authState.value is AuthState.Authenticated)

        // 3. Protected admin route (/admin/bank-settings) returning 401 MUST expire session & wipe storage
        sessionManager.onLoginSuccess(adminSession(), rememberSession = true)
        assertTrue(storage.loadSession() != null)
        val bankAdminRes = repo.getAdminBankSettings()
        assertTrue(bankAdminRes is ApiResult.Error)
        assertTrue((bankAdminRes as ApiResult.Error).isUnauthorized)
        val authStateAfterBank = sessionManager.authState.value
        assertTrue(authStateAfterBank is AuthState.Unauthenticated)
        assertEquals(
            "Your session has expired. Please sign in again.",
            (authStateAfterBank as AuthState.Unauthenticated).bannerMessage
        )
        assertNull(sessionManager.currentToken())

        // 4. Protected roster (/students) returning 401 also expires session cleanly
        sessionManager.onLoginSuccess(adminSession(), rememberSession = true)
        val studentsRes = repo.getStudents(page = 1, limit = 10)
        assertTrue(studentsRes is ApiResult.Error)
        assertTrue(sessionManager.authState.value is AuthState.Unauthenticated)
        awaitCondition("token storage cleared") { runBlocking { storage.loadSession() == null } }
    }

    @Test
    fun `network exceptions, multipart-to-json payment fallback, and honest 501 responses behave deterministically`() = runTest {
        val storage = Phase7MemoryTokenStorage()
        var mode = "timeout"
        val requestPaths = mutableListOf<Pair<String, String>>()
        val (sessionManager, repo) = buildClientRepo(storage) { req ->
            requestPaths += req.method to req.url.encodedPath
            when (mode) {
                "timeout" -> throw SocketTimeoutException("Simulated timeout")
                "offline" -> throw IOException("Simulated offline")
                else -> {
                    val path = req.url.encodedPath
                    val contentType = req.body?.contentType()?.toString().orEmpty()
                    if (path.endsWith("/student/payment-evidence") && contentType.contains("multipart")) {
                        Response.Builder()
                            .request(req)
                            .protocol(Protocol.HTTP_1_1)
                            .code(415)
                            .message("Unsupported Media Type")
                            .body("""{"error":"JSON expected"}""".toResponseBody("application/json".toMediaType()))
                            .build()
                    } else if (path.endsWith("/student/payment-evidence")) {
                        Response.Builder()
                            .request(req)
                            .protocol(Protocol.HTTP_1_1)
                            .code(200)
                            .message("OK")
                            .body(
                                """{"submission":{"id":"sub-json-1","status":"pending","bankReference":"FT999","ethiopianMonth":2,"ethiopianYear":2019,"amount":1200}}"""
                                    .toResponseBody("application/json".toMediaType())
                            )
                            .build()
                    } else {
                        Response.Builder()
                            .request(req)
                            .protocol(Protocol.HTTP_1_1)
                            .code(501)
                            .message("Not Implemented")
                            .body("""{"error":"Endpoint not deployed"}""".toResponseBody("application/json".toMediaType()))
                            .build()
                    }
                }
            }
        }

        // Network timeout and offline error messages for admin roster
        sessionManager.onLoginSuccess(adminSession(), rememberSession = false)
        val timeoutRes = repo.getStudents()
        assertTrue(timeoutRes is ApiResult.Error)
        assertTrue((timeoutRes as ApiResult.Error).message.contains("timed out", ignoreCase = true))

        mode = "offline"
        val offlineRes = repo.getStudents()
        assertTrue(offlineRes is ApiResult.Error)
        assertTrue((offlineRes as ApiResult.Error).message.contains("internet connection", ignoreCase = true))

        // Honest 501 responses on unimplemented routes without fake success
        mode = "501_and_payment_fallback"
        val att501 = repo.recordAdminAttendance(
            RecordAttendanceRequest(
                date = "2026-12-18",
                ethiopianDate = "Tahsas 9, 2019",
                sessionName = "Evening",
                records = listOf(AttendanceMarkItem("BTA-1", AttendanceStatus.PRESENT))
            )
        )
        assertEquals(501, (att501 as ApiResult.Error).statusCode)

        val staff501 = repo.createStaffMember(
            StaffMemberRequest(name = "Coach Dawit", email = "dawit@biruk.org", role = AcademyRole.COACH)
        )
        assertEquals(501, (staff501 as ApiResult.Error).statusCode)

        val sched501 = repo.createAdminScheduleItem(
            TrainingScheduleRequest(
                dayOfWeek = "Mon",
                timeRange = "17:00 - 18:30",
                groupName = "Juniors",
                coach = "Coach Dawit",
                location = "Main Hall"
            )
        )
        assertEquals(501, (sched501 as ApiResult.Error).statusCode)

        // Student payment evidence multipart 415 triggers clean JSON fallback to same route
        sessionManager.onLoginSuccess(studentSession(), rememberSession = false)
        val paymentRes = repo.submitPaymentEvidence(
            PaymentEvidenceSubmissionRequest(
                fileBytes = byteArrayOf(1, 2, 3, 4),
                fileName = "receipt.jpg",
                mimeType = "image/jpeg",
                bankReference = "FT999",
                paymentAttemptId = "test-attempt-phase7",
                ethiopianMonth = 2,
                ethiopianYear = 2019,
                amount = 1200.0
            )
        )
        assertTrue(paymentRes is ApiResult.Success)
        assertEquals("sub-json-1", (paymentRes as ApiResult.Success).data.id)
        assertEquals(
            2,
            requestPaths.count { it.first == "POST" && it.second.endsWith("/student/payment-evidence") }
        )

        // Parent / student unimplemented endpoints still report explicit 501
        val selfUpdate501 = repo.updateOwnStudentProfile("0911000000", "Parent", "0922000000")
        assertEquals(501, (selfUpdate501 as ApiResult.Error).statusCode)
    }

    @Test
    fun `StudentsScreen preserves cached list and shows offline banner with working Retry on refresh error`() {
        val repo = Phase7OfflineToggleRepository()
        val vm = StudentsViewModel(repo, RolePermissions.forRole(AcademyRole.ADMIN))

        composeTestRule.setContent {
            BirukTaekwondoTheme(darkTheme = false) {
                StudentsScreen(
                    viewModel = vm,
                    onOpenStudentProfile = {},
                    onRegisterStudent = {}
                )
            }
        }

        awaitCondition("cached student displayed") {
            composeTestRule.onAllNodesWithTag("student_card_BTA-2026-001").fetchSemanticsNodes().isNotEmpty()
        }

        repo.failNextStudentsCall = true
        composeTestRule.onNodeWithTag("students_refresh_button").performClick()

        awaitCondition("offline banner displayed on StudentsScreen") {
            composeTestRule.onAllNodesWithTag("academy_offline_banner").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("student_card_BTA-2026-001").assertExists()
        composeTestRule.onNodeWithTag("academy_offline_retry_button").assertIsDisplayed()

        // Tap Retry and verify offline banner clears once network recovers
        repo.failNextStudentsCall = false
        composeTestRule.onNodeWithTag("academy_offline_retry_button").performClick()

        awaitCondition("offline banner cleared after retry") {
            composeTestRule.onAllNodesWithTag("academy_offline_banner").fetchSemanticsNodes().isEmpty()
        }
        composeTestRule.onNodeWithTag("student_card_BTA-2026-001").assertIsDisplayed()
    }

    @Test
    fun `ParentOverviewScreen displays offline banner with Retry while preserving cached child card`() {
        val repo = Phase7OfflineToggleRepository()
        val sessionManager = SessionManager(Phase7MemoryTokenStorage())
        val vm = ParentPortalViewModel(repo, sessionManager, RolePermissions.forRole(AcademyRole.PARENT))

        composeTestRule.setContent {
            BirukTaekwondoTheme(darkTheme = false) {
                ParentOverviewScreen(
                    viewModel = vm,
                    session = parentSession(),
                    onOpenAttendance = {},
                    onOpenSchedule = {},
                    onOpenPayments = {}
                )
            }
        }

        awaitCondition("parent overview cached child loaded") {
            composeTestRule.onAllNodesWithTag("parent_child_hero_card").fetchSemanticsNodes().isNotEmpty()
        }

        repo.failParentPortal = true
        composeTestRule.onNodeWithTag("parent_refresh_button").performClick()

        awaitCondition("parent overview offline banner shown") {
            composeTestRule.onAllNodesWithTag("academy_offline_banner").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("parent_child_hero_card").assertExists()

        repo.failParentPortal = false
        composeTestRule.onNodeWithTag("academy_offline_retry_button").performClick()

        awaitCondition("parent overview offline banner dismissed after retry") {
            composeTestRule.onAllNodesWithTag("academy_offline_banner").fetchSemanticsNodes().isEmpty()
        }
        composeTestRule.onNodeWithTag("parent_child_hero_card").assertIsDisplayed()
    }

    @Test
    fun `ParentPaymentsScreen displays offline banner with Retry while keeping fee status card visible`() {
        val repo = Phase7OfflineToggleRepository()
        val sessionManager = SessionManager(Phase7MemoryTokenStorage())
        val vm = ParentPortalViewModel(repo, sessionManager, RolePermissions.forRole(AcademyRole.PARENT))

        composeTestRule.setContent {
            BirukTaekwondoTheme(darkTheme = false) {
                ParentPaymentsScreen(viewModel = vm, session = parentSession())
            }
        }

        awaitCondition("parent fee status card visible") {
            composeTestRule.onAllNodesWithTag("parent_fee_status_card").fetchSemanticsNodes().isNotEmpty()
        }

        repo.failParentPortal = true
        composeTestRule.onNodeWithTag("parent_refresh_button").performClick()

        awaitCondition("parent payments offline banner shown") {
            composeTestRule.onAllNodesWithTag("academy_offline_banner").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("parent_fee_status_card").assertExists()

        repo.failParentPortal = false
        composeTestRule.onNodeWithTag("academy_offline_retry_button").performClick()

        awaitCondition("parent payments offline banner cleared") {
            composeTestRule.onAllNodesWithTag("academy_offline_banner").fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun `FeeSettingsScreen shows inline Retry action on refresh failure and recovers`() {
        val repo = Phase7OfflineToggleRepository()
        val feesVm = FeeSettingsViewModel(repo, permissions = RolePermissions.forRole(AcademyRole.ADMIN))

        composeTestRule.setContent {
            BirukTaekwondoTheme(darkTheme = false) {
                FeeSettingsScreen(viewModel = feesVm)
            }
        }

        awaitCondition("fee settings loaded") {
            composeTestRule.onAllNodesWithTag("current_monthly_fee_text").fetchSemanticsNodes().isNotEmpty()
        }

        repo.failFeeSettings = true
        composeTestRule.onNodeWithTag("fees_refresh_button").performClick()

        awaitCondition("fee error banner with retry visible") {
            composeTestRule.onAllNodesWithTag("fee_retry_button").fetchSemanticsNodes().isNotEmpty()
        }

        repo.failFeeSettings = false
        composeTestRule.onNodeWithTag("fee_retry_button").performClick()

        awaitCondition("fee error banner cleared after retry") {
            composeTestRule.onAllNodesWithTag("fee_retry_button").fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun `AdminPaymentReviewScreen shows inline Retry action on refresh failure and recovers`() {
        val repo = Phase7OfflineToggleRepository()
        val paymentsVm = AdminPaymentReviewViewModel(repo, RolePermissions.forRole(AcademyRole.ADMIN))

        composeTestRule.setContent {
            BirukTaekwondoTheme(darkTheme = false) {
                AdminPaymentReviewScreen(viewModel = paymentsVm, onBack = {})
            }
        }

        awaitCondition("payment submissions loaded") {
            composeTestRule.onAllNodesWithTag("payment_card_sub-1").fetchSemanticsNodes().isNotEmpty()
        }

        repo.failPaymentSubmissions = true
        composeTestRule.onNodeWithTag("payments_refresh_button").performClick()

        awaitCondition("payment review retry button visible") {
            composeTestRule.onAllNodesWithTag("payment_review_retry_button").fetchSemanticsNodes().isNotEmpty()
        }

        repo.failPaymentSubmissions = false
        composeTestRule.onNodeWithTag("payment_review_retry_button").performClick()

        awaitCondition("payment review error banner cleared after retry") {
            composeTestRule.onAllNodesWithTag("payment_review_retry_button").fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun `AdminApplicationsScreen shows inline Retry action on refresh failure and recovers`() {
        val repo = Phase7OfflineToggleRepository()
        val appsVm = AdminApplicationsViewModel(repo, RolePermissions.forRole(AcademyRole.ADMIN))

        composeTestRule.setContent {
            BirukTaekwondoTheme(darkTheme = false) {
                AdminApplicationsScreen(viewModel = appsVm, onBack = {})
            }
        }

        awaitCondition("applications loaded") {
            composeTestRule.onAllNodesWithTag("application_card_app-1").fetchSemanticsNodes().isNotEmpty()
        }

        repo.failApplications = true
        composeTestRule.onNodeWithTag("applications_refresh_button").performClick()

        awaitCondition("applications retry button visible") {
            composeTestRule.onAllNodesWithTag("applications_retry_button").fetchSemanticsNodes().isNotEmpty()
        }

        repo.failApplications = false
        composeTestRule.onNodeWithTag("applications_retry_button").performClick()

        awaitCondition("applications error banner cleared") {
            composeTestRule.onAllNodesWithTag("applications_retry_button").fetchSemanticsNodes().isEmpty()
        }
        composeTestRule.onNodeWithText("Mekdes Alemu").assertExists()
    }
}

private class Phase7MemoryTokenStorage : TokenStorage {
    private var session: AdminSession? = null
    private var bank: AcademyBankAccountRequest? = null
    private val ethFlow = MutableStateFlow(true)
    private val langFlow = MutableStateFlow("en")
    private val onboardingFlow = MutableStateFlow(true)
    private val themeFlow = MutableStateFlow("system")
    private val notifFlow = MutableStateFlow(NotificationPreferences())

    override suspend fun saveSession(session: AdminSession) { this.session = session }
    override suspend fun loadSession(): AdminSession? = session
    override suspend fun clearSession() { this.session = null }
    override suspend fun saveAcademyBankConfig(config: AcademyBankAccountRequest) { bank = config }
    override suspend fun loadAcademyBankConfig(): AcademyBankAccountRequest? = bank
    override fun observeEthiopianCalendarEnabled(): Flow<Boolean> = ethFlow
    override suspend fun setEthiopianCalendarEnabled(enabled: Boolean) { ethFlow.value = enabled }
    override fun observeLanguageCode(): Flow<String> = langFlow
    override suspend fun setLanguageCode(languageCode: String) { langFlow.value = languageCode }
    override fun observeOnboardingCompleted(): Flow<Boolean> = onboardingFlow
    override suspend fun setOnboardingCompleted(completed: Boolean) { onboardingFlow.value = completed }
    override fun observeThemeMode(): Flow<String> = themeFlow
    override suspend fun setThemeMode(mode: String) { themeFlow.value = mode }
    override fun observeNotificationPreferences(): Flow<NotificationPreferences> = notifFlow
    override suspend fun setNotificationPreferences(prefs: NotificationPreferences) { notifFlow.value = prefs }
}

private class Phase7OfflineToggleRepository : AcademyRepository {
    var failNextStudentsCall = false
    var failParentPortal = false
    var failFeeSettings = false
    var failPaymentSubmissions = false
    var failApplications = false

    private val sampleStudent = Student(
        studentId = "BTA-2026-001",
        fullName = "Abebe Bikila",
        phone = "0911223344",
        belt = "Blue Belt",
        status = StudentStatus.ACTIVE,
        trainingGroup = "Youth Elite",
        assignedCoach = "Coach Biruk"
    )

    override suspend fun login(email: String, password: String, rememberSession: Boolean) =
        ApiResult.Error("Unused in UI test")

    override suspend fun getStudents(page: Int, limit: Int, search: String?, status: StudentStatus?): ApiResult<StudentsPage> {
        return if (failNextStudentsCall) {
            ApiResult.Error("Unable to reach the academy server. Check your internet connection.")
        } else {
            ApiResult.Success(
                StudentsPage(
                    students = listOf(sampleStudent),
                    total = 1,
                    activeCount = 1,
                    inactiveCount = 0,
                    page = 1,
                    limit = 10,
                    totalPages = 1
                )
            )
        }
    }

    override suspend fun getStudent(studentId: String) = ApiResult.Success(sampleStudent)
    override suspend fun registerStudent(request: RegisterStudentRequest) = ApiResult.Error("Unused")
    override suspend fun updateStudent(studentId: String, request: UpdateStudentRequest) = ApiResult.Success(sampleStudent)

    override suspend fun getFeeSettings(): ApiResult<FeeSettings> {
        return if (failFeeSettings) {
            ApiResult.Error("Offline while loading monthly fee settings.")
        } else {
            ApiResult.Success(
                FeeSettings(
                    currentFee = 1200.0,
                    currency = "ETB",
                    bankName = "Commercial Bank of Ethiopia",
                    bankAccountNumber = "1000123456789",
                    bankAccountHolder = "Biruk Taekwondo Academy"
                )
            )
        }
    }

    override suspend fun scheduleFeeChange(request: ScheduleFeeRequest) = getFeeSettings()
    override suspend fun cancelPendingFeeChange() = getFeeSettings()

    override suspend fun getEthiopianCalendar() = ApiResult.Success(
        EthiopianCalendarInfo(year = 2019, month = 4, monthName = "Tahsas", day = 9, formattedDate = "Tahsas 9, 2019")
    )

    override suspend fun getHealth() = ApiResult.Success(HealthStatus(isHealthy = true, status = "Healthy"))

    override suspend fun getParentPortal(): ApiResult<ParentPortalData> {
        return if (failParentPortal) {
            ApiResult.Error("Unable to reach the academy server. Please check your internet connection.")
        } else {
            ApiResult.Success(
                ParentPortalData(
                    parentName = "Tigist Tadesse",
                    parentEmail = "parent@biruk.org",
                    children = listOf(
                        LinkedChildSummary(
                            student = sampleStudent,
                            monthlyFeeStatus = "Paid",
                            monthlyFee = 1200.0,
                            currentBillingPeriod = "Tahsas 2019 E.C.",
                            attendanceRecords = listOf(
                                StudentAttendanceEntry("a1", "2026-12-10", "Present", "Evening Session")
                            ),
                            trainingSchedule = listOf(
                                TrainingScheduleItem("s1", "Mon / Wed", "17:30 - 19:00", "Youth Elite", "Coach Biruk", "Main Dojang")
                            ),
                            paymentSubmissions = listOf(
                                PaymentSubmission(
                                    id = "p1",
                                    studentId = "BTA-2026-001",
                                    studentName = "Abebe Bikila",
                                    bankReference = "FT20261201",
                                    billingPeriodLabel = "Tahsas 2019",
                                    amount = 1200.0,
                                    status = SubmissionStatus.APPROVED
                                )
                            )
                        )
                    )
                )
            )
        }
    }

    override suspend fun getPaymentSubmissions(): ApiResult<List<PaymentSubmission>> {
        return if (failPaymentSubmissions) {
            ApiResult.Error("Offline while refreshing payment queue.")
        } else {
            ApiResult.Success(
                listOf(
                    PaymentSubmission(
                        id = "sub-1",
                        studentId = "BTA-2026-001",
                        studentName = "Abebe Bikila",
                        bankReference = "FT554433",
                        billingPeriodLabel = "Tahsas 2019",
                        amount = 1200.0,
                        status = SubmissionStatus.PENDING
                    )
                )
            )
        }
    }

    override suspend fun getStudentApplications(): ApiResult<List<StudentApplication>> {
        return if (failApplications) {
            ApiResult.Error("Offline while refreshing applications.")
        } else {
            ApiResult.Success(
                listOf(
                    StudentApplication(
                        id = "app-1",
                        fullName = "Mekdes Alemu",
                        phone = "0933445566",
                        gender = "Female",
                        status = SubmissionStatus.PENDING
                    )
                )
            )
        }
    }
}
