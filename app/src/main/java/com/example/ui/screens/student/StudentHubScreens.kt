package com.example.ui.screens.student

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Grade
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.LocalAcademyText
import com.example.ui.components.AcademyBadgeTone
import com.example.ui.components.AcademyEmptyState
import com.example.ui.components.AcademyHeroNavyCard
import com.example.ui.components.AcademyMetricTile
import com.example.ui.components.AcademyNavigationRow
import com.example.ui.components.AcademyProgressBar
import com.example.ui.components.AcademySectionHeader
import com.example.ui.components.BeltBadge
import com.example.ui.components.BeltConstants
import com.example.ui.components.TaekwondoBeltGraphic
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.GoldBright
import com.example.ui.theme.PureWhite

@Composable
fun StudentTrainingHubScreen(
    viewModel: StudentPortalViewModel,
    onOpenAttendance: () -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenLearningCentre: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val text = LocalAcademyText.current
    val colors = AcademyTheme.colors
    val portal = state.portalData
    val records = portal?.attendanceRecords.orEmpty()
    val presentCount = records.count {
        it.status.equals("present", ignoreCase = true) || it.status.equals("late", ignoreCase = true)
    }
    val attendancePct = if (records.isNotEmpty()) "${((presentCount * 100f) / records.size).toInt()}%" else "—"
    val scheduleItems = portal?.trainingSchedule.orEmpty()
    val groupName = portal?.student?.trainingGroup?.takeIf { it.isNotBlank() } ?: "Assigned Group"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.pageBackground)
    ) {
        StudentTopBar(
            eyebrow = "ACADEMY TRAINING",
            title = text.navTraining,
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
                    .testTag("student_training_hub_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    AcademyHeroNavyCard {
                        Text(
                            text = "TRAINING",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = GoldBright
                        )
                        Text(
                            text = groupName,
                            style = MaterialTheme.typography.titleLarge,
                            color = PureWhite
                        )
                    }
                }

                item {
                    AcademyNavigationRow(
                        title = text.trainingSchedule,
                        subtitle = "Weekly classes & hall",
                        icon = Icons.Default.CalendarMonth,
                        badgeText = if (scheduleItems.isNotEmpty()) "${scheduleItems.size}" else null,
                        badgeTone = AcademyBadgeTone.INFO,
                        onClick = onOpenSchedule,
                        modifier = Modifier.testTag("student_training_schedule_card")
                    )
                }

                item {
                    AcademyNavigationRow(
                        title = text.learningCentre,
                        subtitle = "Poomsae & exam guide",
                        icon = Icons.Default.MenuBook,
                        badgeText = "9 Topics",
                        badgeTone = AcademyBadgeTone.GOLD,
                        onClick = onOpenLearningCentre,
                        modifier = Modifier.testTag("student_training_learning_card")
                    )
                }
            }
        }
    }
}

@Composable
fun StudentProgressHubScreen(
    viewModel: StudentPortalViewModel,
    examViewModel: StudentExamViewModel,
    onOpenBeltProgress: () -> Unit,
    onOpenOnlineExams: () -> Unit,
    onOpenExamResults: () -> Unit,
    onOpenAchievements: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val examState by examViewModel.uiState.collectAsStateWithLifecycle()
    val text = LocalAcademyText.current
    val colors = AcademyTheme.colors
    val portal = state.portalData
    val currentBelt = portal?.student?.belt?.takeIf { it.isNotBlank() } ?: "White Belt"
    val examCount = examState.exams.size
    val resultsCount = portal?.examResults?.size ?: 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.pageBackground)
    ) {
        StudentTopBar(
            eyebrow = "GROWTH & GRADING",
            title = text.navProgress,
            isRefreshing = state.isRefreshing,
            onRefresh = {
                viewModel.loadPortal(isRefresh = true)
                examViewModel.loadExams()
            }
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
                    .widthIn(max = 680.dp)
                    .testTag("student_progress_hub_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    AcademySectionHeader(title = "Progress & Assessments")
                }

                item {
                    AcademyNavigationRow(
                        title = text.beltRank,
                        subtitle = currentBelt,
                        icon = Icons.Default.MilitaryTech,
                        badgeText = "View List",
                        badgeTone = AcademyBadgeTone.GOLD,
                        onClick = onOpenBeltProgress,
                        modifier = Modifier.testTag("student_progress_belt_card")
                    )
                }

                item {
                    AcademyNavigationRow(
                        title = text.onlineExams,
                        subtitle = "Active theory exams",
                        icon = Icons.Default.School,
                        badgeText = if (examCount > 0) "$examCount active" else null,
                        badgeTone = AcademyBadgeTone.INFO,
                        onClick = onOpenOnlineExams,
                        modifier = Modifier.testTag("student_progress_exams_card")
                    )
                }

                item {
                    AcademyNavigationRow(
                        title = text.examResults,
                        subtitle = "Scores & pass status",
                        icon = Icons.Default.Grade,
                        badgeText = if (resultsCount > 0) "$resultsCount" else null,
                        badgeTone = AcademyBadgeTone.SUCCESS,
                        onClick = onOpenExamResults,
                        modifier = Modifier.testTag("student_progress_results_card")
                    )
                }

                item {
                    AcademyNavigationRow(
                        title = text.achievements,
                        subtitle = "Certificates & honors",
                        icon = Icons.Default.EmojiEvents,
                        onClick = onOpenAchievements,
                        modifier = Modifier.testTag("student_progress_achievements_card")
                    )
                }
            }
        }
    }
}

@Composable
fun StudentLearningCentreRoutePlaceholder(
    onBack: () -> Unit
) {
    val text = LocalAcademyText.current
    val colors = AcademyTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.pageBackground)
    ) {
        StudentTopBar(
            eyebrow = "CURRICULUM",
            title = text.learningCentre,
            onBack = onBack
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp)
                    .padding(16.dp)
            ) {
                AcademyEmptyState(
                    title = text.learningCentre,
                    subtitle = "9 Taekwondo curriculum modules (Poomsae, Basic Kicks, Sparring Rules, Exam Prep) are scheduled for Phase 5 integration.",
                    icon = Icons.Default.MenuBook,
                    modifier = Modifier.testTag("student_learning_centre_container")
                )
            }
        }
    }
}
