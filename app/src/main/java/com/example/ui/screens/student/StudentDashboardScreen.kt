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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.School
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
import com.example.ui.components.AcademyOfflineBanner
import com.example.ui.components.AcademySectionHeader
import com.example.ui.components.AcademyStatusBadge
import com.example.ui.components.BeltConstants
import com.example.ui.components.TaekwondoBeltAchievementCard
import com.example.ui.components.formatCurrency
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDeep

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
    val beltIdx = BeltConstants.belts.indexOfFirst {
        it.equals(currentBelt, ignoreCase = true) ||
            currentBelt.lowercase().contains(it.substringBefore(" ").lowercase())
    }.coerceAtLeast(0)
    val nextBelt = BeltConstants.belts.getOrNull(beltIdx + 1)
    val passedExamsCount = portal?.examResults?.count { it.passed == true }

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

                    // 1. Flagship Taekwondo Belt Achievement Card
                    item {
                        TaekwondoBeltAchievementCard(
                            currentBelt = currentBelt,
                            rankIndex = beltIdx,
                            totalRanks = BeltConstants.belts.size,
                            nextBelt = nextBelt,
                            lastPromotionDate = student?.lastPromotionDate.orEmpty(),
                            completedExamsCount = passedExamsCount,
                            showViewJourneyAction = true,
                            onViewJourney = onOpenBeltProgress,
                            modifier = Modifier.testTag("dashboard_belt_hero_card")
                        )
                    }

                    // 2. Single Monthly Fee Card
                    item {
                        val (badgeTone, badgeText) = when (billingState.status) {
                            BillingCycleStatus.PAID -> AcademyBadgeTone.SUCCESS to "PAID"
                            BillingCycleStatus.PENDING -> AcademyBadgeTone.WARNING to "PENDING"
                            BillingCycleStatus.UNPAID -> AcademyBadgeTone.ERROR to "UNPAID"
                        }
                        val (feeIconBg, feeIconFg) = when (billingState.status) {
                            BillingCycleStatus.PAID -> colors.successBg to colors.successFg
                            BillingCycleStatus.PENDING -> colors.warningBg to colors.warningFg
                            BillingCycleStatus.UNPAID -> colors.errorBg to colors.errorFg
                        }
                        Card(
                            shape = RoundedCornerShape(18.dp),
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
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(feeIconBg),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AccountBalanceWallet,
                                                contentDescription = null,
                                                tint = feeIconFg,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Text(
                                            text = "${text.monthlyFee} • ${billingState.periodLabel}",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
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
                                            style = MaterialTheme.typography.headlineSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum"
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
                                icon = Icons.Default.School,
                                iconBg = colors.infoBg,
                                iconFg = colors.infoFg,
                                testTag = "student_tile_exams",
                                onClick = onOpenOnlineExams
                            ),
                            StudentModuleTile(
                                title = text.notifications,
                                subtitle = if (unreadNotifs > 0) "$unreadNotifs unread" else "All caught up",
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
                            val titleLower = latestNotif.title.lowercase()
                            val isApproved = "approved" in titleLower
                            val isRejected = "rejected" in titleLower
                            val alertIcon = when {
                                isApproved -> Icons.Default.CheckCircle
                                isRejected -> Icons.Default.ErrorOutline
                                else -> Icons.Default.Notifications
                            }
                            val (alertBg, alertFg) = when {
                                isApproved -> colors.successBg to colors.successFg
                                isRejected -> colors.errorBg to colors.errorFg
                                else -> colors.goldChipBg to colors.goldChipFg
                            }
                            val cleanSubtitle = latestNotif.message
                                .trim()
                                .trimEnd('.')
                                .ifBlank { "Tap to view update" }
                            item {
                                UpcomingItemRowCard(
                                    eyebrow = "LATEST ALERT",
                                    title = latestNotif.title,
                                    subtitle = cleanSubtitle,
                                    badgeLabel = "$unreadNotifs unread",
                                    badgeTone = if (isRejected) AcademyBadgeTone.ERROR else if (isApproved) AcademyBadgeTone.SUCCESS else AcademyBadgeTone.WARNING,
                                    icon = alertIcon,
                                    iconBg = alertBg,
                                    iconFg = alertFg,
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
                                    icon = Icons.Default.School,
                                    iconBg = colors.infoBg,
                                    iconFg = colors.infoFg,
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
                                    subtitle = latestNotif.message.trim().trimEnd('.').ifBlank { "Tap to view" },
                                    badgeLabel = null,
                                    badgeTone = AcademyBadgeTone.NEUTRAL,
                                    icon = Icons.Default.Notifications,
                                    iconBg = colors.surfaceSubtle,
                                    iconFg = colors.brandHeading,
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
