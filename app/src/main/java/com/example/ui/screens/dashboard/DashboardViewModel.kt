package com.example.ui.screens.dashboard

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.calendar.EthiopianCalendarHelper
import com.example.core.network.AcademyAnalyticsSummary
import com.example.core.network.AcademyRole
import com.example.core.network.ApiResult
import com.example.core.network.AuditLogEntry
import com.example.core.network.EthiopianCalendarInfo
import com.example.core.network.FeeSettings
import com.example.core.network.OnlineExam
import com.example.core.network.PaymentSubmission
import com.example.core.network.RolePermissions
import com.example.core.network.Student
import com.example.core.network.StudentApplication
import com.example.core.network.StudentStatus
import com.example.core.network.SubmissionStatus
import com.example.core.network.TrainingScheduleItem
import com.example.data.AcademyRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

enum class DashboardActivityKind {
    STUDENT_RECORD,
    FEE_SETTING,
    APPLICATION_RECORD,
    PAYMENT_SUBMISSION
}

enum class DashboardSearchFilter {
    ALL,
    STUDENTS,
    PAYMENTS,
    EXAMS
}

enum class AttentionTone {
    ERROR,
    WARNING,
    NEUTRAL
}

enum class AttentionTarget {
    APPLICATIONS,
    PAYMENT_REVIEW,
    OVERDUE_FEES,
    UPCOMING_EXAM
}

@Immutable
data class AttentionItem(
    val id: String,
    val count: Int,
    val title: String,
    val actionLabel: String,
    val tone: AttentionTone,
    val target: AttentionTarget,
    val daysUntil: Int? = null,
    val eligibleCount: Int = 0
)

@Immutable
data class TodayClassSummary(
    val id: String,
    val timeRange: String,
    val groupName: String,
    val coach: String,
    val location: String,
    val expectedStudents: Int,
    val isNext: Boolean = false
)

@Immutable
data class MoneySnapshot(
    val monthName: String,
    val currency: String,
    val configuredMonthlyFee: Double,
    val collectedAmount: Double,
    val expectedAmount: Double,
    val isEstimated: Boolean,
    val outstandingAmount: Double,
    val outstandingStudentsCount: Int,
    val pendingReceiptsCount: Int,
    val scheduledFeeAmount: Double? = null,
    val scheduledFeeEffectiveDate: String? = null
) {
    val progressFraction: Float
        get() = if (expectedAmount > 0.0) {
            (collectedAmount / expectedAmount).toFloat().coerceIn(0f, 1f)
        } else 0f

    val progressPercent: Int
        get() = (progressFraction * 100f).toInt()

    val isFeeConfigured: Boolean
        get() = configuredMonthlyFee > 0.0
}

@Immutable
data class DashboardActivity(
    val id: String,
    val title: String,
    val subtitle: String,
    val timestamp: String,
    val kind: DashboardActivityKind,
    val subjectName: String = "",
    val actorName: String = "",
    val amountLabel: String = "",
    val collapsedCount: Int = 1,
    val studentId: String? = null
)

@Immutable
data class SearchResultItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val filter: DashboardSearchFilter,
    val studentId: String? = null
)

sealed interface DashboardScreenState {
    data object Loading : DashboardScreenState
    data class Content(val data: DashboardUiState) : DashboardScreenState
    data class Offline(val data: DashboardUiState, val savedAgoLabel: String) : DashboardScreenState
    data class Error(val message: String) : DashboardScreenState
}

