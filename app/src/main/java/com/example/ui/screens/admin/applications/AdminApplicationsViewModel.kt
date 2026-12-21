package com.example.ui.screens.admin.applications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.network.AcademyRole
import com.example.core.network.ApiResult
import com.example.core.network.RolePermissions
import com.example.core.network.StudentApplication
import com.example.core.network.SubmissionStatus
import com.example.data.AcademyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ApplicationFilter(val label: String) {
    PENDING("Pending"),
    APPROVED("Approved"),
    REJECTED("Rejected"),
    ALL("All")
}

data class AdminApplicationsUiState(
    val isLoading: Boolean = true,
    val isSubmitting: Boolean = false,
    val canReviewApplications: Boolean = false,
    val filter: ApplicationFilter = ApplicationFilter.PENDING,
    val searchQuery: String = "",
    val applications: List<StudentApplication> = emptyList(),
    val errorMessage: String? = null,
    val successMessage: String? = null
) {
    val filteredApplications: List<StudentApplication>
        get() {
            val statusFiltered = when (filter) {
                ApplicationFilter.PENDING -> applications.filter { it.status == SubmissionStatus.PENDING }
                ApplicationFilter.APPROVED -> applications.filter { it.status == SubmissionStatus.APPROVED }
                ApplicationFilter.REJECTED -> applications.filter { it.status == SubmissionStatus.REJECTED }
                ApplicationFilter.ALL -> applications
            }
            val query = searchQuery.trim().lowercase()
            return if (query.isBlank()) {
                statusFiltered
            } else {
                statusFiltered.filter {
                    it.fullName.lowercase().contains(query) ||
                        it.phone.lowercase().contains(query) ||
                        it.id.lowercase().contains(query)
                }
            }
        }
}

class AdminApplicationsViewModel(
    private val repository: AcademyRepository,
    private val permissions: RolePermissions = RolePermissions.forRole(AcademyRole.ADMIN)
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AdminApplicationsUiState(
            isLoading = permissions.canReviewApplications,
            canReviewApplications = permissions.canReviewApplications
        )
    )
    val uiState: StateFlow<AdminApplicationsUiState> = _uiState.asStateFlow()

    init {
        if (permissions.canReviewApplications) {
            loadApplications()
        }
    }

    fun loadApplications() {
        if (!permissions.canReviewApplications) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = "Access denied. Only ADMIN accounts can review student applications."
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val res = repository.getStudentApplications()) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            applications = res.data,
                            errorMessage = null
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = res.message
                        )
                    }
                }
            }
        }
    }

    fun onFilterChange(filter: ApplicationFilter) {
        _uiState.update { it.copy(filter = filter) }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun clearBanners() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }

    fun approveApplication(applicationId: String) {
        if (!permissions.canReviewApplications) {
            _uiState.update {
                it.copy(errorMessage = "Access denied. Only ADMIN accounts can approve applications.")
            }
            return
        }
        if (_uiState.value.isSubmitting) return
        val existing = _uiState.value.applications.firstOrNull { it.id == applicationId }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = repository.approveStudentApplication(applicationId)) {
                is ApiResult.Success -> {
                    val parsed = res.data
                    val resolved = parsed.copy(
                        id = parsed.id.ifBlank { applicationId },
                        fullName = if (parsed.fullName == "Applicant" && existing != null) existing.fullName else parsed.fullName,
                        phone = parsed.phone.ifBlank { existing?.phone.orEmpty() },
                        status = if (parsed.status == SubmissionStatus.PENDING) SubmissionStatus.APPROVED else parsed.status
                    )
                    val refreshed = (repository.getStudentApplications() as? ApiResult.Success)?.data
                    _uiState.update { current ->
                        val nextList = refreshed ?: current.applications.map {
                            if (it.id == applicationId) resolved else it
                        }
                        current.copy(
                            isSubmitting = false,
                            applications = nextList,
                            successMessage = "Application for ${resolved.fullName} approved."
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = res.message
                        )
                    }
                }
            }
        }
    }

    fun rejectApplication(applicationId: String, reason: String) {
        if (!permissions.canReviewApplications) {
            _uiState.update {
                it.copy(errorMessage = "Access denied. Only ADMIN accounts can reject applications.")
            }
            return
        }
        if (_uiState.value.isSubmitting) return
        val existing = _uiState.value.applications.firstOrNull { it.id == applicationId }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = repository.rejectStudentApplication(applicationId, reason)) {
                is ApiResult.Success -> {
                    val parsed = res.data
                    val resolved = parsed.copy(
                        id = parsed.id.ifBlank { applicationId },
                        fullName = if (parsed.fullName == "Applicant" && existing != null) existing.fullName else parsed.fullName,
                        phone = parsed.phone.ifBlank { existing?.phone.orEmpty() },
                        status = if (parsed.status == SubmissionStatus.PENDING) SubmissionStatus.REJECTED else parsed.status,
                        rejectionReason = parsed.rejectionReason.ifBlank { reason.trim() }
                    )
                    val refreshed = (repository.getStudentApplications() as? ApiResult.Success)?.data
                    _uiState.update { current ->
                        val nextList = refreshed ?: current.applications.map {
                            if (it.id == applicationId) resolved else it
                        }
                        current.copy(
                            isSubmitting = false,
                            applications = nextList,
                            successMessage = "Application for ${resolved.fullName} rejected."
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = res.message
                        )
                    }
                }
            }
        }
    }

    class Factory(
        private val repository: AcademyRepository,
        private val permissions: RolePermissions = RolePermissions.forRole(AcademyRole.ADMIN)
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AdminApplicationsViewModel(repository, permissions) as T
        }
    }
}
