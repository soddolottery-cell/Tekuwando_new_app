package com.example.ui.screens.parent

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.LocalAcademyText
import com.example.core.network.AdminSession
import com.example.core.network.PaymentSubmission
import com.example.core.network.SubmissionStatus
import com.example.ui.components.AcademyListSkeleton
import com.example.ui.components.AcademyOfflineBanner
import com.example.ui.components.AcademySectionHeader
import com.example.ui.components.AcademySurfaceCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.formatCurrency
import com.example.ui.screens.student.PaymentReceiptDetailDialog
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun ParentAttendanceScreen(
    viewModel: ParentPortalViewModel,
    session: AdminSession
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = AcademyTheme.colors
    val text = LocalAcademyText.current
    val child = state.selectedChild()

    Column(modifier = Modifier.fillMaxSize().background(colors.pageBackground)) {
        ParentTopBar(
            eyebrow = text.parentPortal.uppercase(),
            title = text.attendance,
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.loadPortal(isRefresh = true) }
        )

        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().widthIn(max = 820.dp).testTag("parent_attendance_screen"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when {
                    state.isLoading && state.data == null -> item { AcademyListSkeleton() }
                    state.backendGapNotice != null -> item {
                        ParentBackendGapCard(
                            notice = state.backendGapNotice.orEmpty(),
                            session = session,
                            onRetry = { viewModel.loadPortal(isRefresh = true) },
                            onLogout = viewModel::logout
                        )
                    }
                    state.errorMessage != null && state.data == null -> item {
                        ErrorStateCard(message = state.errorMessage.orEmpty(), onRetry = { viewModel.loadPortal(isRefresh = true) })
                    }
                    child == null -> item {
                        EmptyStateCard(title = "No Linked Student", subtitle = "No child attendance records available.", icon = Icons.Default.FactCheck)
                    }
                    else -> {
                        if (!state.errorMessage.isNullOrBlank()) {
                            item {
                                AcademyOfflineBanner(
                                    subtitle = state.errorMessage,
                                    onRetry = { viewModel.loadPortal(isRefresh = true) }
                                )
                            }
                        }
                        item {
                            ParentChildSelectorBar(
                                children = state.data?.children.orEmpty(),
                                selectedChildId = child.student.studentId,
                                onSelectChild = viewModel::selectChild
                            )
                        }
                        item {
                            val records = child.attendanceRecords
                            val present = records.count { it.status.contains("present", ignoreCase = true) }
                            val late = records.count { it.status.contains("late", ignoreCase = true) }
                            val absent = records.count { it.status.contains("absent", ignoreCase = true) }
                            AcademySurfaceCard(contentPadding = 14.dp, modifier = Modifier.testTag("parent_attendance_summary_card")) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${child.student.fullName} • Summary", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                                    Surface(shape = RoundedCornerShape(50), color = colors.surfaceSubtle) {
                                        Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Lock, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(12.dp))
                                            Text("Read-Only", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                        }
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AttendancePill("Present", present, colors.successBg, colors.successFg, Modifier.weight(1f))
                                    AttendancePill("Late", late, colors.warningBg, colors.warningFg, Modifier.weight(1f))
                                    AttendancePill("Absent", absent, colors.errorBg, colors.errorFg, Modifier.weight(1f))
                                }
                            }
                        }
                        if (child.attendanceRecords.isEmpty()) {
                            item {
                                EmptyStateCard(title = "No Attendance Recorded", subtitle = "Session attendance logs for ${child.student.fullName} will appear here.", icon = Icons.Default.FactCheck)
                            }
                        } else {
                            items(child.attendanceRecords, key = { it.id.ifBlank { "${it.date}_${it.sessionName}" } }) { entry ->
                                val isPresent = entry.status.contains("present", ignoreCase = true)
                                val isLate = entry.status.contains("late", ignoreCase = true)
                                val (bg, fg) = when {
                                    isPresent -> colors.successBg to colors.successFg
                                    isLate -> colors.warningBg to colors.warningFg
                                    else -> colors.errorBg to colors.errorFg
                                }
                                AcademySurfaceCard(contentPadding = 12.dp) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(entry.sessionName.ifBlank { "Training Session" }, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = colors.textPrimary)
                                            Text(entry.date, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = colors.textSecondary)
                                        }
                                        Surface(shape = RoundedCornerShape(50), color = bg) {
                                            Text(entry.status, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = fg, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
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
}

@Composable
private fun AttendancePill(label: String, count: Int, bg: androidx.compose.ui.graphics.Color, fg: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(12.dp), color = bg, modifier = modifier) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(count.toString(), style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold), color = fg)
            Text(label, style = MaterialTheme.typography.labelSmall, color = fg)
        }
    }
}

