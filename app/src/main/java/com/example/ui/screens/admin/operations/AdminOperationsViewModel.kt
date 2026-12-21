package com.example.ui.screens.admin.operations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.calendar.EthiopianCalendarHelper
import com.example.core.network.AcademyAnalyticsSummary
import com.example.core.network.AcademyRole
import com.example.core.network.AdminAttendanceEntry
import com.example.core.network.ApiResult
import com.example.core.network.AttendanceMarkItem
import com.example.core.network.AttendanceStatus
import com.example.core.network.AuditLogEntry
import com.example.core.network.DuplicatePaymentAuditEntry
import com.example.core.network.FeeSettings
import com.example.core.network.RecordAttendanceRequest
import com.example.core.network.RolePermissions
import com.example.core.network.StaffMemberRecord
import com.example.core.network.StaffMemberRequest
import com.example.core.network.Student
import com.example.core.network.StudentStatus
import com.example.core.network.TrainingScheduleItem
import com.example.core.network.TrainingScheduleRequest
import com.example.core.network.UpdateStudentRequest
import com.example.data.AcademyRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

// ---------------------------------------------------------------------------
// 1. Attendance Management
// ---------------------------------------------------------------------------
data class AdminAttendanceUiState(
    val isLoading: Boolean = true,
    val isSubmitting: Boolean = false,
    val selectedDate: String = todayGregorian(),
    val ethiopianDateLabel: String = EthiopianCalendarHelper.today().formattedDate,
    val sessionName: String = "Evening Taekwondo Class",
    val students: List<Student> = emptyList(),
    val statusByStudentId: Map<String, AttendanceStatus> = emptyMap(),
    val existingEntries: List<AdminAttendanceEntry> = emptyList(),
    val errorMessage: String? = null,
    val successMessage: String? = null
)

private fun todayGregorian(): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("Africa/Addis_Ababa")
    }
    return fmt.format(Date())
}

class AdminAttendanceViewModel(
    private val repository: AcademyRepository,
    private val permissions: RolePermissions
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminAttendanceUiState())
    val uiState: StateFlow<AdminAttendanceUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun onDateChange(date: String) {
        _uiState.update { it.copy(selectedDate = date, errorMessage = null, successMessage = null) }
    }

    fun onSessionNameChange(name: String) {
        _uiState.update { it.copy(sessionName = name, errorMessage = null, successMessage = null) }
    }

    fun setStudentAttendance(studentId: String, status: AttendanceStatus) {
        _uiState.update { state ->
            state.copy(
                statusByStudentId = state.statusByStudentId + (studentId to status),
                errorMessage = null,
                successMessage = null
            )
        }
    }

    fun markAllPresent() {
        _uiState.update { state ->
            val updated = state.students.associate { it.studentId to AttendanceStatus.PRESENT }
            state.copy(statusByStudentId = updated, errorMessage = null, successMessage = null)
        }
    }

    fun load() {
        if (!permissions.canRecordAttendance) {
            _uiState.update {
                it.copy(isLoading = false, errorMessage = "Attendance management requires Admin, Master, or Coach access.")
            }
            return
        }
        viewModelScope.launch {
            val targetDate = _uiState.value.selectedDate
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val studentsDeferred = async { repository.getStudents(page = 1, limit = 100, status = StudentStatus.ACTIVE) }
            val attendanceDeferred = async { repository.getAdminAttendance(date = targetDate) }

            val studentsRes = studentsDeferred.await()
            val attendanceRes = attendanceDeferred.await()

            when (studentsRes) {
                is ApiResult.Success -> {
                    val active = studentsRes.data.students.filter { it.status == StudentStatus.ACTIVE }
                    val existing = (attendanceRes as? ApiResult.Success)?.data.orEmpty()
                    val existingMap = existing.associate { it.studentId to it.status }
                    val mergedMap = active.associate { student ->
                        student.studentId to (existingMap[student.studentId] ?: AttendanceStatus.PRESENT)
                    }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            students = active,
                            existingEntries = existing,
                            statusByStudentId = mergedMap,
                            errorMessage = (attendanceRes as? ApiResult.Error)
                                ?.takeIf { err -> err.statusCode !in listOf(404, 501) }
                                ?.message
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = studentsRes.message)
                    }
                }
            }
        }
    }

    fun submitAttendance() {
        if (!permissions.canRecordAttendance) {
            _uiState.update { it.copy(errorMessage = "Only Admin, Master, or Coach accounts can record attendance.") }
            return
        }
        val state = _uiState.value
        if (state.students.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "No active students loaded to record attendance.") }
            return
        }
        val req = RecordAttendanceRequest(
            date = state.selectedDate.trim(),
            ethiopianDate = state.ethiopianDateLabel,
            sessionName = state.sessionName.trim().ifBlank { "Taekwondo Class" },
            records = state.students.map { student ->
                AttendanceMarkItem(
                    studentId = student.studentId,
                    status = state.statusByStudentId[student.studentId] ?: AttendanceStatus.PRESENT
                )
            }
        )
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = repository.recordAdminAttendance(req)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            successMessage = "Saved attendance for ${req.records.size} active student(s) on ${req.date}."
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = if (res.statusCode in listOf(404, 405, 501)) {
                                "Attendance endpoint (/admin/attendance) is not yet deployed on the production Worker."
                            } else {
                                res.message
                            }
                        )
                    }
                }
            }
        }
    }

    class Factory(
        private val repository: AcademyRepository,
        private val permissions: RolePermissions
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AdminAttendanceViewModel(repository, permissions) as T
        }
    }
}

