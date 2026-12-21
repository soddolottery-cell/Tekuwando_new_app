package com.example.ui.screens.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.calendar.EthiopianCalendarHelper
import com.example.core.network.AcademyAnalyticsSummary
import com.example.core.network.AcademyRole
import com.example.core.network.ApiResult
import com.example.core.network.EthiopianCalendarInfo
import com.example.core.network.FeeSettings
import com.example.core.network.PaymentSubmission
import com.example.core.network.RolePermissions
import com.example.core.network.Student
import com.example.core.network.StudentApplication
import com.example.core.network.StudentStatus
import com.example.core.network.SubmissionStatus
import com.example.data.AcademyRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class DashboardActivityKind {
    STUDENT_RECORD,
    FEE_SETTING,
    APPLICATION_RECORD,
    PAYMENT_SUBMISSION
}

data class DashboardActivity(
    val id: String,
    val title: String,
    val subtitle: String,
    val timestamp: String,
    val kind: DashboardActivityKind,
    val studentId: String? = null
)

data class DashboardUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val permissions: RolePermissions = RolePermissions.forRole(AcademyRole.ADMIN),
    val totalStudents: Int = 0,
    val activeStudents: Int = 0,
    val inactiveStudents: Int = 0,
    val terminatedStudents: Int = 0,
    val analytics: AcademyAnalyticsSummary = AcademyAnalyticsSummary.fromStudents(emptyList()),
    val pendingApplicationsCount: Int? = null,
    val totalApplicationsCount: Int = 0,
    val pendingPaymentsCount: Int? = null,
    val totalPaymentsCount: Int = 0,
    val applicationsError: String? = null,
    val paymentsError: String? = null,
    val recentStudents: List<Student> = emptyList(),
    val recentActivities: List<DashboardActivity> = emptyList(),
    val feeSettings: FeeSettings? = null,
    val ethiopianCalendar: EthiopianCalendarInfo? = null,
    val errorMessage: String? = null
)

