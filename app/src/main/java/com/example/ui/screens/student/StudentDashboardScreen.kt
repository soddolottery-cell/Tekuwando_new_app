package com.example.ui.screens.student

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.LocalAcademyLanguage
import com.example.core.network.BillingCycleStatus
import com.example.core.network.OnlineExamStatus
import com.example.ui.components.AcademyDashboardSkeleton
import com.example.ui.components.AcademyErrorState
import com.example.ui.components.AcademyOfflineBanner
import com.example.ui.components.BeltConstants
import com.example.ui.theme.AcademyTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentDashboardScreen(
    viewModel: StudentPortalViewModel,
    fallbackName: String,
    fallbackStudentId: String,
    onOpenProfile: () -> Unit,
    onOpenBeltProgress: () -> Unit,
    onOpenFeeStatus: () -> Unit,
    onOpenSubmitPayment: () -> Unit,
    onOpenPaymentHistory: () -> Unit,
    onOpenAttendance: () -> Unit,
    onOpenOnlineExams: () -> Unit,
    onOpenExams: () -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenAnnouncements: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAccountSettings: () -> Unit,
    onOpenChangePassword: () -> Unit,
    onOpenAchievements: () -> Unit = {},
    onOpenLearningCentre: () -> Unit = {},
    onOpenCoach: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val ethEnabled by viewModel.ethiopianCalendarEnabled.collectAsStateWithLifecycle()
    val language = LocalAcademyLanguage.current
    val colors = rememberDojoProfileColors()
    val extColors = AcademyTheme.colors
    val haptics = LocalHapticFeedback.current
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())

    var showMoreSheet by remember { mutableStateOf(false) }
    var wasRefreshing by remember { mutableStateOf(false) }

    // Subtle haptic feedback when pull-to-refresh finishes
    LaunchedEffect(state.isRefreshing) {
        if (wasRefreshing && !state.isRefreshing) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        wasRefreshing = state.isRefreshing
    }

    val portal = state.portalData
    val student = portal?.student
    val displayName = student?.fullName?.takeIf { it.isNotBlank() && it != "Unnamed Student" } ?: fallbackName
    val firstName = studentFirstName(displayName)
    val studentId = student?.studentId?.takeIf { it.isNotBlank() } ?: fallbackStudentId
    val unreadNotifs = state.unreadNotificationCount()
    val billingState = state.currentBillingState()

    val currentBelt = student?.belt?.takeIf { it.isNotBlank() } ?: "White Belt"
    val beltAccent = remember(currentBelt, colors.isDark) {
        resolveDojoBeltAccent(currentBelt, colors.isDark)
    }
    val beltIdx = BeltConstants.belts.indexOfFirst {
        it.equals(currentBelt, ignoreCase = true) ||
            currentBelt.lowercase().contains(it.substringBefore(" ").lowercase())
    }.coerceAtLeast(0)
    val nextBelt = BeltConstants.belts.getOrNull(beltIdx + 1)

    val attendanceRecords = portal?.attendanceRecords.orEmpty()
    val attendedCount = attendanceRecords.count {
        it.status.equals("present", ignoreCase = true) ||
            it.status.equals("late", ignoreCase = true)
    }
    val nextExam = state.onlineExams.firstOrNull { exam ->
        val effective = exam.effectiveStatus(state.clockMillis)
        exam.isBeltMatch(currentBelt) &&
            (effective == OnlineExamStatus.AVAILABLE ||
                effective == OnlineExamStatus.IN_PROGRESS ||
                effective == OnlineExamStatus.UPCOMING)
    }
    val nextTraining = remember(portal?.trainingSchedule) {
        val schedule = portal?.trainingSchedule.orEmpty()
        schedule.firstOrNull { !it.status.equals("cancelled", ignoreCase = true) } ?: schedule.firstOrNull()
    }
    val announcements = portal?.announcements.orEmpty().take(2)

    // Priority "Up next" strip (only shown when genuinely relevant)
    val upNextAction = remember(billingState.status, nextExam, nextTraining) {
        when {
            billingState.status == BillingCycleStatus.UNPAID -> Triple(
                "Fee due" to (billingState.periodLabel.ifBlank { "This month" }),
                billingState.feeAmount?.let { "${it.toInt()} ${billingState.currency}" } ?: "Monthly tuition",
                "Pay now" to onOpenSubmitPayment
            )
            nextExam != null -> Triple(
                "Upcoming exam" to "${nextExam.durationMinutes} min",
                nextExam.title,
                "Open" to onOpenOnlineExams
            )
            nextTraining != null -> Triple(
                "Next class" to listOf(nextTraining.dayOfWeek.take(3), nextTraining.timeRange)
                    .filter { it.isNotBlank() }
                    .joinToString(" · "),
                nextTraining.groupName.ifBlank { nextTraining.category.ifBlank { "Taekwondo training" } },
                "Schedule" to onOpenSchedule
            )
            else -> null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .nestedScroll(scrollBehavior.nestedScrollConnection)
    ) {
        // 1. M3 collapsing small TopAppBar (avatar -> Profile, single bell, no refresh icon)
        StudentHomeTopAppBar(
            greeting = timeOfDayGreeting(language),
            firstName = firstName,
            fullName = displayName,
            studentId = studentId,
            photoUrl = portal?.profilePhotoUrl.orEmpty(),
            ethiopianDateLabel = if (ethEnabled) state.ethiopianCalendar?.formattedDate else null,
            unreadNotifs = unreadNotifs,
            beltAccent = beltAccent,
            colors = colors,
            scrollBehavior = scrollBehavior,
            onOpenProfile = onOpenProfile,
            onOpenNotifications = onOpenNotifications
        )

        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.loadPortal(isRefresh = true) },
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
                    .testTag("student_dashboard_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (state.isLoading && portal == null) {
                    item { AcademyDashboardSkeleton() }
                } else if (state.errorMessage != null && portal == null) {
                    item {
                        AcademyErrorState(
                            message = "Couldn't load your progress. Pull down to try again.",
                            onRetry = { viewModel.loadPortal(isRefresh = true) }
                        )
                    }
                } else {
                    if (!state.errorMessage.isNullOrBlank()) {
                        item {
                            AcademyOfflineBanner(
                                subtitle = "You're offline. Showing saved data",
                                onRetry = { viewModel.loadPortal(isRefresh = true) }
                            )
                        }
                    }

                    // a) "Up next" strip (only when genuinely relevant)
                    if (upNextAction != null) {
                        val (metaPair, titleText, ctaPair) = upNextAction
                        item {
                            UpNextStrip(
                                label = metaPair.first,
                                title = titleText,
                                meta = metaPair.second,
                                actionLabel = ctaPair.second.let { ctaPair.first },
                                isUrgent = billingState.status == BillingCycleStatus.UNPAID && metaPair.first == "Fee due",
                                colors = colors,
                                onClick = ctaPair.second
                            )
                        }
                    }

                    // b) Compact Belt Progress Card (~160dp tall, tonal surface, no big yellow button)
                    item {
                        HomeBeltProgressCard(
                            currentBelt = currentBelt,
                            rankIndex = beltIdx,
                            totalRanks = BeltConstants.belts.size,
                            nextBelt = nextBelt,
                            beltAccent = beltAccent,
                            colors = colors,
                            onOpenBeltJourney = onOpenBeltProgress
                        )
                    }

                    // b2) "From your coach" card routing to Meet Your Coach
                    item {
                        com.example.ui.components.CoachCard(
                            onReadMore = onOpenCoach,
                            palette = com.example.ui.theme.MidnightPalette.of(colors.isDark),
                            modifier = Modifier.testTag("home_coach_card")
                        )
                    }

                    // c) Compact Fee Status Row (no repeated "Paid" words)
                    item {
                        FeeStatusRow(
                            billingState = billingState,
                            colors = colors,
                            onOpenFeeDetails = onOpenFeeStatus,
                            onPayNow = onOpenSubmitPayment
                        )
                    }

                    // d) Shortcuts (2x2 clean tonal grid — no chevron circles, no duplicate bell)
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Shortcuts",
                                style = DojoProfileType.label.copy(letterSpacing = 0.6.sp),
                                color = colors.inkMuted,
                                modifier = Modifier.padding(horizontal = 2.dp)
                            )
                            HomeShortcutsGrid(
                                colors = colors,
                                items = listOf(
                                    HomeShortcutItem(
                                        title = "Exams",
                                        liveStatus = nextExam?.let { "Open · ${it.durationMinutes} min" } ?: "No exams scheduled",
                                        icon = Icons.Rounded.School,
                                        iconTint = extColors.infoFg,
                                        testTag = "student_tile_exams",
                                        onClick = onOpenOnlineExams
                                    ),
                                    HomeShortcutItem(
                                        title = "Attendance",
                                        liveStatus = if (attendanceRecords.isNotEmpty()) {
                                            "$attendedCount of ${attendanceRecords.size} classes"
                                        } else {
                                            "No classes logged"
                                        },
                                        icon = Icons.Rounded.FactCheck,
                                        iconTint = extColors.successFg,
                                        testTag = "student_tile_attendance",
                                        onClick = onOpenAttendance
                                    ),
                                    HomeShortcutItem(
                                        title = "Schedule",
                                        liveStatus = nextTraining?.let {
                                            listOf(it.dayOfWeek.take(3), it.timeRange)
                                                .filter { p -> p.isNotBlank() }
                                                .joinToString(" · ")
                                        } ?: "View timetable",
                                        icon = Icons.Rounded.CalendarMonth,
                                        iconTint = beltAccent.accentText,
                                        testTag = "student_tile_schedule",
                                        onClick = onOpenSchedule
                                    ),
                                    HomeShortcutItem(
                                        title = "More",
                                        liveStatus = if (unreadNotifs > 0) "$unreadNotifs unread alerts" else "Results, guides & sync",
                                        icon = Icons.Rounded.Apps,
                                        iconTint = colors.inkSecondary,
                                        testTag = "student_tile_more",
                                        onClick = { showMoreSheet = true }
                                    )
                                )
                            )
                        }
                    }

                    // e) Optional dojo news / announcements (text-first cards with dates)
                    if (announcements.isNotEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Dojo news",
                                        style = DojoProfileType.label.copy(letterSpacing = 0.6.sp),
                                        color = colors.inkMuted,
                                        modifier = Modifier.padding(horizontal = 2.dp)
                                    )
                                    Text(
                                        text = "See all",
                                        style = DojoProfileType.label,
                                        color = colors.linkTint,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable(onClick = onOpenAnnouncements)
                                            .padding(horizontal = 8.dp, vertical = 14.dp)
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    announcements.forEach { ann ->
                                        DojoAnnouncementCard(
                                            announcement = ann,
                                            colors = colors,
                                            onClick = onOpenAnnouncements
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item { Spacer(Modifier.height(8.dp)) }
                }
            }
        }
    }

    if (showMoreSheet) {
        StudentMoreActionsSheet(
            onDismiss = { showMoreSheet = false },
            onOpenAttendance = onOpenAttendance,
            onOpenExams = onOpenExams,
            onOpenAnnouncements = onOpenAnnouncements,
            onOpenLearningCentre = onOpenLearningCentre,
            onOpenAchievements = onOpenAchievements,
            onOpenAccountSettings = onOpenAccountSettings,
            onRefresh = { viewModel.loadPortal(isRefresh = true) }
        )
    }
}
