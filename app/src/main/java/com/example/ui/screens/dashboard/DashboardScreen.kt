package com.example.ui.screens.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.LocalAcademyText
import com.example.ui.components.AcademyDashboardSkeleton
import com.example.ui.components.AcademyLogoBadge
import com.example.ui.components.AcademyOfflineBanner
import com.example.ui.components.AcademySectionHeader
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.KpiStatCard
import com.example.ui.components.StudentListCard
import com.example.ui.components.formatCurrency
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.NavySurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SuccessGreen
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    adminName: String,
    showEthiopianCalendar: Boolean,
    onNavigateToStudents: () -> Unit,
    onNavigateToActiveStudents: () -> Unit = onNavigateToStudents,
    onNavigateToInactiveStudents: () -> Unit = onNavigateToStudents,
    onNavigateToRegister: () -> Unit,
    onNavigateToFees: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToApplications: () -> Unit = {},
    onNavigateToPaymentReview: () -> Unit = {},
    onNavigateToAdminExams: () -> Unit = {},
    onNavigateToAttendanceMgmt: () -> Unit = {},
    onNavigateToBeltMgmt: () -> Unit = {},
    onNavigateToStaffMgmt: () -> Unit = {},
    onNavigateToScheduleMgmt: () -> Unit = {},
    onNavigateToReports: () -> Unit = {},
    onNavigateToBankAccounts: () -> Unit = {},
    onNavigateToBulkImport: () -> Unit = {},
    onOpenStudentProfile: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = AcademyTheme.colors
    val text = LocalAcademyText.current
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val greeting = when {
        hour in 5..11 -> "Good morning"
        hour in 12..16 -> "Good afternoon"
        else -> "Good evening"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.pageBackground)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp, max = 62.dp)
                .background(NavyDeep)
                .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                AcademyLogoBadge(size = 34.dp)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "$greeting, $adminName",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = NavyElevated,
                            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = state.permissions.role.displayLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = GoldBright,
                                modifier = Modifier
                                    .padding(horizontal = 7.dp, vertical = 1.dp)
                                    .testTag("dashboard_role_badge")
                            )
                        }
                        if (showEthiopianCalendar && state.ethiopianCalendar != null) {
                            val cal = state.ethiopianCalendar!!
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                tint = GoldPrimary,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = cal.formattedDate,
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            IconButton(
                onClick = { viewModel.loadDashboard(isRefresh = true) },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("dashboard_refresh_button")
            ) {
                if (state.isRefreshing) {
                    CircularProgressIndicator(
                        color = GoldPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(19.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh dashboard",
                        tint = PureWhite,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }

        HorizontalDivider(thickness = 1.dp, color = com.example.ui.theme.AcademyNavyBorder)

        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.loadDashboard(isRefresh = true) },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (state.isLoading && state.recentStudents.isEmpty()) {
                    item { AcademyDashboardSkeleton() }
                } else if (state.errorMessage != null && state.recentStudents.isEmpty()) {
                    item {
                        ErrorStateCard(
                            message = state.errorMessage!!,
                            onRetry = { viewModel.loadDashboard(isRefresh = true) }
                        )
                    }
                } else {
                    if (!state.errorMessage.isNullOrBlank()) {
                        item {
                            AcademyOfflineBanner(
                                subtitle = state.errorMessage,
                                onRetry = { viewModel.loadDashboard(isRefresh = true) }
                            )
                        }
                    }

                    item { DashboardRoleHeroCard(state = state) }

                    item {
                        val feeText = state.feeSettings?.let {
                            formatCurrency(it.currentFee, it.currency)
                        } ?: "—"
                        val feeSubtitle = if (state.feeSettings?.pendingChange != null) {
                            "Pending change scheduled"
                        } else {
                            "Monthly training fee"
                        }

                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val isWide = maxWidth >= 680.dp
                            if (isWide) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        KpiStatCard(
                                            title = "Total Students",
                                            value = state.totalStudents.toString(),
                                            subtitle = "All registered",
                                            icon = Icons.Default.Group,
                                            accentColor = NavyDeep,
                                            modifier = Modifier.weight(1f).testTag("kpi_total_students"),
                                            onClick = onNavigateToStudents
                                        )
                                        KpiStatCard(
                                            title = "Active Students",
                                            value = state.activeStudents.toString(),
                                            subtitle = "Currently training",
                                            icon = Icons.Default.CheckCircle,
                                            accentColor = SuccessGreen,
                                            modifier = Modifier.weight(1f).testTag("kpi_active_students"),
                                            onClick = onNavigateToActiveStudents
                                        )
                                        KpiStatCard(
                                            title = "Inactive Students",
                                            value = state.inactiveStudents.toString(),
                                            subtitle = "Paused / on hold",
                                            icon = Icons.Default.PauseCircle,
                                            accentColor = ErrorRed,
                                            modifier = Modifier.weight(1f).testTag("kpi_inactive_students"),
                                            onClick = onNavigateToInactiveStudents
                                        )
                                        if (state.permissions.canViewFeeSettings) {
                                            KpiStatCard(
                                                title = "Monthly Fee",
                                                value = feeText,
                                                subtitle = feeSubtitle,
                                                icon = Icons.Default.Payments,
                                                accentColor = GoldPrimary,
                                                modifier = Modifier.weight(1f),
                                                onClick = onNavigateToFees
                                            )
                                        }
                                    }
                                    if (state.permissions.canReviewApplications || state.permissions.canReviewPayments) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            if (state.permissions.canReviewApplications) {
                                                KpiStatCard(
                                                    title = "Pending Applications",
                                                    value = state.pendingApplicationsCount?.toString() ?: "—",
                                                    subtitle = "${state.totalApplicationsCount} total submissions",
                                                    icon = Icons.Default.HowToReg,
                                                    accentColor = NavyDeep,
                                                    modifier = Modifier.weight(1f).testTag("kpi_pending_applications"),
                                                    onClick = onNavigateToApplications
                                                )
                                            }
                                            if (state.permissions.canReviewPayments) {
                                                KpiStatCard(
                                                    title = "Pending Payments",
                                                    value = state.pendingPaymentsCount?.toString() ?: "—",
                                                    subtitle = "${state.totalPaymentsCount} receipt submissions",
                                                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
                                                    accentColor = GoldPrimary,
                                                    modifier = Modifier.weight(1f).testTag("kpi_pending_payments"),
                                                    onClick = onNavigateToPaymentReview
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        KpiStatCard(
                                            title = "Total Students",
                                            value = state.totalStudents.toString(),
                                            subtitle = "All registered",
                                            icon = Icons.Default.Group,
                                            accentColor = NavyDeep,
                                            modifier = Modifier.weight(1f).testTag("kpi_total_students"),
                                            onClick = onNavigateToStudents
                                        )
                                        KpiStatCard(
                                            title = "Active",
                                            value = state.activeStudents.toString(),
                                            subtitle = "Currently training",
                                            icon = Icons.Default.CheckCircle,
                                            accentColor = SuccessGreen,
                                            modifier = Modifier.weight(1f).testTag("kpi_active_students"),
                                            onClick = onNavigateToActiveStudents
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        KpiStatCard(
                                            title = "Inactive",
                                            value = state.inactiveStudents.toString(),
                                            subtitle = "Paused / on hold",
                                            icon = Icons.Default.PauseCircle,
                                            accentColor = ErrorRed,
                                            modifier = Modifier.weight(1f).testTag("kpi_inactive_students"),
                                            onClick = onNavigateToInactiveStudents
                                        )
                                        if (state.permissions.canViewFeeSettings) {
                                            KpiStatCard(
                                                title = "Monthly Fee",
                                                value = feeText,
                                                subtitle = feeSubtitle,
                                                icon = Icons.Default.Payments,
                                                accentColor = GoldPrimary,
                                                modifier = Modifier.weight(1f),
                                                onClick = onNavigateToFees
                                            )
                                        }
                                    }
                                    if (state.permissions.canReviewApplications || state.permissions.canReviewPayments) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            if (state.permissions.canReviewApplications) {
                                                KpiStatCard(
                                                    title = "Applications",
                                                    value = state.pendingApplicationsCount?.toString() ?: "—",
                                                    subtitle = "Pending review",
                                                    icon = Icons.Default.HowToReg,
                                                    accentColor = NavyDeep,
                                                    modifier = Modifier.weight(1f).testTag("kpi_pending_applications"),
                                                    onClick = onNavigateToApplications
                                                )
                                            }
                                            if (state.permissions.canReviewPayments) {
                                                KpiStatCard(
                                                    title = "Payments",
                                                    value = state.pendingPaymentsCount?.toString() ?: "—",
                                                    subtitle = "Pending review",
                                                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
                                                    accentColor = GoldPrimary,
                                                    modifier = Modifier.weight(1f).testTag("kpi_pending_payments"),
                                                    onClick = onNavigateToPaymentReview
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        AcademyAnalyticsCard(
                            analytics = state.analytics,
                            terminatedCount = state.terminatedStudents
                        )
                    }

                    if (state.permissions.canReviewApplications || state.permissions.canReviewPayments) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                AcademySectionHeader(title = text.financeApprovalsTitle, icon = Icons.Default.VerifiedUser)
                                ApprovalsAndFinanceCard(
                                    state = state,
                                    onOpenApplications = onNavigateToApplications,
                                    onOpenPaymentReview = onNavigateToPaymentReview
                                )
                            }
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            AcademySectionHeader(title = text.quickActionsTitle, icon = Icons.Default.GridView)
                            val actions = buildRoleQuickActions(
                                state = state,
                                onNavigateToApplications = onNavigateToApplications,
                                onNavigateToPaymentReview = onNavigateToPaymentReview,
                                onNavigateToAdminExams = onNavigateToAdminExams,
                                onNavigateToAttendanceMgmt = onNavigateToAttendanceMgmt,
                                onNavigateToBeltMgmt = onNavigateToBeltMgmt,
                                onNavigateToScheduleMgmt = onNavigateToScheduleMgmt,
                                onNavigateToStaffMgmt = onNavigateToStaffMgmt,
                                onNavigateToBankAccounts = onNavigateToBankAccounts,
                                onNavigateToReports = onNavigateToReports,
                                onNavigateToRegister = onNavigateToRegister,
                                onNavigateToBulkImport = onNavigateToBulkImport,
                                onNavigateToStudents = onNavigateToStudents,
                                onNavigateToFees = onNavigateToFees,
                                onNavigateToSettings = onNavigateToSettings
                            )

                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                val columns = if (maxWidth >= 680.dp) 3 else 2
                                val rows = actions.chunked(columns)
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    rows.forEach { rowItems ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            rowItems.forEach { item ->
                                                QuickActionTile(
                                                    title = item.title,
                                                    subtitle = item.subtitle,
                                                    icon = item.icon,
                                                    highlight = item.highlight,
                                                    onClick = item.onClick,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag(item.testTag)
                                                )
                                            }
                                            repeat(columns - rowItems.size) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        RecentActivitiesCard(
                            activities = state.recentActivities,
                            onOpenStudentProfile = onOpenStudentProfile
                        )
                    }

                    item {
                        AcademySectionHeader(
                            title = text.recentStudentsTitle,
                            icon = Icons.Default.Group,
                            badgeText = if (state.recentStudents.isNotEmpty()) state.recentStudents.size.toString() else null,
                            actionLabel = "View All",
                            onAction = onNavigateToStudents
                        )
                    }

                    if (state.recentStudents.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No Students Registered Yet",
                                subtitle = "Enroll your first Taekwondo student to start tracking belts and training status.",
                                icon = Icons.Default.Group,
                                actionLabel = if (state.permissions.canRegisterStudents) "Register Student" else null,
                                onAction = if (state.permissions.canRegisterStudents) onNavigateToRegister else null
                            )
                        }
                    } else {
                        items(state.recentStudents, key = { it.studentId.ifBlank { it.fullName } }) { student ->
                            StudentListCard(
                                student = student,
                                onClick = { onOpenStudentProfile(student.studentId) }
                            )
                        }
                    }

                    item { Spacer(Modifier.height(12.dp)) }
                }
            }
        }
    }
}

