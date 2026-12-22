package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.lifecycle.SavedStateHandle
import com.example.core.i18n.AcademyLanguage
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
import com.example.core.network.StudentPortalData
import com.example.core.network.StudentStatus
import com.example.core.network.StudentsPage
import com.example.core.network.TelegramPairCode
import com.example.core.network.UpdateStudentRequest
import com.example.data.AcademyRepository
import com.example.ui.screens.login.LoginAuthState
import com.example.ui.screens.login.LoginErrorType
import com.example.ui.screens.login.LoginScreen
import com.example.ui.screens.login.LoginViewModel
import com.example.ui.screens.onboarding.OnboardingScreen
import com.example.ui.screens.onboarding.OnboardingViewModel
import com.example.ui.theme.BirukTaekwondoTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class FirstRunExperienceTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private class FirstRunFakeRepo(
        var shouldFailLogin: Boolean = false,
        var loginErrorMessage: String = "Invalid credentials"
    ) : AcademyRepository {
        private val sampleStudent = Student(
            studentId = "100001",
            fullName = "Abebe Bikila",
            phone = "+251911000111",
            belt = "White Belt",
            status = StudentStatus.ACTIVE,
            registrationDate = "2026-09-01"
        )

        override suspend fun login(email: String, password: String, rememberSession: Boolean): ApiResult<AdminSession> =
            if (shouldFailLogin) ApiResult.Error(loginErrorMessage)
            else ApiResult.Success(AdminSession(token = "jwt", email = email, role = "ADMIN"))

        override suspend fun studentLogin(studentId: String, password: String, rememberSession: Boolean): ApiResult<AdminSession> =
            if (shouldFailLogin) ApiResult.Error(loginErrorMessage)
            else ApiResult.Success(AdminSession(token = "stu-jwt", email = studentId, role = "STUDENT", userType = "student", studentId = studentId))

        override suspend fun getStudentPortal(): ApiResult<StudentPortalData> = ApiResult.Error("Not used")
        override suspend fun submitPaymentEvidence(request: PaymentEvidenceSubmissionRequest): ApiResult<PaymentSubmission> = ApiResult.Error("Not used")
        override suspend fun getStudents(page: Int, limit: Int, search: String?, status: StudentStatus?): ApiResult<StudentsPage> =
            ApiResult.Success(StudentsPage(students = listOf(sampleStudent), total = 1, activeCount = 1, inactiveCount = 0, page = 1, limit = limit, totalPages = 1))
        override suspend fun getStudent(studentId: String): ApiResult<Student> = ApiResult.Success(sampleStudent)
        override suspend fun registerStudent(request: RegisterStudentRequest): ApiResult<Student> = ApiResult.Success(sampleStudent)
        override suspend fun updateStudent(studentId: String, request: UpdateStudentRequest): ApiResult<Student> = ApiResult.Success(sampleStudent)
        override suspend fun getFeeSettings(): ApiResult<FeeSettings> = ApiResult.Success(FeeSettings(currentFee = 200.0))
        override suspend fun scheduleFeeChange(request: ScheduleFeeRequest): ApiResult<FeeSettings> = getFeeSettings()
        override suspend fun cancelPendingFeeChange(): ApiResult<FeeSettings> = getFeeSettings()
        override suspend fun generateTelegramPairCode(): ApiResult<TelegramPairCode> = ApiResult.Success(TelegramPairCode(code = "123456", expiresInSeconds = 600L))
        override suspend fun getStudentApplications(): ApiResult<List<StudentApplication>> = ApiResult.Success(emptyList())
        override suspend fun approveStudentApplication(applicationId: String): ApiResult<StudentApplication> = ApiResult.Error("Not used")
        override suspend fun rejectStudentApplication(applicationId: String, reason: String): ApiResult<StudentApplication> = ApiResult.Error("Not used")
        override suspend fun getPaymentSubmissions(): ApiResult<List<PaymentSubmission>> = ApiResult.Success(emptyList())
        override suspend fun getPaymentSubmissionEvidence(submissionId: String): ApiResult<EvidenceContent> = ApiResult.Error("Not used")
        override suspend fun decidePaymentSubmission(submissionId: String, approved: Boolean, reason: String): ApiResult<PaymentSubmission> = ApiResult.Error("Not used")
        override suspend fun getEthiopianCalendar(): ApiResult<EthiopianCalendarInfo> =
            ApiResult.Success(EthiopianCalendarInfo("Tahsas 13, 2019 E.C.", 13, 4, "Tahsas", 2019))
        override suspend fun getHealth(): ApiResult<HealthStatus> = ApiResult.Success(HealthStatus(true, "ok"))
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h780dp")
    fun `onboarding advances across all 3 slides and opens shared language sheet`() {
        var selectedLang: AcademyLanguage? = null
        var completed = false
        var registered = false
        val vm = OnboardingViewModel()

        composeTestRule.setContent {
            BirukTaekwondoTheme(language = AcademyLanguage.EN) {
                OnboardingScreen(
                    viewModel = vm,
                    onCompleteToLogin = { completed = true },
                    onOpenSelfRegister = { registered = true },
                    onSelectLanguage = { selectedLang = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Slide 1
        composeTestRule.onNodeWithText("Welcome to Biruk").assertIsDisplayed()
        composeTestRule.onNodeWithTag("onboarding_skip_button").assertIsDisplayed()

        // Open shared language sheet & pick Amharic
        composeTestRule.onNodeWithTag("onboarding_language_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("አማርኛ · Amharic").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(AcademyLanguage.AM, selectedLang)

        // Advance to Slide 2 (belt journey)
        composeTestRule.onNodeWithTag("onboarding_get_started_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithText("See every step to black belt").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        // Advance to Slide 3 (sample updates stack + Join the academy)
        composeTestRule.onNodeWithTag("onboarding_get_started_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithText("Never miss a class or a fee").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithText("Coach updates, monthly fees and receipts in one place.").assertIsDisplayed()
        composeTestRule.onNodeWithTag("onboarding_register_button").assertIsDisplayed()

        // Complete to Login
        composeTestRule.onNodeWithTag("onboarding_get_started_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(completed)
        assertFalse(registered)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h780dp")
    fun `login renders cleanly at 200 percent font scale and dark mode`() {
        val vm = LoginViewModel(FirstRunFakeRepo())

        composeTestRule.setContent {
            BirukTaekwondoTheme(language = AcademyLanguage.EN, darkTheme = true) {
                CompositionLocalProvider(LocalDensity provides Density(density = 1f, fontScale = 2.0f)) {
                    LoginScreen(
                        viewModel = vm,
                        onOpenSelfRegister = {},
                        onOpenPasswordRecovery = {},
                        onSelectLanguage = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Biruk Taekwondo Academy").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Welcome back").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("login_submit_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("login_self_register_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h780dp")
    fun `login shows validation error and opens language sheet`() {
        var picked: AcademyLanguage? = null
        val vm = LoginViewModel(FirstRunFakeRepo())

        composeTestRule.setContent {
            BirukTaekwondoTheme(language = AcademyLanguage.EN) {
                LoginScreen(
                    viewModel = vm,
                    onOpenSelfRegister = {},
                    onSelectLanguage = { picked = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Empty submit triggers validation banner
        composeTestRule.onNodeWithTag("login_submit_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("login_error_banner").performScrollTo().assertIsDisplayed()

        // Language chip opens shared sheet
        composeTestRule.onNodeWithTag("login_language_toggle").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Afaan Oromoo · Oromo").performClick()
        composeTestRule.waitForIdle()
        assertEquals(AcademyLanguage.OM, picked)
    }

    @Test
    fun `login viewmodel saves identifier only, normalizes ethiopian phone, and locks after 5 failures`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        try {
            val handle = SavedStateHandle()
            val repo = FirstRunFakeRepo(
                shouldFailLogin = true,
                loginErrorMessage = "Invalid credentials"
            )
            var fakeNow = 1_000L
            val vm = LoginViewModel(
                repository = repo,
                savedStateHandle = handle,
                clockMs = { fakeNow }
            )
            advanceUntilIdle()

            assertEquals("+251911223344", LoginViewModel.normalizeIdentifier("251 911 223 344"))
            assertEquals("100001", LoginViewModel.normalizeIdentifier(" 100001 "))
            assertEquals("admin@biruk.org", LoginViewModel.normalizeIdentifier("admin@biruk.org"))

            vm.onEmailChange("100001")
            vm.onPasswordChange("wrong-pass")
            assertEquals("100001", handle.get<String>("login_identifier"))
            // Password must never be persisted into SavedStateHandle
            assertFalse(handle.keys().any { it.contains("pass", ignoreCase = true) })

            repeat(5) {
                vm.signIn()
                advanceUntilIdle()
            }

            assertEquals(LoginErrorType.LOCKED_OUT, vm.uiState.value.errorType)
            assertTrue(vm.uiState.value.isLockedOut(fakeNow))
            assertTrue(vm.uiState.value.authState is LoginAuthState.Error)

            // Advance past 5-minute cooldown
            fakeNow += LoginViewModel.LOCKOUT_DURATION_MS + 1
            assertFalse(vm.uiState.value.isLockedOut(fakeNow))
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `classifyLoginError maps typed states cleanly`() {
        assertEquals(LoginErrorType.PENDING_APPROVAL, LoginViewModel.classifyLoginError("Account pending approval"))
        assertEquals(LoginErrorType.INACTIVE_ACCOUNT, LoginViewModel.classifyLoginError("User is inactive"))
        assertEquals(LoginErrorType.LOCKED_OUT, LoginViewModel.classifyLoginError("Too many attempts"))
        assertEquals(LoginErrorType.OFFLINE, LoginViewModel.classifyLoginError("Unable to resolve host"))
        assertEquals(LoginErrorType.INVALID_CREDENTIALS, LoginViewModel.classifyLoginError("401 Unauthorized"))
        assertEquals(LoginErrorType.SERVER_ERROR, LoginViewModel.classifyLoginError("HTTP 500 internal error"))
        assertNull(OnboardingViewModel().uiState.value.lastLanguageChangeNotice)
    }
}