// ---------------------------------------------------------------------------
// 2. Belt Progression Management
// ---------------------------------------------------------------------------
data class AdminBeltManagementUiState(
    val isLoading: Boolean = true,
    val updatingStudentId: String? = null,
    val students: List<Student> = emptyList(),
    val analytics: AcademyAnalyticsSummary = AcademyAnalyticsSummary.fromStudents(emptyList()),
    val searchQuery: String = "",
    val errorMessage: String? = null,
    val successMessage: String? = null
)

class AdminBeltManagementViewModel(
    private val repository: AcademyRepository,
    private val permissions: RolePermissions
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminBeltManagementUiState())
    val uiState: StateFlow<AdminBeltManagementUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun load() {
        if (!permissions.canManageBelts) {
            _uiState.update {
                it.copy(isLoading = false, errorMessage = "Only Admin or Master Head Coach can manage belt progressions.")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val res = repository.getStudents(page = 1, limit = 100)) {
                is ApiResult.Success -> {
                    val list = res.data.students
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            students = list,
                            analytics = AcademyAnalyticsSummary.fromStudents(list),
                            errorMessage = null
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun promoteBelt(student: Student, targetBelt: String) {
        if (!permissions.canManageBelts) {
            _uiState.update { it.copy(errorMessage = "Only Admin or Master Head Coach can promote student belts.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(updatingStudentId = student.studentId, errorMessage = null, successMessage = null) }
            val req = UpdateStudentRequest(
                fullName = student.fullName,
                phone = student.phone,
                dateOfBirth = student.dateOfBirth,
                gender = student.gender,
                belt = targetBelt,
                status = student.status,
                emergencyContact = student.emergencyContact,
                emergencyPhone = student.emergencyPhone,
                notes = student.notes,
                weightKg = student.weightKg
            )
            when (val res = repository.updateStudent(student.studentId, req)) {
                is ApiResult.Success -> {
                    _uiState.update { current ->
                        val updatedList = current.students.map { s ->
                            if (s.studentId == student.studentId) {
                                s.copy(belt = targetBelt, updatedAt = res.data.updatedAt.ifBlank { s.updatedAt })
                            } else s
                        }
                        current.copy(
                            updatingStudentId = null,
                            students = updatedList,
                            analytics = AcademyAnalyticsSummary.fromStudents(updatedList),
                            successMessage = "Promoted ${student.fullName} to $targetBelt."
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(updatingStudentId = null, errorMessage = res.message)
                    }
                }
            }
        }
    }

    class Factory(
        private val repository: AcademyRepository,
        private val permissions: RolePermissions
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AdminBeltManagementViewModel(repository, permissions) as T
        }
    }
}

// ---------------------------------------------------------------------------
// 3. Coach & Staff Management
// ---------------------------------------------------------------------------
data class AdminStaffUiState(
    val isLoading: Boolean = true,
    val isSubmitting: Boolean = false,
    val staff: List<StaffMemberRecord> = emptyList(),
    val showCreateDialog: Boolean = false,
    val nameInput: String = "",
    val emailInput: String = "",
    val phoneInput: String = "",
    val passwordInput: String = "",
    val specializationInput: String = "",
    val selectedRole: AcademyRole = AcademyRole.COACH,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

class AdminStaffManagementViewModel(
    private val repository: AcademyRepository,
    private val permissions: RolePermissions
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminStaffUiState())
    val uiState: StateFlow<AdminStaffUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        if (!permissions.canManageStaff) {
            _uiState.update { it.copy(isLoading = false, errorMessage = "Staff management requires Admin privileges.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val res = repository.getStaffMembers()) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, staff = res.data) }
                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = if (res.statusCode in listOf(404, 501)) {
                            "Staff endpoint (/admin/staff) is not yet deployed on the production Worker."
                        } else res.message
                    )
                }
            }
        }
    }

    fun openCreateDialog() = _uiState.update { it.copy(showCreateDialog = true, errorMessage = null) }
    fun dismissCreateDialog() = _uiState.update { it.copy(showCreateDialog = false) }
    fun onNameChange(v: String) = _uiState.update { it.copy(nameInput = v) }
    fun onEmailChange(v: String) = _uiState.update { it.copy(emailInput = v) }
    fun onPhoneChange(v: String) = _uiState.update { it.copy(phoneInput = v) }
    fun onPasswordChange(v: String) = _uiState.update { it.copy(passwordInput = v) }
    fun onSpecializationChange(v: String) = _uiState.update { it.copy(specializationInput = v) }
    fun onRoleSelect(role: AcademyRole) = _uiState.update { it.copy(selectedRole = role) }

    fun createStaff() {
        if (!permissions.canManageStaff) {
            _uiState.update { it.copy(errorMessage = "Staff management requires Admin privileges.") }
            return
        }
        val s = _uiState.value
        if (s.nameInput.trim().length < 2 || !s.emailInput.contains("@")) {
            _uiState.update { it.copy(errorMessage = "Enter a valid staff name and email address.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            val req = StaffMemberRequest(
                name = s.nameInput.trim(),
                email = s.emailInput.trim(),
                phone = s.phoneInput.trim(),
                password = s.passwordInput.trim(),
                role = s.selectedRole,
                specialization = s.specializationInput.trim()
            )
            when (val res = repository.createStaffMember(req)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            showCreateDialog = false,
                            staff = listOf(res.data) + it.staff,
                            nameInput = "",
                            emailInput = "",
                            phoneInput = "",
                            passwordInput = "",
                            specializationInput = "",
                            successMessage = "Added ${res.data.name} (${res.data.role.displayLabel})."
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = if (res.statusCode in listOf(404, 405, 501)) {
                                "Staff creation endpoint (/admin/staff) is not yet deployed on the production Worker."
                            } else res.message
                        )
                    }
                }
            }
        }
    }

    fun toggleStaffActive(member: StaffMemberRecord) {
        if (!permissions.canManageStaff) {
            _uiState.update { it.copy(errorMessage = "Staff management requires Admin privileges.") }
            return
        }
        viewModelScope.launch {
            val req = StaffMemberRequest(
                name = member.name,
                email = member.email,
                phone = member.phone,
                role = member.role,
                specialization = member.specialization,
                isActive = !member.isActive
            )
            when (val res = repository.updateStaffMember(member.id, req)) {
                is ApiResult.Success -> {
                    _uiState.update { current ->
                        current.copy(
                            staff = current.staff.map { if (it.id == member.id) res.data else it },
                            successMessage = "${member.name} updated."
                        )
                    }
                }
                is ApiResult.Error -> _uiState.update { it.copy(errorMessage = res.message) }
            }
        }
    }

    class Factory(
        private val repository: AcademyRepository,
        private val permissions: RolePermissions
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AdminStaffManagementViewModel(repository, permissions) as T
        }
    }
}

