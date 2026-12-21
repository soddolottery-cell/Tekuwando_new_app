package com.example

import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import com.example.core.auth.AndroidKeystoreTokenStorage
import com.example.core.auth.AuthState
import com.example.core.auth.SessionManager
import com.example.core.auth.TokenStorage
import com.example.core.network.AcademyNotification
import com.example.core.network.AcademyRole
import com.example.core.network.AdminExamDraft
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
import com.example.core.network.JsonParsers
import com.example.core.network.OnlineExam
import com.example.core.network.PaymentSubmission
import com.example.core.network.RecordAttendanceRequest
import com.example.core.network.RegisterStudentRequest
import com.example.core.network.RolePermissions
import com.example.core.network.ScheduleFeeRequest
import com.example.core.network.StaffMemberRequest
import com.example.core.network.Student
import com.example.core.network.StudentApplication
import com.example.core.network.StudentAttendanceEntry
import com.example.core.network.StudentExamResult
import com.example.core.network.StudentPortalData
import com.example.core.network.StudentStatus
import com.example.core.network.StudentsPage
import com.example.core.network.TrainingScheduleItem
import com.example.core.network.UpdateStudentRequest
import com.example.data.AcademyRepository
import com.example.data.BirukAcademyRepository
import com.example.ui.navigation.AppRoutes
import com.example.ui.navigation.AuthenticatedShell
import com.example.ui.navigation.StaffPortalShell
import com.example.ui.navigation.staffTopLevelDestinations
import com.example.ui.screens.admin.exams.AdminExamsViewModel
import com.example.ui.screens.admin.operations.AdminScheduleManagementScreen
import com.example.ui.screens.admin.operations.AdminScheduleManagementViewModel
import com.example.ui.screens.dashboard.DashboardScreen
import com.example.ui.screens.dashboard.DashboardViewModel
import com.example.ui.screens.student.StudentPortalViewModel
import com.example.ui.theme.BirukTaekwondoTheme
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import retrofit2.Retrofit
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SecurityAndRoleDashboardTests {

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

    private fun generateTestAesKey(): SecretKey {
        val gen = KeyGenerator.getInstance("AES")
        gen.init(256)
        return gen.generateKey()
    }

    private fun createTrackedRepository(
        storage: TokenStorage = InMemorySecTokenStorage(),
        httpCallCounter: AtomicInteger = AtomicInteger(0)
    ): Triple<SessionManager, BirukAcademyRepository, AtomicInteger> {
        val sessionManager = SessionManager(storage)
        val okHttp = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(sessionManager))
            .addInterceptor(Interceptor { chain ->
                httpCallCounter.incrementAndGet()
                val req = chain.request()
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("""{"success":true}""".toResponseBody("application/json".toMediaType()))
                    .build()
            })
            .build()
        val api = Retrofit.Builder()
            .baseUrl(ApiConfig.BASE_URL)
            .client(okHttp)
            .build()
            .create(BirukApiService::class.java)
        return Triple(sessionManager, BirukAcademyRepository(api, sessionManager), httpCallCounter)
    }

    // -----------------------------------------------------------------------
    // TASK 1: SECURITY TESTS
    // -----------------------------------------------------------------------

    @Test
    fun `unknown role is denied all permissions and empty staff destinations by default`() {
        val unknown = RolePermissions.forRole(AcademyRole.UNKNOWN)
        assertFalse(unknown.canViewDashboard)
        assertFalse(unknown.canViewStudents)
        assertFalse(unknown.canRegisterStudents)
        assertFalse(unknown.canEditStudents)
        assertFalse(unknown.canToggleStudentStatus)
        assertFalse(unknown.canViewFeeSettings)
        assertFalse(unknown.canManageFeeSettings)
        assertFalse(unknown.canPairAdminTelegram)
        assertFalse(unknown.canReviewPayments)
        assertFalse(unknown.canReviewApplications)
        assertFalse(unknown.canRecordAttendance)
        assertFalse(unknown.canManageBelts)
        assertFalse(unknown.canManageExams)
        assertFalse(unknown.canManageStaff)
        assertFalse(unknown.canManageSchedule)
        assertFalse(unknown.canPublishAnnouncements)
        assertFalse(unknown.canViewReports)
        assertFalse(unknown.canViewAuditTrail)
        assertFalse(unknown.isStudent)
        assertFalse(unknown.canViewOwnPortal)
        assertFalse(unknown.canSubmitPaymentEvidence)

        assertTrue(staffTopLevelDestinations(unknown).isEmpty())
        assertTrue(staffTopLevelDestinations(RolePermissions.forRole(AcademyRole.STUDENT)).isEmpty())

        // Missing or unknown staff role must resolve to UNKNOWN rather than Administrator
        val parsedMissingRole = JsonParsers.parseLoginResponse(
            rawBody = """{"token":"jwt-abc","admin":{"email":"staff@biruk.org","name":"Staff"}}""",
            fallbackEmail = ""
        )
        assertEquals(AcademyRole.UNKNOWN, parsedMissingRole?.resolvedRole())

        val parsedUnknownRole = JsonParsers.parseLoginResponse(
            rawBody = """{"token":"jwt-abc","admin":{"email":"staff@biruk.org","role":"GUEST_USER"}}""",
            fallbackEmail = ""
        )
        assertEquals(AcademyRole.UNKNOWN, parsedUnknownRole?.resolvedRole())
    }

    @Test
    fun `inactive or unverified accounts are rejected at login restore and student portal`() = runTest {
        val storage = InMemorySecTokenStorage()
        val sessionManager = SessionManager(storage)

        // 1. SessionManager.onLoginSuccess rejects inactive, unknown, and identity-less sessions
        val inactiveStaff = AdminSession(
            token = "staff-jwt",
            email = "admin@biruk.org",
            role = "ADMIN",
            accountStatus = "suspended",
            isAccountActive = false
        )
        sessionManager.onLoginSuccess(inactiveStaff, rememberSession = true)
        assertTrue(sessionManager.authState.value is AuthState.Unauthenticated)
        assertNull(storage.loadSession())

        val unknownStaff = AdminSession(
            token = "unknown-jwt",
            email = "x@biruk.org",
            role = "UNKNOWN_ROLE",
            accountStatus = "active",
            isAccountActive = true
        )
        sessionManager.onLoginSuccess(unknownStaff, rememberSession = true)
        assertTrue(sessionManager.authState.value is AuthState.Unauthenticated)
        assertNull(storage.loadSession())

        val unverifiedStudent = AdminSession(
            token = "stu-jwt",
            email = "",
            role = "STUDENT",
            userType = "student",
            studentId = ""
        )
        sessionManager.onLoginSuccess(unverifiedStudent, rememberSession = true)
        assertTrue(sessionManager.authState.value is AuthState.Unauthenticated)
        assertNull(storage.loadSession())

        // 2. Stored inactive session in storage is purged & rejected on restoreSession()
        storage.saveSession(
            AdminSession(
                token = "stale-jwt",
                email = "coach@biruk.org",
                role = "COACH",
                accountStatus = "inactive",
                isAccountActive = false
            )
        )
        sessionManager.restoreSession()
        assertTrue(sessionManager.authState.value is AuthState.Unauthenticated)
        assertNull(storage.loadSession())

        // 3. Repository rejects inactive staff login response before updating session
        val okHttp = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                val req = chain.request()
                val body = when {
                    req.url.encodedPath.endsWith("/student/auth/login") ->
                        """{"token":"jwt-2","student":{"studentId":"BTA-500","fullName":"Dawit","status":"Inactive"}}"""
                    req.url.encodedPath.endsWith("/auth/login") ->
                        """{"token":"jwt-1","admin":{"email":"s@biruk.org","role":"ADMIN","status":"suspended","isActive":false}}"""
                    else -> """{"success":false}"""
                }
                Response.Builder()
                    .request(req).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                    .body(body.toResponseBody("application/json".toMediaType()))
                    .build()
            })
            .build()
        val api = Retrofit.Builder().baseUrl(ApiConfig.BASE_URL).client(okHttp).build().create(BirukApiService::class.java)
        val repo = BirukAcademyRepository(api, sessionManager)

        val staffLoginRes = repo.login("s@biruk.org", "secret123", rememberSession = true)
        assertTrue(staffLoginRes is ApiResult.Error)
        assertEquals(403, (staffLoginRes as ApiResult.Error).statusCode)
        assertTrue(sessionManager.authState.value is AuthState.Unauthenticated)

        val studentLoginRes = repo.studentLogin("BTA-500", "pass123", rememberSession = true)
        assertTrue(studentLoginRes is ApiResult.Error)
        assertEquals(403, (studentLoginRes as ApiResult.Error).statusCode)
        assertTrue(sessionManager.authState.value is AuthState.Unauthenticated)

        // 4. StudentPortalViewModel blocks suspended/inactive student portal data
        val suspendedRepo = SecurityFakeRepository(studentStatusOverride = StudentStatus.INACTIVE)
        val portalVm = StudentPortalViewModel(
            repository = suspendedRepo,
            sessionManager = sessionManager,
            permissions = RolePermissions.forRole(AcademyRole.STUDENT)
        )
        awaitCondition("restricted student portal") { !portalVm.uiState.value.isLoading }
        assertNull(portalVm.uiState.value.portalData)
        assertTrue(portalVm.uiState.value.accountRestrictedMessage?.contains("restricted", ignoreCase = true) == true)
    }

    @Test
    fun `token storage encrypts sessions without plaintext fallback and fails closed when key missing`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val aesKey = generateTestAesKey()
        val storage = AndroidKeystoreTokenStorage(context) { aesKey }
        storage.clearSession()

        val validSession = AdminSession(
            token = "super-secret-jwt-token-987654",
            email = "admin@biruk.org",
            displayName = "Biruk Admin",
            role = "ADMIN",
            userType = "admin"
        )
        storage.saveSession(validSession)

        // Verify DataStore file on disk does not contain plaintext JWT token
        val dataStoreFile = File(context.filesDir, "datastore/biruk_secure_auth.preferences_pb")
        if (dataStoreFile.exists()) {
            val rawDiskContent = dataStoreFile.readBytes().toString(Charsets.UTF_8)
            assertFalse("Token must never be stored in plain text", rawDiskContent.contains("super-secret-jwt-token-987654"))
        }

        // Verify roundtrip restoration succeeds with AES key
        val restored = storage.loadSession()
        assertEquals("super-secret-jwt-token-987654", restored?.token)
        assertEquals(AcademyRole.ADMIN, restored?.resolvedRole())

        // Verify logout/clear removes encrypted session
        storage.clearSession()
        assertNull(storage.loadSession())

        // Verify fail-closed when AES key is unavailable (must NOT fall back to plaintext storage)
        val noKeyStorage = AndroidKeystoreTokenStorage(context) { null }
        var threwSecurityException = false
        try {
            noKeyStorage.saveSession(validSession)
        } catch (_: SecurityException) {
            threwSecurityException = true
        }
        assertTrue("Saving without encryption key must fail closed", threwSecurityException)
        assertNull(storage.loadSession())
    }

    @Test
    fun `login restore and logout lifecycle works end to end for staff and student`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val aesKey = generateTestAesKey()
        val storage = AndroidKeystoreTokenStorage(context) { aesKey }
        storage.clearSession()

        val sessionManager = SessionManager(storage)
        val staffSession = AdminSession(
            token = "staff-roundtrip-jwt",
            email = "master@biruk.org",
            displayName = "Master Tadesse",
            role = "MASTER",
            userType = "admin"
        )
        sessionManager.onLoginSuccess(staffSession, rememberSession = true)
        assertTrue(sessionManager.authState.value is AuthState.Authenticated)

        // Simulate app restart with fresh SessionManager reading from encrypted TokenStorage
        val restartedSessionManager = SessionManager(AndroidKeystoreTokenStorage(context) { aesKey })
        restartedSessionManager.restoreSession()
        val restoredState = restartedSessionManager.authState.value
        assertTrue(restoredState is AuthState.Authenticated)
        assertEquals(AcademyRole.MASTER, (restoredState as AuthState.Authenticated).session.resolvedRole())
        assertEquals("staff-roundtrip-jwt", restoredState.session.token)

        // Verify logout purges session in memory and encrypted storage
        restartedSessionManager.logout()
        assertTrue(restartedSessionManager.authState.value is AuthState.Unauthenticated)
        assertNull(AndroidKeystoreTokenStorage(context) { aesKey }.loadSession())
    }

    @Test
    fun `repository enforces RBAC on protected operations and blocks cross-student and cross-role requests before HTTP`() = runTest {
        // 1. Student cannot call staff endpoints or read/modify another student's profile
        val (studentSessionMgr, studentRepo, studentHttpCount) = createTrackedRepository()
        studentSessionMgr.onLoginSuccess(
            AdminSession(
                token = "stu-jwt",
                email = "BTA-101",
                displayName = "Abebe",
                role = "STUDENT",
                userType = "student",
                studentId = "BTA-101"
            ),
            rememberSession = false
        )
        val s1 = studentRepo.getStudents()
        val s2 = studentRepo.getStudent("BTA-999")
        val s3 = studentRepo.getPaymentSubmissions()
        val s4 = studentRepo.getAdminExams()
        val s5 = studentRepo.getStaffMembers()
        assertTrue(s1 is ApiResult.Error && s1.statusCode == 403)
        assertTrue(s2 is ApiResult.Error && s2.statusCode == 403)
        assertTrue(s3 is ApiResult.Error && s3.statusCode == 403)
        assertTrue(s4 is ApiResult.Error && s4.statusCode == 403)
        assertTrue(s5 is ApiResult.Error && s5.statusCode == 403)
        assertEquals("Blocked student requests must never hit HTTP layer", 0, studentHttpCount.get())

        // 2. Coach cannot register students, approve applications, manage staff, or schedule fees
        val (coachSessionMgr, coachRepo, coachHttpCount) = createTrackedRepository()
        coachSessionMgr.onLoginSuccess(
            AdminSession(token = "coach-jwt", email = "coach@biruk.org", role = "COACH"),
            rememberSession = false
        )
        val regReq = RegisterStudentRequest(
            fullName = "A",
            phone = "+251911000111",
            dateOfBirth = "2010-01-01",
            gender = "Male",
            emergencyContact = "Parent",
            emergencyPhone = "+251911000999",
            notes = ""
        )
        val examDraft = AdminExamDraft(
            title = "T",
            category = "Theory",
            targetBelt = "White Belt",
            instructions = "Answer all questions"
        )
        assertEquals(403, (coachRepo.registerStudent(regReq) as ApiResult.Error).statusCode)
        assertEquals(403, (coachRepo.approveStudentApplication("app-1") as ApiResult.Error).statusCode)
        assertEquals(403, (coachRepo.createStaffMember(StaffMemberRequest("X", "x@biruk.org")) as ApiResult.Error).statusCode)
        assertEquals(403, (coachRepo.scheduleFeeChange(ScheduleFeeRequest(1500.0, "2026-12-30")) as ApiResult.Error).statusCode)
        assertEquals(403, (coachRepo.createAdminExam(examDraft) as ApiResult.Error).statusCode)
        assertEquals(0, coachHttpCount.get())

        // 3. Accountant cannot create exams, record attendance, or register students
        val (acctSessionMgr, acctRepo, acctHttpCount) = createTrackedRepository()
        acctSessionMgr.onLoginSuccess(
            AdminSession(token = "acct-jwt", email = "acct@biruk.org", role = "ACCOUNTANT"),
            rememberSession = false
        )
        val attReq = RecordAttendanceRequest(
            date = "2026-12-17",
            sessionName = "Evening",
            records = listOf(AttendanceMarkItem(studentId = "BTA-101", status = AttendanceStatus.PRESENT))
        )
        assertEquals(403, (acctRepo.createAdminExam(examDraft) as ApiResult.Error).statusCode)
        assertEquals(403, (acctRepo.recordAdminAttendance(attReq) as ApiResult.Error).statusCode)
        assertEquals(403, (acctRepo.registerStudent(regReq) as ApiResult.Error).statusCode)
        assertEquals(0, acctHttpCount.get())

        // 4. Registration Officer cannot review payments or suspend/terminate students
        val (regSessionMgr, regRepo, regHttpCount) = createTrackedRepository()
        regSessionMgr.onLoginSuccess(
            AdminSession(token = "reg-jwt", email = "reg@biruk.org", role = "REGISTRATION_OFFICER"),
            rememberSession = false
        )
        assertEquals(403, (regRepo.decidePaymentSubmission("pay-1", approved = true) as ApiResult.Error).statusCode)
        assertEquals(403, (regRepo.updateStudentStatus("BTA-101", StudentStatus.INACTIVE) as ApiResult.Error).statusCode)
        assertEquals(0, regHttpCount.get())
    }

    @Test
    fun `authenticated shell blocks unknown and inactive sessions and shows sign out button`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val storage = InMemorySecTokenStorage()
        val sessionManager = SessionManager(storage)
        val unknownSession = AdminSession(token = "unk-jwt", email = "unknown@biruk.org", role = "GUEST")
        val container = AppContainer(
            context = context,
            customSessionManager = sessionManager,
            customRepository = SecurityFakeRepository()
        )

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                AuthenticatedShell(appContainer = container, session = unknownSession)
            }
        }

        composeTestRule.onNodeWithTag("restricted_access_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("restricted_access_primary_button").assertIsDisplayed()
        composeTestRule.onNodeWithText("Sign Out").assertIsDisplayed()
    }

    @Test
    fun `staff nav guard blocks unauthorized direct route navigation for restricted roles`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val storage = InMemorySecTokenStorage()
        val sessionManager = SessionManager(storage)
        val coachSession = AdminSession(token = "coach-jwt", email = "coach@biruk.org", role = "COACH")
        runBlocking {
            sessionManager.onLoginSuccess(coachSession, rememberSession = false)
        }
        val container = AppContainer(
            context = context,
            customSessionManager = sessionManager,
            customRepository = SecurityFakeRepository()
        )

        lateinit var testNavController: NavHostController
        composeTestRule.setContent {
            BirukTaekwondoTheme {
                testNavController = rememberNavController()
                StaffPortalShell(
                    appContainer = container,
                    session = coachSession,
                    navController = testNavController
                )
            }
        }
        composeTestRule.waitForIdle()

        // Navigate directly to a forbidden Admin-only route
        composeTestRule.runOnUiThread {
            testNavController.navigate(AppRoutes.ROUTE_STAFF_MGMT)
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("restricted_access_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("Permission Required").assertIsDisplayed()
    }

    @Test
    fun `admin exams viewmodel permits super admin academy admin admin and master while blocking others`() {
        val repo = SecurityFakeRepository()
        val allowedRoles = listOf(
            AcademyRole.SUPER_ADMIN,
            AcademyRole.ACADEMY_ADMIN,
            AcademyRole.ADMIN,
            AcademyRole.MASTER
        )
        for (role in allowedRoles) {
            val vm = AdminExamsViewModel(repo, RolePermissions.forRole(role))
            assertTrue("Expected $role to manage exams", vm.uiState.value.canManageExams)
        }

        val deniedRoles = listOf(
            AcademyRole.COACH,
            AcademyRole.ACCOUNTANT,
            AcademyRole.REGISTRATION_OFFICER,
            AcademyRole.STUDENT,
            AcademyRole.UNKNOWN
        )
        for (role in deniedRoles) {
            val vm = AdminExamsViewModel(repo, RolePermissions.forRole(role))
            assertFalse("Expected $role to be denied exam management", vm.uiState.value.canManageExams)
            vm.loadExams()
            assertTrue(vm.uiState.value.errorMessage?.contains("Access denied", ignoreCase = true) == true)
        }
    }

    // -----------------------------------------------------------------------
    // TASK 2: ROLE-BASED DASHBOARDS & NAVIGATION FOR ALL 6 ROLES
    // -----------------------------------------------------------------------

    @Test
    fun `admin role sees full navigation and complete academy management dashboard`() {
        val perms = RolePermissions.forRole(AcademyRole.ADMIN)
        val destTags = staffTopLevelDestinations(perms).map { it.testTag }
        assertEquals(listOf("nav_dashboard", "nav_students", "nav_register", "nav_fees", "nav_settings"), destTags)

        val repo = SecurityFakeRepository()
        val vm = DashboardViewModel(repo, perms)
        composeTestRule.setContent {
            BirukTaekwondoTheme {
                DashboardScreen(
                    viewModel = vm,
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
        awaitCondition("admin dashboard loaded") { !vm.uiState.value.isLoading }

        composeTestRule.onNodeWithTag("dashboard_role_badge").assertIsDisplayed()
        composeTestRule.onNodeWithText("Complete Academy Management").assertIsDisplayed()
        composeTestRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("kpi_pending_applications"))
        composeTestRule.onNodeWithTag("kpi_pending_applications").assertIsDisplayed()
        composeTestRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("kpi_pending_payments"))
        composeTestRule.onNodeWithTag("kpi_pending_payments").assertIsDisplayed()

        val expectedActions = listOf(
            "qa_applications", "qa_payments", "qa_admin_exams", "qa_attendance_mgmt",
            "qa_belt_mgmt", "qa_schedule_mgmt", "qa_staff_mgmt", "qa_bank_accounts",
            "qa_reports_mgmt", "qa_register", "qa_bulk_import"
        )
        for (tag in expectedActions) {
            composeTestRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag(tag))
            composeTestRule.onAllNodesWithTag(tag).assertCountEquals(1)
        }
    }

    @Test
    fun `master role sees oversight coaching exams belts and reports without staff or finance review`() {
        val perms = RolePermissions.forRole(AcademyRole.MASTER)
        val destTags = staffTopLevelDestinations(perms).map { it.testTag }
        assertEquals(listOf("nav_dashboard", "nav_students", "nav_fees", "nav_settings"), destTags)

        val repo = SecurityFakeRepository()
        val vm = DashboardViewModel(repo, perms)
        composeTestRule.setContent {
            BirukTaekwondoTheme {
                DashboardScreen(
                    viewModel = vm,
                    adminName = "Master Dawit",
                    showEthiopianCalendar = true,
                    onNavigateToStudents = {},
                    onNavigateToRegister = {},
                    onNavigateToFees = {},
                    onNavigateToSettings = {},
                    onOpenStudentProfile = {}
                )
            }
        }
        awaitCondition("master dashboard loaded") { !vm.uiState.value.isLoading }

        composeTestRule.onNodeWithText("Academy Oversight & Coaching").assertIsDisplayed()
        val masterActions = listOf("qa_admin_exams", "qa_attendance_mgmt", "qa_belt_mgmt", "qa_schedule_mgmt", "qa_reports_mgmt")
        for (tag in masterActions) {
            composeTestRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag(tag))
            composeTestRule.onAllNodesWithTag(tag).assertCountEquals(1)
        }

        // Restricted from Master
        composeTestRule.onAllNodesWithTag("qa_applications").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("qa_payments").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("qa_staff_mgmt").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("qa_register").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("qa_bank_accounts").assertCountEquals(0)
    }

    @Test
    fun `coach role sees attendance and read-only timetable without restricted admin actions`() {
        val perms = RolePermissions.forRole(AcademyRole.COACH)
        val destTags = staffTopLevelDestinations(perms).map { it.testTag }
        assertEquals(listOf("nav_dashboard", "nav_students", "nav_fees", "nav_settings"), destTags)

        val repo = SecurityFakeRepository()
        val vm = DashboardViewModel(repo, perms)
        composeTestRule.setContent {
            BirukTaekwondoTheme {
                DashboardScreen(
                    viewModel = vm,
                    adminName = "Coach Hanna",
                    showEthiopianCalendar = true,
                    onNavigateToStudents = {},
                    onNavigateToRegister = {},
                    onNavigateToFees = {},
                    onNavigateToSettings = {},
                    onOpenStudentProfile = {}
                )
            }
        }
        awaitCondition("coach dashboard loaded") { !vm.uiState.value.isLoading }

        composeTestRule.onNodeWithText("Attendance, Training & Progress").assertIsDisplayed()
        composeTestRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("qa_attendance_mgmt"))
        composeTestRule.onAllNodesWithTag("qa_attendance_mgmt").assertCountEquals(1)
        composeTestRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("qa_schedule_mgmt"))
        composeTestRule.onAllNodesWithTag("qa_schedule_mgmt").assertCountEquals(1)

        composeTestRule.onAllNodesWithTag("qa_admin_exams").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("qa_belt_mgmt").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("qa_staff_mgmt").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("qa_applications").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("qa_payments").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("qa_register").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("qa_reports_mgmt").assertCountEquals(0)
    }

    @Test
    fun `coach sees read-only notice on schedule management screen and cannot create sessions`() {
        val repo = SecurityFakeRepository()
        val scheduleVm = AdminScheduleManagementViewModel(
            repository = repo,
            permissions = RolePermissions.forRole(AcademyRole.COACH)
        )
        composeTestRule.setContent {
            BirukTaekwondoTheme {
                AdminScheduleManagementScreen(viewModel = scheduleVm, onBack = {})
            }
        }
        awaitCondition("coach schedule loaded") { !scheduleVm.uiState.value.isLoading }

        composeTestRule.onNodeWithTag("schedule_readonly_notice").assertIsDisplayed()
        composeTestRule.onAllNodesWithTag("schedule_add_button").assertCountEquals(0)
        scheduleVm.addSession()
        assertTrue(scheduleVm.uiState.value.errorMessage?.contains("Admin or Master", ignoreCase = true) == true)
    }

    @Test
    fun `registration officer role sees registration and bulk import without finance or grading`() {
        val perms = RolePermissions.forRole(AcademyRole.REGISTRATION_OFFICER)
        val destTags = staffTopLevelDestinations(perms).map { it.testTag }
        assertEquals(listOf("nav_dashboard", "nav_students", "nav_register", "nav_fees", "nav_settings"), destTags)

        val repo = SecurityFakeRepository()
        val vm = DashboardViewModel(repo, perms)
        composeTestRule.setContent {
            BirukTaekwondoTheme {
                DashboardScreen(
                    viewModel = vm,
                    adminName = "Officer Meron",
                    showEthiopianCalendar = true,
                    onNavigateToStudents = {},
                    onNavigateToRegister = {},
                    onNavigateToFees = {},
                    onNavigateToSettings = {},
                    onOpenStudentProfile = {}
                )
            }
        }
        awaitCondition("reg officer dashboard loaded") { !vm.uiState.value.isLoading }

        composeTestRule.onNodeWithText("Admissions & Student Profiles").assertIsDisplayed()
        composeTestRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("qa_register"))
        composeTestRule.onAllNodesWithTag("qa_register").assertCountEquals(1)
        composeTestRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("qa_bulk_import"))
        composeTestRule.onAllNodesWithTag("qa_bulk_import").assertCountEquals(1)

        composeTestRule.onAllNodesWithTag("qa_payments").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("qa_bank_accounts").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("qa_admin_exams").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("qa_attendance_mgmt").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("qa_belt_mgmt").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("qa_staff_mgmt").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("qa_reports_mgmt").assertCountEquals(0)
    }

    @Test
    fun `accountant role sees fees payments bank accounts and reports without exams or attendance`() {
        val perms = RolePermissions.forRole(AcademyRole.ACCOUNTANT)
        val destTags = staffTopLevelDestinations(perms).map { it.testTag }
        assertEquals(listOf("nav_dashboard", "nav_students", "nav_fees", "nav_settings"), destTags)

        val repo = SecurityFakeRepository()
        val vm = DashboardViewModel(repo, perms)
        composeTestRule.setContent {
            BirukTaekwondoTheme {
                DashboardScreen(
                    viewModel = vm,
                    adminName = "Accountant Kidist",
                    showEthiopianCalendar = true,
                    onNavigateToStudents = {},
                    onNavigateToRegister = {},
                    onNavigateToFees = {},
                    onNavigateToSettings = {},
                    onOpenStudentProfile = {}
                )
            }
        }
        awaitCondition("accountant dashboard loaded") { !vm.uiState.value.isLoading }

        composeTestRule.onNodeWithText("Fees, Verification & Finance").assertIsDisplayed()
        composeTestRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("kpi_pending_payments"))
        composeTestRule.onNodeWithTag("kpi_pending_payments").assertIsDisplayed()
        composeTestRule.onAllNodesWithTag("kpi_pending_applications").assertCountEquals(0)

        composeTestRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("qa_payments"))
        composeTestRule.onAllNodesWithTag("qa_payments").assertCountEquals(1)
        composeTestRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("qa_bank_accounts"))
        composeTestRule.onAllNodesWithTag("qa_bank_accounts").assertCountEquals(1)
        composeTestRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("qa_reports_mgmt"))
        composeTestRule.onAllNodesWithTag("qa_reports_mgmt").assertCountEquals(1)

        // Exams & Alerts must NOT be exposed to Accountant
        composeTestRule.onAllNodesWithTag("qa_admin_exams").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("qa_applications").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("qa_attendance_mgmt").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("qa_belt_mgmt").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("qa_staff_mgmt").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("qa_register").assertCountEquals(0)
    }

    @Test
    fun `student role opens student portal shell with profile attendance fees schedule and belt progress`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val storage = InMemorySecTokenStorage()
        val sessionManager = SessionManager(storage)
        val studentSession = AdminSession(
            token = "stu-jwt-portal",
            email = "BTA-101",
            displayName = "Abebe Bikila",
            role = "STUDENT",
            userType = "student",
            studentId = "BTA-101"
        )
        runBlocking {
            sessionManager.onLoginSuccess(studentSession, rememberSession = false)
        }
        val container = AppContainer(
            context = context,
            customSessionManager = sessionManager,
            customRepository = SecurityFakeRepository()
        )

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                AuthenticatedShell(appContainer = container, session = studentSession)
            }
        }
        awaitCondition("student portal shell loaded") {
            composeTestRule.onAllNodesWithTag("student_nav_home").fetchSemanticsNodes().isNotEmpty()
        }

        // Verify student bottom bar destinations (4 simplified portal tabs) and zero staff/training destinations
        composeTestRule.onNodeWithTag("student_nav_home").assertIsDisplayed()
        composeTestRule.onNodeWithTag("student_nav_progress").assertIsDisplayed()
        composeTestRule.onNodeWithTag("student_nav_payments").assertIsDisplayed()
        composeTestRule.onNodeWithTag("student_nav_profile").assertIsDisplayed()
        composeTestRule.onAllNodesWithTag("student_nav_training").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("nav_dashboard").assertCountEquals(0)

        // Navigate across tabs to confirm Progress, Payments, and Profile render
        composeTestRule.onNodeWithTag("student_nav_progress").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("student_progress_hub_list")
            .performScrollToNode(hasTestTag("student_progress_belt_card"))
        composeTestRule.onNodeWithTag("student_progress_belt_card").assertIsDisplayed()

        composeTestRule.onNodeWithTag("student_nav_payments").performClick()
        composeTestRule.waitForIdle()
        assertTrue(composeTestRule.onAllNodesWithText("Fee", substring = true).fetchSemanticsNodes().isNotEmpty())

        composeTestRule.onNodeWithTag("student_nav_profile").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Abebe Bikila", substring = true).assertIsDisplayed()
    }
}

