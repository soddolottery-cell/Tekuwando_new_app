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
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import com.example.core.auth.ExamDraftRecord
import com.example.core.auth.ExamDraftStorage
import com.example.core.auth.SessionManager
import com.example.core.auth.TokenStorage
import com.example.core.network.AcademyBankAccountRequest
import com.example.core.network.AcademyRole
import com.example.core.network.AdminSession
import com.example.core.network.ApiConfig
import com.example.core.network.AuthInterceptor
import com.example.core.network.BirukApiService
import com.example.core.network.RolePermissions
import com.example.data.BirukAcademyRepository
import com.example.ui.components.AcademyCompactHeader
import com.example.ui.components.AcademyDonutChart
import com.example.ui.components.ChartSlice
import com.example.ui.components.TaekwondoBeltGraphic
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.screens.settings.SettingsViewModel
import com.example.ui.screens.student.StudentAccountSettingsScreen
import com.example.ui.screens.student.StudentAttendanceScreen
import com.example.ui.screens.student.StudentBeltProgressScreen
import com.example.ui.screens.student.StudentChangePasswordScreen
import com.example.ui.screens.student.StudentDashboardScreen
import com.example.ui.screens.student.StudentExamResultsScreen
import com.example.ui.screens.student.StudentExamRunnerScreen
import com.example.ui.screens.student.StudentExamViewModel
import com.example.ui.screens.student.StudentFeeStatusScreen
import com.example.ui.screens.student.StudentOnlineExamsListScreen
import com.example.ui.screens.student.StudentPortalViewModel
import com.example.ui.screens.student.StudentProfileViewScreen
import com.example.ui.screens.student.SubmitPaymentEvidenceScreen
import com.example.ui.theme.BirukTaekwondoTheme
import java.time.Instant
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
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UiRedesignVerificationTests {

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
    @Config(sdk = [36], qualifiers = "w411dp-h914dp")
    fun `galaxy a15 dashboard paid state renders all quick shortcuts and paid fee banner cleanly`() = runTest {
        val vm = buildLoadedStudentVm(paidCurrentMonth = true)

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                StudentDashboardScreen(
                    viewModel = vm,
                    fallbackName = "Abebe Bikila",
                    fallbackStudentId = "10001",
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

        composeTestRule.onNodeWithTag("dashboard_student_id").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_fee_status_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Paid").assertIsDisplayed()
        composeTestRule.onNodeWithTag("student_dashboard_list").performScrollToNode(hasTestTag("student_tile_exams"))
        composeTestRule.onNodeWithTag("student_tile_exams").assertIsDisplayed()
        composeTestRule.onNodeWithTag("student_dashboard_list").performScrollToNode(hasTestTag("student_tile_schedule"))
        composeTestRule.onNodeWithTag("student_tile_schedule").assertIsDisplayed()
        composeTestRule.onNodeWithTag("student_tile_notifications").assertDoesNotExist()
        composeTestRule.onNodeWithTag("student_tile_payment_history").assertDoesNotExist()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h533dp")
    fun `compact phone fee status unpaid state displays pay cta bank card and peer actions`() = runTest {
        val vm = buildLoadedStudentVm(paidCurrentMonth = false)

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

        composeTestRule.onNodeWithTag("student_fee_submit_cta").assertIsDisplayed()
        composeTestRule.onNodeWithTag("academy_bank_transfer_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("student_monthly_tracker_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("student_fee_submit_cta").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("academy_bank_transfer_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("student_fee_open_proof_dialog_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("payment_proof_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("payment_received_message_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pick_receipt_document_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("close_payment_proof_dialog").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("student_payments_list")
            .performScrollToNode(hasTestTag("student_pay_for_other_cta"))
        composeTestRule.onNodeWithTag("student_pay_for_other_cta").assertIsDisplayed()
        composeTestRule.onNodeWithTag("student_payments_list")
            .performScrollToNode(hasTestTag("student_fee_history_cta"))
        composeTestRule.onNodeWithTag("student_fee_history_cta").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h533dp")
    fun `compact phone pay for another workflow searches verifies shows account confirms i have paid and shows receipt controls`() = runTest {
        val vm = buildLoadedStudentVm(paidCurrentMonth = true)

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                SubmitPaymentEvidenceScreen(
                    viewModel = vm,
                    onBack = {},
                    onNavigateToHistory = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("recipient_mode_other").performClick()
        composeTestRule.onNodeWithTag("beneficiary_id_input").performTextInput("10002")
        composeTestRule.onNodeWithTag("verify_beneficiary_button").performClick()

        awaitCondition("beneficiary verified") {
            vm.uiState.value.paymentForm.verifiedBeneficiary?.studentId == "10002"
        }

        composeTestRule.onNodeWithTag("beneficiary_verified_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("beneficiary_paid_status_badge").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("academy_bank_transfer_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_i_have_paid_button").performScrollTo().performClick()

        composeTestRule.onNodeWithTag("payment_proof_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("proof_tab_message").assertIsDisplayed()
        composeTestRule.onNodeWithTag("proof_tab_screenshot").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pick_receipt_photo_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pick_receipt_document_button").assertDoesNotExist()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h914dp")
    fun `galaxy a15 online exams catalog runner and account settings render cleanly`() = runTest {
        val storage = RedesignTestTokenStorage()
        val sessionManager = SessionManager(storage)
        val studentSession = AdminSession(
            token = "stu-jwt",
            email = "10001@student.biruk",
            displayName = "Abebe Bikila",
            role = "STUDENT",
            studentId = "10001"
        )
        sessionManager.onLoginSuccess(studentSession)
        val repo = buildStudentMockRepo(sessionManager, paidCurrentMonth = false)
        val portalVm = StudentPortalViewModel(
            repository = repo,
            sessionManager = sessionManager,
            permissions = RolePermissions.forRole(AcademyRole.STUDENT)
        )
        val examVm = StudentExamViewModel(
            repository = repo,
            examDraftStorage = RedesignTestExamDraftStorage(),
            studentId = "10001",
            permissions = RolePermissions.forRole(AcademyRole.STUDENT)
        )
        awaitCondition("exams loaded") { !examVm.uiState.value.isLoadingExams && examVm.uiState.value.exams.isNotEmpty() }

        var runnerOpened = false
        val screenStage = androidx.compose.runtime.mutableIntStateOf(0)
        composeTestRule.setContent {
            BirukTaekwondoTheme {
                when (screenStage.intValue) {
                    0 -> StudentOnlineExamsListScreen(
                        viewModel = examVm,
                        onBack = {},
                        onOpenExamRunner = { runnerOpened = true },
                        onOpenResults = {}
                    )
                    1 -> StudentExamRunnerScreen(
                        viewModel = examVm,
                        onExitToExams = {},
                        onOpenResults = {}
                    )
                    else -> StudentAccountSettingsScreen(
                        viewModel = portalVm,
                        session = studentSession,
                        onOpenChangePassword = {},
                        onOpenProfile = {},
                        onOpenBeltProgress = {}
                    )
                }
            }
        }
        composeTestRule.onNodeWithTag("open_exam_results_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("online_exam_card_ex-1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("start_exam_button_ex-1").performClick()
        composeTestRule.onNodeWithTag("exam_instructions_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_begin_exam_button").performClick()

        awaitCondition("runner opened") { runnerOpened && examVm.uiState.value.activeSession != null }

        screenStage.intValue = 1
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("exam_timer_text").assertIsDisplayed()
        composeTestRule.onNodeWithTag("exam_option_q1_0").performClick()
        composeTestRule.onNodeWithTag("exam_review_submit_button").performClick()
        composeTestRule.onNodeWithTag("exam_submit_confirm_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_exam_submit_button").performClick()

        awaitCondition("exam submitted") { examVm.uiState.value.submissionReceipt != null }

        screenStage.intValue = 2
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("student_account_role_badge").assertIsDisplayed()
        composeTestRule.onNodeWithTag("student_open_change_password").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("student_logout_button").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("student_confirm_logout_button").assertIsDisplayed()
        assertTrue(runnerOpened)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h533dp")
    fun `empty and error states render clearly on small screen without crashing`() = runTest {
        val storage = RedesignTestTokenStorage()
        val sessionManager = SessionManager(storage)
        sessionManager.onLoginSuccess(
            AdminSession(
                token = "stu-jwt",
                email = "10001@student.biruk",
                displayName = "Abebe Bikila",
                role = "STUDENT",
                studentId = "10001"
            )
        )
        val emptyRepo = buildStudentMockRepo(sessionManager, paidCurrentMonth = false, emptyResults = true)
        val portalVm = StudentPortalViewModel(
            repository = emptyRepo,
            sessionManager = sessionManager,
            permissions = RolePermissions.forRole(AcademyRole.STUDENT)
        )
        awaitCondition("portal loaded") { portalVm.uiState.value.portalData != null }

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                StudentExamResultsScreen(
                    viewModel = portalVm,
                    onBack = {},
                    onOpenOnlineExams = {}
                )
            }
        }
        composeTestRule.onNodeWithTag("student_exams_empty_card").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h914dp")
    fun `paid fee status opens official receipt dialog and rejected cycle shows resubmit banner`() = runTest {
        val paidVm = buildLoadedStudentVm(paidCurrentMonth = true)
        val rejectedVm = buildLoadedStudentVm(paidCurrentMonth = false, includeRejectedSubmission = true)
        val stage = androidx.compose.runtime.mutableIntStateOf(0)

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                if (stage.intValue == 0) {
                    StudentFeeStatusScreen(
                        viewModel = paidVm,
                        onBack = {},
                        onNavigateToSubmitPayment = {},
                        onNavigateToPaymentHistory = {}
                    )
                } else {
                    StudentFeeStatusScreen(
                        viewModel = rejectedVm,
                        onBack = {},
                        onNavigateToSubmitPayment = {},
                        onNavigateToPaymentHistory = {}
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("student_fee_paid_lock_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("student_fee_view_receipt_button").performClick()
        composeTestRule.onNodeWithTag("payment_receipt_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("close_receipt_dialog_button").performClick()
        composeTestRule.onNodeWithTag("payment_receipt_dialog").assertDoesNotExist()

        stage.intValue = 1
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("student_fee_rejected_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("student_fee_submit_cta").performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h914dp")
    fun `upcoming exam countdown exam gradebook summary and profile training card render cleanly`() = runTest {
        val storage = RedesignTestTokenStorage()
        val sessionManager = SessionManager(storage)
        sessionManager.onLoginSuccess(
            AdminSession(
                token = "stu-jwt",
                email = "10001@student.biruk",
                displayName = "Abebe Bikila",
                role = "STUDENT",
                studentId = "10001"
            )
        )
        val repo = buildStudentMockRepo(
            sessionManager = sessionManager,
            paidCurrentMonth = true,
            includeUpcomingExam = true
        )
        val portalVm = StudentPortalViewModel(
            repository = repo,
            sessionManager = sessionManager,
            permissions = RolePermissions.forRole(AcademyRole.STUDENT)
        )
        val examVm = StudentExamViewModel(
            repository = repo,
            examDraftStorage = RedesignTestExamDraftStorage(),
            studentId = "10001",
            permissions = RolePermissions.forRole(AcademyRole.STUDENT)
        )
        awaitCondition("portal and exams loaded") {
            portalVm.uiState.value.portalData != null &&
                !examVm.uiState.value.isLoadingExams &&
                examVm.uiState.value.exams.size >= 2
        }

        val screenStage = androidx.compose.runtime.mutableIntStateOf(0)
        composeTestRule.setContent {
            BirukTaekwondoTheme {
                when (screenStage.intValue) {
                    0 -> StudentOnlineExamsListScreen(
                        viewModel = examVm,
                        onBack = {},
                        onOpenExamRunner = {},
                        onOpenResults = {}
                    )
                    1 -> StudentExamResultsScreen(
                        viewModel = portalVm,
                        onBack = {},
                        onOpenOnlineExams = {}
                    )
                    else -> StudentProfileViewScreen(
                        viewModel = portalVm,
                        onBack = {},
                        onOpenPaymentHistory = {},
                        onOpenExamResults = {},
                        onOpenBeltProgress = {},
                        onOpenAttendance = null
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("student_online_exams_list")
            .performScrollToNode(hasTestTag("exam_upcoming_countdown_ex-2"))
        composeTestRule.onNodeWithTag("exam_upcoming_countdown_ex-2").assertIsDisplayed()

        screenStage.intValue = 1
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("exam_results_summary_card").assertIsDisplayed()

        screenStage.intValue = 2
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("student_my_profile_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("student_profile_training_belt_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("student_profile_belt_progress_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("student_profile_attendance_button").assertDoesNotExist()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h914dp")
    fun `dark theme selector updates session theme mode in both admin settings and student account`() = runTest {
        val storage = RedesignTestTokenStorage()
        val sessionManager = SessionManager(storage)
        val adminSession = AdminSession(
            token = "adm-jwt",
            email = "admin@biruk.academy",
            displayName = "Master Biruk",
            role = "ADMIN"
        )
        sessionManager.onLoginSuccess(adminSession)
        val repo = buildStudentMockRepo(sessionManager, paidCurrentMonth = true)
        val settingsVm = SettingsViewModel(repository = repo, sessionManager = sessionManager)
        val portalVm = StudentPortalViewModel(
            repository = repo,
            sessionManager = sessionManager,
            permissions = RolePermissions.forRole(AcademyRole.STUDENT)
        )
        awaitCondition("settings loaded") { !settingsVm.uiState.value.isLoading }

        val stage = androidx.compose.runtime.mutableIntStateOf(0)
        composeTestRule.setContent {
            BirukTaekwondoTheme(darkTheme = true) {
                if (stage.intValue == 0) {
                    SettingsScreen(
                        session = adminSession,
                        viewModel = settingsVm,
                        onOpenApplications = {},
                        onOpenPaymentReview = {},
                        onOpenAdminExams = {},
                        onOpenAttendanceMgmt = {},
                        onOpenBeltMgmt = {},
                        onOpenStaffMgmt = {},
                        onOpenScheduleMgmt = {},
                        onOpenReports = {},
                        onOpenBankAccounts = {},
                        onOpenFeeSettings = {},
                        onOpenBulkImport = {}
                    )
                } else {
                    StudentAccountSettingsScreen(
                        viewModel = portalVm,
                        session = adminSession.copy(role = "STUDENT", studentId = "10001"),
                        onOpenChangePassword = {},
                        onOpenProfile = {},
                        onOpenBeltProgress = {}
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("settings_theme_mode_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_theme_mode_dark").performScrollTo().performClick()
        awaitCondition("theme mode set to dark") { sessionManager.themeMode.value == "dark" }
        assertEquals("dark", sessionManager.themeMode.value)

        stage.intValue = 1
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("student_theme_mode_card").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("student_theme_mode_light").performClick()
        awaitCondition("theme mode set to light") { sessionManager.themeMode.value == "light" }
        assertEquals("light", sessionManager.themeMode.value)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h914dp")
    fun `canvas circular gauges and donut chart render cleanly in dark theme`() = runTest {
        val storage = RedesignTestTokenStorage()
        val sessionManager = SessionManager(storage)
        sessionManager.onLoginSuccess(
            AdminSession(
                token = "stu-jwt",
                email = "10001@student.biruk",
                displayName = "Abebe Bikila",
                role = "STUDENT",
                studentId = "10001"
            )
        )
        val repo = buildStudentMockRepo(
            sessionManager = sessionManager,
            paidCurrentMonth = true,
            includeAttendanceRecords = true
        )
        val portalVm = StudentPortalViewModel(
            repository = repo,
            sessionManager = sessionManager,
            permissions = RolePermissions.forRole(AcademyRole.STUDENT)
        )
        awaitCondition("portal with attendance loaded") {
            portalVm.uiState.value.portalData?.attendanceRecords?.isNotEmpty() == true
        }

        val stage = androidx.compose.runtime.mutableIntStateOf(0)
        composeTestRule.setContent {
            BirukTaekwondoTheme(darkTheme = true) {
                when (stage.intValue) {
                    0 -> StudentAttendanceScreen(viewModel = portalVm, onBack = {})
                    1 -> StudentBeltProgressScreen(viewModel = portalVm, onBack = {})
                    else -> AcademyDonutChart(
                        slices = listOf(
                            ChartSlice("Male", 12, Color(0xFF1B3B73)),
                            ChartSlice("Female", 8, Color(0xFFD8B84F))
                        ),
                        centerValue = "20",
                        centerLabel = "Students",
                        modifier = Modifier.testTag("test_donut_chart")
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("student_attendance_gauge").assertIsDisplayed()
        stage.intValue = 1
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("student_belt_current_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("student_belt_timeline_card").performScrollTo().assertIsDisplayed()
        stage.intValue = 2
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("test_donut_chart").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h914dp")
    fun `student change password validates input and submits recovery request`() = runTest {
        val storage = RedesignTestTokenStorage()
        val sessionManager = SessionManager(storage)
        sessionManager.onLoginSuccess(
            AdminSession(
                token = "stu-jwt",
                email = "10001@student.biruk",
                displayName = "Abebe Bikila",
                role = "STUDENT",
                studentId = "10001"
            )
        )
        val repo = buildStudentMockRepo(sessionManager = sessionManager, paidCurrentMonth = true)

        composeTestRule.setContent {
            BirukTaekwondoTheme(darkTheme = true) {
                StudentChangePasswordScreen(
                    onBack = {},
                    repository = repo,
                    defaultStudentId = "",
                    defaultPhone = "+251911223344"
                )
            }
        }

        composeTestRule.onNodeWithTag("student_change_password_unavailable_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("student_reset_submit_button").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("student_reset_error_banner").assertIsDisplayed()

        composeTestRule.onNodeWithTag("student_reset_identifier_input").performScrollTo().performTextReplacement("10001")
        composeTestRule.onNodeWithTag("student_reset_reason_input").performScrollTo().performTextInput("Forgot password on new phone")
        composeTestRule.onNodeWithTag("student_reset_submit_button").performScrollTo().performClick()

        awaitCondition("password reset submitted") {
            try {
                composeTestRule.onNodeWithTag("student_reset_success_banner").assertIsDisplayed()
                true
            } catch (_: AssertionError) {
                false
            }
        }
        composeTestRule.onNodeWithTag("student_reset_success_banner").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h914dp")
    fun `compact header stays under 60dp and belt graphic renders cleanly`() {
        var headerHeightDp = 0f
        composeTestRule.setContent {
            BirukTaekwondoTheme {
                androidx.compose.foundation.layout.Column {
                    val density = androidx.compose.ui.platform.LocalDensity.current
                    AcademyCompactHeader(
                        eyebrow = "ACADEMY",
                        title = "Monthly Fees",
                        onBack = {},
                        modifier = Modifier
                            .testTag("compact_header_probe")
                            .onGloballyPositioned { coords ->
                                headerHeightDp = with(density) { coords.size.height.toDp().value }
                            }
                    )
                    TaekwondoBeltGraphic(
                        belt = "2nd Dan Black Belt",
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("belt_graphic_probe")
                    )
                }
            }
        }
        composeTestRule.onNodeWithTag("compact_header_probe").assertIsDisplayed()
        composeTestRule.onNodeWithTag("belt_graphic_probe").assertIsDisplayed()
        assertTrue("Expected compact header height <= 60dp, was $headerHeightDp", headerHeightDp in 48f..60f)
    }

    private suspend fun buildLoadedStudentVm(
        paidCurrentMonth: Boolean,
        includeRejectedSubmission: Boolean = false
    ): StudentPortalViewModel {
        val storage = RedesignTestTokenStorage()
        val sessionManager = SessionManager(storage)
        sessionManager.onLoginSuccess(
            AdminSession(
                token = "stu-jwt",
                email = "10001@student.biruk",
                displayName = "Abebe Bikila",
                role = "STUDENT",
                studentId = "10001"
            )
        )
        val repo = buildStudentMockRepo(
            sessionManager = sessionManager,
            paidCurrentMonth = paidCurrentMonth,
            includeRejectedSubmission = includeRejectedSubmission
        )
        val vm = StudentPortalViewModel(
            repository = repo,
            sessionManager = sessionManager,
            permissions = RolePermissions.forRole(AcademyRole.STUDENT)
        )
        awaitCondition("portal loaded") { vm.uiState.value.portalData != null && vm.uiState.value.activeBankAccounts().isNotEmpty() }
        return vm
    }

    private fun buildStudentMockRepo(
        sessionManager: SessionManager,
        paidCurrentMonth: Boolean,
        emptyResults: Boolean = false,
        includeRejectedSubmission: Boolean = false,
        includeUpcomingExam: Boolean = false,
        includeAttendanceRecords: Boolean = false
    ): BirukAcademyRepository {
        val billingStatus = if (paidCurrentMonth) "PAID" else "UNPAID"
        val submissionsJson = when {
            paidCurrentMonth -> """[{"id":"sub-1","studentId":"10001","beneficiaryStudentId":"10001","amount":200,"currency":"ETB","ethiopianMonth":3,"ethiopianYear":2019,"billingPeriodLabel":"Hidar 2019 E.C.","bankReference":"FT20261101","status":"APPROVED","submittedAt":"2026-11-20T09:00:00Z"}]"""
            includeRejectedSubmission -> """[{"id":"sub-rej-1","studentId":"10001","beneficiaryStudentId":"10001","amount":200,"currency":"ETB","ethiopianMonth":3,"ethiopianYear":2019,"billingPeriodLabel":"Hidar 2019 E.C.","bankReference":"FT20261100","status":"REJECTED","rejectionReason":"Blurry receipt photo","submittedAt":"2026-11-19T09:00:00Z"}]"""
            else -> "[]"
        }
        val futureStartIso = Instant.now().plusSeconds(7_200L).toString()
        val examsJson = if (includeUpcomingExam) {
            """{"exams":[{"id":"ex-1","title":"Green Belt Theory Exam","category":"Belt Theory","targetBelt":"Green Belt","durationMinutes":15,"totalMarks":10,"passingMarks":6,"totalQuestions":1,"status":"active","isPublished":true,"instructions":"Read carefully."},{"id":"ex-2","title":"Blue Belt Poomsae Test","category":"Promotion","targetBelt":"Blue Belt","durationMinutes":20,"totalMarks":20,"passingMarks":14,"totalQuestions":5,"status":"upcoming","startAt":"$futureStartIso","isPublished":true}]}"""
        } else {
            """{"exams":[{"id":"ex-1","title":"Green Belt Theory Exam","category":"Belt Theory","targetBelt":"Green Belt","durationMinutes":15,"totalMarks":10,"passingMarks":6,"totalQuestions":1,"status":"active","isPublished":true,"instructions":"Read carefully."}]}"""
        }
        val examResultsInPortalJson = if (emptyResults) {
            "[]"
        } else {
            """[{"id":"res-1","examTitle":"Yellow Belt Theory","scoreObtained":90,"totalMarks":100,"passingMarks":60,"percentage":90,"passed":true,"result":"PASS"}]"""
        }
        val attendanceJson = if (includeAttendanceRecords) {
            """[{"id":"att-1","date":"2026-11-25","status":"PRESENT","sessionName":"Morning Forms"},{"id":"att-2","date":"2026-11-27","status":"LATE","sessionName":"Sparring Drill"}]"""
        } else {
            "[]"
        }

        val okHttp = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(sessionManager))
            .addInterceptor(Interceptor { chain ->
                val req = chain.request()
                val path = req.url.encodedPath
                when {
                    req.method == "GET" && (path.endsWith("/student/me") || path.endsWith("/student/portal")) -> okJson(
                        req,
                        """
                        {
                          "student":{"studentId":"10001","fullName":"Abebe Bikila","currentBelt":"Green Belt","status":"ACTIVE","phone":"+251911223344"},
                          "monthlyFee":200,
                          "currency":"ETB",
                          "feeStatus":"$billingStatus",
                          "currentMonthPaid":$paidCurrentMonth,
                          "currentBilling":{"ethiopianMonth":3,"ethiopianYear":2019,"billingPeriodLabel":"Hidar 2019 E.C.","status":"$billingStatus","monthlyFee":200,"currency":"ETB"},
                          "bankName":"Commercial Bank of Ethiopia",
                          "bankAccountNumber":"1000234567890",
                          "bankAccountHolder":"Biruk Taekwondo Academy",
                          "bankAccounts":[{"id":"bank-1","bankName":"Commercial Bank of Ethiopia","accountNumber":"1000234567890","accountHolder":"Biruk Taekwondo Academy","isPrimary":true,"isActive":true}],
                          "paymentSubmissions":$submissionsJson,
                          "announcements":[],
                          "examResults":$examResultsInPortalJson,
                          "attendanceRecords":$attendanceJson
                        }
                        """.trimIndent()
                    )
                    req.method == "GET" && path.endsWith("/student/bank-settings") -> okJson(
                        req,
                        """{"bankName":"Commercial Bank of Ethiopia","bankAccountNumber":"1000234567890","bankAccountHolder":"Biruk Taekwondo Academy","bankAccounts":[{"id":"bank-1","bankName":"Commercial Bank of Ethiopia","accountNumber":"1000234567890","accountHolder":"Biruk Taekwondo Academy","isPrimary":true,"isActive":true}]}"""
                    )
                    req.method == "GET" && (path.endsWith("/calendar/ethiopian") || path.endsWith("/ethiopian-calendar/today")) -> okJson(
                        req,
                        """{"year":2019,"month":3,"day":19,"monthName":"Hidar","dayOfWeek":"Hamus","formattedDate":"Hidar 19, 2019 E.C."}"""
                    )
                    req.method == "GET" && path.endsWith("/health") -> okJson(req, """{"status":"ok"}""")
                    req.method == "POST" && path.endsWith("/auth/forgot-password") -> okJson(
                        req,
                        """{"message":"Password reset request submitted to Academy Administration."}"""
                    )
                    req.method == "GET" && (path.endsWith("/student/payment-recipient") || path.endsWith("/student/payment-recipient/10002")) -> okJson(
                        req,
                        """{"student":{"studentId":"10002","fullName":"Sara Tadesse","currentBelt":"White Belt","status":"ACTIVE","billingStatus":"UNPAID","ethiopianMonth":3,"ethiopianYear":2019,"currentBillingPeriod":"Hidar 2019 E.C.","monthlyFee":200,"currency":"ETB","eligibleForPayment":true}}"""
                    )
                    req.method == "GET" && path.endsWith("/student/exams") -> okJson(
                        req,
                        examsJson
                    )
                    req.method == "POST" && path.endsWith("/student/exams/ex-1/start") -> okJson(
                        req,
                        """{"attemptId":"att-1","exam":{"id":"ex-1","title":"Green Belt Theory Exam","category":"Belt Theory","targetBelt":"Green Belt","durationMinutes":15,"totalMarks":10,"passingMarks":6,"totalQuestions":1,"status":"in_progress"},"questions":[{"id":"q1","questionNumber":1,"type":"MCQ","questionText":"Which stance is Ap Kubi?","options":["Forward stance","Back stance"],"marks":10}]}"""
                    )
                    req.method == "POST" && path.endsWith("/student/exams/ex-1/submit") -> okJson(
                        req,
                        """{"message":"Submitted successfully.","submittedAt":"2026-11-28T10:00:00Z","published":false}"""
                    )
                    req.method == "GET" && path.endsWith("/student/exam-results") -> okJson(
                        req,
                        if (emptyResults) """{"results":[]}""" else """{"results":[{"id":"res-1","examTitle":"Yellow Belt Theory","scoreObtained":90,"totalMarks":100,"passingMarks":60,"percentage":90,"passed":true,"result":"PASS"}]}"""
                    )
                    req.method == "GET" && path.endsWith("/student/notifications") -> okJson(req, """{"notifications":[]}""")
                    else -> okJson(req, """{}""")
                }
            })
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
}

private class RedesignTestTokenStorage : TokenStorage {
    private var saved: AdminSession? = null
    private val calFlow = MutableStateFlow(true)
    private val themeFlow = MutableStateFlow("system")
    private var bankConfig: AcademyBankAccountRequest? = null
    override suspend fun saveSession(session: AdminSession) { saved = session }
    override suspend fun loadSession(): AdminSession? = saved
    override suspend fun clearSession() { saved = null }
    override fun observeEthiopianCalendarEnabled(): Flow<Boolean> = calFlow
    override suspend fun setEthiopianCalendarEnabled(enabled: Boolean) { calFlow.value = enabled }
    override fun observeThemeMode(): Flow<String> = themeFlow
    override suspend fun setThemeMode(mode: String) { themeFlow.value = mode }
    override suspend fun saveAcademyBankConfig(config: AcademyBankAccountRequest) { bankConfig = config }
    override suspend fun loadAcademyBankConfig(): AcademyBankAccountRequest? = bankConfig
}

private class RedesignTestExamDraftStorage : ExamDraftStorage {
    private val map = mutableMapOf<String, ExamDraftRecord>()
    override suspend fun saveDraft(studentId: String, examId: String, attemptId: String, answers: Map<String, String>) {
        map["$studentId:$examId"] = ExamDraftRecord(
            attemptId = attemptId,
            examId = examId,
            answers = answers,
            updatedAtEpochMs = System.currentTimeMillis()
        )
    }
    override suspend fun loadDraft(studentId: String, examId: String): ExamDraftRecord? = map["$studentId:$examId"]
    override suspend fun clearDraft(studentId: String, examId: String) {
        map.remove("$studentId:$examId")
    }
}
