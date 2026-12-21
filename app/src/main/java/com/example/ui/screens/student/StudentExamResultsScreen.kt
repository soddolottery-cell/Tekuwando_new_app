package com.example.ui.screens.student

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.network.AnnouncementTimeUtils
import com.example.core.network.StudentExamResult
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateCard
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.PureWhite

@Composable
fun StudentExamResultsScreen(
    viewModel: StudentPortalViewModel,
    onBack: (() -> Unit)? = null,
    onOpenOnlineExams: (() -> Unit)? = null
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = AcademyTheme.colors
    val results = state.allExamResults()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.pageBackground)
    ) {
        StudentTopBar(
            eyebrow = "OFFICIAL GRADEBOOK",
            title = "Examination Results",
            onBack = onBack,
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.loadPortal(isRefresh = true) }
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
                    .testTag("student_exam_results_list"),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (onOpenOnlineExams != null) {
                    item {
                        OutlinedButton(
                            onClick = onOpenOnlineExams,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, colors.brandHeading.copy(alpha = 0.4f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.brandHeading),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("results_to_online_exams_button")
                        ) {
                            Icon(Icons.Default.School, contentDescription = null, tint = colors.brandHeading)
                            Spacer(Modifier.width(8.dp))
                            Text("Take / Resume Online Exams", color = colors.brandHeading, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                when {
                    state.isLoading && state.portalData == null -> {
                        item { LoadingStateCard("Loading results…") }
                    }
                    state.errorMessage != null && state.portalData == null && results.isEmpty() -> {
                        item {
                            ErrorStateCard(
                                message = state.errorMessage.orEmpty(),
                                onRetry = { viewModel.loadPortal(isRefresh = true) }
                            )
                        }
                    }
                    results.isEmpty() -> {
                        item {
                            StudentEmptyStateCard(
                                icon = Icons.Default.EmojiEvents,
                                title = "No Published Results Yet",
                                description = "Published grades and coach grading remarks appear here.",
                                testTag = "student_exams_empty_card"
                            )
                        }
                    }
                    else -> {
                        item {
                            ExamGradebookSummaryCard(results = results)
                        }
                        items(results, key = { it.id.ifBlank { "${it.examTitle}_${it.date}" } }) { res ->
                            PublishedExamResultCard(result = res)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExamGradebookSummaryCard(results: List<StudentExamResult>) {
    val passedCount = results.count { res ->
        res.passed == true || res.result.equals("pass", ignoreCase = true) || res.result.equals("passed", ignoreCase = true)
    }
    val percentages = results.mapNotNull { res ->
        res.percentage ?: if (res.scoreObtained != null && res.totalMarks != null && res.totalMarks > 0.0) {
            (res.scoreObtained / res.totalMarks) * 100.0
        } else null
    }
    val avgPercent = if (percentages.isNotEmpty()) percentages.average().toInt().coerceIn(0, 100) else null
    val animatedAvg by animateFloatAsState(
        targetValue = (avgPercent?.toFloat()?.div(100f) ?: (passedCount.toFloat() / results.size.coerceAtLeast(1).toFloat())).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "exam_gradebook_avg"
    )

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = NavyDeep),
        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.28f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("exam_results_summary_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(colors = listOf(NavyElevated, NavyDeep)))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "ACADEMIC PERFORMANCE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = GoldBright
                    )
                    Text(
                        text = "$passedCount of ${results.size} Examination${if (results.size == 1) "" else "s"} Passed",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = PureWhite
                    )
                }
                if (avgPercent != null) {
                    Surface(shape = RoundedCornerShape(10.dp), color = NavyElevated) {
                        Text(
                            text = "Avg $avgPercent%",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = GoldBright,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
            LinearProgressIndicator(
                progress = { animatedAvg },
                color = GoldBright,
                trackColor = PureWhite.copy(alpha = 0.2f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
            )
        }
    }
}

@Composable
private fun PublishedExamResultCard(result: StudentExamResult) {
    val colors = AcademyTheme.colors
    val passedFlag = result.passed ?: when {
        result.result.equals("pass", ignoreCase = true) ||
            result.result.equals("passed", ignoreCase = true) -> true
        result.result.equals("fail", ignoreCase = true) ||
            result.result.equals("failed", ignoreCase = true) -> false
        result.scoreObtained != null && result.passingMarks != null -> result.scoreObtained >= result.passingMarks
        else -> null
    }

    val (statusLabel, badgeBg, badgeFg) = when (passedFlag) {
        true -> Triple("PASS", colors.successBg, colors.successFg)
        false -> Triple("FAIL", colors.errorBg, colors.errorFg)
        null -> Triple(result.result.ifBlank { "PUBLISHED" }.uppercase(), colors.goldChipBg, colors.goldChipFg)
    }

    val scoreFraction = (
        result.percentage?.div(100.0)
            ?: if (result.scoreObtained != null && result.totalMarks != null && result.totalMarks > 0.0) {
                result.scoreObtained / result.totalMarks
            } else null
        )?.toFloat()?.coerceIn(0f, 1f)

    val animatedScoreFraction by animateFloatAsState(
        targetValue = scoreFraction ?: 0f,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "exam_result_score_bar_${result.id}"
    )

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, colors.divider),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("exam_result_card_${result.id}")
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
                    Text(result.examTitle, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    val sub = listOfNotNull(
                        result.examCategory.takeIf { it.isNotBlank() },
                        result.targetBelt.takeIf { it.isNotBlank() }?.let { "Target: $it" }
                    ).joinToString(" • ")
                    if (sub.isNotBlank()) {
                        Text(sub, style = MaterialTheme.typography.bodySmall, color = colors.brandHeading)
                    }
                }
                Surface(shape = RoundedCornerShape(50), color = badgeBg) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            if (result.studentName.isNotBlank() || result.studentId.isNotBlank()) {
                Text(
                    text = listOfNotNull(
                        result.studentName.takeIf { it.isNotBlank() },
                        result.studentId.takeIf { it.isNotBlank() }
                    ).joinToString(" • "),
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = colors.textSecondary
                )
            }

            val scoreDisplay = when {
                result.scoreObtained != null && result.totalMarks != null -> {
                    val s = if (result.scoreObtained % 1.0 == 0.0) result.scoreObtained.toInt().toString() else result.scoreObtained.toString()
                    val t = if (result.totalMarks % 1.0 == 0.0) result.totalMarks.toInt().toString() else result.totalMarks.toString()
                    "$s / $t"
                }
                result.score.isNotBlank() -> result.score
                else -> null
            }

            if (scoreDisplay != null || result.percentage != null || result.passingMarks != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surfaceSubtle,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Score", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                Text(
                                    text = scoreDisplay ?: "Recorded",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = colors.brandHeading
                                )
                            }
                            if (result.percentage != null) {
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Percentage", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                    Text(
                                        text = "${result.percentage.toInt()}%",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = badgeFg
                                    )
                                }
                            }
                            if (result.passingMarks != null) {
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Passing", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                    Text(
                                        text = "${result.passingMarks.toInt()}",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = colors.textPrimary
                                    )
                                }
                            }
                        }
                        if (scoreFraction != null) {
                            LinearProgressIndicator(
                                progress = { animatedScoreFraction },
                                color = badgeFg,
                                trackColor = colors.divider,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(50))
                            )
                        }
                    }
                }
            }

            if (result.examinerComments.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.goldChipBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Coach / Examiner Feedback: ${result.examinerComments}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.goldChipFg,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            val datesMeta = listOfNotNull(
                result.date.takeIf { it.isNotBlank() }?.let { "Exam Date: ${AnnouncementTimeUtils.formatReadableDate(it)}" },
                result.examiner.takeIf { it.isNotBlank() }?.let { "Examiner: $it" },
                result.publishedAt.takeIf { it.isNotBlank() }?.let { "Published: ${AnnouncementTimeUtils.formatReadableDate(it)}" }
            ).joinToString(" • ")
            if (datesMeta.isNotBlank()) {
                Text(datesMeta, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
            }
        }
    }
}