private class InMemorySecTokenStorage : TokenStorage {
    private var saved: AdminSession? = null
    private val calFlow = MutableStateFlow(true)

    override suspend fun saveSession(session: AdminSession) {
        saved = session
    }

    override suspend fun loadSession(): AdminSession? = saved

    override suspend fun clearSession() {
        saved = null
    }

    override fun observeEthiopianCalendarEnabled(): Flow<Boolean> = calFlow

    override suspend fun setEthiopianCalendarEnabled(enabled: Boolean) {
        calFlow.value = enabled
    }
}

private class SecurityFakeRepository(
    private val studentStatusOverride: StudentStatus = StudentStatus.ACTIVE
) : AcademyRepository {

    private val student = Student(
        studentId = "BTA-101",
        fullName = "Abebe Bikila",
        phone = "+251911000111",
        belt = "Blue Belt",
        status = studentStatusOverride,
        registrationDate = "2026-11-01"
    )

    override suspend fun login(email: String, password: String, rememberSession: Boolean): ApiResult<AdminSession> =
        ApiResult.Success(AdminSession(token = "staff-jwt", email = email, role = "ADMIN"))

    override suspend fun getStudentPortal(): ApiResult<StudentPortalData> = ApiResult.Success(
        StudentPortalData(
            student = student,
            monthlyFee = 1200.0,
            monthlyFeeStatus = "Paid",
            currentBillingPeriod = "Tahsas 2019 E.C.",
            attendanceSummary = "92% (22/24)",
            trainingSchedule = listOf(
                TrainingScheduleItem(
                    id = "sched-1",
                    dayOfWeek = "Mon / Wed / Fri",
                    timeRange = "17:00 - 18:30",
                    groupName = "Blue & Red Belts",
                    coach = "Coach Hanna",
                    location = "Main Dojang"
                )
            ),
            attendanceRecords = listOf(
                StudentAttendanceEntry(
                    id = "att-1",
                    date = "2026-12-15",
                    status = "PRESENT",
                    sessionName = "Blue & Red Belts",
                    notes = "Good form"
                )
            )
        )
    )

    override suspend fun getStudents(page: Int, limit: Int, search: String?, status: StudentStatus?): ApiResult<StudentsPage> =
        ApiResult.Success(StudentsPage(students = listOf(student), total = 1, activeCount = 1, inactiveCount = 0, page = 1, limit = limit, totalPages = 1))

    override suspend fun getStudent(studentId: String): ApiResult<Student> = ApiResult.Success(student)
    override suspend fun registerStudent(request: RegisterStudentRequest): ApiResult<Student> = ApiResult.Success(student)
    override suspend fun updateStudent(studentId: String, request: UpdateStudentRequest): ApiResult<Student> = ApiResult.Success(student)
    override suspend fun getFeeSettings(): ApiResult<FeeSettings> = ApiResult.Success(FeeSettings(currentFee = 1200.0))
    override suspend fun scheduleFeeChange(request: ScheduleFeeRequest): ApiResult<FeeSettings> = getFeeSettings()
    override suspend fun cancelPendingFeeChange(): ApiResult<FeeSettings> = getFeeSettings()
    override suspend fun getStudentApplications(): ApiResult<List<StudentApplication>> = ApiResult.Success(emptyList())
    override suspend fun getPaymentSubmissions(): ApiResult<List<PaymentSubmission>> = ApiResult.Success(emptyList())
    override suspend fun getAdminExams(): ApiResult<List<OnlineExam>> = ApiResult.Success(emptyList())
    override suspend fun getStudentExams(): ApiResult<List<OnlineExam>> = ApiResult.Success(emptyList())
    override suspend fun getStudentExamResults(): ApiResult<List<StudentExamResult>> = ApiResult.Success(emptyList())
    override suspend fun getStudentNotifications(): ApiResult<List<AcademyNotification>> = ApiResult.Success(emptyList())
    override suspend fun getAdminSchedule(): ApiResult<List<TrainingScheduleItem>> = ApiResult.Success(
        listOf(
            TrainingScheduleItem(
                id = "sched-1",
                dayOfWeek = "Mon / Wed / Fri",
                timeRange = "17:00 - 18:30",
                groupName = "Blue & Red Belts",
                coach = "Coach Hanna",
                location = "Main Dojang"
            )
        )
    )
    override suspend fun getEthiopianCalendar(): ApiResult<EthiopianCalendarInfo> =
        ApiResult.Success(EthiopianCalendarInfo(formattedDate = "Tahsas 8, 2019 E.C.", day = 8, month = 4, monthName = "Tahsas", year = 2019))
    override suspend fun getHealth(): ApiResult<HealthStatus> = ApiResult.Success(HealthStatus(isHealthy = true, status = "ok"))
}