private fun buildRoleQuickActions(
    state: DashboardUiState,
    onNavigateToApplications: () -> Unit,
    onNavigateToPaymentReview: () -> Unit,
    onNavigateToAdminExams: () -> Unit,
    onNavigateToAttendanceMgmt: () -> Unit,
    onNavigateToBeltMgmt: () -> Unit,
    onNavigateToScheduleMgmt: () -> Unit,
    onNavigateToStaffMgmt: () -> Unit,
    onNavigateToBankAccounts: () -> Unit,
    onNavigateToReports: () -> Unit,
    onNavigateToRegister: () -> Unit,
    onNavigateToBulkImport: () -> Unit,
    onNavigateToStudents: () -> Unit,
    onNavigateToFees: () -> Unit,
    onNavigateToSettings: () -> Unit
): List<QuickActionSpec> = buildList {
    if (state.permissions.canReviewApplications) {
        add(QuickActionSpec("Applications", state.pendingApplicationsCount?.let { "$it pending" } ?: "Review requests", Icons.Default.HowToReg, true, "qa_applications", onNavigateToApplications))
    }
    if (state.permissions.canReviewPayments) {
        add(QuickActionSpec("Payment Review", state.pendingPaymentsCount?.let { "$it pending" } ?: "Verify receipts", Icons.AutoMirrored.Filled.ReceiptLong, !state.permissions.canReviewApplications, "qa_payments", onNavigateToPaymentReview))
    }
    if (state.permissions.canManageExams) {
        add(QuickActionSpec("Exams & Alerts", "Publish & notify", Icons.Default.School, false, "qa_admin_exams", onNavigateToAdminExams))
    }
    if (state.permissions.canRecordAttendance) {
        add(QuickActionSpec("Attendance Roll", "Daily class check", Icons.Default.FactCheck, !state.permissions.canReviewApplications && !state.permissions.canReviewPayments, "qa_attendance_mgmt", onNavigateToAttendanceMgmt))
    }
    if (state.permissions.canManageBelts) {
        add(QuickActionSpec("Belt Ranks", "Promote students", Icons.Default.MilitaryTech, false, "qa_belt_mgmt", onNavigateToBeltMgmt))
    }
    if (state.permissions.canManageSchedule || state.permissions.canRecordAttendance) {
        add(QuickActionSpec("Timetable", if (state.permissions.canManageSchedule) "Training hours" else "View schedule", Icons.Default.CalendarMonth, false, "qa_schedule_mgmt", onNavigateToScheduleMgmt))
    }
    if (state.permissions.canManageStaff) {
        add(QuickActionSpec("Coaches & Staff", "Roles & team", Icons.Default.Badge, false, "qa_staff_mgmt", onNavigateToStaffMgmt))
    }
    if (state.permissions.canManageFeeSettings) {
        add(QuickActionSpec("Bank Accounts", "Transfer details", Icons.Default.AccountBalance, false, "qa_bank_accounts", onNavigateToBankAccounts))
    }
    if (state.permissions.canViewReports) {
        add(QuickActionSpec("Reports & Audit", "Analytics & logs", Icons.Default.Analytics, false, "qa_reports_mgmt", onNavigateToReports))
    }
    if (state.permissions.canRegisterStudents) {
        add(QuickActionSpec("Register Student", "Enroll new member", Icons.Default.PersonAdd, !state.permissions.canReviewApplications, "qa_register", onNavigateToRegister))
        add(QuickActionSpec("Bulk Import", "Excel / CSV upload", Icons.Default.UploadFile, false, "qa_bulk_import", onNavigateToBulkImport))
    }
    if (state.permissions.canViewStudents) {
        add(QuickActionSpec("Student Directory", "Search & filter", Icons.Default.Search, !state.permissions.canRegisterStudents && !state.permissions.canReviewApplications && !state.permissions.canRecordAttendance && !state.permissions.canReviewPayments, "qa_students", onNavigateToStudents))
    }
    if (state.permissions.canViewFeeSettings) {
        add(QuickActionSpec("Fee Settings", if (state.permissions.canManageFeeSettings) "Schedule changes" else "View monthly fee", Icons.Default.Payments, false, "qa_fees", onNavigateToFees))
    }
    add(QuickActionSpec("Academy Hub", "Roles & settings", Icons.Default.Settings, false, "qa_settings", onNavigateToSettings))
}
