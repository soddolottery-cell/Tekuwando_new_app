package com.example.ui.screens.login

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.PersonAddAlt1
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.i18n.AcademyLanguage
import com.example.core.i18n.LocalAcademyLanguage
import com.example.core.i18n.LocalAcademyText
import com.example.ui.components.AcademyLogoBadge
import com.example.ui.components.AcademyModalBottomSheet
import com.example.ui.components.AcademyNavigationRow
import com.example.ui.components.AcademySurfaceCard
import com.example.ui.theme.AcademyError
import com.example.ui.theme.AcademyGoldPrimary
import com.example.ui.theme.AcademyNavyPrimary
import com.example.ui.theme.AcademyNavySecondary
import com.example.ui.theme.AcademyTextPrimary
import com.example.ui.theme.AcademyTextSecondary
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.PureWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    viewModel: LoginViewModel,
    sessionBannerMessage: String? = null,
    onClearSessionBanner: () -> Unit = {},
    onOpenOnboarding: (() -> Unit)? = null,
    onOpenSelfRegister: (() -> Unit)? = null,
    onOpenPasswordRecovery: (() -> Unit)? = null,
    onToggleLanguage: (() -> Unit)? = null,
    onSelectLanguage: ((AcademyLanguage) -> Unit)? = null
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = AcademyTheme.colors
    val focusManager = LocalFocusManager.current
    val language = LocalAcademyLanguage.current
    val txt = LocalAcademyText.current
    var showForgotPasswordDialog by remember { mutableStateOf(false) }
    var showSupportSheet by remember { mutableStateOf(false) }
    var showLanguageSheet by remember { mutableStateOf(false) }

    val navy = if (colors.isDark) androidx.compose.ui.graphics.Color(0xFF091322) else androidx.compose.ui.graphics.Color(0xFF0B172A)
    val surface = if (colors.isDark) androidx.compose.ui.graphics.Color(0xFF111F33) else PureWhite
    val fieldSurface = if (colors.isDark) androidx.compose.ui.graphics.Color(0xFF17273E) else PureWhite
    val primaryText = if (colors.isDark) androidx.compose.ui.graphics.Color(0xFFF5F7FB) else androidx.compose.ui.graphics.Color(0xFF101C30)
    val secondaryText = if (colors.isDark) androidx.compose.ui.graphics.Color(0xFFB2BDD0) else androidx.compose.ui.graphics.Color(0xFF526077)
    val border = if (colors.isDark) androidx.compose.ui.graphics.Color(0xFF34465F) else androidx.compose.ui.graphics.Color(0xFFDCE3EC)
    val gold = androidx.compose.ui.graphics.Color(0xFFF5BB42)
    val errorColor = if (colors.isDark) androidx.compose.ui.graphics.Color(0xFFFF8580) else androidx.compose.ui.graphics.Color(0xFFC62828)

    if (showForgotPasswordDialog) {
        AlertDialog(
            onDismissRequest = { showForgotPasswordDialog = false },
            shape = RoundedCornerShape(22.dp),
            containerColor = colors.cardSurface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { Text("Password recovery", fontWeight = FontWeight.Bold) },
            text = { Text("Use the academy password recovery process to reset your account password.") },
            confirmButton = {
                Button(
                    onClick = {
                        showForgotPasswordDialog = false
                        onOpenPasswordRecovery?.invoke()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = gold, contentColor = navy)
                ) { Text("Continue", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(
                    onClick = { showForgotPasswordDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Close", color = colors.textSecondary) }
            }
        )
    }

    if (showSupportSheet) {
        AcademyModalBottomSheet(
            title = txt.supportTitle,
            subtitle = txt.academyTitle,
            onDismiss = { showSupportSheet = false }
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().testTag("login_support_sheet"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AcademySurfaceCard(contentPadding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Default.SupportAgent, contentDescription = null, tint = colors.infoFg, modifier = Modifier.size(22.dp))
                        Column {
                            Text("Telegram Support", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text("@BirukTaekwondoAcademyBot", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                    }
                }
                AcademySurfaceCard(contentPadding = 14.dp) {
                    Text("Dojang Office", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    Text("Visit reception for Student ID lookup or account activation.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
                if (onOpenPasswordRecovery != null) {
                    AcademyNavigationRow(
                        title = txt.forgotPassword,
                        subtitle = "Submit a reset request",
                        icon = Icons.Default.Lock,
                        onClick = {
                            showSupportSheet = false
                            onOpenPasswordRecovery()
                        }
                    )
                }
            }
        }
    }

    if (showLanguageSheet) {
        ModalBottomSheet(
            onDismissRequest = { showLanguageSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.cardSurface
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(txt.languageLabel, style = MaterialTheme.typography.titleLarge, color = primaryText)
                AcademyLanguage.values().forEach { option ->
                    val selected = option == language
                    Surface(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                showLanguageSheet = false
                                if (onSelectLanguage != null) onSelectLanguage(option)
                                else if (option != language) onToggleLanguage?.invoke()
                            },
                        color = if (selected) colors.goldChipBg else surface,
                        border = BorderStroke(1.dp, if (selected) gold else border),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(option.nativeLabel, color = primaryText, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                            if (selected) Text("Selected", color = colors.goldChipFg, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize().background(if (colors.isDark) navy else colors.pageBackground)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().widthIn(max = 440.dp)
                    .padding(horizontal = 22.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = onOpenOnboarding != null) { onOpenOnboarding?.invoke() }
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.HelpOutline, contentDescription = null, tint = secondaryText, modifier = Modifier.size(19.dp))
                        Text("Help", color = secondaryText, style = MaterialTheme.typography.labelLarge)
                    }
                    Row(
                        modifier = Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
                            .testTag("login_language_toggle")
                            .clickable { showLanguageSheet = true }
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.Language, contentDescription = "Choose language", tint = secondaryText, modifier = Modifier.size(18.dp))
                        Text(language.shortLabel, color = primaryText, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = secondaryText)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AcademyLogoBadge(size = 62.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            "BIRUK",
                            color = primaryText,
                            fontSize = 26.sp,
                            lineHeight = 30.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.6).sp
                        )
                        Text(
                            "TAEKWONDO ACADEMY",
                            color = secondaryText,
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.05.sp
                        )
                        Text(
                            "DISCIPLINE • HONOR • EXCELLENCE",
                            color = if (colors.isDark) gold else androidx.compose.ui.graphics.Color(0xFF855500),
                            fontSize = 9.sp,
                            lineHeight = 13.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.45.sp
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        if (language == AcademyLanguage.EN) "Welcome back" else txt.welcomeBack,
                        color = primaryText,
                        fontSize = 29.sp,
                        lineHeight = 35.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.65).sp
                    )
                    Text(
                        if (language == AcademyLanguage.EN) "Sign in to your academy account." else txt.signInTitle,
                        color = secondaryText,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                Spacer(Modifier.height(18.dp))

                val offline = state.healthStatus?.isHealthy == false
                AnimatedVisibility(visible = offline) {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp).testTag("login_offline_banner"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (colors.isDark) androidx.compose.ui.graphics.Color(0xFF33240B) else androidx.compose.ui.graphics.Color(0xFFFFF4E5)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.WifiOff, contentDescription = null, tint = if (colors.isDark) gold else androidx.compose.ui.graphics.Color(0xFFA65D00), modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Can't reach the academy service. Check your connection.",
                                color = primaryText,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = viewModel::checkBackendHealth, modifier = Modifier.size(40.dp)) {
                                Icon(Icons.Default.Refresh, contentDescription = "Retry connection", tint = primaryText)
                            }
                        }
                    }
                }

                val activeBanner = state.errorMessage?.let(::friendlyLoginError) ?: sessionBannerMessage?.let(::friendlyLoginError)
                AnimatedVisibility(visible = !activeBanner.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).testTag("login_error_banner"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (colors.isDark) androidx.compose.ui.graphics.Color(0xFF3A181B) else androidx.compose.ui.graphics.Color(0xFFFFF0F0)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Icon(Icons.Default.ErrorOutline, contentDescription = "Sign-in error", tint = errorColor, modifier = Modifier.size(19.dp))
                            Text(activeBanner.orEmpty(), color = errorColor, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "Student ID, phone or email",
                            color = primaryText,
                            style = MaterialTheme.typography.labelLarge
                        )
                        OutlinedTextField(
                            value = state.email,
                            onValueChange = {
                                onClearSessionBanner()
                                viewModel.onEmailChange(it)
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("login_email_input"),
                            placeholder = { Text("Enter your ID, phone or email", color = secondaryText.copy(alpha = 0.82f)) },
                            leadingIcon = { Icon(Icons.Default.PersonOutline, contentDescription = null, tint = secondaryText, modifier = Modifier.size(21.dp)) },
                            singleLine = true,
                            enabled = !state.isLoading,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                            shape = RoundedCornerShape(15.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = fieldSurface,
                                unfocusedContainerColor = fieldSurface,
                                disabledContainerColor = fieldSurface,
                                focusedBorderColor = if (colors.isDark) gold else navy,
                                unfocusedBorderColor = border,
                                disabledBorderColor = border.copy(alpha = 0.6f),
                                cursorColor = gold,
                                focusedTextColor = primaryText,
                                unfocusedTextColor = primaryText,
                                focusedPlaceholderColor = secondaryText,
                                unfocusedPlaceholderColor = secondaryText
                            )
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Password", color = primaryText, style = MaterialTheme.typography.labelLarge)
                        OutlinedTextField(
                            value = state.password,
                            onValueChange = {
                                onClearSessionBanner()
                                viewModel.onPasswordChange(it)
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("login_password_input"),
                            placeholder = { Text("Enter your password", color = secondaryText.copy(alpha = 0.82f)) },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = secondaryText, modifier = Modifier.size(21.dp)) },
                            trailingIcon = {
                                IconButton(onClick = viewModel::togglePasswordVisibility, modifier = Modifier.size(48.dp).testTag("toggle_password_visibility")) {
                                    Icon(
                                        if (state.isPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (state.isPasswordVisible) "Hide password" else "Show password",
                                        tint = secondaryText
                                    )
                                }
                            },
                            visualTransformation = if (state.isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            enabled = !state.isLoading,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = {
                                focusManager.clearFocus()
                                viewModel.signIn()
                            }),
                            shape = RoundedCornerShape(15.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = fieldSurface,
                                unfocusedContainerColor = fieldSurface,
                                disabledContainerColor = fieldSurface,
                                focusedBorderColor = if (colors.isDark) gold else navy,
                                unfocusedBorderColor = border,
                                disabledBorderColor = border.copy(alpha = 0.6f),
                                cursorColor = gold,
                                focusedTextColor = primaryText,
                                unfocusedTextColor = primaryText,
                                focusedPlaceholderColor = secondaryText,
                                unfocusedPlaceholderColor = secondaryText
                            )
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(10.dp))
                            .testTag("login_remember_checkbox")
                            .clickable { viewModel.onRememberSessionChange(!state.rememberSession) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = state.rememberSession,
                            onCheckedChange = null,
                            colors = CheckboxDefaults.colors(
                                checkedColor = if (colors.isDark) gold else navy,
                                checkmarkColor = if (colors.isDark) navy else PureWhite,
                                uncheckedColor = secondaryText
                            )
                        )
                        Text("Keep me signed in", color = primaryText, style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(
                        onClick = {
                            if (onOpenPasswordRecovery != null) onOpenPasswordRecovery()
                            else showForgotPasswordDialog = true
                        },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("forgot_password_button")
                    ) {
                        Text(txt.forgotPassword, color = if (colors.isDark) gold else navy, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    }
                }

                Button(
                    onClick = {
                        focusManager.clearFocus()
                        viewModel.signIn()
                    },
                    enabled = !state.isLoading,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = gold,
                        contentColor = navy,
                        disabledContainerColor = gold.copy(alpha = 0.62f),
                        disabledContentColor = navy
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
                    modifier = Modifier.fillMaxWidth().height(56.dp).testTag("login_submit_button")
                ) {
                    if (state.isLoading) {
                        CircularProgressIndicator(color = navy, strokeWidth = 2.2.dp, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(stringResource(R.string.signing_in), fontWeight = FontWeight.Bold, color = navy)
                    } else {
                        Text(txt.signInAction, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = navy)
                        Spacer(Modifier.width(9.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = navy, modifier = Modifier.size(20.dp))
                    }
                }

                if (onOpenSelfRegister != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp)).clickable(onClick = onOpenSelfRegister)
                            .testTag("login_self_register_button"),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("New to Biruk? ", color = secondaryText, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            txt.studentRegistration,
                            color = if (colors.isDark) gold else navy,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                TextButton(
                    onClick = { showSupportSheet = true },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(top = 8.dp).testTag("login_contact_support_button")
                ) {
                    Icon(Icons.Default.SupportAgent, contentDescription = null, tint = secondaryText, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        when (language) {
                            AcademyLanguage.AM -> "የአካዳሚ ድጋፍ"
                            AcademyLanguage.OM -> "Deeggarsa"
                            AcademyLanguage.EN -> "Need help? Contact support"
                        },
                        color = secondaryText,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

private fun friendlyLoginError(raw: String): String {
    val message = raw.lowercase()
    return when {
        message.contains("too many") || message.contains("rate limit") || message.contains("blocked") ->
            "Too many attempts. Please wait a moment before trying again."
        message.contains("network") || message.contains("offline") || message.contains("timeout") || message.contains("unable to resolve") ->
            "You're offline or the connection is unstable. Check your internet and try again."
        message.contains("invalid") || message.contains("credential") || message.contains("password") || message.contains("user not found") || message.contains("email") ->
            "Your sign-in details don't match. Please try again."
        else -> "We couldn't sign you in. Please try again."
    }
}
