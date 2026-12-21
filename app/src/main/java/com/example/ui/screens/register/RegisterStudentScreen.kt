package com.example.ui.screens.register

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContactEmergency
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.AcademyCompactHeader
import com.example.ui.components.AcademySectionHeader
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.PureWhite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterStudentScreen(
    viewModel: RegisterStudentViewModel,
    onStudentRegisteredNavigateProfile: (String) -> Unit,
    onOpenBulkImport: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = AcademyTheme.colors
    var showDatePicker by remember { mutableStateOf(false) }
    val clipboardManager = LocalClipboardManager.current
    var copiedId by remember { mutableStateOf(false) }
    val formScrollState = rememberScrollState()

    LaunchedEffect(state.errorMessage) {
        if (!state.errorMessage.isNullOrBlank()) {
            formScrollState.animateScrollTo(0)
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                                timeZone = TimeZone.getTimeZone("UTC")
                            }
                            viewModel.onDateOfBirthChange(fmt.format(Date(millis)))
                        }
                        showDatePicker = false
                    }
                ) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.pageBackground)
    ) {
        AcademyCompactHeader(
            eyebrow = "NEW ENROLLMENT",
            title = "Register Student"
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(formScrollState)
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val registered = state.registeredStudent
            if (!state.canRegisterStudents) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .testTag("register_restricted_card"),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
                    border = BorderStroke(1.dp, colors.divider),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (colors.isDark) 0.dp else 1.5.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Access restricted",
                            tint = colors.iconTint,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "Registration Restricted",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Your current role does not have permission to register new students. Contact an ADMIN account if enrollment access is needed.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else if (registered != null) {
                // Success Confirmation Screen with Generated Student ID
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .testTag("registration_success_card"),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
                    border = BorderStroke(1.5.dp, GoldPrimary)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(colors.successBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Registration complete",
                                tint = colors.successFg,
                                modifier = Modifier.size(36.dp)
                            )
                        }

                        Text(
                            text = "Student Registered!",
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "${registered.fullName} has been enrolled at Biruk Taekwondo Academy.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center
                        )

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = NavyDeep,
                            border = BorderStroke(1.dp, GoldPrimary)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column {
                                    Text(
                                        text = "GENERATED STUDENT ID",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldBright
                                    )
                                    Text(
                                        text = registered.studentId.ifBlank { "Assigned" },
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = PureWhite,
                                        modifier = Modifier.testTag("generated_student_id")
                                    )
                                }
                                if (registered.studentId.isNotBlank()) {
                                    IconButton(
                                        onClick = {
                                            clipboardManager.setText(AnnotatedString(registered.studentId))
                                            copiedId = true
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = "Copy student ID",
                                            tint = GoldPrimary
                                        )
                                    }
                                }
                            }
                        }

                        if (copiedId) {
                            Text(
                                text = "Student ID copied to clipboard",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.successFg
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    copiedId = false
                                    viewModel.resetForAnother()
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, colors.divider),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.brandHeading),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("register_another_button")
                            ) {
                                Text("Register Another")
                            }

                            if (registered.studentId.isNotBlank()) {
                                Button(
                                    onClick = { onStudentRegisteredNavigateProfile(registered.studentId) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = NavyDeep,
                                        contentColor = GoldBright
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("view_registered_profile_button")
                                ) {
                                    Text("View Profile", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            } else {
                // Bulk Import Shortcut Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .padding(bottom = 14.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (colors.isDark) 0.dp else 1.5.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = null, tint = colors.iconTint)
                            Column {
                                Text(
                                    text = "Batch Registration",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "Import multiple students from .xlsx or .csv",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onOpenBulkImport,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, colors.divider),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.brandHeading),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("register_open_bulk_import_button")
                        ) {
                            Text("Bulk Import")
                        }
                    }
                }

                // Registration Form Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
                    border = BorderStroke(1.dp, colors.divider),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (colors.isDark) 0.dp else 1.5.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        AnimatedVisibility(visible = !state.errorMessage.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.errorBg,
                                border = BorderStroke(1.dp, colors.errorFg.copy(alpha = 0.3f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("register_error_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = colors.errorFg)
                                    Text(
                                        text = state.errorMessage.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.errorFg
                                    )
                                }
                            }
                        }

                        AcademySectionHeader(title = "Student Details")

                        RegisterTextField(
                            value = state.fullName,
                            onValueChange = viewModel::onFullNameChange,
                            label = "Full Name *",
                            placeholder = "e.g. Abebe Kebede",
                            leadingIcon = Icons.Default.Person,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            tag = "register_fullname_input"
                        )

                        RegisterTextField(
                            value = state.phone,
                            onValueChange = viewModel::onPhoneChange,
                            label = "Phone Number *",
                            placeholder = "e.g. +251 911 000 000",
                            leadingIcon = Icons.Default.Phone,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            tag = "register_phone_input"
                        )

                        OutlinedTextField(
                            value = state.dateOfBirth,
                            onValueChange = viewModel::onDateOfBirthChange,
                            label = { Text("Date of Birth (YYYY-MM-DD) *") },
                            placeholder = { Text("2008-05-14") },
                            leadingIcon = {
                                Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = colors.iconTint)
                            },
                            trailingIcon = {
                                IconButton(onClick = { showDatePicker = true }) {
                                    Icon(
                                        imageVector = Icons.Default.CalendarMonth,
                                        contentDescription = "Pick date of birth",
                                        tint = GoldPrimary
                                    )
                                }
                            },
                            singleLine = true,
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
                                .testTag("register_dob_input")
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Gender *",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textPrimary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                listOf("Male", "Female").forEach { option ->
                                    val selected = state.gender.equals(option, ignoreCase = true)
                                    FilterChip(
                                        selected = selected,
                                        onClick = { viewModel.onGenderChange(option.uppercase()) },
                                        label = { Text(option, fontWeight = FontWeight.SemiBold) },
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
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("gender_chip_${option.lowercase()}")
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(4.dp))
                        AcademySectionHeader(title = "Emergency Contact")

                        RegisterTextField(
                            value = state.emergencyContact,
                            onValueChange = viewModel::onEmergencyContactChange,
                            label = "Emergency Contact Name *",
                            placeholder = "Parent or guardian full name",
                            leadingIcon = Icons.Default.ContactEmergency,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            tag = "register_emergency_name_input"
                        )

                        RegisterTextField(
                            value = state.emergencyPhone,
                            onValueChange = viewModel::onEmergencyPhoneChange,
                            label = "Emergency Phone *",
                            placeholder = "+251 912 000 000",
                            leadingIcon = Icons.Default.Phone,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            tag = "register_emergency_phone_input"
                        )

                        RegisterTextField(
                            value = state.weightKgInput,
                            onValueChange = viewModel::onWeightKgChange,
                            label = "Weight in kg (Optional)",
                            placeholder = "e.g. 64.5",
                            leadingIcon = Icons.Default.FitnessCenter,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            tag = "register_weight_input"
                        )

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.goldChipBg,
                            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Permanent 6-digit Student IDs are issued sequentially upon registration and are never reused if a student becomes inactive or terminated.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.goldChipFg,
                                modifier = Modifier.padding(12.dp)
                            )
                        }

                        OutlinedTextField(
                            value = state.notes,
                            onValueChange = viewModel::onNotesChange,
                            label = { Text("Notes (Optional)") },
                            placeholder = { Text("Medical considerations, prior martial arts experience, uniform size…") },
                            leadingIcon = {
                                Icon(Icons.Default.Notes, contentDescription = null, tint = colors.iconTint)
                            },
                            minLines = 3,
                            maxLines = 5,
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
                                .testTag("register_notes_input")
                        )

                        Spacer(Modifier.height(4.dp))

                        Button(
                            onClick = viewModel::submit,
                            enabled = !state.isSubmitting,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NavyDeep,
                                contentColor = GoldBright
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("register_submit_button")
                        ) {
                            if (state.isSubmitting) {
                                CircularProgressIndicator(
                                    color = GoldPrimary,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text("Registering Student…", color = PureWhite)
                            } else {
                                Icon(Icons.Default.PersonAdd, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Complete Registration",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun RegisterTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    tag: String
) {
    val colors = AcademyTheme.colors
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        leadingIcon = { Icon(leadingIcon, contentDescription = null, tint = colors.iconTint) },
        singleLine = true,
        keyboardOptions = keyboardOptions,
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
            .testTag(tag)
    )
}
