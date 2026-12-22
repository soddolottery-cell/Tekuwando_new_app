package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.core.auth.NotificationPreferences
import com.example.core.auth.SessionManager
import com.example.core.auth.TokenStorage
import com.example.core.i18n.AcademyLanguage
import com.example.core.i18n.AcademyTextPack
import com.example.core.i18n.LocalAcademyText
import com.example.core.network.AcademyBankAccountRequest
import com.example.core.network.AcademyRole
import com.example.core.network.AdminSession
import com.example.core.network.ApiResult
import com.example.core.network.EthiopianCalendarInfo
import com.example.core.network.FeeSettings
import com.example.core.network.HealthStatus
import com.example.core.network.PaymentSubmission
import com.example.core.network.RegisterStudentRequest
import com.example.core.network.RolePermissions
import com.example.core.network.ScheduleFeeRequest
import com.example.core.network.Student
import com.example.core.network.StudentApplication
import com.example.core.network.StudentAttendanceEntry
import com.example.core.network.StudentPortalData
import com.example.core.network.StudentStatus
import com.example.core.network.StudentsPage
import com.example.core.network.SubmissionStatus
import com.example.core.network.TrainingScheduleItem
import com.example.core.network.UpdateStudentRequest
import com.example.data.AcademyRepository
import com.example.ui.navigation.AdaptiveShellScaffold
import com.example.ui.navigation.StudentRoutes
import com.example.ui.navigation.studentTopLevelDestinations
import com.example.ui.screens.dashboard.DashboardScreen
import com.example.ui.screens.dashboard.DashboardViewModel
import com.example.ui.screens.login.LoginScreen
import com.example.ui.screens.login.LoginViewModel
import com.example.ui.screens.onboarding.OnboardingScreen
import com.example.ui.screens.student.StudentDashboardScreen
import com.example.ui.screens.student.StudentPortalViewModel
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.BirukTaekwondoTheme
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.GoldBright
import com.example.ui.theme.SoftPorcelain
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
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
class Phase8ResponsiveAccessibilityQaTests {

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
    @Config(sdk = [36], qualifiers = "w320dp-h640dp")
    fun `w320dp compact bottom bar keeps all 5 student tabs visible with 48dp min touch targets at 1_5x fontScale`() {
        var currentRoute by mutableStateOf(StudentRoutes.HOME)

        composeTestRule.setContent {
            BirukTaekwondoTheme(language = AcademyLanguage.EN, darkTheme = false) {
                CompositionLocalProvider(LocalDensity provides Density(density = 1f, fontScale = 1.5f)) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AdaptiveShellScaffold(
                            destinations = studentTopLevelDestinations,
                            currentRoute = currentRoute,
                            showTopLevelNav = true,
                            onNavigateTopLevel = { currentRoute = it }
                        ) {
                            Text("Content for $currentRoute")
                        }
                    }
                }
            }
        }

        composeTestRule.onNodeWithTag("adaptive_bottom_bar").assertIsDisplayed()
        assertTrue(
            composeTestRule.onAllNodesWithTag("adaptive_navigation_rail").fetchSemanticsNodes().isEmpty()
        )
        studentTopLevelDestinations.forEach { dest ->
            composeTestRule.onNodeWithTag(dest.testTag)
                .assertIsDisplayed()
                .assertWidthIsAtLeast(48.dp)
                .assertHeightIsAtLeast(48.dp)
        }

        composeTestRule.onNodeWithTag("student_nav_progress").performClick()
        assertEquals(StudentRoutes.PROGRESS, currentRoute)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h891dp")
    fun `w411dp standard phone viewport renders bottom bar cleanly and routes between tabs`() {
        var currentRoute by mutableStateOf(StudentRoutes.HOME)

        composeTestRule.setContent {
            BirukTaekwondoTheme(language = AcademyLanguage.EN, darkTheme = false) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AdaptiveShellScaffold(
                        destinations = studentTopLevelDestinations,
                        currentRoute = currentRoute,
                        showTopLevelNav = true,
                        onNavigateTopLevel = { currentRoute = it }
                    ) {
                        Text("Phone view $currentRoute")
                    }
                }
            }
        }

        composeTestRule.onNodeWithTag("adaptive_bottom_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("student_nav_payments").performClick()
        assertEquals(StudentRoutes.FEES, currentRoute)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w840dp-h800dp")
    fun `w840dp expanded tablet viewport switches to NavigationRail and routes between tabs`() {
        var currentRoute by mutableStateOf(StudentRoutes.HOME)

        composeTestRule.setContent {
            BirukTaekwondoTheme(language = AcademyLanguage.EN, darkTheme = true) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AdaptiveShellScaffold(
                        destinations = studentTopLevelDestinations,
                        currentRoute = currentRoute,
                        showTopLevelNav = true,
                        onNavigateTopLevel = { currentRoute = it }
                    ) {
                        Text("Tablet view $currentRoute")
                    }
                }
            }
        }

        composeTestRule.onNodeWithTag("adaptive_navigation_rail").assertIsDisplayed()
        assertTrue(
            composeTestRule.onAllNodesWithTag("adaptive_bottom_bar").fetchSemanticsNodes().isEmpty()
        )
        studentTopLevelDestinations.forEach { dest ->
            composeTestRule.onNodeWithTag(dest.testTag)
                .assertIsDisplayed()
                .assertWidthIsAtLeast(48.dp)
                .assertHeightIsAtLeast(48.dp)
        }

        composeTestRule.onNodeWithTag("student_nav_progress").performClick()
        assertEquals(StudentRoutes.PROGRESS, currentRoute)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp")
    fun `StudentDashboardScreen renders cleanly on w320dp at 1_5x fontScale in dark mode`() {
        val repo = Phase8QaRepository()
        val sessionManager = SessionManager(Phase8MemoryTokenStorage())
        val vm = StudentPortalViewModel(repo, sessionManager, RolePermissions.forRole(AcademyRole.STUDENT))
        var isDarkSeen = false

        composeTestRule.setContent {
            BirukTaekwondoTheme(language = AcademyLanguage.EN, darkTheme = true) {
                isDarkSeen = AcademyTheme.colors.isDark
                CompositionLocalProvider(LocalDensity provides Density(density = 1f, fontScale = 1.5f)) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        StudentDashboardScreen(
                            viewModel = vm,
                            fallbackName = "Abebe Bikila",
                            fallbackStudentId = "BTA-2026-001",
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
            }
        }

        assertTrue(isDarkSeen)
        awaitCondition("student hero card displayed") {
            composeTestRule.onAllNodesWithTag("dashboard_belt_hero_card").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("student_dashboard_welcome").assertIsDisplayed()
        composeTestRule.onNodeWithTag("student_dashboard_notifications_bell")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithTag("student_dashboard_list")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("student_tile_more"))
        composeTestRule.onNodeWithTag("student_tile_more")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("student_dashboard_refresh")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w840dp-h800dp")
    fun `DashboardScreen adapts cleanly to w840dp wide layout and light-dark theme tokens`() {
        val repo = Phase8QaRepository()
        val vm = DashboardViewModel(repo, RolePermissions.forRole(AcademyRole.ADMIN))
        var lightBg = SoftPorcelain
        var darkBg = DarkBackground
        var darkHeading = GoldBright

        composeTestRule.setContent {
            BirukTaekwondoTheme(language = AcademyLanguage.EN, darkTheme = false) {
                lightBg = AcademyTheme.colors.pageBackground
            }
            BirukTaekwondoTheme(language = AcademyLanguage.EN, darkTheme = true) {
                darkBg = AcademyTheme.colors.pageBackground
                darkHeading = AcademyTheme.colors.brandHeading
                Box(modifier = Modifier.fillMaxSize()) {
                    DashboardScreen(
                        viewModel = vm,
                        adminName = "Biruk Tesfa",
                        showEthiopianCalendar = true,
                        onNavigateToStudents = {},
                        onNavigateToRegister = {},
                        onNavigateToFees = {},
                        onNavigateToSettings = {},
                        onOpenStudentProfile = {}
                    )
                }
            }
        }

        assertEquals(SoftPorcelain, lightBg)
        assertEquals(DarkBackground, darkBg)
        assertEquals(GoldBright, darkHeading)
        awaitCondition("dashboard KPIs rendered") {
            composeTestRule.onAllNodesWithTag("kpi_total_students").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("kpi_total_students").assertIsDisplayed()
        composeTestRule.onNodeWithTag("kpi_active_students").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_role_badge").assertIsDisplayed()
    }

    @Test
    fun `localization packs EN AM and OM have complete non-blank translations and switch live in UI`() {
        AcademyLanguage.entries.forEach { lang ->
            val pack = AcademyTextPack.of(lang)
            val fields = listOf(
                pack.academyTitle, pack.tagline, pack.navHome, pack.navTraining,
                pack.navProgress, pack.navPayments, pack.navAttendance, pack.navFees,
                pack.navExams, pack.navProfile, pack.navDashboard, pack.navStudents,
                pack.navRegister, pack.navSettings, pack.welcomeBack, pack.signInTitle,
                pack.signInAction, pack.studentRegistration, pack.forgotPassword,
                pack.monthlyFee, pack.attendance, pack.beltRank, pack.onlineExams,
                pack.examResults, pack.trainingSchedule, pack.learningCentre,
                pack.parentPortal, pack.certificates, pack.announcements,
                pack.notifications, pack.achievements, pack.profileTitle,
                pack.accountSettings, pack.ethiopianCalendar, pack.languageLabel,
                pack.appearanceTitle, pack.appearanceSubtitle, pack.signOut,
                pack.paidAlreadyMessage, pack.skip, pack.next, pack.getStarted,
                pack.quickShortcutsTitle, pack.quickActionsTitle, pack.financeApprovalsTitle,
                pack.recentActivitiesTitle, pack.recentStudentsTitle, pack.academyOperationsTitle,
                pack.analyticsTitle, pack.payFee, pack.details, pack.markAllRead,
                pack.markRead, pack.changePasswordLabel, pack.supportTitle,
                pack.helpCentre, pack.privacyPolicy, pack.termsConditions,
                pack.onlineStatus, pack.offlineStatus, pack.offlineBannerTitle,
                pack.offlineBannerSubtitle, pack.retryLabel
            )
            fields.forEach { value ->
                assertFalse("Blank localized value for ${lang.name}", value.isBlank())
            }
        }

        var selectedLang by mutableStateOf(AcademyLanguage.AM)
        composeTestRule.setContent {
            BirukTaekwondoTheme(language = selectedLang, darkTheme = false) {
                val txt = LocalAcademyText.current
                Box(modifier = Modifier.fillMaxSize()) {
                    OnboardingScreen(
                        onCompleteToLogin = {},
                        onOpenSelfRegister = {},
                        onToggleLanguage = { selectedLang = selectedLang.next() }
                    )
                    Text(txt.navPayments)
                }
            }
        }

        composeTestRule.onNodeWithText(AcademyTextPack.of(AcademyLanguage.AM).skip).assertIsDisplayed()
        composeTestRule.onNodeWithTag("onboarding_language_toggle")
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(AcademyTextPack.of(AcademyLanguage.OM).skip).assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp")
    fun `LoginScreen preserves 48dp touch targets and renders cleanly at w320dp with 1_5x fontScale`() {
        val repo = Phase8QaRepository()
        val loginVm = LoginViewModel(repo)

        composeTestRule.setContent {
            BirukTaekwondoTheme(language = AcademyLanguage.EN, darkTheme = false) {
                CompositionLocalProvider(LocalDensity provides Density(density = 1f, fontScale = 1.5f)) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        LoginScreen(
                            viewModel = loginVm,
                            onOpenOnboarding = {},
                            onOpenSelfRegister = {},
                            onOpenPasswordRecovery = {},
                            onToggleLanguage = {}
                        )
                    }
                }
            }
        }

        composeTestRule.onNodeWithTag("login_email_input")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("login_password_input")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("login_submit_button")
            .performScrollTo()
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithTag("login_self_register_button")
            .performScrollTo()
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithTag("toggle_password_visibility")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("login_language_toggle")
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun `unknown role remains strictly denied by default`() {
        val unknown = RolePermissions.forRole(AcademyRole.UNKNOWN)
        assertFalse(unknown.canViewDashboard)
        assertFalse(unknown.canViewStudents)
        assertFalse(unknown.canRegisterStudents)
        assertFalse(unknown.canViewOwnPortal)
        assertFalse(unknown.canViewLinkedChildren)
        assertFalse(unknown.canReviewPayments)
    }
}

private class Phase8MemoryTokenStorage : TokenStorage {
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

private class Phase8QaRepository : AcademyRepository {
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
        ApiResult.Error("Unused")

    override suspend fun getStudents(page: Int, limit: Int, search: String?, status: StudentStatus?) =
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

    override suspend fun getStudent(studentId: String) = ApiResult.Success(sampleStudent)
    override suspend fun registerStudent(request: RegisterStudentRequest) = ApiResult.Error("Unused")
    override suspend fun updateStudent(studentId: String, request: UpdateStudentRequest) = ApiResult.Success(sampleStudent)
    override suspend fun getFeeSettings() = ApiResult.Success(FeeSettings(currentFee = 1200.0, currency = "ETB"))
    override suspend fun scheduleFeeChange(request: ScheduleFeeRequest) = getFeeSettings()
    override suspend fun cancelPendingFeeChange() = getFeeSettings()
    override suspend fun getEthiopianCalendar() = ApiResult.Success(
        EthiopianCalendarInfo(year = 2019, month = 4, monthName = "Tahsas", day = 9, formattedDate = "Tahsas 9, 2019")
    )
    override suspend fun getHealth() = ApiResult.Success(HealthStatus(isHealthy = true, status = "Healthy"))
    override suspend fun getStudentApplications(): ApiResult<List<StudentApplication>> = ApiResult.Success(emptyList())
    override suspend fun getPaymentSubmissions(): ApiResult<List<PaymentSubmission>> = ApiResult.Success(emptyList())

    override suspend fun getStudentPortal() = ApiResult.Success(
        StudentPortalData(
            student = sampleStudent,
            monthlyFee = 1200.0,
            monthlyFeeStatus = "Paid",
            currentBillingPeriod = "Tahsas 2019 E.C.",
            attendanceRecords = listOf(StudentAttendanceEntry("a1", "2026-12-10", "Present", "Evening")),
            trainingSchedule = listOf(TrainingScheduleItem("s1", "Mon / Wed", "17:30 - 19:00", "Youth Elite", "Coach Biruk", "Main Dojang")),
            paymentSubmissions = listOf(
                PaymentSubmission(
                    id = "p1",
                    studentId = "BTA-2026-001",
                    studentName = "Abebe Bikila",
                    bankReference = "FT112233",
                    billingPeriodLabel = "Tahsas 2019",
                    amount = 1200.0,
                    status = SubmissionStatus.APPROVED
                )
            )
        )
    )
}
