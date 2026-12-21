package com.example.ui.screens.admin.exams

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.network.AcademyRole
import com.example.core.network.AdminCreateNotificationRequest
import com.example.core.network.AdminExamAttemptSummary
import com.example.core.network.AdminExamDraft
import com.example.core.network.AdminExamMonitoringReport
import com.example.core.network.AdminQuestionDraft
import com.example.core.network.AnnouncementTimeUtils
import com.example.core.network.ApiResult
import com.example.core.network.ExamQuestion
import com.example.core.network.NotificationCategory
import com.example.core.network.OnlineExam
import com.example.core.network.QuestionType
import com.example.core.network.RolePermissions
import com.example.data.AcademyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AdminExamTab(val label: String) {
    EXAMS("Exams & Questions"),
    GRADING("Grading & Results"),
    NOTIFICATIONS("Send Alerts")
}

data class AdminExamsUiState(
    val canManageExams: Boolean = false,
    val selectedTab: AdminExamTab = AdminExamTab.EXAMS,
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val exams: List<OnlineExam> = emptyList(),
    val showArchived: Boolean = false,
    val selectedExamForGrading: OnlineExam? = null,
    val attempts: List<AdminExamAttemptSummary> = emptyList(),
    val monitoringReport: AdminExamMonitoringReport? = null,
    val isLoadingAttempts: Boolean = false,
    val attemptsError: String? = null,
    val editingExamQuestions: List<ExamQuestion> = emptyList(),
    val isLoadingQuestions: Boolean = false,
    val questionsError: String? = null,
    val notifCategory: NotificationCategory = NotificationCategory.GENERAL,
    val notifRecipientStudentId: String = "",
    val notifTitle: String = "",
    val notifMessage: String = "",
    val errorMessage: String? = null,
    val successMessage: String? = null
) {
    fun visibleExams(): List<OnlineExam> {
        return if (showArchived) exams else exams.filterNot { it.isArchived }
    }
}

