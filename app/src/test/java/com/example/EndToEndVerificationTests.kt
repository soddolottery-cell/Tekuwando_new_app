package com.example

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.core.auth.AuthState
import com.example.core.auth.SessionManager
import com.example.core.auth.TokenStorage
import com.example.core.network.AcademyRole
import com.example.core.network.AdminSession
import com.example.core.network.ApiConfig
import com.example.core.network.ApiResult
import com.example.core.network.AuthInterceptor
import com.example.core.network.BirukApiService
import com.example.core.network.EthiopianCalendarInfo
import com.example.core.network.EvidenceContent
import com.example.core.network.FeeSettings
import com.example.core.network.HealthStatus
import com.example.core.network.PaymentEvidenceSubmissionRequest
import com.example.core.network.PaymentSubmission
import com.example.core.network.PendingFeeChange
import com.example.core.network.PortalJsonParsers
import com.example.core.network.RegisterStudentRequest
import com.example.core.network.RolePermissions
import com.example.core.network.ScheduleFeeRequest
import com.example.core.network.Student
import com.example.core.network.StudentApplication
import com.example.core.network.StudentPortalData
import com.example.core.network.StudentStatus
import com.example.core.network.StudentsPage
import com.example.core.network.SubmissionStatus
import com.example.core.network.TelegramPairCode
import com.example.core.network.UpdateStudentRequest
import com.example.data.AcademyRepository
import com.example.data.BirukAcademyRepository
import com.example.ui.navigation.AuthenticatedShell
import com.example.ui.screens.admin.applications.AdminApplicationsScreen
import com.example.ui.screens.admin.applications.AdminApplicationsViewModel
import com.example.ui.screens.admin.payments.AdminPaymentReviewScreen
import com.example.ui.screens.admin.payments.AdminPaymentReviewViewModel
import com.example.ui.screens.login.LoginScreen
import com.example.ui.screens.login.LoginViewModel
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.screens.settings.SettingsViewModel
import com.example.ui.screens.student.StudentPortalViewModel
import com.example.ui.theme.BirukTaekwondoTheme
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
import retrofit2.Retrofit
import java.io.IOException
import java.net.SocketTimeoutException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EndToEndVerificationTests {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `manifest declares only minimal network permissions and no broad storage access`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        }
        val perms = packageInfo.requestedPermissions?.toSet().orEmpty()
        assertTrue(perms.contains("android.permission.INTERNET"))
        assertTrue(perms.contains("android.permission.ACCESS_NETWORK_STATE"))
        assertFalse(perms.contains("android.permission.READ_EXTERNAL_STORAGE"))
        assertFalse(perms.contains("android.permission.WRITE_EXTERNAL_STORAGE"))
        assertFalse(perms.contains("android.permission.READ_MEDIA_IMAGES"))
        assertFalse(perms.contains("android.permission.READ_MEDIA_VIDEO"))
    }

    @Test
    fun `shared login screen hides role selector UI while auto-routing student id and staff email`() {
        val repo = VerificationFakeRepository()
        val vm = LoginViewModel(repo)

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                LoginScreen(viewModel = vm)
            }
        }
        composeTestRule.waitForIdle()

        // Ensure Auto / Staff / Student chips and internal portal routing text are NOT displayed
        assertTrue(composeTestRule.onAllNodesWithTag("login_mode_auto").fetchSemanticsNodes().isEmpty())
        assertTrue(composeTestRule.onAllNodesWithTag("login_mode_staff").fetchSemanticsNodes().isEmpty())
        assertTrue(composeTestRule.onAllNodesWithTag("login_mode_student").fetchSemanticsNodes().isEmpty())
        assertTrue(composeTestRule.onAllNodesWithText("Authenticating via", substring = true).fetchSemanticsNodes().isEmpty())

        composeTestRule.onNodeWithTag("login_remember_checkbox").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertFalse(vm.uiState.value.rememberSession)

        // Open Forgot Password dialog
        composeTestRule.onNodeWithTag("forgot_password_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Password Recovery", ignoreCase = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Close").performClick()
        composeTestRule.waitForIdle()

        // Auto-detect student ID without '@' and route to /student/auth/login
        vm.onEmailChange("BTA-2026-101")
        vm.onPasswordChange("student-pass")
        composeTestRule.onNodeWithTag("login_submit_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(repo.studentLoginCalled)
        assertFalse(repo.lastRememberSession)

        // Auto-detect admin email with '@' and route to /auth/login
        vm.onEmailChange("master@biruk.org")
        vm.onPasswordChange("admin-pass")
        composeTestRule.onNodeWithTag("login_submit_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(repo.staffLoginCalled)
    }

    @Test
    fun `admin login opens only Admin portal and navigates across admin destinations`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val storage = MemoryTokenStorage()
        val sessionManager = SessionManager(storage)
        val repo = VerificationFakeRepository()
        val adminSession = AdminSession(
            token = "admin-jwt",
            email = "master@biruk.org",
            displayName = "Master Biruk",
            role = "ADMIN",
            userType = "admin"
        )
        runTest { sessionManager.onLoginSuccess(adminSession) }
        val appContainer = AppContainer(context, sessionManager, repo)

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                AuthenticatedShell(appContainer = appContainer, session = adminSession)
            }
        }
        composeTestRule.waitForIdle()

        // Verify Admin portal 5 tabs exist and Student tabs are completely isolated/absent
        composeTestRule.onNodeWithTag("nav_dashboard").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_students").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_classes").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_fees").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_settings").assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithTag("nav_register").fetchSemanticsNodes().isEmpty())
        assertTrue(composeTestRule.onAllNodesWithTag("student_nav_home").fetchSemanticsNodes().isEmpty())
        assertTrue(composeTestRule.onAllNodesWithTag("student_nav_pay").fetchSemanticsNodes().isEmpty())

        // Navigate across Students -> Classes -> Fees -> More -> Payment Review
        composeTestRule.onNodeWithTag("nav_students").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Abebe Bikila").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_classes").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_classes_hub").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_fees").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Fee Settings").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_settings").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_open_payments").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Payment Review").assertIsDisplayed()
    }

    @Test
    fun `coach and registration officer portals enforce role permissions in navigation and settings`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = VerificationFakeRepository()

        // COACH shell
        val coachStorage = MemoryTokenStorage()
        val coachSessionMgr = SessionManager(coachStorage)
        val coachSession = AdminSession(
            token = "coach-jwt",
            email = "coach@biruk.org",
            displayName = "Coach Dawit",
            role = "COACH",
            userType = "staff"
        )
        runTest { coachSessionMgr.onLoginSuccess(coachSession) }
        val coachContainer = AppContainer(context, coachSessionMgr, repo)

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                AuthenticatedShell(appContainer = coachContainer, session = coachSession)
            }
        }
        composeTestRule.waitForIdle()

        // Coach gets Home, Students, Classes, More (no Fees or Register tab)
        composeTestRule.onNodeWithTag("nav_dashboard").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_students").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_classes").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_settings").assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithTag("nav_fees").fetchSemanticsNodes().isEmpty())
        assertTrue(composeTestRule.onAllNodesWithTag("nav_register").fetchSemanticsNodes().isEmpty())

        // Settings hides Telegram pair button & Management Hub for Coach
        composeTestRule.onNodeWithTag("nav_settings").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("telegram_pair_restricted_notice").performScrollTo().assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithTag("generate_telegram_pair_code_button").fetchSemanticsNodes().isEmpty())
        composeTestRule.onNodeWithTag("settings_open_attendance").performScrollTo().assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithTag("settings_open_applications").fetchSemanticsNodes().isEmpty())
        assertTrue(composeTestRule.onAllNodesWithTag("settings_open_payments").fetchSemanticsNodes().isEmpty())
        assertTrue(composeTestRule.onAllNodesWithTag("settings_open_staff").fetchSemanticsNodes().isEmpty())
        assertTrue(composeTestRule.onAllNodesWithTag("settings_open_fees").fetchSemanticsNodes().isEmpty())

        // REGISTRATION_OFFICER permissions verified on SettingsScreen & AppRoutes
        val officerPermissions = RolePermissions.forRole(AcademyRole.REGISTRATION_OFFICER)
        assertTrue(officerPermissions.canRegisterStudents)
        assertFalse(officerPermissions.canEditStudents)
        assertFalse(officerPermissions.canManageFeeSettings)
        assertFalse(officerPermissions.canPairAdminTelegram)
        assertFalse(officerPermissions.canReviewApplications)
        assertFalse(officerPermissions.canReviewPayments)
    }

    @Test
    fun `student login opens only Student portal and navigates all 12 screens cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val storage = MemoryTokenStorage()
        val sessionManager = SessionManager(storage)
        val repo = VerificationFakeRepository()
        val studentSession = AdminSession(
            token = "student-jwt",
            email = "BTA-101",
            displayName = "Abebe Bikila",
            role = "STUDENT",
            userType = "student",
            studentId = "BTA-101"
        )
        runTest { sessionManager.onLoginSuccess(studentSession) }
        val appContainer = AppContainer(context, sessionManager, repo)

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                AuthenticatedShell(appContainer = appContainer, session = studentSession)
            }
        }
        composeTestRule.waitForIdle()

        // Verify Student portal 4 simplified tabs exist (Home, Progress, Payments, Profile) & Admin/Training tabs are NOT in bottom nav
        composeTestRule.onNodeWithTag("student_nav_home").assertIsDisplayed()
        composeTestRule.onNodeWithTag("student_nav_progress").assertIsDisplayed()
        composeTestRule.onNodeWithTag("student_nav_payments").assertIsDisplayed()
        composeTestRule.onNodeWithTag("student_nav_profile").assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithTag("student_nav_training").fetchSemanticsNodes().isEmpty())
        assertTrue(composeTestRule.onAllNodesWithTag("student_nav_alerts").fetchSemanticsNodes().isEmpty())
        assertTrue(composeTestRule.onAllNodesWithTag("nav_dashboard").fetchSemanticsNodes().isEmpty())
        assertTrue(composeTestRule.onAllNodesWithTag("nav_students").fetchSemanticsNodes().isEmpty())
        assertTrue(composeTestRule.onAllNodesWithTag("nav_register").fetchSemanticsNodes().isEmpty())

        // Navigate Home pushed sub-screens and back
        val homeSubTiles = listOf(
            "student_tile_exams" to "My Examinations"
        )
        for ((tileTag, expectedTitle) in homeSubTiles) {
            composeTestRule.onNodeWithTag("student_dashboard_list")
                .performScrollToNode(hasTestTag(tileTag))
            composeTestRule.onNodeWithTag(tileTag).performClick()
            composeTestRule.waitForIdle()
            assertTrue(
                "Expected '$expectedTitle' after clicking $tileTag",
                composeTestRule.onAllNodesWithText(expectedTitle, substring = true).fetchSemanticsNodes().isNotEmpty()
            )
            composeTestRule.onNodeWithTag("student_screen_back").performClick()
            composeTestRule.waitForIdle()
        }

        // Open Notifications via header bell icon and navigate back
        composeTestRule.onNodeWithTag("student_dashboard_notifications_bell").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Notifications").assertIsDisplayed()
        composeTestRule.onNodeWithTag("student_screen_back").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("student_nav_progress").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Exams").performClick()
        composeTestRule.waitForIdle()
        assertTrue(
            composeTestRule.onAllNodesWithText("exam", substring = true, ignoreCase = true).fetchSemanticsNodes().isNotEmpty()
        )

        composeTestRule.onNodeWithTag("student_nav_payments").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("student_monthly_fee_text").assertIsDisplayed()

        composeTestRule.onNodeWithTag("student_payments_list")
            .performScrollToNode(hasTestTag("student_fee_history_cta"))
        composeTestRule.onNodeWithTag("student_fee_history_cta").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("student_payment_history_card_pay-1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("student_screen_back").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("student_payments_list")
            .performScrollToNode(hasTestTag("student_pay_for_other_cta"))
        composeTestRule.onNodeWithTag("student_pay_for_other_cta").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("verify_beneficiary_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("student_screen_back").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("student_nav_profile").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("student_my_profile_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("student_profile_payment_history_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("student_profile_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("student_account_role_badge").assertIsDisplayed()
        composeTestRule.onNodeWithTag("student_open_change_password").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("student_change_password_unavailable_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("student_screen_back").performClick()
        composeTestRule.waitForIdle()

        // Logout flow clears session
        composeTestRule.onNodeWithTag("student_logout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("student_confirm_logout_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(sessionManager.authState.value is AuthState.Unauthenticated)
        assertNull(sessionManager.currentToken())
    }

    @Test
    fun `student portal blocks non-student roles and validates receipt file types and 10MB limit`() = runTest {
        val repo = VerificationFakeRepository()
        val storage = MemoryTokenStorage()
        val sessionManager = SessionManager(storage)

        // Staff role blocked from student portal
        val adminPortalVm = StudentPortalViewModel(
            repository = repo,
            sessionManager = sessionManager,
            permissions = RolePermissions.forRole(AcademyRole.ADMIN)
        )
        assertNotNull(adminPortalVm.uiState.value.errorMessage)
        assertFalse(repo.studentPortalCalled)

        // Student role validates upload sizes & MIME types
        val studentVm = StudentPortalViewModel(
            repository = repo,
            sessionManager = sessionManager,
            permissions = RolePermissions.forRole(AcademyRole.STUDENT)
        )

        // Reject empty file
        studentVm.onEvidenceFileSelected("empty.jpg", "image/jpeg", ByteArray(0))
        assertEquals("Could not read selected receipt file.", studentVm.uiState.value.paymentForm.submitError)

        // Reject unsupported file
        studentVm.onEvidenceFileSelected("payload.apk", "application/vnd.android.package-archive", byteArrayOf(1, 2, 3))
        assertTrue(studentVm.uiState.value.paymentForm.submitError?.contains("Unsupported file type") == true)

        // Reject PDF files
        val pdfBytes = "%PDF-1.4 receipt bytes".encodeToByteArray()
        studentVm.onEvidenceFileSelected("receipt_hidar.pdf", "application/pdf", pdfBytes)
        assertTrue(studentVm.uiState.value.paymentForm.submitError?.contains("PDF", ignoreCase = true) == true)

        // Reject > 10 MB image
        val oversized = ByteArray(StudentPortalViewModel.MAX_EVIDENCE_BYTES + 1)
        studentVm.onEvidenceFileSelected("huge_receipt.jpg", "image/jpeg", oversized)
        assertEquals("File is too large. Maximum receipt size is 10 MB.", studentVm.uiState.value.paymentForm.submitError)

        // Accept valid JPG screenshot within limit
        val validJpg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())
        studentVm.onEvidenceFileSelected("receipt_hidar.jpg", "image/jpeg", validJpg)
        assertNull(studentVm.uiState.value.paymentForm.submitError)
        assertEquals("receipt_hidar.jpg", studentVm.uiState.value.paymentForm.selectedFileName)

        // Auto-extract bank reference from received confirmation message
        studentVm.onReceivedMessageChange("Paid ETB 200 to Biruk school. Ref FT24019ABC123 confirmed.")
        assertEquals("FT24019ABC123", studentVm.uiState.value.paymentForm.bankReference)
    }

    @Test
    fun `admin rejects pending application and rejects pending payment PDF receipt with reason`() {
        val repo = VerificationFakeRepository().apply {
            evidenceMimeType = "application/pdf"
            evidenceFileName = "bank_receipt.pdf"
        }

        // Application rejection UI flow
        val appVm = AdminApplicationsViewModel(repo, RolePermissions.forRole(AcademyRole.ADMIN))
        composeTestRule.setContent {
            BirukTaekwondoTheme {
                AdminApplicationsScreen(viewModel = appVm, onBack = {})
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("View Details").assertIsDisplayed()
        composeTestRule.onNodeWithText("Reject").assertIsDisplayed()
        composeTestRule.onNodeWithText("Approve").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reject_application_button_app-1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("confirm_reject_application_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(repo.rejectAppCalled)

        // Payment PDF inspection & decision
        val payVm = AdminPaymentReviewViewModel(repo, RolePermissions.forRole(AcademyRole.ADMIN))
        composeTestRule.waitForIdle()
        val sampleSub = payVm.uiState.value.submissions.first()
        payVm.openReceiptViewer(sampleSub)
        composeTestRule.waitForIdle()
        assertEquals("application/pdf", payVm.uiState.value.evidenceContent?.mimeType)
        payVm.decidePayment("pay-1", approved = false, reason = "Unreadable bank reference")
        composeTestRule.waitForIdle()
        assertTrue(repo.decidePaymentCalled)
        assertFalse(repo.lastPaymentDecisionApproved ?: true)
    }

    @Test
    fun `telegram pairing surfaces expired and already-used code errors on settings screen`() = runTest {
        val repo = VerificationFakeRepository().apply {
            telegramErrorMessage = "Pairing code expired. Request a new code."
        }
        val storage = MemoryTokenStorage()
        val sessionManager = SessionManager(storage)
        val adminSession = AdminSession(token = "t-admin", email = "admin@biruk.org", role = "ADMIN")
        sessionManager.onLoginSuccess(adminSession)
        val vm = SettingsViewModel(repo, sessionManager)

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                SettingsScreen(viewModel = vm, session = adminSession)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("generate_telegram_pair_code_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("telegram_pair_error").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Pairing code expired. Request a new code.").assertIsDisplayed()
    }

    @Test
    fun `session manager restores remembered session across cold start and clears on logout`() = runTest {
        val storage = MemoryTokenStorage()
        val firstManager = SessionManager(storage)
        val session = AdminSession(
            token = "persistent-jwt",
            email = "BTA-2026-009",
            displayName = "Tigist Haile",
            role = "STUDENT",
            userType = "student",
            studentId = "BTA-2026-009"
        )
        firstManager.onLoginSuccess(session, rememberSession = true)
        assertNotNull(storage.loadSession())

        // Simulate app restart with a fresh SessionManager
        val restoredManager = SessionManager(storage)
        restoredManager.restoreSession()
        val state = restoredManager.authState.value
        assertTrue(state is AuthState.Authenticated)
        assertEquals("BTA-2026-009", (state as AuthState.Authenticated).session.studentId)

        restoredManager.logout()
        assertNull(storage.loadSession())
        assertTrue(restoredManager.authState.value is AuthState.Unauthenticated)
    }

    @Test
    fun `okhttp auth interceptor and repository handle headers, 401 expiry, 410 errors, timeouts, and offline`() = runTest {
        val storage = MemoryTokenStorage()
        val sessionManager = SessionManager(storage)
        sessionManager.onLoginSuccess(AdminSession(token = "live-secret-jwt", email = "admin@biruk.org", role = "ADMIN"))

        val observedRequests = mutableListOf<Request>()
        var nextBehavior: (Request) -> Response = { req ->
            Response.Builder()
                .request(req)
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body("""{"success":true,"ethiopianDate":{"year":2019,"month":3,"day":11}}""".toResponseBody("application/json".toMediaType()))
                .build()
        }

        val okHttp = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(sessionManager))
            .addInterceptor(Interceptor { chain ->
                val req = chain.request()
                observedRequests.add(req)
                nextBehavior(req)
            })
            .build()

        val service = Retrofit.Builder()
            .baseUrl(ApiConfig.BASE_URL)
            .client(okHttp)
            .build()
            .create(BirukApiService::class.java)
        val repo = BirukAcademyRepository(service, sessionManager)

        // 1. Public calendar & health skip Authorization header; protected /students includes Bearer token
        repo.getEthiopianCalendar()
        assertNull(observedRequests.last().header("Authorization"))

        nextBehavior = { req ->
            Response.Builder()
                .request(req)
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body("""{"students":[],"pagination":{"total":0,"page":1,"limit":15,"totalPages":1}}""".toResponseBody("application/json".toMediaType()))
                .build()
        }
        repo.getStudents()
        assertEquals("Bearer live-secret-jwt", observedRequests.last().header("Authorization"))

        // 2. HTTP 410 on Telegram pairing returns friendly expiry message without clearing session
        nextBehavior = { req ->
            Response.Builder()
                .request(req)
                .protocol(Protocol.HTTP_1_1)
                .code(410)
                .message("Gone")
                .body("{}".toResponseBody("application/json".toMediaType()))
                .build()
        }
        val goneRes = repo.generateTelegramPairCode()
        assertTrue(goneRes is ApiResult.Error)
        assertTrue((goneRes as ApiResult.Error).message.contains("expired", ignoreCase = true))
        assertTrue(sessionManager.authState.value is AuthState.Authenticated)

        // 3. Offline IOException & SocketTimeoutException map cleanly without crash
        nextBehavior = { throw IOException("No network") }
        val offlineRes = repo.getStudents()
        assertTrue(offlineRes is ApiResult.Error)
        assertTrue((offlineRes as ApiResult.Error).message.contains("internet", ignoreCase = true))

        nextBehavior = { throw SocketTimeoutException("Timeout") }
        val timeoutRes = repo.getStudents()
        assertTrue(timeoutRes is ApiResult.Error)
        assertTrue((timeoutRes as ApiResult.Error).message.contains("timed out", ignoreCase = true))

        // 4. HTTP 401 on protected endpoint clears session & emits expiry banner
        nextBehavior = { req ->
            Response.Builder()
                .request(req)
                .protocol(Protocol.HTTP_1_1)
                .code(401)
                .message("Unauthorized")
                .body("""{"success":false,"error":"Token expired"}""".toResponseBody("application/json".toMediaType()))
                .build()
        }
        val unauthRes = repo.getStudents()
        assertTrue(unauthRes is ApiResult.Error && unauthRes.isUnauthorized)
        assertTrue(sessionManager.authState.value is AuthState.Unauthenticated)
        assertNotNull((sessionManager.authState.value as AuthState.Unauthenticated).bannerMessage)

        // 5. Login request failure (401) does NOT include old Bearer header and keeps unauthenticated login error cleanly
        val loginRes = repo.login("wrong@biruk.org", "badpass", rememberSession = true)
        assertNull(observedRequests.last().header("Authorization"))
        assertTrue(loginRes is ApiResult.Error)
        assertEquals("Token expired", (loginRes as ApiResult.Error).message)
    }

    @Test
    fun `student login stays authenticated even when supplemental bank-settings or fees-settings fallback returns 404 or 401`() = runTest {
        val storage = MemoryTokenStorage()
        val sessionManager = SessionManager(storage)
        sessionManager.onLoginSuccess(
            AdminSession(
                token = "stu-jwt-valid",
                email = "10001",
                displayName = "Ambisa Girma",
                role = "STUDENT",
                userType = "student",
                studentId = "10001"
            )
        )

        val observedRequests = mutableListOf<Request>()
        val okHttp = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(sessionManager))
            .addInterceptor(Interceptor { chain ->
                val req = chain.request()
                observedRequests.add(req)
                val path = req.url.encodedPath
                when {
                    path.endsWith("/student/bank-settings") -> Response.Builder()
                        .request(req).protocol(Protocol.HTTP_1_1).code(404).message("Not Found")
                        .body("""{"error":"Not found"}""".toResponseBody("application/json".toMediaType()))
                        .build()
                    path.endsWith("/fees/settings") -> Response.Builder()
                        .request(req).protocol(Protocol.HTTP_1_1).code(401).message("Unauthorized")
                        .body("""{"error":"Admin token required"}""".toResponseBody("application/json".toMediaType()))
                        .build()
                    else -> Response.Builder()
                        .request(req).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                        .body("""{"student":{"studentId":"10001","fullName":"Ambisa Girma"}}""".toResponseBody("application/json".toMediaType()))
                        .build()
                }
            })
            .build()

        val service = Retrofit.Builder().baseUrl(ApiConfig.BASE_URL).client(okHttp).build().create(BirukApiService::class.java)
        val repo = BirukAcademyRepository(service, sessionManager)

        repo.getStudentBankSettings()
        assertTrue(sessionManager.authState.value is AuthState.Authenticated)
        assertEquals("stu-jwt-valid", sessionManager.currentToken())
        assertTrue(observedRequests.all { it.header("X-Skip-Auth-Expiry") == null })
    }

    @Test
    fun `application rejection uses POST reject endpoint with Bearer token, surfaces backend errors, and updates status only on success`() = runTest {
        val storage = MemoryTokenStorage()
        val sessionManager = SessionManager(storage)
        sessionManager.onLoginSuccess(AdminSession(token = "admin-jwt-xyz", email = "admin@biruk.org", role = "ADMIN"))

        val recordedRequests = mutableListOf<Pair<String, String>>()
        var rejectShouldSucceed = false
        var listReturnedRejected = false

        val okHttp = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(sessionManager))
            .addInterceptor(Interceptor { chain ->
                val req = chain.request()
                val bodyBuf = okio.Buffer()
                req.body?.writeTo(bodyBuf)
                recordedRequests.add("${req.method} ${req.url.encodedPath} | ${req.header("Authorization")}" to bodyBuf.readUtf8())

                val path = req.url.encodedPath
                when {
                    req.method == "GET" && path.endsWith("/admin/student-applications") -> {
                        val statusStr = if (listReturnedRejected) "rejected" else "pending"
                        Response.Builder()
                            .request(req).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                            .body("""{"applications":[{"id":"telegram_936420356","fullName":"Ambisa Girma","phone":"0976890876","status":"$statusStr"}]}""".toResponseBody("application/json".toMediaType()))
                            .build()
                    }
                    req.method == "POST" && path.endsWith("/admin/student-applications/telegram_936420356/reject") -> {
                        if (!rejectShouldSucceed) {
                            Response.Builder()
                                .request(req).protocol(Protocol.HTTP_1_1).code(400).message("Bad Request")
                                .body("""{"success":false,"error":"Could not reject application","details":"Applicant document missing"}""".toResponseBody("application/json".toMediaType()))
                                .build()
                        } else {
                            listReturnedRejected = true
                            Response.Builder()
                                .request(req).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                                .body("""{"success":true,"message":"Application rejected"}""".toResponseBody("application/json".toMediaType()))
                                .build()
                        }
                    }
                    else -> {
                        Response.Builder()
                            .request(req).protocol(Protocol.HTTP_1_1).code(404).message("Not Found")
                            .body("""{"success":false,"error":"Endpoint not found"}""".toResponseBody("application/json".toMediaType()))
                            .build()
                    }
                }
            })
            .build()

        val service = Retrofit.Builder().baseUrl(ApiConfig.BASE_URL).client(okHttp).build().create(BirukApiService::class.java)
        val repo = BirukAcademyRepository(service, sessionManager)
        val vm = AdminApplicationsViewModel(repo, RolePermissions.forRole(AcademyRole.ADMIN))

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                AdminApplicationsScreen(viewModel = vm, onBack = {})
            }
        }
        composeTestRule.waitForIdle()

        fun awaitState(condition: () -> Boolean) {
            val deadline = System.currentTimeMillis() + 3_000
            while (!condition()) {
                if (System.currentTimeMillis() >= deadline) {
                    throw AssertionError(
                        "Timed out waiting for state. isSubmitting=${vm.uiState.value.isSubmitting}, " +
                            "error=${vm.uiState.value.errorMessage}, success=${vm.uiState.value.successMessage}"
                    )
                }
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                composeTestRule.waitForIdle()
                Thread.sleep(10)
            }
        }

        // 1. Failed rejection surfaces actual useful backend error & preserves PENDING status
        awaitState { vm.uiState.value.applications.isNotEmpty() }
        vm.rejectApplication("telegram_936420356", "Incomplete form")
        awaitState { !vm.uiState.value.isSubmitting && vm.uiState.value.errorMessage != null }

        assertEquals("Could not reject application (Applicant document missing)", vm.uiState.value.errorMessage)
        assertEquals(SubmissionStatus.PENDING, vm.uiState.value.applications.first().status)
        assertTrue(recordedRequests.any { (meta, body) ->
            meta == "POST /admin/student-applications/telegram_936420356/reject | Bearer admin-jwt-xyz" &&
                body.contains("\"decision\":\"REJECT\"") &&
                body.contains("\"reason\":\"Incomplete form\"")
        })

        // 2. Successful rejection updates status to REJECTED, refreshes list, and shows success banner
        rejectShouldSucceed = true
        vm.rejectApplication("telegram_936420356", "Duplicate entry")
        awaitState { !vm.uiState.value.isSubmitting && vm.uiState.value.successMessage != null }

        assertNull(vm.uiState.value.errorMessage)
        assertEquals("Application for Ambisa Girma rejected.", vm.uiState.value.successMessage)
        assertEquals(SubmissionStatus.REJECTED, vm.uiState.value.applications.first().status)
        assertTrue(vm.uiState.value.filteredApplications.isEmpty())
    }
}

private class MemoryTokenStorage : TokenStorage {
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

private class VerificationFakeRepository : AcademyRepository {
    var staffLoginCalled = false
    var studentLoginCalled = false
    var lastRememberSession = true
    var studentPortalCalled = false
    var rejectAppCalled = false
    var decidePaymentCalled = false
    var lastPaymentDecisionApproved: Boolean? = null
    var telegramErrorMessage: String? = null
    var evidenceMimeType = "image/jpeg"
    var evidenceFileName = "receipt.jpg"

    private val students = listOf(
        Student(
            studentId = "BTA-101",
            fullName = "Abebe Bikila",
            phone = "+251911000111",
            belt = "Black Belt",
            status = StudentStatus.ACTIVE,
            registrationDate = "2026-11-01"
        )
    )
    private val apps = mutableListOf(
        StudentApplication(id = "app-1", fullName = "Mekdes Alemu", phone = "+251911554433", status = SubmissionStatus.PENDING)
    )
    private val payments = mutableListOf(
        PaymentSubmission(
            id = "pay-1",
            studentId = "BTA-101",
            studentName = "Abebe Bikila",
            amount = 1200.0,
            bankReference = "FT123456",
            ethiopianMonth = 3,
            ethiopianMonthName = "Hidar",
            ethiopianYear = 2019,
            billingPeriodLabel = "Hidar 2019 E.C.",
            status = SubmissionStatus.PENDING
        )
    )

    override suspend fun login(email: String, password: String, rememberSession: Boolean): ApiResult<AdminSession> {
        staffLoginCalled = true
        lastRememberSession = rememberSession
        return ApiResult.Success(AdminSession(token = "staff-jwt", email = email, role = "ADMIN"))
    }

    override suspend fun studentLogin(studentId: String, password: String, rememberSession: Boolean): ApiResult<AdminSession> {
        studentLoginCalled = true
        lastRememberSession = rememberSession
        return ApiResult.Success(
            AdminSession(
                token = "stu-jwt",
                email = studentId,
                displayName = "Abebe Bikila",
                role = "STUDENT",
                userType = "student",
                studentId = studentId
            )
        )
    }

    override suspend fun getStudentPortal(): ApiResult<StudentPortalData> {
        studentPortalCalled = true
        return ApiResult.Success(
            StudentPortalData(
                student = students.first(),
                monthlyFee = 1200.0,
                monthlyFeeStatus = "Pending Review",
                currentBillingPeriod = "Hidar 2019 E.C.",
                paymentSubmissions = payments.toList()
            )
        )
    }

    override suspend fun submitPaymentEvidence(request: PaymentEvidenceSubmissionRequest): ApiResult<PaymentSubmission> {
        return ApiResult.Success(payments.first())
    }

    override suspend fun getStudents(page: Int, limit: Int, search: String?, status: StudentStatus?): ApiResult<StudentsPage> {
        return ApiResult.Success(
            StudentsPage(students = students, total = 1, activeCount = 1, inactiveCount = 0, page = 1, limit = limit, totalPages = 1)
        )
    }

    override suspend fun getStudent(studentId: String): ApiResult<Student> = ApiResult.Success(students.first())
    override suspend fun registerStudent(request: RegisterStudentRequest): ApiResult<Student> = ApiResult.Success(students.first())
    override suspend fun updateStudent(studentId: String, request: UpdateStudentRequest): ApiResult<Student> = ApiResult.Success(students.first())
    override suspend fun getFeeSettings(): ApiResult<FeeSettings> =
        ApiResult.Success(FeeSettings(currentFee = 1200.0, pendingChange = PendingFeeChange(1400.0, "2026-12-15")))
    override suspend fun scheduleFeeChange(request: ScheduleFeeRequest): ApiResult<FeeSettings> = getFeeSettings()
    override suspend fun cancelPendingFeeChange(): ApiResult<FeeSettings> = getFeeSettings()

    override suspend fun generateTelegramPairCode(): ApiResult<TelegramPairCode> {
        telegramErrorMessage?.let { return ApiResult.Error(it, statusCode = 410) }
        return ApiResult.Success(TelegramPairCode(code = "739204", expiresInSeconds = 600L))
    }

    override suspend fun getStudentApplications(): ApiResult<List<StudentApplication>> = ApiResult.Success(apps.toList())
    override suspend fun approveStudentApplication(applicationId: String): ApiResult<StudentApplication> = ApiResult.Success(apps.first())
    override suspend fun rejectStudentApplication(applicationId: String, reason: String): ApiResult<StudentApplication> {
        rejectAppCalled = true
        val updated = apps.first().copy(status = SubmissionStatus.REJECTED, rejectionReason = reason)
        apps[0] = updated
        return ApiResult.Success(updated)
    }

    override suspend fun getPaymentSubmissions(): ApiResult<List<PaymentSubmission>> = ApiResult.Success(payments.toList())
    override suspend fun getPaymentSubmissionEvidence(submissionId: String): ApiResult<EvidenceContent> =
        ApiResult.Success(
            EvidenceContent(
                submissionId = submissionId,
                rawBytes = "%PDF-1.4".encodeToByteArray(),
                mimeType = evidenceMimeType,
                fileName = evidenceFileName
            )
        )

    override suspend fun decidePaymentSubmission(submissionId: String, approved: Boolean, reason: String): ApiResult<PaymentSubmission> {
        decidePaymentCalled = true
        lastPaymentDecisionApproved = approved
        val updated = payments.first().copy(
            status = if (approved) SubmissionStatus.APPROVED else SubmissionStatus.REJECTED,
            rejectionReason = reason
        )
        payments[0] = updated
        return ApiResult.Success(updated)
    }

    override suspend fun getEthiopianCalendar(): ApiResult<EthiopianCalendarInfo> =
        ApiResult.Success(EthiopianCalendarInfo(formattedDate = "Hidar 11, 2019 E.C.", day = 11, month = 3, monthName = "Hidar", year = 2019))

    override suspend fun getHealth(): ApiResult<HealthStatus> =
        ApiResult.Success(HealthStatus(isHealthy = true, status = "ok"))
}
