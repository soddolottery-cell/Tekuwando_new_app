package com.example.ui.screens.student

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.auth.ExamDraftStorage
import com.example.core.network.AcademyRole
import com.example.core.network.AnnouncementTimeUtils
import com.example.core.network.ApiResult
import com.example.core.network.ExamAttemptSession
import com.example.core.network.ExamSubmissionReceipt
import com.example.core.network.OnlineExam
import com.example.core.network.OnlineExamStatus
import com.example.core.network.RolePermissions
import com.example.data.AcademyRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class StudentExamFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    UPCOMING("Upcoming"),
    COMPLETED("Completed")
}

data class StudentExamUiState(
    val isLoadingExams: Boolean = false,
    val exams: List<OnlineExam> = emptyList(),
    val rawExams: List<OnlineExam> = emptyList(),
    val selectedFilter: StudentExamFilter = StudentExamFilter.ALL,
    val previewExam: OnlineExam? = null,
    val examsError: String? = null,
    val isStartingExam: Boolean = false,
    val startingExamId: String? = null,
    val startError: String? = null,
    val activeSession: ExamAttemptSession? = null,
    val answers: Map<String, String> = emptyMap(),
    val currentQuestionIndex: Int = 0,
    val remainingSeconds: Long = 0L,
    val draftSavedLocally: Boolean = false,
    val hasPendingServerSync: Boolean = false,
    val serverSyncStatus: String = "",
    val showSubmitConfirmation: Boolean = false,
    val unansweredQuestionNumbers: List<Int> = emptyList(),
    val isSubmitting: Boolean = false,
    val submitError: String? = null,
    val submissionReceipt: ExamSubmissionReceipt? = null
) {
    fun answeredCount(): Int {
        val qs = activeSession?.questions.orEmpty()
        return qs.count { !answers[it.id].isNullOrBlank() }
    }

    fun totalQuestions(): Int = activeSession?.questions?.size ?: 0

    fun filteredExams(): List<OnlineExam> {
        return when (selectedFilter) {
            StudentExamFilter.ALL -> exams
            StudentExamFilter.ACTIVE -> exams.filter {
                val st = it.effectiveStatus()
                st == OnlineExamStatus.AVAILABLE || st == OnlineExamStatus.IN_PROGRESS
            }
            StudentExamFilter.UPCOMING -> exams.filter {
                it.effectiveStatus() == OnlineExamStatus.UPCOMING
            }
            StudentExamFilter.COMPLETED -> exams.filter {
                val st = it.effectiveStatus()
                st == OnlineExamStatus.SUBMITTED || st == OnlineExamStatus.CLOSED
            }
        }
    }
}

