package com.example.ui.screens.student

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.i18n.AcademyLanguage
import com.example.core.network.BillingCycleStatus
import com.example.core.network.CurrentPeriodFeeState
import com.example.core.network.JsonParsers
import com.example.core.network.TrainingScheduleItem
import com.example.ui.components.AcademyBadgeTone
import com.example.ui.components.AcademyStatusBadge
import com.example.ui.components.AcademySurfaceCard
import com.example.ui.components.decodeDataImageBitmap
import com.example.ui.components.formatCurrency
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.PureWhite
import java.util.Calendar

internal fun timeOfDayGreeting(language: AcademyLanguage, hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): String {
    return when {
        hourOfDay < 12 -> when (language) {
            AcademyLanguage.AM -> "እንደምን አደሩ"
            AcademyLanguage.OM -> "Akkam bultan"
            AcademyLanguage.EN -> "Good morning"
        }
        hourOfDay < 17 -> when (language) {
            AcademyLanguage.AM -> "እንደምን ዋሉ"
            AcademyLanguage.OM -> "Akkam ooltan"
            AcademyLanguage.EN -> "Good afternoon"
        }
        else -> when (language) {
            AcademyLanguage.AM -> "እንደምን አመሹ"
            AcademyLanguage.OM -> "Akkam galgalaa'an"
            AcademyLanguage.EN -> "Good evening"
        }
    }
}

internal fun studentFirstName(fullName: String): String {
    return fullName.trim().split(Regex("\\s+")).firstOrNull()?.takeIf { it.isNotBlank() } ?: "Athlete"
}

internal fun motivationalMessageForBelt(belt: String, language: AcademyLanguage): String {
    val lower = belt.lowercase()
    return when (language) {
        AcademyLanguage.AM -> when {
            "black" in lower -> "በዲሲፕሊን እና በምሳሌነት ይምሩ።"
            "red" in lower || "poom" in lower -> "ለጥቁር ቀበቶ ዝግጁ ይሁኑ።"
            else -> "ጽናትና ልምምድ ስኬትን ያመጣል።"
        }
        AcademyLanguage.OM -> when {
            "black" in lower -> "Naamusaafi fakkeenyummaan hoogganaa."
            "red" in lower || "poom" in lower -> "Qabattoo gurraachaaf qophaa'aa."
            else -> "Leenjiin guyyaa guyyaa cimina ijaara."
        }
        AcademyLanguage.EN -> when {
            "black" in lower -> "Lead with courtesy and discipline."
            "red" in lower || "poom" in lower -> "Refine precision every session."
            else -> "Consistency builds confidence and skill."
        }
    }
}

@Composable
internal fun StudentHomeHeader(
    greeting: String,
    firstName: String,
    fullName: String,
    studentId: String,
    photoUrl: String,
    unreadNotifs: Int,
    ethiopianDateLabel: String?,
    onOpenProfile: () -> Unit,
    onOpenNotifications: () -> Unit
) {
    val subtitleParts = buildList {
        if (!ethiopianDateLabel.isNullOrBlank()) add(ethiopianDateLabel)
        if (studentId.isNotBlank()) add("ID $studentId")
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(NavyDeep)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 68.dp)
                .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onOpenProfile)
                    .testTag("student_header_avatar"),
                contentAlignment = Alignment.Center
            ) {
                StudentAvatar(
                    fullName = fullName,
                    photoUrl = photoUrl,
                    size = 46
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Medium
                    ),
                    color = GoldBright.copy(alpha = 0.92f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = firstName,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.25).sp
                    ),
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("student_dashboard_welcome")
                )
                if (subtitleParts.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (!ethiopianDateLabel.isNullOrBlank()) {
                            Text(
                                text = ethiopianDateLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                        if (!ethiopianDateLabel.isNullOrBlank() && studentId.isNotBlank()) {
                            Text(
                                text = "•",
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite.copy(alpha = 0.42f)
                            )
                        }
                        if (studentId.isNotBlank()) {
                            Text(
                                text = "ID $studentId",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = PureWhite.copy(alpha = 0.62f),
                                maxLines = 1,
                                modifier = Modifier.testTag("dashboard_student_id")
                            )
                        }
                    }
                }
            }

            IconButton(
                onClick = onOpenNotifications,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("student_dashboard_notifications_bell")
            ) {
                BadgedBox(
                    badge = {
                        if (unreadNotifs > 0) {
                            Badge(containerColor = GoldPrimary, contentColor = NavyDeep) {
                                Text(
                                    text = if (unreadNotifs > 99) "99+" else unreadNotifs.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    )
                                )
                            }
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = if (unreadNotifs > 0) "$unreadNotifs unread notifications" else "Notifications",
                        tint = PureWhite,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = com.example.ui.theme.AcademyNavyBorder)
    }
}

