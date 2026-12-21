package com.example.ui.screens.login

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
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
import com.example.ui.theme.AcademyBrandRed
import com.example.ui.theme.AcademyError
import com.example.ui.theme.AcademyGoldPrimary
import com.example.ui.theme.AcademyGoldSecondary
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
fun LoginScreen(
    viewModel: LoginViewModel,
    sessionBannerMessage: String? = null,
    onClearSessionBanner: () -> Unit = {},
    onOpenOnboarding: (() -> Unit)? = null,
    onOpenSelfRegister: (() -> Unit)? = null,
    onOpenPasswordRecovery: (() -> Unit)? = null,
    onToggleLanguage: (() -> Unit)? = null
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = AcademyTheme.colors
    val focusManager = LocalFocusManager.current
    val language = LocalAcademyLanguage.current
    val txt = LocalAcademyText.current
    var showForgotPasswordDialog by remember { mutableStateOf(false) }
    var showSupportSheet by remember { mutableStateOf(false) }

    val canvasBg = if (colors.isDark) AcademyNavyPrimary else colors.pageBackground
    val headingColor = if (colors.isDark) AcademyTextPrimary else AcademyNavyPrimary
    val mutedColor = if (colors.isDark) AcademyTextSecondary else colors.textSecondary
    val fieldBg = if (colors.isDark) AcademyNavySecondary else PureWhite
    val fieldBorderUnfocused = if (colors.isDark) AcademyNavyElevated else colors.divider
    val fieldBorderFocused = if (colors.isDark) AcademyGoldPrimary else AcademyNavyPrimary
    val fieldIconColor = if (colors.isDark) AcademyGoldSecondary else colors.textSecondary
    val secondaryBtnBg = if (colors.isDark) AcademyNavySecondary else PureWhite

    if (showForgotPasswordDialog) {
        AlertDialog(
            onDismissRequest = { showForgotPasswordDialog = false },
            shape = RoundedCornerShape(22.dp),
            containerColor = colors.cardSurface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = {
                Text(
                    "Password Recovery",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
            },
            text = {
                Text(
                    "Contact the academy office or submit a recovery request to reset your password.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = { showForgotPasswordDialog = false },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AcademyGoldPrimary,
                        contentColor = AcademyNavyPrimary
                    )
                ) {
                    Text("Close", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showSupportSheet) {
        AcademyModalBottomSheet(
            title = txt.supportTitle,
            subtitle = "Biruk Taekwondo Academy",
            onDismiss = { showSupportSheet = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("login_support_sheet"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AcademySurfaceCard(contentPadding = 14.dp) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(colors.goldChipBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Academy Telegram",
                                tint = colors.goldChipFg,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Telegram Support",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                            Text(
                                text = "@BirukTaekwondoAcademyBot",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = colors.brandHeading
                            )
                        }
                    }
                }
                AcademySurfaceCard(contentPadding = 14.dp) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(colors.infoBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SupportAgent,
                                contentDescription = "Dojang office support",
                                tint = colors.infoFg,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Dojang Office",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Visit reception for Student ID lookup or account activation.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
                if (onOpenPasswordRecovery != null) {
                    AcademyNavigationRow(
                        title = txt.forgotPassword,
                        subtitle = "Submit a reset request",
                        icon = Icons.Default.LockReset,
                        onClick = {
                            showSupportSheet = false
                            onOpenPasswordRecovery()
                        }
                    )
                }
            }
        }
    }

    // Modern Single-Canvas Architecture (Linear × Wise × Revolut × Duolingo × Material 3)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Minimal Utility Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 480.dp)
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onOpenOnboarding != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (colors.isDark) AcademyNavySecondary else PureWhite,
                        border = BorderStroke(1.dp, fieldBorderUnfocused),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onOpenOnboarding)
                            .testTag("login_onboarding_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = when (language) {
                                    AcademyLanguage.AM -> "መግቢያ"
                                    AcademyLanguage.OM -> "Seensa"
                                    AcademyLanguage.EN -> "Guide"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = headingColor
                            )
                        }
                    }
                } else {
                    Spacer(Modifier.width(1.dp))
                }

                if (onToggleLanguage != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (colors.isDark) AcademyNavySecondary else PureWhite,
                        border = BorderStroke(1.dp, fieldBorderUnfocused),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { onToggleLanguage() }
                            .testTag("login_language_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Language,
                                contentDescription = "Language",
                                tint = if (colors.isDark) AcademyGoldPrimary else AcademyNavyPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = language.shortLabel,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = headingColor
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 480.dp)
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                // Editorial Left-Aligned Brand & Headline (Linear × Revolut)
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            AcademyLogoBadge(size = 46.dp)
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = stringResource(R.string.academy_full_name),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = headingColor
                                )
                                Text(
                                    text = txt.tagline,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mutedColor
                                )
                            }
                        }

                        val (targetStatusBg, targetStatusFg, statusText) = when {
                            state.isCheckingHealth -> Triple(colors.surfaceSubtle, mutedColor, "Syncing")
                            state.healthStatus?.isHealthy == true -> Triple(
                                if (colors.isDark) AcademySuccess.copy(alpha = 0.16f) else colors.successBg,
                                if (colors.isDark) AcademySuccess else colors.successFg,
                                "Online"
                            )
                            else -> Triple(
                                if (colors.isDark) AcademyGoldPrimary.copy(alpha = 0.16f) else colors.warningBg,
                                if (colors.isDark) AcademyGoldPrimary else colors.warningFg,
                                "Offline"
                            )
                        }
                        val statusBg by animateColorAsState(targetStatusBg, tween(250), label = "login_health_bg")
                        val statusFg by animateColorAsState(targetStatusFg, tween(250), label = "login_health_fg")
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = statusBg,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(enabled = !state.isCheckingHealth) { viewModel.checkBackendHealth() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(statusFg)
                                )
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = statusFg
                                )
                            }
                        }
                    }

                    // Premium academy hero artwork, reused from the onboarding experience.
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(132.dp)
                            .clip(RoundedCornerShape(22.dp))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_dojang_hero_1795080459651),
                            contentDescription = "Taekwondo training at Biruk Taekwondo Academy",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            AcademyNavyPrimary.copy(alpha = 0.96f),
                                            AcademyNavyPrimary.copy(alpha = 0.68f),
                                            AcademyNavyPrimary.copy(alpha = 0.18f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Surface(
                                color = AcademyBrandRed,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "BIRUK TAEKWONDO",
                                    color = PureWhite,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp
                                    ),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            Text(
                                text = "Discipline. Progress. Excellence.",
                                color = PureWhite,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.ExtraBold
                                )
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = when (language) {
                                AcademyLanguage.EN -> "Welcome Back"
                                else -> txt.welcomeBack
                            },
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontSize = 30.sp,
                                lineHeight = 36.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = headingColor
                        )
                        Text(
                            text = txt.signInTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = mutedColor
                        )
                    }
                }

                // Inline Error Feedback (Wise Contextual Feedback)
                val activeBanner = state.errorMessage ?: sessionBannerMessage
                AnimatedVisibility(visible = !activeBanner.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_error_banner"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (colors.isDark) AcademyError.copy(alpha = 0.14f) else colors.errorBg
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = "Error",
                                tint = if (colors.isDark) AcademyError else colors.errorFg,
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = activeBanner.orEmpty(),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = if (colors.isDark) AcademyError else colors.errorFg
                            )
                        }
                    }
                }

                // Clean Single-Column Form
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Student ID, Phone, or Email",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = headingColor
                        )
                        OutlinedTextField(
                            value = state.email,
                            onValueChange = {
                                onClearSessionBanner()
                                viewModel.onEmailChange(it)
                            },
                            placeholder = {
                                Text(
                                    text = "100001, 0911..., or email",
                                    color = mutedColor.copy(alpha = 0.72f)
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    tint = fieldIconColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            singleLine = true,
                            enabled = !state.isLoading,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Down) }
                            ),
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = fieldBg,
                                unfocusedContainerColor = fieldBg,
                                focusedBorderColor = fieldBorderFocused,
                                unfocusedBorderColor = fieldBorderUnfocused,
                                cursorColor = fieldBorderFocused,
                                focusedTextColor = headingColor,
                                unfocusedTextColor = headingColor
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_email_input")
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.password_label),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = headingColor
                            )
                            Text(
                                text = txt.forgotPassword,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (colors.isDark) AcademyGoldSecondary else AcademyNavyPrimary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        if (onOpenPasswordRecovery != null) {
                                            onOpenPasswordRecovery()
                                        } else {
                                            showForgotPasswordDialog = true
                                        }
                                    }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                                    .testTag("forgot_password_button")
                            )
                        }
                        OutlinedTextField(
                            value = state.password,
                            onValueChange = {
                                onClearSessionBanner()
                                viewModel.onPasswordChange(it)
                            },
                            placeholder = {
                                Text(
                                    text = "Enter password",
                                    color = mutedColor.copy(alpha = 0.72f)
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = fieldIconColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = viewModel::togglePasswordVisibility,
                                    modifier = Modifier.testTag("toggle_password_visibility")
                                ) {
                                    Icon(
                                        imageVector = if (state.isPasswordVisible) {
                                            Icons.Default.VisibilityOff
                                        } else {
                                            Icons.Default.Visibility
                                        },
                                        contentDescription = if (state.isPasswordVisible) {
                                            "Hide password"
                                        } else {
                                            "Show password"
                                        },
                                        tint = mutedColor
                                    )
                                }
                            },
                            visualTransformation = if (state.isPasswordVisible) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            singleLine = true,
                            enabled = !state.isLoading,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    focusManager.clearFocus()
                                    viewModel.signIn()
                                }
                            ),
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = fieldBg,
                                unfocusedContainerColor = fieldBg,
                                focusedBorderColor = fieldBorderFocused,
                                unfocusedBorderColor = fieldBorderUnfocused,
                                cursorColor = fieldBorderFocused,
                                focusedTextColor = headingColor,
                                unfocusedTextColor = headingColor
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_password_input")
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { viewModel.onRememberSessionChange(!state.rememberSession) }
                    ) {
                        Checkbox(
                            checked = state.rememberSession,
                            onCheckedChange = viewModel::onRememberSessionChange,
                            colors = CheckboxDefaults.colors(
                                checkedColor = if (colors.isDark) AcademyGoldPrimary else AcademyNavyPrimary,
                                checkmarkColor = if (colors.isDark) AcademyNavyPrimary else PureWhite,
                                uncheckedColor = mutedColor
                            ),
                            modifier = Modifier.testTag("login_remember_checkbox")
                        )
                        Text(
                            text = "Keep me signed in",
                            style = MaterialTheme.typography.bodyMedium,
                            color = headingColor,
                            maxLines = 1
                        )
                    }
                }

                // Clear Action Hierarchy (Duolingo × Wise Thumb Zone)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            viewModel.signIn()
                        },
                        enabled = !state.isLoading,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AcademyGoldPrimary,
                            contentColor = AcademyNavyPrimary,
                            disabledContainerColor = AcademyGoldPrimary.copy(alpha = 0.6f),
                            disabledContentColor = AcademyNavyPrimary
                        ),
                        elevation = ButtonDefaults.buttonElevation(
                            defaultElevation = 0.dp,
                            pressedElevation = 0.dp
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("login_submit_button")
                    ) {
                        if (state.isLoading) {
                            CircularProgressIndicator(
                                color = AcademyNavyPrimary,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.signing_in),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = AcademyNavyPrimary
                            )
                        } else {
                            Text(
                                text = txt.signInAction,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = AcademyNavyPrimary
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = AcademyNavyPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    if (onOpenSelfRegister != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HorizontalDivider(modifier = Modifier.weight(1f), color = fieldBorderUnfocused)
                            Text(
                                text = "OR",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.8.sp
                                ),
                                color = mutedColor
                            )
                            HorizontalDivider(modifier = Modifier.weight(1f), color = fieldBorderUnfocused)
                        }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = secondaryBtnBg,
                            border = BorderStroke(1.dp, fieldBorderUnfocused),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(onClick = onOpenSelfRegister)
                                .testTag("login_self_register_button")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PersonAdd,
                                    contentDescription = null,
                                    tint = if (colors.isDark) AcademyGoldSecondary else AcademyNavyPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = txt.studentRegistration,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (colors.isDark) AcademyTextPrimary else AcademyNavyPrimary
                                )
                            }
                        }
                    }
                }

                // Minimal Footer Support & Security
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TextButton(
                        onClick = { showSupportSheet = true },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("login_contact_support_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.SupportAgent,
                            contentDescription = null,
                            tint = mutedColor,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = when (language) {
                                AcademyLanguage.AM -> "የአካዳሚ ድጋፍ"
                                AcademyLanguage.OM -> "Deeggarsa"
                                AcademyLanguage.EN -> "Need help? Contact Support"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = mutedColor
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = if (colors.isDark) AcademyGoldPrimary else colors.goldChipFg,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Encrypted session",
                            style = MaterialTheme.typography.labelSmall,
                            color = mutedColor.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }
    }
}
