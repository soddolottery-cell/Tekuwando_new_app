package com.example.ui.screens.student

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.LocalAcademyText
import com.example.ui.components.AcademyErrorState
import com.example.ui.components.AcademyListSkeleton
import com.example.ui.components.AcademyModalBottomSheet
import com.example.ui.components.AcademyOfflineBanner
import com.example.ui.components.BeltConstants
import java.util.Locale

private const val ACADEMY_TELEGRAM_BOT_URL = "https://t.me/BirukTaekwondoAcademyBot"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentProfileViewScreen(
    viewModel: StudentPortalViewModel,
    onBack: (() -> Unit)? = null,
    onOpenPaymentHistory: (() -> Unit)? = null,
    onOpenExamResults: (() -> Unit)? = null,
    onOpenBeltProgress: (() -> Unit)? = null,
    onOpenAttendance: (() -> Unit)? = null,
    onOpenAchievements: (() -> Unit)? = null,
    onOpenAccountSettings: (() -> Unit)? = null,
    onOpenChangePassword: (() -> Unit)? = null
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val text = LocalAcademyText.current
    val colors = rememberDojoProfileColors()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scrollState = rememberScrollState()

    val portal = state.portalData
    val student = portal?.student
    val currentBelt = student?.belt?.takeIf { it.isNotBlank() } ?: "White Belt"
    val beltAccent = remember(currentBelt, colors.isDark) {
        resolveDojoBeltAccent(currentBelt, colors.isDark)
    }

    var showEditSheet by remember { mutableStateOf(false) }
    var showCoachRequestDialog by remember { mutableStateOf(false) }
    var idCopied by remember(student?.studentId) { mutableStateOf(false) }

    val isHeaderCollapsed by remember {
        derivedStateOf { scrollState.value > 110 }
    }

    fun openTelegramBot() {
        val opened = runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(ACADEMY_TELEGRAM_BOT_URL))
            context.startActivity(intent)
        }.isSuccess
        if (!opened) {
            Toast.makeText(context, "Unable to open Telegram right now", Toast.LENGTH_SHORT).show()
        }
    }

    fun dialPhone(phone: String) {
        val digits = phone.trim()
        if (digits.isBlank()) return
        runCatching {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$digits"))
            context.startActivity(intent)
        }.onFailure {
            Toast.makeText(context, "No phone app available", Toast.LENGTH_SHORT).show()
        }
    }

    fun copyWithToast(value: String, toastMessage: String) {
        clipboard.setText(AnnotatedString(value))
        Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
    }

    // Request a coach dialog (no dead-end link)
    if (showCoachRequestDialog) {
        AlertDialog(
            onDismissRequest = { showCoachRequestDialog = false },
            shape = RoundedCornerShape(DojoProfileSpacing.sheetRadius),
            containerColor = colors.surface,
            titleContentColor = colors.inkPrimary,
            textContentColor = colors.inkSecondary,
            title = {
                Text(
                    text = "Request a coach",
                    style = DojoProfileType.title
                )
            },
            text = {
                Text(
                    text = "Coach assignments are managed by the dojang staff. Message Biruk Taekwondo Academy on Telegram or speak with the front desk at your next session.",
                    style = DojoProfileType.body
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCoachRequestDialog = false
                        openTelegramBot()
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        text = "Open Telegram",
                        style = DojoProfileType.body.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.linkTint
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showCoachRequestDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        text = "Close",
                        style = DojoProfileType.body,
                        color = colors.inkMuted
                    )
                }
            }
        )
    }

    // Authorized Contact Details bottom sheet
    if (showEditSheet && student != null) {
        var phoneInput by remember(student.studentId, student.phone) { mutableStateOf(student.phone) }
        var emergencyNameInput by remember(student.studentId, student.emergencyContact) { mutableStateOf(student.emergencyContact) }
        var emergencyPhoneInput by remember(student.studentId, student.emergencyPhone) { mutableStateOf(student.emergencyPhone) }

        AcademyModalBottomSheet(
            title = "Edit Contact Details",
            subtitle = "Member ID, belt rank, status, and join date are managed by academy staff.",
            onDismiss = {
                viewModel.clearProfileEditMessages()
                showEditSheet = false
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("student_profile_edit_sheet"),
                verticalArrangement = Arrangement.spacedBy(DojoProfileSpacing.md)
            ) {
                Surface(
                    shape = RoundedCornerShape(DojoProfileSpacing.controlRadius),
                    color = colors.headerSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(DojoProfileSpacing.md),
                        horizontalArrangement = Arrangement.spacedBy(DojoProfileSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = colors.goldHighlight,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Locked fields: ${student.fullName} • ID ${student.studentId} • ${student.belt}",
                            style = DojoProfileType.caption,
                            color = colors.inkSecondary
                        )
                    }
                }

                AnimatedVisibility(visible = !state.profileEditError.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(DojoProfileSpacing.controlRadius),
                        color = colors.warningBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("student_profile_edit_error_banner")
                    ) {
                        Text(
                            text = state.profileEditError.orEmpty(),
                            style = DojoProfileType.body,
                            color = colors.warningText,
                            modifier = Modifier.padding(DojoProfileSpacing.md)
                        )
                    }
                }

                AnimatedVisibility(visible = !state.profileEditSuccess.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(DojoProfileSpacing.controlRadius),
                        color = colors.headerSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = state.profileEditSuccess.orEmpty(),
                            style = DojoProfileType.body.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.activeDot,
                            modifier = Modifier.padding(DojoProfileSpacing.md)
                        )
                    }
                }

                val fieldColors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.inkPrimary,
                    unfocusedBorderColor = colors.hairline,
                    focusedLabelColor = colors.inkPrimary,
                    unfocusedLabelColor = colors.inkMuted,
                    cursorColor = colors.inkPrimary,
                    focusedTextColor = colors.inkPrimary,
                    unfocusedTextColor = colors.inkPrimary
                )

                OutlinedTextField(
                    value = phoneInput,
                    onValueChange = {
                        viewModel.clearProfileEditMessages()
                        phoneInput = it
                    },
                    label = { Text("Phone number", style = DojoProfileType.body) },
                    textStyle = DojoProfileType.value,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(DojoProfileSpacing.controlRadius),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("student_profile_edit_phone")
                )

                OutlinedTextField(
                    value = emergencyNameInput,
                    onValueChange = {
                        viewModel.clearProfileEditMessages()
                        emergencyNameInput = it
                    },
                    label = { Text("Emergency contact name", style = DojoProfileType.body) },
                    textStyle = DojoProfileType.value,
                    singleLine = true,
                    shape = RoundedCornerShape(DojoProfileSpacing.controlRadius),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("student_profile_edit_emergency_name")
                )

                OutlinedTextField(
                    value = emergencyPhoneInput,
                    onValueChange = {
                        viewModel.clearProfileEditMessages()
                        emergencyPhoneInput = it
                    },
                    label = { Text("Emergency phone", style = DojoProfileType.body) },
                    textStyle = DojoProfileType.value,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(DojoProfileSpacing.controlRadius),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("student_profile_edit_emergency_phone")
                )

                Button(
                    onClick = {
                        viewModel.submitAuthorizedProfileEdit(
                            phone = phoneInput,
                            emergencyContact = emergencyNameInput,
                            emergencyPhone = emergencyPhoneInput
                        )
                    },
                    enabled = !state.profileEditIsSubmitting,
                    shape = RoundedCornerShape(DojoProfileSpacing.controlRadius),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.inkPrimary,
                        contentColor = colors.buttonInk
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("student_profile_edit_save_button")
                ) {
                    Text(
                        text = if (state.profileEditIsSubmitting) "Saving…" else "Save changes",
                        style = DojoProfileType.value.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Collapsing Top Bar: single Settings icon (pull-to-refresh replaces refresh icon)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.headerSurface)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(horizontal = DojoProfileSpacing.sm, vertical = DojoProfileSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DojoProfileSpacing.xs)
            ) {
                if (onBack != null) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("student_screen_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = colors.inkPrimary
                        )
                    }
                } else {
                    Spacer(Modifier.size(DojoProfileSpacing.md))
                }

                Box(modifier = Modifier.weight(1f)) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !isHeaderCollapsed || student == null,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Text(
                            text = text.profileTitle,
                            style = DojoProfileType.title,
                            color = colors.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    androidx.compose.animation.AnimatedVisibility(
                        visible = isHeaderCollapsed && student != null,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        if (student != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(DojoProfileSpacing.sm)
                            ) {
                                DojoMemberAvatar(
                                    fullName = student.fullName,
                                    photoUrl = portal.profilePhotoUrl.ifBlank { student.photoUrl },
                                    ringColor = beltAccent.ringColor,
                                    surfaceColor = colors.surface,
                                    initialsColor = colors.inkPrimary,
                                    size = 32.dp,
                                    ringWidth = 1.5.dp
                                )
                                Text(
                                    text = student.fullName,
                                    style = DojoProfileType.value.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (onOpenAccountSettings != null) {
                    IconButton(
                        onClick = onOpenAccountSettings,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("student_profile_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = text.accountSettings,
                            tint = colors.inkPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            HorizontalDivider(
                thickness = if (isHeaderCollapsed) 1.dp else 0.dp,
                color = if (isHeaderCollapsed) colors.hairline else Color.Transparent
            )
        }

        // Scrollable content with native Pull-to-Refresh
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.loadPortal(isRefresh = true) },
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
                    .verticalScroll(scrollState),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when {
                    state.isLoading && student == null -> {
                        Box(modifier = Modifier.padding(DojoProfileSpacing.lg)) {
                            AcademyListSkeleton(itemCount = 4)
                        }
                    }

                    state.errorMessage != null && student == null -> {
                        Box(modifier = Modifier.padding(DojoProfileSpacing.lg)) {
                            AcademyErrorState(
                                message = state.errorMessage.orEmpty(),
                                onRetry = { viewModel.loadPortal(isRefresh = true) }
                            )
                        }
                    }

                    student != null -> {
                        if (!state.errorMessage.isNullOrBlank()) {
                            Box(modifier = Modifier.padding(DojoProfileSpacing.lg)) {
                                AcademyOfflineBanner(
                                    subtitle = state.errorMessage,
                                    onRetry = { viewModel.loadPortal(isRefresh = true) }
                                )
                            }
                        }

                        val beltIdx = BeltConstants.belts.indexOfFirst {
                            it.equals(student.belt, ignoreCase = true) ||
                                student.belt.lowercase(Locale.US).contains(it.substringBefore(" ").lowercase(Locale.US))
                        }.coerceAtLeast(0)
                        val totalBelts = BeltConstants.belts.size.coerceAtLeast(1)
                        val nextBelt = BeltConstants.belts.getOrNull(beltIdx + 1)

                        val resolvedCoach = student.assignedCoach.takeIf { it.isNotBlank() }
                            ?: portal.trainingSchedule.firstOrNull { it.coach.isNotBlank() }?.coach
                        val joinedInfo = remember(student.registrationDate) {
                            formatJoinedDateValidated(student.registrationDate)
                        }
                        val (birthDateLabel, birthAge) = remember(student.dateOfBirth) {
                            formatBirthDateWithAge(student.dateOfBirth)
                        }
                        val currentPhotoUrl = portal.profilePhotoUrl.ifBlank { student.photoUrl }

                        // 1. Full-bleed warm identity header (subtle seigaiha pattern, no navy card)
                        ProfileHeader(
                            fullName = student.fullName,
                            studentId = student.studentId,
                            photoUrl = currentPhotoUrl,
                            status = student.status,
                            beltAccent = beltAccent,
                            colors = colors,
                            idCopied = idCopied,
                            onCopyId = {
                                copyWithToast(student.studentId, "ID copied")
                                idCopied = true
                            }
                        )

                        // 2. Belt as the calm hero element (horizontal 12-segment strip)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colors.headerSurface)
                                .padding(horizontal = DojoProfileSpacing.xl)
                                .padding(bottom = DojoProfileSpacing.sm)
                        ) {
                            HorizontalDivider(
                                thickness = 0.75.dp,
                                color = colors.hairline
                            )
                            BeltProgress(
                                currentBelt = currentBelt,
                                rankIndex = beltIdx,
                                totalRanks = totalBelts,
                                nextBelt = nextBelt,
                                beltAccent = beltAccent,
                                colors = colors,
                                onOpenBeltProgress = onOpenBeltProgress,
                                modifier = Modifier.padding(top = DojoProfileSpacing.xs)
                            )
                        }

                        HorizontalDivider(thickness = 1.dp, color = colors.hairline)

                        // 3. Training section
                        SectionHeader(title = "Training", colors = colors)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colors.surface)
                        ) {
                            HorizontalDivider(thickness = 0.75.dp, color = colors.hairline)
                            if (!resolvedCoach.isNullOrBlank()) {
                                InfoRow(
                                    label = "Coach",
                                    value = resolvedCoach,
                                    colors = colors
                                )
                            } else {
                                EmptyStateRow(
                                    label = "Coach",
                                    message = "No coach assigned yet",
                                    actionLabel = "Request a coach",
                                    colors = colors,
                                    onAction = { showCoachRequestDialog = true }
                                )
                            }
                            InfoRow(
                                label = "Group",
                                value = student.trainingGroup.ifBlank { "General" },
                                colors = colors
                            )
                            InfoRow(
                                label = "Joined",
                                value = joinedInfo.display,
                                supportingText = joinedInfo.note,
                                valueColor = if (joinedInfo.isFlagged) colors.warningText else colors.inkPrimary,
                                colors = colors,
                                showDivider = student.weightKg != null && student.weightKg > 0.0
                            )
                            if (student.weightKg != null && student.weightKg > 0.0) {
                                InfoRow(
                                    label = "Weight",
                                    value = "${student.weightKg} kg",
                                    colors = colors,
                                    showDivider = false
                                )
                            }
                            HorizontalDivider(thickness = 0.75.dp, color = colors.hairline)
                        }

                        // 4. Personal section
                        SectionHeader(title = "Personal", colors = colors)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colors.surface)
                        ) {
                            HorizontalDivider(thickness = 0.75.dp, color = colors.hairline)
                            InfoRow(
                                label = "Birth date",
                                value = birthDateLabel,
                                supportingText = birthAge,
                                colors = colors
                            )
                            InfoRow(
                                label = "Gender",
                                value = formatDojoGender(student.gender),
                                colors = colors,
                                showDivider = false
                            )
                            HorizontalDivider(thickness = 0.75.dp, color = colors.hairline)
                        }

                        // 5. Contact & Emergency section (compact Edit text button in section header)
                        SectionHeader(
                            title = "Contact & emergency",
                            colors = colors,
                            actionLabel = "Edit",
                            actionTestTag = "student_profile_edit_button",
                            onAction = {
                                viewModel.clearProfileEditMessages()
                                showEditSheet = true
                            }
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colors.surface)
                        ) {
                            HorizontalDivider(thickness = 0.75.dp, color = colors.hairline)
                            val phoneVal = student.phone.trim()
                            InfoRow(
                                label = "Phone",
                                value = phoneVal.ifBlank { "Not provided" },
                                trailingActionIcon = if (phoneVal.isNotBlank()) dialIcon() else null,
                                trailingActionDesc = if (phoneVal.isNotBlank()) "Call $phoneVal" else null,
                                onClick = if (phoneVal.isNotBlank()) ({ dialPhone(phoneVal) }) else null,
                                onLongClick = if (phoneVal.isNotBlank()) ({ copyWithToast(phoneVal, "Phone copied") }) else null,
                                colors = colors
                            )
                            if (student.email.isNotBlank()) {
                                InfoRow(
                                    label = "Email",
                                    value = student.email.trim(),
                                    colors = colors
                                )
                            }
                            if (student.parentContact.isNotBlank() || student.parentPhone.isNotBlank()) {
                                val parentText = listOf(student.parentContact, student.parentPhone)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" • ")
                                InfoRow(
                                    label = "Parent or guardian",
                                    value = parentText,
                                    colors = colors
                                )
                            }
                            val hasEmergency = student.emergencyContact.isNotBlank()
                            val hasEmergencyPhone = student.emergencyPhone.isNotBlank()
                            if (hasEmergency) {
                                InfoRow(
                                    label = "Emergency contact",
                                    value = student.emergencyContact.trim(),
                                    colors = colors,
                                    showDivider = hasEmergencyPhone || student.notes.isNotBlank()
                                )
                            } else {
                                EmptyStateRow(
                                    label = "Emergency contact",
                                    message = "Add an emergency contact",
                                    actionLabel = "Add",
                                    isWarning = true,
                                    colors = colors,
                                    onAction = {
                                        viewModel.clearProfileEditMessages()
                                        showEditSheet = true
                                    },
                                    showDivider = hasEmergencyPhone || student.notes.isNotBlank()
                                )
                            }
                            if (hasEmergencyPhone) {
                                val ePhone = student.emergencyPhone.trim()
                                InfoRow(
                                    label = "Emergency phone",
                                    value = ePhone,
                                    trailingActionIcon = dialIcon(),
                                    trailingActionDesc = "Call emergency contact",
                                    onClick = { dialPhone(ePhone) },
                                    onLongClick = { copyWithToast(ePhone, "Phone copied") },
                                    colors = colors,
                                    showDivider = student.notes.isNotBlank()
                                )
                            }
                            if (student.notes.isNotBlank()) {
                                InfoRow(
                                    label = "Notes",
                                    value = student.notes.trim(),
                                    colors = colors,
                                    showDivider = false
                                )
                            }
                            HorizontalDivider(thickness = 0.75.dp, color = colors.hairline)
                        }

                        // 6. Connections section (Telegram as real actionable row, never fake stat)
                        SectionHeader(title = "Connections", colors = colors)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colors.surface)
                        ) {
                            HorizontalDivider(thickness = 0.75.dp, color = colors.hairline)
                            TelegramConnectionRow(
                                linked = student.telegramLinked,
                                username = student.telegramUsername,
                                colors = colors,
                                onLinkTelegram = { openTelegramBot() }
                            )
                            HorizontalDivider(thickness = 0.75.dp, color = colors.hairline)
                        }

                        Spacer(Modifier.height(DojoProfileSpacing.xxl))
                    }
                }
            }
        }
    }
}

private fun formatDojoGender(raw: String): String {
    val clean = raw.trim()
    if (clean.isBlank()) return "Not specified"
    return clean.lowercase(Locale.US).replaceFirstChar { it.titlecase(Locale.US) }
}