// ---------------------------------------------------------------------------
// 4. Training Schedule Management
// ---------------------------------------------------------------------------
data class AdminScheduleUiState(
    val isLoading: Boolean = true,
    val isSubmitting: Boolean = false,
    val canManageSchedule: Boolean = true,
    val schedules: List<TrainingScheduleItem> = emptyList(),
    val dayInput: String = "Mon / Wed / Fri",
    val timeInput: String = "17:00 - 18:30",
    val groupInput: String = "",
    val coachInput: String = "",
    val locationInput: String = "Main Dojang",
    val errorMessage: String? = null,
    val successMessage: String? = null
)

class AdminScheduleManagementViewModel(
    private val repository: AcademyRepository,
    private val permissions: RolePermissions
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AdminScheduleUiState(canManageSchedule = permissions.canManageSchedule)
    )
    val uiState: StateFlow<AdminScheduleUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun onDayChange(v: String) = _uiState.update { it.copy(dayInput = v) }
    fun onTimeChange(v: String) = _uiState.update { it.copy(timeInput = v) }
    fun onGroupChange(v: String) = _uiState.update { it.copy(groupInput = v) }
    fun onCoachChange(v: String) = _uiState.update { it.copy(coachInput = v) }
    fun onLocationChange(v: String) = _uiState.update { it.copy(locationInput = v) }

    fun load() {
        if (!permissions.canManageSchedule && !permissions.canRecordAttendance) {
            _uiState.update {
                it.copy(isLoading = false, errorMessage = "Only Admin, Master, or Coach accounts can view the training schedule.")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val res = repository.getAdminSchedule()) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, schedules = res.data) }
                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = if (res.statusCode in listOf(404, 501)) {
                            "Schedule endpoint (/admin/schedule) is not yet deployed on the production Worker."
                        } else res.message
                    )
                }
            }
        }
    }

    fun addSession() {
        if (!permissions.canManageSchedule) {
            _uiState.update { it.copy(errorMessage = "Only Admin or Master Head Coach can edit the training schedule.") }
            return
        }
        val s = _uiState.value
        if (s.dayInput.isBlank() || s.timeInput.isBlank() || s.groupInput.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Day, time range, and training group are required.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            val req = TrainingScheduleRequest(
                dayOfWeek = s.dayInput.trim(),
                timeRange = s.timeInput.trim(),
                groupName = s.groupInput.trim(),
                coach = s.coachInput.trim(),
                location = s.locationInput.trim().ifBlank { "Main Dojang" }
            )
            when (val res = repository.createAdminScheduleItem(req)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            schedules = listOf(res.data) + it.schedules,
                            groupInput = "",
                            coachInput = "",
                            successMessage = "Added session for ${res.data.groupName}."
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = if (res.statusCode in listOf(404, 405, 501)) {
                                "Schedule endpoint (/admin/schedule) is not yet deployed on the production Worker."
                            } else res.message
                        )
                    }
                }
            }
        }
    }

    fun deleteSession(scheduleId: String) {
        if (!permissions.canManageSchedule) {
            _uiState.update { it.copy(errorMessage = "Only Admin or Master Head Coach can delete schedule sessions.") }
            return
        }
        viewModelScope.launch {
            when (val res = repository.deleteAdminScheduleItem(scheduleId)) {
                is ApiResult.Success -> {
                    _uiState.update { current ->
                        current.copy(
                            schedules = current.schedules.filterNot { it.id == scheduleId },
                            successMessage = "Removed schedule session."
                        )
                    }
                }
                is ApiResult.Error -> _uiState.update { it.copy(errorMessage = res.message) }
            }
        }
    }

    class Factory(
        private val repository: AcademyRepository,
        private val permissions: RolePermissions
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AdminScheduleManagementViewModel(repository, permissions) as T
        }
    }
}