class StudentExamViewModel(
    private val repository: AcademyRepository,
    private val examDraftStorage: ExamDraftStorage,
    private val studentId: String,
    private val permissions: RolePermissions = RolePermissions.forRole(AcademyRole.STUDENT),
    initialStudentBelt: String = "",
    initialStudentGroup: String = "",
    private val elapsedRealtimeProvider: () -> Long = { SystemClock.elapsedRealtime() },
    private val onExamSubmitted: () -> Unit = {}
) : ViewModel() {

    private var studentBelt: String = initialStudentBelt
    private var studentGroup: String = initialStudentGroup

    private val _uiState = MutableStateFlow(StudentExamUiState())
    val uiState: StateFlow<StudentExamUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var autosaveJob: Job? = null
    private var attemptDeadlineElapsedMs: Long = 0L

    init {
        if (permissions.canViewOwnPortal) {
            loadExams()
        } else {
            _uiState.update {
                it.copy(examsError = "Examinations are restricted to authenticated student accounts.")
            }
        }
    }

    fun selectFilter(filter: StudentExamFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun openExamInstructions(exam: OnlineExam) {
        _uiState.update { it.copy(previewExam = exam, startError = null) }
    }

    fun dismissExamInstructions() {
        _uiState.update { it.copy(previewExam = null) }
    }

    fun updateStudentBelt(belt: String) {
        updateStudentContext(belt = belt, group = studentGroup)
    }

    fun updateStudentContext(belt: String, group: String = "") {
        val cleanBelt = belt.trim()
        val cleanGroup = group.trim()
        if (cleanBelt.equals(studentBelt, ignoreCase = true) &&
            cleanGroup.equals(studentGroup, ignoreCase = true)
        ) {
            return
        }
        studentBelt = cleanBelt
        studentGroup = cleanGroup
        _uiState.update { state ->
            val source = state.rawExams.ifEmpty { state.exams }
            state.copy(
                exams = source.filter { exam ->
                    !exam.isArchived && exam.isPublished &&
                        exam.isStudentEligible(studentId = studentId, studentBelt = studentBelt, studentGroup = studentGroup)
                }
            )
        }
    }

    fun loadExams() {
        if (!permissions.canViewOwnPortal) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingExams = true, examsError = null) }
            when (val res = repository.getStudentExams()) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoadingExams = false,
                            rawExams = res.data,
                            exams = res.data.filter { exam ->
                                !exam.isArchived && exam.isPublished &&
                                    exam.isStudentEligible(
                                        studentId = studentId,
                                        studentBelt = studentBelt,
                                        studentGroup = studentGroup
                                    )
                            },
                            examsError = null
                        )
                    }
                }
                is ApiResult.Error -> {
                    val diagnostic = when (res.statusCode) {
                        404, 501 -> "Online exams are unavailable right now (${res.statusCode})."
                        else -> res.message
                    }
                    _uiState.update {
                        it.copy(
                            isLoadingExams = false,
                            examsError = diagnostic
                        )
                    }
                }
            }
        }
    }

    fun clearStartError() {
        _uiState.update { it.copy(startError = null) }
    }

    fun startOrResumeExam(
        examId: String,
        enableCountdownTimer: Boolean = true,
        onStarted: () -> Unit = {}
    ) {
        if (!permissions.canViewOwnPortal || _uiState.value.isStartingExam) return
        val knownExam = _uiState.value.exams.find { it.id == examId }
        if (knownExam != null) {
            if (!knownExam.hasSubmittedAttempt &&
                !knownExam.isStudentEligible(studentId = studentId, studentBelt = studentBelt, studentGroup = studentGroup)
            ) {
                _uiState.update {
                    it.copy(
                        previewExam = null,
                        startError = "You are not eligible for this examination (${knownExam.eligibilitySummary()})."
                    )
                }
                return
            }
            when (knownExam.effectiveStatus()) {
                OnlineExamStatus.UPCOMING -> {
                    val opensAt = AnnouncementTimeUtils.formatDisplayTimestamp(knownExam.startAt)
                        .ifBlank { "the scheduled start time" }
                    _uiState.update {
                        it.copy(previewExam = null, startError = "This examination opens on $opensAt.")
                    }
                    return
                }
                OnlineExamStatus.CLOSED -> {
                    val closedAt = AnnouncementTimeUtils.formatDisplayTimestamp(knownExam.closeAt)
                        .ifBlank { "the deadline" }
                    _uiState.update {
                        it.copy(previewExam = null, startError = "This examination window closed on $closedAt.")
                    }
                    return
                }
                OnlineExamStatus.SUBMITTED -> {
                    _uiState.update {
                        it.copy(previewExam = null, startError = "You have already submitted this examination.")
                    }
                    return
                }
                OnlineExamStatus.AVAILABLE, OnlineExamStatus.IN_PROGRESS -> Unit
            }
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isStartingExam = true,
                    startingExamId = examId,
                    previewExam = null,
                    startError = null,
                    submitError = null,
                    submissionReceipt = null
                )
            }
            when (val res = repository.startStudentExam(examId)) {
                is ApiResult.Success -> {
                    val session = res.data
                    val localDraft = runCatching { examDraftStorage.loadDraft(studentId, examId) }.getOrNull()
                    val mergedAnswers = linkedMapOf<String, String>().apply {
                        putAll(session.savedAnswers)
                        session.questions.forEach { q ->
                            if (q.selectedAnswer.isNotBlank()) put(q.id, q.selectedAnswer)
                        }
                        if (localDraft != null &&
                            (localDraft.attemptId.isBlank() || localDraft.attemptId == session.attemptId)
                        ) {
                            localDraft.answers.forEach { (qId, ans) ->
                                if (ans.isNotBlank()) put(qId, ans)
                            }
                        }
                    }

                    // Server remainingSeconds / expiresAt minus serverEpochMs protects against phone clock changes.
                    val serverBaseMs = session.serverEpochMs ?: System.currentTimeMillis()
                    val initialRemaining = when {
                        session.remainingSeconds > 0L -> session.remainingSeconds
                        session.expiresAtEpochMs > 0L -> ((session.expiresAtEpochMs - serverBaseMs) / 1000L).coerceAtLeast(0L)
                        else -> (session.exam.durationMinutes * 60L).coerceAtLeast(0L)
                    }
                    attemptDeadlineElapsedMs = elapsedRealtimeProvider() + (initialRemaining * 1000L)

                    val hasUnsyncedLocalChanges = mergedAnswers.any { (qId, ans) ->
                        ans.isNotBlank() && session.savedAnswers[qId] != ans
                    }

                    _uiState.update {
                        it.copy(
                            isStartingExam = false,
                            startingExamId = null,
                            startError = null,
                            activeSession = session,
                            answers = mergedAnswers,
                            currentQuestionIndex = 0,
                            remainingSeconds = initialRemaining,
                            draftSavedLocally = localDraft != null && localDraft.answers.isNotEmpty(),
                            hasPendingServerSync = hasUnsyncedLocalChanges,
                            serverSyncStatus = when {
                                hasUnsyncedLocalChanges -> "Syncing restored draft…"
                                localDraft != null && localDraft.answers.isNotEmpty() -> "Restored saved draft answers"
                                else -> "Attempt active"
                            },
                            showSubmitConfirmation = false,
                            submissionReceipt = null
                        )
                    }
                    if (hasUnsyncedLocalChanges) {
                        syncPendingAnswersIfNeeded()
                    }
                    if (enableCountdownTimer) {
                        if (initialRemaining <= 0L) {
                            confirmSubmitExam(autoExpired = true)
                        } else {
                            startCountdownTimer()
                        }
                    }
                    onStarted()
                }
                is ApiResult.Error -> {
                    val friendly = when (res.statusCode) {
                        409 -> res.message.ifBlank { "You have already submitted this examination." }
                        410 -> res.message.ifBlank { "Your examination timer or window has expired." }
                        else -> res.message
                    }
                    _uiState.update {
                        it.copy(
                            isStartingExam = false,
                            startingExamId = null,
                            startError = friendly
                        )
                    }
                }
            }
        }
    }

    private fun startCountdownTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                val current = _uiState.value
                if (current.activeSession == null || current.submissionReceipt != null || current.isSubmitting) {
                    break
                }
                // Monotonic elapsedRealtime prevents extending the timer by altering device date/time.
                val remainingMs = (attemptDeadlineElapsedMs - elapsedRealtimeProvider()).coerceAtLeast(0L)
                val nextSeconds = (remainingMs + 999L) / 1000L
                _uiState.update { it.copy(remainingSeconds = nextSeconds) }
                if (remainingMs <= 0L) {
                    confirmSubmitExam(autoExpired = true)
                    break
                }
            }
        }
    }

    fun selectAnswer(questionId: String, answer: String) {
        val session = _uiState.value.activeSession ?: return
        if (_uiState.value.submissionReceipt != null || _uiState.value.isSubmitting) return

        val updated = _uiState.value.answers.toMutableMap().apply {
            if (answer.isBlank()) remove(questionId) else put(questionId, answer)
        }
        _uiState.update {
            it.copy(
                answers = updated,
                submitError = null,
                draftSavedLocally = true,
                serverSyncStatus = "Saving draft…"
            )
        }

        autosaveJob?.cancel()
        autosaveJob = viewModelScope.launch {
            runCatching {
                examDraftStorage.saveDraft(
                    studentId = studentId,
                    examId = session.exam.id,
                    attemptId = session.attemptId,
                    answers = updated
                )
            }
            when (val sync = repository.saveExamAnswers(session.exam.id, session.attemptId, updated)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            hasPendingServerSync = false,
                            serverSyncStatus = "Saved to server"
                        )
                    }
                }
                is ApiResult.Error -> {
                    if (sync.statusCode == 410) {
                        _uiState.update {
                            it.copy(
                                hasPendingServerSync = false,
                                serverSyncStatus = "Attempt deadline expired",
                                submitError = sync.message.ifBlank { "Your examination deadline has expired." }
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                hasPendingServerSync = true,
                                serverSyncStatus = if (sync.statusCode in listOf(404, 501)) {
                                    "Saved on device"
                                } else {
                                    "Saved locally (sync pending)"
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    fun syncPendingAnswersIfNeeded() {
        val current = _uiState.value
        val session = current.activeSession ?: return
        if (current.submissionReceipt != null || current.isSubmitting) return
        viewModelScope.launch {
            when (val sync = repository.saveExamAnswers(session.exam.id, session.attemptId, current.answers)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            hasPendingServerSync = false,
                            serverSyncStatus = "Synced to server"
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            hasPendingServerSync = sync.statusCode != 410,
                            serverSyncStatus = "Offline draft saved"
                        )
                    }
                }
            }
        }
    }

    fun goToQuestion(index: Int) {
        val total = _uiState.value.totalQuestions()
        if (total <= 0) return
        _uiState.update { it.copy(currentQuestionIndex = index.coerceIn(0, total - 1)) }
    }

    fun jumpToQuestionNumber(questionNumber: Int) {
        goToQuestion(questionNumber - 1)
    }

    fun jumpToNextUnanswered() {
        val current = _uiState.value
        val qs = current.activeSession?.questions.orEmpty()
        if (qs.isEmpty()) return
        val afterCurrent = ((current.currentQuestionIndex + 1) until qs.size)
            .firstOrNull { current.answers[qs[it].id].isNullOrBlank() }
        val fromStart = (0..current.currentQuestionIndex)
            .firstOrNull { current.answers[qs[it].id].isNullOrBlank() }
        val target = afterCurrent ?: fromStart ?: return
        goToQuestion(target)
    }

    fun nextQuestion() {
        goToQuestion(_uiState.value.currentQuestionIndex + 1)
    }

    fun previousQuestion() {
        goToQuestion(_uiState.value.currentQuestionIndex - 1)
    }

    fun requestSubmit() {
        val current = _uiState.value
        val qs = current.activeSession?.questions.orEmpty()
        val unanswered = qs.mapIndexedNotNull { idx, q ->
            if (current.answers[q.id].isNullOrBlank()) idx + 1 else null
        }
        _uiState.update {
            it.copy(
                unansweredQuestionNumbers = unanswered,
                showSubmitConfirmation = true,
                submitError = null
            )
        }
    }

    fun dismissSubmitConfirmation() {
        _uiState.update { it.copy(showSubmitConfirmation = false) }
    }

    fun confirmSubmitExam(autoExpired: Boolean = false) {
        val current = _uiState.value
        val session = current.activeSession ?: return
        if (current.isSubmitting || current.submissionReceipt != null) return

        timerJob?.cancel()
        autosaveJob?.cancel()

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    showSubmitConfirmation = false,
                    isSubmitting = true,
                    submitError = null
                )
            }
            when (val res = repository.submitStudentExam(session.exam.id, session.attemptId, current.answers)) {
                is ApiResult.Success -> {
                    runCatching { examDraftStorage.clearDraft(studentId, session.exam.id) }
                    val receipt = if (autoExpired && !res.data.message.contains("time", ignoreCase = true)) {
                        res.data.copy(message = "Time expired — your answers were automatically submitted. ${res.data.message}")
                    } else {
                        res.data
                    }
                    _uiState.update { state ->
                        val updatedExams = state.exams.map { exam ->
                            if (exam.id == session.exam.id) {
                                exam.copy(status = OnlineExamStatus.SUBMITTED, hasSubmittedAttempt = true)
                            } else exam
                        }
                        state.copy(
                            isSubmitting = false,
                            exams = updatedExams,
                            rawExams = state.rawExams.map { exam ->
                                if (exam.id == session.exam.id) {
                                    exam.copy(status = OnlineExamStatus.SUBMITTED, hasSubmittedAttempt = true)
                                } else exam
                            },
                            draftSavedLocally = false,
                            hasPendingServerSync = false,
                            submissionReceipt = receipt,
                            submitError = null
                        )
                    }
                    onExamSubmitted()
                }
                is ApiResult.Error -> {
                    val friendly = when (res.statusCode) {
                        409 -> res.message.ifBlank { "Already submitted." }
                        410 -> res.message.ifBlank { "Exam time ended." }
                        else -> res.message
                    }
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            hasPendingServerSync = res.statusCode !in listOf(409, 410),
                            submitError = friendly
                        )
                    }
                }
            }
        }
    }

    fun exitExamSession() {
        timerJob?.cancel()
        _uiState.update {
            it.copy(
                activeSession = null,
                answers = emptyMap(),
                currentQuestionIndex = 0,
                showSubmitConfirmation = false,
                submissionReceipt = null,
                submitError = null,
                hasPendingServerSync = false
            )
        }
        loadExams()
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        autosaveJob?.cancel()
    }

    class Factory(
        private val repository: AcademyRepository,
        private val examDraftStorage: ExamDraftStorage,
        private val studentId: String,
        private val permissions: RolePermissions = RolePermissions.forRole(AcademyRole.STUDENT),
        private val studentBelt: String = "",
        private val studentGroup: String = "",
        private val elapsedRealtimeProvider: () -> Long = { SystemClock.elapsedRealtime() },
        private val onExamSubmitted: () -> Unit = {}
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return StudentExamViewModel(
                repository = repository,
                examDraftStorage = examDraftStorage,
                studentId = studentId,
                permissions = permissions,
                initialStudentBelt = studentBelt,
                initialStudentGroup = studentGroup,
                elapsedRealtimeProvider = elapsedRealtimeProvider,
                onExamSubmitted = onExamSubmitted
            ) as T
        }
    }
}
