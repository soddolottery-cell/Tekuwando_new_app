package com.example

import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.core.auth.SessionManager
import com.example.core.auth.TokenStorage
import com.example.core.network.AcademyRole
import com.example.core.network.AdminSession
import com.example.core.network.ApiConfig
import com.example.core.network.ApiResult
import com.example.core.network.BirukApiService
import com.example.core.network.EthiopianCalendarInfo
import com.example.core.network.FeeSettings
import com.example.core.network.HealthStatus
import com.example.core.network.JsonParsers
import com.example.core.network.PortalJsonParsers
import com.example.core.network.RegisterStudentRequest
import com.example.core.network.RolePermissions
import com.example.core.network.ScheduleFeeRequest
import com.example.core.network.Student
import com.example.core.network.StudentPortalData
import com.example.core.network.StudentStatus
import com.example.core.network.StudentsPage
import com.example.core.network.UpdateStudentRequest
import com.example.data.AcademyRepository
import com.example.data.BirukAcademyRepository
import com.example.ui.screens.profile.StudentProfileScreen
import com.example.ui.screens.profile.StudentProfileViewModel
import com.example.ui.screens.student.StudentPortalViewModel
import com.example.ui.screens.student.StudentProfileViewScreen
import com.example.ui.theme.BirukTaekwondoTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import retrofit2.Response
import java.lang.reflect.Proxy

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PassportPhotoFeatureTests {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `parsers normalize relative and absolute passport photo urls`() {
        val raw = """
            {
              "student": {
                "studentId": "10001",
                "fullName": "Abebe Bikila",
                "phone": "+251911000001",
                "photoUrl": "/students/10001/photo?v=42",
                "photoSource": "telegram"
              }
            }
        """.trimIndent()

        val parsed = JsonParsers.parseSingleStudent(raw)
        val expectedBase = ApiConfig.BASE_URL.trimEnd('/')
        assertEquals("$expectedBase/students/10001/photo?v=42", parsed.photoUrl)
        assertEquals("telegram", parsed.photoSource)

        val portal = PortalJsonParsers.parseStudentPortalData(raw)
        assertEquals("$expectedBase/students/10001/photo?v=42", portal.profilePhotoUrl)
    }

    @Test
    fun `repository enforces ADMIN RBAC and supports multipart upload fallback`() = runTest {
        val tokenStorage = MemoryPhotoTokenStorage()
        val sessionManager = SessionManager(tokenStorage)

        val apiService = createFakePhotoApiService(
            onMultipartPrimary = { _, _ ->
                Response.error(404, """{"error":"Not found"}""".toResponseBody("application/json".toMediaType()))
            },
            onMultipartAdmin = { id, _ ->
                Response.success(
                    """{"success":true,"studentId":"$id","photoUrl":"/students/$id/photo?v=99"}"""
                        .toResponseBody("application/json".toMediaType())
                )
            }
        )
        val repo = BirukAcademyRepository(apiService, sessionManager)

        // Student cannot upload admin passport photo
        sessionManager.onLoginSuccess(
            AdminSession(
                token = "stu-token",
                email = "10001",
                displayName = "Abebe",
                role = "STUDENT",
                userType = "student",
                studentId = "10001"
            )
        )
        val studentAttempt = repo.uploadStudentPhoto("10001", byteArrayOf(1, 2, 3, 4), "p.jpg", "image/jpeg")
        assertTrue(studentAttempt is ApiResult.Error)
        assertEquals(403, (studentAttempt as ApiResult.Error).statusCode)

        // Coach cannot upload admin passport photo
        sessionManager.onLoginSuccess(
            AdminSession(
                token = "coach-token",
                email = "coach@biruk.org",
                displayName = "Coach",
                role = "COACH",
                userType = "admin"
            )
        )
        val coachAttempt = repo.uploadStudentPhoto("10001", byteArrayOf(1, 2, 3, 4), "p.jpg", "image/jpeg")
        assertTrue(coachAttempt is ApiResult.Error)
        assertEquals(403, (coachAttempt as ApiResult.Error).statusCode)

        // Admin succeeds and resolves photoUrl via fallback endpoint
        sessionManager.onLoginSuccess(
            AdminSession(
                token = "admin-token",
                email = "admin@biruk.org",
                displayName = "Master Biruk",
                role = "ADMIN",
                userType = "admin"
            )
        )
        val adminAttempt = repo.uploadStudentPhoto("10001", byteArrayOf(1, 2, 3, 4), "p.jpg", "image/jpeg")
        assertTrue(adminAttempt is ApiResult.Success)
        val expectedBase = ApiConfig.BASE_URL.trimEnd('/')
        assertEquals("$expectedBase/students/10001/photo?v=99", (adminAttempt as ApiResult.Success).data)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h914dp")
    fun `admin student profile shows passport frame and upload controls only for ADMIN`() {
        val repo = FakePhotoRepo(
            student = Student(
                studentId = "10001",
                fullName = "Ambesa Girma",
                phone = "+251911000001",
                belt = "Yellow Belt",
                photoUrl = "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+ip1sAAAAASUVORK5CYII="
            )
        )

        val adminVm = StudentProfileViewModel(
            studentId = "10001",
            repository = repo,
            permissions = RolePermissions.forRole(AcademyRole.ADMIN)
        )
        composeTestRule.setContent {
            BirukTaekwondoTheme {
                StudentProfileScreen(viewModel = adminVm, onBack = {})
            }
        }
        composeTestRule.waitUntil(3000) { adminVm.uiState.value.student != null }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("admin_student_passport_photo").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_upload_passport_photo_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_remove_passport_photo_button").assertIsDisplayed()

        // Clicking remove updates state cleanly
        composeTestRule.onNodeWithTag("admin_remove_passport_photo_button").performClick()
        composeTestRule.waitUntil(3000) { adminVm.uiState.value.student?.photoUrl?.isEmpty() == true }
        assertEquals("", adminVm.uiState.value.student?.photoUrl)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h914dp")
    fun `coach role views passport photo read-only without admin upload controls`() {
        val repo = FakePhotoRepo(
            student = Student(
                studentId = "10001",
                fullName = "Ambesa Girma",
                phone = "+251911000001",
                belt = "Yellow Belt"
            )
        )
        val coachVm = StudentProfileViewModel(
            studentId = "10001",
            repository = repo,
            permissions = RolePermissions.forRole(AcademyRole.COACH)
        )
        composeTestRule.setContent {
            BirukTaekwondoTheme {
                StudentProfileScreen(viewModel = coachVm, onBack = {})
            }
        }
        composeTestRule.waitUntil(3000) { coachVm.uiState.value.student != null }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("admin_student_passport_photo").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_upload_passport_photo_button").assertDoesNotExist()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h914dp")
    fun `student profile displays read-only passport photo without upload or telegram sheet`() {
        val sessionManager = SessionManager(MemoryPhotoTokenStorage())
        runTest {
            sessionManager.onLoginSuccess(
                AdminSession(
                    token = "stu-token",
                    email = "10001",
                    displayName = "Ambesa Girma",
                    role = "STUDENT",
                    userType = "student",
                    studentId = "10001"
                )
            )
        }
        val repo = FakePhotoRepo(
            student = Student(
                studentId = "10001",
                fullName = "Ambesa Girma",
                phone = "+251911000001",
                belt = "Green Belt",
                telegramLinked = true,
                telegramUsername = "ambesa_tkd",
                photoUrl = "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+ip1sAAAAASUVORK5CYII="
            )
        )
        val portalVm = StudentPortalViewModel(repo, sessionManager)

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                StudentProfileViewScreen(viewModel = portalVm, onBack = {})
            }
        }
        composeTestRule.waitUntil(3000) { portalVm.uiState.value.portalData != null }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("student_my_profile_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("student_profile_edit_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("student_profile_passport_photo")
            .performScrollTo()
            .assertIsDisplayed()
            .assertHasNoClickAction()
        composeTestRule.onNodeWithTag("student_telegram_photo_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("student_telegram_photo_sheet").assertDoesNotExist()
        composeTestRule.onNodeWithTag("student_open_telegram_bot_button").assertDoesNotExist()
    }

    private fun createFakePhotoApiService(
        onMultipartPrimary: (String, MultipartBody.Part) -> Response<ResponseBody>,
        onMultipartAdmin: (String, MultipartBody.Part) -> Response<ResponseBody>
    ): BirukApiService {
        return Proxy.newProxyInstance(
            BirukApiService::class.java.classLoader,
            arrayOf(BirukApiService::class.java)
        ) { _, method, args ->
            when (method.name) {
                "uploadStudentPhotoMultipart" -> onMultipartPrimary(args[0] as String, args[1] as MultipartBody.Part)
                "uploadAdminStudentPhotoMultipart" -> onMultipartAdmin(args[0] as String, args[1] as MultipartBody.Part)
                else -> Response.success("{}".toResponseBody("application/json".toMediaType()))
            }
        } as BirukApiService
    }

    private class FakePhotoRepo(private var student: Student) : AcademyRepository {
        override suspend fun login(email: String, password: String, rememberSession: Boolean) =
            ApiResult.Error("Unused")

        override suspend fun getStudentPortal(): ApiResult<StudentPortalData> = ApiResult.Success(
            StudentPortalData(
                student = student,
                profilePhotoUrl = student.photoUrl
            )
        )

        override suspend fun getStudents(page: Int, limit: Int, search: String?, status: StudentStatus?) =
            ApiResult.Success(StudentsPage(listOf(student), 1, 1, 0, 0, 1, limit, 1))

        override suspend fun getStudent(studentId: String) = ApiResult.Success(student)
        override suspend fun registerStudent(request: RegisterStudentRequest) = ApiResult.Success(student)
        override suspend fun updateStudent(studentId: String, request: UpdateStudentRequest) = ApiResult.Success(student)

        override suspend fun uploadStudentPhoto(
            studentId: String,
            fileBytes: ByteArray,
            fileName: String,
            mimeType: String
        ): ApiResult<String> {
            val url = "https://biruk-taekwondo-api.biruktesfa8181.workers.dev/students/$studentId/photo?v=123"
            student = student.copy(photoUrl = url)
            return ApiResult.Success(url)
        }

        override suspend fun removeStudentPhoto(studentId: String): ApiResult<Unit> {
            student = student.copy(photoUrl = "")
            return ApiResult.Success(Unit)
        }

        override suspend fun getFeeSettings() = ApiResult.Success(FeeSettings(currentFee = 200.0, currency = "ETB"))
        override suspend fun scheduleFeeChange(request: ScheduleFeeRequest) = getFeeSettings()
        override suspend fun cancelPendingFeeChange() = getFeeSettings()
        override suspend fun getEthiopianCalendar() =
            ApiResult.Success(EthiopianCalendarInfo("Tahsas 10, 2019 E.C.", 10, 4, "Tahsas", 2019))
        override suspend fun getHealth() = ApiResult.Success(HealthStatus(true, "ok", "1.5"))
    }

    private class MemoryPhotoTokenStorage : TokenStorage {
        private var session: AdminSession? = null
        private val calFlow = MutableStateFlow(true)
        override suspend fun saveSession(session: AdminSession) {
            this.session = session
        }
        override suspend fun loadSession(): AdminSession? = session
        override suspend fun clearSession() {
            session = null
        }
        override fun observeEthiopianCalendarEnabled(): Flow<Boolean> = calFlow
        override suspend fun setEthiopianCalendarEnabled(enabled: Boolean) {
            calFlow.value = enabled
        }
    }
}
