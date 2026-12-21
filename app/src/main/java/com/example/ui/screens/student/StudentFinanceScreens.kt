package com.example.ui.screens.student

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.LocalAcademyText
import com.example.core.network.AnnouncementTimeUtils
import com.example.core.network.BillingCycleStatus
import com.example.core.network.BillingPeriodResolver
import com.example.core.network.PaymentRecipientMode
import com.example.core.network.PaymentSubmission
import com.example.core.network.SubmissionStatus
import com.example.ui.components.AcademyCompactHeader
import com.example.ui.components.AcademyIconButton
import com.example.ui.components.AcademyOfflineBanner
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateCard
import com.example.ui.components.SuccessBanner
import com.example.ui.components.formatCurrency
import com.example.ui.theme.AcademyGoldPrimary
import com.example.ui.theme.AcademyGoldSecondary
import com.example.ui.theme.AcademyNavyElevated
import com.example.ui.theme.AcademyNavyPrimary
import com.example.ui.theme.AcademyTextPrimary
import com.example.ui.theme.AcademyTextSecondary
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer

@Composable
fun StudentFeeStatusScreen(
    viewModel: StudentPortalViewModel,
    onBack: (() -> Unit)? = null,
    onNavigateToSubmitPayment: () -> Unit,
    onNavigateToPaymentHistory: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = AcademyTheme.colors
    val text = LocalAcademyText.current
    val billing = state.currentBillingState()
    val matching = billing.matchingSubmission
    val ownId = state.portalData?.student?.studentId.orEmpty()
    val form = state.paymentForm

    var showPaymentAccountStep by rememberSaveable { mutableStateOf(false) }
    var showProofPopup by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(billing.status, form.submitSuccess) {
        if (billing.status != BillingCycleStatus.UNPAID || !form.submitSuccess.isNullOrBlank()) {
            showProofPopup = false
            showPaymentAccountStep = false
        }
    }

    val rejectedForCurrentCycle = remember(state.portalData?.paymentSubmissions, billing, ownId) {
        if (billing.status != BillingCycleStatus.UNPAID) {
            null
        } else {
            val targetMonth = billing.ethiopianMonth
            val targetYear = billing.ethiopianYear
            state.portalData?.paymentSubmissions.orEmpty().firstOrNull { sub ->
                sub.status == SubmissionStatus.REJECTED && (
                    if (targetMonth != null && targetYear != null) {
                        BillingPeriodResolver.matchesPeriod(sub, targetMonth, targetYear, ownId)
                    } else {
                        sub.billingPeriodLabel.equals(billing.periodLabel, ignoreCase = true)
                    }
                    )
            }
        }
    }
    var receiptPreviewSubmission by remember { mutableStateOf<PaymentSubmission?>(null) }

    receiptPreviewSubmission?.let { receiptSub ->
        PaymentReceiptDetailDialog(
            submission = receiptSub,
            studentName = state.portalData?.student?.fullName.orEmpty(),
            studentId = ownId,
            onDismiss = { receiptPreviewSubmission = null }
        )
    }

    val formattedFee = billing.feeAmount?.let { formatCurrency(it, billing.currency) } ?: "Fee Schedule"

    if (showProofPopup && billing.status == BillingCycleStatus.UNPAID) {
        PaymentProofDialog(
            form = form,
            amountDisplay = if (billing.feeAmount != null) formattedFee else "",
            periodLabel = billing.periodLabel,
            onReceivedMessageChange = viewModel::onReceivedMessageChange,
            onBankReferenceChange = viewModel::onBankReferenceChange,
            onEvidenceImageSelected = viewModel::onEvidenceFileSelected,
            onEvidenceImageError = viewModel::onEvidenceFileError,
            onClearImage = viewModel::clearSelectedFile,
            onSubmit = viewModel::submitPaymentEvidence,
            onDismiss = { showProofPopup = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.pageBackground)
    ) {
        StudentTopBar(
            eyebrow = "BILLING",
            title = text.monthlyFee,
            onBack = onBack,
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.loadPortal(isRefresh = true) }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .animateContentSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (state.isLoading && state.portalData == null) {
                    LoadingStateCard("Loading…")
                } else if (state.errorMessage != null && state.portalData == null) {
                    ErrorStateCard(
                        message = state.errorMessage.orEmpty(),
                        onRetry = { viewModel.loadPortal(isRefresh = true) }
                    )
                } else {
                    if (!state.errorMessage.isNullOrBlank()) {
                        AcademyOfflineBanner(
                            subtitle = state.errorMessage,
                            onRetry = { viewModel.loadPortal(isRefresh = true) }
                        )
                    }

                    AnimatedVisibility(visible = !form.submitSuccess.isNullOrBlank()) {
                        SuccessBanner(message = form.submitSuccess.orEmpty())
                    }

                    // 1. Cohesive Navy Gradient Monthly Fee Status Card
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        border = BorderStroke(1.dp, AcademyGoldPrimary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(AcademyNavyElevated, AcademyNavyPrimary)
                                    )
                                )
                                .padding(18.dp),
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
                                            .background(PureWhite.copy(alpha = 0.1f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AccountBalanceWallet,
                                            contentDescription = null,
                                            tint = AcademyGoldSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Text(
                                        text = billing.periodLabel.ifBlank { "Monthly Fee" },
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = AcademyTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                val (pillBg, pillFg) = when (billing.status) {
                                    BillingCycleStatus.PAID -> SuccessContainer to SuccessGreen
                                    BillingCycleStatus.PENDING -> WarningContainer to WarningAmber
                                    BillingCycleStatus.UNPAID -> ErrorContainer to ErrorRed
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = pillBg
                                ) {
                                    Text(
                                        text = billing.status.label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = pillFg,
                                        modifier = Modifier
                                            .padding(horizontal = 11.dp, vertical = 4.dp)
                                            .testTag("student_fee_cycle_badge")
                                    )
                                }
                            }

                            Text(
                                text = formattedFee,
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = AcademyTextPrimary,
                                modifier = Modifier.testTag("student_monthly_fee_text")
                            )

                            val conciseStatusLine = when (billing.status) {
                                BillingCycleStatus.UNPAID -> "Due for this billing cycle"
                                BillingCycleStatus.PENDING -> "Payment proof awaiting verification"
                                BillingCycleStatus.PAID -> billing.statusMessage
                            }
                            Text(
                                text = conciseStatusLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = AcademyGoldSecondary,
                                modifier = Modifier.testTag("student_fee_status_text")
                            )
                        }
                    }

                    // 2. Status Actions
                    when (billing.status) {
                        BillingCycleStatus.PAID -> {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = colors.successBg,
                                border = BorderStroke(1.dp, colors.successFg.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .let { mod ->
                                        if (matching != null) mod.clickable { receiptPreviewSubmission = matching } else mod
                                    }
                                    .testTag("student_fee_paid_lock_banner")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = colors.successFg, modifier = Modifier.size(20.dp))
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        val receiptNo = matching?.let { formatReceiptNumber(it.id, it.bankReference) }.orEmpty()
                                        val paymentDate = matching?.let {
                                            AnnouncementTimeUtils.formatDisplayTimestamp(it.submittedAt.ifBlank { it.reviewedAt })
                                        }.orEmpty()
                                        Text(
                                            text = receiptNo.ifBlank { "Verified" },
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = if (receiptNo.isNotBlank()) JetBrainsMonoFontFamily else MaterialTheme.typography.titleSmall.fontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = colors.successFg,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (paymentDate.isNotBlank()) {
                                            Text(
                                                text = paymentDate,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.textSecondary,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    if (matching != null) {
                                        OutlinedButton(
                                            onClick = { receiptPreviewSubmission = matching },
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, colors.successFg.copy(alpha = 0.4f)),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = colors.cardSurface,
                                                contentColor = colors.successFg
                                            ),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("student_fee_view_receipt_button")
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text("Receipt", fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }

                        BillingCycleStatus.PENDING -> {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = colors.warningBg,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .let { mod ->
                                        if (matching != null) mod.clickable { receiptPreviewSubmission = matching } else mod
                                    }
                                    .testTag("student_fee_pending_lock_banner")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.HourglassTop, contentDescription = null, tint = colors.warningFg, modifier = Modifier.size(20.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Pending Review",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = colors.warningFg
                                            )
                                            if (matching != null) {
                                                val receiptNo = formatReceiptNumber(matching.id, matching.bankReference)
                                                if (receiptNo.isNotBlank()) {
                                                    Text(
                                                        text = receiptNo,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                                        color = colors.textPrimary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (matching != null) {
                                        OutlinedButton(
                                            onClick = { receiptPreviewSubmission = matching },
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, colors.warningFg.copy(alpha = 0.4f)),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = colors.cardSurface,
                                                contentColor = colors.warningFg
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("student_fee_view_receipt_button")
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("View Proof", fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }

                        BillingCycleStatus.UNPAID -> {
                            if (rejectedForCurrentCycle != null) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = colors.errorBg,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { receiptPreviewSubmission = rejectedForCurrentCycle }
                                        .testTag("student_fee_rejected_banner")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.Cancel, contentDescription = null, tint = colors.errorFg, modifier = Modifier.size(18.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Last proof rejected",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = colors.errorFg
                                            )
                                            if (rejectedForCurrentCycle.rejectionReason.isNotBlank()) {
                                                Text(
                                                    text = rejectedForCurrentCycle.rejectionReason,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colors.errorFg,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        TextButton(
                                            onClick = { receiptPreviewSubmission = rejectedForCurrentCycle },
                                            modifier = Modifier.testTag("student_fee_view_rejected_receipt_button")
                                        ) {
                                            Text("View", color = colors.errorFg, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            if (!showPaymentAccountStep) {
                                Button(
                                    onClick = {
                                        viewModel.onRecipientModeChange(PaymentRecipientMode.SELF)
                                        billing.ethiopianMonth?.let { viewModel.onEthiopianMonthChange(it) }
                                        billing.ethiopianYear?.let { viewModel.onEthiopianYearChange(it.toString()) }
                                        showPaymentAccountStep = true
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AcademyGoldPrimary,
                                        contentColor = AcademyNavyPrimary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 50.dp)
                                        .testTag("student_fee_submit_cta")
                                ) {
                                    Text(
                                        text = if (rejectedForCurrentCycle != null) "Pay Again" else "Pay Now",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            AnimatedVisibility(
                                visible = showPaymentAccountStep,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    CompactTwoStepStrip(activeStep = if (showProofPopup) 2 else 1)

                                    AcademyBankTransferCard(
                                        bankName = state.effectiveBankName(),
                                        bankAccountNumber = state.effectiveBankAccountNumber(),
                                        bankAccountHolder = state.effectiveBankAccountHolder(),
                                        accounts = state.activeBankAccounts()
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedButton(
                                            onClick = { showPaymentAccountStep = false },
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(1.dp, colors.divider),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = colors.cardSurface,
                                                contentColor = colors.textSecondary
                                            ),
                                            modifier = Modifier
                                                .heightIn(min = 50.dp)
                                                .testTag("student_fee_cancel_step_button")
                                        ) {
                                            Text("Hide", fontWeight = FontWeight.SemiBold)
                                        }
                                        Button(
                                            onClick = {
                                                viewModel.onRecipientModeChange(PaymentRecipientMode.SELF)
                                                billing.ethiopianMonth?.let { viewModel.onEthiopianMonthChange(it) }
                                                billing.ethiopianYear?.let { viewModel.onEthiopianYearChange(it.toString()) }
                                                viewModel.confirmBankTransferPaid()
                                                showProofPopup = true
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = AcademyGoldPrimary,
                                                contentColor = AcademyNavyPrimary
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 50.dp)
                                                .testTag("student_fee_open_proof_dialog_button")
                                        ) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "I Paid • Send Proof",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 3. Secondary actions — guaranteed visible without clipping
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                viewModel.onRecipientModeChange(PaymentRecipientMode.ANOTHER_STUDENT)
                                onNavigateToSubmitPayment()
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, colors.divider),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = colors.cardSurface,
                                contentColor = colors.textPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("student_pay_for_other_cta")
                        ) {
                            Icon(Icons.Default.GroupAdd, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pay for Other", fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        OutlinedButton(
                            onClick = onNavigateToPaymentHistory,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, colors.divider),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = colors.cardSurface,
                                contentColor = colors.textPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("student_fee_history_cta")
                        ) {
                            Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("History", fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactTwoStepStrip(activeStep: Int) {
    val colors = AcademyTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompactStepItem(
            number = "1",
            label = "Transfer",
            isActive = activeStep == 1,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .width(18.dp)
                .heightIn(min = 2.dp)
                .background(if (activeStep > 1) AcademyGoldPrimary else colors.divider)
        )
        CompactStepItem(
            number = "2",
            label = "Send Proof",
            isActive = activeStep >= 2,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun CompactStepItem(
    number: String,
    label: String,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = AcademyTheme.colors
    val dotBg = if (isActive) AcademyGoldPrimary else colors.surfaceSubtle
    val dotFg = if (isActive) AcademyNavyPrimary else colors.textSecondary
    val textFg = if (isActive) colors.textPrimary else colors.textSecondary
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(dotBg),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = dotFg
            )
        }
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
            ),
            color = textFg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun formatReceiptNumber(id: String, bankRef: String): String {
    val cleanId = id.trim()
    val cleanRef = bankRef.trim()
    return when {
        cleanId.isNotBlank() && cleanRef.isNotBlank() ->
            "#${if (cleanId.length > 10) cleanId.take(8).uppercase() else cleanId} • $cleanRef"
        cleanId.isNotBlank() ->
            "#${if (cleanId.length > 12) cleanId.take(8).uppercase() else cleanId}"
        cleanRef.isNotBlank() -> cleanRef
        else -> ""
    }
}

@Composable
fun StudentTopBar(
    eyebrow: String,
    title: String,
    onBack: (() -> Unit)? = null,
    isRefreshing: Boolean = false,
    onRefresh: (() -> Unit)? = null
) {
    AcademyCompactHeader(
        eyebrow = eyebrow,
        title = title,
        onBack = onBack,
        backTestTag = "student_screen_back",
        actions = if (onRefresh != null) {
            {
                AcademyIconButton(
                    onClick = onRefresh,
                    icon = Icons.Default.Refresh,
                    contentDescription = "Refresh",
                    tint = PureWhite,
                    isLoading = isRefreshing
                )
            }
        } else null
    )
}