internal data class HomeTrainingStat(
    val value: String,
    val label: String,
    val onClick: () -> Unit
)

/**
 * Compact single-surface training overview strip displaying only real recorded stats
 * separated by subtle vertical hairlines.
 */
@Composable
internal fun StudentTrainingOverviewStrip(
    stats: List<HomeTrainingStat>,
    modifier: Modifier = Modifier
) {
    if (stats.isEmpty()) return
    val colors = AcademyTheme.colors
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, colors.divider),
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_training_overview_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            stats.forEachIndexed { index, stat ->
                if (index > 0) {
                    VerticalDivider(
                        thickness = 1.dp,
                        color = colors.divider,
                        modifier = Modifier.height(30.dp)
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = stat.onClick)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = stat.value,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = colors.brandHeading,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stat.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

/**
 * Compact Monthly Fee summary card (~96dp) with one status badge, bold tabular amount,
 * and a Pay fee button only when unpaid.
 */
@Composable
internal fun CompactMonthlyFeeCard(
    billingState: CurrentPeriodFeeState,
    titleLabel: String,
    payFeeLabel: String,
    detailsLabel: String,
    onOpenFeeStatus: () -> Unit,
    onOpenSubmitPayment: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AcademyTheme.colors
    val (badgeTone, badgeText) = when (billingState.status) {
        BillingCycleStatus.PAID -> AcademyBadgeTone.SUCCESS to "Paid"
        BillingCycleStatus.PENDING -> AcademyBadgeTone.WARNING to "Pending"
        BillingCycleStatus.UNPAID -> AcademyBadgeTone.ERROR to "Unpaid"
    }
    val (iconBg, iconFg) = when (billingState.status) {
        BillingCycleStatus.PAID -> colors.successBg to colors.successFg
        BillingCycleStatus.PENDING -> colors.warningBg to colors.warningFg
        BillingCycleStatus.UNPAID -> colors.errorBg to colors.errorFg
    }
    val amountText = billingState.feeAmount?.let { formatCurrency(it, billingState.currency) } ?: "Check fee"
    val showPayCta = billingState.status == BillingCycleStatus.UNPAID

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, colors.divider),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenFeeStatus)
            .testTag("dashboard_fee_status_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 88.dp)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.AccountBalanceWallet,
                    contentDescription = null,
                    tint = iconFg,
                    modifier = Modifier.size(21.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = titleLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    AcademyStatusBadge(label = badgeText, tone = badgeTone)
                }
                if (billingState.periodLabel.isNotBlank()) {
                    Text(
                        text = billingState.periodLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = amountText,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = colors.brandHeading,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (showPayCta) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = GoldPrimary,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenSubmitPayment)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = payFeeLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = NavyDeep,
                            maxLines = 1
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
                        text = detailsLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textSecondary,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}

internal data class HomeQuickActionItem(
    val label: String,
    val icon: ImageVector,
    val iconBg: Color,
    val iconFg: Color,
    val showDot: Boolean = false,
    val testTag: String,
    val onClick: () -> Unit
)

/**
 * Clean 4-up Quick Actions row with tonal 52.dp rounded icon containers.
 * Adapts to a crisp 2-column grid on very narrow screens or large accessibility font scales.
 */
@Composable
internal fun HomeQuickActionsBar(
    items: List<HomeQuickActionItem>,
    modifier: Modifier = Modifier
) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val useSingleRow = maxWidth >= 320.dp && fontScale < 1.3f && items.size <= 4
        if (useSingleRow) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                items.forEach { item ->
                    HomeQuickActionTile(
                        item = item,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            val cols = if (maxWidth >= 260.dp) 2 else 1
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items.chunked(cols).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { item ->
                            HomeQuickActionTile(
                                item = item,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(cols - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeQuickActionTile(
    item: HomeQuickActionItem,
    modifier: Modifier = Modifier
) {
    val colors = AcademyTheme.colors
    Column(
        modifier = modifier
            .heightIn(min = 72.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = item.onClick)
            .padding(vertical = 4.dp, horizontal = 4.dp)
            .testTag(item.testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(item.iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.label,
                    tint = item.iconFg,
                    modifier = Modifier.size(24.dp)
                )
            }
            if (item.showDot) {
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp, end = 6.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(GoldPrimary)
                        .border(1.5.dp, item.iconBg, CircleShape)
                )
            }
        }
        Text(
            text = item.label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
internal fun UpcomingTrainingSessionCard(
    session: TrainingScheduleItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AcademyTheme.colors
    val dayShort = session.dayOfWeek.trim().take(3).uppercase().ifBlank { "DAY" }
    val title = session.groupName.ifBlank { session.category.ifBlank { "Taekwondo training" } }
    val detailParts = buildList {
        if (session.timeRange.isNotBlank()) add(session.timeRange)
        if (session.location.isNotBlank()) add(session.location)
        else if (session.coach.isNotBlank()) add(session.coach)
    }
    val isCancelled = session.status.equals("cancelled", ignoreCase = true)

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, colors.divider),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("dashboard_upcoming_training_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 68.dp)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(if (isCancelled) colors.errorBg else colors.surfaceSubtle),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = dayShort,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    ),
                    color = if (isCancelled) colors.errorFg else colors.brandHeading
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (detailParts.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (session.location.isNotBlank() && detailParts.size > 1) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = detailParts.joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            if (isCancelled) {
                AcademyStatusBadge(label = "Cancelled", tone = AcademyBadgeTone.ERROR)
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "View schedule",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StudentMoreActionsSheet(
    onDismiss: () -> Unit,
    onOpenAttendance: () -> Unit,
    onOpenExams: () -> Unit,
    onOpenAnnouncements: () -> Unit,
    onOpenLearningCentre: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenAccountSettings: () -> Unit,
    onRefresh: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = AcademyTheme.colors

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.cardSurface,
        contentColor = colors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "More actions",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
            )
            MoreSheetRow(
                icon = Icons.Default.FactCheck,
                title = "Attendance",
                subtitle = "View recorded training sessions",
                onClick = { onDismiss(); onOpenAttendance() },
                testTag = "more_action_attendance"
            )
            MoreSheetRow(
                icon = Icons.Default.School,
                title = "Exam results",
                subtitle = "Grading history & scores",
                onClick = { onDismiss(); onOpenExams() },
                testTag = "more_action_results"
            )
            MoreSheetRow(
                icon = Icons.Default.Campaign,
                title = "Announcements",
                subtitle = "Academy news & notices",
                onClick = { onDismiss(); onOpenAnnouncements() },
                testTag = "more_action_announcements"
            )
            MoreSheetRow(
                icon = Icons.Default.MenuBook,
                title = "Learning centre",
                subtitle = "Forms, theory & guides",
                onClick = { onDismiss(); onOpenLearningCentre() },
                testTag = "more_action_learning"
            )
            MoreSheetRow(
                icon = Icons.Default.EmojiEvents,
                title = "Achievements",
                subtitle = "Milestones & academy badges",
                onClick = { onDismiss(); onOpenAchievements() },
                testTag = "more_action_achievements"
            )
            HorizontalDivider(
                thickness = 1.dp,
                color = colors.divider,
                modifier = Modifier.padding(vertical = 4.dp)
            )
            MoreSheetRow(
                icon = Icons.Default.Refresh,
                title = "Refresh portal",
                subtitle = "Sync latest academy data",
                onClick = { onDismiss(); onRefresh() },
                testTag = "student_dashboard_refresh"
            )
            MoreSheetRow(
                icon = Icons.Default.Settings,
                title = "Account settings",
                subtitle = "Language, theme & security",
                onClick = { onDismiss(); onOpenAccountSettings() },
                testTag = "more_action_settings"
            )
        }
    }
}

@Composable
private fun MoreSheetRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = AcademyTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surfaceSubtle),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.brandHeading,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(18.dp)
        )
    }
}

internal data class StudentModuleTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val iconBg: Color,
    val iconFg: Color,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
internal fun ModuleTileGrid(tiles: List<StudentModuleTile>) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val cols = if (maxWidth >= 600.dp) 3 else 2
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            tiles.chunked(cols).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { mod ->
                        StudentModuleCard(tile = mod, modifier = Modifier.weight(1f))
                    }
                    repeat(cols - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentModuleCard(
    tile: StudentModuleTile,
    modifier: Modifier = Modifier
) {
    val colors = AcademyTheme.colors
    Card(
        modifier = modifier
            .heightIn(min = 96.dp)
            .testTag(tile.testTag)
            .clickable(onClick = tile.onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, colors.divider)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(tile.iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = tile.icon,
                        contentDescription = tile.title,
                        tint = tile.iconFg,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceSubtle),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = tile.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = tile.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun UpcomingItemRowCard(
    eyebrow: String,
    title: String,
    subtitle: String,
    badgeLabel: String? = null,
    badgeTone: AcademyBadgeTone = AcademyBadgeTone.INFO,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconBg: Color? = null,
    iconFg: Color? = null
) {
    val colors = AcademyTheme.colors
    AcademySurfaceCard(
        modifier = modifier,
        onClick = onClick,
        cornerRadius = 18.dp,
        contentPadding = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(iconBg ?: colors.goldChipBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = eyebrow,
                    tint = iconFg ?: colors.goldChipFg,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = eyebrow,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.brandHeading,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!badgeLabel.isNullOrBlank()) {
                        Spacer(Modifier.width(6.dp))
                        AcademyStatusBadge(label = badgeLabel, tone = badgeTone)
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Open $title",
                tint = colors.textSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun StudentAvatar(
    fullName: String,
    photoUrl: String,
    size: Int = 52
) {
    val initials = fullName
        .trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .joinToString("")
        .ifBlank { "ST" }

    val resolvedUrl = JsonParsers.normalizePhotoUrl(photoUrl)
    val dataBitmap = androidx.compose.runtime.remember(resolvedUrl) { decodeDataImageBitmap(resolvedUrl) }

    when {
        dataBitmap != null -> {
            Image(
                bitmap = dataBitmap,
                contentDescription = "$fullName profile photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(size.dp)
                    .clip(CircleShape)
                    .border(1.dp, GoldPrimary.copy(alpha = 0.75f), CircleShape)
            )
        }
        resolvedUrl.isNotBlank() -> {
            AsyncImage(
                model = resolvedUrl,
                contentDescription = "$fullName profile photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(size.dp)
                    .clip(CircleShape)
                    .border(1.dp, GoldPrimary.copy(alpha = 0.75f), CircleShape)
            )
        }
        else -> {
            Box(
                modifier = Modifier
                    .size(size.dp)
                    .clip(CircleShape)
                    .background(NavyElevated)
                    .border(1.dp, GoldPrimary.copy(alpha = 0.75f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = GoldBright
                )
            }
        }
    }
}
