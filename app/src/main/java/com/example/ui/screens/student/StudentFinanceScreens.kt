package com.example.ui.screens.student

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.calendar.EthiopianCalendarHelper
import com.example.core.network.BillingCycleStatus
import com.example.core.network.BillingPeriodResolver
import com.example.core.network.PaymentRecipientMode
import com.example.core.network.PaymentSubmission
import com.example.core.network.SubmissionStatus
import com.example.ui.components.AcademyCompactHeader
import com.example.ui.components.AcademyErrorState
import com.example.ui.components.AcademyIconButton
import com.example.ui.components.AcademyListSkeleton
import com.example.ui.components.AcademyOfflineBanner
import com.example.ui.components.SuccessBanner
import com.example.ui.theme.PureWhite
import androidx.compose.material.icons.filled.Refresh
import kotlinx.coroutines.launch

private enum class PaymentHistoryFilter(val label: String) {
    ALL("All"),
    PAID("Paid"),
    PENDING("Pending"),
    REJECTED("Rejected")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentFeeStatusScreen(
    viewModel: StudentPortalViewModel,
    onBack: (() -> Unit)? = null,
    onNavigateToSubmitPayment: () -> Unit,
    onNavigateToPaymentHistory: () -> Unit,
    useEthiopianCalendar: Boolean = true,
    scrollToTopNonce: Int = 0
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = rememberDojoProfileColors()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val listState = rememberLazyListState()

    val billing = state.currentBillingState()
    val matching = billing.matchingSubmission
    val ownId = state.portalData?.student?.studentId.orEmpty()
    val form = state.paymentForm
    val currentCalendar = state.ethiopianCalendar ?: remember { EthiopianCalendarHelper.today() }
    val curEthYear = billing.ethiopianYear ?: currentCalendar.year ?: 2019
    val curEthMonth = billing.ethiopianMonth ?: currentCalendar.month ?: 4
    val periodMonthName = EthiopianDateFormatter.monthName(curEthMonth)

    var showMenu by remember { mutableStateOf(false) }
    var showPayStep by rememberSaveable { mutableStateOf(false) }
    var showProofPopup by rememberSaveable { mutableStateOf(false) }
    var historyFilter by rememberSaveable { mutableStateOf(PaymentHistoryFilter.ALL) }
    var receiptPreviewSubmission by remember { mutableStateOf<PaymentSubmission?>(null) }
    var selectedMonthSheet by remember { mutableStateOf<AcademicMonthItem?>(null) }

    LaunchedEffect(scrollToTopNonce) {
        if (scrollToTopNonce > 0) listState.animateScrollToItem(0)
    }

    LaunchedEffect(billing.status, form.submitSuccess) {
        if (billing.status != BillingCycleStatus.UNPAID || !form.submitSuccess.isNullOrBlank()) {
            showProofPopup = false
            showPayStep = false
        }
    }

    val allSubmissions = remember(state.portalData?.paymentSubmissions, ownId) {
        state.portalData?.paymentSubmissions.orEmpty()
            .filter { ownId.isBlank() || it.effectiveBeneficiaryId().equals(ownId, ignoreCase = true) || !it.isThirdPartyPayment }
            .sortedByDescending { EthiopianDateFormatter.parseEpochMillis(it.reviewedAt.ifBlank { it.submittedAt }) ?: 0L }
    }

    val rejectedForCurrentCycle = remember(allSubmissions, billing, ownId) {
        if (billing.status != BillingCycleStatus.UNPAID) null
        else {
            allSubmissions.firstOrNull { sub ->
                sub.status == SubmissionStatus.REJECTED && (
                    if (billing.ethiopianMonth != null && billing.ethiopianYear != null) {
                        BillingPeriodResolver.matchesPeriod(sub, billing.ethiopianMonth, billing.ethiopianYear, ownId)
                    } else sub.billingPeriodLabel.equals(billing.periodLabel, ignoreCase = true)
                )
            }
        }
    }

    val paymentState = remember(billing, rejectedForCurrentCycle, currentCalendar) {
        EthiopianDateFormatter.resolvePaymentState(billing, rejectedForCurrentCycle, currentCalendar)
    }
    val overdueDays = ((currentCalendar.day ?: 1) - 10).coerceAtLeast(1)
    val nextMonth = if (curEthMonth >= 12) 1 else curEthMonth + 1
    val nextMonthName = EthiopianDateFormatter.monthName(nextMonth)

    val academicMonths = remember(allSubmissions, curEthYear, curEthMonth, paymentState, ownId) {
        val joinedMonth = state.portalData?.student?.registrationDate?.takeIf { it.isNotBlank() }?.let { raw ->
            val parts = raw.take(10).split("-")
            if (parts.size == 3) {
                val gy = parts[0].toIntOrNull()
                val gm = parts[1].toIntOrNull()
                val gd = parts[2].toIntOrNull()
                if (gy != null && gm != null && gd != null) {
                    val (ey, em, _) = EthiopianCalendarHelper.gregorianToEthiopian(gy, gm, gd)
                    if (ey == curEthYear) em else if (ey < curEthYear) 1 else 13
                } else 1
            } else 1
        } ?: 1

        (1..12).map { m ->
            val sub = allSubmissions.firstOrNull { it.ethiopianMonth == m && (it.ethiopianYear == null || it.ethiopianYear == curEthYear) }
            val status = when {
                sub?.status == SubmissionStatus.APPROVED -> MonthChipStatus.PAID
                sub?.status == SubmissionStatus.PENDING -> MonthChipStatus.UNDER_REVIEW
                m == curEthMonth && paymentState == PaymentState.OVERDUE -> MonthChipStatus.OVERDUE
                m == curEthMonth && (paymentState == PaymentState.DUE || paymentState == PaymentState.REJECTED) -> MonthChipStatus.DUE
                m < joinedMonth && sub == null -> MonthChipStatus.NOT_ENROLLED
                m > curEthMonth -> MonthChipStatus.UPCOMING
                else -> MonthChipStatus.UPCOMING
            }
            AcademicMonthItem(ethiopianMonth = m, ethiopianYear = curEthYear, status = status, submission = sub)
        }
    }

    val paidSoFar = remember(allSubmissions, curEthYear) {
        allSubmissions
            .filter { it.status == SubmissionStatus.APPROVED && (it.ethiopianYear == null || it.ethiopianYear == curEthYear) }
            .sumOf { it.amount ?: 0.0 }
    }
    val enrolledThroughMonth = academicMonths.count { it.status != MonthChipStatus.NOT_ENROLLED && it.ethiopianMonth <= curEthMonth }
    val expectedSoFar = (billing.feeAmount ?: 0.0) * enrolledThroughMonth

    val filteredHistory = remember(allSubmissions, historyFilter) {
        when (historyFilter) {
            PaymentHistoryFilter.ALL -> allSubmissions
            PaymentHistoryFilter.PAID -> allSubmissions.filter { it.status == SubmissionStatus.APPROVED }
            PaymentHistoryFilter.PENDING -> allSubmissions.filter { it.status == SubmissionStatus.PENDING }
            PaymentHistoryFilter.REJECTED -> allSubmissions.filter { it.status == SubmissionStatus.REJECTED }
        }
    }

    val copyRefAction: (String) -> Unit = { rawRef ->
        clipboard.setText(AnnotatedString(rawRef))
        scope.launch { snackbarHostState.showSnackbar("Reference copied") }
    }

    val shareReceiptAction: (PaymentSubmission) -> Unit = { sub ->
        val ref = ReferenceFormatter.formatGrouped(ReferenceFormatter.pickBest(sub.bankReference, sub.id))
        val amt = sub.amount?.let { EtbFormatter.format(it, sub.currency) } ?: "Fee Payment"
        runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, "Biruk Taekwondo Receipt\nPeriod: ${sub.billingPeriodLabel}\nAmount: $amt\nReference: $ref")
            }
            context.startActivity(Intent.createChooser(intent, "Share receipt"))
        }
    }

    receiptPreviewSubmission?.let { sub ->
        CraftedPaperReceiptDialog(
            submission = sub,
            studentName = state.portalData?.student?.fullName.orEmpty(),
            studentId = ownId,
            useEthiopianCalendar = useEthiopianCalendar,
            colors = colors,
            onDismiss = { receiptPreviewSubmission = null },
            onCopyReference = copyRefAction
        )
    }

    selectedMonthSheet?.let { item ->
        ModalBottomSheet(
            onDismissRequest = { selectedMonthSheet = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "${EthiopianDateFormatter.monthName(item.ethiopianMonth)} ${item.ethiopianYear} E.C.",
                    style = DojoProfileType.title,
                    color = colors.inkPrimary
                )
                val statusLabel = item.status.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercaseChar() }
                Text(statusLabel, style = DojoProfileType.body, color = colors.inkMuted)
                val sub = item.submission
                if (sub != null) {
                    Button(
                        onClick = {
                            selectedMonthSheet = null
                            receiptPreviewSubmission = sub
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.inkPrimary, contentColor = colors.buttonInk),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text("View receipt", color = colors.buttonInk)
                    }
                } else if (item.status == MonthChipStatus.DUE || item.status == MonthChipStatus.OVERDUE || item.status == MonthChipStatus.UPCOMING) {
                    Button(
                        onClick = {
                            selectedMonthSheet = null
                            viewModel.onRecipientModeChange(PaymentRecipientMode.SELF)
                            viewModel.onEthiopianMonthChange(item.ethiopianMonth)
                            viewModel.onEthiopianYearChange(item.ethiopianYear.toString())
                            onNavigateToSubmitPayment()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.inkPrimary, contentColor = colors.buttonInk),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text("Pay this month", color = colors.buttonInk)
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    if (showProofPopup && billing.status == BillingCycleStatus.UNPAID) {
        val formattedFee = billing.feeAmount?.let { EtbFormatter.format(it, billing.currency) }.orEmpty()
        PaymentProofDialog(
            form = form,
            amountDisplay = formattedFee,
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

    Scaffold(
        containerColor = colors.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = {
                    Text(
                        text = "Payments",
                        style = DojoProfileType.display.copy(fontSize = 30.sp, lineHeight = 36.sp),
                        color = colors.inkPrimary
                    )
                },
                actions = {
                    Box {
                        IconButton(onClick = { showMenu = true }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "More options", tint = colors.inkPrimary)
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            containerColor = colors.surface
                        ) {
                            DropdownMenuItem(
                                text = { Text("Payment history", color = colors.inkPrimary) },
                                onClick = {
                                    showMenu = false
                                    onNavigateToPaymentHistory()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Pay for another student", color = colors.inkPrimary) },
                                onClick = {
                                    showMenu = false
                                    viewModel.onRecipientModeChange(PaymentRecipientMode.ANOTHER_STUDENT)
                                    onNavigateToSubmitPayment()
                                }
                            )
                        }
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.background,
                    scrolledContainerColor = colors.background,
                    titleContentColor = colors.inkPrimary
                )
            )
        }
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.loadPortal(isRefresh = true) },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
                    .testTag("student_payments_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                if (state.isLoading && state.portalData == null) {
                    item { AcademyListSkeleton(itemCount = 4) }
                } else if (state.errorMessage != null && state.portalData == null) {
                    item {
                        AcademyErrorState(
                            message = "Couldn't load your payments. Pull down to try again.",
                            onRetry = { viewModel.loadPortal(isRefresh = true) }
                        )
                    }
                } else {
                    if (!state.errorMessage.isNullOrBlank()) {
                        item {
                            AcademyOfflineBanner(
                                subtitle = "You're offline. Showing saved data",
                                onRetry = { viewModel.loadPortal(isRefresh = true) }
                            )
                        }
                    }

                    if (!form.submitSuccess.isNullOrBlank()) {
                        item {
                            SuccessBanner(message = form.submitSuccess.orEmpty())
                        }
                    }

                    // 1. State-driven Status Panel
                    item {
                        PaymentStatusPanel(
                            paymentState = paymentState,
                            periodMonthName = periodMonthName,
                            periodYear = curEthYear,
                            feeAmount = billing.feeAmount,
                            currency = billing.currency,
                            dueHint = "due $periodMonthName 1",
                            overdueDays = overdueDays,
                            matchingSubmission = matching,
                            rejectedSubmission = rejectedForCurrentCycle,
                            useEthiopianCalendar = useEthiopianCalendar,
                            colors = colors,
                            onPayNow = {
                                viewModel.onRecipientModeChange(PaymentRecipientMode.SELF)
                                billing.ethiopianMonth?.let { viewModel.onEthiopianMonthChange(it) }
                                billing.ethiopianYear?.let { viewModel.onEthiopianYearChange(it.toString()) }
                                showPayStep = true
                            },
                            onViewReceipt = { receiptPreviewSubmission = it },
                            onCopyReference = copyRefAction,
                            onShareReceipt = shareReceiptAction
                        )
                    }

                    // Expandable real manual payment accounts + submit proof flow
                    item {
                        AnimatedVisibility(
                            visible = showPayStep && billing.status == BillingCycleStatus.UNPAID,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                AcademyBankTransferCard(
                                    bankName = state.effectiveBankName(),
                                    bankAccountNumber = state.effectiveBankAccountNumber(),
                                    bankAccountHolder = state.effectiveBankAccountHolder(),
                                    accounts = state.activeBankAccounts()
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { showPayStep = false },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, colors.hairline),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Hide", color = colors.inkSecondary)
                                    }
                                    Button(
                                        onClick = {
                                            viewModel.onRecipientModeChange(PaymentRecipientMode.SELF)
                                            billing.ethiopianMonth?.let { viewModel.onEthiopianMonthChange(it) }
                                            billing.ethiopianYear?.let { viewModel.onEthiopianYearChange(it.toString()) }
                                            viewModel.confirmBankTransferPaid()
                                            showProofPopup = true
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = colors.inkPrimary, contentColor = colors.buttonInk),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("student_fee_open_proof_dialog_button")
                                    ) {
                                        Text("I paid · Submit proof", color = colors.buttonInk, style = DojoProfileType.body.copy(fontWeight = FontWeight.SemiBold))
                                    }
                                }
                            }
                        }
                    }

                    // 2. Up Next compact row (when current fee is settled and fee is configured)
                    val feeVal = billing.feeAmount
                    if (feeVal != null && feeVal > 0.0 && (paymentState == PaymentState.PAID || paymentState == PaymentState.UNDER_REVIEW)) {
                        item {
                            UpNextFeeRow(
                                nextMonthName = nextMonthName,
                                feeAmount = feeVal,
                                currency = billing.currency,
                                colors = colors,
                                onPayInAdvance = {
                                    viewModel.onRecipientModeChange(PaymentRecipientMode.SELF)
                                    viewModel.onEthiopianMonthChange(nextMonth)
                                    viewModel.onEthiopianYearChange((if (curEthMonth == 12) curEthYear + 1 else curEthYear).toString())
                                    onNavigateToSubmitPayment()
                                }
                            )
                        }
                    }

                    // 3. Year at a glance (Ethiopian month strip / accessible 4x3 grid)
                    item {
                        EthiopianYearMonthStrip(
                            ethiopianYear = curEthYear,
                            months = academicMonths,
                            paidTotal = paidSoFar,
                            expectedTotal = expectedSoFar,
                            currency = billing.currency,
                            colors = colors,
                            onMonthClick = { selectedMonthSheet = it }
                        )
                    }

                    // 4. Inline History with filter chips
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "History",
                                    style = DojoProfileType.title.copy(fontSize = 18.sp),
                                    color = colors.inkPrimary,
                                    modifier = Modifier.semantics { heading() }
                                )
                                TextButton(
                                    onClick = onNavigateToPaymentHistory,
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("student_fee_history_cta")
                                ) {
                                    Text("See all", style = DojoProfileType.label, color = colors.linkTint)
                                }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(PaymentHistoryFilter.entries) { filter ->
                                    val selected = historyFilter == filter
                                    FilterChip(
                                        selected = selected,
                                        onClick = { historyFilter = filter },
                                        label = { Text(filter.label, style = DojoProfileType.label) },
                                        shape = RoundedCornerShape(50),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = colors.inkPrimary,
                                            selectedLabelColor = colors.buttonInk,
                                            containerColor = colors.surfaceContainerLow,
                                            labelColor = colors.inkSecondary
                                        ),
                                        border = null,
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                            if (filteredHistory.isEmpty()) {
                                Text(
                                    text = "No payments yet. Your first fee is due $nextMonthName 1.",
                                    style = DojoProfileType.body,
                                    color = colors.inkMuted,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            } else {
                                filteredHistory.take(5).forEachIndexed { idx, sub ->
                                    PaymentHistoryRowItem(
                                        submission = sub,
                                        useEthiopianCalendar = useEthiopianCalendar,
                                        colors = colors,
                                        onClick = { receiptPreviewSubmission = sub }
                                    )
                                    if (idx < minOf(filteredHistory.lastIndex, 4)) {
                                        HorizontalDivider(color = colors.hairline)
                                    }
                                }
                            }
                        }
                    }

                    // 5. Pay for another student quiet text row
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    viewModel.onRecipientModeChange(PaymentRecipientMode.ANOTHER_STUDENT)
                                    onNavigateToSubmitPayment()
                                }
                                .padding(horizontal = 4.dp, vertical = 10.dp)
                                .testTag("student_pay_for_other_cta"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.GroupAdd, contentDescription = null, tint = colors.inkSecondary, modifier = Modifier.size(20.dp))
                            Text(
                                text = "Pay for another student",
                                style = DojoProfileType.body.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.inkPrimary
                            )
                        }
                    }

                    item { Spacer(Modifier.height(12.dp)) }
                }
            }
        }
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
