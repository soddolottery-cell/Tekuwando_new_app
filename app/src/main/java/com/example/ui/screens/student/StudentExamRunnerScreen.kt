package com.example.ui.screens.student

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.network.QuestionType
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.NavySurface
import com.example.ui.theme.PureWhite

@Composable
fun StudentExamRunnerScreen(
    viewModel: StudentExamViewModel,
    onExitToExams: () -> Unit,
    onOpenResults: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = AcademyTheme.colors
    val session = state.activeSession
    var showLeaveWarning by remember { mutableStateOf(false) }

    BackHandler {
        if (session != null && state.submissionReceipt == null) {
            showLeaveWarning = true
        } else {
            viewModel.exitExamSession()
            onExitToExams()
        }
    }

    if (showLeaveWarning) {
        AlertDialog(
            onDismissRequest = { showLeaveWarning = false },
            shape = RoundedCornerShape(22.dp),
            containerColor = colors.cardSurface,
            titleContentColor = colors.brandHeading,
            textContentColor = colors.textPrimary,
            title = { Text("Pause Examination?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Saved locally. Timer keeps running while away. Leave?", color = colors.textSecondary)
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLeaveWarning = false
                        viewModel.exitExamSession()
                        onExitToExams()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = GoldBright),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Leave Screen", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showLeaveWarning = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.brandHeading),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Stay", fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    if (state.showSubmitConfirmation) {
        AlertDialog(
            onDismissRequest = viewModel::dismissSubmitConfirmation,
            shape = RoundedCornerShape(22.dp),
            containerColor = colors.cardSurface,
            titleContentColor = colors.brandHeading,
            textContentColor = colors.textPrimary,
            modifier = Modifier.testTag("exam_submit_confirm_dialog"),
            title = { Text("Submit Examination?", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Answered ${state.answeredCount()} of ${state.totalQuestions()}. Can't edit after submit.",
                        color = colors.textPrimary
                    )
                    if (state.unansweredQuestionNumbers.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.warningBg,
                            border = BorderStroke(1.dp, colors.warningFg.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth().testTag("exam_unanswered_warning")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Unanswered question(s): #${state.unansweredQuestionNumbers.joinToString(", #")}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.warningFg
                                )
                                Text(
                                    text = "Tap a number to review:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.brandHeading
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(state.unansweredQuestionNumbers) { qNum ->
                                        FilterChip(
                                            selected = false,
                                            onClick = {
                                                viewModel.dismissSubmitConfirmation()
                                                viewModel.jumpToQuestionNumber(qNum)
                                            },
                                            label = { Text("#$qNum") },
                                            modifier = Modifier.testTag("unanswered_jump_chip_$qNum")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmSubmitExam(autoExpired = false) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = GoldBright),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("confirm_exam_submit_button")
                ) {
                    Text("Submit Final Answers", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = viewModel::dismissSubmitConfirmation,
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.brandHeading),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Review Answers", fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.pageBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(colors = listOf(NavyElevated, NavyDeep)))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp, max = 58.dp)
                    .padding(horizontal = 4.dp, vertical = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(
                        onClick = {
                            if (session != null && state.submissionReceipt == null) {
                                showLeaveWarning = true
                            } else {
                                viewModel.exitExamSession()
                                onExitToExams()
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("exam_runner_back")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to exams", tint = PureWhite)
                    }
                    Column(modifier = Modifier.padding(end = 8.dp)) {
                        Text(
                            text = session?.exam?.category?.uppercase() ?: "EXAMINATION",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = GoldBright,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = session?.exam?.title ?: "Online Examination",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (session != null && state.submissionReceipt == null) {
                    val mins = state.remainingSeconds / 60L
                    val secs = state.remainingSeconds % 60L
                    val timerUrgent = state.remainingSeconds in 1L..120L
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (timerUrgent) ErrorRed else NavyElevated,
                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.65f)),
                        modifier = Modifier.padding(end = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = "Time remaining",
                                tint = GoldBright,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "%02d:%02d".format(mins, secs),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = PureWhite,
                                modifier = Modifier.testTag("exam_timer_text")
                            )
                        }
                    }
                }
            }
            HorizontalDivider(thickness = 0.75.dp, color = GoldPrimary.copy(alpha = 0.28f))
        }

        val receipt = state.submissionReceipt
        if (receipt != null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
                    border = BorderStroke(1.dp, colors.successFg.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .testTag("exam_submission_receipt_card")
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(shape = RoundedCornerShape(50), color = colors.successBg) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Submitted",
                                tint = colors.successFg,
                                modifier = Modifier.padding(14.dp).size(36.dp)
                            )
                        }
                        Text("Examination Submitted", style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                        Text(receipt.message, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                        if (receipt.submittedAt.isNotBlank()) {
                            Text(
                                text = "Submitted: ${com.example.core.network.AnnouncementTimeUtils.formatReadableDateTime(receipt.submittedAt)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = colors.textSecondary
                            )
                        }
                        HorizontalDivider(color = colors.divider)
                        if (receipt.published) {
                            Button(
                                onClick = {
                                    viewModel.exitExamSession()
                                    onOpenResults()
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = GoldBright),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text("View Published Result")
                            }
                        } else {
                            Surface(shape = RoundedCornerShape(12.dp), color = colors.infoBg, modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "Grades will appear in Results once published.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.infoFg,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.exitExamSession()
                                onExitToExams()
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, colors.brandHeading.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("return_to_exams_button")
                        ) {
                            Text("Back to Examinations", color = colors.brandHeading)
                        }
                    }
                }
            }
            return
        }

        if (session == null || session.questions.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateCard(
                    title = "No Active Exam",
                    subtitle = "Pick an exam from My Examinations to start.",
                    icon = Icons.Default.School,
                    actionLabel = "Back to Examinations",
                    onAction = onExitToExams
                )
            }
            return
        }

        val currentIdx = state.currentQuestionIndex.coerceIn(0, session.questions.lastIndex)
        val question = session.questions[currentIdx]
        val currentAnswer = state.answers[question.id].orEmpty()

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.cardSurface),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Question ${currentIdx + 1} of ${session.questions.size}",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.brandHeading
                        )
                        Text(
                            text = "${state.answeredCount()}/${session.questions.size} answered • ${state.serverSyncStatus}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (state.hasPendingServerSync) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.warningBg,
                                modifier = Modifier
                                    .heightIn(min = 36.dp)
                                    .clickable { viewModel.syncPendingAnswersIfNeeded() }
                                    .testTag("exam_sync_now_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.CloudSync, contentDescription = "Sync saved answers", modifier = Modifier.size(14.dp), tint = colors.warningFg)
                                    Text("Sync Now", style = MaterialTheme.typography.labelSmall, color = colors.warningFg)
                                }
                            }
                        }
                        if (state.answeredCount() < session.questions.size) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.surfaceSubtle,
                                border = BorderStroke(1.dp, colors.divider),
                                modifier = Modifier
                                    .heightIn(min = 36.dp)
                                    .clickable { viewModel.jumpToNextUnanswered() }
                                    .testTag("exam_next_unanswered_button")
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Next Unanswered", style = MaterialTheme.typography.labelSmall, color = colors.brandHeading)
                                }
                            }
                        }
                    }
                }

                val animatedQuestionProgress by animateFloatAsState(
                    targetValue = ((currentIdx + 1).toFloat() / session.questions.size.toFloat()).coerceIn(0f, 1f),
                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                    label = "exam_runner_progress"
                )
                LinearProgressIndicator(
                    progress = { animatedQuestionProgress },
                    color = GoldPrimary,
                    trackColor = colors.divider,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    itemsIndexed(session.questions) { idx, q ->
                        val isSelected = idx == currentIdx
                        val isAnswered = !state.answers[q.id].isNullOrBlank()
                        val bg by animateColorAsState(
                            targetValue = when {
                                isSelected -> NavyDeep
                                isAnswered -> colors.successBg
                                else -> colors.surfaceSubtle
                            },
                            animationSpec = tween(180),
                            label = "q_nav_bg_$idx"
                        )
                        val fg by animateColorAsState(
                            targetValue = when {
                                isSelected -> GoldBright
                                isAnswered -> colors.successFg
                                else -> colors.textPrimary
                            },
                            animationSpec = tween(180),
                            label = "q_nav_fg_$idx"
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = bg,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) GoldPrimary else colors.divider
                            ),
                            modifier = Modifier
                                .widthIn(min = 42.dp)
                                .heightIn(min = 40.dp)
                                .clickable { viewModel.goToQuestion(idx) }
                                .testTag("exam_q_nav_${idx + 1}")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = fg
                                )
                            }
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = colors.divider)

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!state.submitError.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.errorBg,
                        border = BorderStroke(1.dp, colors.errorFg.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth().testTag("exam_submit_error_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = colors.errorFg)
                            Text(state.submitError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = colors.errorFg)
                        }
                    }
                }

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (colors.isDark) 0.dp else 2.dp),
                    border = BorderStroke(1.dp, colors.divider),
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(shape = RoundedCornerShape(8.dp), color = colors.goldChipBg) {
                                Text(
                                    text = question.type.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.goldChipFg,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = "${question.marks} mark${if (question.marks == 1) "" else "s"}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = colors.textSecondary
                            )
                        }

                        Text(
                            text = question.questionText,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                            modifier = Modifier.testTag("exam_question_prompt")
                        )

                        HorizontalDivider(color = colors.divider)

                        when (question.type) {
                            QuestionType.MCQ, QuestionType.TRUE_FALSE -> {
                                val options = question.options.ifEmpty {
                                    if (question.type == QuestionType.TRUE_FALSE) listOf("True", "False") else emptyList()
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    options.forEachIndexed { optIdx, option ->
                                        val chosen = currentAnswer.equals(option, ignoreCase = true)
                                        val optionBg by animateColorAsState(
                                            targetValue = if (chosen) colors.goldChipBg else colors.surfaceSubtle,
                                            animationSpec = tween(180),
                                            label = "exam_opt_bg_${question.id}_$optIdx"
                                        )
                                        val optionBorder by animateColorAsState(
                                            targetValue = if (chosen) GoldPrimary else colors.divider,
                                            animationSpec = tween(180),
                                            label = "exam_opt_border_${question.id}_$optIdx"
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = optionBg,
                                            border = BorderStroke(if (chosen) 1.5.dp else 1.dp, optionBorder),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 52.dp)
                                                .clickable { viewModel.selectAnswer(question.id, option) }
                                                .testTag("exam_option_${question.id}_$optIdx")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                RadioButton(
                                                    selected = chosen,
                                                    onClick = { viewModel.selectAnswer(question.id, option) },
                                                    colors = RadioButtonDefaults.colors(
                                                        selectedColor = colors.brandHeading,
                                                        unselectedColor = colors.textSecondary
                                                    )
                                                )
                                                Text(
                                                    text = option,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Normal
                                                    ),
                                                    color = colors.textPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            QuestionType.SHORT_ANSWER -> {
                                OutlinedTextField(
                                    value = currentAnswer,
                                    onValueChange = { viewModel.selectAnswer(question.id, it) },
                                    label = { Text("Your Answer") },
                                    placeholder = { Text("Type your answer clearly…") },
                                    minLines = 3,
                                    maxLines = 6,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = colors.brandHeading,
                                        unfocusedBorderColor = colors.divider,
                                        focusedLabelColor = colors.brandHeading,
                                        unfocusedLabelColor = colors.textSecondary,
                                        focusedTextColor = colors.textPrimary,
                                        unfocusedTextColor = colors.textPrimary,
                                        cursorColor = colors.brandHeading
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("exam_short_answer_${question.id}")
                                )
                            }
                        }
                    }
                }
            }
        }

        Surface(
            color = colors.cardSurface,
            shadowElevation = if (colors.isDark) 0.dp else 4.dp,
            border = BorderStroke(1.dp, colors.divider),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = viewModel::previousQuestion,
                        enabled = currentIdx > 0 && !state.isSubmitting,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.divider),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.brandHeading),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("exam_prev_button")
                    ) {
                        Text("Previous")
                    }

                    if (currentIdx < session.questions.lastIndex) {
                        Button(
                            onClick = viewModel::nextQuestion,
                            enabled = !state.isSubmitting,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = GoldBright),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("exam_next_button")
                        ) {
                            Text("Next Question", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = viewModel::requestSubmit,
                            enabled = !state.isSubmitting,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = NavyDeep),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("exam_review_submit_button")
                        ) {
                            if (state.isSubmitting) {
                                CircularProgressIndicator(color = NavyDeep, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Submitting…")
                            } else {
                                Text("Review & Submit", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
