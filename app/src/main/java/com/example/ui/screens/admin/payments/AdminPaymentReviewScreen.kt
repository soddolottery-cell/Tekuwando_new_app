package com.example.ui.screens.admin.payments

import android.content.Intent
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.animation.animateContentSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.core.network.EvidenceContent
import com.example.core.network.PaymentSubmission
import com.example.core.network.SubmissionStatus
import com.example.ui.components.AcademyCompactHeader
import com.example.ui.components.AcademyIconButton
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateCard
import com.example.ui.components.SuccessBanner
import com.example.ui.components.formatCurrency
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SuccessGreen
import java.io.File

@Composable
fun AdminPaymentReviewScreen(
    viewModel: AdminPaymentReviewViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = AcademyTheme.colors
    var decisionTarget by remember { mutableStateOf<Pair<PaymentSubmission, Boolean>?>(null) }
    var decisionNote by remember { mutableStateOf("") }

    decisionTarget?.let { (submission, approve) ->
        AlertDialog(
            onDismissRequest = { decisionTarget = null },
            shape = RoundedCornerShape(22.dp),
            containerColor = colors.cardSurface,
            titleContentColor = colors.brandHeading,
            textContentColor = colors.textPrimary,
            title = {
                Text(
                    text = if (approve) "Approve Payment Receipt?" else "Reject Payment Receipt?",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(
                    modifier = Modifier.imePadding().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val amt = submission.amount?.let { formatCurrency(it, submission.currency) } ?: "Submitted amount"
                    val targetName = submission.effectiveBeneficiaryName().ifBlank { submission.effectiveBeneficiaryId() }
                    val payerNote = if (submission.isThirdPartyPayment && submission.payerName.isNotBlank()) {
                        " (Submitted by ${submission.payerName} / ${submission.payerStudentId})"
                    } else ""
                    Text(
                        text = "${if (approve) "Confirm" else "Reject"} $amt for beneficiary $targetName$payerNote (Ref: ${submission.bankReference.ifBlank { "N/A" }}).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary
                    )
                    OutlinedTextField(
                        value = decisionNote,
                        onValueChange = { decisionNote = it },
                        label = { Text(if (approve) "Approval Note (Optional)" else "Rejection Reason") },
                        maxLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.brandHeading,
                            unfocusedBorderColor = colors.divider,
                            focusedLabelColor = colors.brandHeading,
                            unfocusedLabelColor = colors.textSecondary,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary,
                            cursorColor = colors.brandHeading
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("payment_decision_reason_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val note = decisionNote
                        decisionTarget = null
                        decisionNote = ""
                        viewModel.decidePayment(submission.id, approve, note)
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (approve) SuccessGreen else ErrorRed,
                        contentColor = PureWhite
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("confirm_payment_decision_button")
                ) {
                    Text(if (approve) "Confirm Approval" else "Confirm Rejection", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        decisionTarget = null
                        decisionNote = ""
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Cancel", color = colors.textSecondary) }
            }
        )
    }

    if (state.showAuditDialog) {
        AlertDialog(
            onDismissRequest = viewModel::dismissDuplicateAuditDialog,
            shape = RoundedCornerShape(22.dp),
            containerColor = colors.cardSurface,
            titleContentColor = colors.brandHeading,
            textContentColor = colors.textPrimary,
            title = {
                Text(
                    text = "Blocked Duplicate Payment Audit",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                if (state.isLoadingAuditLogs) {
                    Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = GoldBright)
                    }
                } else if (state.duplicateAuditLogs.isEmpty()) {
                    Text("No duplicate payment attempts have been logged.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.duplicateAuditLogs, key = { it.id }) { log ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.surfaceSubtle,
                                border = BorderStroke(1.dp, colors.divider)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = "Beneficiary: ${log.beneficiaryName.ifBlank { log.beneficiaryStudentId }} (${log.billingPeriodLabel})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.brandHeading
                                    )
                                    Text(
                                        text = "Attempted by: ${log.payerName.ifBlank { log.payerStudentId }} • Ref: ${log.bankReference}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textPrimary
                                    )
                                    Text(log.reason, style = MaterialTheme.typography.labelSmall, color = colors.errorFg)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = viewModel::dismissDuplicateAuditDialog,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Close", color = colors.brandHeading, fontWeight = FontWeight.SemiBold) }
            }
        )
    }

    state.viewingSubmission?.let { viewing ->
        ReceiptViewerDialog(
            submission = viewing,
            isLoading = state.isLoadingEvidence,
            evidence = state.evidenceContent,
            error = state.evidenceError,
            decisionError = state.errorMessage,
            isSubmitting = state.isSubmitting,
            onDismiss = viewModel::closeReceiptViewer,
            onApprove = {
                decisionNote = ""
                decisionTarget = viewing to true
            },
            onReject = {
                decisionNote = ""
                decisionTarget = viewing to false
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.pageBackground)
    ) {
        AcademyCompactHeader(
            eyebrow = "FINANCIAL VERIFICATION",
            title = "Payment Review",
            onBack = onBack,
            backTestTag = "payments_back_button",
            actions = {
                if (state.canReviewPayments) {
                    AcademyIconButton(
                        onClick = viewModel::openDuplicateAuditDialog,
                        icon = Icons.Default.History,
                        contentDescription = "Duplicate payment audit",
                        tint = GoldBright,
                        modifier = Modifier.testTag("payments_duplicate_audit_button")
                    )
                    AcademyIconButton(
                        onClick = viewModel::loadSubmissions,
                        icon = Icons.Default.Refresh,
                        contentDescription = "Refresh payment submissions",
                        modifier = Modifier.testTag("payments_refresh_button")
                    )
                }
            }
        )

        if (!state.canReviewPayments) {
            Box(modifier = Modifier.padding(16.dp)) {
                EmptyStateCard(
                    title = "Administrator Access Required",
                    subtitle = "Only ADMIN accounts can inspect uploaded payment receipts or approve/reject submissions.",
                    icon = Icons.Default.Lock
                )
            }
            return
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.cardSurface),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = viewModel::onSearchQueryChange,
                    placeholder = { Text("Search student, ID, period, or bank ref…") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = colors.iconTint) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.brandHeading,
                        unfocusedBorderColor = colors.divider,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        cursorColor = colors.brandHeading
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("payments_search_input")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PaymentReviewFilter.entries) { filter ->
                        val selected = state.filter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.onFilterChange(filter) },
                            label = { Text(filter.label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NavyDeep,
                                selectedLabelColor = GoldBright,
                                containerColor = colors.surfaceSubtle,
                                labelColor = colors.textPrimary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = colors.divider,
                                selectedBorderColor = GoldPrimary.copy(alpha = 0.7f)
                            ),
                            modifier = Modifier.testTag("payment_filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }
        }

        if (!state.errorMessage.isNullOrBlank() && state.submissions.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, top = 12.dp, end = 16.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.errorBg,
                    border = BorderStroke(1.dp, colors.errorFg.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .testTag("payment_review_error_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = colors.errorFg)
                        Text(
                            text = state.errorMessage.orEmpty(),
                            color = colors.errorFg,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = viewModel::loadSubmissions,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("payment_review_retry_button")
                        ) {
                            Text("Retry", color = colors.errorFg, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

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
            if (!state.successMessage.isNullOrBlank()) {
                item { SuccessBanner(message = state.successMessage.orEmpty()) }
            }

            when {
                state.isLoading && state.submissions.isEmpty() -> {
                    item { LoadingStateCard("Loading payment submissions…") }
                }
                state.errorMessage != null && state.submissions.isEmpty() -> {
                    item {
                        ErrorStateCard(
                            message = state.errorMessage.orEmpty(),
                            onRetry = viewModel::loadSubmissions
                        )
                    }
                }
                state.filteredSubmissions.isEmpty() -> {
                    item {
                        EmptyStateCard(
                            title = "No ${state.filter.label} Payments",
                            subtitle = "No payment evidence submissions match the selected filter.",
                            icon = Icons.Default.ReceiptLong
                        )
                    }
                }
                else -> {
                    items(state.filteredSubmissions, key = { it.id.ifBlank { it.bankReference + it.studentId } }) { item ->
                        PaymentSubmissionCard(
                            submission = item,
                            isSubmitting = state.isSubmitting,
                            onViewEvidence = { viewModel.openReceiptViewer(item) },
                            onApprove = {
                                decisionNote = ""
                                decisionTarget = item to true
                            },
                            onReject = {
                                decisionNote = ""
                                decisionTarget = item to false
                            }
                        )
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun PaymentSubmissionCard(
    submission: PaymentSubmission,
    isSubmitting: Boolean,
    onViewEvidence: () -> Unit,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    val colors = AcademyTheme.colors
    val (pillBg, pillFg) = when (submission.status) {
        SubmissionStatus.APPROVED -> colors.successBg to colors.successFg
        SubmissionStatus.REJECTED -> colors.errorBg to colors.errorFg
        SubmissionStatus.PENDING -> colors.warningBg to colors.warningFg
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
        border = BorderStroke(1.dp, colors.divider),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .testTag("payment_card_${submission.id}")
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
                val displayBenName = submission.effectiveBeneficiaryName().ifBlank { "Student name unavailable" }
                val displayBenId = submission.effectiveBeneficiaryId().ifBlank { "Student ID unavailable" }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayBenName,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (submission.effectiveBeneficiaryName().isNotBlank()) colors.textPrimary else colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Beneficiary ID: $displayBenId",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = if (submission.effectiveBeneficiaryId().isNotBlank()) colors.brandHeading else colors.textSecondary
                    )
                }
                Surface(shape = RoundedCornerShape(50), color = pillBg) {
                    Text(
                        text = submission.status.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = pillFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (submission.isThirdPartyPayment) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.infoBg,
                    modifier = Modifier.fillMaxWidth().testTag("admin_third_party_badge_${submission.id}")
                ) {
                    Text(
                        text = "Third-Party Payment • Payer: ${submission.payerName.ifBlank { "Student" }} (${submission.payerStudentId})",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.infoFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val currencyLabel = submission.currency.ifBlank { "ETB" }
                Text(
                    text = submission.amount?.let { formatCurrency(it, currencyLabel) } ?: "Amount unavailable",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (submission.amount != null) colors.brandHeading else colors.textSecondary
                )
                val hasPeriod = submission.billingPeriodLabel.isNotBlank()
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (hasPeriod) colors.goldChipBg else colors.surfaceSubtle
                ) {
                    Text(
                        text = submission.billingPeriodLabel.ifBlank { "Billing period unavailable" },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (hasPeriod) colors.goldChipFg else colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = "Bank Reference: ${submission.bankReference.ifBlank { "Unavailable" }}",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = if (submission.bankReference.isNotBlank()) colors.textPrimary else colors.textSecondary
            )
            Text(
                text = "Submitted: ${submission.submittedAt.takeIf { it.isNotBlank() }?.let(com.example.core.network.AnnouncementTimeUtils::formatReadableDateTime) ?: "Unavailable"}",
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = colors.textSecondary
            )
            if (submission.rejectionReason.isNotBlank()) {
                Text(
                    text = "Note: ${submission.rejectionReason}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (submission.status == SubmissionStatus.REJECTED) colors.errorFg else colors.textSecondary
                )
            }

            HorizontalDivider(color = colors.divider)

            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onViewEvidence,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, colors.divider),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.brandHeading),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("view_evidence_button_${submission.id}")
                ) {
                    Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Receipt")
                }

                if (submission.status == SubmissionStatus.PENDING) {
                    OutlinedButton(
                        onClick = onReject,
                        enabled = !isSubmitting,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, colors.errorFg.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.errorFg),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("reject_payment_button_${submission.id}")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reject")
                    }
                    Button(
                        onClick = onApprove,
                        enabled = !isSubmitting,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = GoldBright),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("approve_payment_button_${submission.id}")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Approve")
                    }
                }
            }
        }
    }
}

@Composable
private fun ReceiptViewerDialog(
    submission: PaymentSubmission,
    isLoading: Boolean,
    evidence: EvidenceContent?,
    error: String?,
    decisionError: String?,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    val colors = AcademyTheme.colors
    val context = LocalContext.current
    var pdfOpenError by remember(submission.id) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        containerColor = colors.cardSurface,
        titleContentColor = colors.brandHeading,
        textContentColor = colors.textPrimary,
        title = {
            Text(
                text = "Payment Receipt • ${submission.studentName.ifBlank { submission.studentId.ifBlank { "Student" } }}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!decisionError.isNullOrBlank()) {
                    Surface(shape = RoundedCornerShape(10.dp), color = colors.errorBg) {
                        Text(
                            text = decisionError,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.errorFg,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                Text(
                    text = "Ref: ${submission.bankReference.ifBlank { "Unavailable" }}",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = if (submission.bankReference.isNotBlank()) colors.brandHeading else colors.textSecondary
                )

                when {
                    isLoading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = GoldBright)
                        }
                    }
                    error != null -> {
                        Surface(shape = RoundedCornerShape(12.dp), color = colors.errorBg) {
                            Text(
                                text = error,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.errorFg,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                    evidence != null -> {
                        val isTextMessage = evidence.mimeType.startsWith("text/", ignoreCase = true) ||
                            evidence.fileName.endsWith(".txt", ignoreCase = true)
                        val isPdf = evidence.mimeType.contains("pdf", ignoreCase = true) ||
                            evidence.fileName.endsWith(".pdf", ignoreCase = true)
                        val bytes = evidence.rawBytes ?: evidence.base64Data?.let {
                            runCatching { Base64.decode(it, Base64.DEFAULT) }.getOrNull()
                        }

                        if (isTextMessage && bytes != null && bytes.isNotEmpty()) {
                            val messageText = remember(bytes) {
                                runCatching { String(bytes, Charsets.UTF_8).trim() }.getOrDefault("")
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = colors.surfaceSubtle,
                                border = BorderStroke(1.dp, colors.divider),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Received Confirmation Message",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = colors.brandHeading
                                    )
                                    Text(
                                        text = messageText.ifBlank { submission.notes.ifBlank { "No message content." } },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textPrimary
                                    )
                                }
                            }
                        } else if (isPdf) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = colors.surfaceSubtle,
                                border = BorderStroke(1.dp, colors.divider),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PictureAsPdf,
                                        contentDescription = "PDF receipt",
                                        tint = ErrorRed,
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Text(
                                        text = evidence.fileName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.textPrimary
                                    )
                                    if (bytes != null && bytes.isNotEmpty()) {
                                        Button(
                                            onClick = {
                                                pdfOpenError = null
                                                runCatching {
                                                    val dir = File(context.cacheDir, "receipts").apply { mkdirs() }
                                                    val file = File(dir, evidence.fileName.ifBlank { "receipt_${submission.id}.pdf" })
                                                    file.writeBytes(bytes)
                                                    val uri = FileProvider.getUriForFile(
                                                        context,
                                                        "${context.packageName}.fileprovider",
                                                        file
                                                    )
                                                    val intent = Intent(Intent.ACTION_VIEW).apply {
                                                        setDataAndType(uri, "application/pdf")
                                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                    }
                                                    context.startActivity(intent)
                                                }.onFailure {
                                                    pdfOpenError = "No PDF viewer app found on this device to open ${evidence.fileName}."
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = GoldBright)
                                        ) {
                                            Text("Open PDF Receipt")
                                        }
                                        if (!pdfOpenError.isNullOrBlank()) {
                                            Text(
                                                text = pdfOpenError.orEmpty(),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.errorFg
                                            )
                                        }
                                    } else if (!evidence.imageUrl.isNullOrBlank()) {
                                        Text(
                                            text = "PDF URL available on server: ${evidence.imageUrl}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                }
                            }
                        } else {
                            val bitmap = remember(bytes) {
                                bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
                            }
                            if (bitmap != null) {
                                Image(
                                    bitmap = bitmap,
                                    contentDescription = "Payment receipt image",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 160.dp, max = 320.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.surfaceSubtle)
                                )
                            } else if (!evidence.imageUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = evidence.imageUrl,
                                    contentDescription = "Payment receipt image",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 160.dp, max = 320.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.surfaceSubtle)
                                )
                            } else {
                                Text(
                                    text = "Receipt file (${evidence.mimeType}) received without previewable image bytes.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (submission.status == SubmissionStatus.PENDING) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = onReject,
                        enabled = !isSubmitting,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Reject", color = colors.errorFg, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = onApprove,
                        enabled = !isSubmitting,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = GoldBright),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("dialog_approve_payment_button")
                    ) {
                        Text("Approve", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Close", color = colors.brandHeading, fontWeight = FontWeight.SemiBold) }
            }
        },
        dismissButton = {
            if (submission.status == SubmissionStatus.PENDING) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Close", color = colors.textSecondary) }
            }
        }
    )
}
