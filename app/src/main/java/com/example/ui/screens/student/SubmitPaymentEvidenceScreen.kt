package com.example.ui.screens.student

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.network.BillingCycleStatus
import com.example.core.network.PaymentRecipientMode
import com.example.core.network.PortalJsonParsers
import com.example.core.network.StudentStatus
import com.example.ui.components.SuccessBanner
import com.example.ui.components.formatCurrency
import com.example.ui.theme.AcademyGoldPrimary
import com.example.ui.theme.AcademyGoldSecondary
import com.example.ui.theme.AcademyNavyPrimary
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer

@Composable
fun SubmitPaymentEvidenceScreen(
    viewModel: StudentPortalViewModel,
    onBack: (() -> Unit)? = null,
    onNavigateToHistory: (() -> Unit)? = null
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = AcademyTheme.colors
    val form = state.paymentForm
    val focusManager = LocalFocusManager.current

    val billing = state.currentBillingState()
    val activeMonth = billing.ethiopianMonth
        ?: state.ethiopianCalendar?.month?.takeIf { it in 1..13 }
        ?: form.selectedEthiopianMonth
    val activeYear = billing.ethiopianYear
        ?: state.ethiopianCalendar?.year?.takeIf { it > 2000 }
        ?: form.selectedEthiopianYear.trim().toIntOrNull()
        ?: 2019

    LaunchedEffect(Unit) {
        while (true) {
            viewModel.updateClock()
            kotlinx.coroutines.delay(1_000L)
        }
    }

    LaunchedEffect(activeMonth, activeYear) {
        if (form.selectedEthiopianMonth != activeMonth) {
            viewModel.onEthiopianMonthChange(activeMonth)
        }
        val yearStr = activeYear.toString()
        if (form.selectedEthiopianYear != yearStr) {
            viewModel.onEthiopianYearChange(yearStr)
        }
    }

    val activeMonthName = PortalJsonParsers.ethiopianMonthName(activeMonth)
    val activePeriodLabel = "$activeMonthName $activeYear E.C."
    val currentMonthStatus = state.monthCycleStatus(activeMonth, activeYear)
    val lockReason = state.selectedPeriodLockReason()
    val isLocked = lockReason != null

    val isOtherMode = form.recipientMode == PaymentRecipientMode.ANOTHER_STUDENT
    val verifiedBen = form.verifiedBeneficiary
    val isUnpaidPeerReady = isOtherMode &&
        verifiedBen != null &&
        verifiedBen.isActive &&
        verifiedBen.status != StudentStatus.INACTIVE &&
        verifiedBen.billingStatus == BillingCycleStatus.UNPAID &&
        verifiedBen.eligibleForPayment &&
        !isLocked

    var showProofPopup by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(form.submitSuccess, isLocked) {
        if (!form.submitSuccess.isNullOrBlank() || isLocked) {
            showProofPopup = false
        }
    }

    val amountDisplay = if (isOtherMode && verifiedBen != null) {
        verifiedBen.monthlyFee?.let { formatCurrency(it, verifiedBen.currency) }
            ?: form.amountInput.takeIf { it.isNotBlank() }?.let { "ETB $it" }
            ?: ""
    } else {
        billing.feeAmount?.let { formatCurrency(it, billing.currency) }
            ?: form.amountInput.takeIf { it.isNotBlank() }?.let { "ETB $it" }
            ?: ""
    }

    if (showProofPopup && !isLocked) {
        PaymentProofDialog(
            form = form,
            amountDisplay = amountDisplay,
            periodLabel = activePeriodLabel,
            recipientLabel = if (isOtherMode && verifiedBen != null) {
                "${verifiedBen.fullName} (${verifiedBen.studentId})"
            } else null,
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
            eyebrow = "PAYMENT",
            title = if (isOtherMode) "Pay for Other" else "Pay Fee",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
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
                AnimatedVisibility(visible = !form.submitSuccess.isNullOrBlank()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SuccessBanner(message = form.submitSuccess.orEmpty())
                        if (onNavigateToHistory != null) {
                            OutlinedButton(
                                onClick = onNavigateToHistory,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, colors.divider),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.brandHeading),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("view_payment_history_after_submit")
                            ) {
                                Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("History", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // Clean single card for mode switch + student lookup
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    border = BorderStroke(1.dp, colors.divider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            PaymentRecipientMode.entries.forEachIndexed { idx, mode ->
                                SegmentedButton(
                                    selected = form.recipientMode == mode,
                                    onClick = { viewModel.onRecipientModeChange(mode) },
                                    icon = {},
                                    shape = SegmentedButtonDefaults.itemShape(idx, PaymentRecipientMode.entries.size),
                                    colors = SegmentedButtonDefaults.colors(
                                        activeContainerColor = AcademyNavyPrimary,
                                        activeContentColor = AcademyGoldPrimary,
                                        inactiveContainerColor = colors.surfaceSubtle,
                                        inactiveContentColor = colors.textPrimary,
                                        activeBorderColor = AcademyNavyPrimary,
                                        inactiveBorderColor = colors.divider
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag(
                                            if (mode == PaymentRecipientMode.SELF) "recipient_mode_self"
                                            else "recipient_mode_other"
                                        )
                                ) {
                                    Text(
                                        text = if (mode == PaymentRecipientMode.SELF) "My Fee" else "Other",
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (!isOtherMode) {
                            val me = state.portalData?.student
                            val ownName = me?.fullName?.takeIf { it.isNotBlank() && it != "Unnamed Student" } ?: "Student"
                            val ownId = me?.studentId.orEmpty()
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.surfaceSubtle,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    InitialsAvatarCircle(name = ownName)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = ownName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = listOfNotNull(
                                                ownId.takeIf { it.isNotBlank() }?.let { "ID $it" },
                                                activePeriodLabel
                                            ).joinToString(" • "),
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    CycleStatusPill(status = currentMonthStatus)
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = form.beneficiaryIdInput,
                                    onValueChange = viewModel::onBeneficiaryIdInputChange,
                                    label = { Text("Student ID") },
                                    placeholder = { Text("10002") },
                                    singleLine = true,
                                    trailingIcon = {
                                        if (form.beneficiaryIdInput.isNotBlank()) {
                                            IconButton(
                                                onClick = { viewModel.onBeneficiaryIdInputChange("") },
                                                modifier = Modifier.testTag("clear_beneficiary_id_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Clear student ID",
                                                    tint = colors.textSecondary
                                                )
                                            }
                                        }
                                    },
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(
                                        onSearch = {
                                            focusManager.clearFocus()
                                            viewModel.lookupBeneficiaryStudent()
                                        }
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = AcademyGoldPrimary,
                                        unfocusedBorderColor = colors.divider,
                                        focusedLabelColor = colors.brandHeading,
                                        unfocusedLabelColor = colors.textSecondary,
                                        focusedTextColor = colors.textPrimary,
                                        unfocusedTextColor = colors.textPrimary,
                                        cursorColor = AcademyGoldPrimary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("beneficiary_id_input")
                                )
                                Button(
                                    onClick = {
                                        focusManager.clearFocus()
                                        viewModel.lookupBeneficiaryStudent()
                                    },
                                    enabled = !form.isLookingUpBeneficiary,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AcademyGoldPrimary,
                                        contentColor = AcademyNavyPrimary
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 52.dp)
                                        .testTag("verify_beneficiary_button")
                                ) {
                                    if (form.isLookingUpBeneficiary) {
                                        CircularProgressIndicator(
                                            color = AcademyNavyPrimary,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.PersonSearch,
                                            contentDescription = "Search student ID",
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Find", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            if (!form.beneficiaryLookupError.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = colors.errorBg,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("beneficiary_lookup_error")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ErrorOutline,
                                            contentDescription = null,
                                            tint = colors.errorFg,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = form.beneficiaryLookupError.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.errorFg
                                        )
                                    }
                                }
                            }

                            verifiedBen?.let { ben ->
                                val (pillBg, pillFg) = statusBadgeColors(ben.billingStatus)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = colors.surfaceSubtle,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("beneficiary_verified_card")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        InitialsAvatarCircle(name = ben.fullName)
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = "${ben.fullName} (${ben.studentId})",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = colors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (amountDisplay.isNotBlank()) {
                                                Text(
                                                    text = "$amountDisplay • ${ben.currentBillingPeriod.ifBlank { activePeriodLabel }}",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = JetBrainsMonoFontFamily
                                                    ),
                                                    color = colors.textSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = pillBg
                                        ) {
                                            Text(
                                                text = ben.billingStatus.label,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = pillFg,
                                                modifier = Modifier
                                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                                                    .testTag("beneficiary_paid_status_badge")
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (isLocked) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.warningBg,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("payment_period_lock_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = "Locked",
                                        tint = colors.warningFg,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = lockReason.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        color = colors.textPrimary
                                    )
                                }
                            }
                            if (isOtherMode && verifiedBen != null) {
                                OutlinedButton(
                                    onClick = { viewModel.onBeneficiaryIdInputChange("") },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, colors.divider),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.brandHeading),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("search_another_student_button")
                                ) {
                                    Text("Search Another", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                // The server creates the payment window before any bank transfer.
                val readyToPay = (!isOtherMode && !isLocked) || isUnpaidPeerReady
                val attemptActive = form.paymentAttemptId.isNotBlank() &&
                    form.paymentAttemptExpiresAtMs > state.clockMillis
                val remainingSeconds = ((form.paymentAttemptExpiresAtMs - state.clockMillis) / 1000L).coerceAtLeast(0L)
                val configuredCbeAccount = state.effectiveBankAccountNumber().filter(Char::isDigit) == "100022659078" &&
                    state.effectiveBankAccountHolder().equals("Biruk World Taekwondo Academy", ignoreCase = true)
                if (readyToPay) {
                    if (!attemptActive) {
                        Text(
                            "Start the 30-minute payment window before transferring. You must submit your receipt before it expires.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                        Button(
                            onClick = viewModel::startPaymentAttempt,
                            enabled = !form.isStartingPaymentAttempt && configuredCbeAccount,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AcademyGoldPrimary, contentColor = AcademyNavyPrimary),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("start_payment_attempt_button")
                        ) {
                            if (form.isStartingPaymentAttempt) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Text("Start 30-minute payment window", fontWeight = FontWeight.Bold)
                            }
                        }
                        if (!configuredCbeAccount) {
                            Text(
                                "Payment is temporarily unavailable. Ask the academy administrator to configure the approved CBE account.",
                                color = colors.errorFg,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    } else {
                        AcademyBankTransferCard(
                            bankName = "CBE",
                            bankAccountNumber = state.effectiveBankAccountNumber(),
                            bankAccountHolder = state.effectiveBankAccountHolder(),
                            accounts = emptyList()
                        )
                        Text(
                            "Time remaining: %02d:%02d".format(remainingSeconds / 60L, remainingSeconds % 60L),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (remainingSeconds <= 120L) ErrorRed else SuccessGreen,
                            modifier = Modifier.testTag("payment_attempt_countdown")
                        )
                    }

                    if (attemptActive) Button(
                        onClick = {
                            viewModel.confirmBankTransferPaid()
                            showProofPopup = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AcademyGoldPrimary,
                            contentColor = AcademyNavyPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("confirm_i_have_paid_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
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

private fun statusBadgeColors(status: BillingCycleStatus): Pair<Color, Color> = when (status) {
    BillingCycleStatus.PAID -> SuccessContainer to SuccessGreen
    BillingCycleStatus.PENDING -> WarningContainer to WarningAmber
    BillingCycleStatus.UNPAID -> ErrorContainer to ErrorRed
}

@Composable
private fun InitialsAvatarCircle(name: String) {
    val initials = remember(name) {
        name.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")
            .ifBlank { "BT" }
    }
    Surface(
        shape = CircleShape,
        color = AcademyNavyPrimary,
        border = BorderStroke(1.dp, AcademyGoldPrimary),
        modifier = Modifier.size(36.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = initials,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = AcademyGoldSecondary
            )
        }
    }
}

@Composable
private fun CycleStatusPill(status: BillingCycleStatus) {
    val (bg, fg) = statusBadgeColors(status)
    Surface(shape = RoundedCornerShape(50), color = bg) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = fg,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}
