package com.example.ui.screens.student

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContactEmergency
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.LocalAcademyText
import com.example.ui.components.AcademyCompactHeader
import com.example.ui.components.AcademyErrorState
import com.example.ui.components.AcademyGoldButton
import com.example.ui.components.AcademyIconButton
import com.example.ui.components.AcademyListSkeleton
import com.example.ui.components.AcademyModalBottomSheet
import com.example.ui.components.AcademyOfflineBanner
import com.example.ui.components.BeltBadge
import com.example.ui.components.BeltConstants
import com.example.ui.components.PassportPhotoFrame
import com.example.ui.components.StatusPill
import com.example.ui.theme.AcademyGoldPrimary
import com.example.ui.theme.AcademyGoldSecondary
import com.example.ui.theme.AcademyNavyBorder
import com.example.ui.theme.AcademyNavyElevated
import com.example.ui.theme.AcademyNavyPrimary
import com.example.ui.theme.AcademyNavySecondary
import com.example.ui.theme.AcademySuccess
import com.example.ui.theme.AcademyTextPrimary
import com.example.ui.theme.AcademyTextSecondary
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PureWhite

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
    val colors = AcademyTheme.colors
    val clipboard = LocalClipboardManager.current
    val portal = state.portalData
    val student = portal?.student
    var showEditSheet by remember { mutableStateOf(false) }
    var idCopied by remember(student?.studentId) { mutableStateOf(false) }

    if (showEditSheet && student != null) {
        var phoneInput by remember(student.studentId, student.phone) { mutableStateOf(student.phone) }
        var emergencyNameInput by remember(student.studentId, student.emergencyContact) { mutableStateOf(student.emergencyContact) }
        var emergencyPhoneInput by remember(student.studentId, student.emergencyPhone) { mutableStateOf(student.emergencyPhone) }

        AcademyModalBottomSheet(
            title = "Edit Contact Details",
            subtitle = "Student ID, Belt Rank, Status, and Joined Date are managed by academy staff.",
            onDismiss = {
                viewModel.clearProfileEditMessages()
                showEditSheet = false
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("student_profile_edit_sheet"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surfaceSubtle,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = AcademyGoldPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Locked fields: ${student.fullName} • ID ${student.studentId} • ${student.belt}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                }

                AnimatedVisibility(visible = !state.profileEditError.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.warningBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("student_profile_edit_error_banner")
                    ) {
                        Text(
                            text = state.profileEditError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.warningFg,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                AnimatedVisibility(visible = !state.profileEditSuccess.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.successBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = state.profileEditSuccess.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.successFg,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                val fieldColors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AcademyGoldPrimary,
                    unfocusedBorderColor = colors.divider,
                    focusedLabelColor = colors.brandHeading,
                    cursorColor = AcademyGoldPrimary
                )

                OutlinedTextField(
                    value = phoneInput,
                    onValueChange = {
                        viewModel.clearProfileEditMessages()
                        phoneInput = it
                    },
                    label = { Text("Phone Number") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(14.dp),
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
                    label = { Text("Emergency Contact Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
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
                    label = { Text("Emergency Phone") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("student_profile_edit_emergency_phone")
                )

                AcademyGoldButton(
                    text = if (state.profileEditIsSubmitting) "Saving…" else "Save Changes",
                    enabled = !state.profileEditIsSubmitting,
                    onClick = {
                        viewModel.submitAuthorizedProfileEdit(
                            phone = phoneInput,
                            emergencyContact = emergencyNameInput,
                            emergencyPhone = emergencyPhoneInput
                        )
                    },
                    modifier = Modifier.testTag("student_profile_edit_save_button")
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.pageBackground)
    ) {
        AcademyCompactHeader(
            eyebrow = "MEMBER ACCOUNT",
            title = text.profileTitle,
            onBack = onBack,
            backTestTag = "student_screen_back",
            actions = {
                if (onOpenAccountSettings != null) {
                    AcademyIconButton(
                        onClick = onOpenAccountSettings,
                        icon = Icons.Default.Settings,
                        contentDescription = text.accountSettings,
                        tint = PureWhite,
                        modifier = Modifier.testTag("student_profile_settings_button")
                    )
                }
                AcademyIconButton(
                    onClick = { viewModel.loadPortal(isRefresh = true) },
                    icon = Icons.Default.Refresh,
                    contentDescription = "Refresh",
                    tint = PureWhite,
                    isLoading = state.isRefreshing
                )
            }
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
                    .widthIn(max = 560.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when {
                    state.isLoading && student == null -> AcademyListSkeleton(itemCount = 4)
                    state.errorMessage != null && student == null -> {
                        AcademyErrorState(
                            message = state.errorMessage.orEmpty(),
                            onRetry = { viewModel.loadPortal(isRefresh = true) }
                        )
                    }
                    student != null -> {
                        if (!state.errorMessage.isNullOrBlank()) {
                            AcademyOfflineBanner(
                                subtitle = state.errorMessage,
                                onRetry = { viewModel.loadPortal(isRefresh = true) }
                            )
                        }

                        val beltIdx = BeltConstants.belts.indexOfFirst {
                            it.equals(student.belt, ignoreCase = true) ||
                                student.belt.lowercase().contains(it.substringBefore(" ").lowercase())
                        }.coerceAtLeast(0)
                        val totalBelts = BeltConstants.belts.size.coerceAtLeast(1)
                        val resolvedCoach = student.assignedCoach.takeIf { it.isNotBlank() }
                            ?: portal.trainingSchedule.firstOrNull { it.coach.isNotBlank() }?.coach
                            ?: "Assigned at Dojang"
                        val currentPhotoUrl = portal.profilePhotoUrl.ifBlank { student.photoUrl }

                        // 1. Digital Academy Member ID Card (read-only passport photo)
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            border = BorderStroke(
                                1.dp,
                                if (colors.isDark) AcademyNavyBorder else AcademyNavySecondary.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("student_my_profile_card")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(AcademyNavySecondary, AcademyNavyElevated.copy(alpha = 0.94f)),
                                            start = Offset(0f, 0f),
                                            end = Offset(900f, 700f)
                                        )
                                    )
                                    .drawBehind {
                                        drawCircle(
                                            color = AcademyGoldPrimary.copy(alpha = 0.12f),
                                            radius = size.maxDimension * 0.55f,
                                            center = Offset(size.width * 0.92f, size.height * 0.08f)
                                        )
                                    }
                                    .padding(18.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        PassportPhotoFrame(
                                            fullName = student.fullName,
                                            photoUrl = currentPhotoUrl,
                                            width = 80.dp,
                                            cornerRadius = 14.dp,
                                            borderColor = AcademyGoldPrimary.copy(alpha = 0.55f),
                                            modifier = Modifier.testTag("student_profile_passport_photo")
                                        )

                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Text(
                                                    text = student.fullName,
                                                    style = MaterialTheme.typography.titleLarge.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        letterSpacing = (-0.2).sp
                                                    ),
                                                    color = AcademyTextPrimary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                StatusPill(status = student.status)
                                            }

                                            val cleanId = student.studentId.ifBlank { "" }
                                            if (cleanId.isNotBlank()) {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = PureWhite.copy(alpha = 0.09f),
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .clickable {
                                                            clipboard.setText(AnnotatedString(cleanId))
                                                            idCopied = true
                                                        }
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Text(
                                                            text = "ID $cleanId",
                                                            style = MaterialTheme.typography.labelMedium.copy(
                                                                fontFamily = JetBrainsMonoFontFamily,
                                                                fontWeight = FontWeight.SemiBold
                                                            ),
                                                            color = AcademyGoldSecondary
                                                        )
                                                        Icon(
                                                            imageVector = if (idCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                                                            contentDescription = "Copy student ID",
                                                            tint = if (idCopied) AcademySuccess else AcademyGoldSecondary,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            BeltBadge(belt = student.belt.ifBlank { "White Belt" })
                                        }
                                    }

                                    // Subtle translucent summary strip
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(PureWhite.copy(alpha = 0.06f))
                                            .padding(vertical = 11.dp, horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        HeroStatColumn(
                                            label = "Rank",
                                            value = "${beltIdx + 1} / $totalBelts",
                                            modifier = Modifier.weight(0.9f)
                                        )
                                        HeroStatDivider()
                                        HeroStatColumn(
                                            label = "Group",
                                            value = student.trainingGroup.ifBlank { "General" },
                                            modifier = Modifier.weight(1.2f)
                                        )
                                        HeroStatDivider()
                                        HeroStatColumn(
                                            label = "Telegram",
                                            value = if (student.telegramLinked) "Linked" else "Unlinked",
                                            valueColor = if (student.telegramLinked) AcademySuccess else AcademyTextSecondary,
                                            modifier = Modifier.weight(0.95f)
                                        )
                                    }

                                    Button(
                                        onClick = {
                                            viewModel.clearProfileEditMessages()
                                            showEditSheet = true
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = AcademyGoldPrimary,
                                            contentColor = AcademyNavyPrimary
                                        ),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("student_profile_edit_button")
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "Edit Contact Details",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                }
                            }
                        }

                        // 2. Clean inset-grouped Account & Personal Details
                        ProfileInfoGroupCard(title = "PERSONAL DETAILS") {
                            FintechInfoRow(Icons.Default.School, "Coach", resolvedCoach)
                            InfoRowDivider()
                            FintechInfoRow(Icons.Default.Groups, "Group", student.trainingGroup.ifBlank { "General" })
                            InfoRowDivider()
                            FintechInfoRow(Icons.Default.CalendarToday, "Birth Date", student.dateOfBirth.ifBlank { "—" }, isMono = student.dateOfBirth.isNotBlank())
                            InfoRowDivider()
                            FintechInfoRow(Icons.Default.CalendarToday, "Joined", student.registrationDate.ifBlank { "—" }, isMono = student.registrationDate.isNotBlank())
                            InfoRowDivider()
                            FintechInfoRow(Icons.Default.Person, "Gender", student.gender.ifBlank { "—" })
                            if (student.weightKg != null && student.weightKg > 0.0) {
                                InfoRowDivider()
                                FintechInfoRow(Icons.Default.MonitorWeight, "Weight", "${student.weightKg} kg", isMono = true)
                            }
                        }

                        // 3. Clean inset-grouped Contact & Safety Details
                        ProfileInfoGroupCard(title = "CONTACT & EMERGENCY") {
                            FintechInfoRow(Icons.Default.Phone, "Phone", student.phone.ifBlank { "—" }, isMono = true)
                            InfoRowDivider()
                            FintechInfoRow(Icons.Default.Email, "Email", student.email.ifBlank { "—" })
                            InfoRowDivider()
                            FintechInfoRow(
                                icon = Icons.AutoMirrored.Filled.Send,
                                label = "Telegram",
                                value = if (student.telegramLinked) {
                                    student.telegramUsername.takeIf { it.isNotBlank() }?.let { "@$it" } ?: "Linked"
                                } else {
                                    "Not linked"
                                }
                            )
                            if (student.parentContact.isNotBlank() || student.parentPhone.isNotBlank()) {
                                InfoRowDivider()
                                val parentText = listOf(student.parentContact, student.parentPhone)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" • ")
                                FintechInfoRow(Icons.Default.FamilyRestroom, "Parent / Guardian", parentText)
                            }
                            InfoRowDivider()
                            FintechInfoRow(Icons.Default.ContactEmergency, "Emergency", student.emergencyContact.ifBlank { "—" })
                            InfoRowDivider()
                            FintechInfoRow(Icons.Default.Phone, "Emergency Phone", student.emergencyPhone.ifBlank { "—" }, isMono = true)
                            if (student.notes.isNotBlank()) {
                                InfoRowDivider()
                                FintechInfoRow(Icons.AutoMirrored.Filled.Notes, "Notes", student.notes)
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroStatDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(26.dp)
            .background(PureWhite.copy(alpha = 0.14f))
    )
}

@Composable
private fun HeroStatColumn(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = AcademyTextPrimary
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = AcademyTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ProfileInfoGroupCard(
    title: String,
    content: @Composable () -> Unit
) {
    val colors = AcademyTheme.colors
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            ),
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            border = BorderStroke(1.dp, colors.divider.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun InfoRowDivider() {
    HorizontalDivider(
        color = AcademyTheme.colors.divider.copy(alpha = 0.55f),
        thickness = 0.7.dp,
        modifier = Modifier.padding(start = 44.dp)
    )
}

@Composable
private fun FintechInfoRow(
    icon: ImageVector,
    label: String,
    value: String,
    isMono: Boolean = false
) {
    val colors = AcademyTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(colors.surfaceSubtle),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.brandHeading,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            modifier = Modifier.weight(0.9f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = if (isMono) {
                MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Medium
                )
            } else {
                MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
            },
            color = colors.textPrimary,
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1.3f)
        )
    }
}
