package com.example.ui.screens.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContactEmergency
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.SportsMartialArts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.network.PaymentSubmission
import com.example.core.network.Student
import com.example.core.network.StudentStatus
import com.example.core.network.SubmissionStatus
import com.example.ui.components.AcademyCompactHeader
import com.example.ui.components.AcademyIconButton
import com.example.ui.components.BeltBadge
import com.example.ui.components.BeltConstants
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateCard
import com.example.ui.components.PassportImageReadResult
import com.example.ui.components.PassportPhotoFrame
import com.example.ui.components.StatusPill
import com.example.ui.components.SuccessBanner
import com.example.ui.components.formatCurrency
import com.example.ui.components.readPassportImageUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.InfoContainer
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.NavySurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SuccessGreen

@Composable
fun StudentProfileScreen(
    viewModel: StudentProfileViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = AcademyTheme.colors
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current
    var pendingStatusTarget by remember { mutableStateOf<StudentStatus?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val read = withContext(Dispatchers.IO) { readPassportImageUri(context, uri) }
                when (read) {
                    is PassportImageReadResult.Success -> {
                        viewModel.uploadPassportPhoto(read.bytes, read.fileName, read.mimeType)
                    }
                    is PassportImageReadResult.Error -> {
                        viewModel.setPhotoError(read.message)
                    }
                }
            }
        }
    }
    val launchPhotoPicker = {
        photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    val statusDialogTarget = pendingStatusTarget
    val currentStudent = state.student
    if (statusDialogTarget != null && currentStudent != null) {
        val isActivating = statusDialogTarget == StudentStatus.ACTIVE
        AlertDialog(
            onDismissRequest = { pendingStatusTarget = null },
            shape = RoundedCornerShape(22.dp),
            containerColor = colors.cardSurface,
            titleContentColor = colors.brandHeading,
            textContentColor = colors.textPrimary,
            title = {
                Text(
                    text = if (isActivating) "Activate Student?" else "Deactivate Student?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (isActivating) {
                        "Mark ${currentStudent.fullName} (${currentStudent.studentId}) as Active for training and future academy records?"
                    } else {
                        "Mark ${currentStudent.fullName} (${currentStudent.studentId}) as Inactive? Existing records remain preserved."
                    },
                    color = colors.textPrimary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingStatusTarget = null
                        viewModel.toggleStudentStatus(statusDialogTarget)
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isActivating) SuccessGreen else ErrorRed,
                        contentColor = PureWhite
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("confirm_status_toggle_button")
                ) {
                    Text(if (isActivating) "Activate" else "Deactivate", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingStatusTarget = null },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.brandHeading),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel", fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.pageBackground)
    ) {
        AcademyCompactHeader(
            eyebrow = "STUDENT RECORD",
            title = if (state.isEditing) "Edit Student" else "Student Profile",
            onBack = onBack,
            backTestTag = "profile_back_button",
            actions = {
                if (state.student != null && !state.isEditing && state.canEditStudent) {
                    AcademyIconButton(
                        onClick = viewModel::startEditing,
                        icon = Icons.Default.Edit,
                        contentDescription = "Edit student",
                        tint = GoldBright,
                        modifier = Modifier.testTag("profile_edit_button")
                    )
                }
            }
        )

        when {
            state.isLoading -> {
                Box(modifier = Modifier.padding(16.dp)) {
                    LoadingStateCard("Loading student profile…")
                }
            }

            state.errorMessage != null && state.student == null -> {
                Box(modifier = Modifier.padding(16.dp)) {
                    ErrorStateCard(
                        message = state.errorMessage!!,
                        onRetry = viewModel::loadStudent
                    )
                }
            }

            state.student != null -> {
                val student = state.student!!
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        AnimatedVisibility(visible = !state.saveSuccessMessage.isNullOrBlank()) {
                            Box(modifier = Modifier.testTag("profile_success_banner")) {
                                SuccessBanner(message = state.saveSuccessMessage.orEmpty())
                            }
                        }

                        AnimatedVisibility(visible = !state.errorMessage.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.errorBg,
                                border = BorderStroke(1.dp, colors.errorFg.copy(alpha = 0.3f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_error_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = colors.errorFg)
                                    Text(state.errorMessage.orEmpty(), color = colors.errorFg, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }

                        if (state.isEditing) {
                            EditStudentForm(
                                student = student,
                                draft = state.draft,
                                canToggleStatus = state.canToggleStatus,
                                isSaving = state.isSaving,
                                isUploadingPhoto = state.isUploadingPhoto,
                                onPickPhoto = launchPhotoPicker,
                                onUpdate = viewModel::updateDraft,
                                onSave = viewModel::saveChanges,
                                onCancel = viewModel::cancelEditing
                            )
                        } else {
                            StudentProfileReadView(
                                student = student,
                                canEditStudent = state.canEditStudent,
                                canToggleStatus = state.canToggleStatus,
                                isTogglingStatus = state.isTogglingStatus,
                                isUploadingPhoto = state.isUploadingPhoto,
                                paymentHistory = state.paymentHistory,
                                isLoadingRecords = state.isLoadingRecords,
                                onCopyId = {
                                    clipboardManager.setText(AnnotatedString(student.studentId))
                                },
                                onPickPhoto = launchPhotoPicker,
                                onRemovePhoto = viewModel::removePassportPhoto,
                                onEdit = viewModel::startEditing,
                                onRequestStatusToggle = { target ->
                                    pendingStatusTarget = target
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun StudentProfileReadView(
    student: Student,
    canEditStudent: Boolean,
    canToggleStatus: Boolean,
    isTogglingStatus: Boolean,
    isUploadingPhoto: Boolean,
    paymentHistory: List<PaymentSubmission>,
    isLoadingRecords: Boolean,
    onCopyId: () -> Unit,
    onPickPhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    onEdit: () -> Unit,
    onRequestStatusToggle: (StudentStatus) -> Unit
) {
    // Navy Hero Identity Card
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = NavyDeep),
        border = BorderStroke(1.dp, com.example.ui.theme.AcademyNavyBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PassportPhotoFrame(
                        fullName = student.fullName,
                        photoUrl = student.photoUrl,
                        width = 76.dp,
                        cornerRadius = 12.dp,
                        isUploading = isUploadingPhoto,
                        showCameraBadge = canEditStudent,
                        onClick = if (canEditStudent) onPickPhoto else null,
                        modifier = Modifier.testTag("admin_student_passport_photo")
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = student.fullName,
                            style = MaterialTheme.typography.headlineSmall,
                            color = PureWhite
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = NavyElevated
                            ) {
                                Text(
                                    text = student.studentId.ifBlank { "No ID" },
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = GoldBright,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            if (student.studentId.isNotBlank()) {
                                IconButton(onClick = onCopyId, modifier = Modifier.size(48.dp)) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "Copy student ID",
                                        tint = GoldBright,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                StatusPill(status = student.status)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BeltBadge(belt = student.belt)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (student.telegramLinked) InfoContainer else NavyElevated
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Send,
                            contentDescription = null,
                            tint = if (student.telegramLinked) InfoBlue else SlateMuted,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (student.telegramLinked) {
                                if (student.telegramUsername.isNotBlank()) {
                                    "Telegram: @${student.telegramUsername.removePrefix("@")}"
                                } else {
                                    "Telegram Linked"
                                }
                            } else {
                                "Telegram Not Linked"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (student.telegramLinked) InfoBlue else PureWhite.copy(alpha = 0.7f)
                        )
                    }
                }
            }

            if (canEditStudent) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onPickPhoto,
                        enabled = !isUploadingPhoto,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = NavyElevated,
                            contentColor = GoldBright
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("admin_upload_passport_photo_button")
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = when {
                                isUploadingPhoto -> "Uploading…"
                                student.photoUrl.isNotBlank() -> "Change Passport Photo"
                                else -> "Attach Passport Photo"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }

                    if (student.photoUrl.isNotBlank()) {
                        OutlinedButton(
                            onClick = onRemovePhoto,
                            enabled = !isUploadingPhoto,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("admin_remove_passport_photo_button")
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Remove photo", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    // Training & Belt Information Card
    ProfileSectionCard(title = "Training & Membership") {
        ProfileInfoRow(Icons.Default.SportsMartialArts, "Belt Rank", student.belt.ifBlank { "White Belt" })
        ProfileInfoRow(Icons.Default.Groups, "Training Group", student.trainingGroup.ifBlank { "General Academy Group" })
        ProfileInfoRow(Icons.Default.CheckCircle, "Membership Status", student.status.label)
        ProfileInfoRow(Icons.Default.CalendarToday, "Registration Date", student.registrationDate.ifBlank { "Recorded on file" })
        if (student.updatedAt.isNotBlank()) {
            ProfileInfoRow(Icons.Default.CalendarToday, "Last Updated", student.updatedAt)
        }
    }

    // Personal Information Card
    ProfileSectionCard(title = "Personal Information") {
        val displayGender = when (student.gender.trim().uppercase()) {
            "MALE" -> "Male"
            "FEMALE" -> "Female"
            "" -> "Not specified"
            else -> student.gender
        }
        ProfileInfoRow(Icons.Default.Person, "Gender", displayGender)
        ProfileInfoRow(Icons.Default.CalendarToday, "Date of Birth", student.dateOfBirth.ifBlank { "Not specified" })
        student.weightKg?.let { kg ->
            ProfileInfoRow(Icons.Default.SportsMartialArts, "Weight Class", "$kg kg")
        }
    }

    // Contact Information Card
    ProfileSectionCard(title = "Contact & Emergency") {
        ProfileInfoRow(Icons.Default.Phone, "Primary Phone", student.phone.ifBlank { "Not provided" })
        if (student.email.isNotBlank()) {
            ProfileInfoRow(Icons.Default.Email, "Email", student.email)
        }
        ProfileInfoRow(Icons.Default.ContactEmergency, "Emergency Contact", student.emergencyContact.ifBlank { "Not provided" })
        ProfileInfoRow(Icons.Default.Phone, "Emergency Phone", student.emergencyPhone.ifBlank { "Not provided" })
    }

    // Notes Card
    ProfileSectionCard(title = "Instructor Notes") {
        ProfileInfoRow(Icons.Default.Notes, "Notes", student.notes.ifBlank { "No notes recorded." })
    }

    val colors = AcademyTheme.colors
    if (isLoadingRecords || paymentHistory.isNotEmpty()) {
        ProfileSectionCard(title = "Payment History") {
            if (isLoadingRecords && paymentHistory.isEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(color = colors.brandHeading, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    Text("Loading payment records…", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
            } else {
                paymentHistory.take(8).forEach { sub ->
                    val (bg, fg) = when (sub.status) {
                        SubmissionStatus.APPROVED -> colors.successBg to colors.successFg
                        SubmissionStatus.REJECTED -> colors.errorBg to colors.errorFg
                        SubmissionStatus.PENDING -> colors.warningBg to colors.warningFg
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = sub.billingPeriodLabel.ifBlank { "Monthly Fee" },
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary
                            )
                            Text(
                                text = listOfNotNull(
                                    sub.amount?.let { formatCurrency(it, sub.currency) },
                                    sub.bankReference.takeIf { it.isNotBlank() }?.let { "Ref: $it" }
                                ).joinToString(" • ").ifBlank { com.example.core.network.AnnouncementTimeUtils.formatReadableDate(sub.submittedAt) },
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = colors.textSecondary
                            )
                        }
                        Surface(shape = RoundedCornerShape(50), color = bg) {
                            Text(
                                text = sub.status.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = fg,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (canEditStudent) {
        Button(
            onClick = onEdit,
            enabled = !isTogglingStatus,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = NavyDeep,
                contentColor = GoldBright
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("profile_edit_cta")
        ) {
            Icon(Icons.Default.Edit, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Edit Student Details", fontWeight = FontWeight.Bold)
        }
    }

    if (canToggleStatus) {
        val isActive = student.status == StudentStatus.ACTIVE
        val targetStatus = if (isActive) StudentStatus.INACTIVE else StudentStatus.ACTIVE
        OutlinedButton(
            onClick = { onRequestStatusToggle(targetStatus) },
            enabled = !isTogglingStatus,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(
                1.2.dp,
                if (isActive) colors.errorFg.copy(alpha = 0.55f) else colors.successFg.copy(alpha = 0.55f)
            ),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = if (isActive) colors.errorFg else colors.successFg
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("profile_toggle_status_button")
        ) {
            if (isTogglingStatus) {
                CircularProgressIndicator(
                    color = if (isActive) colors.errorFg else colors.successFg,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Updating Status…")
            } else {
                Icon(
                    imageVector = if (isActive) Icons.Default.PauseCircle else Icons.Default.CheckCircle,
                    contentDescription = null
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isActive) "Deactivate Student" else "Activate Student",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

    if (!canEditStudent && !canToggleStatus) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.cardSurface,
            border = BorderStroke(1.dp, colors.divider),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("profile_readonly_notice")
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                Text(
                    text = "Read-only profile view. Only ADMIN accounts can edit or change student membership status.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
        }
    }
}

@Composable
private fun ProfileSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val colors = AcademyTheme.colors
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (colors.isDark) 0.dp else 1.5.dp),
        border = BorderStroke(1.dp, colors.divider)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            HorizontalDivider(color = colors.divider)
            content()
        }
    }
}

@Composable
private fun ProfileInfoRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    val colors = AcademyTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(colors.surfaceSubtle),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = colors.iconTint, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
            Text(text = value, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditStudentForm(
    student: Student,
    draft: StudentEditDraft,
    canToggleStatus: Boolean,
    isSaving: Boolean,
    isUploadingPhoto: Boolean,
    onPickPhoto: () -> Unit,
    onUpdate: ((StudentEditDraft) -> StudentEditDraft) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit
) {
    val colors = AcademyTheme.colors
    var beltExpanded by remember { mutableStateOf(false) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.brandHeading,
        unfocusedBorderColor = colors.divider,
        focusedLabelColor = colors.brandHeading,
        unfocusedLabelColor = colors.textSecondary,
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        cursorColor = colors.brandHeading
    )

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (colors.isDark) 0.dp else 1.5.dp),
        border = BorderStroke(1.dp, colors.divider)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Update Student Record",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                PassportPhotoFrame(
                    fullName = student.fullName,
                    photoUrl = student.photoUrl,
                    width = 66.dp,
                    cornerRadius = 10.dp,
                    isUploading = isUploadingPhoto,
                    showCameraBadge = true,
                    onClick = onPickPhoto
                )
                OutlinedButton(
                    onClick = onPickPhoto,
                    enabled = !isUploadingPhoto,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.divider),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (student.photoUrl.isNotBlank()) "Change Passport Photo" else "Attach Passport Photo")
                }
            }

            OutlinedTextField(
                value = draft.fullName,
                onValueChange = { v -> onUpdate { it.copy(fullName = v) } },
                label = { Text("Full Name") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth().testTag("edit_fullname_input")
            )

            OutlinedTextField(
                value = draft.phone,
                onValueChange = { v -> onUpdate { it.copy(phone = v) } },
                label = { Text("Phone Number") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth().testTag("edit_phone_input")
            )

            OutlinedTextField(
                value = draft.dateOfBirth,
                onValueChange = { v -> onUpdate { it.copy(dateOfBirth = v) } },
                label = { Text("Date of Birth (YYYY-MM-DD)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth().testTag("edit_dob_input")
            )

            // Belt Dropdown
            ExposedDropdownMenuBox(
                expanded = beltExpanded,
                onExpandedChange = { beltExpanded = !beltExpanded }
            ) {
                OutlinedTextField(
                    value = draft.belt,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Current Belt") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = beltExpanded) },
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                        .testTag("edit_belt_dropdown")
                )
                ExposedDropdownMenu(
                    expanded = beltExpanded,
                    onDismissRequest = { beltExpanded = false }
                ) {
                    BeltConstants.belts.forEach { beltOption ->
                        DropdownMenuItem(
                            text = { Text(beltOption) },
                            onClick = {
                                onUpdate { it.copy(belt = beltOption) }
                                beltExpanded = false
                            }
                        )
                    }
                }
            }

            if (canToggleStatus) {
                // Membership Status
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Membership Status", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StudentStatus.entries.forEach { st ->
                            val selected = draft.status == st
                            FilterChip(
                                selected = selected,
                                onClick = { onUpdate { it.copy(status = st) } },
                                label = { Text(st.label, fontWeight = FontWeight.SemiBold) },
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
                                modifier = Modifier.testTag("edit_status_${st.apiValue}")
                            )
                        }
                    }
                }
            }

            // Gender
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Gender", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf("Male", "Female").forEach { g ->
                        val selected = draft.gender.equals(g, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdate { it.copy(gender = g.uppercase()) } },
                            label = { Text(g) },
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
                            modifier = Modifier.testTag("edit_gender_chip_${g.lowercase()}")
                        )
                    }
                }
            }

            OutlinedTextField(
                value = draft.emergencyContact,
                onValueChange = { v -> onUpdate { it.copy(emergencyContact = v) } },
                label = { Text("Emergency Contact") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth().testTag("edit_emergency_contact_input")
            )

            OutlinedTextField(
                value = draft.emergencyPhone,
                onValueChange = { v -> onUpdate { it.copy(emergencyPhone = v) } },
                label = { Text("Emergency Phone") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth().testTag("edit_emergency_phone_input")
            )

            OutlinedTextField(
                value = draft.notes,
                onValueChange = { v -> onUpdate { it.copy(notes = v) } },
                label = { Text("Notes") },
                minLines = 3,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth().testTag("edit_notes_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    enabled = !isSaving,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, colors.divider),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.brandHeading),
                    modifier = Modifier.weight(1f).height(50.dp).testTag("edit_cancel_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Cancel")
                }

                Button(
                    onClick = onSave,
                    enabled = !isSaving,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = GoldBright),
                    modifier = Modifier.weight(1f).height(50.dp).testTag("edit_save_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(color = GoldPrimary, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    } else {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
