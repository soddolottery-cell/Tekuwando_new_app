package com.example.ui.screens.student

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.network.AnnouncementTimeUtils
import com.example.core.network.PaymentSubmission
import com.example.core.network.SubmissionStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.AcademyOfflineBanner
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateCard
import com.example.ui.components.formatCurrency
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDeep

@Composable
fun StudentPaymentHistoryScreen(
    viewModel: StudentPortalViewModel,
    onBack: (() -> Unit)? = null,
    onSubmitPayment: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = AcademyTheme.colors
    val submissions = state.portalData?.paymentSubmissions.orEmpty()
    var selectedFilter by remember { mutableStateOf<SubmissionStatus?>(null) }
    var selectedReceipt by remember { mutableStateOf<PaymentSubmission?>(null) }
    val filtered = if (selectedFilter == null) submissions else submissions.filter { it.status == selectedFilter }

    val approvedTotal = remember(submissions) {
        submissions.filter { it.status == SubmissionStatus.APPROVED }.mapNotNull { it.amount }.sum()
    }
    val approvedCount = remember(submissions) { submissions.count { it.status == SubmissionStatus.APPROVED } }
    val pendingCount = remember(submissions) { submissions.count { it.status == SubmissionStatus.PENDING } }

    selectedReceipt?.let { receiptSub ->
        PaymentReceiptDetailDialog(
            submission = receiptSub,
            studentName = state.portalData?.student?.fullName.orEmpty(),
            studentId = state.portalData?.student?.studentId.orEmpty(),
            onDismiss = { selectedReceipt = null }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.pageBackground)
    ) {
        StudentTopBar(
            eyebrow = "VERIFICATION LEDGER",
            title = "Payment History",
            onBack = onBack,
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.loadPortal(isRefresh = true) }
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.cardSurface),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedFilter == null,
                        onClick = { selectedFilter = null },
                        label = { Text("All (${submissions.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NavyDeep,
                            selectedLabelColor = GoldBright,
                            containerColor = colors.surfaceSubtle,
                            labelColor = colors.textPrimary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedFilter == null,
                            borderColor = colors.divider,
                            selectedBorderColor = GoldPrimary
                        )
                    )
                }
                items(SubmissionStatus.entries) { status ->
                    val count = submissions.count { it.status == status }
                    FilterChip(
                        selected = selectedFilter == status,
                        onClick = { selectedFilter = status },
                        label = { Text("${status.label} ($count)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NavyDeep,
                            selectedLabelColor = GoldBright,
                            containerColor = colors.surfaceSubtle,
                            labelColor = colors.textPrimary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedFilter == status,
                            borderColor = colors.divider,
                            selectedBorderColor = GoldPrimary
                        )
                    )
                }
            }
        }
        HorizontalDivider(color = colors.divider)

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (submissions.isNotEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = colors.cardSurface,
                            border = BorderStroke(1.dp, colors.divider),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("student_payment_history_summary")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = colors.successBg
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Verified,
                                            contentDescription = null,
                                            tint = colors.successFg,
                                            modifier = Modifier
                                                .padding(9.dp)
                                                .size(20.dp)
                                        )
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "Verified payments",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                            color = colors.textSecondary
                                        )
                                        Text(
                                            text = formatCurrency(approvedTotal, state.portalData?.currency ?: "ETB"),
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = colors.brandHeading
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(shape = RoundedCornerShape(50), color = colors.successBg) {
                                        Text(
                                            text = "$approvedCount Paid",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = colors.successFg,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    if (pendingCount > 0) {
                                        Surface(shape = RoundedCornerShape(50), color = colors.warningBg) {
                                            Text(
                                                text = "$pendingCount Pending",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = colors.warningFg,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (state.portalData != null && !state.errorMessage.isNullOrBlank()) {
                    item {
                        AcademyOfflineBanner(
                            subtitle = state.errorMessage,
                            onRetry = { viewModel.loadPortal(isRefresh = true) }
                        )
                    }
                }

                when {
                    state.isLoading && state.portalData == null -> {
                        item { LoadingStateCard("Loading payment history…") }
                    }
                    state.errorMessage != null && state.portalData == null -> {
                        item {
                            ErrorStateCard(
                                message = state.errorMessage.orEmpty(),
                                onRetry = { viewModel.loadPortal(isRefresh = true) }
                            )
                        }
                    }
                    filtered.isEmpty() -> {
                        item {
                            EmptyStateCard(
                                title = "No Payments Yet",
                                subtitle = "Submitted proofs appear here.",
                                icon = Icons.AutoMirrored.Filled.ReceiptLong,
                                actionLabel = "Send Proof",
                                onAction = onSubmitPayment
                            )
                        }
                    }
                    else -> {
                        items(filtered, key = { it.id.ifBlank { it.bankReference + it.submittedAt } }) { item ->
                            StudentPaymentSubmissionCard(
                                submission = item,
                                onViewReceipt = { selectedReceipt = item }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentPaymentSubmissionCard(
    submission: PaymentSubmission,
    onViewReceipt: () -> Unit
) {
    val colors = AcademyTheme.colors
    var expanded by remember { mutableStateOf(false) }
    val (pillBg, pillFg, statusText) = when (submission.status) {
        SubmissionStatus.APPROVED -> Triple(colors.successBg, colors.successFg, "Paid")
        SubmissionStatus.REJECTED -> Triple(colors.errorBg, colors.errorFg, "Rejected")
        SubmissionStatus.PENDING -> Triple(colors.warningBg, colors.warningFg, "Pending")
    }
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, colors.divider),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .clickable { expanded = !expanded }
            .testTag("student_payment_history_card_${submission.id}")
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
                Text(
                    text = submission.amount?.let { formatCurrency(it, submission.currency) } ?: "Payment Receipt",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = colors.brandHeading
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(shape = RoundedCornerShape(50), color = pillBg) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = pillFg,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Hide details" else "Show details",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (submission.billingPeriodLabel.isNotBlank()) {
                    Surface(shape = RoundedCornerShape(8.dp), color = colors.goldChipBg) {
                        Text(
                            text = submission.billingPeriodLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.goldChipFg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                if (submission.isThirdPartyPayment) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.infoBg,
                        modifier = Modifier.testTag("third_party_badge_${submission.id}")
                    ) {
                        Text(
                            text = "Paid for: ${submission.effectiveBeneficiaryName()} (${submission.effectiveBeneficiaryId()})",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.infoFg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            if (submission.bankReference.isNotBlank()) {
                Text(
                    text = "Ref: ${submission.bankReference}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = colors.textPrimary
                )
            }
            if (submission.submittedAt.isNotBlank()) {
                Text(
                    text = "Submitted: ${AnnouncementTimeUtils.formatDisplayTimestamp(submission.submittedAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    HorizontalDivider(color = colors.divider)
                    if (submission.isThirdPartyPayment && submission.payerName.isNotBlank()) {
                        Text(
                            text = "Submitted by: ${submission.payerName} (${submission.payerStudentId})",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary
                        )
                    }
                    if (submission.id.isNotBlank()) {
                        Text(
                            text = "Receipt ID: ${submission.id}",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = colors.textSecondary
                        )
                    }
                    if (submission.reviewedAt.isNotBlank()) {
                        Text(
                            text = "Reviewed: ${AnnouncementTimeUtils.formatDisplayTimestamp(submission.reviewedAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    if (submission.fileName.isNotBlank() || submission.evidenceUrl.isNotBlank()) {
                        Text(
                            text = "Receipt file: ${submission.fileName.ifBlank { "Attached" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.infoFg
                        )
                    }
                    if (submission.notes.isNotBlank()) {
                        Text(
                            text = "Note: ${submission.notes}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary
                        )
                    }
                    OutlinedButton(
                        onClick = onViewReceipt,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.brandHeading.copy(alpha = 0.4f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = colors.surfaceSubtle,
                            contentColor = colors.brandHeading
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .padding(top = 4.dp)
                            .testTag("view_receipt_button_${submission.id}")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Open Payment Receipt", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            if (submission.rejectionReason.isNotBlank()) {
                HorizontalDivider(color = colors.divider)
                Text(
                    text = "Admin Note: ${submission.rejectionReason}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (submission.status == SubmissionStatus.REJECTED) colors.errorFg else colors.textPrimary
                )
            }
        }
    }
}
