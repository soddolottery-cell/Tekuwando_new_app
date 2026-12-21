package com.example.ui.screens.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.i18n.LocalAcademyText
import com.example.core.network.AcademyAnalyticsSummary
import com.example.core.network.AcademyRole
import com.example.ui.components.AcademyDonutChart
import com.example.ui.components.AcademyLogoBadge
import com.example.ui.components.ChartSlice
import com.example.ui.components.formatCurrency
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.NavySurface
import com.example.ui.theme.PureWhite

internal data class QuickActionSpec(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val highlight: Boolean,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
internal fun DashboardRoleHeroCard(
    state: DashboardUiState,
    modifier: Modifier = Modifier
) {
    val hubSubtitle = when (state.permissions.role) {
        AcademyRole.SUPER_ADMIN,
        AcademyRole.ACADEMY_ADMIN,
        AcademyRole.ADMIN -> "Complete Academy Management"
        AcademyRole.MASTER -> "Academy Oversight & Coaching"
        AcademyRole.COACH -> "Attendance, Training & Progress"
        AcademyRole.REGISTRATION_OFFICER -> "Admissions & Student Profiles"
        AcademyRole.ACCOUNTANT -> "Fees, Verification & Finance"
        else -> "Academy Operations Hub"
    }

    val roleFocusLine = when (state.permissions.role) {
        AcademyRole.SUPER_ADMIN,
        AcademyRole.ACADEMY_ADMIN,
        AcademyRole.ADMIN -> {
            val apps = state.pendingApplicationsCount ?: 0
            val pays = state.pendingPaymentsCount ?: 0
            "$apps pending applications • $pays payment receipts awaiting review"
        }
        AcademyRole.MASTER -> {
            "Training oversight • ${state.activeStudents} active athletes across ${state.analytics.beltCounts.count { it.count > 0 }} belt tiers"
        }
        AcademyRole.COACH -> {
            "Class roster • ${state.activeStudents} active athletes ready for training roll"
        }
        AcademyRole.REGISTRATION_OFFICER -> {
            "Admissions desk • ${state.totalStudents} registered profiles (${state.inactiveStudents} inactive)"
        }
        AcademyRole.ACCOUNTANT -> {
            val pays = state.pendingPaymentsCount ?: 0
            val feeText = state.feeSettings?.let { formatCurrency(it.currentFee, it.currency) } ?: "Standard Fee"
            "$pays receipts to verify • Current fee: $feeText"
        }
        else -> "Role-verified operational workspace"
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = NavyDeep),
        border = BorderStroke(1.dp, com.example.ui.theme.AcademyNavyBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_role_hero_card")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_dojang_hero_1795080459651),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .alpha(0.28f)
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(NavyDeep.copy(alpha = 0.94f), NavySurface.copy(alpha = 0.65f))
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        AcademyLogoBadge(size = 40.dp)
                        Column {
                            Text(
                                text = "BIRUK TAEKWONDO",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = GoldBright
                            )
                            Text(
                                text = hubSubtitle,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = NavyElevated,
                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "${state.activeStudents}/${state.totalStudents} Active",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = GoldBright,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = NavyElevated.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = roleFocusLine,
                        style = MaterialTheme.typography.labelMedium,
                        color = PureWhite.copy(alpha = 0.9f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun QuickActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    highlight: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AcademyTheme.colors
    val container = if (highlight) NavyDeep else colors.cardSurface
    val titleColor = if (highlight) PureWhite else colors.textPrimary
    val subColor = if (highlight) GoldBright else colors.textSecondary
    val iconBg = if (highlight) NavyElevated else colors.goldChipBg
    val iconTint = if (highlight) GoldPrimary else colors.goldChipFg

    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = container),
        border = BorderStroke(1.dp, if (highlight) GoldPrimary.copy(alpha = 0.55f) else colors.divider),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (highlight) {
                        Modifier.background(Brush.linearGradient(listOf(NavyDeep, NavyElevated)))
                    } else {
                        Modifier
                    }
                )
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = subColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun ApprovalsAndFinanceCard(
    state: DashboardUiState,
    onOpenApplications: () -> Unit,
    onOpenPaymentReview: () -> Unit
) {
    val colors = AcademyTheme.colors
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, colors.divider),
        modifier = Modifier.testTag("dashboard_approvals_finance_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.permissions.canReviewApplications) {
                val pendingApps = state.pendingApplicationsCount
                val statusText = when {
                    state.applicationsError != null && pendingApps == null -> state.applicationsError
                    pendingApps != null -> "$pendingApps pending • ${state.totalApplicationsCount} total"
                    else -> "Tap to inspect applications"
                }
                LiveApprovalRow(
                    icon = Icons.Default.HowToReg,
                    title = "Student Applications",
                    status = statusText,
                    badgeText = pendingApps?.toString() ?: "Open",
                    badgeBg = if ((pendingApps ?: 0) > 0) colors.warningBg else colors.goldChipBg,
                    badgeFg = if ((pendingApps ?: 0) > 0) colors.warningFg else colors.goldChipFg,
                    onClick = onOpenApplications,
                    modifier = Modifier.testTag("dashboard_applications_row")
                )
                if (state.permissions.canReviewPayments) {
                    HorizontalDivider(color = colors.divider)
                }
            }

            if (state.permissions.canReviewPayments) {
                val pendingPay = state.pendingPaymentsCount
                val statusText = when {
                    state.paymentsError != null && pendingPay == null -> state.paymentsError
                    pendingPay != null -> "$pendingPay pending verification • ${state.totalPaymentsCount} total"
                    else -> "Tap to review uploaded receipts"
                }
                LiveApprovalRow(
                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
                    title = "Payment Submissions",
                    status = statusText,
                    badgeText = pendingPay?.toString() ?: "Open",
                    badgeBg = if ((pendingPay ?: 0) > 0) colors.warningBg else colors.goldChipBg,
                    badgeFg = if ((pendingPay ?: 0) > 0) colors.warningFg else colors.goldChipFg,
                    onClick = onOpenPaymentReview,
                    modifier = Modifier.testTag("dashboard_payments_row")
                )
            }
        }
    }
}

@Composable
private fun LiveApprovalRow(
    icon: ImageVector,
    title: String,
    status: String,
    badgeText: String,
    badgeBg: Color,
    badgeFg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AcademyTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.goldChipBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = colors.goldChipFg, modifier = Modifier.size(19.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            Text(
                text = status,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Surface(shape = RoundedCornerShape(50), color = badgeBg) {
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = badgeFg,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = "Open $title",
            tint = colors.textSecondary
        )
    }
}

@Composable
internal fun RecentActivitiesCard(
    activities: List<DashboardActivity>,
    onOpenStudentProfile: (String) -> Unit
) {
    val colors = AcademyTheme.colors
    val text = LocalAcademyText.current
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, colors.divider),
        modifier = Modifier.testTag("dashboard_recent_activities_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.History, contentDescription = null, tint = colors.iconTint, modifier = Modifier.size(20.dp))
                Text(text = text.recentActivitiesTitle, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            }
            HorizontalDivider(color = colors.divider)

            if (activities.isEmpty()) {
                Text(
                    text = "No recent academy activity recorded yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            } else {
                activities.forEachIndexed { idx, activity ->
                    val rowModifier = if (activity.studentId != null) {
                        Modifier
                            .fillMaxWidth()
                            .clickable { onOpenStudentProfile(activity.studentId) }
                            .padding(vertical = 4.dp)
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    }
                    Row(
                        modifier = rowModifier,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activity.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = activity.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = activity.timestamp.take(10),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = colors.brandHeading
                        )
                    }
                    if (idx < activities.lastIndex) {
                        HorizontalDivider(color = colors.divider)
                    }
                }
            }
        }
    }
}