class AdminExamsViewModel(
    private val repository: AcademyRepository,
    private val permissions: RolePermissions = RolePermissions.forRole(AcademyRole.ADMIN)
) : ViewModel() {

    private val isAdmin: Boolean = permissions.canManageExams

    private val _uiState = MutableStateFlow(
        AdminExamsUiState(
            canManageExams = isAdmin,
            isLoading = isAdmin
        )
    )
    val uiState: StateFlow<AdminExamsUiState> = _uiState.asStateFlow()

    init {
        if (isAdmin) {
            loadExams()
        }
    }

    fun selectTab(tab: AdminExamTab) {
        _uiState.update { it.copy(selectedTab = tab, errorMessage = null, successMessage = null) }
    }

    fun toggleShowArchived(show: Boolean) {
        _uiState.update { it.copy(showArchived = show) }
    }

    fun loadExams() {
        if (!isAdmin) {
            _uiState.update {
                it.copy(isLoading = false, errorMessage = "Access denied. Only Admin or Master accounts can manage exams.")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val res = repository.getAdminExams()) {
                is ApiResult.Success -> {
                    val selected = _uiState.value.selectedExamForGrading
                        ?.let { prev -> res.data.find { it.id == prev.id } }
                        ?: res.data.firstOrNull { !it.isArchived }
                        ?: res.data.firstOrNull()
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            exams = res.data,
                            selectedExamForGrading = selected,
                            errorMessage = null
                        )
                    }
                    if (selected != null) {
                        loadAttempts(selected.id)
                    }
                }
                is ApiResult.Error -> {
                    val friendly = when (res.statusCode) {
                        404, 501 -> "The admin examination endpoint returned HTTP ${res.statusCode}. Verify backend exam routes are deployed or retry."
                        else -> res.message
                    }
                    _uiState.update { it.copy(isLoading = false, errorMessage = friendly) }
                }
            }
        }
    }

    fun createExam(draft: AdminExamDraft, onCreated: () -> Unit = {}) {
        if (!isAdmin || _uiState.value.isSubmitting) return
        if (draft.title.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Enter an examination title.") }
            return
        }
        if (draft.durationMinutes <= 0 || draft.totalMarks <= 0 || draft.passingMarks < 0 || draft.passingMarks > draft.totalMarks) {
            _uiState.update { it.copy(errorMessage = "Check duration, total marks, and passing marks.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = repository.createAdminExam(draft)) {
                is ApiResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            isSubmitting = false,
                            exams = listOf(res.data) + state.exams.filterNot { it.id == res.data.id },
                            selectedExamForGrading = state.selectedExamForGrading ?: res.data,
                            successMessage = "Examination '${res.data.title}' created."
                        )
                    }
                    onCreated()
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun updateExam(examId: String, draft: AdminExamDraft, onUpdated: () -> Unit = {}) {
        if (!isAdmin || _uiState.value.isSubmitting) return
        if (draft.title.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Enter an examination title.") }
            return
        }
        if (draft.durationMinutes <= 0 || draft.totalMarks <= 0 || draft.passingMarks < 0 || draft.passingMarks > draft.totalMarks) {
            _uiState.update { it.copy(errorMessage = "Check duration, total marks, and passing marks.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = repository.updateAdminExam(examId, draft)) {
                is ApiResult.Success -> {
                    _uiState.update { state ->
                        val updatedExam = res.data
                        state.copy(
                            isSubmitting = false,
                            exams = state.exams.map { if (it.id == examId) updatedExam else it },
                            selectedExamForGrading = if (state.selectedExamForGrading?.id == examId) {
                                updatedExam
                            } else {
                                state.selectedExamForGrading
                            },
                            successMessage = "Examination '${updatedExam.title}' updated."
                        )
                    }
                    onUpdated()
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun deleteExam(examId: String, onDeleted: () -> Unit = {}) {
        if (!isAdmin || _uiState.value.isSubmitting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = repository.deleteAdminExam(examId)) {
                is ApiResult.Success -> {
                    _uiState.update { state ->
                        val remaining = state.exams.filterNot { it.id == examId }
                        val nextSelected = if (state.selectedExamForGrading?.id == examId) {
                            remaining.firstOrNull { !it.isArchived } ?: remaining.firstOrNull()
                        } else {
                            state.selectedExamForGrading
                        }
                        state.copy(
                            isSubmitting = false,
                            exams = remaining,
                            selectedExamForGrading = nextSelected,
                            successMessage = "Examination deleted."
                        )
                    }
                    onDeleted()
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun archiveExam(examId: String, onArchived: () -> Unit = {}) {
        if (!isAdmin || _uiState.value.isSubmitting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = repository.archiveAdminExam(examId)) {
                is ApiResult.Success -> {
                    _uiState.update { state ->
                        val updated = state.exams.map { exam ->
                            if (exam.id == examId) exam.copy(isArchived = true, isClosed = true) else exam
                        }
                        state.copy(
                            isSubmitting = false,
                            exams = updated,
                            successMessage = "Examination archived."
                        )
                    }
                    onArchived()
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun toggleOpenCloseExam(exam: OnlineExam) {
        if (!isAdmin || _uiState.value.isSubmitting) return
        val nextClosed = !exam.isClosed
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = repository.setAdminExamClosed(exam.id, nextClosed)) {
                is ApiResult.Success -> {
                    _uiState.update { state ->
                        val updatedExams = state.exams.map { existing ->
                            if (existing.id == exam.id) {
                                existing.copy(isClosed = nextClosed)
                            } else existing
                        }
                        val nextGrading = if (state.selectedExamForGrading?.id == exam.id) {
                            state.selectedExamForGrading.copy(isClosed = nextClosed)
                        } else {
                            state.selectedExamForGrading
                        }
                        state.copy(
                            isSubmitting = false,
                            exams = updatedExams,
                            selectedExamForGrading = nextGrading,
                            successMessage = if (nextClosed) "'${exam.title}' closed to new submissions." else "'${exam.title}' reopened."
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun loadExamQuestions(examId: String) {
        if (!isAdmin) return
        val preloaded = _uiState.value.exams.find { it.id == examId }?.inlineQuestions.orEmpty()
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingQuestions = true,
                    editingExamQuestions = preloaded,
                    questionsError = null,
                    errorMessage = null
                )
            }
            when (val res = repository.getAdminExamQuestions(examId)) {
                is ApiResult.Success -> {
                    val sorted = res.data.sortedBy { q -> q.orderIndex }
                    _uiState.update {
                        it.copy(
                            isLoadingQuestions = false,
                            editingExamQuestions = sorted.ifEmpty { preloaded },
                            questionsError = null
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoadingQuestions = false,
                            questionsError = res.message,
                            errorMessage = res.message
                        )
                    }
                }
            }
        }
    }

    fun deleteExamQuestion(examId: String, questionId: String) {
        if (!isAdmin || _uiState.value.isSubmitting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, questionsError = null, errorMessage = null, successMessage = null) }
            when (val res = repository.deleteAdminExamQuestion(examId, questionId)) {
                is ApiResult.Success -> {
                    _uiState.update { state ->
                        val nextQuestions = state.editingExamQuestions.filterNot { it.id == questionId }
                        state.copy(
                            isSubmitting = false,
                            editingExamQuestions = nextQuestions,
                            exams = state.exams.map { exam ->
                                if (exam.id == examId) {
                                    exam.copy(totalQuestions = (exam.totalQuestions - 1).coerceAtLeast(nextQuestions.size))
                                } else exam
                            },
                            successMessage = "Question removed from examination."
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            questionsError = res.message,
                            errorMessage = res.message
                        )
                    }
                }
            }
        }
    }

    private fun buildValidatedQuestionDraft(
        questionText: String,
        type: QuestionType,
        optionsRaw: String,
        correctAnswer: String,
        marks: Int,
        orderIndex: Int
    ): Pair<AdminQuestionDraft?, String?> {
        if (questionText.isBlank()) {
            return null to "Enter the question prompt."
        }
        val parsedOptions = when (type) {
            QuestionType.TRUE_FALSE -> listOf("True", "False")
            QuestionType.MCQ -> optionsRaw.split("\n", ",").map { it.trim() }.filter { it.isNotBlank() }
            QuestionType.SHORT_ANSWER -> emptyList()
        }
        if (type == QuestionType.MCQ && parsedOptions.size < 2) {
            return null to "Provide at least 2 answer options for Multiple Choice."
        }
        if (type == QuestionType.MCQ && parsedOptions.size > 6) {
            return null to "Provide 2 to 6 answer options for Multiple Choice."
        }
        val trimmedCorrect = correctAnswer.trim()
        if (trimmedCorrect.isBlank()) {
            return null to "Specify the expected correct answer for server grading."
        }
        val normalizedCorrectAnswer = when (type) {
            QuestionType.MCQ -> {
                parsedOptions.firstOrNull { it.equals(trimmedCorrect, ignoreCase = true) }
                    ?: return null to "Correct answer must match one of the provided options."
            }
            QuestionType.TRUE_FALSE -> {
                when {
                    trimmedCorrect.equals("true", ignoreCase = true) -> "True"
                    trimmedCorrect.equals("false", ignoreCase = true) -> "False"
                    else -> return null to "Correct answer must be True or False."
                }
            }
            QuestionType.SHORT_ANSWER -> trimmedCorrect
        }
        return AdminQuestionDraft(
            questionText = questionText.trim(),
            type = type,
            options = parsedOptions,
            correctAnswer = normalizedCorrectAnswer,
            marks = marks.coerceAtLeast(1),
            orderIndex = orderIndex
        ) to null
    }

    fun addQuestion(
        examId: String,
        questionText: String,
        type: QuestionType,
        optionsRaw: String,
        correctAnswer: String,
        marks: Int,
        onAdded: () -> Unit = {}
    ) {
        if (!isAdmin || _uiState.value.isSubmitting) return
        val order = (_uiState.value.exams.find { it.id == examId }?.totalQuestions ?: 0) + 1
        val (draft, validationErr) = buildValidatedQuestionDraft(
            questionText = questionText,
            type = type,
            optionsRaw = optionsRaw,
            correctAnswer = correctAnswer,
            marks = marks,
            orderIndex = order
        )
        if (draft == null) {
            _uiState.update { it.copy(errorMessage = validationErr, questionsError = validationErr) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, questionsError = null, successMessage = null) }
            when (val res = repository.addAdminExamQuestion(examId, draft)) {
                is ApiResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            isSubmitting = false,
                            exams = state.exams.map {
                                if (it.id == examId) it.copy(totalQuestions = it.totalQuestions + 1) else it
                            },
                            successMessage = "Question added to examination."
                        )
                    }
                    loadExamQuestions(examId)
                    onAdded()
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            questionsError = res.message,
                            errorMessage = res.message
                        )
                    }
                }
            }
        }
    }

    fun updateQuestion(
        examId: String,
        questionId: String,
        questionText: String,
        type: QuestionType,
        optionsRaw: String,
        correctAnswer: String,
        marks: Int,
        orderIndex: Int = 1,
        onUpdated: () -> Unit = {}
    ) {
        if (!isAdmin || _uiState.value.isSubmitting) return
        val (draft, validationErr) = buildValidatedQuestionDraft(
            questionText = questionText,
            type = type,
            optionsRaw = optionsRaw,
            correctAnswer = correctAnswer,
            marks = marks,
            orderIndex = orderIndex
        )
        if (draft == null) {
            _uiState.update { it.copy(errorMessage = validationErr, questionsError = validationErr) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, questionsError = null, successMessage = null) }
            when (val res = repository.updateAdminExamQuestion(examId, questionId, draft)) {
                is ApiResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            isSubmitting = false,
                            editingExamQuestions = state.editingExamQuestions.map { existing ->
                                if (existing.id == questionId) res.data else existing
                            },
                            successMessage = "Question updated."
                        )
                    }
                    onUpdated()
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            questionsError = res.message,
                            errorMessage = res.message
                        )
                    }
                }
            }
        }
    }

    fun togglePublishExam(exam: OnlineExam) {
        if (!isAdmin || _uiState.value.isSubmitting) return
        val nextPublished = !exam.isPublished
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = repository.publishAdminExam(exam.id, nextPublished)) {
                is ApiResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            isSubmitting = false,
                            exams = state.exams.map { if (it.id == exam.id) it.copy(isPublished = nextPublished) else it },
                            successMessage = if (nextPublished) "'${exam.title}' published to students." else "'${exam.title}' unpublished."
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun selectExamForGrading(exam: OnlineExam) {
        _uiState.update { it.copy(selectedExamForGrading = exam, errorMessage = null, attemptsError = null) }
        loadAttempts(exam.id)
    }

    fun loadAttempts(examId: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingAttempts = true, attemptsError = null, errorMessage = null) }
            when (val res = repository.getAdminExamMonitoring(examId)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoadingAttempts = false,
                            attempts = res.data.first,
                            monitoringReport = res.data.second,
                            attemptsError = null
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoadingAttempts = false,
                            attemptsError = res.message,
                            errorMessage = res.message
                        )
                    }
                }
            }
        }
    }

    fun publishAllExamResults(examId: String) {
        if (!isAdmin || _uiState.value.isSubmitting) return
        val parentExam = _uiState.value.exams.find { it.id == examId } ?: _uiState.value.selectedExamForGrading
        if (parentExam != null && !parentExam.hasClosed()) {
            val closeDisplay = AnnouncementTimeUtils.formatDisplayTimestamp(parentExam.closeAt).ifBlank { parentExam.closeAt }
            _uiState.update {
                it.copy(
                    errorMessage = "Official results can only be published after the exam closes ($closeDisplay)."
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = repository.publishAllExamResults(examId)) {
                is ApiResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            isSubmitting = false,
                            attempts = state.attempts.map { attempt ->
                                if (attempt.status.equals("in_progress", ignoreCase = true)) attempt else attempt.copy(published = true)
                            },
                            successMessage = "Published official results for ${res.data.takeIf { it > 0 } ?: state.attempts.size} submission(s) and notified students."
                        )
                    }
                    loadAttempts(examId)
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun gradeAndPublishAttempt(attempt: AdminExamAttemptSummary, finalScoreInput: String, comments: String) {
        if (!isAdmin || _uiState.value.isSubmitting) return
        val parentExam = _uiState.value.exams.find { it.id == attempt.examId } ?: _uiState.value.selectedExamForGrading
        if (parentExam != null && !parentExam.hasClosed()) {
            val closeDisplay = AnnouncementTimeUtils.formatDisplayTimestamp(parentExam.closeAt).ifBlank { parentExam.closeAt }
            _uiState.update {
                it.copy(
                    errorMessage = "Official results can only be published after the exam closes ($closeDisplay)."
                )
            }
            return
        }
        val parsedScore = finalScoreInput.trim().takeIf { it.isNotBlank() }?.toDoubleOrNull()
        if (finalScoreInput.isNotBlank() && (parsedScore == null || parsedScore < 0.0)) {
            _uiState.update { it.copy(errorMessage = "Enter a valid numeric score.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = repository.gradeAndPublishExamAttempt(attempt.attemptId, parsedScore, comments, publish = true)) {
                is ApiResult.Success -> {
                    _uiState.update { state ->
                        val effectiveScore = parsedScore ?: attempt.finalScore ?: attempt.autoScore
                        val passed = effectiveScore?.let { it >= attempt.passingMarks }
                        val pct = effectiveScore?.let { (it / attempt.totalMarks.coerceAtLeast(1.0)) * 100.0 }
                        state.copy(
                            isSubmitting = false,
                            attempts = state.attempts.map { existing ->
                                if (existing.attemptId == attempt.attemptId) {
                                    existing.copy(
                                        finalScore = effectiveScore,
                                        passed = passed ?: existing.passed,
                                        percentage = pct ?: existing.percentage,
                                        examinerComments = comments.trim(),
                                        published = true
                                    )
                                } else existing
                            },
                            successMessage = "Result published for ${attempt.studentName}."
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun onNotifCategoryChange(category: NotificationCategory) {
        _uiState.update { it.copy(notifCategory = category, errorMessage = null) }
    }

    fun onNotifRecipientChange(value: String) {
        _uiState.update { it.copy(notifRecipientStudentId = value, errorMessage = null) }
    }

    fun onNotifTitleChange(value: String) {
        _uiState.update { it.copy(notifTitle = value, errorMessage = null) }
    }

    fun onNotifMessageChange(value: String) {
        _uiState.update { it.copy(notifMessage = value, errorMessage = null) }
    }

    fun sendNotification() {
        if (!isAdmin || _uiState.value.isSubmitting) return
        val s = _uiState.value
        if (s.notifTitle.isBlank() || s.notifMessage.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Enter notification title and message.") }
            return
        }
        val effectiveCat = if (s.notifCategory == NotificationCategory.ALL) NotificationCategory.GENERAL else s.notifCategory
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            val req = AdminCreateNotificationRequest(
                category = effectiveCat,
                title = s.notifTitle.trim(),
                message = s.notifMessage.trim(),
                recipientStudentId = s.notifRecipientStudentId.trim().takeIf { it.isNotBlank() }
            )
            when (val res = repository.createAdminNotification(req)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            notifTitle = "",
                            notifMessage = "",
                            notifRecipientStudentId = "",
                            successMessage = "Notification sent (${effectiveCat.label})."
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = res.message) }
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
            return AdminExamsViewModel(repository, permissions) as T
        }
    }
}