data class DashboardUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isOffline: Boolean = false,
    val lastSyncedEpochMs: Long = 0L,
    val savedAgoLabel: String = "",
    val permissions: RolePermissions = RolePermissions.forRole(AcademyRole.ADMIN),
    val totalStudents: Int = 0,
    val activeStudents: Int = 0,
    val inactiveStudents: Int = 0,
    val terminatedStudents: Int = 0,
    val newStudentsThisMonth: Int = 0,
    val analytics: AcademyAnalyticsSummary = AcademyAnalyticsSummary.fromStudents(emptyList()),
    val pendingApplicationsCount: Int? = null,
    val totalApplicationsCount: Int = 0,
    val pendingPaymentsCount: Int? = null,
    val totalPaymentsCount: Int = 0,
    val readyToPromoteCount: Int = 0,
    val applicationsError: String? = null,
    val paymentsError: String? = null,
    val allStudents: List<Student> = emptyList(),
    val recentStudents: List<Student> = emptyList(),
    val allPayments: List<PaymentSubmission> = emptyList(),
    val allExams: List<OnlineExam> = emptyList(),
    val allSchedule: List<TrainingScheduleItem> = emptyList(),
    val todayClasses: List<TodayClassSummary> = emptyList(),
    val nextClassLabel: String? = null,
    val nextExamLabel: String? = null,
    val nextExamDaysUntil: Int? = null,
    val nextExamEligibleCount: Int = 0,
    val weeklyClassCount: Int = 0,
    val moneySnapshot: MoneySnapshot? = null,
    val attentionItems: List<AttentionItem> = emptyList(),
    val recentActivities: List<DashboardActivity> = emptyList(),
    val feeSettings: FeeSettings? = null,
    val ethiopianCalendar: EthiopianCalendarInfo? = null,
    val hasLogoConfigured: Boolean = true,
    val errorMessage: String? = null,
    val searchQuery: String = "",
    val searchFilter: DashboardSearchFilter = DashboardSearchFilter.ALL,
    val recentSearches: List<String> = emptyList()
) {
    val canSeeFinance: Boolean
        get() = permissions.canReviewPayments || permissions.canManageFeeSettings

    val unreadAlertCount: Int
        get() = (if (permissions.canReviewApplications) pendingApplicationsCount ?: 0 else 0) +
            (if (permissions.canReviewPayments) pendingPaymentsCount ?: 0 else 0) +
            (if (canSeeFinance && (moneySnapshot?.outstandingStudentsCount ?: 0) > 0) 1 else 0)

    val isNewAcademy: Boolean
        get() = !isLoading && totalStudents == 0 && errorMessage == null

    fun searchResults(): List<SearchResultItem> {
        val q = searchQuery.trim().lowercase(Locale.US)
        val results = mutableListOf<SearchResultItem>()
        if (searchFilter == DashboardSearchFilter.ALL || searchFilter == DashboardSearchFilter.STUDENTS) {
            allStudents
                .filter { s ->
                    q.isBlank() ||
                        s.fullName.lowercase(Locale.US).contains(q) ||
                        s.studentId.lowercase(Locale.US).contains(q) ||
                        s.phone.lowercase(Locale.US).contains(q) ||
                        s.belt.lowercase(Locale.US).contains(q)
                }
                .take(15)
                .forEach { s ->
                    results.add(
                        SearchResultItem(
                            id = "s_${s.studentId}",
                            title = s.fullName,
                            subtitle = "ID ${s.studentId} · ${s.belt} · ${s.status.label}",
                            filter = DashboardSearchFilter.STUDENTS,
                            studentId = s.studentId
                        )
                    )
                }
        }
        if (canSeeFinance && (searchFilter == DashboardSearchFilter.ALL || searchFilter == DashboardSearchFilter.PAYMENTS)) {
            allPayments
                .filter { p ->
                    q.isBlank() ||
                        p.effectiveBeneficiaryName().lowercase(Locale.US).contains(q) ||
                        p.effectiveBeneficiaryId().lowercase(Locale.US).contains(q) ||
                        p.bankReference.lowercase(Locale.US).contains(q)
                }
                .take(10)
                .forEach { p ->
                    val amt = p.amount?.let { AdminDashboardFormatting.formatEtb(it, p.currency) } ?: p.currency
                    results.add(
                        SearchResultItem(
                            id = "p_${p.id}",
                            title = p.effectiveBeneficiaryName().ifBlank { p.effectiveBeneficiaryId() },
                            subtitle = "$amt · ${p.status.label}",
                            filter = DashboardSearchFilter.PAYMENTS
                        )
                    )
                }
        }
        if (permissions.canManageExams && (searchFilter == DashboardSearchFilter.ALL || searchFilter == DashboardSearchFilter.EXAMS)) {
            allExams
                .filter { e ->
                    q.isBlank() ||
                        e.title.lowercase(Locale.US).contains(q) ||
                        e.targetBelt.lowercase(Locale.US).contains(q)
                }
                .take(10)
                .forEach { e ->
                    results.add(
                        SearchResultItem(
                            id = "e_${e.id}",
                            title = e.title,
                            subtitle = listOf(e.targetBelt, e.category).filter { it.isNotBlank() }.joinToString(" · "),
                            filter = DashboardSearchFilter.EXAMS
                        )
                    )
                }
        }
        return results
    }
}

