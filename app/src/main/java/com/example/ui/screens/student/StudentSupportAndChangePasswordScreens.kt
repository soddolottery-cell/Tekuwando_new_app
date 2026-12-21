package com.example.ui.screens.student

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalAcademyText
import com.example.core.network.ApiResult
import com.example.core.network.PasswordRecoveryRequest
import com.example.data.AcademyRepository
import com.example.ui.components.AcademyFormTextField
import com.example.ui.components.AcademyPrimaryNavyButton
import com.example.ui.components.SuccessBanner
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.NavyDeep
import kotlinx.coroutines.launch

enum class AccountInfoSheetType {
    HELP_CENTRE,
    PRIVACY_POLICY,
    TERMS_CONDITIONS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountSupportModalSheet(
    sheetType: AccountInfoSheetType,
    onDismiss: () -> Unit
) {
    val colors = AcademyTheme.colors
    val text = LocalAcademyText.current
    val context = LocalContext.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.cardSurface,
        modifier = Modifier.testTag("student_account_info_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val (icon, title) = when (sheetType) {
                AccountInfoSheetType.HELP_CENTRE -> Icons.Default.SupportAgent to text.helpCentre
                AccountInfoSheetType.PRIVACY_POLICY -> Icons.Default.PrivacyTip to text.privacyPolicy
                AccountInfoSheetType.TERMS_CONDITIONS -> Icons.Default.Gavel to text.termsConditions
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(shape = RoundedCornerShape(10.dp), color = colors.goldChipBg) {
                    Icon(icon, contentDescription = title, tint = colors.goldChipFg, modifier = Modifier.padding(8.dp).size(20.dp))
                }
                Text(title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
            }

            HorizontalDivider(color = colors.divider)

            when (sheetType) {
                AccountInfoSheetType.HELP_CENTRE -> {
                    Text(
                        text = "Need assistance with your student ID, belt progression record, training timetable, or fee verification?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary
                    )
                    Surface(shape = RoundedCornerShape(14.dp), color = colors.surfaceSubtle, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Official Support Channels", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.brandHeading)
                            Text("• Telegram Academy Bot: @BirukTaekwondoAcademyBot", style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                            Text("• Dojang Desk: Speak directly with the Registration Officer or Administration before/after class.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            Text("• Receipts: Always keep your bank/Telebirr reference number for verification.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/BirukTaekwondoAcademyBot"))
                            runCatching { context.startActivity(intent) }
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, GoldPrimary),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Open @BirukTaekwondoAcademyBot", fontWeight = FontWeight.SemiBold)
                    }
                }
                AccountInfoSheetType.PRIVACY_POLICY -> {
                    Text(
                        text = "Biruk Taekwondo Academy protects athlete, parent, and staff records with role-based access control and AES-GCM encrypted session storage.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "• Personal Information: Full name, Student ID, date of birth, phone numbers, emergency contacts, attendance logs, belt ranks, and payment receipts are used strictly for academy operations.\n" +
                            "• Access Isolation: Student accounts can only read their own academic, attendance, and billing records.\n" +
                            "• Credential Security: Passwords are never stored in plain text on the device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
                AccountInfoSheetType.TERMS_CONDITIONS -> {
                    Text(
                        text = "By using the Biruk Taekwondo Academy Student Portal, athletes and guardians agree to the following Academy standards:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "• Conduct & Safety: Follow coach instructions, Dojang etiquette, and sparring protective gear rules.\n" +
                            "• Belt Promotions: Official belt rank upgrades and exam scores require authorized Academy Master / Coach grading.\n" +
                            "• Monthly Fees & Receipts: Submitted transfer receipts remain Pending until verified by Finance / Academy Administration.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }

            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = GoldBright),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(bottom = 14.dp)
                    .testTag("student_account_info_sheet_close")
            ) {
                Text("Close", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun StudentChangePasswordScreen(
    onBack: () -> Unit,
    repository: AcademyRepository? = null,
    defaultStudentId: String = "",
    defaultPhone: String = ""
) {
    val colors = AcademyTheme.colors
    val text = LocalAcademyText.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    var identifier by remember(defaultStudentId) { mutableStateOf(defaultStudentId) }
    var phone by remember(defaultPhone) { mutableStateOf(defaultPhone) }
    var reason by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }

    fun submitRequest() {
        if (isSubmitting) return
        val cleanId = identifier.trim()
        if (cleanId.length < 3) {
            errorMessage = "Enter your Student ID or registered email address."
            return
        }
        val repo = repository
        if (repo == null) {
            errorMessage = "Please ask your Academy Administrator directly at the Dojang office to reset your password."
            return
        }
        scope.launch {
            isSubmitting = true
            errorMessage = null
            successMessage = null
            when (
                val res = repo.requestPasswordRecovery(
                    PasswordRecoveryRequest(
                        identifier = cleanId,
                        contactPhone = phone.trim(),
                        reason = reason.trim().ifBlank { "Student password reset request from portal" }
                    )
                )
            ) {
                is ApiResult.Success -> {
                    isSubmitting = false
                    successMessage = res.data.message.ifBlank {
                        "Password reset request submitted. An Academy Admin will verify your identity and update your credentials."
                    }
                }
                is ApiResult.Error -> {
                    isSubmitting = false
                    errorMessage = if (res.statusCode in listOf(404, 405, 501)) {
                        "Automated reset requests are currently handled in person. Please contact your Academy Administrator to verify your identity and reset your password."
                    } else {
                        res.message
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.pageBackground)
    ) {
        StudentTopBar(eyebrow = "SECURITY", title = text.changePasswordLabel, onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.warningBg,
                    border = BorderStroke(1.dp, colors.warningFg.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().testTag("student_change_password_unavailable_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = colors.warningFg)
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Admin-Verified Password Reset", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text(
                                text = "For athlete security, self-service password edits are reviewed by Academy Administration. Submit a reset request below.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textPrimary
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.errorBg,
                        border = BorderStroke(1.dp, colors.errorFg.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth().testTag("student_reset_error_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = colors.errorFg)
                            Text(errorMessage.orEmpty(), style = MaterialTheme.typography.bodySmall, color = colors.errorFg)
                        }
                    }
                }

                AnimatedVisibility(visible = !successMessage.isNullOrBlank()) {
                    SuccessBanner(message = successMessage.orEmpty(), modifier = Modifier.testTag("student_reset_success_banner"))
                }

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    border = BorderStroke(1.dp, colors.divider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Request Credential Reset", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                        AcademyFormTextField(
                            value = identifier,
                            onValueChange = { identifier = it; errorMessage = null; successMessage = null },
                            label = "Student ID or Email *",
                            placeholder = "e.g. 100234",
                            leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null, tint = colors.iconTint) },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                            modifier = Modifier.testTag("student_reset_identifier_input")
                        )
                        AcademyFormTextField(
                            value = phone,
                            onValueChange = { phone = it; errorMessage = null; successMessage = null },
                            label = "Registered Phone Number",
                            placeholder = "+251 9...",
                            leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = colors.iconTint) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                            modifier = Modifier.testTag("student_reset_phone_input")
                        )
                        AcademyFormTextField(
                            value = reason,
                            onValueChange = { reason = it; errorMessage = null; successMessage = null },
                            label = "Reason / Note (Optional)",
                            leadingIcon = { Icon(Icons.Default.EditNote, contentDescription = null, tint = colors.iconTint) },
                            singleLine = false,
                            minLines = 2,
                            maxLines = 4,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus(); submitRequest() }),
                            modifier = Modifier.testTag("student_reset_reason_input")
                        )
                        AcademyPrimaryNavyButton(
                            text = "Submit Reset Request",
                            icon = Icons.Default.LockReset,
                            isLoading = isSubmitting,
                            loadingText = "Submitting…",
                            onClick = { focusManager.clearFocus(); submitRequest() },
                            modifier = Modifier.testTag("student_reset_submit_button")
                        )
                    }
                }
            }
        }
    }
}
