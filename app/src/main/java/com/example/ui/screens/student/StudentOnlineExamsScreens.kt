package com.example.ui.screens.student

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.network.AnnouncementTimeUtils
import com.example.core.network.OnlineExam
import com.example.core.network.OnlineExamStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateCard
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavySurface
import com.example.ui.theme.PureWhite

@Composable
fun StudentOnlineExamsListScreen(
    viewModel: StudentExamViewModel,
    onBack: (() -> Unit)? = null,
    onOpenExamRunner: () -> Unit,
    onOpenResults: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = AcademyTheme.colors
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val filteredExams = state.filteredExams()
    val activeCount = state.exams.count {
        val st = it.effectiveStatus(nowMs)
        st == OnlineExamStatus.AVAILABLE || st == OnlineExamStatus.IN_PROGRESS
    }
    val upcomingCount = state.exams.count { it.effectiveStatus(nowMs) == OnlineExamStatus.UPCOMING }
    val completedCount = state.exams.count {
        val st = it.effectiveStatus(nowMs)
        st == OnlineExamStatus.SUBMITTED || st == OnlineExamStatus.CLOSED
    }

    LaunchedEffect(upcomingCount) {
        if (upcomingCount > 0) {
            while (true) {
                kotlinx.coroutines.delay(1000L)
                nowMs = System.currentTimeMillis()
            }
        }
    }

    state.previewExam?.let { preview ->
        ExamInstructionsDialog(
            exam = preview,
            isStarting = state.isStartingExam && state.startingExamId == preview.id,
            onDismiss = viewModel::dismissExamInstructions,
            onBeginExam = {
                viewModel.startOrResumeExam(preview.id) {
                    onOpenExamRunner()
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.pageBackground)
    ) {
        StudentTopBar(
            eyebrow = "EXAMINATIONS",
            title = "My Examinations",
            onBack = onBack,
            isRefreshing = state.isLoadingExams,
            onRefresh = viewModel::loadExams
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .testTag("student_online_exams_list"),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.Transparent,
                        shadowElevation = 0.dp,
                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .clickable(onClick = onOpenResults)
                            .testTag("open_exam_results_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(com.example.ui.theme.NavyElevated, NavyDeep)
                                    )
                                )
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(GoldPrimary.copy(alpha = 0.16f), androidx.compose.foundation.shape.CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.EmojiEvents,
                                        contentDescription = "Published exam results",
                                        tint = GoldBright,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                                Column {
                                    Text("Exam Results", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                                    Text("Scores & feedback", style = MaterialTheme.typography.bodySmall, color = GoldBright)
                                }
                            }
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "View results", tint = GoldBright)
                        }
                    }
                }

                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(StudentExamFilter.entries) { filter ->
                            val count = when (filter) {
                                StudentExamFilter.ALL -> state.exams.size
                                StudentExamFilter.ACTIVE -> activeCount
                                StudentExamFilter.UPCOMING -> upcomingCount
                                StudentExamFilter.COMPLETED -> completedCount
                            }
                            FilterChip(
                                selected = state.selectedFilter == filter,
                                onClick = { viewModel.selectFilter(filter) },
                                label = { Text("${filter.label} ($count)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NavyDeep,
                                    selectedLabelColor = GoldBright,
                                    containerColor = colors.cardSurface,
                                    labelColor = colors.textPrimary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = state.selectedFilter == filter,
                                    borderColor = colors.divider,
                                    selectedBorderColor = GoldPrimary.copy(alpha = 0.7f)
                                ),
                                modifier = Modifier.testTag("student_exam_filter_${filter.name.lowercase()}")
                            )
                        }
                    }
                }

                if (!state.startError.isNullOrBlank()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.errorBg,
                            border = BorderStroke(1.dp, colors.errorFg.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("online_exam_start_error")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = colors.errorFg)
                                Text(state.startError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = colors.errorFg, modifier = Modifier.weight(1f))
                                TextButton(onClick = viewModel::clearStartError) {
                                    Text("Dismiss", color = colors.errorFg)
                                }
                            }
                        }
                    }
                }

                when {
                    state.isLoadingExams && state.exams.isEmpty() -> {
                        item { LoadingStateCard("Loading examinations…") }
                    }
                    state.examsError != null && state.exams.isEmpty() -> {
                        item {
                            ErrorStateCard(message = state.examsError.orEmpty(), onRetry = viewModel::loadExams)
                        }
                    }
                    state.exams.isEmpty() -> {
                        item {
                            EmptyStateCard(
                                title = "No Online Exams Yet",
                                subtitle = "Scheduled exams for your belt will appear here.",
                                icon = Icons.Default.School,
                                actionLabel = "View Results",
                                onAction = onOpenResults,
                                modifier = Modifier.testTag("student_online_exams_empty")
                            )
                        }
                    }
                    filteredExams.isEmpty() -> {
                        item {
                            EmptyStateCard(
                                title = "No ${state.selectedFilter.label} Exams",
                                subtitle = "Try another filter tab or refresh.",
                                icon = Icons.Default.School,
                                actionLabel = "Show All",
                                onAction = { viewModel.selectFilter(StudentExamFilter.ALL) },
                                modifier = Modifier.testTag("student_online_exams_filtered_empty")
                            )
                        }
                    }
                    else -> {
                        if (state.examsError != null) {
                            item { ErrorStateCard(message = state.examsError.orEmpty(), onRetry = viewModel::loadExams) }
                        }
                        items(filteredExams, key = { it.id }) { exam ->
                            OnlineExamCatalogCard(
                                exam = exam,
                                nowMs = nowMs,
                                isStarting = state.isStartingExam && state.startingExamId == exam.id,
                                onStartOrResume = {
                                    if (exam.effectiveStatus(nowMs) == OnlineExamStatus.IN_PROGRESS) {
                                        viewModel.startOrResumeExam(exam.id) { onOpenExamRunner() }
                                    } else {
                                        viewModel.openExamInstructions(exam)
                                    }
                                },
                                onOpenResults = onOpenResults
                            )
                        }
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.cardSurface,
                        border = BorderStroke(1.dp, colors.divider),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(18.dp))
                            Text(
                                text = "In-person belt promotion grading fees & hall schedules (when applicable) are confirmed by Academy Administration at the Dojang.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExamInstructionsDialog(
    exam: OnlineExam,
    isStarting: Boolean,
    onDismiss: () -> Unit,
    onBeginExam: () -> Unit
) {
    val colors = AcademyTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        containerColor = colors.cardSurface,
        titleContentColor = colors.brandHeading,
        textContentColor = colors.textPrimary,
        modifier = Modifier.testTag("exam_instructions_dialog"),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = exam.category.ifBlank { "ONLINE EXAMINATION" }.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = GoldPrimary
                )
                Text(exam.title, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surfaceSubtle,
                    border = BorderStroke(1.dp, colors.divider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Eligibility: ${exam.eligibilitySummary()}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.brandHeading
                        )
                        Text(
                            text = "${exam.durationMinutes} min • ${exam.totalQuestions} Qs • Pass ${exam.passingMarks}/${exam.totalMarks}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = colors.textPrimary
                        )
                        if (exam.startAt.isNotBlank() || exam.closeAt.isNotBlank()) {
                            val opens = AnnouncementTimeUtils.formatDisplayTimestamp(exam.startAt).ifBlank { "Open Now" }
                            val closes = AnnouncementTimeUtils.formatDisplayTimestamp(exam.closeAt).ifBlank { "Open" }
                            Text("Window: $opens – $closes", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                        }
                    }
                }

                Text("Instructions", style = MaterialTheme.typography.labelLarge, color = colors.brandHeading)
                Text(
                    text = exam.instructions.ifBlank { "Answer each question and review before submitting." },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textPrimary
                )

                Surface(shape = RoundedCornerShape(10.dp), color = colors.infoBg, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = colors.infoFg, modifier = Modifier.size(16.dp))
                        Text("Timer starts on Begin. Answers auto-save.", style = MaterialTheme.typography.labelSmall, color = colors.infoFg)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onBeginExam,
                enabled = !isStarting,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = GoldBright),
                modifier = Modifier.heightIn(min = 48.dp).testTag("confirm_begin_exam_button")
            ) {
                if (isStarting) {
                    CircularProgressIndicator(color = GoldBright, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Starting…")
                } else {
                    Text("Begin Examination", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isStarting,
                colors = ButtonDefaults.textButtonColors(contentColor = colors.brandHeading),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel", fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
private fun OnlineExamCatalogCard(
    exam: OnlineExam,
    nowMs: Long,
    isStarting: Boolean,
    onStartOrResume: () -> Unit,
    onOpenResults: () -> Unit
) {
    val colors = AcademyTheme.colors
    val effectiveStatus = exam.effectiveStatus(nowMs)
    val (badgeBg, badgeFg) = when (effectiveStatus) {
        OnlineExamStatus.AVAILABLE -> colors.infoBg to colors.infoFg
        OnlineExamStatus.IN_PROGRESS -> colors.warningBg to colors.warningFg
        OnlineExamStatus.SUBMITTED -> colors.successBg to colors.successFg
        OnlineExamStatus.UPCOMING -> colors.goldChipBg to colors.goldChipFg
        OnlineExamStatus.CLOSED -> colors.surfaceSubtle to colors.textSecondary
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, colors.divider),
        modifier = Modifier.fillMaxWidth().testTag("online_exam_card_${exam.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(exam.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Text(
                        text = listOfNotNull(
                            exam.category.takeIf { it.isNotBlank() },
                            exam.targetBelt.takeIf { it.isNotBlank() }
                        ).joinToString(" • "),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.brandHeading
                    )
                }
                Surface(shape = RoundedCornerShape(50), color = badgeBg) {
                    Text(
                        text = effectiveStatus.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(shape = RoundedCornerShape(50), color = colors.successBg) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.Verified, contentDescription = null, tint = colors.successFg, modifier = Modifier.size(13.dp))
                        Text("Eligible: ${exam.eligibilitySummary()}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = colors.successFg)
                    }
                }
            }

            if (exam.instructions.isNotBlank()) {
                Text(
                    text = exam.instructions,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExamMetaBadge("${exam.durationMinutes} min")
                if (exam.totalQuestions > 0) ExamMetaBadge("${exam.totalQuestions} Qs")
                ExamMetaBadge("Pass ${exam.passingMarks}/${exam.totalMarks}")
            }

            if (exam.startAt.isNotBlank() || exam.closeAt.isNotBlank()) {
                val opensFormatted = AnnouncementTimeUtils.formatDisplayTimestamp(exam.startAt)
                val closesFormatted = AnnouncementTimeUtils.formatDisplayTimestamp(exam.closeAt)
                val windowText = listOfNotNull(
                    opensFormatted.takeIf { it.isNotBlank() }?.let { "Opens: $it" },
                    closesFormatted.takeIf { it.isNotBlank() }?.let { "Closes: $it" }
                ).joinToString(" • ")
                Text(
                    text = windowText,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
            }

            when (effectiveStatus) {
                OnlineExamStatus.AVAILABLE, OnlineExamStatus.IN_PROGRESS -> {
                    Button(
                        onClick = onStartOrResume,
                        enabled = !isStarting,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = GoldBright),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("start_exam_button_${exam.id}")
                    ) {
                        if (isStarting) {
                            CircularProgressIndicator(color = GoldBright, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Opening Examination…")
                        } else {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (effectiveStatus == OnlineExamStatus.IN_PROGRESS) "Resume Examination" else "Instructions & Start",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                OnlineExamStatus.SUBMITTED -> {
                    OutlinedButton(
                        onClick = onOpenResults,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.successFg.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.successFg),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("exam_submitted_view_results_${exam.id}")
                    ) {
                        Icon(Icons.Default.TaskAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Submitted • View Published Results")
                    }
                }
                OnlineExamStatus.UPCOMING -> {
                    val opensText = AnnouncementTimeUtils.formatDisplayTimestamp(exam.startAt)
                    val startEpochMs = AnnouncementTimeUtils.parseTimestampEpochMs(exam.startAt)
                    val countdownText = startEpochMs?.let { formatUpcomingExamCountdown(it - nowMs) }
                    Surface(shape = RoundedCornerShape(10.dp), color = colors.goldChipBg, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(10.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Schedule, contentDescription = null, tint = colors.goldChipFg, modifier = Modifier.size(16.dp))
                                Text(
                                    text = if (opensText.isNotBlank()) "Opens $opensText" else "Scheduled soon",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.goldChipFg
                                )
                            }
                            if (!countdownText.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = NavyDeep,
                                    modifier = Modifier.testTag("exam_upcoming_countdown_${exam.id}")
                                ) {
                                    Text(
                                        text = countdownText,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                                        color = GoldBright,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                OnlineExamStatus.CLOSED -> {
                    val closedText = AnnouncementTimeUtils.formatDisplayTimestamp(exam.closeAt)
                    Surface(shape = RoundedCornerShape(10.dp), color = colors.surfaceSubtle, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (closedText.isNotBlank()) "Closed on $closedText" else "Examination window closed.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExamMetaBadge(label: String) {
    val colors = AcademyTheme.colors
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = colors.surfaceSubtle,
        border = BorderStroke(1.dp, colors.divider)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Medium),
            color = colors.brandHeading,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

private fun formatUpcomingExamCountdown(diffMs: Long): String? {
    if (diffMs <= 0L) return null
    val totalSeconds = diffMs / 1000L
    val days = totalSeconds / 86_400L
    val hours = (totalSeconds % 86_400L) / 3600L
    val mins = (totalSeconds % 3600L) / 60L
    val secs = totalSeconds % 60L
    return when {
        days > 0L -> "In ${days}d ${hours}h"
        hours > 0L -> "In ${hours}h ${mins}m"
        else -> "In ${mins}m ${secs}s"
    }
}