@Composable
fun ParentScheduleScreen(
    viewModel: ParentPortalViewModel,
    session: AdminSession
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = AcademyTheme.colors
    val text = LocalAcademyText.current
    val child = state.selectedChild()

    Column(modifier = Modifier.fillMaxSize().background(colors.pageBackground)) {
        ParentTopBar(
            eyebrow = text.parentPortal.uppercase(),
            title = text.trainingSchedule,
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.loadPortal(isRefresh = true) }
        )

        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().widthIn(max = 820.dp).testTag("parent_schedule_screen"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when {
                    state.isLoading && state.data == null -> item { AcademyListSkeleton() }
                    state.backendGapNotice != null -> item {
                        ParentBackendGapCard(
                            notice = state.backendGapNotice.orEmpty(),
                            session = session,
                            onRetry = { viewModel.loadPortal(isRefresh = true) },
                            onLogout = viewModel::logout
                        )
                    }
                    state.errorMessage != null && state.data == null -> item {
                        ErrorStateCard(message = state.errorMessage.orEmpty(), onRetry = { viewModel.loadPortal(isRefresh = true) })
                    }
                    child == null -> item {
                        EmptyStateCard(title = "No Linked Student", subtitle = "No training schedule available.", icon = Icons.Default.CalendarMonth)
                    }
                    else -> {
                        if (!state.errorMessage.isNullOrBlank()) {
                            item {
                                AcademyOfflineBanner(
                                    subtitle = state.errorMessage,
                                    onRetry = { viewModel.loadPortal(isRefresh = true) }
                                )
                            }
                        }
                        item {
                            ParentChildSelectorBar(
                                children = state.data?.children.orEmpty(),
                                selectedChildId = child.student.studentId,
                                onSelectChild = viewModel::selectChild
                            )
                        }
                        if (child.trainingSchedule.isEmpty()) {
                            item {
                                EmptyStateCard(title = "No Sessions Scheduled", subtitle = "Weekly timetable for ${child.student.fullName} will appear here.", icon = Icons.Default.CalendarMonth)
                            }
                        } else {
                            items(child.trainingSchedule, key = { it.id.ifBlank { "${it.dayOfWeek}_${it.timeRange}" } }) { item ->
                                val cancelled = item.status.contains("cancel", ignoreCase = true)
                                AcademySurfaceCard(
                                    borderColor = if (cancelled) colors.errorFg.copy(alpha = 0.45f) else colors.divider,
                                    contentPadding = 14.dp
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("${item.dayOfWeek} • ${item.timeRange}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.brandHeading)
                                        if (cancelled) {
                                            Surface(shape = RoundedCornerShape(50), color = colors.errorBg) {
                                                Text("Cancelled", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = colors.errorFg, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                            }
                                        }
                                    }
                                    Text(
                                        text = listOfNotNull(
                                            item.groupName.takeIf { it.isNotBlank() },
                                            item.location.takeIf { it.isNotBlank() },
                                            item.coach.takeIf { it.isNotBlank() }?.let { "Coach: $it" }
                                        ).joinToString(" • "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                    if (item.changeNote.isNotBlank()) {
                                        Text(item.changeNote, style = MaterialTheme.typography.labelSmall, color = colors.warningFg)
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

@Composable
fun ParentPaymentsScreen(
    viewModel: ParentPortalViewModel,
    session: AdminSession
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = AcademyTheme.colors
    val text = LocalAcademyText.current
    val child = state.selectedChild()
    var previewSubmission by remember { mutableStateOf<PaymentSubmission?>(null) }

    if (previewSubmission != null && child != null) {
        PaymentReceiptDetailDialog(
            submission = previewSubmission!!,
            studentName = child.student.fullName,
            studentId = child.student.studentId,
            onDismiss = { previewSubmission = null }
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.pageBackground)) {
        ParentTopBar(
            eyebrow = text.parentPortal.uppercase(),
            title = text.navPayments,
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.loadPortal(isRefresh = true) }
        )

        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().widthIn(max = 820.dp).testTag("parent_payments_screen"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when {
                    state.isLoading && state.data == null -> item { AcademyListSkeleton() }
                    state.backendGapNotice != null -> item {
                        ParentBackendGapCard(
                            notice = state.backendGapNotice.orEmpty(),
                            session = session,
                            onRetry = { viewModel.loadPortal(isRefresh = true) },
                            onLogout = viewModel::logout
                        )
                    }
                    state.errorMessage != null && state.data == null -> item {
                        ErrorStateCard(message = state.errorMessage.orEmpty(), onRetry = { viewModel.loadPortal(isRefresh = true) })
                    }
                    child == null -> item {
                        EmptyStateCard(title = "No Linked Student", subtitle = "No fee records available.", icon = Icons.Default.Payments)
                    }
                    else -> {
                        if (!state.errorMessage.isNullOrBlank()) {
                            item {
                                AcademyOfflineBanner(
                                    subtitle = state.errorMessage,
                                    onRetry = { viewModel.loadPortal(isRefresh = true) }
                                )
                            }
                        }
                        item {
                            ParentChildSelectorBar(
                                children = state.data?.children.orEmpty(),
                                selectedChildId = child.student.studentId,
                                onSelectChild = viewModel::selectChild
                            )
                        }
                        item {
                            AcademySurfaceCard(contentPadding = 16.dp, modifier = Modifier.testTag("parent_fee_status_card")) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column {
                                        Text(child.student.fullName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                                        Text(child.currentBillingPeriod.ifBlank { "Current Billing Period" }, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                    }
                                    Surface(shape = RoundedCornerShape(50), color = colors.goldChipBg) {
                                        Text(
                                            text = child.monthlyFeeStatus.ifBlank { "Recorded" },
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = colors.goldChipFg,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                child.monthlyFee?.let { fee ->
                                    Text(
                                        text = formatCurrency(fee, child.currency),
                                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                                        color = colors.brandHeading
                                    )
                                }
                                Surface(shape = RoundedCornerShape(10.dp), color = colors.infoBg, modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Info, contentDescription = null, tint = colors.infoFg, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = "Parents view verified fee history here. New bank proof uploads are submitted through the Student Portal or Dojang Desk.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.infoFg
                                        )
                                    }
                                }
                            }
                        }
                        item { AcademySectionHeader(title = "Payment History", icon = Icons.Default.ReceiptLong) }
                        if (child.paymentSubmissions.isEmpty()) {
                            item {
                                EmptyStateCard(title = "No Payment Submissions", subtitle = "Submitted bank receipts for ${child.student.fullName} will appear here.", icon = Icons.Default.ReceiptLong)
                            }
                        } else {
                            items(child.paymentSubmissions, key = { it.id }) { sub ->
                                val (bg, fg) = when (sub.status) {
                                    SubmissionStatus.APPROVED -> colors.successBg to colors.successFg
                                    SubmissionStatus.REJECTED -> colors.errorBg to colors.errorFg
                                    SubmissionStatus.PENDING -> colors.warningBg to colors.warningFg
                                }
                                AcademySurfaceCard(
                                    onClick = { previewSubmission = sub },
                                    contentPadding = 14.dp,
                                    modifier = Modifier.testTag("parent_payment_card_${sub.id}")
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(sub.billingPeriodLabel.ifBlank { "Monthly Payment" }, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                                            Text("Ref: ${sub.bankReference.ifBlank { "—" }}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = colors.textSecondary)
                                        }
                                        Surface(shape = RoundedCornerShape(50), color = bg) {
                                            Text(sub.status.label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = fg, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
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
}
