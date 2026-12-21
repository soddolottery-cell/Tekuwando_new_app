package com.example.ui.screens.admin.payments

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.network.AcademyRole
import com.example.core.network.ApiResult
import com.example.core.network.DuplicatePaymentAuditEntry
import com.example.core.network.EvidenceContent
import com.example.core.network.PaymentSubmission
import com.example.core.network.RolePermissions
import com.example.core.network.SubmissionStatus
import com.example.data.AcademyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PaymentReviewFilter(val label: String) {
    PENDING("Pending"),
    APPROVED("Approved"),
    REJECTED("Rejected"),
    THIRD_PARTY("Third-Party"),
    ALL("All")
}

data class AdminPaymentReviewUiState(
    val isLoading: Boolean = true,
    val isSubmitting: Boolean = false,
    val canReviewPayments: Boolean = false,
    val filter: PaymentReviewFilter = PaymentReviewFilter.PENDING,
    val searchQuery: String = "",
    val submissions: List<PaymentSubmission> = emptyList(),
    val viewingSubmission: PaymentSubmission? = null,
    val isLoadingEvidence: Boolean = false,
    val evidenceContent: EvidenceContent? = null,
    val evidenceError: String? = null,
    val showAuditDialog: Boolean = false,
    val isLoadingAuditLogs: Boolean = false,
    val duplicateAuditLogs: List<DuplicatePaymentAuditEntry> = emptyList(),
    val errorMessage: String? = null,
    val successMessage: String? = null
) {
    val filteredSubmissions: List<PaymentSubmission>
        get() {
            val statusFiltered = when (filter) {
                PaymentReviewFilter.PENDING -> submissions.filter { it.status == SubmissionStatus.PENDING }
                PaymentReviewFilter.APPROVED -> submissions.filter { it.status == SubmissionStatus.APPROVED }
                PaymentReviewFilter.REJECTED -> submissions.filter { it.status == SubmissionStatus.REJECTED }
                PaymentReviewFilter.THIRD_PARTY -> submissions.filter { it.isThirdPartyPayment }
                PaymentReviewFilter.ALL -> submissions
            }
            val query = searchQuery.trim().lowercase()
            return if (query.isBlank()) {
                statusFiltered
            } else {
                statusFiltered.filter {
                    it.studentName.lowercase().contains(query) ||
                        it.studentId.lowercase().contains(query) ||
                        it.beneficiaryName.lowercase().contains(query) ||
                        it.beneficiaryStudentId.lowercase().contains(query) ||
                        it.payerName.lowercase().contains(query) ||
                        it.payerStudentId.lowercase().contains(query) ||
                        it.bankReference.lowercase().contains(query) ||
                        it.billingPeriodLabel.lowercase().contains(query)
                }
            }
        }
}

