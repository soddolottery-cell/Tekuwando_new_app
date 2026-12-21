package com.example.ui.screens.admin.exams

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Grading
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.network.AdminExamAttemptSummary
import com.example.core.network.AdminExamMonitoringReport
import com.example.core.network.AnnouncementTimeUtils
import com.example.core.network.ExamQuestion
import com.example.core.network.NotificationCategory
import com.example.core.network.OnlineExam
import com.example.ui.components.AcademyCompactHeader
import com.example.ui.components.AcademyIconButton
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateCard
import com.example.ui.components.SuccessBanner
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDeep

@Composable
fun AdminExamsScreen(
    viewModel: AdminExamsViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = AcademyTheme.colors
    var showCreateExamDialog by remember { mutableStateOf(false) }
    var editExamTarget by remember { mutableStateOf<OnlineExam?>(null) }
    var addQuestionTarget by remember { mutableStateOf<OnlineExam?>(null) }
    var editQuestionPair by remember { mutableStateOf<Pair<OnlineExam, ExamQuestion>?>(null) }
    var manageQuestionsTarget by remember { mutableStateOf<OnlineExam?>(null) }
    var previewExamTarget by remember { mutableStateOf<OnlineExam?>(null) }
    var deleteArchiveTarget by remember { mutableStateOf<OnlineExam?>(null) }

    if (showCreateExamDialog) {
        CreateExamDialog(
            isSubmitting = state.isSubmitting,
            onDismiss = { showCreateExamDialog = false },
            onCreate = { draft ->
                viewModel.createExam(draft) { showCreateExamDialog = false }
            }
        )
    }

    editExamTarget?.let { targetExam ->
        CreateExamDialog(
            isSubmitting = state.isSubmitting,
            initialExam = targetExam,
            onDismiss = { editExamTarget = null },
            onCreate = { draft ->
                viewModel.updateExam(targetExam.id, draft) { editExamTarget = null }
            }
        )
    }

    manageQuestionsTarget?.let { targetExam ->
        val freshExam = state.exams.find { it.id == targetExam.id } ?: targetExam
        ManageExamQuestionsDialog(
            exam = freshExam,
            questions = state.editingExamQuestions,
            isLoading = state.isLoadingQuestions,
            isSubmitting = state.isSubmitting,
            errorMessage = state.questionsError,
            onRetry = { viewModel.loadExamQuestions(freshExam.id) },
            onDismiss = { manageQuestionsTarget = null },
            onAddQuestion = {
                manageQuestionsTarget = null
                addQuestionTarget = freshExam
            },
            onEditQuestion = { q ->
                manageQuestionsTarget = null
                editQuestionPair = freshExam to q
            },
            onDeleteQuestion = { questionId ->
                viewModel.deleteExamQuestion(freshExam.id, questionId)
            }
        )
    }

    addQuestionTarget?.let { targetExam ->
        AddQuestionDialog(
            examTitle = targetExam.title,
            isSubmitting = state.isSubmitting,
            errorMessage = state.questionsError,
            onDismiss = { addQuestionTarget = null },
            onAdd = { text, type, options, correct, marks ->
                viewModel.addQuestion(targetExam.id, text, type, options, correct, marks) {
                    addQuestionTarget = null
                }
            }
        )
    }

    editQuestionPair?.let { (targetExam, targetQuestion) ->
        AddQuestionDialog(
            examTitle = targetExam.title,
            isSubmitting = state.isSubmitting,
            initialQuestion = targetQuestion,
            errorMessage = state.questionsError,
            onDismiss = {
                editQuestionPair = null
                manageQuestionsTarget = targetExam
            },
            onAdd = { text, type, options, correct, marks ->
                viewModel.updateQuestion(
                    examId = targetExam.id,
                    questionId = targetQuestion.id,
                    questionText = text,
                    type = type,
                    optionsRaw = options,
                    correctAnswer = correct,
                    marks = marks,
                    orderIndex = targetQuestion.orderIndex
                ) {
                    editQuestionPair = null
                    manageQuestionsTarget = targetExam
                }
            }
        )
    }

    previewExamTarget?.let { targetExam ->
        PreviewExamDialog(
            exam = targetExam,
            questions = state.editingExamQuestions,
            isLoading = state.isLoadingQuestions,
            errorMessage = state.questionsError,
            onDismiss = { previewExamTarget = null }
        )
    }

    deleteArchiveTarget?.let { targetExam ->
        DeleteOrArchiveExamDialog(
            exam = targetExam,
            isSubmitting = state.isSubmitting,
            onDismiss = { deleteArchiveTarget = null },
            onArchive = {
                viewModel.archiveExam(targetExam.id) { deleteArchiveTarget = null }
            },
            onDelete = {
                viewModel.deleteExam(targetExam.id) { deleteArchiveTarget = null }
            }
        )
    }

    Scaffold(
        containerColor = colors.pageBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (state.canManageExams && state.selectedTab == AdminExamTab.EXAMS) {
                FloatingActionButton(
                    onClick = { showCreateExamDialog = true },
                    containerColor = NavyDeep,
                    contentColor = GoldBright,
                    modifier = Modifier.testTag("admin_create_exam_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Create examination")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(colors.pageBackground)
        ) {
            AcademyCompactHeader(
                eyebrow = "ACADEMY EXAMINATIONS",
                title = "Exams & Notifications",
                onBack = onBack,
                backTestTag = "admin_exams_back",
                actions = {
                    if (state.canManageExams) {
                        AcademyIconButton(
                            onClick = viewModel::loadExams,
                            icon = Icons.Default.Refresh,
                            contentDescription = "Refresh exams"
                        )
                    }
                }
            )

            if (!state.canManageExams) {
                Box(modifier = Modifier.padding(16.dp)) {
                    EmptyStateCard(
                        title = "Administrator Access Required",
                        subtitle = "Only ADMIN accounts can create examinations, publish results, or send student notifications.",
                        icon = Icons.Default.Lock
                    )
                }
                return@Scaffold
            }

            Surface(color = colors.cardSurface, modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 760.dp)
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        AdminExamTab.entries.forEachIndexed { idx, tab ->
                            SegmentedButton(
                                selected = state.selectedTab == tab,
                                onClick = { viewModel.selectTab(tab) },
                                shape = SegmentedButtonDefaults.itemShape(idx, AdminExamTab.entries.size),
                                colors = SegmentedButtonDefaults.colors(
                                    activeContainerColor = NavyDeep,
                                    activeContentColor = GoldBright,
                                    inactiveContainerColor = colors.surfaceSubtle,
                                    inactiveContentColor = colors.textPrimary,
                                    inactiveBorderColor = colors.divider,
                                    activeBorderColor = GoldPrimary.copy(alpha = 0.7f)
                                ),
                                modifier = Modifier.testTag("admin_exam_tab_${tab.name.lowercase()}")
                            ) {
                                Text(tab.label, maxLines = 1)
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                val visibleExams = state.visibleExams()
                val hasArchivedExams = state.exams.any { it.isArchived }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)
                        .imePadding(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!state.successMessage.isNullOrBlank()) {
                        item { SuccessBanner(message = state.successMessage.orEmpty()) }
                    }

                    if (!state.errorMessage.isNullOrBlank()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.errorBg,
                                border = BorderStroke(1.dp, colors.errorFg.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth().testTag("admin_exams_error")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = colors.errorFg)
                                    Text(
                                        text = state.errorMessage.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.errorFg,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = viewModel::loadExams) {
                                        Text("Retry", color = colors.errorFg)
                                    }
                                }
                            }
                        }
                    }

                    when (state.selectedTab) {
                        AdminExamTab.EXAMS -> {
                            if (hasArchivedExams) {
                                item {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(
                                            selected = state.showArchived,
                                            onClick = { viewModel.toggleShowArchived(!state.showArchived) },
                                            label = {
                                                Text(
                                                    if (state.showArchived) "Showing Archived"
                                                    else "Show Archived (${state.exams.count { it.isArchived }})",
                                                    fontWeight = if (state.showArchived) FontWeight.Bold else FontWeight.Medium
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = NavyDeep,
                                                selectedLabelColor = GoldBright,
                                                containerColor = colors.surfaceSubtle,
                                                labelColor = colors.textPrimary
                                            ),
                                            border = FilterChipDefaults.filterChipBorder(
                                                enabled = true,
                                                selected = state.showArchived,
                                                borderColor = colors.divider,
                                                selectedBorderColor = GoldPrimary.copy(alpha = 0.7f)
                                            )
                                        )
                                    }
                                }
                            }
                            if (state.isLoading && state.exams.isEmpty()) {
                                item { LoadingStateCard("Loading examinations…") }
                            } else if (visibleExams.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        title = "No Online Exams Yet",
                                        subtitle = "Tap + to create a Taekwondo theory or belt grading examination.",
                                        icon = Icons.Default.Quiz,
                                        actionLabel = "Create Exam",
                                        onAction = { showCreateExamDialog = true }
                                    )
                                }
                            } else {
                                items(visibleExams, key = { it.id }) { exam ->
                                    AdminExamManagementCard(
                                        exam = exam,
                                        isSubmitting = state.isSubmitting,
                                        onEditExam = { editExamTarget = exam },
                                        onPreviewExam = {
                                            viewModel.loadExamQuestions(exam.id)
                                            previewExamTarget = exam
                                        },
                                        onDeleteOrArchive = { deleteArchiveTarget = exam },
                                        onToggleOpenClose = { viewModel.toggleOpenCloseExam(exam) },
                                        onManageQuestions = {
                                            viewModel.loadExamQuestions(exam.id)
                                            manageQuestionsTarget = exam
                                        },
                                        onAddQuestion = { addQuestionTarget = exam },
                                        onTogglePublish = { viewModel.togglePublishExam(exam) },
                                        onReviewAttempts = {
                                            viewModel.selectExamForGrading(exam)
                                            viewModel.selectTab(AdminExamTab.GRADING)
                                        }
                                    )
                                }
                            }
                        }

                        AdminExamTab.GRADING -> {
                            if (state.exams.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        title = "No Examinations Available",
                                        subtitle = "Create an examination first to monitor participation and publish student results.",
                                        icon = Icons.Default.Grading
                                    )
                                }
                            } else {
                                item {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(state.exams, key = { it.id }) { exam ->
                                            val selected = state.selectedExamForGrading?.id == exam.id
                                            FilterChip(
                                                selected = selected,
                                                onClick = { viewModel.selectExamForGrading(exam) },
                                                label = { Text(exam.title, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = NavyDeep,
                                                    selectedLabelColor = GoldBright,
                                                    containerColor = colors.surfaceSubtle,
                                                    labelColor = colors.textPrimary
                                                ),
                                                border = FilterChipDefaults.filterChipBorder(
                                                    enabled = true,
                                                    selected = selected,
                                                    borderColor = colors.divider,
                                                    selectedBorderColor = GoldPrimary.copy(alpha = 0.7f)
                                                )
                                            )
                                        }
                                    }
                                }
                                val gradingExam = state.selectedExamForGrading
                                if (gradingExam != null && !gradingExam.hasClosed()) {
                                    item {
                                        val closeText = AnnouncementTimeUtils.formatDisplayTimestamp(gradingExam.closeAt)
                                            .ifBlank { gradingExam.closeAt }
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = colors.warningBg,
                                            border = BorderStroke(1.dp, colors.warningFg.copy(alpha = 0.4f)),
                                            modifier = Modifier.fillMaxWidth().testTag("grading_open_exam_notice")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Default.Schedule, contentDescription = null, tint = colors.warningFg)
                                                Text(
                                                    text = "Exam is still open (closes $closeText). Close the exam or wait for deadline before publishing official results.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colors.textPrimary,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                TextButton(
                                                    onClick = { viewModel.toggleOpenCloseExam(gradingExam) },
                                                    enabled = !state.isSubmitting
                                                ) {
                                                    Text("Close Now", color = colors.brandHeading, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }

                                state.monitoringReport?.let { report ->
                                    item {
                                        AdminExamMonitoringSummaryCard(
                                            report = report,
                                            canPublishAll = (gradingExam?.hasClosed() ?: true) &&
                                                state.attempts.any { !it.published && !it.status.equals("in_progress", ignoreCase = true) },
                                            isSubmitting = state.isSubmitting,
                                            onPublishAll = {
                                                gradingExam?.let { viewModel.publishAllExamResults(it.id) }
                                            }
                                        )
                                    }
                                }

                                if (state.isLoadingAttempts) {
                                    item { LoadingStateCard("Loading student attempts & monitoring stats…") }
                                } else if (state.attemptsError != null) {
                                    item {
                                        ErrorStateCard(
                                            message = state.attemptsError.orEmpty(),
                                            onRetry = {
                                                gradingExam?.let { viewModel.loadAttempts(it.id) }
                                            }
                                        )
                                    }
                                } else if (state.attempts.isEmpty()) {
                                    item {
                                        EmptyStateCard(
                                            title = "No Attempts Submitted Yet",
                                            subtitle = "Student submissions for ${gradingExam?.title ?: "this exam"} will appear here.",
                                            icon = Icons.Default.Grading
                                        )
                                    }
                                } else {
                                    items(state.attempts, key = { it.attemptId }) { attempt ->
                                        AdminAttemptGradingCard(
                                            attempt = attempt,
                                            isSubmitting = state.isSubmitting,
                                            canPublishNow = gradingExam?.hasClosed() ?: true,
                                            onPublishResult = { score, comments ->
                                                viewModel.gradeAndPublishAttempt(attempt, score, comments)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        AdminExamTab.NOTIFICATIONS -> {
                            item {
                                AdminSendNotificationCard(
                                    state = state,
                                    onCategoryChange = viewModel::onNotifCategoryChange,
                                    onRecipientChange = viewModel::onNotifRecipientChange,
                                    onTitleChange = viewModel::onNotifTitleChange,
                                    onMessageChange = viewModel::onNotifMessageChange,
                                    onSend = viewModel::sendNotification
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminExamManagementCard(
    exam: OnlineExam,
    isSubmitting: Boolean,
    onEditExam: () -> Unit,
    onPreviewExam: () -> Unit,
    onDeleteOrArchive: () -> Unit,
    onToggleOpenClose: () -> Unit,
    onManageQuestions: () -> Unit,
    onAddQuestion: () -> Unit,
    onTogglePublish: () -> Unit,
    onReviewAttempts: () -> Unit
) {
    val colors = AcademyTheme.colors
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
        border = BorderStroke(1.dp, colors.divider),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .testTag("admin_exam_card_${exam.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(exam.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Text("${exam.category} • ${exam.eligibilitySummary()}", style = MaterialTheme.typography.bodySmall, color = colors.brandHeading)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onPreviewExam,
                        modifier = Modifier.testTag("preview_exam_button_${exam.id}")
                    ) {
                        Icon(Icons.Default.Visibility, contentDescription = "Preview exam", tint = colors.iconTint, modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = onEditExam,
                        modifier = Modifier.testTag("edit_exam_button_${exam.id}")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit exam", tint = colors.iconTint, modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = onDeleteOrArchive,
                        modifier = Modifier.testTag("delete_exam_button_${exam.id}")
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Archive or delete exam", tint = ErrorRed, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (exam.isPublished) colors.successBg else colors.warningBg
                ) {
                    Text(
                        text = if (exam.isPublished) "Published" else "Draft",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (exam.isPublished) colors.successFg else colors.warningFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                if (exam.isArchived) {
                    Surface(shape = RoundedCornerShape(50), color = colors.surfaceSubtle) {
                        Text(
                            text = "Archived",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                } else if (exam.isClosed) {
                    Surface(shape = RoundedCornerShape(50), color = colors.errorBg) {
                        Text(
                            text = "Window Closed",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.errorFg,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Text(
                text = "${exam.durationMinutes} min • ${exam.totalQuestions} Qs • Pass ${exam.passingMarks}/${exam.totalMarks}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = colors.textSecondary
            )

            if (exam.instructions.isNotBlank()) {
                Text(
                    text = exam.instructions,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 2
                )
            }

            if (exam.totalQuestions == 0 && !exam.isPublished) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.warningBg,
                    modifier = Modifier.testTag("exam_no_questions_warning_${exam.id}")
                ) {
                    Text(
                        text = "Add questions before publishing to students",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.warningFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            HorizontalDivider(color = colors.divider)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onAddQuestion,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, colors.divider),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.brandHeading),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("add_question_button_${exam.id}")
                ) {
                    Text("+ Question")
                }
                OutlinedButton(
                    onClick = onManageQuestions,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, colors.divider),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.brandHeading),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("manage_questions_button_${exam.id}")
                ) {
                    Text("Questions")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onReviewAttempts,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, colors.divider),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.brandHeading),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text("Monitor")
                }
                OutlinedButton(
                    onClick = onToggleOpenClose,
                    enabled = !isSubmitting && !exam.isArchived,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, colors.divider),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.brandHeading),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("close_exam_button_${exam.id}")
                ) {
                    Icon(
                        imageVector = if (exam.isClosed) Icons.Default.LockOpen else Icons.Default.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (exam.isClosed) "Reopen" else "Close")
                }
                Button(
                    onClick = onTogglePublish,
                    enabled = !isSubmitting && !exam.isArchived,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = GoldBright),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("publish_exam_button_${exam.id}")
                ) {
                    Text(if (exam.isPublished) "Unpublish" else "Publish")
                }
            }
        }
    }
}

@Composable
private fun AdminExamMonitoringSummaryCard(
    report: AdminExamMonitoringReport,
    canPublishAll: Boolean,
    isSubmitting: Boolean,
    onPublishAll: () -> Unit
) {
    val colors = AcademyTheme.colors
    var showNonParticipants by remember(report.examId) { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .testTag("admin_exam_monitoring_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Participation & Statistics", style = MaterialTheme.typography.titleMedium, color = colors.brandHeading)
                Surface(shape = RoundedCornerShape(50), color = colors.infoBg) {
                    Text(
                        text = "${report.completionPercent()}% Submitted",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.infoFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatChip(label = "Eligible", value = "${report.eligibleCount}", modifier = Modifier.weight(1f))
                StatChip(label = "Started", value = "${report.startedCount}", modifier = Modifier.weight(1f))
                StatChip(label = "Submitted", value = "${report.submittedCount}", modifier = Modifier.weight(1f))
                StatChip(label = "Pending", value = "${report.notParticipatedCount}", modifier = Modifier.weight(1f))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatChip(label = "In Progress", value = "${report.inProgressCount}", modifier = Modifier.weight(1f))
                StatChip(label = "Published", value = "${report.publishedCount}", modifier = Modifier.weight(1f))
                StatChip(label = "Passed", value = "${report.passedCount}", modifier = Modifier.weight(1f))
                StatChip(
                    label = "Pass Rate",
                    value = report.passRatePercent()?.let { "$it%" } ?: "—",
                    modifier = Modifier.weight(1f)
                )
            }

            if (report.nonParticipants.isNotEmpty()) {
                TextButton(
                    onClick = { showNonParticipants = !showNonParticipants },
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.testTag("toggle_non_participants_button")
                ) {
                    Text(
                        text = if (showNonParticipants) {
                            "Hide Students Who Did Not Participate (${report.nonParticipants.size})"
                        } else {
                            "View Students Who Did Not Participate (${report.nonParticipants.size})"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.brandHeading
                    )
                }
                AnimatedVisibility(visible = showNonParticipants) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        report.nonParticipants.take(25).forEach { s ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.surfaceSubtle,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(s.fullName, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                                    Text(
                                        text = listOfNotNull(
                                            s.studentId.takeIf { it.isNotBlank() },
                                            s.belt.takeIf { it.isNotBlank() }
                                        ).joinToString(" • "),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (canPublishAll) {
                Button(
                    onClick = onPublishAll,
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = GoldBright),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("publish_all_results_button")
                ) {
                    Icon(Icons.Default.Publish, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Publish All Graded Results & Notify Students", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun StatChip(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = AcademyTheme.colors
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = colors.surfaceSubtle,
        border = BorderStroke(1.dp, colors.divider),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = colors.brandHeading
            )
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary, maxLines = 1)
        }
    }
}

@Composable
private fun AdminAttemptGradingCard(
    attempt: AdminExamAttemptSummary,
    isSubmitting: Boolean,
    canPublishNow: Boolean = true,
    onPublishResult: (String, String) -> Unit
) {
    val colors = AcademyTheme.colors
    var scoreInput by remember(attempt.attemptId) {
        mutableStateOf((attempt.finalScore ?: attempt.autoScore)?.toInt()?.toString() ?: "")
    }
    var commentsInput by remember(attempt.attemptId) {
        mutableStateOf(attempt.examinerComments)
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
        border = BorderStroke(1.dp, colors.divider),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        modifier = Modifier.fillMaxWidth().testTag("admin_attempt_card_${attempt.attemptId}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(attempt.studentName, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    val timeLabel = AnnouncementTimeUtils.formatDisplayTimestamp(attempt.submittedAt)
                        .ifBlank { attempt.submittedAt.take(16) }
                    Text(
                        text = listOfNotNull(
                            attempt.studentId.takeIf { it.isNotBlank() },
                            timeLabel.takeIf { it.isNotBlank() }?.let { "Submitted $it" } ?: attempt.status.uppercase()
                        ).joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = colors.textSecondary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (attempt.published) colors.successBg else colors.goldChipBg
                ) {
                    Text(
                        text = if (attempt.published) "Published" else "Awaiting Publish",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (attempt.published) colors.successFg else colors.goldChipFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (attempt.autoScore != null) {
                Text(
                    text = "Objective Auto-Score: ${attempt.autoScore} / ${attempt.totalMarks} (Passing: ${attempt.passingMarks})",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.brandHeading
                )
            }

            val attemptFieldColors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.brandHeading,
                unfocusedBorderColor = colors.divider,
                focusedLabelColor = colors.brandHeading,
                unfocusedLabelColor = colors.textSecondary,
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary,
                cursorColor = colors.brandHeading
            )

            OutlinedTextField(
                value = scoreInput,
                onValueChange = { scoreInput = it },
                label = { Text("Final Score (out of ${attempt.totalMarks.toInt()})") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(14.dp),
                colors = attemptFieldColors,
                modifier = Modifier.fillMaxWidth().testTag("attempt_score_input_${attempt.attemptId}")
            )

            OutlinedTextField(
                value = commentsInput,
                onValueChange = { commentsInput = it },
                label = { Text("Examiner Comments (Optional)") },
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                colors = attemptFieldColors,
                modifier = Modifier.fillMaxWidth().testTag("attempt_comments_input_${attempt.attemptId}")
            )

            Button(
                onClick = { onPublishResult(scoreInput, commentsInput) },
                enabled = !isSubmitting && canPublishNow,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = GoldBright),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("publish_attempt_result_button_${attempt.attemptId}")
            ) {
                Icon(if (attempt.published) Icons.Default.CheckCircle else Icons.Default.Publish, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = when {
                        !canPublishNow -> "Results Locked Until Exam Closes"
                        attempt.published -> "Update & Republish Result"
                        else -> "Publish Official Result"
                    }
                )
            }
        }
    }
}

@Composable
private fun AdminSendNotificationCard(
    state: AdminExamsUiState,
    onCategoryChange: (NotificationCategory) -> Unit,
    onRecipientChange: (String) -> Unit,
    onTitleChange: (String) -> Unit,
    onMessageChange: (String) -> Unit,
    onSend: () -> Unit
) {
    val colors = AcademyTheme.colors
    val selectableCategories = NotificationCategory.entries.filter { it != NotificationCategory.ALL }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
        border = BorderStroke(1.dp, colors.divider),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Campaign, contentDescription = null, tint = colors.iconTint)
                Column {
                    Text("Broadcast Announcement & Alert", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Text(
                        text = "New notices appear on the Student App header banner for 5 minutes and in Announcements.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(selectableCategories) { cat ->
                    val selected = state.notifCategory == cat
                    FilterChip(
                        selected = selected,
                        onClick = { onCategoryChange(cat) },
                        label = { Text(cat.label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NavyDeep,
                            selectedLabelColor = GoldBright,
                            containerColor = colors.surfaceSubtle,
                            labelColor = colors.textPrimary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = colors.divider,
                            selectedBorderColor = GoldPrimary.copy(alpha = 0.7f)
                        ),
                        modifier = Modifier.testTag("admin_notif_cat_${cat.apiValue}")
                    )
                }
            }

            val notifFieldColors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.brandHeading,
                unfocusedBorderColor = colors.divider,
                focusedLabelColor = colors.brandHeading,
                unfocusedLabelColor = colors.textSecondary,
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary,
                cursorColor = colors.brandHeading
            )

            OutlinedTextField(
                value = state.notifRecipientStudentId,
                onValueChange = onRecipientChange,
                label = { Text("Recipient Student ID (Blank = All Students)") },
                placeholder = { Text("e.g. BTA-101") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = notifFieldColors,
                modifier = Modifier.fillMaxWidth().testTag("admin_notif_recipient_input")
            )

            OutlinedTextField(
                value = state.notifTitle,
                onValueChange = onTitleChange,
                label = { Text("Notification Title *") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = notifFieldColors,
                modifier = Modifier.fillMaxWidth().testTag("admin_notif_title_input")
            )

            OutlinedTextField(
                value = state.notifMessage,
                onValueChange = onMessageChange,
                label = { Text("Message Body *") },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(14.dp),
                colors = notifFieldColors,
                modifier = Modifier.fillMaxWidth().testTag("admin_notif_message_input")
            )

            Button(
                onClick = onSend,
                enabled = !state.isSubmitting,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = GoldBright),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("admin_send_notification_button")
            ) {
                if (state.isSubmitting) {
                    CircularProgressIndicator(color = GoldPrimary, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                } else {
                    Text("Send Notification", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