// ---------------------------------------------------------------------------
// 5. Reports, Analytics & Audit Trail
// ---------------------------------------------------------------------------
data class AdminReportsUiState(
    val isLoading: Boolean = true,
    val analytics: AcademyAnalyticsSummary = AcademyAnalyticsSummary.fromStudents(emptyList()),
    val feeSettings: FeeSettings? = null,
    val duplicateLogs: List<DuplicatePaymentAuditEntry> = emptyList(),
    val auditLogs: List<AuditLogEntry> = emptyList(),
    val errorMessage: String? = null
)

class AdminReportsAnalyticsViewModel(
    private val repository: AcademyRepository,
    private val permissions: RolePermissions
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminReportsUiState())
    val uiState: StateFlow<AdminReportsUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        if (!permissions.canViewReports) {
            _uiState.update {
                it.copy(isLoading = false, errorMessage = "Access denied. Reports require Admin, Master, or Accountant access.")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val studentsDeferred = async { repository.getStudents(page = 1, limit = 100) }
            val feesDeferred = async { repository.getFeeSettings() }
            val dupDeferred = if (permissions.canReviewPayments) async { repository.getDuplicatePaymentAuditLogs() } else null
            val auditDeferred = if (permissions.canViewAuditTrail) async { repository.getAdminAuditLogs() } else null

            val studentsRes = studentsDeferred.await()
            val feesRes = feesDeferred.await()
            val dupRes = dupDeferred?.await()
            val auditRes = auditDeferred?.await()

            when (studentsRes) {
                is ApiResult.Success -> {
                    val students = studentsRes.data.students
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            analytics = AcademyAnalyticsSummary.fromStudents(students),
                            feeSettings = (feesRes as? ApiResult.Success)?.data,
                            duplicateLogs = (dupRes as? ApiResult.Success)?.data.orEmpty(),
                            auditLogs = (auditRes as? ApiResult.Success)?.data.orEmpty(),
                            errorMessage = null
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = studentsRes.message) }
                }
            }
        }
    }

    class Factory(
        private val repository: AcademyRepository,
        private val permissions: RolePermissions
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AdminReportsAnalyticsViewModel(repository, permissions) as T
        }
    }
}
