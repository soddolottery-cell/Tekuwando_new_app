package com.example

import com.example.core.network.AcademyRole
import com.example.core.network.AdminSession
import com.example.core.network.ApiResult
import com.example.core.network.EthiopianCalendarInfo
import com.example.core.network.FeeSettings
import com.example.core.network.HealthStatus
import com.example.core.network.PaymentSubmission
import com.example.core.network.PendingFeeChange
import com.example.core.network.RegisterStudentRequest
import com.example.core.network.RolePermissions
import com.example.core.network.ScheduleFeeRequest
import com.example.core.network.Student
import com.example.core.network.StudentApplication
import com.example.core.network.StudentStatus
import com.example.core.network.StudentsPage
import com.example.core.network.SubmissionStatus
import com.example.core.network.TrainingScheduleItem
import com.example.core.network.UpdateStudentRequest
import com.example.data.AcademyRepository
import com.example.ui.screens.dashboard.AdminDashboardFormatting
import com.example.ui.screens.dashboard.DashboardActivityKind
import com.example.ui.screens.dashboard.DashboardScreenState
import com.example.ui.screens.dashboard.DashboardViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

/**
 * Verifies the redesigned Admin Portal Dashboard math, formatting, sample scenario
 * (Biruk Taekwondo, Tahsas 13, 2019 E.C.), duplicate collapsing, and role gating.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AdminDashboardRedesignTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    // Monday, Dec 21, 2026 15:00 EAT -> Tahsas 12/13, 2019 E.C.
    private val sampleNowMs = Calendar.getInstance(TimeZone.getTimeZone("Africa/Addis_Ababa")).apply {
        clear()
        set(2026, Calendar.DECEMBER, 21, 15, 0, 0)
    }.timeInMillis

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `sample scenario computes exact collection, belts, pending items, today classes, and collapsed activity`() = runTest {
        val repo = SampleDojangRepository()
        val vm = DashboardViewModel(
            repository = repo,
            permissions = RolePermissions.forRole(AcademyRole.ADMIN),
            clockMillis = { sampleNowMs }
        )

        val screen = vm.screenState.value
        assertTrue(screen is DashboardScreenState.Content)
        val data = (screen as DashboardScreenState.Content).data

        assertEquals(6, data.totalStudents)
        assertEquals(6, data.activeStudents)
        assertEquals(0, data.inactiveStudents)
        assertEquals(1, data.newStudentsThisMonth)

        val whiteCount = data.analytics.beltCounts.firstOrNull { it.beltName == "White" }?.count ?: 0
        val yellowCount = data.analytics.beltCounts.firstOrNull { it.beltName == "Yellow" }?.count ?: 0
        assertEquals(4, whiteCount)
        assertEquals(2, yellowCount)

        val money = data.moneySnapshot
        assertNotNull(money)
        assertEquals(1000.0, money!!.collectedAmount, 0.01)
        assertEquals(1200.0, money.expectedAmount, 0.01)
        assertEquals(83, money.progressPercent)
        assertEquals(200.0, money.outstandingAmount, 0.01)
        assertEquals(1, money.outstandingStudentsCount)
        assertEquals(1, money.pendingReceiptsCount)
        assertEquals(250.0, money.scheduledFeeAmount ?: 0.0, 0.01)

        assertEquals(2, data.pendingApplicationsCount)
        assertEquals(2, data.todayClasses.size)
        assertEquals("4:00 PM - 5:30 PM", data.todayClasses[0].timeRange)
        assertEquals("6:00 PM - 7:30 PM", data.todayClasses[1].timeRange)

        // Ensure activity has real names and zero raw ISO strings in titles
        assertTrue(data.recentActivities.any { it.title.contains("Hana Bekele") })
        assertTrue(data.recentActivities.any { it.title.contains("Dawit Alemu") })
        assertFalse(data.recentActivities.any { it.title.matches(Regex(".*\\d{4}-\\d{2}-\\d{2}.*")) })

        // Verify duplicate receipt formatting rule
        assertTrue(data.attentionItems.any { it.title == "2 new applications" && it.actionLabel == "Review" })
        assertTrue(data.attentionItems.any { it.title == "1 payment receipt to verify" && it.actionLabel == "Verify" })
        assertTrue(data.attentionItems.any { it.title == "1 fee overdue" && it.actionLabel == "Send reminders" })
    }

    @Test
    fun `coach without finance permission hides money snapshot and fee attention rows`() = runTest {
        val repo = SampleDojangRepository()
        val vm = DashboardViewModel(
            repository = repo,
            permissions = RolePermissions.forRole(AcademyRole.COACH),
            clockMillis = { sampleNowMs }
        )

        val data = vm.uiState.value
        assertFalse(data.canSeeFinance)
        assertEquals(null, data.moneySnapshot)
        assertTrue(data.attentionItems.none { it.actionLabel == "Verify" || it.actionLabel == "Send reminders" })
    }

    @Test
    fun `activity date formatting uses relative copy and Ethiopian calendar without raw ISO`() {
        val (groupToday, relToday) = AdminDashboardFormatting.formatActivityDate(
            rawTimestamp = "2026-12-21T13:00:00+03:00",
            useEthiopian = true,
            nowMillis = sampleNowMs
        )
        assertEquals("Today", groupToday)
        assertEquals("2 h ago", relToday)

        val (groupOlder, labelOlder) = AdminDashboardFormatting.formatActivityDate(
            rawTimestamp = "2026-12-01T10:00:00+03:00",
            useEthiopian = true,
            nowMillis = sampleNowMs
        )
        assertEquals("Earlier", groupOlder)
        assertFalse(labelOlder.contains("2026-12-01"))
    }
}

private class SampleDojangRepository : AcademyRepository {
    override suspend fun login(email: String, password: String, rememberSession: Boolean): ApiResult<AdminSession> =
        ApiResult.Error("Unused")

    override suspend fun getStudents(page: Int, limit: Int, search: String?, status: StudentStatus?): ApiResult<StudentsPage> {
        val students = listOf(
            Student("10001", "Hana Bekele", "0911111111", "2006-03-12", "FEMALE", "White", StudentStatus.ACTIVE, registrationDate = "2026-08-01", updatedAt = "2026-12-20T10:00:00+03:00"),
            Student("10002", "Dawit Alemu", "0911111112", "2004-05-15", "MALE", "White", StudentStatus.ACTIVE, registrationDate = "2026-08-05", updatedAt = "2026-12-21T11:00:00+03:00"),
            Student("10003", "Yonas Tadesse", "0911111113", "2008-09-01", "MALE", "White", StudentStatus.ACTIVE, registrationDate = "2026-09-10", updatedAt = "2026-09-10T10:00:00+03:00"),
            Student("10004", "Selam Girma", "0911111114", "2010-11-22", "FEMALE", "White", StudentStatus.ACTIVE, registrationDate = "2026-12-05", updatedAt = "2026-12-05T10:00:00+03:00"),
            Student("10005", "Biruk Tesfa", "0911111115", "2001-01-14", "MALE", "Yellow", StudentStatus.ACTIVE, registrationDate = "2026-06-01", updatedAt = "2026-06-01T10:00:00+03:00"),
            Student("10006", "Meron Desta", "0911111116", "2003-07-08", "FEMALE", "Yellow", StudentStatus.ACTIVE, registrationDate = "2026-07-01", updatedAt = "2026-07-01T10:00:00+03:00")
        )
        return ApiResult.Success(StudentsPage(students = students, total = 6, page = 1, limit = 100, totalPages = 1, activeCount = 6, inactiveCount = 0))
    }

    override suspend fun getStudent(studentId: String): ApiResult<Student> = ApiResult.Error("Unused")
    override suspend fun registerStudent(request: RegisterStudentRequest): ApiResult<Student> = ApiResult.Error("Unused")
    override suspend fun updateStudent(studentId: String, request: UpdateStudentRequest): ApiResult<Student> = ApiResult.Error("Unused")

    override suspend fun getFeeSettings(): ApiResult<FeeSettings> {
        return ApiResult.Success(
            FeeSettings(
                currentFee = 200.0,
                currency = "ETB",
                pendingChange = PendingFeeChange(
                    newFee = 250.0,
                    effectiveDate = "2027-02-08",
                    scheduledAt = "2026-12-18T09:00:00+03:00",
                    status = "SCHEDULED"
                )
            )
        )
    }

    override suspend fun scheduleFeeChange(request: ScheduleFeeRequest): ApiResult<FeeSettings> = ApiResult.Error("Unused")
    override suspend fun cancelPendingFeeChange(): ApiResult<FeeSettings> = ApiResult.Error("Unused")

    override suspend fun getStudentApplications(): ApiResult<List<StudentApplication>> {
        return ApiResult.Success(
            listOf(
                StudentApplication("a1", "Abebe Kebede", "0912000001", "2007-01-01", "MALE", status = SubmissionStatus.PENDING, submittedAt = "2026-12-21T09:00:00+03:00"),
                StudentApplication("a2", "Mekdes Solomon", "0912000002", "2009-04-04", "FEMALE", status = SubmissionStatus.PENDING, submittedAt = "2026-12-21T10:00:00+03:00")
            )
        )
    }

    override suspend fun getPaymentSubmissions(): ApiResult<List<PaymentSubmission>> {
        return ApiResult.Success(
            listOf(
                PaymentSubmission("p1", "10001", "Hana Bekele", amount = 200.0, ethiopianMonth = 4, ethiopianYear = 2019, status = SubmissionStatus.APPROVED, reviewedAt = "2026-12-21T13:00:00+03:00", reviewedBy = "abel@biruk.org"),
                PaymentSubmission("p2", "10002", "Dawit Alemu", amount = 200.0, ethiopianMonth = 4, ethiopianYear = 2019, status = SubmissionStatus.APPROVED, reviewedAt = "2026-12-20T12:00:00+03:00"),
                PaymentSubmission("p3", "10003", "Yonas Tadesse", amount = 200.0, ethiopianMonth = 4, ethiopianYear = 2019, status = SubmissionStatus.APPROVED, reviewedAt = "2026-12-19T12:00:00+03:00"),
                PaymentSubmission("p4", "10004", "Selam Girma", amount = 200.0, ethiopianMonth = 4, ethiopianYear = 2019, status = SubmissionStatus.APPROVED, reviewedAt = "2026-12-18T12:00:00+03:00"),
                PaymentSubmission("p5", "10005", "Biruk Tesfa", amount = 200.0, ethiopianMonth = 4, ethiopianYear = 2019, status = SubmissionStatus.APPROVED, reviewedAt = "2026-12-17T12:00:00+03:00"),
                PaymentSubmission("p6", "10006", "Meron Desta", amount = 200.0, ethiopianMonth = 4, ethiopianYear = 2019, status = SubmissionStatus.PENDING, submittedAt = "2026-12-21T14:00:00+03:00")
            )
        )
    }

    override suspend fun getAdminSchedule(): ApiResult<List<TrainingScheduleItem>> {
        return ApiResult.Success(
            listOf(
                TrainingScheduleItem("s1", "Monday", "4:00 PM - 5:30 PM", "Kids", "Coach Abel", "Main Dojang"),
                TrainingScheduleItem("s2", "Monday", "6:00 PM - 7:30 PM", "Adults", "Master Biruk", "Main Dojang")
            )
        )
    }

    override suspend fun getEthiopianCalendar(): ApiResult<EthiopianCalendarInfo> =
        ApiResult.Success(EthiopianCalendarInfo("Tahsas 13, 2019 E.C.", 13, 4, "Tahsas", 2019, "Segno", "2026-12-21"))

    override suspend fun getHealth(): ApiResult<HealthStatus> = ApiResult.Success(HealthStatus(true, "ok"))
}
