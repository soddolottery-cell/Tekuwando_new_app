package com.example.ui.screens.student

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.LocalAcademyLanguage
import com.example.core.i18n.LocalAcademyText
import com.example.core.network.BillingCycleStatus
import com.example.core.network.OnlineExamStatus
import com.example.ui.components.AcademyBadgeTone
import com.example.ui.components.AcademyDashboardSkeleton
import com.example.ui.components.AcademyErrorState
import com.example.ui.components.AcademyHeroNavyCard
import com.example.ui.components.AcademyOfflineBanner
import com.example.ui.components.AcademyProgressBar
import com.example.ui.components.AcademySectionHeader
import com.example.ui.components.AcademyStatusBadge
import com.example.ui.components.BeltBadge
import com.example.ui.components.BeltConstants
import com.example.ui.components.TaekwondoBeltGraphic
import com.example.ui.components.formatCurrency
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.PureWhite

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
    onOpenLearningCentre: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val ethEnabled by viewModel.ethiopianCalendarEnabled.collectAsStateWithLifecycle()
    val language = LocalAcademyLanguage.current
    val text = LocalAcademyText.current
    val colors = AcademyTheme.colors
    val portal = state.portalData
    val student = portal?.student
    val displayName = student?.fullName?.takeIf { it.isNotBlank() && it != "Unnamed Student" } ?: fallbackName
    val firstName = studentFirstName(displayName)
    val studentId = student?.studentId?.takeIf { it.isNotBlank() } ?: fallbackStudentId
    val unreadNotifs = state.unreadNotificationCount()
    val billingState = state.currentBillingState()

    val currentBelt = student?.belt?.takeIf { it.isNotBlank() } ?: "White Belt"
    val beltIdx = BeltConstants.belts.indexOfFirst { it.equals(currentBelt, ignoreCase = true) }.coerceAtLeast(0)
    val nextBelt = BeltConstants.belts.getOrNull(beltIdx + 1) ?: "Mastery"
    val beltProgress = ((beltIdx + 1).toFloat() / BeltConstants.belts.size.toFloat()).coerceIn(0.08f, 1f)

    val nextExam = state.onlineExams.firstOrNull { exam ->
        val effective = exam.effectiveStatus(state.clockMillis)
        exam.isBeltMatch(currentBelt) &&
            (effective == OnlineExamStatus.AVAILABLE ||
                effective == OnlineExamStatus.IN_PROGRESS ||
                effective == OnlineExamStatus.UPCOMING)
    }
    val latestNotif = state.allNotifications().firstOrNull()
    val latestAnnouncement = portal?.announcements?.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.pageBackground)
    ) {
        StudentHomeHeader(
            greeting = timeOfDayGreeting(language),
            firstName = firstName,
            fullName = displayName,
            studentId = studentId,
            photoUrl = portal?.profilePhotoUrl.orEmpty(),
            unreadNotifs = unreadNotifs,
            ethiopianDateLabel = if (ethEnabled) state.ethiopianCalendar?.formattedDate else null,
            isRefreshing = state.isRefreshing,
            onOpenProfile = onOpenProfile,
            onOpenNotifications = onOpenNotifications,
            onRefresh = { viewModel.loadPortal(isRefresh = true) }
        )

        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.loadPortal(isRefresh = true) },
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
                    .testTag("student_dashboard_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (state.isLoading && portal == null) {
                    item { AcademyDashboardSkeleton() }
                } else if (state.errorMessage != null && portal == null) {
                    item {
                        AcademyErrorState(
                            message = state.errorMessage!!,
                            onRetry = { viewModel.loadPortal(isRefresh = true) }
                        )
                    }
                } else {
                    if (!state.errorMessage.isNullOrBlank()) {
                        item {
                            AcademyOfflineBanner(
                                subtitle = state.errorMessage,
                                onRetry = { viewModel.loadPortal(isRefresh = true) }
                            )
                        }
                    }

                    // 1. Belt Progress Hero Card
                    item {
                        AcademyHeroNavyCard(
                            modifier = Modifier
                                .clickable(onClick = onOpenBeltProgress)
                                .testTag("dashboard_belt_hero_card")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "BELT PROGRESS",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = GoldBright
                                    )
                                    Text(
                                        text = currentBelt,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = PureWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BeltBadge(belt = currentBelt)
                            }

                            TaekwondoBeltGraphic(
                                belt = currentBelt,
                                height = 14.dp,
                                modifier = Modifier.fillMaxWidth()
                            )

                            AcademyProgressBar(
                                progress = beltProgress,
                                label = "Next: $nextBelt",
                                valueLabel = "Rank ${beltIdx + 1}/${BeltConstants.belts.size}",
                                fillColor = GoldPrimary
                            )
                        }
                    }

                    // 2. Single Monthly Fee Card
                    item {
                        val (badgeTone, badgeText) = when (billingState.status) {
                            BillingCycleStatus.PAID -> AcademyBadgeTone.SUCCESS to "PAID"
                            BillingCycleStatus.PENDING -> AcademyBadgeTone.WARNING to "PENDING"
                            BillingCycleStatus.UNPAID -> AcademyBadgeTone.ERROR to "UNPAID"
                        }
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            border = BorderStroke(1.dp, colors.divider),
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateContentSize()
                                .clickable(onClick = onOpenFeeStatus)
                                .testTag("dashboard_fee_status_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${text.monthlyFee} • ${billingState.periodLabel}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    AcademyStatusBadge(label = badgeText, tone = badgeTone)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = billingState.feeAmount?.let { formatCurrency(it, billingState.currency) } ?: "Check Fee",
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = colors.brandHeading
                                        )
                                        Text(
                                            text = when (billingState.status) {
                                                BillingCycleStatus.PAID -> "Paid"
                                                BillingCycleStatus.PENDING -> "Under review"
                                                BillingCycleStatus.UNPAID -> "Due now"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    if (billingState.status == BillingCycleStatus.UNPAID) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = GoldPrimary,
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable(onClick = onOpenSubmitPayment)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = text.payFee,
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = NavyDeep
                                                )
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                    contentDescription = null,
                                                    tint = NavyDeep,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    } else {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = text.details,
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                color = colors.brandHeading
                                            )
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                contentDescription = null,
                                                tint = colors.brandHeading,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 3. Focused Non-Duplicated Quick Access
                    item {
                        AcademySectionHeader(
                            title = text.quickActionsTitle,
                            icon = Icons.Default.GridView
                        )
                    }

                    item {
                        val quickActions = listOf(
                            StudentModuleTile(
                                title = "Exams",
                                subtitle = if (nextExam != null) "Exam open" else "Tests & scores",
                                icon = Icons.Default.Quiz,
                                iconBg = colors.infoBg,
                                iconFg = colors.infoFg,
                                testTag = "student_tile_exams",
                                onClick = onOpenOnlineExams
                            ),
                            StudentModuleTile(
                                title = text.notifications,
                                subtitle = if (unreadNotifs > 0) "$unreadNotifs unread" else "Updates",
                                icon = Icons.Default.Notifications,
                                iconBg = if (unreadNotifs > 0) colors.warningBg else colors.surfaceSubtle,
                                iconFg = if (unreadNotifs > 0) colors.warningFg else colors.brandHeading,
                                testTag = "student_tile_notifications",
                                onClick = onOpenNotifications
                            )
                        )
                        ModuleTileGrid(tiles = quickActions)
                    }

                    // 4. Single Compact Latest Update (only when real data exists)
                    when {
                        unreadNotifs > 0 && latestNotif != null -> {
                            item {
                                UpcomingItemRowCard(
                                    eyebrow = "NEW ALERT",
                                    title = latestNotif.title,
                                    subtitle = latestNotif.message.ifBlank { "Tap to view update" },
                                    badgeLabel = "$unreadNotifs",
                                    badgeTone = AcademyBadgeTone.WARNING,
                                    icon = Icons.Default.Notifications,
                                    onClick = onOpenNotifications,
                                    modifier = Modifier.testTag("dashboard_notifications_card")
                                )
                            }
                        }

                        nextExam != null -> {
                            item {
                                UpcomingItemRowCard(
                                    eyebrow = "UPCOMING EXAM",
                                    title = nextExam.title,
                                    subtitle = "${nextExam.durationMinutes} min • ${nextExam.totalQuestions} questions",
                                    badgeLabel = nextExam.effectiveStatus(state.clockMillis).name,
                                    badgeTone = AcademyBadgeTone.INFO,
                                    icon = Icons.Default.Quiz,
                                    onClick = onOpenOnlineExams,
                                    modifier = Modifier.testTag("dashboard_upcoming_exams_card")
                                )
                            }
                        }

                        latestAnnouncement != null -> {
                            item {
                                UpcomingItemRowCard(
                                    eyebrow = "LATEST NOTICE",
                                    title = latestAnnouncement.title,
                                    subtitle = latestAnnouncement.body,
                                    badgeLabel = null,
                                    badgeTone = AcademyBadgeTone.GOLD,
                                    icon = Icons.Default.Campaign,
                                    onClick = onOpenAnnouncements,
                                    modifier = Modifier.testTag("dashboard_upcoming_announcement_card")
                                )
                            }
                        }

                        latestNotif != null -> {
                            item {
                                UpcomingItemRowCard(
                                    eyebrow = "RECENT UPDATE",
                                    title = latestNotif.title,
                                    subtitle = latestNotif.message.ifBlank { "Tap to view" },
                                    badgeLabel = null,
                                    badgeTone = AcademyBadgeTone.NEUTRAL,
                                    icon = Icons.Default.Notifications,
                                    onClick = onOpenNotifications,
                                    modifier = Modifier.testTag("dashboard_notifications_card")
                                )
                            }
                        }
                    }

                    item { Spacer(Modifier.height(8.dp)) }
                }
            }
        }
    }
}
