package com.example.ui.screens.student

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.core.network.PaymentSubmission
import com.example.core.network.SubmissionStatus
import com.example.ui.components.AcademyLogoBadge

internal enum class MonthChipStatus { PAID, DUE, OVERDUE, UNDER_REVIEW, UPCOMING, NOT_ENROLLED }

internal data class AcademicMonthItem(
    val ethiopianMonth: Int,
    val ethiopianYear: Int,
    val status: MonthChipStatus,
    val submission: PaymentSubmission? = null
)

/**
 * Single tonal state-driven Payments hero (no navy block, no repeated "Paid" pill, tabular numerals).
 * Keeps layout consistent across all 6 states so only tone and content change.
 */
@Composable
internal fun PaymentStatusPanel(
    paymentState: PaymentState,
    periodMonthName: String,
    periodYear: Int,
    feeAmount: Double?,
    currency: String,
    dueHint: String?,
    overdueDays: Int,
    matchingSubmission: PaymentSubmission?,
    rejectedSubmission: PaymentSubmission?,
    useEthiopianCalendar: Boolean,
    colors: DojoProfileColors,
    onPayNow: () -> Unit,
    onViewReceipt: (PaymentSubmission) -> Unit,
    onCopyReference: (String) -> Unit,
    onShareReceipt: (PaymentSubmission) -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = when (paymentState) {
        PaymentState.OVERDUE, PaymentState.REJECTED -> colors.errorContainer
        PaymentState.UNDER_REVIEW -> colors.warningBg
        else -> colors.surfaceContainerLow
    }
    val statusTag = when (paymentState) {
        PaymentState.PAID -> "student_fee_paid_lock_banner"
        PaymentState.UNDER_REVIEW -> "student_fee_pending_lock_banner"
        PaymentState.REJECTED -> "student_fee_rejected_banner"
        else -> "student_fee_status_panel"
    }
    val formattedAmount = feeAmount?.let { EtbFormatter.format(it, currency) } ?: "Fee not set"

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        modifier = modifier
            .fillMaxWidth()
            .testTag(statusTag)
    ) {
        AnimatedContent(
            targetState = paymentState,
            transitionSpec = {
                fadeIn(tween(180, easing = FastOutSlowInEasing)) togetherWith
                    fadeOut(tween(140, easing = FastOutSlowInEasing))
            },
            label = "payment_status_panel_state"
        ) { state ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (state) {
                    PaymentState.PAID -> {
                        val refRaw = matchingSubmission?.let { ReferenceFormatter.pickBest(it.bankReference, it.id) }.orEmpty()
                        val refGrouped = ReferenceFormatter.formatGrouped(refRaw)
                        val paidRawDate = matchingSubmission?.let { it.reviewedAt.ifBlank { it.submittedAt } }.orEmpty()
                        val datePair = EthiopianDateFormatter.formatDatePair(paidRawDate, useEthiopianCalendar)
                        val method = matchingSubmission?.let { EthiopianDateFormatter.extractPaymentMethod(it) }.orEmpty()

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Paid",
                                tint = colors.activeDot,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "$periodMonthName is paid",
                                style = DojoProfileType.title.copy(fontSize = 18.sp),
                                color = colors.inkPrimary,
                                modifier = Modifier.testTag("student_fee_status_text")
                            )
                        }
                        Text(
                            text = formattedAmount,
                            style = DojoProfileType.display.copy(fontSize = 38.sp, lineHeight = 44.sp),
                            color = colors.inkPrimary,
                            modifier = Modifier.testTag("student_monthly_fee_text")
                        )
                        if (datePair != null || method.isNotBlank()) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = listOfNotNull(
                                        datePair?.first?.let { "Paid $it" },
                                        method.takeIf { it.isNotBlank() }
                                    ).joinToString(" · "),
                                    style = DojoProfileType.body,
                                    color = colors.inkSecondary
                                )
                                if (datePair != null) {
                                    Text(
                                        text = datePair.second,
                                        style = DojoProfileType.caption,
                                        color = colors.inkMuted
                                    )
                                }
                            }
                        }
                        if (refGrouped.isNotBlank()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onCopyReference(refRaw) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Reference $refGrouped",
                                    style = DojoProfileType.body.copy(fontWeight = FontWeight.Medium),
                                    color = colors.inkSecondary
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy reference",
                                    tint = colors.inkSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (matchingSubmission != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilledTonalButton(
                                    onClick = { onViewReceipt(matchingSubmission) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = colors.surfaceContainerHigh,
                                        contentColor = colors.inkPrimary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("student_fee_view_receipt_button")
                                ) {
                                    Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("View receipt", style = DojoProfileType.body.copy(fontWeight = FontWeight.SemiBold, color = colors.inkPrimary))
                                }
                                IconButton(
                                    onClick = { onShareReceipt(matchingSubmission) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.surfaceContainerHigh)
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Share receipt", tint = colors.inkPrimary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    PaymentState.DUE -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Schedule, contentDescription = "Fee due", tint = colors.inkSecondary, modifier = Modifier.size(20.dp))
                            Text(
                                text = listOfNotNull("$periodMonthName fee", dueHint).joinToString(" · "),
                                style = DojoProfileType.title.copy(fontSize = 18.sp),
                                color = colors.inkPrimary,
                                modifier = Modifier.testTag("student_fee_status_text")
                            )
                        }
                        Text(
                            text = formattedAmount,
                            style = DojoProfileType.display.copy(fontSize = 38.sp, lineHeight = 44.sp),
                            color = colors.inkPrimary,
                            modifier = Modifier.testTag("student_monthly_fee_text")
                        )
                        Button(
                            onClick = onPayNow,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.inkPrimary,
                                contentColor = colors.buttonInk
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("student_fee_submit_cta")
                        ) {
                            Text(
                                text = "Pay $formattedAmount",
                                style = DojoProfileType.body.copy(fontWeight = FontWeight.SemiBold, color = colors.buttonInk)
                            )
                        }
                    }

                    PaymentState.OVERDUE -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = "Overdue", tint = colors.errorText, modifier = Modifier.size(20.dp))
                            Text(
                                text = "Overdue by $overdueDays day${if (overdueDays == 1) "" else "s"}",
                                style = DojoProfileType.title.copy(fontSize = 18.sp),
                                color = colors.errorText,
                                modifier = Modifier.testTag("student_fee_status_text")
                            )
                        }
                        Text(
                            text = formattedAmount,
                            style = DojoProfileType.display.copy(fontSize = 38.sp, lineHeight = 44.sp),
                            color = colors.inkPrimary,
                            modifier = Modifier.testTag("student_monthly_fee_text")
                        )
                        Text(
                            text = "$periodMonthName $periodYear E.C. monthly fee",
                            style = DojoProfileType.body,
                            color = colors.errorText
                        )
                        Button(
                            onClick = onPayNow,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.errorText,
                                contentColor = colors.surface
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("student_fee_submit_cta")
                        ) {
                            Text("Pay now", style = DojoProfileType.body.copy(fontWeight = FontWeight.SemiBold, color = colors.surface))
                        }
                    }

                    PaymentState.UNDER_REVIEW -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.HourglassTop, contentDescription = "Under review", tint = colors.warningText, modifier = Modifier.size(20.dp))
                            Text(
                                text = "Receipt under review",
                                style = DojoProfileType.title.copy(fontSize = 18.sp),
                                color = colors.inkPrimary,
                                modifier = Modifier.testTag("student_fee_status_text")
                            )
                        }
                        Text(
                            text = formattedAmount,
                            style = DojoProfileType.display.copy(fontSize = 36.sp, lineHeight = 42.sp),
                            color = colors.inkPrimary,
                            modifier = Modifier.testTag("student_monthly_fee_text")
                        )
                        // 3-step horizontal timeline: Submitted -> Under review -> Confirmed
                        ReviewProgressTimeline(
                            labels = listOf("Submitted", "Under review", "Confirmed"),
                            activeIndex = 1,
                            activeColor = colors.warningText,
                            colors = colors
                        )
                        Text(
                            text = "Usually confirmed within 24 hours.",
                            style = DojoProfileType.caption,
                            color = colors.warningText
                        )
                        if (matchingSubmission != null) {
                            OutlinedButton(
                                onClick = { onViewReceipt(matchingSubmission) },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, colors.warningText.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("student_fee_view_receipt_button")
                            ) {
                                Text("View submission", color = colors.warningText, style = DojoProfileType.body.copy(fontWeight = FontWeight.SemiBold))
                            }
                        }
                    }

                    PaymentState.REJECTED -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = "Rejected", tint = colors.errorText, modifier = Modifier.size(20.dp))
                            Text(
                                text = "Receipt not accepted",
                                style = DojoProfileType.title.copy(fontSize = 18.sp),
                                color = colors.errorText,
                                modifier = Modifier.testTag("student_fee_status_text")
                            )
                        }
                        if (!rejectedSubmission?.rejectionReason.isNullOrBlank()) {
                            Text(
                                text = rejectedSubmission?.rejectionReason.orEmpty(),
                                style = DojoProfileType.body,
                                color = colors.inkPrimary
                            )
                        }
                        Button(
                            onClick = onPayNow,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.inkPrimary,
                                contentColor = colors.buttonInk
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("student_fee_submit_cta")
                        ) {
                            Text("Upload a new receipt", style = DojoProfileType.body.copy(fontWeight = FontWeight.SemiBold, color = colors.buttonInk))
                        }
                    }

                    PaymentState.NO_FEE -> {
                        Text(
                            text = "No fee this month",
                            style = DojoProfileType.title,
                            color = colors.inkPrimary,
                            modifier = Modifier.testTag("student_fee_status_text")
                        )
                        Text(
                            text = "No monthly fee is currently assigned for $periodMonthName $periodYear E.C.",
                            style = DojoProfileType.body,
                            color = colors.inkMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewProgressTimeline(
    labels: List<String>,
    activeIndex: Int,
    activeColor: Color,
    colors: DojoProfileColors
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            labels.forEachIndexed { idx, _ ->
                val done = idx < activeIndex
                val active = idx == activeIndex
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                done -> colors.activeDot
                                active -> activeColor
                                else -> colors.hairline
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (done) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.surface, modifier = Modifier.size(10.dp))
                    }
                }
                if (idx < labels.lastIndex) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(2.dp)
                            .background(if (done) colors.activeDot else colors.hairline)
                    )
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            labels.forEachIndexed { idx, lbl ->
                Text(
                    text = lbl,
                    style = DojoProfileType.caption.copy(
                        fontWeight = if (idx == activeIndex) FontWeight.SemiBold else FontWeight.Normal
                    ),
                    color = if (idx <= activeIndex) colors.inkPrimary else colors.inkMuted
                )
            }
        }
    }
}