class DashboardViewModel(
    private val repository: AcademyRepository,
    private val permissions: RolePermissions = RolePermissions.forRole(AcademyRole.ADMIN)
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState(permissions = permissions))
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        loadDashboard(isRefresh = false)
    }

    fun loadDashboard(isRefresh: Boolean = true) {
        if (!permissions.canViewDashboard) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    isRefreshing = false,
                    errorMessage = "Access denied. Dashboard requires an active staff role."
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                if (isRefresh) it.copy(isRefreshing = true, errorMessage = null)
                else it.copy(isLoading = true, errorMessage = null)
            }

            val canLoadStudents = permissions.canViewStudents ||
                permissions.canRecordAttendance ||
                permissions.canManageBelts ||
                permissions.canViewReports ||
                permissions.canRegisterStudents
            val studentsDeferred = if (canLoadStudents) {
                async { repository.getStudents(page = 1, limit = 50) }
            } else {
                null
            }
            val feesDeferred = if (permissions.canViewFeeSettings || permissions.canViewReports) {
                async { repository.getFeeSettings() }
            } else {
                null
            }
            val calendarDeferred = async { repository.getEthiopianCalendar() }
            val appsDeferred = if (permissions.canReviewApplications) {
                async { repository.getStudentApplications() }
            } else {
                null
            }
            val paymentsDeferred = if (permissions.canReviewPayments) {
                async { repository.getPaymentSubmissions() }
            } else {
                null
            }

            val studentsResult = studentsDeferred?.await()
                ?: ApiResult.Error("Student directory restricted for current role.", statusCode = 403)
            val feesResult = feesDeferred?.await()
            val calendarResult = calendarDeferred.await()
            val appsResult = appsDeferred?.await()
            val paymentsResult = paymentsDeferred?.await()

            val feeSettings = (feesResult as? ApiResult.Success)?.data
            val ethiopianCal = (calendarResult as? ApiResult.Success)?.data
                ?: EthiopianCalendarHelper.today()
            val appsList = (appsResult as? ApiResult.Success)?.data ?: emptyList()
            val paymentsList = (paymentsResult as? ApiResult.Success)?.data ?: emptyList()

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

                    val activities = buildRealActivities(
                        students = list,
                        feeSettings = feeSettings ?: _uiState.value.feeSettings,
                        applications = appsList,
                        payments = paymentsList
                    )

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            totalStudents = total,
                            activeStudents = active,
                            inactiveStudents = inactive,
                            terminatedStudents = terminated,
                            analytics = AcademyAnalyticsSummary.fromStudents(list),
                            pendingApplicationsCount = pendingAppsCount,
                            totalApplicationsCount = if (appsResult is ApiResult.Success) appsList.size else it.totalApplicationsCount,
                            pendingPaymentsCount = pendingPaymentsCount,
                            totalPaymentsCount = if (paymentsResult is ApiResult.Success) paymentsList.size else it.totalPaymentsCount,
                            applicationsError = (appsResult as? ApiResult.Error)?.message,
                            paymentsError = (paymentsResult as? ApiResult.Error)?.message,
                            recentStudents = recent,
                            recentActivities = activities,
                            feeSettings = feeSettings ?: it.feeSettings,
                            ethiopianCalendar = ethiopianCal,
                            errorMessage = null
                        )
                    }
                }
                is ApiResult.Error -> {
                    val resolvedFees = feeSettings ?: _uiState.value.feeSettings
                    val activities = buildRealActivities(
                        students = emptyList(),
                        feeSettings = resolvedFees,
                        applications = appsList,
                        payments = paymentsList
                    )
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            pendingApplicationsCount = pendingAppsCount,
                            pendingPaymentsCount = pendingPaymentsCount,
                            applicationsError = (appsResult as? ApiResult.Error)?.message,
                            paymentsError = (paymentsResult as? ApiResult.Error)?.message,
                            feeSettings = resolvedFees,
                            recentActivities = activities,
                            ethiopianCalendar = ethiopianCal ?: it.ethiopianCalendar,
                            errorMessage = studentsResult.message
                        )
                    }
                }
            }
        }
    }

    private fun buildRealActivities(
        students: List<Student>,
        feeSettings: FeeSettings?,
        applications: List<StudentApplication>,
        payments: List<PaymentSubmission>
    ): List<DashboardActivity> {
        val items = mutableListOf<DashboardActivity>()

        students
            .filter { it.updatedAt.isNotBlank() || it.registrationDate.isNotBlank() }
            .sortedByDescending { it.updatedAt.ifBlank { it.registrationDate } }
            .take(4)
            .forEach { s ->
                val ts = s.updatedAt.ifBlank { s.registrationDate }
                val verb = if (s.updatedAt.isNotBlank() && s.updatedAt != s.registrationDate) {
                    "Updated"
                } else {
                    "Registered"
                }
                items.add(
                    DashboardActivity(
                        id = "student_${s.studentId}_$ts",
                        title = "$verb: ${s.fullName}",
                        subtitle = "${s.studentId.ifBlank { "Student" }} • ${s.belt} • ${s.status.label}",
                        timestamp = ts,
                        kind = DashboardActivityKind.STUDENT_RECORD,
                        studentId = s.studentId.takeIf { it.isNotBlank() }
                    )
                )
            }

        applications
            .sortedByDescending { it.submittedAt.ifBlank { it.reviewedAt } }
            .take(3)
            .forEach { app ->
                val ts = app.submittedAt.ifBlank { app.reviewedAt }
                items.add(
                    DashboardActivity(
                        id = "app_${app.id}_$ts",
                        title = "Application (${app.status.label}): ${app.fullName}",
                        subtitle = app.phone.ifBlank { "Student enrollment application" },
                        timestamp = ts,
                        kind = DashboardActivityKind.APPLICATION_RECORD
                    )
                )
            }

        payments
            .sortedByDescending { it.submittedAt.ifBlank { it.reviewedAt } }
            .take(3)
            .forEach { pay ->
                val ts = pay.submittedAt.ifBlank { pay.reviewedAt }
                val who = pay.studentName.ifBlank { pay.studentId }.ifBlank { "Student" }
                val amt = pay.amount?.let { "${it.toInt()} ${pay.currency} • " }.orEmpty()
                items.add(
                    DashboardActivity(
                        id = "pay_${pay.id}_$ts",
                        title = "Payment (${pay.status.label}): $who",
                        subtitle = "${amt}Ref: ${pay.bankReference.ifBlank { "Receipt" }}",
                        timestamp = ts,
                        kind = DashboardActivityKind.PAYMENT_SUBMISSION
                    )
                )
            }

        if (feeSettings != null) {
            val pending = feeSettings.pendingChange
            if (pending != null) {
                val ts = pending.scheduledAt.ifBlank { pending.effectiveDate }
                items.add(
                    DashboardActivity(
                        id = "fee_pending_${pending.effectiveDate}",
                        title = "Scheduled fee: ${pending.newFee.toInt()} ${feeSettings.currency}",
                        subtitle = "Effective ${pending.effectiveDate} (${pending.status})",
                        timestamp = ts,
                        kind = DashboardActivityKind.FEE_SETTING
                    )
                )
            } else if (feeSettings.updatedAt.isNotBlank()) {
                items.add(
                    DashboardActivity(
                        id = "fee_current_${feeSettings.updatedAt}",
                        title = "Monthly fee: ${feeSettings.currentFee.toInt()} ${feeSettings.currency}",
                        subtitle = if (feeSettings.updatedBy.isNotBlank()) {
                            "Updated by ${feeSettings.updatedBy}"
                        } else {
                            "Current academy fee setting"
                        },
                        timestamp = feeSettings.updatedAt,
                        kind = DashboardActivityKind.FEE_SETTING
                    )
                )
            }
        }

        return items.sortedByDescending { it.timestamp }.take(7)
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