@Composable
internal fun AcademyAnalyticsCard(
    analytics: AcademyAnalyticsSummary,
    terminatedCount: Int
) {
    val colors = AcademyTheme.colors
    val text = LocalAcademyText.current
    val totalGender = analytics.maleStudents + analytics.femaleStudents
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, colors.divider),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_analytics_card")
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
                Text(text.analyticsTitle, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                if (terminatedCount > 0) {
                    Surface(shape = RoundedCornerShape(50), color = colors.errorBg) {
                        Text(
                            text = "$terminatedCount Terminated",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.errorFg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            HorizontalDivider(color = colors.divider)
            if (totalGender > 0) {
                AcademyDonutChart(
                    slices = listOf(
                        ChartSlice(label = "Male", value = analytics.maleStudents, color = colors.brandHeading),
                        ChartSlice(label = "Female", value = analytics.femaleStudents, color = GoldPrimary)
                    ),
                    centerValue = totalGender.toString(),
                    centerLabel = "Athletes",
                    chartSize = 96.dp,
                    ringWidth = 12.dp,
                    modifier = Modifier.testTag("dashboard_gender_donut_chart")
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(shape = RoundedCornerShape(12.dp), color = colors.surfaceSubtle, modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Male", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                            Text(
                                text = analytics.maleStudents.toString(),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = colors.brandHeading
                            )
                        }
                    }
                    Surface(shape = RoundedCornerShape(12.dp), color = colors.goldChipBg, modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Female", style = MaterialTheme.typography.labelSmall, color = colors.textPrimary)
                            Text(
                                text = analytics.femaleStudents.toString(),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = colors.goldChipFg
                            )
                        }
                    }
                }
            }
            analytics.beltCounts.chunked(3).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.forEach { stat ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.surfaceSubtle,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(stat.beltName, style = MaterialTheme.typography.labelSmall, color = colors.textPrimary, maxLines = 1)
                                Text(
                                    text = stat.count.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = colors.brandHeading
                                )
                            }
                        }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
