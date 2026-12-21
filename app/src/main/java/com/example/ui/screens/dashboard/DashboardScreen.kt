package com.example.ui.screens.dashboard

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.LocalAcademyText
import com.example.ui.components.AcademyDashboardSkeleton
import com.example.ui.components.AcademyLogoBadge
import com.example.ui.components.AcademyOfflineBanner
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.formatCurrency
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SuccessGreen
import java.text.SimpleDateFormat
import java.util.Locale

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
    var showTools by remember { mutableStateOf(false) }

    val shortcuts = buildList {
        if (state.permissions.canRecordAttendance) {
            add(DashboardShortcut("Attendance", Icons.Default.FactCheck, onNavigateToAttendanceMgmt))
        }
        if (state.permissions.canManageExams) {
            add(DashboardShortcut("Exams", Icons.Default.School, onNavigateToAdminExams))
        }
        if (state.permissions.canManageBelts) {
            add(DashboardShortcut("Belt ranks", Icons.Default.MilitaryTech, onNavigateToBeltMgmt))
        }
        if (state.permissions.canManageSchedule || state.permissions.canRecordAttendance) {
            add(DashboardShortcut("Timetable", Icons.Default.CalendarMonth, onNavigateToScheduleMgmt))
        }
    }.take(4)

    Column(
        modifier = Modifier.fillMaxSize().background(colors.pageBackground)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().background(colors.cardSurface)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AcademyLogoBadge(size = 36.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Biruk Taekwondo",
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (showEthiopianCalendar && state.ethiopianCalendar != null) {
                    Text(
                        text = state.ethiopianCalendar!!.formattedDate,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Surface(
                modifier = Modifier.size(44.dp).clickable(onClick = onNavigateToSettings)
                    .testTag("dashboard_profile_button"),
                shape = CircleShape,
                color = colors.surfaceSubtle
            ) {
                androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Badge, contentDescription = "Account and profile settings", tint = colors.textPrimary)
                }
            }
        }
        HorizontalDivider(color = colors.divider, thickness = 1.dp)

        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.loadDashboard(isRefresh = true) },
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                            .clickable(onClick = onNavigateToStudents)
                            .testTag("dashboard_global_student_search"),
                        shape = RoundedCornerShape(13.dp),
                        color = colors.cardSurface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, colors.divider)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.Search, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(21.dp))
                            Text(
                                "Search students, ID or phone",
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (state.isLoading && state.totalStudents == 0 && state.recentStudents.isEmpty()) {
                    item { AcademyDashboardSkeleton() }
                } else if (state.errorMessage != null && state.recentStudents.isEmpty() && state.totalStudents == 0) {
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

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            DashboardSectionHeader("Student overview", action = "View all", onAction = onNavigateToStudents)
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                color = colors.cardSurface,
                                border = androidx.compose.foundation.BorderStroke(1.dp, colors.divider)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        StudentMetric("Total", state.totalStudents, Modifier.weight(1f), onNavigateToStudents)
                                        StudentMetric("Active", state.activeStudents, Modifier.weight(1f), onNavigateToActiveStudents, valueColor = SuccessGreen)
                                        StudentMetric("Inactive", state.inactiveStudents, Modifier.weight(1f), onNavigateToInactiveStudents)
                                    }
                                    val activeRatio = if (state.totalStudents > 0) {
                                        (state.activeStudents.toFloat() / state.totalStudents.toFloat()).coerceIn(0f, 1f)
                                    } else 0f
                                    androidx.compose.foundation.layout.Box(
                                        modifier = Modifier.fillMaxWidth().height(6.dp)
                                            .background(colors.surfaceSubtle, RoundedCornerShape(50))
                                    ) {
                                        androidx.compose.foundation.layout.Box(
                                            modifier = Modifier.fillMaxWidth(activeRatio).height(6.dp)
                                                .background(SuccessGreen, RoundedCornerShape(50))
                                        )
                                    }
                                    val percent = if (state.totalStudents > 0) (activeRatio * 100).toInt() else 0
                                    Text(
                                        text = if (state.totalStudents > 0) "$percent% active" else "No student records yet",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                    val additional = (state.totalStudents - state.activeStudents - state.inactiveStudents).coerceAtLeast(0)
                                    if (additional > 0) {
                                        Text(
                                            text = "$additional other statuses, including terminated",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            DashboardSectionHeader("Needs attention")
                            val hasApplicationPermission = state.permissions.canReviewApplications
                            val hasPaymentPermission = state.permissions.canReviewPayments
                            val appCount = state.pendingApplicationsCount
                            val paymentCount = state.pendingPaymentsCount
                            if (hasApplicationPermission && appCount != null) {
                                PendingTaskRow("Student applications", appCount, Icons.Default.HowToReg, onNavigateToApplications)
                            }
                            if (hasPaymentPermission && paymentCount != null) {
                                PendingTaskRow("Payment receipts", paymentCount, Icons.AutoMirrored.Filled.ReceiptLong, onNavigateToPaymentReview)
                            }
                            if ((!hasApplicationPermission || appCount == null) && (!hasPaymentPermission || paymentCount == null)) {
                                if (hasApplicationPermission || hasPaymentPermission) {
                                    Text("Pending items are temporarily unavailable.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                } else {
                                    Text("No pending work for this role.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                }
                            } else if ((!hasApplicationPermission || appCount == 0) && (!hasPaymentPermission || paymentCount == 0)) {
                                Text("You're all caught up", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            DashboardSectionHeader("Quick actions", action = "All tools", onAction = { showTools = true })
                            if (shortcuts.isEmpty()) {
                                Text("No quick actions are available for this role.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    shortcuts.forEach { shortcut ->
                                        ShortcutItem(shortcut, Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    item {
                        if (state.permissions.canViewFeeSettings) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                DashboardSectionHeader("Financial overview", action = "Open finance", onAction = onNavigateToFees)
                                Surface(
                                    modifier = Modifier.fillMaxWidth().clickable(onClick = onNavigateToFees),
                                    shape = RoundedCornerShape(14.dp),
                                    color = colors.cardSurface,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.divider)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text("Configured monthly fee", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                            Text(
                                                state.feeSettings?.let { formatCurrency(it.currentFee, it.currency) } ?: "Not available",
                                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                                                color = colors.textPrimary
                                            )
                                            if (state.feeSettings?.pendingChange != null) {
                                                Text("A fee change is scheduled", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                            }
                                        }
                                        Icon(Icons.Default.Payments, contentDescription = null, tint = colors.textSecondary)
                                    }
                                }
                                Text("This is a fee setting, not collected revenue.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            DashboardSectionHeader("Recent activity", action = "View all", onAction = onNavigateToReports)
                            val recent = state.recentActivities.take(3)
                            if (recent.isEmpty()) {
                                Text("No recent activity available.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            } else {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = colors.cardSurface,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.divider)
                                ) {
                                    Column {
                                        recent.forEachIndexed { index, activity ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Surface(shape = CircleShape, color = colors.surfaceSubtle, modifier = Modifier.size(34.dp)) {
                                                    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = when (activity.kind) {
                                                                DashboardActivityKind.STUDENT_RECORD -> Icons.Default.Group
                                                                DashboardActivityKind.APPLICATION_RECORD -> Icons.Default.HowToReg
                                                                DashboardActivityKind.PAYMENT_SUBMISSION -> Icons.AutoMirrored.Filled.ReceiptLong
                                                                DashboardActivityKind.FEE_SETTING -> Icons.Default.Payments
                                                            },
                                                            contentDescription = null,
                                                            tint = colors.iconTint,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(
                                                        text = activityLabel(activity),
                                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                                        color = colors.textPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = activityDateLabel(activity.timestamp),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = colors.textSecondary
                                                    )
                                                }
                                            }
                                            if (index != recent.lastIndex) HorizontalDivider(color = colors.divider)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTools) {
        AdminManagementDialog(
            state = state,
            onDismiss = { showTools = false },
            onStudents = onNavigateToStudents,
            onRegister = onNavigateToRegister,
            onApplications = onNavigateToApplications,
            onBulkImport = onNavigateToBulkImport,
            onAttendance = onNavigateToAttendanceMgmt,
            onSchedule = onNavigateToScheduleMgmt,
            onExams = onNavigateToAdminExams,
            onBelts = onNavigateToBeltMgmt,
            onPayments = onNavigateToPaymentReview,
            onFees = onNavigateToFees,
            onBanks = onNavigateToBankAccounts,
            onStaff = onNavigateToStaffMgmt,
            onReports = onNavigateToReports,
            onSettings = onNavigateToSettings
        )
    }
}

private data class DashboardShortcut(val label: String, val icon: ImageVector, val onClick: () -> Unit)

@Composable
private fun DashboardSectionHeader(title: String, action: String? = null, onAction: (() -> Unit)? = null) {
    val colors = AcademyTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = colors.textPrimary)
        if (action != null && onAction != null) {
            Text(
                action,
                modifier = Modifier.clickable(onClick = onAction).padding(vertical = 8.dp),
                style = MaterialTheme.typography.labelLarge,
                color = colors.brandHeading
            )
        }
    }
}

@Composable
private fun StudentMetric(label: String, value: Int, modifier: Modifier, onClick: () -> Unit, valueColor: Color = AcademyTheme.colors.textPrimary) {
    val colors = AcademyTheme.colors
    Column(
        modifier = modifier.height(76.dp).clickable(onClick = onClick)
            .semantics { contentDescription = "$label students: $value" },
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            value.toString(),
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace),
            color = valueColor,
            maxLines = 1
        )
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
    }
}

@Composable
private fun PendingTaskRow(label: String, count: Int, icon: ImageVector, onClick: () -> Unit) {
    val colors = AcademyTheme.colors
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).height(52.dp),
        shape = RoundedCornerShape(12.dp),
        color = colors.cardSurface
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(19.dp))
            Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
            if (count > 0) {
                Surface(shape = RoundedCornerShape(50), color = colors.warningBg) {
                    Text(count.toString(), modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), color = colors.warningFg, style = MaterialTheme.typography.labelLarge)
                }
            } else {
                Text("0", color = colors.textSecondary, style = MaterialTheme.typography.bodySmall)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = "Open $label", tint = colors.textSecondary)
        }
    }
}

@Composable
private fun ShortcutItem(shortcut: DashboardShortcut, modifier: Modifier = Modifier) {
    val colors = AcademyTheme.colors
    Column(
        modifier = modifier.height(88.dp).clickable(onClick = shortcut.onClick)
            .semantics { contentDescription = "Open ${shortcut.label}" },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Surface(shape = RoundedCornerShape(14.dp), color = colors.surfaceSubtle, modifier = Modifier.size(46.dp)) {
            androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                Icon(shortcut.icon, contentDescription = null, tint = colors.iconTint, modifier = Modifier.size(23.dp))
            }
        }
        Text(shortcut.label, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium), color = colors.textPrimary, maxLines = 2)
    }
}

private fun activityLabel(activity: DashboardActivity): String {
    val raw = activity.title
    return when (activity.kind) {
        DashboardActivityKind.STUDENT_RECORD -> if (raw.startsWith("Registered", true)) "New student registered" else "Student record updated"
        DashboardActivityKind.APPLICATION_RECORD -> "Student application updated"
        DashboardActivityKind.PAYMENT_SUBMISSION -> "Payment receipt updated"
        DashboardActivityKind.FEE_SETTING -> "Fee settings updated"
    }
}

private fun activityDateLabel(timestamp: String): String {
    if (timestamp.isBlank()) return "Recent"
    val datePart = timestamp.take(10)
    return if (datePart.length == 10 && datePart[4] == '-') datePart else "Recent"
}

@Composable
private fun AdminManagementDialog(
    state: DashboardUiState,
    onDismiss: () -> Unit,
    onStudents: () -> Unit,
    onRegister: () -> Unit,
    onApplications: () -> Unit,
    onBulkImport: () -> Unit,
    onAttendance: () -> Unit,
    onSchedule: () -> Unit,
    onExams: () -> Unit,
    onBelts: () -> Unit,
    onPayments: () -> Unit,
    onFees: () -> Unit,
    onBanks: () -> Unit,
    onStaff: () -> Unit,
    onReports: () -> Unit,
    onSettings: () -> Unit
) {
    val p = state.permissions
    val groups = buildList {
        if (p.canViewStudents || p.canRegisterStudents || p.canReviewApplications) {
            add("Student management" to buildList {
                if (p.canViewStudents) add("Student directory" to (Icons.Default.Group to onStudents))
                if (p.canRegisterStudents) add("Student registration" to (Icons.Default.HowToReg to onRegister))
                if (p.canReviewApplications) add("Student applications" to (Icons.Default.HowToReg to onApplications))
                if (p.canRegisterStudents) add("Bulk import" to (Icons.Default.UploadFile to onBulkImport))
            })
        }
        if (p.canRecordAttendance || p.canManageExams || p.canManageBelts || p.canManageSchedule) {
            add("Training & academy" to buildList {
                if (p.canRecordAttendance) add("Attendance" to (Icons.Default.FactCheck to onAttendance))
                if (p.canManageSchedule || p.canRecordAttendance) add("Training timetable" to (Icons.Default.CalendarMonth to onSchedule))
                if (p.canManageExams) add("Exams & alerts" to (Icons.Default.School to onExams))
                if (p.canManageBelts) add("Belt ranks" to (Icons.Default.MilitaryTech to onBelts))
            })
        }
        if (p.canReviewPayments || p.canViewFeeSettings || p.canManageFeeSettings) {
            add("Finance" to buildList {
                if (p.canReviewPayments) add("Payment verification" to (Icons.AutoMirrored.Filled.ReceiptLong to onPayments))
                if (p.canViewFeeSettings) add("Fee settings" to (Icons.Default.Payments to onFees))
                if (p.canManageFeeSettings) add("Bank accounts" to (Icons.Default.AccountBalance to onBanks))
            })
        }
        if (p.canManageStaff) add("Staff management" to listOf("Coaches & staff" to (Icons.Default.Badge to onStaff)))
        if (p.canViewReports) add("Reports & insights" to listOf("Analytics & activity history" to (Icons.Default.Analytics to onReports)))
        add("Settings" to listOf("Academy & account settings" to (Icons.Default.Settings to onSettings)))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("All tools", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                groups.forEach { (heading, items) ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(heading, style = MaterialTheme.typography.labelLarge, color = AcademyTheme.colors.textSecondary)
                        items.forEachIndexed { index, item ->
                            Row(
                                modifier = Modifier.fillMaxWidth().height(52.dp).clickable {
                                    onDismiss()
                                    item.second.second()
                                }.padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(item.second.first, contentDescription = null, tint = AcademyTheme.colors.iconTint, modifier = Modifier.size(20.dp))
                                Text(item.first, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = AcademyTheme.colors.textPrimary)
                                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = AcademyTheme.colors.textSecondary)
                            }
                            if (index != items.lastIndex) HorizontalDivider(color = AcademyTheme.colors.divider)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
