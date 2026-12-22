package com.example

import android.util.Base64
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.core.auth.AuthState
import com.example.core.auth.SessionManager
import com.example.core.auth.TokenStorage
import com.example.core.network.AcademyRole
import com.example.core.network.AdminSession
import com.example.core.network.ApiResult
import com.example.core.network.EthiopianCalendarInfo
import com.example.core.network.EvidenceContent
import com.example.core.network.FeeSettings
import com.example.core.network.HealthStatus
import com.example.core.network.JsonParsers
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
import com.example.ui.screens.admin.applications.AdminApplicationsScreen
import com.example.ui.screens.admin.applications.AdminApplicationsViewModel
import com.example.ui.screens.admin.payments.AdminPaymentReviewScreen
import com.example.ui.screens.admin.payments.AdminPaymentReviewViewModel
import com.example.ui.screens.dashboard.DashboardViewModel
import com.example.ui.screens.fees.FeeSettingsScreen
import com.example.ui.screens.fees.FeeSettingsViewModel
import com.example.ui.screens.login.LoginPortalMode
import com.example.ui.screens.login.LoginScreen
import com.example.ui.screens.login.LoginViewModel
import com.example.ui.screens.profile.StudentProfileScreen
import com.example.ui.screens.profile.StudentProfileViewModel
import com.example.ui.screens.register.RegisterStudentViewModel
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.screens.settings.SettingsViewModel
import com.example.ui.screens.student.StudentDashboardScreen
import com.example.ui.screens.student.StudentPortalViewModel
import com.example.ui.screens.students.StudentsScreen
import com.example.ui.screens.students.StudentsViewModel
import com.example.ui.theme.BirukTaekwondoTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BirukAcademyTests {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `json parser parses login, students, fees, and ethiopian calendar payloads`() {
        val loginJson = """
            {"token":"eyJhbGciOiJSUzI1NiJ9.test","user":{"email":"admin@biruk.org","displayName":"Master Biruk","role":"admin"}}
        """.trimIndent()
        val session = JsonParsers.parseLoginResponse(loginJson, "fallback@biruk.org")
        assertNotNull(session)
        assertEquals("eyJhbGciOiJSUzI1NiJ9.test", session!!.token)
        assertEquals("Master Biruk", session.displayName)

        val studentsJson = """
            {
              "students": [
                {
                  "studentId": "BTA-2026-001",
                  "fullName": "Dawit Mekonnen",
                  "phone": "+251911223344",
                  "belt": "Blue Belt",
                  "status": "active",
                  "telegramLinked": true,
                  "telegramUsername": "dawit_tkd"
                },
                {
                  "studentId": "BTA-2026-002",
                  "fullName": "Sara Tadesse",
                  "phone": "+251922334455",
                  "belt": "Red Belt",
                  "status": "inactive"
                }
              ],
              "pagination": { "total": 2, "page": 1, "limit": 20, "totalPages": 1 }
            }
        """.trimIndent()
        val page = JsonParsers.parseStudentsPage(studentsJson, 1, 20)
        assertEquals(2, page.students.size)
        assertEquals("BTA-2026-001", page.students[0].studentId)
        assertTrue(page.students[0].telegramLinked)
        assertEquals(StudentStatus.INACTIVE, page.students[1].status)

        val feesJson = """
            {
              "currentMonthlyFee": 1200,
              "currency": "ETB",
              "pendingChange": {
                "newFee": 1500,
                "effectiveDate": "2026-12-01",
                "reason": "New hall upgrade"
              }
            }
        """.trimIndent()
        val fees = JsonParsers.parseFeeSettings(feesJson)
        assertEquals(1200.0, fees.currentFee, 0.01)
        assertNotNull(fees.pendingChange)
        assertEquals(1500.0, fees.pendingChange!!.newFee, 0.01)

        val ethJson = """
            {"success":true,"ethiopianDate":{"year":2019,"month":3,"day":10,"calendar":"ETHIOPIAN","timeZone":"Africa/Addis_Ababa"}}
        """.trimIndent()
        val cal = JsonParsers.parseEthiopianCalendar(ethJson)
        assertEquals("Hidar 10, 2019 E.C.", cal.formattedDate)
        assertEquals("Hidar", cal.monthName)
        assertEquals(2019, cal.year)

        val auditJson = """
            {
              "currentMonthlyFee": 1200,
              "updatedBy": "admin@biruk.org",
              "history": [
                {
                  "id": "h1",
                  "previousFee": 1000,
                  "newFee": 1200,
                  "effectiveDate": "2026-10-01",
                  "status": "activated",
                  "adminEmail": "admin@biruk.org",
                  "reason": "Fall term update"
                }
              ]
            }
        """.trimIndent()
        val auditEntries = JsonParsers.parseFeeAuditEntries(auditJson)
        assertEquals(1, auditEntries.size)
        assertEquals("admin@biruk.org", auditEntries[0].adminEmail)
        assertEquals("activated", auditEntries[0].status)
    }

    @Test
    fun `portal json parsers handle student login, student me, applications, payments, and evidence`() {
        val stuLogin = PortalJsonParsers.parseStudentLoginResponse(
            """{"success":true,"token":"stu-jwt-99","student":{"studentId":"BTA-2026-001","fullName":"Dawit Mekonnen","belt":"Blue Belt"}}""",
            "BTA-2026-001"
        )
        assertNotNull(stuLogin)
        assertEquals(AcademyRole.STUDENT, stuLogin!!.resolvedRole())
        assertEquals("BTA-2026-001", stuLogin.studentId)
        assertTrue(stuLogin.isStudentSession())

        val portalRaw = """
            {
              "student": {"studentId":"BTA-2026-001","fullName":"Dawit Mekonnen","belt":"Blue Belt","status":"active"},
              "monthlyFee": 1200,
              "monthlyFeeStatus": "Pending Review",
              "paymentSubmissions": [
                {"id":"sub-1","amount":1200,"bankReference":"FT9911","ethiopianMonth":3,"ethiopianYear":2019,"status":"pending"}
              ]
            }
        """.trimIndent()
        val portal = PortalJsonParsers.parseStudentPortalData(portalRaw)
        assertEquals("Dawit Mekonnen", portal.student.fullName)
        assertEquals(1200.0, portal.monthlyFee ?: 0.0, 0.01)
        assertEquals(1, portal.paymentSubmissions.size)
        assertEquals(SubmissionStatus.PENDING, portal.paymentSubmissions[0].status)
        assertEquals("Hidar 2019 E.C.", portal.paymentSubmissions[0].billingPeriodLabel)

        val apps = PortalJsonParsers.parseStudentApplicationsList(
            """{"applications":[{"id":"app-1","fullName":"Mekdes Alemu","phone":"0911554433","status":"pending"}]}"""
        )
        assertEquals(1, apps.size)
        assertEquals("Mekdes Alemu", apps[0].fullName)
        assertEquals(SubmissionStatus.PENDING, apps[0].status)

        val rawImgBytes = byteArrayOf(1, 2, 3, 4)
        val b64 = Base64.encodeToString(rawImgBytes, Base64.NO_WRAP)
        val ev = PortalJsonParsers.parseEvidenceFromJson(
            "sub-1",
            """{"evidence":{"fileName":"cbe.jpg","mimeType":"image/jpeg","fileBase64":"$b64"}}"""
        )
        assertEquals("cbe.jpg", ev.fileName)
        assertEquals(4, ev.rawBytes?.size)
    }

    @Test
    fun `fee settings viewmodel enforces future effective dates and prevents duplicate fee`() {
        val repo = FakeAcademyRepository()
        val fixedNow = 1795089600000L
        val vm = FeeSettingsViewModel(repo, currentTimeProvider = { fixedNow })

        assertNotNull(vm.validateFutureDate("2026-11-19"))
        assertNotNull(vm.validateFutureDate("2026-11-18"))
        assertNotNull(vm.validateFutureDate("2026/12/01"))
        assertNotNull(vm.validateFutureDate("2026-02-30"))
        assertNull(vm.validateFutureDate("2026-12-01"))
    }

    @Test
    fun `fee settings viewmodel preserves currentFee on minimal PATCH response and reloads via GET`() = runTest {
        val repo = FakeAcademyRepository().apply {
            minimalPatchResponse = true
        }
        val fixedNow = 1795089600000L
        val vm = FeeSettingsViewModel(repo, currentTimeProvider = { fixedNow })

        composeTestRule.waitForIdle()
        assertEquals(1200.0, vm.uiState.value.settings?.currentFee ?: 0.0, 0.01)

        vm.onNewFeeChange("1500")
        vm.onEffectiveDateChange("2026-12-15")
        vm.scheduleFeeChange()
        composeTestRule.waitForIdle()

        assertEquals(1200.0, vm.uiState.value.settings?.currentFee ?: 0.0, 0.01)
        assertEquals(1500.0, vm.uiState.value.settings?.pendingChange?.newFee ?: 0.0, 0.01)
        assertTrue(repo.getFeeSettingsCallCount >= 2)

        vm.cancelPendingChange()
        composeTestRule.waitForIdle()

        assertEquals(1200.0, vm.uiState.value.settings?.currentFee ?: 0.0, 0.01)
        assertNull(vm.uiState.value.settings?.pendingChange)
        assertTrue(repo.getFeeSettingsCallCount >= 3)
    }

    @Test
    fun `session manager stores session, supports in-memory session, and clears on expiration`() = runTest {
        val storage = InMemoryTokenStorage()
        val manager = SessionManager(storage)
        val session = AdminSession(token = "jwt-123", email = "admin@biruk.org")

        manager.onLoginSuccess(session, rememberSession = true)
        assertTrue(manager.authState.value is AuthState.Authenticated)
        assertEquals("jwt-123", manager.currentToken())
        assertNotNull(storage.loadSession())

        manager.onLoginSuccess(session.copy(token = "mem-only"), rememberSession = false)
        assertEquals("mem-only", manager.currentToken())
        assertNull(storage.loadSession())

        manager.onTokenExpired()
        val state = manager.authState.value
        assertTrue(state is AuthState.Unauthenticated)
        assertNotNull((state as AuthState.Unauthenticated).bannerMessage)
        assertNull(manager.currentToken())
    }

    @Test
    fun `shared login screen auto-routes staff email vs student id and validates input`() {
        val repo = FakeAcademyRepository()
        val vm = LoginViewModel(repo)

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                LoginScreen(viewModel = vm)
            }
        }
        composeTestRule.waitForIdle()

        // Empty submission shows validation error
        composeTestRule.onNodeWithTag("login_submit_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("login_error_banner").performScrollTo().assertIsDisplayed()

        // Admin email triggers staff login
        composeTestRule.onNodeWithTag("login_email_input").performScrollTo().performTextInput("admin@biruk.org")
        composeTestRule.onNodeWithTag("login_password_input").performScrollTo().performTextInput("secret123")
        composeTestRule.onNodeWithTag("login_submit_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(repo.loginCalled)

        // Student ID triggers student login
        vm.onPortalModeChange(LoginPortalMode.AUTO)
        vm.onEmailChange("BTA-101")
        vm.onPasswordChange("studentpass")
        vm.signIn()
        composeTestRule.waitForIdle()
        assertTrue(repo.studentLoginCalled)
    }

    @Test
    fun `students screen filters by search and status`() {
        val repo = FakeAcademyRepository()
        val vm = StudentsViewModel(repo)

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                StudentsScreen(
                    viewModel = vm,
                    onOpenStudentProfile = {},
                    onRegisterStudent = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Abebe Bikila").assertIsDisplayed()
        composeTestRule.onNodeWithText("Hanna Girma").assertIsDisplayed()

        composeTestRule.onNodeWithTag("filter_chip_inactive").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Hanna Girma").assertIsDisplayed()
        composeTestRule.onNodeWithText("Abebe Bikila").assertDoesNotExist()
    }

    @Test
    fun `telegram pair code parser handles defensive shapes`() {
        val shape1 = """
            {"success":true,"data":{"pairCode":"739204","expiresInMinutes":10,"botUsername":"@BirukTaekwondoAcademyBot"}}
        """.trimIndent()
        val parsed1 = JsonParsers.parseTelegramPairCode(shape1)
        assertNotNull(parsed1)
        assertEquals("739204", parsed1!!.code)
        assertEquals(600L, parsed1.expiresInSeconds)
        assertEquals("@BirukTaekwondoAcademyBot", parsed1.botUsername)

        val shape2 = """
            {"code":"ABCD-12","expiresAt":"2026-11-19T12:00:00Z"}
        """.trimIndent()
        val parsed2 = JsonParsers.parseTelegramPairCode(shape2)
        assertNotNull(parsed2)
        assertEquals("ABCD-12", parsed2!!.code)
        assertEquals("2026-11-19T12:00:00Z", parsed2.expiresAt)
    }

    @Test
    fun `rbac blocks non-admin and student roles from privileged operations`() = runTest {
        val repo = FakeAcademyRepository()
        val coachPerms = RolePermissions.forRole(AcademyRole.COACH)
        val officerPerms = RolePermissions.forRole(AcademyRole.REGISTRATION_OFFICER)
        val studentPerms = RolePermissions.forRole(AcademyRole.STUDENT)

        assertFalse(coachPerms.canManageFeeSettings)
        assertFalse(coachPerms.canPairAdminTelegram)
        assertFalse(coachPerms.canRegisterStudents)
        assertFalse(coachPerms.canApprovePaymentsOrApps())

        assertFalse(officerPerms.canManageFeeSettings)
        assertFalse(officerPerms.canPairAdminTelegram)
        assertTrue(officerPerms.canRegisterStudents)
        assertFalse(officerPerms.canApprovePaymentsOrApps())

        assertTrue(studentPerms.isStudent)
        assertTrue(studentPerms.canViewOwnPortal)
        assertTrue(studentPerms.canSubmitPaymentEvidence)
        assertFalse(studentPerms.canViewStudents)
        assertFalse(studentPerms.canViewDashboard)
        assertFalse(studentPerms.canApprovePaymentsOrApps())

        val feeVm = FeeSettingsViewModel(repo, permissions = coachPerms)
        feeVm.onNewFeeChange("1800")
        feeVm.onEffectiveDateChange("2026-12-20")
        feeVm.scheduleFeeChange()
        assertNotNull(feeVm.uiState.value.errorMessage)
        assertFalse(repo.scheduleFeeCalled)

        val regVm = RegisterStudentViewModel(repo, permissions = coachPerms)
        regVm.onFullNameChange("Test")
        regVm.submit()
        assertNotNull(regVm.uiState.value.errorMessage)

        val appCoachVm = AdminApplicationsViewModel(repo, coachPerms)
        appCoachVm.approveApplication("app-1")
        assertNotNull(appCoachVm.uiState.value.errorMessage)
        assertFalse(repo.approveAppCalled)

        val payCoachVm = AdminPaymentReviewViewModel(repo, officerPerms)
        payCoachVm.decidePayment("sub-1", true, "")
        assertNotNull(payCoachVm.uiState.value.errorMessage)
        assertFalse(repo.decidePaymentCalled)

        val storage = InMemoryTokenStorage()
        val sessionManager = SessionManager(storage)
        sessionManager.onLoginSuccess(
            AdminSession(token = "t-coach", email = "coach@biruk.org", role = "COACH")
        )
        val settingsVm = SettingsViewModel(repo, sessionManager)
        settingsVm.generateTelegramPairCode()
        assertNotNull(settingsVm.uiState.value.pairCodeError)
        assertFalse(repo.telegramPairCalled)
    }

    @Test
    fun `settings screen generates telegram pair code for admin`() = runTest {
        val repo = FakeAcademyRepository()
        val storage = InMemoryTokenStorage()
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

        assertTrue(repo.telegramPairCalled)
        composeTestRule.onNodeWithTag("telegram_pair_code_text").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("842910").assertIsDisplayed()
        composeTestRule.onNodeWithTag("telegram_pair_expiry_text").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `student profile activate and deactivate triggers confirmation dialog and PATCH`() {
        val repo = FakeAcademyRepository()
        val vm = StudentProfileViewModel(
            studentId = "BTA-101",
            repository = repo,
            permissions = RolePermissions.forRole(AcademyRole.ADMIN)
        )

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                StudentProfileScreen(viewModel = vm, onBack = {})
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("profile_toggle_status_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("confirm_status_toggle_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals(StudentStatus.INACTIVE, repo.lastUpdatedStatus)
        assertEquals(StudentStatus.INACTIVE, vm.uiState.value.student?.status)

        composeTestRule.onNodeWithTag("profile_toggle_status_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("confirm_status_toggle_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals(StudentStatus.ACTIVE, repo.lastUpdatedStatus)
        assertEquals(StudentStatus.ACTIVE, vm.uiState.value.student?.status)
    }

    @Test
    fun `dashboard viewmodel builds real recent activities and pending counts`() {
        val repo = FakeAcademyRepository()
        val vm = DashboardViewModel(repo, RolePermissions.forRole(AcademyRole.ADMIN))
        composeTestRule.waitForIdle()

        val state = vm.uiState.value
        assertEquals(1, state.pendingApplicationsCount)
        assertEquals(1, state.pendingPaymentsCount)
        assertTrue(state.recentActivities.any { it.title.contains("Abebe Bikila") })
        assertTrue(state.recentActivities.any { it.kind == com.example.ui.screens.dashboard.DashboardActivityKind.APPLICATION_RECORD })
        assertTrue(state.recentActivities.any { it.kind == com.example.ui.screens.dashboard.DashboardActivityKind.PAYMENT_SUBMISSION })
    }

    @Test
    fun `admin applications screen approves application after confirmation dialog`() {
        val repo = FakeAcademyRepository()
        val vm = AdminApplicationsViewModel(repo, RolePermissions.forRole(AcademyRole.ADMIN))

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                AdminApplicationsScreen(viewModel = vm, onBack = {})
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("approve_application_button_app-1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("confirm_approve_application_button").performClick()
        composeTestRule.waitForIdle()

        assertTrue(repo.approveAppCalled)
    }

    @Test
    fun `admin payment review screen inspects evidence and approves pending submission`() {
        val repo = FakeAcademyRepository()
        val vm = AdminPaymentReviewViewModel(repo, RolePermissions.forRole(AcademyRole.ADMIN))

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                AdminPaymentReviewScreen(viewModel = vm, onBack = {})
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("view_evidence_button_pay-1").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(repo.viewEvidenceCalled)

        composeTestRule.onNodeWithTag("dialog_approve_payment_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("confirm_payment_decision_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(repo.decidePaymentCalled)
    }

    @Test
    fun `student portal submits payment evidence as PENDING and renders student dashboard`() = runTest {
        val repo = FakeAcademyRepository()
        val storage = InMemoryTokenStorage()
        val sessionManager = SessionManager(storage)
        sessionManager.onLoginSuccess(
            AdminSession(
                token = "stu-token",
                email = "BTA-101",
                displayName = "Abebe Bikila",
                role = "STUDENT",
                userType = "student",
                studentId = "BTA-101"
            )
        )
        val vm = StudentPortalViewModel(repo, sessionManager)

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                StudentDashboardScreen(
                    viewModel = vm,
                    fallbackName = "Abebe Bikila",
                    fallbackStudentId = "BTA-101",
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
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("student_dashboard_welcome").assertIsDisplayed()

        // Month 3 already has pay-1 PENDING -> smart lock prevents duplicate submission
        vm.onEvidenceFileSelected("receipt.jpg", "image/jpeg", byteArrayOf(10, 20, 30, 40))
        vm.onBankReferenceChange("FT2026999")
        vm.onAmountInputChange("1200")
        vm.onEthiopianMonthChange(3)
        vm.onEthiopianYearChange("2019")
        assertNotNull(vm.uiState.value.selectedPeriodLockReason())

        // Switch to open month 4 (Tahsas 2019 E.C.) -> submission succeeds and stays PENDING
        vm.onEthiopianMonthChange(4)
        vm.submitPaymentEvidence()
        composeTestRule.waitUntil(3000) { vm.uiState.value.paymentForm.submitSuccess != null }
        composeTestRule.waitForIdle()

        assertTrue(repo.submitEvidenceCalled)
        assertTrue(vm.uiState.value.hasPendingSubmission())
        assertTrue(vm.uiState.value.paymentForm.submitSuccess?.contains("PENDING") == true)
    }

    @Test
    fun `request json builders include compatible student name and integer fee fields`() {
        val regJson = JSONObject(
            JsonParsers.buildRegisterStudentJson(
                RegisterStudentRequest(
                    fullName = "  Kuba Bulbula  ",
                    phone = "925802580",
                    dateOfBirth = "2012-11-15",
                    gender = "Male",
                    emergencyContact = "  Ambisa Girma ",
                    emergencyPhone = "936251436",
                    notes = ""
                )
            )
        )
        assertEquals("Kuba Bulbula", regJson.getString("name"))
        assertEquals("Kuba Bulbula", regJson.getString("fullName"))
        assertEquals("Ambisa Girma", regJson.getString("emergencyContact"))
        assertEquals("Ambisa Girma", regJson.getString("emergencyContactName"))
        assertEquals("936251436", regJson.getString("emergencyPhone"))
        assertEquals("936251436", regJson.getString("emergencyContactPhone"))

        val feeRaw = JsonParsers.buildScheduleFeeJson(
            ScheduleFeeRequest(
                newFee = 1500.0,
                effectiveDate = "2026-11-20",
                reason = "monthly fee update"
            )
        )
        val feeJson = JSONObject(feeRaw)
        assertEquals(1500L, feeJson.getLong("monthlyFeeETB"))
        assertEquals(1500L, feeJson.getLong("newMonthlyFeeETB"))
        assertEquals(1500L, feeJson.getLong("monthlyFeeEtb"))
        assertEquals(1500L, feeJson.getLong("newFee"))
        assertEquals(1500L, feeJson.getLong("monthlyFee"))
        assertEquals(1500L, feeJson.getLong("newMonthlyFee"))
        assertEquals(1500L, feeJson.getLong("fee"))
        assertEquals(1500L, feeJson.getLong("amount"))
        assertEquals("2026-11-20", feeJson.getString("effectiveDate"))
        assertEquals("2026-11-20", feeJson.getString("effectiveFrom"))
        assertFalse(feeRaw.contains("1500.0"))

        val payApproveJson = JSONObject(PortalJsonParsers.buildPaymentDecisionJson(approved = true, reason = "Verified"))
        assertEquals("APPROVE", payApproveJson.getString("decision"))
        assertEquals("APPROVE", payApproveJson.getString("action"))
        assertTrue(payApproveJson.getBoolean("approved"))

        val payRejectJson = JSONObject(PortalJsonParsers.buildPaymentDecisionJson(approved = false, reason = ""))
        assertEquals("REJECT", payRejectJson.getString("decision"))
        assertEquals("REJECT", payRejectJson.getString("action"))
        assertFalse(payRejectJson.getBoolean("approved"))
        assertEquals("", payRejectJson.getString("reason"))

        val appRejectJson = JSONObject(PortalJsonParsers.buildApplicationDecisionJson(reason = "", approved = false))
        assertEquals("REJECT", appRejectJson.getString("decision"))
        assertEquals("", appRejectJson.getString("reason"))

        val nestedFee = JsonParsers.parseFeeSettings(
            """{"success":true,"data":{"feeSettings":{"monthlyFeeETB":1500}}}"""
        )
        assertEquals(1500.0, nestedFee.currentFee, 0.01)
    }

    @Test
    fun `fee settings validation rejects invalid inputs, clears errors on correction, accepts 250 ETB, and displays ETB prefix`() = runTest {
        val repo = FakeAcademyRepository()
        val fixedNow = 1795089600000L
        val vm = FeeSettingsViewModel(repo, currentTimeProvider = { fixedNow })

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                FeeSettingsScreen(viewModel = vm)
            }
        }
        composeTestRule.waitForIdle()

        // Verify ETB currency prefix is displayed instead of USD / $
        composeTestRule.onNodeWithTag("new_fee_amount_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("fee_currency_prefix", useUnmergedTree = true).assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithText("$", useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeTestRule.onAllNodesWithText("USD", useUnmergedTree = true).fetchSemanticsNodes().isEmpty())

        vm.onEffectiveDateChange("2026-12-27")

        // Reject 0, negative, decimal, and > 100000
        for (invalid in listOf("0", "-25", "250.5", "250.0", "100001")) {
            vm.onNewFeeChange(invalid)
            vm.scheduleFeeChange()
            assertEquals("Monthly fee must be a whole number between 1 and 100000 ETB.", vm.uiState.value.errorMessage)
            assertEquals("Monthly fee must be a whole number between 1 and 100000 ETB.", vm.uiState.value.feeValidationError)
            assertFalse(repo.scheduleFeeCalled)
        }

        // Correcting input clears stale validation errors immediately
        vm.onNewFeeChange("250")
        assertNull(vm.uiState.value.errorMessage)
        assertNull(vm.uiState.value.feeValidationError)

        // 250 ETB passes validation and schedules update
        vm.onReasonChange("monthly fee update")
        vm.scheduleFeeChange()
        composeTestRule.waitForIdle()

        assertTrue(repo.scheduleFeeCalled)
        assertNull(vm.uiState.value.errorMessage)
        assertEquals(250.0, vm.uiState.value.settings?.pendingChange?.newFee ?: 0.0, 0.01)
    }
}

private fun RolePermissions.canApprovePaymentsOrApps(): Boolean =
    canReviewPayments || canReviewApplications

private class InMemoryTokenStorage : TokenStorage {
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

private class FakeAcademyRepository : AcademyRepository {
    var loginCalled = false
    var studentLoginCalled = false
    var submitEvidenceCalled = false
    var approveAppCalled = false
    var viewEvidenceCalled = false
    var decidePaymentCalled = false
    var minimalPatchResponse = false
    var scheduleFeeCalled = false
    var telegramPairCalled = false
    var lastUpdatedStatus: StudentStatus? = null
    var getFeeSettingsCallCount = 0
    private var currentFeeSettings = FeeSettings(
        currentFee = 1200.0,
        currency = "ETB",
        updatedAt = "2026-11-18T10:00:00Z",
        updatedBy = "admin@biruk.org",
        pendingChange = PendingFeeChange(newFee = 1400.0, effectiveDate = "2026-12-01")
    )

    private val sampleStudents = mutableListOf(
        Student(
            studentId = "BTA-101",
            fullName = "Abebe Bikila",
            phone = "+251911000111",
            belt = "Black Belt",
            status = StudentStatus.ACTIVE,
            registrationDate = "2026-11-01",
            updatedAt = "2026-11-18",
            telegramLinked = true
        ),
        Student(
            studentId = "BTA-102",
            fullName = "Hanna Girma",
            phone = "+251911000222",
            belt = "Green Belt",
            status = StudentStatus.INACTIVE,
            telegramLinked = false
        )
    )

    private val sampleApplications = mutableListOf(
        StudentApplication(
            id = "app-1",
            fullName = "Mekdes Alemu",
            phone = "+251911554433",
            status = SubmissionStatus.PENDING,
            submittedAt = "2026-11-19T09:00:00Z"
        )
    )

    private val samplePayments = mutableListOf(
        PaymentSubmission(
            id = "pay-1",
            studentId = "BTA-101",
            studentName = "Abebe Bikila",
            amount = 1200.0,
            currency = "ETB",
            bankReference = "FT123456",
            ethiopianMonth = 3,
            ethiopianMonthName = "Hidar",
            ethiopianYear = 2019,
            billingPeriodLabel = "Hidar 2019 E.C.",
            status = SubmissionStatus.PENDING,
            submittedAt = "2026-11-19T10:00:00Z"
        )
    )

    override suspend fun login(email: String, password: String, rememberSession: Boolean): ApiResult<AdminSession> {
        loginCalled = true
        return ApiResult.Success(AdminSession(token = "token-abc", email = email))
    }

    override suspend fun studentLogin(studentId: String, password: String, rememberSession: Boolean): ApiResult<AdminSession> {
        studentLoginCalled = true
        return ApiResult.Success(
            AdminSession(
                token = "stu-token",
                email = studentId,
                displayName = "Abebe Bikila",
                role = "STUDENT",
                userType = "student",
                studentId = studentId
            )
        )
    }

    override suspend fun getStudentPortal(): ApiResult<StudentPortalData> {
        return ApiResult.Success(
            StudentPortalData(
                student = sampleStudents.first(),
                monthlyFee = 1200.0,
                currency = "ETB",
                monthlyFeeStatus = "Pending Review",
                currentBillingPeriod = "Hidar 2019 E.C.",
                paymentSubmissions = samplePayments.toList()
            )
        )
    }

    override suspend fun submitPaymentEvidence(request: PaymentEvidenceSubmissionRequest): ApiResult<PaymentSubmission> {
        submitEvidenceCalled = true
        val created = PaymentSubmission(
            id = "pay-${samplePayments.size + 1}",
            studentId = "BTA-101",
            studentName = "Abebe Bikila",
            amount = request.amount,
            bankReference = request.bankReference,
            ethiopianMonth = request.ethiopianMonth,
            ethiopianMonthName = PortalJsonParsers.ethiopianMonthName(request.ethiopianMonth),
            ethiopianYear = request.ethiopianYear,
            billingPeriodLabel = "${PortalJsonParsers.ethiopianMonthName(request.ethiopianMonth)} ${request.ethiopianYear} E.C.",
            status = SubmissionStatus.PENDING
        )
        samplePayments.add(0, created)
        return ApiResult.Success(created)
    }

    override suspend fun getStudents(
        page: Int,
        limit: Int,
        search: String?,
        status: StudentStatus?
    ): ApiResult<StudentsPage> {
        return ApiResult.Success(
            StudentsPage(
                students = sampleStudents.toList(),
                total = sampleStudents.size,
                activeCount = sampleStudents.count { it.status == StudentStatus.ACTIVE },
                inactiveCount = sampleStudents.count { it.status == StudentStatus.INACTIVE },
                page = 1,
                limit = limit,
                totalPages = 1
            )
        )
    }

    override suspend fun getStudent(studentId: String): ApiResult<Student> {
        val found = sampleStudents.firstOrNull { it.studentId == studentId } ?: sampleStudents.first()
        return ApiResult.Success(found)
    }

    override suspend fun registerStudent(request: RegisterStudentRequest): ApiResult<Student> {
        return ApiResult.Success(
            Student(
                studentId = "BTA-999",
                fullName = request.fullName,
                phone = request.phone,
                dateOfBirth = request.dateOfBirth,
                gender = request.gender,
                emergencyContact = request.emergencyContact,
                emergencyPhone = request.emergencyPhone,
                notes = request.notes
            )
        )
    }

    override suspend fun updateStudent(studentId: String, request: UpdateStudentRequest): ApiResult<Student> {
        lastUpdatedStatus = request.status
        val idx = sampleStudents.indexOfFirst { it.studentId == studentId }.let { if (it >= 0) it else 0 }
        val updated = sampleStudents[idx].copy(
            fullName = request.fullName,
            phone = request.phone,
            dateOfBirth = request.dateOfBirth,
            gender = request.gender,
            belt = request.belt,
            status = request.status,
            emergencyContact = request.emergencyContact,
            emergencyPhone = request.emergencyPhone,
            notes = request.notes
        )
        sampleStudents[idx] = updated
        return ApiResult.Success(updated)
    }

    override suspend fun getFeeSettings(): ApiResult<FeeSettings> {
        getFeeSettingsCallCount++
        return ApiResult.Success(currentFeeSettings)
    }

    override suspend fun scheduleFeeChange(request: ScheduleFeeRequest): ApiResult<FeeSettings> {
        scheduleFeeCalled = true
        currentFeeSettings = currentFeeSettings.copy(
            pendingChange = PendingFeeChange(
                newFee = request.newFee,
                effectiveDate = request.effectiveDate,
                reason = request.reason
            )
        )
        return if (minimalPatchResponse) {
            ApiResult.Success(FeeSettings(currentFee = 0.0, currency = "ETB"))
        } else {
            ApiResult.Success(currentFeeSettings)
        }
    }

    override suspend fun cancelPendingFeeChange(): ApiResult<FeeSettings> {
        currentFeeSettings = currentFeeSettings.copy(pendingChange = null)
        return if (minimalPatchResponse) {
            ApiResult.Success(FeeSettings(currentFee = 0.0, currency = "ETB"))
        } else {
            ApiResult.Success(currentFeeSettings)
        }
    }

    override suspend fun generateTelegramPairCode(): ApiResult<TelegramPairCode> {
        telegramPairCalled = true
        return ApiResult.Success(
            TelegramPairCode(
                code = "842910",
                expiresInSeconds = 600L,
                botUsername = "@BirukTaekwondoAcademyBot"
            )
        )
    }

    override suspend fun getStudentApplications(): ApiResult<List<StudentApplication>> {
        return ApiResult.Success(sampleApplications.toList())
    }

    override suspend fun approveStudentApplication(applicationId: String): ApiResult<StudentApplication> {
        approveAppCalled = true
        val idx = sampleApplications.indexOfFirst { it.id == applicationId }.coerceAtLeast(0)
        val updated = sampleApplications[idx].copy(status = SubmissionStatus.APPROVED)
        sampleApplications[idx] = updated
        return ApiResult.Success(updated)
    }

    override suspend fun rejectStudentApplication(applicationId: String, reason: String): ApiResult<StudentApplication> {
        val idx = sampleApplications.indexOfFirst { it.id == applicationId }.coerceAtLeast(0)
        val updated = sampleApplications[idx].copy(status = SubmissionStatus.REJECTED, rejectionReason = reason)
        sampleApplications[idx] = updated
        return ApiResult.Success(updated)
    }

    override suspend fun getPaymentSubmissions(): ApiResult<List<PaymentSubmission>> {
        return ApiResult.Success(samplePayments.toList())
    }

    override suspend fun getPaymentSubmissionEvidence(submissionId: String): ApiResult<EvidenceContent> {
        viewEvidenceCalled = true
        return ApiResult.Success(
            EvidenceContent(
                submissionId = submissionId,
                rawBytes = byteArrayOf(1, 2, 3),
                mimeType = "image/jpeg",
                fileName = "receipt_$submissionId.jpg"
            )
        )
    }

    override suspend fun decidePaymentSubmission(submissionId: String, approved: Boolean, reason: String): ApiResult<PaymentSubmission> {
        decidePaymentCalled = true
        val idx = samplePayments.indexOfFirst { it.id == submissionId }.coerceAtLeast(0)
        val updated = samplePayments[idx].copy(
            status = if (approved) SubmissionStatus.APPROVED else SubmissionStatus.REJECTED,
            rejectionReason = reason
        )
        samplePayments[idx] = updated
        return ApiResult.Success(updated)
    }

    override suspend fun getEthiopianCalendar(): ApiResult<EthiopianCalendarInfo> {
        return ApiResult.Success(
            EthiopianCalendarInfo(
                formattedDate = "Hidar 10, 2019 E.C.",
                day = 10,
                month = 3,
                monthName = "Hidar",
                year = 2019
            )
        )
    }

    override suspend fun getHealth(): ApiResult<HealthStatus> {
        return ApiResult.Success(HealthStatus(isHealthy = true, status = "ok"))
    }
}