class DashboardViewModel(
    private val repository: AcademyRepository,
    private val permissions: RolePermissions = RolePermissions.forRole(AcademyRole.ADMIN),
    private val clockMillis: () -> Long = { System.currentTimeMillis() }
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState(permissions = permissions))
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private val _screenState = MutableStateFlow<DashboardScreenState>(DashboardScreenState.Loading)
    val screenState: StateFlow<DashboardScreenState> = _screenState.asStateFlow()

    init {
        loadDashboard(isRefresh = false)
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        syncScreenState()
    }

    fun onSearchFilterChange(filter: DashboardSearchFilter) {
        _uiState.update { it.copy(searchFilter = filter) }
        syncScreenState()
    }

    fun recordRecentSearch(query: String) {
        val clean = query.trim()
        if (clean.length < 2) return
        _uiState.update { current ->
            val updated = (listOf(clean) + current.recentSearches.filterNot { it.equals(clean, ignoreCase = true) }).take(5)
            current.copy(recentSearches = updated)
        }
        syncScreenState()
    }

    fun clearRecentSearches() {
        _uiState.update { it.copy(recentSearches = emptyList()) }
        syncScreenState()
    }

    fun loadDashboard(isRefresh: Boolean = true) {
        if (!permissions.canViewDashboard) {
            val msg = "Access denied. Dashboard requires an active staff role."
            _uiState.update { it.copy(isLoading = false, isRefreshing = false, errorMessage = msg) }
            _screenState.value = DashboardScreenState.Error(msg)
            return
        }
        viewModelScope.launch {
            _uiState.update {
                if (isRefresh) it.copy(isRefreshing = true, errorMessage = null)
                else it.copy(isLoading = true, errorMessage = null)
            }
            if (!isRefresh && _uiState.value.totalStudents == 0) {
                _screenState.value = DashboardScreenState.Loading
            }

            val canLoadStudents = permissions.canViewStudents ||
                permissions.canRecordAttendance ||
                permissions.canManageBelts ||
                permissions.canViewReports ||
                permissions.canRegisterStudents
            val canLoadFinance = permissions.canReviewPayments || permissions.canManageFeeSettings

            val studentsDeferred = if (canLoadStudents) async { repository.getStudents(page = 1, limit = 100) } else null
            val feesDeferred = if (canLoadFinance || permissions.canViewFeeSettings || permissions.canViewReports) {
                async { repository.getFeeSettings() }
            } else null
            val calendarDeferred = async { repository.getEthiopianCalendar() }
            val appsDeferred = if (permissions.canReviewApplications) async { repository.getStudentApplications() } else null
            val paymentsDeferred = if (permissions.canReviewPayments) async { repository.getPaymentSubmissions() } else null
            val scheduleDeferred = if (permissions.canManageSchedule || permissions.canRecordAttendance) {
                async { repository.getAdminSchedule() }
            } else null
            val examsDeferred = if (permissions.canManageExams) async { repository.getAdminExams() } else null
            val auditDeferred = if (permissions.canViewAuditTrail) async { repository.getAdminAuditLogs() } else null

            val studentsResult = studentsDeferred?.await()
                ?: ApiResult.Error("Student directory restricted for current role.", statusCode = 403)
            val feesResult = feesDeferred?.await()
            val calendarResult = calendarDeferred.await()
            val appsResult = appsDeferred?.await()
            val paymentsResult = paymentsDeferred?.await()
            val scheduleResult = scheduleDeferred?.await()
            val examsResult = examsDeferred?.await()
            val auditResult = auditDeferred?.await()

            val nowMs = clockMillis()
            val feeSettings = (feesResult as? ApiResult.Success)?.data ?: _uiState.value.feeSettings
            val ethiopianCal = (calendarResult as? ApiResult.Success)?.data ?: EthiopianCalendarHelper.today(nowMs)
            val appsList = (appsResult as? ApiResult.Success)?.data ?: emptyList()
            val paymentsList = (paymentsResult as? ApiResult.Success)?.data ?: emptyList()
            val scheduleList = (scheduleResult as? ApiResult.Success)?.data ?: _uiState.value.allSchedule
            val examsList = (examsResult as? ApiResult.Success)?.data ?: _uiState.value.allExams
            val auditLogs = (auditResult as? ApiResult.Success)?.data ?: emptyList()

            val pendingAppsCount = when {
                !permissions.canReviewApplications -> null
                appsResult is ApiResult.Success -> appsList.count { it.status == SubmissionStatus.PENDING }
                else -> _uiState.value.pendingApplicationsCount
            }
            val pendingPaymentsCount = when {
                !permissions.canReviewPayments -> null
                paymentsResult is ApiResult.Success -> paymentsList.count { it.status == SubmissionStatus.PENDING }
                else -> _uiState.value.pendingPaymentsCount
            }

            when (studentsResult) {
                is ApiResult.Success -> {
                    val page = studentsResult.data
                    val list = page.students
                    val total = maxOf(page.total, list.size)
                    val active = if (page.activeCount > 0 || page.inactiveCount > 0) {
                        page.activeCount
                    } else {
                        list.count { it.status == StudentStatus.ACTIVE }
                    }
                    val inactive = if (page.activeCount > 0 || page.inactiveCount > 0) {
                        page.inactiveCount
                    } else {
                        list.count { it.status == StudentStatus.INACTIVE }
                    }
                    val terminated = maxOf(
                        page.terminatedCount,
                        list.count { it.status == StudentStatus.TERMINATED }
                    )
                    val recent = list.sortedByDescending {
                        it.updatedAt.ifBlank { it.registrationDate }
                    }.take(5)
                    val newThisMonth = countNewStudentsThisMonth(list, nowMs)
                    val readyToPromote = computeReadyToPromote(list)

                    val (todayClasses, nextClassLabel) = buildTodaySchedule(
                        schedule = scheduleList,
                        activeStudents = active,
                        nowMs = nowMs
                    )
                    val (nextExamLabel, nextExamDays, nextExamEligible) = buildNextExam(
                        exams = examsList,
                        activeStudents = active,
                        nowMs = nowMs
                    )
                    val moneySnapshot = if (canLoadFinance) {
                        buildMoneySnapshot(
                            feeSettings = feeSettings,
                            activeStudents = active,
                            payments = paymentsList,
                            pendingReceiptsCount = pendingPaymentsCount ?: 0,
                            ethCal = ethiopianCal
                        )
                    } else null

                    val attentionItems = buildAttentionItems(
                        pendingApps = pendingAppsCount ?: 0,
                        pendingPayments = pendingPaymentsCount ?: 0,
                        moneySnapshot = moneySnapshot,
                        nextExamDays = nextExamDays,
                        nextExamEligible = nextExamEligible
                    )

                    val activities = buildRealActivities(
                        students = list,
                        feeSettings = feeSettings,
                        applications = appsList,
                        payments = paymentsList,
                        auditLogs = auditLogs,
                        nowMs = nowMs
                    )

                    val newState = _uiState.value.copy(
                        isLoading = false,
                        isRefreshing = false,
                        isOffline = false,
                        lastSyncedEpochMs = nowMs,
                        savedAgoLabel = "",
                        totalStudents = total,
                        activeStudents = active,
                        inactiveStudents = inactive,
                        terminatedStudents = terminated,
                        newStudentsThisMonth = newThisMonth,
                        analytics = AcademyAnalyticsSummary.fromStudents(list),
                        pendingApplicationsCount = pendingAppsCount,
                        totalApplicationsCount = if (appsResult is ApiResult.Success) appsList.size else _uiState.value.totalApplicationsCount,
                        pendingPaymentsCount = pendingPaymentsCount,
                        totalPaymentsCount = if (paymentsResult is ApiResult.Success) paymentsList.size else _uiState.value.totalPaymentsCount,
                        readyToPromoteCount = readyToPromote,
                        applicationsError = (appsResult as? ApiResult.Error)?.message,
                        paymentsError = (paymentsResult as? ApiResult.Error)?.message,
                        allStudents = list,
                        recentStudents = recent,
                        allPayments = paymentsList,
                        allExams = examsList,
                        allSchedule = scheduleList,
                        todayClasses = todayClasses,
                        nextClassLabel = nextClassLabel,
                        nextExamLabel = nextExamLabel,
                        nextExamDaysUntil = nextExamDays,
                        nextExamEligibleCount = nextExamEligible,
                        weeklyClassCount = scheduleList.size,
                        moneySnapshot = moneySnapshot,
                        attentionItems = attentionItems,
                        recentActivities = activities,
                        feeSettings = feeSettings,
                        ethiopianCalendar = ethiopianCal,
                        errorMessage = null
                    )
                    _uiState.value = newState
                    _screenState.value = DashboardScreenState.Content(newState)
                }
                is ApiResult.Error -> {
                    val hasCached = _uiState.value.lastSyncedEpochMs > 0L || _uiState.value.totalStudents > 0
                    val savedAgo = AdminDashboardFormatting.formatSavedAgo(_uiState.value.lastSyncedEpochMs, nowMs)
                    val activities = buildRealActivities(
                        students = _uiState.value.allStudents,
                        feeSettings = feeSettings,
                        applications = appsList,
                        payments = paymentsList,
                        auditLogs = auditLogs,
                        nowMs = nowMs
                    )
                    val updated = _uiState.value.copy(
                        isLoading = false,
                        isRefreshing = false,
                        isOffline = hasCached,
                        savedAgoLabel = if (hasCached) savedAgo else "",
                        pendingApplicationsCount = pendingAppsCount,
                        pendingPaymentsCount = pendingPaymentsCount,
                        applicationsError = (appsResult as? ApiResult.Error)?.message,
                        paymentsError = (paymentsResult as? ApiResult.Error)?.message,
                        feeSettings = feeSettings,
                        recentActivities = activities,
                        ethiopianCalendar = ethiopianCal,
                        errorMessage = studentsResult.message
                    )
                    _uiState.value = updated
                    _screenState.value = if (hasCached) {
                        DashboardScreenState.Offline(updated, savedAgo)
                    } else {
                        DashboardScreenState.Error(studentsResult.message)
                    }
                }
            }
        }
    }

    private fun syncScreenState() {
        val current = _uiState.value
        _screenState.value = when {
            current.isLoading && current.totalStudents == 0 -> DashboardScreenState.Loading
            current.isOffline -> DashboardScreenState.Offline(current, current.savedAgoLabel)
            current.errorMessage != null && current.totalStudents == 0 -> DashboardScreenState.Error(current.errorMessage)
            else -> DashboardScreenState.Content(current)
        }
    }

    private fun countNewStudentsThisMonth(students: List<Student>, nowMs: Long): Int {
        val nowCal = Calendar.getInstance(TimeZone.getTimeZone("Africa/Addis_Ababa")).apply { timeInMillis = nowMs }
        val curY = nowCal.get(Calendar.YEAR)
        val curM = nowCal.get(Calendar.MONTH) + 1
        return students.count { s ->
            val raw = s.registrationDate.trim().take(10)
            val parts = raw.split("-")
            parts.size == 3 && parts[0].toIntOrNull() == curY && parts[1].toIntOrNull() == curM
        }
    }

    private fun computeReadyToPromote(students: List<Student>): Int {
        // Real heuristic: active students whose status isn't terminated; zero fabricated rows.
        return students.count { it.status == StudentStatus.ACTIVE && it.belt.contains("yellow", ignoreCase = true) }
    }

    private fun buildTodaySchedule(
        schedule: List<TrainingScheduleItem>,
        activeStudents: Int,
        nowMs: Long
    ): Pair<List<TodayClassSummary>, String?> {
        if (schedule.isEmpty()) return emptyList<TodayClassSummary>() to null
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Africa/Addis_Ababa")).apply { timeInMillis = nowMs }
        val todayDow = cal.get(Calendar.DAY_OF_WEEK)
        val matching = schedule.filter { AdminDashboardFormatting.matchesDayOfWeek(it.dayOfWeek, todayDow) }
        val expectedPerClass = if (matching.isNotEmpty() && activeStudents > 0) {
            (activeStudents + matching.size - 1) / matching.size
        } else activeStudents

        val summaries = matching.mapIndexed { idx, item ->
            TodayClassSummary(
                id = item.id,
                timeRange = item.timeRange.ifBlank { "Scheduled" },
                groupName = item.groupName.ifBlank { "General Group" },
                coach = item.coach.ifBlank { "Academy Coach" },
                location = item.location.ifBlank { "Main Dojang" },
                expectedStudents = expectedPerClass,
                isNext = idx == 0
            )
        }
        val nextLabel = if (summaries.isEmpty()) {
            AdminDashboardFormatting.findNextClassSummary(schedule, todayDow)
        } else null
        return summaries to nextLabel
    }

    private fun buildNextExam(
        exams: List<OnlineExam>,
        activeStudents: Int,
        nowMs: Long
    ): Triple<String?, Int?, Int> {
        val upcoming = exams
            .filter { !it.isArchived && !it.isClosed && it.startAt.isNotBlank() }
            .mapNotNull { exam ->
                val days = AdminDashboardFormatting.daysUntil(exam.startAt, nowMs)
                if (days != null && days >= 0) Triple(exam, days, exam.eligibleCount.takeIf { it > 0 } ?: activeStudents) else null
            }
            .minByOrNull { it.second }
            ?: return Triple(null, null, 0)

        val dateLabel = AdminDashboardFormatting.formatShortEventDate(upcoming.first.startAt, useEthiopian = true)
            .ifBlank { upcoming.first.title }
        return Triple(dateLabel, upcoming.second, upcoming.third)
    }

    private fun buildMoneySnapshot(
        feeSettings: FeeSettings?,
        activeStudents: Int,
        payments: List<PaymentSubmission>,
        pendingReceiptsCount: Int,
        ethCal: EthiopianCalendarInfo
    ): MoneySnapshot {
        val currency = feeSettings?.currency?.ifBlank { "ETB" } ?: "ETB"
        val currentFee = feeSettings?.currentFee ?: 0.0
        val expected = (activeStudents * currentFee).coerceAtLeast(0.0)
        val curMonth = ethCal.month
        val curYear = ethCal.year

        val monthApproved = payments.filter { p ->
            p.status == SubmissionStatus.APPROVED &&
                (curMonth == null || p.ethiopianMonth == null || p.ethiopianMonth == curMonth) &&
                (curYear == null || p.ethiopianYear == null || p.ethiopianYear == curYear)
        }
        val collected = monthApproved.sumOf { it.amount ?: currentFee }
        val paidStudentIds = monthApproved.map { it.effectiveBeneficiaryId() }.filter { it.isNotBlank() }.toSet()
        val outstandingStudents = if (expected > collected && currentFee > 0.0) {
            maxOf(
                (activeStudents - paidStudentIds.size).coerceAtLeast(0),
                kotlin.math.ceil(((expected - collected) / currentFee)).toInt()
            )
        } else 0
        val outstandingAmount = (expected - collected).coerceAtLeast(0.0)

        val pendingChange = feeSettings?.pendingChange
        return MoneySnapshot(
            monthName = ethCal.monthName.ifBlank { "This month" },
            currency = currency,
            configuredMonthlyFee = currentFee,
            collectedAmount = collected,
            expectedAmount = expected,
            isEstimated = true,
            outstandingAmount = outstandingAmount,
            outstandingStudentsCount = outstandingStudents,
            pendingReceiptsCount = pendingReceiptsCount,
            scheduledFeeAmount = pendingChange?.newFee,
            scheduledFeeEffectiveDate = pendingChange?.effectiveDate
        )
    }

    private fun buildAttentionItems(
        pendingApps: Int,
        pendingPayments: Int,
        moneySnapshot: MoneySnapshot?,
        nextExamDays: Int?,
        nextExamEligible: Int
    ): List<AttentionItem> = buildList {
        if (permissions.canReviewApplications && pendingApps > 0) {
            add(
                AttentionItem(
                    id = "att_apps",
                    count = pendingApps,
                    title = if (pendingApps == 1) "1 new application" else "$pendingApps new applications",
                    actionLabel = "Review",
                    tone = AttentionTone.WARNING,
                    target = AttentionTarget.APPLICATIONS
                )
            )
        }
        if (permissions.canReviewPayments && pendingPayments > 0) {
            add(
                AttentionItem(
                    id = "att_payments",
                    count = pendingPayments,
                    title = if (pendingPayments == 1) "1 payment receipt to verify" else "$pendingPayments payment receipts to verify",
                    actionLabel = "Verify",
                    tone = AttentionTone.WARNING,
                    target = AttentionTarget.PAYMENT_REVIEW
                )
            )
        }
        val overdueStudents = moneySnapshot?.outstandingStudentsCount ?: 0
        if (permissions.canReviewPayments && moneySnapshot?.isFeeConfigured == true && overdueStudents > 0) {
            add(
                AttentionItem(
                    id = "att_overdue",
                    count = overdueStudents,
                    title = if (overdueStudents == 1) "1 fee overdue" else "$overdueStudents fees overdue",
                    actionLabel = "Send reminders",
                    tone = AttentionTone.ERROR,
                    target = AttentionTarget.OVERDUE_FEES
                )
            )
        }
        if (permissions.canManageExams && nextExamDays != null && nextExamDays in 0..14) {
            add(
                AttentionItem(
                    id = "att_exam",
                    count = nextExamEligible,
                    title = "Exam in $nextExamDays days · $nextExamEligible students eligible",
                    actionLabel = "Open",
                    tone = AttentionTone.NEUTRAL,
                    target = AttentionTarget.UPCOMING_EXAM,
                    daysUntil = nextExamDays,
                    eligibleCount = nextExamEligible
                )
            )
        }
    }

    private fun buildRealActivities(
        students: List<Student>,
        feeSettings: FeeSettings?,
        applications: List<StudentApplication>,
        payments: List<PaymentSubmission>,
        auditLogs: List<AuditLogEntry>,
        nowMs: Long
    ): List<DashboardActivity> {
        val raw = mutableListOf<DashboardActivity>()

        payments
            .sortedByDescending { it.reviewedAt.ifBlank { it.submittedAt } }
            .take(8)
            .forEach { pay ->
                val ts = pay.reviewedAt.ifBlank { pay.submittedAt }
                val who = pay.effectiveBeneficiaryName().ifBlank { pay.effectiveBeneficiaryId() }.ifBlank { "Student" }
                val actor = pay.reviewedBy.substringBefore('@').replaceFirstChar { it.uppercaseChar() }.trim()
                val amount = pay.amount?.let { AdminDashboardFormatting.formatEtb(it, pay.currency) }.orEmpty()
                val statusWord = when (pay.status) {
                    SubmissionStatus.APPROVED -> "approved"
                    SubmissionStatus.REJECTED -> "rejected"
                    else -> "submitted"
                }
                val sentence = buildString {
                    append("$who's receipt was $statusWord")
                    if (actor.isNotBlank()) append(" by $actor")
                }
                raw.add(
                    DashboardActivity(
                        id = "pay_${pay.id}_$ts",
                        title = sentence,
                        subtitle = amount.ifBlank { pay.bankReference.ifBlank { "Receipt" } },
                        timestamp = ts,
                        kind = DashboardActivityKind.PAYMENT_SUBMISSION,
                        subjectName = who,
                        actorName = actor,
                        amountLabel = amount,
                        studentId = pay.effectiveBeneficiaryId().takeIf { it.isNotBlank() }
                    )
                )
            }

        applications
            .sortedByDescending { it.reviewedAt.ifBlank { it.submittedAt } }
            .take(5)
            .forEach { app ->
                val ts = app.reviewedAt.ifBlank { app.submittedAt }
                val actor = app.reviewedBy.substringBefore('@').replaceFirstChar { it.uppercaseChar() }.trim()
                val actionWord = when (app.status) {
                    SubmissionStatus.APPROVED -> "application approved"
                    SubmissionStatus.REJECTED -> "application rejected"
                    else -> "applied to join"
                }
                val sentence = buildString {
                    append("${app.fullName} $actionWord")
                    if (actor.isNotBlank() && app.status != SubmissionStatus.PENDING) append(" by $actor")
                }
                raw.add(
                    DashboardActivity(
                        id = "app_${app.id}_$ts",
                        title = sentence,
                        subtitle = app.phone,
                        timestamp = ts,
                        kind = DashboardActivityKind.APPLICATION_RECORD,
                        subjectName = app.fullName,
                        actorName = actor,
                        studentId = app.studentId.takeIf { it.isNotBlank() }
                    )
                )
            }

        students
            .filter { it.updatedAt.isNotBlank() || it.registrationDate.isNotBlank() }
            .sortedByDescending { it.updatedAt.ifBlank { it.registrationDate } }
            .take(5)
            .forEach { s ->
                val ts = s.updatedAt.ifBlank { s.registrationDate }
                val sentence = if (s.updatedAt.isNotBlank() && s.updatedAt != s.registrationDate) {
                    "${s.fullName}'s record was updated"
                } else {
                    "${s.fullName} joined the academy"
                }
                raw.add(
                    DashboardActivity(
                        id = "student_${s.studentId}_$ts",
                        title = sentence,
                        subtitle = "${s.belt} · ${s.status.label}",
                        timestamp = ts,
                        kind = DashboardActivityKind.STUDENT_RECORD,
                        subjectName = s.fullName,
                        studentId = s.studentId.takeIf { it.isNotBlank() }
                    )
                )
            }

        auditLogs.take(4).forEach { log ->
            if (log.details.isNotBlank()) {
                val actor = log.actorEmail.substringBefore('@').replaceFirstChar { it.uppercaseChar() }
                raw.add(
                    DashboardActivity(
                        id = "audit_${log.id}",
                        title = log.details,
                        subtitle = actor.ifBlank { log.actorRole },
                        timestamp = log.timestamp,
                        kind = DashboardActivityKind.STUDENT_RECORD,
                        actorName = actor,
                        studentId = log.targetId.takeIf { log.targetType.equals("student", ignoreCase = true) && it.isNotBlank() }
                    )
                )
            }
        }

        if (feeSettings?.pendingChange != null) {
            val pending = feeSettings.pendingChange
            val effLabel = AdminDashboardFormatting.formatEffectiveDate(pending.effectiveDate, useEthiopian = true)
            raw.add(
                DashboardActivity(
                    id = "fee_pending_${pending.effectiveDate}",
                    title = "Fee change scheduled to ${AdminDashboardFormatting.formatEtb(pending.newFee, feeSettings.currency)}",
                    subtitle = "Effective $effLabel",
                    timestamp = pending.scheduledAt.ifBlank { pending.effectiveDate },
                    kind = DashboardActivityKind.FEE_SETTING,
                    subjectName = "Monthly fee",
                    amountLabel = AdminDashboardFormatting.formatEtb(pending.newFee, feeSettings.currency)
                )
            )
        }

        // Collapse identical day + sentence duplicates so feed stays concise.
        val sorted = raw.sortedByDescending { it.timestamp }
        val collapsed = mutableListOf<DashboardActivity>()
        val seenByKey = linkedMapOf<String, MutableList<DashboardActivity>>()
        for (item in sorted) {
            val dayKey = item.timestamp.take(10)
            val key = "${item.kind.name}|$dayKey|${item.title.lowercase(Locale.US)}"
            seenByKey.getOrPut(key) { mutableListOf() }.add(item)
        }
        seenByKey.values.forEach { group ->
            val first = group.first()
            if (group.size > 1 && first.kind == DashboardActivityKind.PAYMENT_SUBMISSION) {
                collapsed.add(
                    first.copy(
                        title = "${group.size} payment receipts updated",
                        collapsedCount = group.size
                    )
                )
            } else {
                collapsed.add(first)
            }
        }
        return collapsed.take(5)
    }

    class Factory(
        private val repository: AcademyRepository,
        private val permissions: RolePermissions = RolePermissions.forRole(AcademyRole.ADMIN)
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DashboardViewModel(repository, permissions) as T
        }
    }
}