class AdminPaymentReviewViewModel(
    private val repository: AcademyRepository,
    private val permissions: RolePermissions = RolePermissions.forRole(AcademyRole.ADMIN)
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AdminPaymentReviewUiState(
            isLoading = permissions.canReviewPayments,
            canReviewPayments = permissions.canReviewPayments
        )
    )
    val uiState: StateFlow<AdminPaymentReviewUiState> = _uiState.asStateFlow()

    init {
        if (permissions.canReviewPayments) {
            loadSubmissions()
        }
    }

    fun loadSubmissions() {
        if (!permissions.canReviewPayments) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = "Access denied. Only ADMIN accounts can review payment submissions."
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val res = repository.getPaymentSubmissions()) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            submissions = res.data,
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

    fun openDuplicateAuditDialog() {
        if (!permissions.canReviewPayments) return
        _uiState.update { it.copy(showAuditDialog = true, isLoadingAuditLogs = true) }
        viewModelScope.launch {
            when (val res = repository.getDuplicatePaymentAuditLogs()) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(isLoadingAuditLogs = false, duplicateAuditLogs = res.data)
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoadingAuditLogs = false,
                            errorMessage = if (res.statusCode in listOf(404, 501)) null else res.message
                        )
                    }
                }
            }
        }
    }

    fun dismissDuplicateAuditDialog() {
        _uiState.update { it.copy(showAuditDialog = false) }
    }

    fun onFilterChange(filter: PaymentReviewFilter) {
        _uiState.update { it.copy(filter = filter) }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun openReceiptViewer(submission: PaymentSubmission) {
        if (!permissions.canReviewPayments) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    viewingSubmission = submission,
                    isLoadingEvidence = true,
                    evidenceContent = null,
                    evidenceError = null
                )
            }
            when (val res = repository.getPaymentSubmissionEvidence(submission.id)) {
                is ApiResult.Success -> {
                    val content = res.data
                    val merged = if (content.imageUrl.isNullOrBlank() &&
                        content.rawBytes == null &&
                        submission.evidenceUrl.isNotBlank()
                    ) {
                        content.copy(imageUrl = submission.evidenceUrl)
                    } else {
                        content
                    }
                    _uiState.update {
                        it.copy(
                            isLoadingEvidence = false,
                            evidenceContent = merged,
                            evidenceError = null
                        )
                    }
                }
                is ApiResult.Error -> {
                    if (submission.evidenceUrl.isNotBlank()) {
                        _uiState.update {
                            it.copy(
                                isLoadingEvidence = false,
                                evidenceContent = EvidenceContent(
                                    submissionId = submission.id,
                                    imageUrl = submission.evidenceUrl,
                                    mimeType = submission.mimeType.ifBlank { "image/jpeg" },
                                    fileName = submission.fileName.ifBlank { "receipt_${submission.id}" }
                                ),
                                evidenceError = null
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isLoadingEvidence = false,
                                evidenceError = res.message
                            )
                        }
                    }
                }
            }
        }
    }

    fun closeReceiptViewer() {
        _uiState.update {
            it.copy(
                viewingSubmission = null,
                isLoadingEvidence = false,
                evidenceContent = null,
                evidenceError = null
            )
        }
    }

    fun decidePayment(submissionId: String, approved: Boolean, reason: String) {
        if (_uiState.value.isSubmitting) return
        if (!permissions.canReviewPayments) {
            _uiState.update {
                it.copy(errorMessage = "Access denied. Only ADMIN accounts can decide payment submissions.")
            }
            return
        }
        val cleanId = submissionId.trim()
        if (cleanId.isBlank()) {
            _uiState.update {
                it.copy(errorMessage = "Missing payment submission ID. Refresh the queue and try again.")
            }
            return
        }
        _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
        viewModelScope.launch {
            when (val res = repository.decidePaymentSubmission(cleanId, approved, reason)) {
                is ApiResult.Success -> {
                    val decidedStatus = if (approved) SubmissionStatus.APPROVED else SubmissionStatus.REJECTED
                    val updated = res.data
                    val refreshed = (repository.getPaymentSubmissions() as? ApiResult.Success)?.data
                    val label = if (approved) "approved" else "rejected"
                    _uiState.update { current ->
                        val nextList = refreshed ?: current.submissions.map { existing ->
                            if (existing.id == cleanId) {
                                existing.copy(
                                    status = decidedStatus,
                                    rejectionReason = updated.rejectionReason.ifBlank { reason.trim().ifBlank { existing.rejectionReason } },
                                    reviewedAt = updated.reviewedAt.ifBlank { existing.reviewedAt },
                                    reviewedBy = updated.reviewedBy.ifBlank { existing.reviewedBy }
                                )
                            } else {
                                existing
                            }
                        }
                        current.copy(
                            isSubmitting = false,
                            submissions = nextList,
                            viewingSubmission = null,
                            evidenceContent = null,
                            errorMessage = null,
                            successMessage = "Payment submission $label."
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
            return AdminPaymentReviewViewModel(repository, permissions) as T
        }
    }
}
