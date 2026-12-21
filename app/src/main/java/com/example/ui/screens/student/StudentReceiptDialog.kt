package com.example.ui.screens.student

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.core.network.AnnouncementTimeUtils
import com.example.core.network.PaymentSubmission
import com.example.core.network.SubmissionStatus
import com.example.ui.components.AcademyIconButton
import com.example.ui.components.AcademyLogoBadge
import com.example.ui.components.formatCurrency
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.PureWhite

@Composable
fun PaymentReceiptDetailDialog(
    submission: PaymentSubmission,
    studentName: String,
    studentId: String,
    onDismiss: () -> Unit
) {
    val colors = AcademyTheme.colors
    val context = LocalContext.current
    val (statusBg, statusFg, statusLabel) = when (submission.status) {
        SubmissionStatus.APPROVED -> Triple(colors.successBg, colors.successFg, "PAID • APPROVED")
        SubmissionStatus.REJECTED -> Triple(colors.errorBg, colors.errorFg, "REJECTED")
        SubmissionStatus.PENDING -> Triple(colors.warningBg, colors.warningFg, "PENDING VERIFICATION")
    }
    val beneficiaryLabel = buildString {
        val name = submission.effectiveBeneficiaryName().ifBlank { studentName }.ifBlank { "Academy Student" }
        val id = submission.effectiveBeneficiaryId().ifBlank { studentId }
        append(name)
        if (id.isNotBlank()) append(" ($id)")
    }
    val receiptIdText = submission.id.ifBlank { submission.bankReference.ifBlank { "Pending Assignment" } }
    val amountText = submission.amount?.let { formatCurrency(it, submission.currency) } ?: "Fee Payment"

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.42f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .widthIn(max = 500.dp)
                .testTag("payment_receipt_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(colors = listOf(NavyElevated, NavyDeep)))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        AcademyLogoBadge(size = 38.dp)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "BIRUK TAEKWONDO",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                ),
                                color = GoldBright
                            )
                            Text(
                                text = "Payment Receipt",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = PureWhite
                            )
                        }
                    }
                    AcademyIconButton(
                        onClick = onDismiss,
                        icon = Icons.Default.Close,
                        contentDescription = "Close receipt",
                        tint = PureWhite,
                        modifier = Modifier.testTag("close_receipt_dialog_icon")
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surfaceSubtle,
                        border = BorderStroke(1.dp, colors.divider),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(shape = RoundedCornerShape(50), color = statusBg) {
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = statusFg,
                                    modifier = Modifier
                                        .padding(horizontal = 12.dp, vertical = 4.dp)
                                        .testTag("receipt_dialog_status_badge")
                                )
                            }
                            Text(
                                text = amountText,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = colors.brandHeading
                            )
                            if (submission.billingPeriodLabel.isNotBlank()) {
                                Text(
                                    text = submission.billingPeriodLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.cardSurface,
                        border = BorderStroke(1.dp, colors.divider),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ReceiptLine("Receipt No.", receiptIdText, mono = true)
                            HorizontalDivider(color = colors.divider)
                            ReceiptLine("Beneficiary", beneficiaryLabel)
                            if (submission.isThirdPartyPayment && submission.payerName.isNotBlank()) {
                                ReceiptLine("Submitted By", "${submission.payerName} (${submission.payerStudentId})")
                            }
                            if (submission.bankReference.isNotBlank()) {
                                ReceiptLine("Bank / Telebirr Ref", submission.bankReference, mono = true)
                            }
                            if (submission.submittedAt.isNotBlank()) {
                                ReceiptLine("Payment Date", AnnouncementTimeUtils.formatDisplayTimestamp(submission.submittedAt), mono = true)
                            }
                            if (submission.reviewedAt.isNotBlank()) {
                                ReceiptLine("Reviewed Date", AnnouncementTimeUtils.formatDisplayTimestamp(submission.reviewedAt), mono = true)
                            }
                            if (submission.reviewedBy.isNotBlank()) {
                                ReceiptLine("Verified By", submission.reviewedBy)
                            }
                            if (submission.notes.isNotBlank()) {
                                ReceiptLine("Notes", submission.notes)
                            }
                            if (submission.rejectionReason.isNotBlank()) {
                                ReceiptLine(
                                    label = "Academy Note",
                                    value = submission.rejectionReason,
                                    valueColor = if (submission.status == SubmissionStatus.REJECTED) colors.errorFg else colors.textPrimary
                                )
                            }
                        }
                    }

                    if (submission.evidenceUrl.startsWith("http", ignoreCase = true)) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Uploaded Receipt Evidence",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = colors.surfaceSubtle,
                                border = BorderStroke(1.dp, colors.divider),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                AsyncImage(
                                    model = submission.evidenceUrl,
                                    contentDescription = "Uploaded payment receipt image",
                                    contentScale = ContentScale.FillWidth,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 120.dp, max = 260.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                            }
                        }
                    } else if (submission.fileName.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.infoBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, tint = colors.infoFg, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Attachment: ${submission.fileName}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = colors.infoFg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val receiptSummary = buildString {
                                    appendLine("Biruk Taekwondo Academy — Payment Receipt")
                                    appendLine("Receipt No: $receiptIdText")
                                    appendLine("Status: $statusLabel")
                                    appendLine("Student: $beneficiaryLabel")
                                    if (submission.billingPeriodLabel.isNotBlank()) {
                                        appendLine("Period: ${submission.billingPeriodLabel}")
                                    }
                                    appendLine("Amount: $amountText")
                                    if (submission.bankReference.isNotBlank()) {
                                        appendLine("Reference: ${submission.bankReference}")
                                    }
                                    if (submission.submittedAt.isNotBlank()) {
                                        appendLine("Date: ${AnnouncementTimeUtils.formatDisplayTimestamp(submission.submittedAt)}")
                                    }
                                    if (submission.reviewedBy.isNotBlank()) {
                                        appendLine("Verified By: ${submission.reviewedBy}")
                                    }
                                }
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Biruk Taekwondo Receipt - $receiptIdText")
                                    putExtra(Intent.EXTRA_TEXT, receiptSummary)
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(sendIntent, "Share Payment Receipt"))
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, colors.brandHeading.copy(alpha = 0.4f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.brandHeading),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("student_receipt_share_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share Receipt", fontWeight = FontWeight.SemiBold)
                        }

                        Button(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = GoldBright),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("close_receipt_dialog_button")
                        ) {
                            Text("Close", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReceiptLine(
    label: String,
    value: String,
    mono: Boolean = false,
    valueColor: Color? = null
) {
    val colors = AcademyTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            modifier = Modifier.padding(end = 12.dp)
        )
        Text(
            text = value,
            style = if (mono) {
                MaterialTheme.typography.bodySmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold
                )
            } else {
                MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
            },
            color = valueColor ?: colors.textPrimary,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}