/**
 * Compact one-line UpNext row ("Next: Tir · 200 ETB · due Tir 1" + "Pay in advance").
 */
@Composable
internal fun UpNextFeeRow(
    nextMonthName: String,
    feeAmount: Double,
    currency: String,
    colors: DojoProfileColors,
    onPayInAdvance: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceContainerLow)
            .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "Next: $nextMonthName · ${EtbFormatter.format(feeAmount, currency)} · due $nextMonthName 1",
            style = DojoProfileType.body,
            color = colors.inkPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onPayInAdvance, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("Pay in advance", style = DojoProfileType.label, color = colors.linkTint)
        }
    }
}

/**
 * 12-month Ethiopian academic year strip (skips Pagume). Switches to a 4x3 grid when fontScale >= 1.3.
 */
@Composable
internal fun EthiopianYearMonthStrip(
    ethiopianYear: Int,
    months: List<AcademicMonthItem>,
    paidTotal: Double,
    expectedTotal: Double,
    currency: String,
    colors: DojoProfileColors,
    onMonthClick: (AcademicMonthItem) -> Unit
) {
    val fontScale = LocalDensity.current.fontScale
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$ethiopianYear E.C.",
                style = DojoProfileType.title.copy(fontSize = 18.sp),
                color = colors.inkPrimary
            )
            if (expectedTotal > 0.0) {
                Text(
                    text = EtbFormatter.formatProgressSummary(paidTotal, expectedTotal, currency),
                    style = DojoProfileType.caption,
                    color = colors.inkMuted
                )
            }
        }

        if (fontScale >= 1.3f) {
            // Accessible 4x3 grid at large text scales
            months.chunked(3).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { item ->
                        MonthStatusChip(
                            item = item,
                            colors = colors,
                            onClick = { onMonthClick(item) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        } else {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 8.dp)
            ) {
                items(months, key = { "${it.ethiopianYear}_${it.ethiopianMonth}" }) { item ->
                    MonthStatusChip(
                        item = item,
                        colors = colors,
                        onClick = { onMonthClick(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthStatusChip(
    item: AcademicMonthItem,
    colors: DojoProfileColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val label = EthiopianDateFormatter.monthShortName(item.ethiopianMonth)
    val fullName = EthiopianDateFormatter.monthName(item.ethiopianMonth)
    val (bg, fg, border) = when (item.status) {
        MonthChipStatus.PAID -> Triple(colors.activeDot.copy(alpha = 0.14f), colors.activeDot, null)
        MonthChipStatus.DUE -> Triple(colors.surfaceContainerHigh, colors.inkPrimary, BorderStroke(1.dp, colors.inkPrimary))
        MonthChipStatus.OVERDUE -> Triple(colors.errorContainer, colors.errorText, BorderStroke(1.dp, colors.errorText))
        MonthChipStatus.UNDER_REVIEW -> Triple(colors.warningBg, colors.warningText, null)
        MonthChipStatus.UPCOMING -> Triple(Color.Transparent, colors.inkSecondary, BorderStroke(1.dp, colors.hairline))
        MonthChipStatus.NOT_ENROLLED -> Triple(Color.Transparent, colors.inkMuted.copy(alpha = 0.55f), null)
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = border,
        modifier = modifier
            .heightIn(min = 48.dp)
            .widthIn(min = 64.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = "$fullName, ${item.status.name.lowercase().replace('_', ' ')}"
            }
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                style = DojoProfileType.label.copy(color = fg),
                maxLines = 1
            )
            when (item.status) {
                MonthChipStatus.PAID -> Icon(Icons.Rounded.Check, contentDescription = null, tint = fg, modifier = Modifier.size(13.dp))
                MonthChipStatus.OVERDUE -> Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = fg, modifier = Modifier.size(13.dp))
                MonthChipStatus.UNDER_REVIEW -> Icon(Icons.Rounded.HourglassTop, contentDescription = null, tint = fg, modifier = Modifier.size(13.dp))
                MonthChipStatus.DUE -> Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(fg))
                else -> Spacer(Modifier.height(13.dp))
            }
        }
    }
}

/**
 * Clean inline history row (month, formatted date + method, trailing amount + status icon).
 */
@Composable
internal fun PaymentHistoryRowItem(
    submission: PaymentSubmission,
    useEthiopianCalendar: Boolean,
    colors: DojoProfileColors,
    onClick: () -> Unit
) {
    val periodTitle = submission.billingPeriodLabel.ifBlank {
        if (submission.ethiopianMonth != null && submission.ethiopianYear != null) {
            "${EthiopianDateFormatter.monthName(submission.ethiopianMonth)} ${submission.ethiopianYear} E.C."
        } else {
            "Monthly fee"
        }
    }
    val dateShort = EthiopianDateFormatter.formatShortMonthDay(
        submission.reviewedAt.ifBlank { submission.submittedAt },
        useEthiopianCalendar
    )
    val method = EthiopianDateFormatter.extractPaymentMethod(submission)
    val subLine = when (submission.status) {
        SubmissionStatus.APPROVED -> listOfNotNull(dateShort.takeIf { it.isNotBlank() }?.let { "Paid $it" }, method).joinToString(" · ")
        SubmissionStatus.PENDING -> listOfNotNull(dateShort.takeIf { it.isNotBlank() }?.let { "Sent $it" }, "Under review").joinToString(" · ")
        SubmissionStatus.REJECTED -> listOfNotNull("Not accepted", submission.rejectionReason.takeIf { it.isNotBlank() }).joinToString(" · ")
    }
    val amountText = submission.amount?.let { EtbFormatter.format(it, submission.currency) } ?: "—"
    val statusIcon = when (submission.status) {
        SubmissionStatus.APPROVED -> Icons.Rounded.CheckCircle
        SubmissionStatus.PENDING -> Icons.Rounded.HourglassTop
        SubmissionStatus.REJECTED -> Icons.Rounded.ErrorOutline
    }
    val statusTint = when (submission.status) {
        SubmissionStatus.APPROVED -> colors.activeDot
        SubmissionStatus.PENDING -> colors.warningText
        SubmissionStatus.REJECTED -> colors.errorText
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = periodTitle,
                style = DojoProfileType.value.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                color = colors.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subLine,
                style = DojoProfileType.caption,
                color = colors.inkMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = amountText,
                style = DojoProfileType.body.copy(fontWeight = FontWeight.SemiBold),
                color = colors.inkPrimary
            )
            Icon(
                imageVector = statusIcon,
                contentDescription = submission.status.label,
                tint = statusTint,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * Calm, paper-like receipt dialog with faint academy seal watermark (~5%),
 * subtle perforated divider, grouped copyable reference (no monospace!), and dual dates.
 */
@Composable
internal fun CraftedPaperReceiptDialog(
    submission: PaymentSubmission,
    studentName: String,
    studentId: String,
    useEthiopianCalendar: Boolean,
    colors: DojoProfileColors,
    onDismiss: () -> Unit,
    onCopyReference: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val refRaw = ReferenceFormatter.pickBest(submission.bankReference, submission.id)
    val refGrouped = ReferenceFormatter.formatGrouped(refRaw)
    val amountText = submission.amount?.let { EtbFormatter.format(it, submission.currency) } ?: "Fee Payment"
    val beneficiaryName = submission.effectiveBeneficiaryName().ifBlank { studentName }.ifBlank { "Academy Member" }
    val beneficiaryId = submission.effectiveBeneficiaryId().ifBlank { studentId }
    val method = EthiopianDateFormatter.extractPaymentMethod(submission)
    val dateTimePair = EthiopianDateFormatter.formatDateTime(
        submission.reviewedAt.ifBlank { submission.submittedAt },
        useEthiopianCalendar
    )
    val periodLabel = submission.billingPeriodLabel.ifBlank {
        if (submission.ethiopianMonth != null && submission.ethiopianYear != null) {
            "${EthiopianDateFormatter.monthName(submission.ethiopianMonth)} ${submission.ethiopianYear} E.C."
        } else "Monthly fee"
    }
    val statusText = when (submission.status) {
        SubmissionStatus.APPROVED -> "Confirmed by Biruk Taekwondo"
        SubmissionStatus.PENDING -> "Submitted · Under review"
        SubmissionStatus.REJECTED -> "Not accepted"
    }
    val statusColor = when (submission.status) {
        SubmissionStatus.APPROVED -> colors.activeDot
        SubmissionStatus.PENDING -> colors.warningText
        SubmissionStatus.REJECTED -> colors.errorText
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = if (colors.isDark) colors.surface else Color(0xFFFFFDF9),
            border = BorderStroke(1.dp, colors.hairline),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .widthIn(max = 460.dp)
                .testTag("payment_receipt_dialog")
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                // Faint academy seal watermark at 5% opacity
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .alpha(0.05f)
                ) {
                    AcademyLogoBadge(size = 180.dp)
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 22.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AcademyLogoBadge(size = 36.dp)
                            Column {
                                Text("Biruk Taekwondo", style = DojoProfileType.title.copy(fontSize = 16.sp), color = colors.inkPrimary)
                                Text("Payment receipt", style = DojoProfileType.caption, color = colors.inkMuted)
                            }
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp).testTag("close_receipt_dialog_icon")) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close receipt", tint = colors.inkPrimary)
                        }
                    }

                    // Amount & Status
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = amountText,
                            style = DojoProfileType.display.copy(fontSize = 36.sp, lineHeight = 42.sp),
                            color = colors.inkPrimary
                        )
                        Text(
                            text = statusText,
                            style = DojoProfileType.label,
                            color = statusColor
                        )
                    }

                    // Subtle perforated receipt edge
                    Canvas(modifier = Modifier.fillMaxWidth().height(12.dp)) {
                        drawLine(
                            color = colors.hairline,
                            start = Offset(0f, size.height / 2f),
                            end = Offset(size.width, size.height / 2f),
                            strokeWidth = 1.2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                        )
                    }

                    ReceiptFieldRow("Member", if (beneficiaryId.isNotBlank()) "$beneficiaryName · ID $beneficiaryId" else beneficiaryName, colors)
                    ReceiptFieldRow("Billing period", periodLabel, colors)
                    ReceiptFieldRow("Method", method, colors)
                    if (dateTimePair != null) {
                        ReceiptFieldRow("Paid date", dateTimePair.first, colors, secondaryValue = dateTimePair.second)
                    }
                    if (refGrouped.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    clipboard.setText(AnnotatedString(refRaw))
                                    onCopyReference(refRaw)
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Reference", style = DojoProfileType.caption, color = colors.inkMuted)
                                Text(refGrouped, style = DojoProfileType.value.copy(fontWeight = FontWeight.SemiBold), color = colors.inkPrimary)
                            }
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy reference", tint = colors.inkSecondary, modifier = Modifier.size(18.dp))
                        }
                    }

                    if (submission.evidenceUrl.isNotBlank()) {
                        AsyncImage(
                            model = submission.evidenceUrl,
                            contentDescription = "Receipt attachment",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }

                    if (submission.rejectionReason.isNotBlank() && submission.status == SubmissionStatus.REJECTED) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Reason: ${submission.rejectionReason}",
                                style = DojoProfileType.body,
                                color = colors.errorText,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val summary = buildString {
                                    appendLine("Biruk Taekwondo — Payment Receipt")
                                    appendLine("Member: $beneficiaryName${if (beneficiaryId.isNotBlank()) " (ID $beneficiaryId)" else ""}")
                                    appendLine("Period: $periodLabel")
                                    appendLine("Amount: $amountText")
                                    appendLine("Method: $method")
                                    if (refGrouped.isNotBlank()) appendLine("Reference: $refGrouped")
                                    if (dateTimePair != null) appendLine("Date: ${dateTimePair.first}")
                                    appendLine("Status: $statusText")
                                }
                                runCatching {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, summary)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share receipt"))
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, colors.hairline),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("student_receipt_share_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, tint = colors.inkPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share", color = colors.inkPrimary, style = DojoProfileType.body.copy(fontWeight = FontWeight.SemiBold))
                        }
                        Button(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.inkPrimary, contentColor = colors.buttonInk),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("close_receipt_dialog_button")
                        ) {
                            Text("Done", color = colors.buttonInk, style = DojoProfileType.body.copy(fontWeight = FontWeight.SemiBold))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReceiptFieldRow(
    label: String,
    value: String,
    colors: DojoProfileColors,
    secondaryValue: String? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = label, style = DojoProfileType.caption, color = colors.inkMuted)
        Text(text = value, style = DojoProfileType.value.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium), color = colors.inkPrimary)
        if (!secondaryValue.isNullOrBlank()) {
            Text(text = secondaryValue, style = DojoProfileType.caption, color = colors.inkMuted)
        }
    }
}
