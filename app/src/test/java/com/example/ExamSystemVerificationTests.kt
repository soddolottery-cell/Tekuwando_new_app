package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.core.auth.ExamDraftRecord
import com.example.core.auth.ExamDraftStorage
import com.example.core.auth.SessionManager
import com.example.core.auth.TokenStorage
import com.example.core.network.AcademyRole
import com.example.core.network.AdminExamDraft
import com.example.core.network.AdminSession
import com.example.core.network.ApiConfig
import com.example.core.network.ApiResult
import com.example.core.network.AuthInterceptor
import com.example.core.network.BirukApiService
import com.example.core.network.EnterpriseJsonParsers
import com.example.core.network.OnlineExamStatus
import com.example.core.network.PortalJsonParsers
import com.example.core.network.QuestionType
import com.example.core.network.RolePermissions
import com.example.data.BirukAcademyRepository
import com.example.ui.screens.admin.exams.AdminExamTab
import com.example.ui.screens.admin.exams.AdminExamsScreen
import com.example.ui.screens.admin.exams.AdminExamsViewModel
import com.example.ui.screens.student.StudentExamFilter
import com.example.ui.screens.student.StudentExamRunnerScreen
import com.example.ui.screens.student.StudentExamViewModel
import com.example.ui.screens.student.StudentOnlineExamsListScreen
import com.example.ui.theme.BirukTaekwondoTheme
import java.util.concurrent.atomic.AtomicLong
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
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExamSystemVerificationTests {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun awaitCondition(description: String, timeoutMs: Long = 5000L, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (!predicate()) {
            ShadowLooper.idleMainLooper()
            Thread.sleep(20)
            if (System.currentTimeMillis() > deadline) {
                throw AssertionError("Timed out waiting for: $description")
            }
        }
    }

    @Test
    fun `status active maps to AVAILABLE and eligibility filters belt, group, and explicit student IDs`() {
        assertEquals(OnlineExamStatus.AVAILABLE, OnlineExamStatus.fromRaw("active"))
        assertEquals(OnlineExamStatus.AVAILABLE, OnlineExamStatus.fromRaw("open"))
        assertEquals(OnlineExamStatus.IN_PROGRESS, OnlineExamStatus.fromRaw("in_progress"))
        assertEquals(OnlineExamStatus.SUBMITTED, OnlineExamStatus.fromRaw("submitted"))

        val beltGroupExam = EnterpriseJsonParsers.parseOnlineExamObject(
            org.json.JSONObject(
                """
                {
                  "id":"ex-belt-grp",
                  "title":"Green Belt Theory",
                  "targetBelt":"Green Belt, Blue Belt",
                  "eligibleGroups":"Senior Class",
                  "status":"active",
                  "isPublished":true
                }
                """.trimIndent()
            )
        )
        assertEquals(OnlineExamStatus.AVAILABLE, beltGroupExam.status)
        assertTrue(beltGroupExam.isStudentEligible(studentId = "BTA-1", studentBelt = "Green Belt", studentGroup = "Senior Class"))
        assertFalse(beltGroupExam.isStudentEligible(studentId = "BTA-2", studentBelt = "White Belt", studentGroup = "Senior Class"))
        assertFalse(beltGroupExam.isStudentEligible(studentId = "BTA-3", studentBelt = "Green Belt", studentGroup = "Kids Class"))

        val explicitExam = beltGroupExam.copy(eligibleStudentIds = "BTA-101, BTA-105")
        assertTrue(explicitExam.isStudentEligible(studentId = "BTA-101", studentBelt = "White Belt", studentGroup = "Kids Class"))
        assertFalse(explicitExam.isStudentEligible(studentId = "BTA-999", studentBelt = "Green Belt", studentGroup = "Senior Class"))
    }

    @Test
    fun `createAdminExam unwraps nested exam and data envelopes so created exam preserves server id`() = runTest {
        val storage = VerifyTokenStorage()
        val sessionManager = SessionManager(storage)
        sessionManager.onLoginSuccess(AdminSession(token = "adm-jwt", email = "admin@biruk.org", role = "ADMIN"))

        val repo = buildMockRepository(sessionManager) { req ->
            when {
                req.method == "POST" && req.url.encodedPath.endsWith("/admin/exams") -> okJson(
                    req,
                    """{"exam":{"id":"ex-wrapped-77","title":"Poome Theory","category":"Belt Theory","targetBelt":"Blue Belt","durationMinutes":25,"totalMarks":100,"passingMarks":60,"isPublished":true}}"""
                )
                else -> okJson(req, """{"exams":[]}""")
            }
        }

        val res = repo.createAdminExam(AdminExamDraft(title = "Poome Theory", category = "Belt Theory", targetBelt = "Blue Belt", instructions = "Read carefully"))
        assertTrue(res is ApiResult.Success)
        val created = (res as ApiResult.Success).data
        assertEquals("ex-wrapped-77", created.id)
        assertEquals("Poome Theory", created.title)
    }

    @Test
    fun `student and admin ViewModels surface HTTP 404 errors clearly instead of masking as empty`() = runTest {
        val storage = VerifyTokenStorage()
        val sessionManager = SessionManager(storage)
        sessionManager.onLoginSuccess(AdminSession(token = "stu-jwt", email = "BTA-1", role = "STUDENT", userType = "student", studentId = "BTA-1"))

        val repo = buildMockRepository(sessionManager) { req ->
            jsonError(req, 404, """{"error":"Route not deployed"}""")
        }

        val studentVm = StudentExamViewModel(repo, VerifyExamDraftStorage(), "BTA-1")
        awaitCondition("student 404 error surfaced") { !studentVm.uiState.value.isLoadingExams && studentVm.uiState.value.examsError != null }
        assertTrue(studentVm.uiState.value.examsError?.contains("404") == true)

        val adminSessionManager = SessionManager(VerifyTokenStorage())
        adminSessionManager.onLoginSuccess(AdminSession(token = "adm-jwt", email = "admin@biruk.org", role = "ADMIN"))
        val adminRepo = buildMockRepository(adminSessionManager) { req ->
            jsonError(req, 404, """{"error":"Route not deployed"}""")
        }
        val adminVm = AdminExamsViewModel(adminRepo, RolePermissions.forRole(AcademyRole.ADMIN))
        awaitCondition("admin 404 error surfaced") { !adminVm.uiState.value.isLoading && adminVm.uiState.value.errorMessage != null }
        assertTrue(adminVm.uiState.value.errorMessage?.contains("404") == true)
    }

    @Test
    fun `unpublished exam results are strictly filtered even when status is submitted and published flag omitted`() {
        val arr = org.json.JSONArray(
            """
            [
              {"id":"r1","examTitle":"Hidden Draft","status":"submitted","score":"90","result":"Pass"},
              {"id":"r2","examTitle":"Explicit False","published":false,"score":"80","result":"Pass"},
              {"id":"r3","examTitle":"Official Released","published":true,"scoreObtained":88,"totalMarks":100,"passingMarks":60,"passed":true}
            ]
            """.trimIndent()
        )
        val parsed = PortalJsonParsers.parseExamResultsArray(arr)
        assertEquals(1, parsed.size)
        assertEquals("r3", parsed.first().id)
    }

    @Test
    fun `student pre-start instructions modal starts timer only on Begin, handles offline sync and auto-submit at deadline`() = runTest {
        val storage = VerifyTokenStorage()
        val sessionManager = SessionManager(storage)
        sessionManager.onLoginSuccess(AdminSession(token = "stu-jwt", email = "BTA-101", role = "STUDENT", userType = "student", studentId = "BTA-101"))

        val draftStorage = VerifyExamDraftStorage()
        val elapsedClock = AtomicLong(10_000L)
        var startApiCalled = false
        var failSaveAnswers = true
        var submitCalled = false
        var submittedAnswersJson = ""
        var refreshedResultsCallbackCount = 0

        val repo = buildMockRepository(sessionManager) { req ->
            val path = req.url.encodedPath
            when {
                req.method == "GET" && path.endsWith("/student/exams") -> okJson(
                    req,
                    """
                    {
                      "exams": [
                        {
                          "id": "ex-active",
                          "title": "Kibon Rules Quiz",
                          "category": "Belt Theory",
                          "targetBelt": "Yellow Belt",
                          "instructions": "Answer all 2 questions honestly.",
                          "startAt": "2020-01-01T08:00:00Z",
                          "closeAt": "2099-01-01T08:00:00Z",
                          "durationMinutes": 10,
                          "totalQuestions": 2,
                          "totalMarks": 20,
                          "passingMarks": 10,
                          "status": "active",
                          "isPublished": true
                        },
                        {
                          "id": "ex-upcoming",
                          "title": "Black Belt Essay",
                          "category": "Dan Theory",
                          "targetBelt": "All Belts",
                          "startAt": "2098-01-01T08:00:00Z",
                          "closeAt": "2099-01-01T08:00:00Z",
                          "durationMinutes": 45,
                          "totalQuestions": 5,
                          "totalMarks": 100,
                          "passingMarks": 70,
                          "status": "available",
                          "isPublished": true
                        }
                      ]
                    }
                    """.trimIndent()
                )
                req.method == "POST" && path.endsWith("/student/exams/ex-active/start") -> {
                    startApiCalled = true
                    okJson(
                        req,
                        """
                        {
                          "attemptId": "att-50",
                          "startedAt": "2026-11-23T09:00:00Z",
                          "expiresAt": "2026-11-23T09:10:00Z",
                          "serverEpochMs": 1700000000000,
                          "remainingSeconds": 3,
                          "exam": {
                            "id": "ex-active",
                            "title": "Kibon Rules Quiz",
                            "category": "Belt Theory",
                            "durationMinutes": 10,
                            "totalMarks": 20,
                            "passingMarks": 10
                          },
                          "questions": [
                            {"id": "q1", "orderIndex": 1, "questionText": "Basic stance?", "type": "MCQ", "options": ["Ap Kubi", "Dwit Kubi"], "marks": 10},
                            {"id": "q2", "orderIndex": 2, "questionText": "Courtesy is a tenet.", "type": "TRUE_FALSE", "options": ["True", "False"], "marks": 10}
                          ]
                        }
                        """.trimIndent()
                    )
                }
                req.method == "PUT" && path.endsWith("/answers") -> {
                    if (failSaveAnswers) {
                        jsonError(req, 503, """{"error":"Temporary connection drop"}""")
                    } else {
                        okJson(req, """{"success":true}""")
                    }
                }
                req.method == "POST" && path.endsWith("/submit") -> {
                    submitCalled = true
                    val buf = okio.Buffer()
                    req.body?.writeTo(buf)
                    submittedAnswersJson = buf.readUtf8()
                    okJson(
                        req,
                        """{"receipt":{"attemptId":"att-50","examId":"ex-active","submittedAt":"2026-11-23T09:00:03Z","status":"submitted","published":false,"message":"Submitted."}}"""
                    )
                }
                else -> okJson(req, """{}""")
            }
        }

        val vm = StudentExamViewModel(
            repository = repo,
            examDraftStorage = draftStorage,
            studentId = "BTA-101",
            initialStudentBelt = "Yellow Belt",
            elapsedRealtimeProvider = { elapsedClock.get() },
            onExamSubmitted = { refreshedResultsCallbackCount += 1 }
        )
        awaitCondition("student exams loaded") { vm.uiState.value.exams.size == 2 }

        val runnerOpenedState = androidx.compose.runtime.mutableStateOf(false)
        composeTestRule.setContent {
            BirukTaekwondoTheme {
                if (!runnerOpenedState.value) {
                    StudentOnlineExamsListScreen(
                        viewModel = vm,
                        onOpenExamRunner = { runnerOpenedState.value = true },
                        onOpenResults = {}
                    )
                } else {
                    StudentExamRunnerScreen(
                        viewModel = vm,
                        onExitToExams = { runnerOpenedState.value = false },
                        onOpenResults = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // Filter to Active only -> shows ex-active, hides ex-upcoming
        composeTestRule.onNodeWithTag("student_exam_filter_active").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("online_exam_card_ex-active").assertIsDisplayed()
        assertEquals(StudentExamFilter.ACTIVE, vm.uiState.value.selectedFilter)

        // Tap Instructions & Start -> opens instructions dialog WITHOUT starting timer/attempt yet
        composeTestRule.onNodeWithTag("start_exam_button_ex-active").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("exam_instructions_dialog").assertIsDisplayed()
        assertFalse(startApiCalled)

        // Confirm Begin Examination -> calls /start and enters runner
        composeTestRule.onNodeWithTag("confirm_begin_exam_button").performClick()
        awaitCondition("session started and runner opened") { startApiCalled && runnerOpenedState.value && vm.uiState.value.activeSession != null }
        composeTestRule.waitForIdle()

        // Answer Q1 while network save fails -> saves locally & enables Sync Now chip
        composeTestRule.onNodeWithTag("exam_option_q1_0").performScrollTo().performClick()
        awaitCondition("pending sync shown") { vm.uiState.value.hasPendingServerSync }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("exam_sync_now_button").assertIsDisplayed()

        // Reconnect and tap Sync Now
        failSaveAnswers = false
        composeTestRule.onNodeWithTag("exam_sync_now_button").performClick()
        awaitCondition("synced to server") { !vm.uiState.value.hasPendingServerSync }

        // Open review modal and click unanswered jump chip #2
        composeTestRule.onNodeWithTag("exam_next_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("exam_review_submit_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("unanswered_jump_chip_2").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, vm.uiState.value.currentQuestionIndex)

        // Advance monotonic clock past 3-second server deadline -> auto-submits!
        elapsedClock.addAndGet(3500L)
        ShadowLooper.idleMainLooper(1500L, java.util.concurrent.TimeUnit.MILLISECONDS)
        awaitCondition("auto-submitted on expiry") { submitCalled && vm.uiState.value.submissionReceipt != null }
        assertTrue(submittedAnswersJson.contains("Ap Kubi"))
        assertEquals(1, refreshedResultsCallbackCount)
        assertEquals(null, draftStorage.records["BTA-101:ex-active"])
    }

    @Test
    fun `admin exams supports question editing, open-close window, monitoring stats, archive-delete, and batch publish`() = runTest {
        val storage = VerifyTokenStorage()
        val sessionManager = SessionManager(storage)
        sessionManager.onLoginSuccess(AdminSession(token = "adm-jwt", email = "admin@biruk.org", role = "ADMIN"))

        var updatedQuestionBody = ""
        var closedCalled = false
        var archivedCalled = false
        var batchPublishedCalled = false
        var isClosedOnServer = false

        val repo = buildMockRepository(sessionManager) { req ->
            val path = req.url.encodedPath
            when {
                req.method == "GET" && path.endsWith("/admin/exams") -> okJson(
                    req,
                    """
                    {
                      "exams": [
                        {
                          "id": "ex-1",
                          "title": "Black Belt Theory",
                          "category": "Dan Theory",
                          "targetBelt": "Red Belt",
                          "eligibleGroups": "Senior Class",
                          "startAt": "2020-01-01T08:00:00Z",
                          "closeAt": "2099-01-01T08:00:00Z",
                          "durationMinutes": 30,
                          "totalQuestions": 1,
                          "totalMarks": 100,
                          "passingMarks": 60,
                          "isPublished": true,
                          "isClosed": $isClosedOnServer
                        }
                      ]
                    }
                    """.trimIndent()
                )
                req.method == "GET" && path.endsWith("/admin/exams/ex-1/questions") -> okJson(
                    req,
                    """
                    {
                      "questions": [
                        {"id": "q-1", "orderIndex": 1, "questionText": "Old prompt?", "type": "MCQ", "options": ["A", "B"], "correctAnswer": "A", "marks": 10}
                      ]
                    }
                    """.trimIndent()
                )
                req.method == "PATCH" && path.endsWith("/admin/exams/ex-1/questions/q-1") -> {
                    val buf = okio.Buffer()
                    req.body?.writeTo(buf)
                    updatedQuestionBody = buf.readUtf8()
                    okJson(
                        req,
                        """{"question":{"id":"q-1","orderIndex":1,"questionText":"Updated Taekwondo Tenets?","type":"MCQ","options":["Courtesy","Integrity"],"correctAnswer":"Courtesy","marks":15}}"""
                    )
                }
                req.method == "POST" && path.endsWith("/admin/exams/ex-1/close") -> {
                    closedCalled = true
                    isClosedOnServer = true
                    okJson(req, """{"exam":{"id":"ex-1","title":"Black Belt Theory","isClosed":true}}""")
                }
                req.method == "POST" && path.endsWith("/admin/exams/ex-1/archive") -> {
                    archivedCalled = true
                    okJson(req, """{"success":true,"archived":true}""")
                }
                req.method == "GET" && path.endsWith("/admin/exams/ex-1/attempts") -> okJson(
                    req,
                    """
                    {
                      "attempts": [
                        {"attemptId":"att-1","examId":"ex-1","studentId":"BTA-101","studentName":"Abebe Bikila","status":"submitted","autoScore":85,"finalScore":85,"totalMarks":100,"passingMarks":60,"passed":true,"published":false,"submittedAt":"2026-11-23T08:40:00Z"}
                      ],
                      "monitoring": {
                        "examId": "ex-1",
                        "totalRegistered": 12,
                        "eligibleCount": 3,
                        "startedCount": 1,
                        "inProgressCount": 0,
                        "submittedCount": 1,
                        "notParticipatedCount": 2,
                        "publishedCount": 0,
                        "passedCount": 1,
                        "failedCount": 0,
                        "nonParticipants": [
                          {"studentId": "BTA-102", "fullName": "Tigist Alemu", "belt": "Red Belt", "trainingGroup": "Senior Class"}
                        ]
                      }
                    }
                    """.trimIndent()
                )
                req.method == "POST" && path.endsWith("/admin/exams/ex-1/publish-results") -> {
                    batchPublishedCalled = true
                    okJson(req, """{"success":true,"publishedCount":1}""")
                }
                else -> okJson(req, """{}""")
            }
        }

        val adminVm = AdminExamsViewModel(repo, RolePermissions.forRole(AcademyRole.ADMIN))
        awaitCondition("admin exam and monitoring loaded") {
            adminVm.uiState.value.exams.isNotEmpty() && adminVm.uiState.value.monitoringReport != null
        }

        val mon = adminVm.uiState.value.monitoringReport
        assertNotNull(mon)
        assertEquals(3, mon!!.eligibleCount)
        assertEquals(1, mon.submittedCount)
        assertEquals(2, mon.notParticipatedCount)
        assertEquals("Tigist Alemu", mon.nonParticipants.first().fullName)

        // Question load + edit
        adminVm.loadExamQuestions("ex-1")
        awaitCondition("question loaded") { adminVm.uiState.value.editingExamQuestions.size == 1 }
        adminVm.updateQuestion(
            examId = "ex-1",
            questionId = "q-1",
            questionText = "Updated Taekwondo Tenets?",
            type = QuestionType.MCQ,
            optionsRaw = "Courtesy, Integrity",
            correctAnswer = "Courtesy",
            marks = 15,
            orderIndex = 1
        )
        awaitCondition("question edited") {
            updatedQuestionBody.contains("Updated Taekwondo Tenets?") &&
                adminVm.uiState.value.editingExamQuestions.first().questionText == "Updated Taekwondo Tenets?"
        }

        // Batch publish blocked while exam still open
        adminVm.publishAllExamResults("ex-1")
        assertTrue(adminVm.uiState.value.errorMessage?.contains("after the exam closes", ignoreCase = true) == true)
        assertFalse(batchPublishedCalled)

        // Close exam window -> then batch publish succeeds
        adminVm.toggleOpenCloseExam(adminVm.uiState.value.exams.first())
        awaitCondition("exam closed") { closedCalled && adminVm.uiState.value.exams.first().isClosed }

        adminVm.publishAllExamResults("ex-1")
        awaitCondition("batch publish completed") { batchPublishedCalled }

        // Render monitoring UI tab to verify stats card + non-participants button
        adminVm.selectTab(AdminExamTab.GRADING)
        composeTestRule.setContent {
            BirukTaekwondoTheme {
                AdminExamsScreen(viewModel = adminVm, onBack = {})
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_exam_monitoring_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("toggle_non_participants_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Tigist Alemu").performScrollTo().assertIsDisplayed()

        // Archive exam hides it from active list unless Show Archived toggled
        adminVm.archiveExam("ex-1")
        awaitCondition("exam archived") { archivedCalled && adminVm.uiState.value.visibleExams().isEmpty() }
    }

    private fun buildMockRepository(
        sessionManager: SessionManager,
        handler: (Request) -> Response
    ): BirukAcademyRepository {
        val okHttp = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(sessionManager))
            .addInterceptor(Interceptor { chain -> handler(chain.request()) })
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

    private fun jsonError(req: Request, code: Int, body: String): Response {
        return Response.Builder()
            .request(req)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("Error")
            .body(body.toResponseBody("application/json".toMediaType()))
            .build()
    }
}

private class VerifyTokenStorage : TokenStorage {
    private var saved: AdminSession? = null
    private val calFlow = MutableStateFlow(true)
    override suspend fun saveSession(session: AdminSession) { saved = session }
    override suspend fun loadSession(): AdminSession? = saved
    override suspend fun clearSession() { saved = null }
    override fun observeEthiopianCalendarEnabled(): Flow<Boolean> = calFlow
    override suspend fun setEthiopianCalendarEnabled(enabled: Boolean) { calFlow.value = enabled }
}

private class VerifyExamDraftStorage : ExamDraftStorage {
    val records = mutableMapOf<String, ExamDraftRecord>()
    override suspend fun saveDraft(studentId: String, examId: String, attemptId: String, answers: Map<String, String>) {
        records["$studentId:$examId"] = ExamDraftRecord(attemptId, examId, answers.toMap(), System.currentTimeMillis())
    }
    override suspend fun loadDraft(studentId: String, examId: String): ExamDraftRecord? = records["$studentId:$examId"]
    override suspend fun clearDraft(studentId: String, examId: String) {
        records.remove("$studentId:$examId")
    }
}
