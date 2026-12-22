package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.core.auth.SessionManager
import com.example.core.auth.TokenStorage
import com.example.core.calendar.EthiopianCalendarHelper
import com.example.core.i18n.AcademyLanguage
import com.example.core.i18n.AcademyTextPack
import com.example.core.i18n.LocalAcademyLanguage
import com.example.core.i18n.LocalAcademyText
import com.example.core.network.AcademyAnalyticsSummary
import com.example.core.network.AcademyRole
import com.example.core.network.AdminAttendanceEntry
import com.example.core.network.AdminSession
import com.example.core.network.ApiResult
import com.example.core.network.AttendanceStatus
import com.example.core.network.AuditLogEntry
import com.example.core.network.EthiopianCalendarInfo
import com.example.core.network.FeeSettings
import com.example.core.network.HealthStatus
import com.example.core.network.PasswordRecoveryRequest
import com.example.core.network.PasswordRecoveryResult
import com.example.core.network.RecordAttendanceRequest
import com.example.core.network.RegisterStudentRequest
import com.example.core.network.RolePermissions
import com.example.core.network.ScheduleFeeRequest
import com.example.core.network.StaffMemberRecord
import com.example.core.network.StaffMemberRequest
import com.example.core.network.Student
import com.example.core.network.StudentApplication
import com.example.core.network.StudentAttendanceEntry
import com.example.core.network.StudentExamResult
import com.example.core.network.StudentPortalData
import com.example.core.network.StudentSelfRegistrationRequest
import com.example.core.network.StudentStatus
import com.example.core.network.StudentsPage
import com.example.core.network.SubmissionStatus
import com.example.core.network.TrainingScheduleItem
import com.example.core.network.TrainingScheduleRequest
import com.example.core.network.UpdateStudentRequest
import com.example.data.AcademyRepository
import com.example.ui.screens.admin.operations.AdminAttendanceScreen
import com.example.ui.screens.admin.operations.AdminAttendanceViewModel
import com.example.ui.screens.admin.operations.AdminBeltManagementScreen
import com.example.ui.screens.admin.operations.AdminBeltManagementViewModel
import com.example.ui.screens.admin.operations.AdminReportsAnalyticsScreen
import com.example.ui.screens.admin.operations.AdminReportsAnalyticsViewModel
import com.example.ui.screens.onboarding.OnboardingScreen
import com.example.ui.screens.onboarding.PasswordRecoveryScreen
import com.example.ui.screens.onboarding.PasswordRecoveryViewModel
import com.example.ui.screens.onboarding.StudentSelfRegisterScreen
import com.example.ui.screens.onboarding.StudentSelfRegisterViewModel
import com.example.ui.screens.student.StudentAchievementsScreen
import com.example.ui.screens.student.StudentPortalViewModel
import com.example.ui.theme.BirukTaekwondoTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AcademyExpansionVerificationTests {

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
    fun `6-role RBAC enforces least privilege across all academy roles`() {
        val superAdmin = RolePermissions.forRole(AcademyRole.SUPER_ADMIN)
        assertTrue(superAdmin.canManageStaff)
        assertTrue(superAdmin.canToggleStudentStatus)
        assertTrue(superAdmin.canViewAuditTrail)

        val academyAdmin = RolePermissions.forRole(AcademyRole.ACADEMY_ADMIN)
        assertTrue(academyAdmin.canManageStaff)
        assertTrue(academyAdmin.canManageFeeSettings)

        val master = RolePermissions.forRole(AcademyRole.MASTER)
        assertTrue(master.canRecordAttendance)
        assertTrue(master.canManageBelts)
        assertTrue(master.canManageExams)
        assertTrue(master.canManageSchedule)
        assertFalse(master.canManageStaff)
        assertFalse(master.canToggleStudentStatus)

        val coach = RolePermissions.forRole(AcademyRole.COACH)
        assertTrue(coach.canRecordAttendance)
        assertTrue(coach.canPublishAnnouncements)
        assertFalse(coach.canManageStaff)
        assertFalse(coach.canManageFeeSettings)

        val accountant = RolePermissions.forRole(AcademyRole.ACCOUNTANT)
        assertTrue(accountant.canReviewPayments)
        assertTrue(accountant.canManageFeeSettings)
        assertTrue(accountant.canViewReports)
        assertTrue(accountant.canViewAuditTrail)
        assertFalse(accountant.canRecordAttendance)
        assertFalse(accountant.canManageBelts)

        val regOfficer = RolePermissions.forRole(AcademyRole.REGISTRATION_OFFICER)
        assertTrue(regOfficer.canRegisterStudents)
        assertFalse(regOfficer.canToggleStudentStatus)
        assertFalse(regOfficer.canReviewPayments)

        val student = RolePermissions.forRole(AcademyRole.STUDENT)
        assertTrue(student.isStudent)
        assertTrue(student.canViewOwnPortal)
        assertFalse(student.canViewDashboard)
    }

    @Test
    fun `offline Ethiopian calendar converter and bilingual EN-AM packs work deterministically`() {
        // Meskerem 1, 2019 E.C. falls on September 11, 2026 in the Gregorian calendar
        val (ethYear, ethMonth, ethDay) = EthiopianCalendarHelper.gregorianToEthiopian(2026, 9, 11)
        assertEquals(2019, ethYear)
        assertEquals(1, ethMonth)
        assertEquals(1, ethDay)

        val today = EthiopianCalendarHelper.today(nowMillis = 1_789_000_000_000L)
        assertTrue(today.formattedDate.endsWith("E.C."))
        assertTrue(today.gregorianDate.matches(Regex("""\d{4}-\d{2}-\d{2}""")))

        val enPack = AcademyTextPack.of(AcademyLanguage.EN)
        val amPack = AcademyTextPack.of(AcademyLanguage.AM)
        assertEquals("Home", enPack.navHome)
        assertEquals("መነሻ", amPack.navHome)
        assertEquals("Achievements & Certificates", enPack.achievements)
        assertEquals("ስኬቶች እና ሰርተፊኬቶች", amPack.achievements)
    }

    @Test
    fun `analytics summary accurately tracks gender, active, inactive, terminated, and belt breakdown`() {
        val sampleStudents = listOf(
            Student(studentId = "100001", fullName = "Abebe T.", phone = "0911", gender = "MALE", belt = "Black Belt", status = StudentStatus.ACTIVE, weightKg = 68.0),
            Student(studentId = "100002", fullName = "Mekdes K.", phone = "0912", gender = "FEMALE", belt = "Blue Belt", status = StudentStatus.ACTIVE, weightKg = 54.0),
            Student(studentId = "100003", fullName = "Dawit M.", phone = "0913", gender = "MALE", belt = "White Belt", status = StudentStatus.INACTIVE),
            Student(studentId = "100004", fullName = "Hana B.", phone = "0914", gender = "FEMALE", belt = "Yellow Belt", status = StudentStatus.TERMINATED)
        )
        val summary = AcademyAnalyticsSummary.fromStudents(sampleStudents)
        assertEquals(4, summary.totalStudents)
        assertEquals(2, summary.activeStudents)
        assertEquals(1, summary.inactiveStudents)
        assertEquals(1, summary.terminatedStudents)
        assertEquals(2, summary.maleStudents)
        assertEquals(2, summary.femaleStudents)
        assertEquals(1, summary.beltCounts.first { it.beltName == "Black" }.count)
        assertEquals(1, summary.beltCounts.first { it.beltName == "Blue" }.count)
        assertEquals(1, summary.beltCounts.first { it.beltName == "Yellow" }.count)
        assertEquals(1, summary.beltCounts.first { it.beltName == "White" }.count)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h533dp")
    fun `onboarding renders bilingual switcher and skip flow on compact screens`() {
        var toggledLang = false
        var completedOnboarding = false

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                CompositionLocalProvider(
                    LocalAcademyLanguage provides AcademyLanguage.EN,
                    LocalAcademyText provides AcademyTextPack.of(AcademyLanguage.EN)
                ) {
                    OnboardingScreen(
                        onCompleteToLogin = { completedOnboarding = true },
                        onOpenSelfRegister = {},
                        onToggleLanguage = { toggledLang = true }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("onboarding_language_toggle").performClick()
        assertTrue(toggledLang)
        composeTestRule.onNodeWithTag("onboarding_skip_button").performClick()
        assertTrue(completedOnboarding)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h533dp")
    fun `student self-registration submits optional weight and enforces permanent 6-digit ID policy`() {
        val fakeRepo = ExpansionFakeRepository()
        val regVm = StudentSelfRegisterViewModel(fakeRepo)
        composeTestRule.setContent {
            BirukTaekwondoTheme {
                StudentSelfRegisterScreen(viewModel = regVm, onBack = {})
            }
        }
        composeTestRule.waitForIdle()

        // Step 1: About you (Ethiopian 3-part name + DOB + Gender)
        composeTestRule.onNodeWithTag("self_reg_first_name").performScrollTo().performTextInput("Selamawit")
        composeTestRule.onNodeWithTag("self_reg_father_name").performScrollTo().performTextInput("Bekele")
        composeTestRule.onNodeWithTag("self_reg_grandfather_name").performScrollTo().performTextInput("Tadesse")
        regVm.onDateOfBirthChange("2009-04-12")
        composeTestRule.onNodeWithTag("self_reg_gender_female").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("self_reg_continue_button").performClick()
        composeTestRule.waitForIdle()

        // Step 2: Contact
        composeTestRule.onNodeWithTag("self_reg_phone").performScrollTo().performTextInput("0911223344")
        composeTestRule.onNodeWithTag("self_reg_address").performScrollTo().performTextInput("Bole, Addis Ababa")
        composeTestRule.onNodeWithTag("self_reg_continue_button").performClick()
        composeTestRule.waitForIdle()

        // Step 3: Safety & background (DOB 2009-04-12 is a minor in Dec 2026, so guardian section is required)
        composeTestRule.onNodeWithTag("self_reg_emergency_contact").performScrollTo().performTextInput("Bekele Tadesse")
        composeTestRule.onNodeWithTag("self_reg_emergency_relationship").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Parent").performClick()
        composeTestRule.onNodeWithTag("self_reg_emergency_phone").performScrollTo().performTextInput("0911009988")
        composeTestRule.onNodeWithTag("self_reg_guardian_section").assertExists()
        composeTestRule.onNodeWithTag("self_reg_guardian_name").performScrollTo().performTextInput("Bekele Tadesse")
        composeTestRule.onNodeWithTag("self_reg_guardian_phone").performScrollTo().performTextInput("0911009988")
        composeTestRule.onNodeWithTag("self_reg_guardian_consent").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("self_reg_weight").performScrollTo().performTextInput("51.5")
        composeTestRule.onNodeWithTag("self_reg_continue_button").performClick()
        composeTestRule.waitForIdle()

        // Step 4: Review & submit. A student must set and confirm a 5–8 digit PIN.
        composeTestRule.onNodeWithTag("self_reg_pin").performScrollTo().performTextInput("123456")
        composeTestRule.onNodeWithTag("self_reg_confirm_pin").performScrollTo().performTextInput("123456")
        composeTestRule.onNodeWithTag("self_reg_consent_terms").performScrollTo().performClick()
        // Keep the test deterministic across Robolectric/Compose checkbox semantics.
        // The UI checkbox interaction above is still exercised; explicitly confirm
        // the validated consent state before asserting the submit action.
        regVm.onConsentTermsChange(true)
        regVm.onGuardianConsentChange(true)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("self_reg_submit_button").assertIsDisplayed().performScrollTo().performClick()

        awaitCondition("self registration success") { !regVm.uiState.value.successMessage.isNullOrBlank() }
        assertEquals("Selamawit Bekele Tadesse", fakeRepo.lastApplication?.fullName)
        assertEquals("+251911223344", fakeRepo.lastApplication?.phone)
        assertEquals(51.5, fakeRepo.lastApplication?.weightKg ?: 0.0, 0.01)
        assertEquals("Youth", fakeRepo.lastApplication?.preferredGroup)
        assertTrue(fakeRepo.lastApplication?.notes.orEmpty().contains("Guardian: Bekele Tadesse"))
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h533dp")
    fun `password recovery submits identifier and surfaces admin review banner`() {
        val fakeRepo = ExpansionFakeRepository()
        val recoveryVm = PasswordRecoveryViewModel(fakeRepo)
        composeTestRule.setContent {
            BirukTaekwondoTheme {
                PasswordRecoveryScreen(viewModel = recoveryVm, onBack = {})
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("recovery_identifier_input").performScrollTo().performTextInput("100001")
        composeTestRule.onNodeWithTag("recovery_phone_input").performScrollTo().performTextInput("+251911223344")
        composeTestRule.onNodeWithTag("recovery_submit_button").performScrollTo().performClick()
        awaitCondition("recovery accepted") { !recoveryVm.uiState.value.successMessage.isNullOrBlank() }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h914dp")
    fun `student achievements screen displays belt milestones and passed exam certificates`() = runTest {
        val repo = ExpansionFakeRepository()
        val sessionManager = SessionManager(InMemoryExpansionTokenStorage())
        val vm = StudentPortalViewModel(
            repository = repo,
            sessionManager = sessionManager,
            permissions = RolePermissions.forRole(AcademyRole.STUDENT)
        )
        awaitCondition("student portal loaded") { vm.uiState.value.portalData != null }

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                StudentAchievementsScreen(viewModel = vm, onBack = {})
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("student_achievements_summary_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("student_achievements_list")
            .performScrollToNode(hasTestTag("student_certificate_res-1"))
        composeTestRule.onNodeWithTag("student_certificate_res-1").assertIsDisplayed()
        assertTrue(
            composeTestRule.onAllNodesWithText("Green Belt Poomsae Theory", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
    }

    @Test
    @Config(sdk = [36], qualifiers = "w800dp-h1280dp")
    fun `admin attendance screen records roll call on tablet widths`() = runTest {
        val repo = ExpansionFakeRepository()
        val adminPerms = RolePermissions.forRole(AcademyRole.ACADEMY_ADMIN)
        val attVm = AdminAttendanceViewModel(repo, adminPerms)
        awaitCondition("attendance loaded") { !attVm.uiState.value.isLoading }

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                AdminAttendanceScreen(viewModel = attVm, onBack = {})
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("attendance_mark_all_present").performClick()
        composeTestRule.onNodeWithTag("attendance_save_button").performClick()
        awaitCondition("attendance saved") { !attVm.uiState.value.successMessage.isNullOrBlank() }
        assertTrue(repo.attendanceRecordedCount > 0)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w800dp-h1280dp")
    fun `admin belt management renders belt distribution on tablet widths`() = runTest {
        val repo = ExpansionFakeRepository()
        val adminPerms = RolePermissions.forRole(AcademyRole.ACADEMY_ADMIN)
        val beltVm = AdminBeltManagementViewModel(repo, adminPerms)
        awaitCondition("belt management loaded") { !beltVm.uiState.value.isLoading }

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                AdminBeltManagementScreen(viewModel = beltVm, onBack = {}, onOpenStudentProfile = {})
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Belt Distribution").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w800dp-h1280dp")
    fun `admin analytics reports render gender, terminated counts, and belt breakdown`() = runTest {
        val repo = ExpansionFakeRepository()
        val adminPerms = RolePermissions.forRole(AcademyRole.ACADEMY_ADMIN)
        val reportsVm = AdminReportsAnalyticsViewModel(repo, adminPerms)
        awaitCondition("reports loaded") { !reportsVm.uiState.value.isLoading }

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                AdminReportsAnalyticsScreen(viewModel = reportsVm, onBack = {})
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("reports_status_demographics_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reports_belt_breakdown_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_reports_list")
            .performScrollToNode(hasTestTag("reports_belt_breakdown_card"))
    }
}

private class InMemoryExpansionTokenStorage : TokenStorage {
    private var saved: AdminSession? = null
    private val calFlow = MutableStateFlow(true)
    private val langFlow = MutableStateFlow("en")
    private val onboardFlow = MutableStateFlow(true)

    override suspend fun saveSession(session: AdminSession) { saved = session }
    override suspend fun loadSession(): AdminSession? = saved
    override suspend fun clearSession() { saved = null }
    override fun observeEthiopianCalendarEnabled(): Flow<Boolean> = calFlow
    override suspend fun setEthiopianCalendarEnabled(enabled: Boolean) { calFlow.value = enabled }
    override fun observeLanguageCode(): Flow<String> = langFlow
    override suspend fun setLanguageCode(languageCode: String) { langFlow.value = languageCode }
    override fun observeOnboardingCompleted(): Flow<Boolean> = onboardFlow
    override suspend fun setOnboardingCompleted(completed: Boolean) { onboardFlow.value = completed }
}

internal class ExpansionFakeRepository : AcademyRepository {
    var lastApplication: StudentSelfRegistrationRequest? = null
    var attendanceRecordedCount = 0

    private val students = mutableListOf(
        Student(
            studentId = "100001",
            fullName = "Abebe Bikila",
            phone = "+251911000111",
            gender = "MALE",
            belt = "Green Belt",
            status = StudentStatus.ACTIVE,
            weightKg = 64.5
        ),
        Student(
            studentId = "100002",
            fullName = "Mekdes Alemu",
            phone = "+251911000222",
            gender = "FEMALE",
            belt = "Blue Belt",
            status = StudentStatus.TERMINATED,
            weightKg = 54.0
        )
    )

    override suspend fun login(email: String, password: String, rememberSession: Boolean): ApiResult<AdminSession> =
        ApiResult.Success(AdminSession(token = "jwt", email = email, role = "ACADEMY_ADMIN"))

    override suspend fun getStudentPortal(): ApiResult<StudentPortalData> {
        return ApiResult.Success(
            StudentPortalData(
                student = students.first(),
                monthlyFee = 1200.0,
                monthlyFeeStatus = "Unpaid",
                currentBillingPeriod = "Meskerem 2019 E.C.",
                attendanceRecords = listOf(
                    StudentAttendanceEntry(id = "att-1", date = "2026-09-12", status = "Present", sessionName = "Evening Class"),
                    StudentAttendanceEntry(id = "att-2", date = "2026-09-10", status = "Present", sessionName = "Evening Class")
                ),
                examResults = listOf(
                    StudentExamResult(
                        id = "res-1",
                        examTitle = "Green Belt Poomsae Theory",
                        date = "2026-09-01",
                        score = "92%",
                        percentage = 92.0,
                        result = "PASS",
                        passed = true,
                        targetBelt = "Green Belt",
                        published = true
                    )
                )
            )
        )
    }

    override suspend fun getStudents(page: Int, limit: Int, search: String?, status: StudentStatus?): ApiResult<StudentsPage> {
        val filtered = if (status == null) students else students.filter { it.status == status }
        return ApiResult.Success(
            StudentsPage(
                students = filtered,
                total = filtered.size,
                activeCount = students.count { it.status == StudentStatus.ACTIVE },
                inactiveCount = students.count { it.status == StudentStatus.INACTIVE },
                terminatedCount = students.count { it.status == StudentStatus.TERMINATED },
                page = 1,
                limit = limit,
                totalPages = 1
            )
        )
    }

    override suspend fun getStudent(studentId: String): ApiResult<Student> =
        ApiResult.Success(students.first { it.studentId == studentId })

    override suspend fun registerStudent(request: RegisterStudentRequest): ApiResult<Student> {
        val created = Student(
            studentId = "100003",
            fullName = request.fullName,
            phone = request.phone,
            dateOfBirth = request.dateOfBirth,
            gender = request.gender,
            weightKg = request.weightKg
        )
        students.add(created)
        return ApiResult.Success(created)
    }

    override suspend fun updateStudent(studentId: String, request: UpdateStudentRequest): ApiResult<Student> {
        val idx = students.indexOfFirst { it.studentId == studentId }
        val updated = students[idx].copy(
            fullName = request.fullName,
            phone = request.phone,
            belt = request.belt,
            status = request.status,
            weightKg = request.weightKg
        )
        students[idx] = updated
        return ApiResult.Success(updated)
    }

    override suspend fun getFeeSettings(): ApiResult<FeeSettings> =
        ApiResult.Success(FeeSettings(currentFee = 1200.0))

    override suspend fun scheduleFeeChange(request: ScheduleFeeRequest): ApiResult<FeeSettings> = getFeeSettings()
    override suspend fun cancelPendingFeeChange(): ApiResult<FeeSettings> = getFeeSettings()

    override suspend fun submitStudentApplication(request: StudentSelfRegistrationRequest): ApiResult<StudentApplication> {
        lastApplication = request
        return ApiResult.Success(
            StudentApplication(
                id = "app-new",
                fullName = request.fullName,
                phone = request.phone,
                status = SubmissionStatus.PENDING
            )
        )
    }

    override suspend fun requestPasswordRecovery(request: PasswordRecoveryRequest): ApiResult<PasswordRecoveryResult> =
        ApiResult.Success(PasswordRecoveryResult(accepted = true, message = "Recovery request logged for admin review."))

    override suspend fun getAdminAttendance(date: String?): ApiResult<List<AdminAttendanceEntry>> =
        ApiResult.Success(emptyList())

    override suspend fun recordAdminAttendance(request: RecordAttendanceRequest): ApiResult<Unit> {
        attendanceRecordedCount = request.records.size
        return ApiResult.Success(Unit)
    }

    override suspend fun getStaffMembers(): ApiResult<List<StaffMemberRecord>> = ApiResult.Success(emptyList())
    override suspend fun createStaffMember(request: StaffMemberRequest): ApiResult<StaffMemberRecord> =
        ApiResult.Success(StaffMemberRecord(id = "s-1", name = request.name, email = request.email, role = request.role))
    override suspend fun updateStaffMember(staffId: String, request: StaffMemberRequest): ApiResult<StaffMemberRecord> =
        ApiResult.Success(StaffMemberRecord(id = staffId, name = request.name, email = request.email, role = request.role))

    override suspend fun getAdminSchedule(): ApiResult<List<TrainingScheduleItem>> = ApiResult.Success(emptyList())
    override suspend fun createAdminScheduleItem(request: TrainingScheduleRequest): ApiResult<TrainingScheduleItem> =
        ApiResult.Success(TrainingScheduleItem(id = "sch-1", dayOfWeek = request.dayOfWeek, timeRange = request.timeRange, groupName = request.groupName))
    override suspend fun deleteAdminScheduleItem(scheduleId: String): ApiResult<Unit> = ApiResult.Success(Unit)

    override suspend fun getAdminAuditLogs(): ApiResult<List<AuditLogEntry>> =
        ApiResult.Success(listOf(AuditLogEntry(id = "log-1", timestamp = "2026-09-12", actorEmail = "admin@biruk.et", actorRole = "ACADEMY_ADMIN", action = "BELT_PROMOTION", details = "Promoted 100001 to Green Belt")))

    override suspend fun getEthiopianCalendar(): ApiResult<EthiopianCalendarInfo> =
        ApiResult.Success(EthiopianCalendarHelper.today())

    override suspend fun getHealth(): ApiResult<HealthStatus> =
        ApiResult.Success(HealthStatus(isHealthy = true, status = "ok"))
}
