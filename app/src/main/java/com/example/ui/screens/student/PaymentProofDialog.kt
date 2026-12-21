package com.example.ui.screens.student

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.AcademyError
import com.example.ui.theme.AcademyGoldPrimary
import com.example.ui.theme.AcademyGoldSecondary
import com.example.ui.theme.AcademyNavyElevated
import com.example.ui.theme.AcademyNavyPrimary
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.JetBrainsMonoFontFamily

private enum class ProofInputTab(val label: String) {
    MESSAGE("Message"),
    SCREENSHOT("Screenshot")
}

@Composable
fun PaymentProofDialog(
    form: PaymentEvidenceFormState,
    amountDisplay: String,
    periodLabel: String,
    recipientLabel: String? = null,
    onReceivedMessageChange: (String) -> Unit,
    onBankReferenceChange: (String) -> Unit,
    onEvidenceImageSelected: (fileName: String, mimeType: String, bytes: ByteArray?) -> Unit,
    onEvidenceImageError: (String) -> Unit,
    onClearImage: () -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = AcademyTheme.colors
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var activeTab by remember {
        mutableStateOf(
            if (form.selectedFileBytes != null && form.receivedMessage.isBlank()) ProofInputTab.SCREENSHOT
            else ProofInputTab.MESSAGE
        )
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            when (val res = readReceiptImageUri(context, uri)) {
                is ImageUriReadResult.Success -> {
                    activeTab = ProofInputTab.SCREENSHOT
                    onEvidenceImageSelected(res.fileName, res.mimeType, res.bytes)
                }
                is ImageUriReadResult.Error -> onEvidenceImageError(res.message)
            }
        }
    }

    val hasMessage = form.receivedMessage.trim().length >= 6
    val hasScreenshot = form.selectedFileBytes != null && form.selectedFileBytes.isNotEmpty()

    Dialog(
        onDismissRequest = { if (!form.isSubmitting) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.cardSurface,
            tonalElevation = 6.dp,
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .widthIn(max = 520.dp)
                .imePadding()
                .testTag("payment_proof_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Pinned Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = AcademyNavyPrimary
                        ) {
                            Text(
                                text = "STEP 2 OF 2",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                ),
                                color = AcademyGoldSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = "Send Proof",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        val summaryParts = buildList {
                            if (amountDisplay.isNotBlank()) add(amountDisplay)
                            if (periodLabel.isNotBlank()) add(periodLabel)
                            if (!recipientLabel.isNullOrBlank()) add(recipientLabel)
                        }
                        if (summaryParts.isNotEmpty()) {
                            Text(
                                text = summaryParts.joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        enabled = !form.isSubmitting,
                        modifier = Modifier.testTag("close_payment_proof_dialog")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = colors.textSecondary
                        )
                    }
                }

                // Scrollable Form Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Inline error banner
                    AnimatedVisibility(visible = !form.submitError.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = AcademyError.copy(alpha = 0.14f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("payment_submit_error_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    tint = AcademyError,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = form.submitError.orEmpty(),
                                    color = AcademyError,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }

                    // Mode Switch: Received Message vs Screenshot Image
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ProofInputTab.entries.forEachIndexed { index, tab ->
                            val isSelected = activeTab == tab
                            val tabDone = when (tab) {
                                ProofInputTab.MESSAGE -> hasMessage
                                ProofInputTab.SCREENSHOT -> hasScreenshot
                            }
                            SegmentedButton(
                                selected = isSelected,
                                onClick = { activeTab = tab },
                                shape = SegmentedButtonDefaults.itemShape(index, ProofInputTab.entries.size),
                                colors = SegmentedButtonDefaults.colors(
                                    activeContainerColor = AcademyNavyPrimary,
                                    activeContentColor = AcademyGoldPrimary,
                                    inactiveContainerColor = colors.surfaceSubtle,
                                    inactiveContentColor = colors.textPrimary
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag(
                                        if (tab == ProofInputTab.MESSAGE) "proof_tab_message"
                                        else "proof_tab_screenshot"
                                    )
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (tab == ProofInputTab.MESSAGE) {
                                            Icons.AutoMirrored.Filled.Message
                                        } else {
                                            Icons.Default.PhotoLibrary
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (tabDone) "${tab.label} ✓" else tab.label,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    val fieldColors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AcademyGoldPrimary,
                        unfocusedBorderColor = colors.divider,
                        focusedLabelColor = colors.brandHeading,
                        unfocusedLabelColor = colors.textSecondary,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        cursorColor = AcademyGoldPrimary
                    )

                    // Tab Content
                    if (activeTab == ProofInputTab.MESSAGE) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = form.receivedMessage,
                                onValueChange = onReceivedMessageChange,
                                label = { Text("Received Message") },
                                placeholder = {
                                    Text("Paste bank or Telebirr SMS here")
                                },
                                minLines = 3,
                                maxLines = 5,
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("payment_received_message_input")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "SMS confirmation text",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = {
                                        val pasted = clipboard.getText()?.text.orEmpty()
                                        if (pasted.isNotBlank()) {
                                            onReceivedMessageChange(pasted)
                                        }
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("paste_received_message_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentPaste,
                                        contentDescription = "Paste message",
                                        tint = colors.brandHeading,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "Paste",
                                        color = colors.brandHeading,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.2.dp, AcademyGoldPrimary.copy(alpha = 0.7f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = colors.surfaceSubtle,
                                    contentColor = colors.textPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("pick_receipt_photo_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PhotoLibrary,
                                    contentDescription = null,
                                    tint = AcademyGoldPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (hasScreenshot) "Change Screenshot Image" else "Choose Screenshot Image",
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = "JPG, PNG, or WEBP only",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )

                            if (hasScreenshot) {
                                val bytes = form.selectedFileBytes
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = colors.surfaceSubtle,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("selected_receipt_preview")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.PhotoLibrary,
                                                    contentDescription = null,
                                                    tint = AcademyGoldPrimary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Column {
                                                    Text(
                                                        text = form.selectedFileName,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = colors.textPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    val kb = (bytes.size / 1024).coerceAtLeast(1)
                                                    Text(
                                                        text = "$kb KB",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colors.textSecondary
                                                    )
                                                }
                                            }
                                            IconButton(onClick = onClearImage) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Remove screenshot",
                                                    tint = colors.textSecondary
                                                )
                                            }
                                        }
                                        val bitmap = remember(bytes) {
                                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                                        }
                                        if (bitmap != null) {
                                            Image(
                                                bitmap = bitmap,
                                                contentDescription = "Selected payment screenshot preview",
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 100.dp, max = 180.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(AcademyNavyElevated.copy(alpha = 0.25f))
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Transaction Reference (auto-filled when detected from message)
                    OutlinedTextField(
                        value = form.bankReference,
                        onValueChange = onBankReferenceChange,
                        label = { Text("Reference / Transaction ID *") },
                        placeholder = { Text("FT24019ABC123") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                                contentDescription = null,
                                tint = AcademyGoldPrimary
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("payment_bank_ref_input")
                    )
                }

                // Pinned Primary Submit Button
                Button(
                    onClick = onSubmit,
                    enabled = !form.isSubmitting,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AcademyGoldPrimary,
                        contentColor = AcademyNavyPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("confirm_payment_submit_button")
                ) {
                    if (form.isSubmitting) {
                        CircularProgressIndicator(
                            color = AcademyNavyPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Sending…", fontWeight = FontWeight.Bold)
                    } else {
                        Text("Send Proof", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private sealed interface ImageUriReadResult {
    data class Success(val fileName: String, val mimeType: String, val bytes: ByteArray) : ImageUriReadResult
    data class Error(val message: String) : ImageUriReadResult
}

private fun readReceiptImageUri(context: Context, uri: Uri): ImageUriReadResult {
    return runCatching {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri) ?: "image/jpeg"
        if (mime.contains("pdf", ignoreCase = true)) {
            return ImageUriReadResult.Error("PDF files are not accepted. Please select a screenshot image.")
        }
        var fileName = "receipt_${System.currentTimeMillis()}.jpg"
        var declaredSize = -1L
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIdx >= 0) {
                    cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { fileName = it }
                }
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                    declaredSize = cursor.getLong(sizeIdx)
                }
            }
        }
        if (fileName.endsWith(".pdf", ignoreCase = true)) {
            return ImageUriReadResult.Error("PDF files are not accepted. Please select a screenshot image.")
        }
        if (declaredSize > StudentPortalViewModel.MAX_EVIDENCE_BYTES) {
            return ImageUriReadResult.Error("Image is too large. Maximum size is 10 MB.")
        }
        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
            ?: return ImageUriReadResult.Error("Could not read selected screenshot image.")
        if (bytes.size > StudentPortalViewModel.MAX_EVIDENCE_BYTES) {
            return ImageUriReadResult.Error("Image is too large. Maximum size is 10 MB.")
        }
        ImageUriReadResult.Success(fileName, mime, bytes)
    }.getOrElse {
        ImageUriReadResult.Error("Could not read selected screenshot image.")
    }
}
