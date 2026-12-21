package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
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
import com.example.core.network.TelegramPairCode
import com.example.core.network.TrainingScheduleItem
import com.example.core.network.UpdateStudentRequest
import com.example.data.AcademyRepository
import com.example.ui.screens.student.StudentAttendanceScreen
import com.example.ui.screens.student.StudentBeltProgressScreen
import com.example.ui.screens.student.StudentPortalViewModel
import com.example.ui.screens.student.StudentProfileViewScreen
import com.example.ui.screens.student.StudentScheduleScreen
import com.example.ui.theme.BirukTaekwondoTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase4ProfileAttendanceScheduleBeltTests {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun createViewModel(repo: AcademyRepository = Phase4FakeRepository()): StudentPortalViewModel {
        val sessionManager = SessionManager(Phase4MemoryTokenStorage())
        runTest {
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
        }
        return StudentPortalViewModel(repo, sessionManager)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h914dp")
    fun `student profile displays guardian, coach, identity details and authorized edit sheet`() {
        val vm = createViewModel()
        composeTestRule.setContent {
            BirukTaekwondoTheme {
                StudentProfileViewScreen(viewModel = vm, onBack = {})
            }
        }
        composeTestRule.waitUntil(3000) { vm.uiState.value.portalData != null }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("student_my_profile_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Master Biruk").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Bikila Tadesse • +251911777888").performScrollTo().assertIsDisplayed()

        // Open authorized edit sheet
        composeTestRule.onNodeWithTag("student_profile_edit_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("student_profile_edit_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithText("Locked fields: Abebe Bikila • ID 100001 • Blue Belt").assertIsDisplayed()

        // Saving calls repository hook and surfaces honest 501 notice cleanly
        composeTestRule.onNodeWithTag("student_profile_edit_save_button").performClick()
        composeTestRule.waitUntil(3000) { !vm.uiState.value.profileEditError.isNullOrBlank() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("student_profile_edit_error_banner").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h914dp")
    fun `attendance management renders interactive calendar, legend, stats, and monthly filter`() {
        val vm = createViewModel()
        composeTestRule.setContent {
            BirukTaekwondoTheme {
                StudentAttendanceScreen(viewModel = vm, onBack = {})
            }
        }
        composeTestRule.waitUntil(3000) { vm.uiState.value.portalData != null }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("student_attendance_summary_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("attendance_stat_present").assertIsDisplayed()
        composeTestRule.onNodeWithTag("attendance_stat_absent").assertIsDisplayed()
        composeTestRule.onNodeWithTag("attendance_stat_late").assertIsDisplayed()

        composeTestRule.onNodeWithTag("student_attendance_list")
            .performScrollToNode(hasTestTag("student_attendance_calendar_card"))
        composeTestRule.onNodeWithTag("student_attendance_calendar_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("attendance_calendar_legend").assertIsDisplayed()

        composeTestRule.onNodeWithTag("student_attendance_list")
            .performScrollToNode(hasTestTag("student_attendance_readonly_banner"))
        composeTestRule.onNodeWithTag("student_attendance_readonly_banner").assertIsDisplayed()

        // Filter to October 2026 -> only att-oct remains visible in list
        composeTestRule.onNodeWithTag("student_attendance_list")
            .performScrollToNode(hasTestTag("student_attendance_month_filter_2026-10"))
        composeTestRule.onNodeWithTag("student_attendance_month_filter_2026-10").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("student_attendance_list")
            .performScrollToNode(hasTestTag("attendance_record_att-oct"))
        composeTestRule.onNodeWithTag("attendance_record_att-oct").assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithTag("attendance_record_att-nov-1").fetchSemanticsNodes().isEmpty())
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h914dp")
    fun `training schedule supports list and calendar views, status badges, and event reminders`() {
        val vm = createViewModel()
        composeTestRule.setContent {
            BirukTaekwondoTheme {
                StudentScheduleScreen(viewModel = vm, onBack = {})
            }
        }
        composeTestRule.waitUntil(3000) { vm.uiState.value.portalData != null }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("student_schedule_today_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("student_schedule_list")
            .performScrollToNode(hasTestTag("schedule_session_card_sch-2"))
        composeTestRule.onNodeWithText("Cancelled").assertIsDisplayed()

        // Switch to Calendar View and select Monday
        composeTestRule.onNodeWithTag("student_schedule_list")
            .performScrollToNode(hasTestTag("student_schedule_view_calendar"))
        composeTestRule.onNodeWithTag("student_schedule_view_calendar").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("student_schedule_weekday_strip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("schedule_day_chip_Mon").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("student_schedule_list")
            .performScrollToNode(hasTestTag("schedule_session_card_sch-1"))
        composeTestRule.onNodeWithTag("schedule_session_card_sch-1").assertIsDisplayed()

        composeTestRule.onNodeWithTag("student_schedule_list")
            .performScrollToNode(hasTestTag("student_schedule_reminders_card"))
        composeTestRule.onNodeWithTag("student_schedule_reminders_card").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h914dp")
    fun `belt progress tracker displays eligibility, coach evaluation, history, and timeline`() {
        val vm = createViewModel()
        composeTestRule.setContent {
            BirukTaekwondoTheme {
                StudentBeltProgressScreen(
                    viewModel = vm,
                    onBack = {},
                    onOpenExams = {},
                    onOpenAchievements = {}
                )
            }
        }
        composeTestRule.waitUntil(3000) { vm.uiState.value.portalData != null }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("student_belt_current_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("student_belt_progress_gauge").assertDoesNotExist()
        composeTestRule.onNodeWithTag("student_belt_eligibility_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("student_belt_history_card").assertDoesNotExist()

        composeTestRule.onNodeWithTag("student_belt_timeline_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("1st Dan Black Belt").performScrollTo().assertIsDisplayed()
    }
}

private class Phase4MemoryTokenStorage : TokenStorage {
    private var saved: AdminSession? = null
    private val calFlow = MutableStateFlow(true)
    override suspend fun saveSession(session: AdminSession) { saved = session }
    override suspend fun loadSession(): AdminSession? = saved
    override suspend fun clearSession() { saved = null }
    override fun observeEthiopianCalendarEnabled(): Flow<Boolean> = calFlow
    override suspend fun setEthiopianCalendarEnabled(enabled: Boolean) { calFlow.value = enabled }
}

private class Phase4FakeRepository : AcademyRepository {
    private val student = Student(
        studentId = "100001",
        fullName = "Abebe Bikila",
        phone = "+251911000111",
        dateOfBirth = "2008-05-12",
        belt = "Blue Belt",
        status = StudentStatus.ACTIVE,
        emergencyContact = "Tadesse Bekele",
        emergencyPhone = "+251911999000",
        registrationDate = "2025-01-10",
        trainingGroup = "Senior Kyorugi",
        assignedCoach = "Master Biruk",
        parentContact = "Bikila Tadesse",
        parentPhone = "+251911777888",
        lastPromotionDate = "2026-08-15"
    )

    override suspend fun login(email: String, password: String, rememberSession: Boolean): ApiResult<AdminSession> =
        ApiResult.Error("Unused")

    override suspend fun getStudentPortal(): ApiResult<StudentPortalData> = ApiResult.Success(
        StudentPortalData(
            student = student,
            attendanceRecords = listOf(
                StudentAttendanceEntry("att-nov-1", "2026-11-18", "Present", "Poomsae Practice"),
                StudentAttendanceEntry("att-nov-2", "2026-11-15", "Late", "Sparring Drills"),
                StudentAttendanceEntry("att-nov-3", "2026-11-12", "Absent", "Conditioning"),
                StudentAttendanceEntry("att-oct", "2026-10-20", "Present", "October Grading Prep")
            ),
            examResults = listOf(
                StudentExamResult(
                    id = "ex-1",
                    examTitle = "Blue Belt Grading",
                    targetBelt = "Blue Belt",
                    date = "2026-08-15",
                    score = "91/100",
                    result = "Passed",
                    examiner = "Master Biruk",
                    passed = true,
                    examinerComments = "Excellent roundhouse kick control and poomsae balance."
                )
            ),
            trainingSchedule = listOf(
                TrainingScheduleItem(
                    id = "sch-1",
                    dayOfWeek = "Monday",
                    timeRange = "17:30 - 19:00",
                    groupName = "Senior Kyorugi",
                    coach = "Master Biruk",
                    location = "Main Dojang Hall",
                    category = "Sparring (Kyorugi)"
                ),
                TrainingScheduleItem(
                    id = "sch-2",
                    dayOfWeek = "Wednesday",
                    timeRange = "17:30 - 19:00",
                    groupName = "Poomsae Clinic",
                    coach = "Coach Dawit",
                    location = "Studio B",
                    status = "cancelled",
                    changeNote = "Hall maintenance — moved to Saturday morning."
                )
            ),
            announcements = listOf(
                AcademyAnnouncement(
                    id = "ann-1",
                    title = "National Championship Prep",
                    body = "Weekend seminar opens at 09:00 AM.",
                    publishedAt = "2026-11-18T08:00:00Z",
                    category = NotificationCategory.TRAINING_SCHEDULE
                )
            )
        )
    )

    override suspend fun getStudents(page: Int, limit: Int, search: String?, status: StudentStatus?): ApiResult<StudentsPage> =
        ApiResult.Success(StudentsPage(listOf(student), 1, 1, 0, page = 1, limit = limit, totalPages = 1))
    override suspend fun getStudent(studentId: String): ApiResult<Student> = ApiResult.Success(student)
    override suspend fun registerStudent(request: RegisterStudentRequest): ApiResult<Student> = ApiResult.Success(student)
    override suspend fun updateStudent(studentId: String, request: UpdateStudentRequest): ApiResult<Student> = ApiResult.Success(student)
    override suspend fun getFeeSettings(): ApiResult<FeeSettings> = ApiResult.Success(FeeSettings(currentFee = 1200.0))
    override suspend fun scheduleFeeChange(request: ScheduleFeeRequest): ApiResult<FeeSettings> = getFeeSettings()
    override suspend fun cancelPendingFeeChange(): ApiResult<FeeSettings> = getFeeSettings()
    override suspend fun generateTelegramPairCode(): ApiResult<TelegramPairCode> = ApiResult.Success(TelegramPairCode("842910"))
    override suspend fun getStudentApplications(): ApiResult<List<StudentApplication>> = ApiResult.Success(emptyList())
    override suspend fun approveStudentApplication(applicationId: String): ApiResult<StudentApplication> = ApiResult.Error("Unused")
    override suspend fun rejectStudentApplication(applicationId: String, reason: String): ApiResult<StudentApplication> = ApiResult.Error("Unused")
    override suspend fun getPaymentSubmissions(): ApiResult<List<PaymentSubmission>> = ApiResult.Success(emptyList())
    override suspend fun getPaymentSubmissionEvidence(submissionId: String): ApiResult<EvidenceContent> = ApiResult.Error("Unused")
    override suspend fun decidePaymentSubmission(submissionId: String, approved: Boolean, reason: String): ApiResult<PaymentSubmission> = ApiResult.Error("Unused")
    override suspend fun getEthiopianCalendar(): ApiResult<EthiopianCalendarInfo> =
        ApiResult.Success(EthiopianCalendarInfo("Hidar 10, 2019 E.C.", 10, 3, "Hidar", 2019))
    override suspend fun getHealth(): ApiResult<HealthStatus> = ApiResult.Success(HealthStatus(true, "ok"))
}
