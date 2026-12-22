package com.example.ui.screens.login

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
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
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.core.i18n.AcademyLanguage
import com.example.core.i18n.LocalAcademyLanguage
import com.example.core.network.rememberIsOnline
import com.example.ui.components.GlowButton
import com.example.ui.components.HeroPoster
import com.example.ui.components.HeroPosterFit
import com.example.ui.components.MidnightBrandLogo
import com.example.ui.components.MidnightLanguageChip
import com.example.ui.components.MidnightLanguageSheet
import com.example.ui.screens.onboarding.FirstRunCopy
import com.example.ui.theme.CoachProfileDefaults
import com.example.ui.theme.MidnightMotion
import com.example.ui.theme.MidnightPalette
import com.example.ui.theme.MidnightSpacing
import com.example.ui.theme.rememberMidnightPalette
import com.example.ui.theme.rememberReducedEffects
import kotlinx.coroutines.launch

/**
 * Midnight Dojang Login screen (supports both Dark #0B1220 showcase and Warm Paper #FAF7F2 light theme).
 * - Dark mode: login_athlete.webp in a 300dp header band (offset 56dp, fade 55%),
 *   shrinking smoothly to a 96dp strip when the keyboard opens
 * - Floating-label dark fields (surface-1, 56dp, NO leading icons)
 * - Gold pill GlowButton CTA with "Signing in…" loading state
 * - Single "Need help?" entry, NO consent checkbox on Sign in
 */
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
    val palette = rememberMidnightPalette()
    val reducedEffects = rememberReducedEffects()
    val language = LocalAcademyLanguage.current
    val copy = remember(language) { FirstRunCopy.of(language) }
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    val isOnline = rememberIsOnline()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    val headerHeight by animateDpAsState(
        targetValue = if (isImeVisible) 96.dp else 260.dp,
        animationSpec = tween(if (reducedEffects) 0 else MidnightMotion.STANDARD_MS),
        label = "login_hero_height"
    )

    var showForgotPasswordDialog by remember { mutableStateOf(false) }

    if (showForgotPasswordDialog) {
        AlertDialog(
            onDismissRequest = { showForgotPasswordDialog = false },
            shape = RoundedCornerShape(MidnightSpacing.sheetRadius),
            containerColor = palette.surface1,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = { Text("Password recovery", fontWeight = FontWeight.SemiBold) },
            text = { Text("Use the academy password recovery process to reset your account password.") },
            confirmButton = {
                Button(
                    onClick = {
                        showForgotPasswordDialog = false
                        onOpenPasswordRecovery?.invoke()
                    },
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.gold,
                        contentColor = palette.onGold
                    )
                ) { Text("Continue", fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(
                    onClick = { showForgotPasswordDialog = false },
                    modifier = Modifier.heightIn(min = MidnightSpacing.minTouchTarget)
                ) { Text("Close", color = palette.textSecondary) }
            }
        )
    }

    if (state.isLanguageSheetOpen) {
        MidnightLanguageSheet(
            selectedLanguage = language,
            title = copy.languageTitle,
            palette = palette,
            onSelect = { selected ->
                if (onSelectLanguage != null) onSelectLanguage(selected)
                else if (selected != language) onToggleLanguage?.invoke()
                val updatedCopy = FirstRunCopy.of(selected)
                scope.launch {
                    snackbarHostState.showSnackbar(
                        String.format(updatedCopy.languageChangedFormat, selected.nativeLabel)
                    )
                }
            },
            onDismiss = viewModel::dismissLanguageSheet
        )
    }

    if (state.isSupportSheetOpen) {
        MidnightSupportSheet(
            copy = copy,
            palette = palette,
            onDismiss = viewModel::dismissSupportSheet,
            onOpenRecovery = onOpenPasswordRecovery?.let { open ->
                {
                    viewModel.dismissSupportSheet()
                    open()
                }
            },
            onOpenExternal = { uri ->
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri)))
                }
            }
        )
    }

    LaunchedEffect(sessionBannerMessage) {
        if (!sessionBannerMessage.isNullOrBlank()) focusManager.clearFocus()
    }

    val isIdentifierError = state.errorType == LoginErrorType.EMPTY_IDENTIFIER ||
        state.errorType == LoginErrorType.INVALID_EMAIL ||
        state.errorType == LoginErrorType.INVALID_STUDENT_ID
    val isPasswordError = state.errorType == LoginErrorType.EMPTY_PASSWORD

    val bannerErrorText = when {
        state.errorType != null -> localizedMidnightError(state.errorType!!, copy)
        !state.errorMessage.isNullOrBlank() -> localizedMidnightError(
            LoginViewModel.classifyLoginError(state.errorMessage!!),
            copy
        )
        !sessionBannerMessage.isNullOrBlank() -> localizedMidnightError(
            LoginViewModel.classifyLoginError(sessionBannerMessage),
            copy
        )
        else -> null
    }
    val showOfflineBanner = !isOnline || state.healthStatus?.isHealthy == false

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = palette.surface1,
        unfocusedContainerColor = palette.surface1,
        disabledContainerColor = palette.surface1.copy(alpha = 0.6f),
        focusedBorderColor = palette.gold,
        unfocusedBorderColor = palette.hairline,
        errorBorderColor = palette.errorFg,
        focusedLabelColor = palette.goldTextSafe,
        unfocusedLabelColor = palette.textSecondary,
        errorLabelColor = palette.errorFg,
        focusedTextColor = palette.textPrimary,
        unfocusedTextColor = palette.textPrimary,
        cursorColor = palette.gold
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.ink)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Photographic header band (login_athlete.webp in dark mode; calm surface band in light mode)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(headerHeight)
            ) {
                HeroPoster(
                    imageRes = R.drawable.login_athlete,
                    aspectRatio = 2f / 3f,
                    topOffset = if (isImeVisible) 0.dp else 44.dp,
                    fadeStart = 0.52f,
                    fit = HeroPosterFit.FILL_CROP,
                    alignment = Alignment.TopEnd,
                    glow = palette.isDark,
                    reducedEffects = reducedEffects,
                    imageContentDescription = "Athlete tying her belt",
                    baseColor = palette.ink,
                    goldGlowColor = palette.gold
                ) {
                    // Top bar language chip ONLY (no duplicate Help at top)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = MidnightSpacing.md, vertical = MidnightSpacing.xs)
                            .align(Alignment.TopCenter),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MidnightLanguageChip(
                            language = language,
                            palette = palette,
                            modifier = Modifier.testTag("login_language_toggle"),
                            onClick = viewModel::openLanguageSheet
                        )
                    }

                    // Bottom-left logo & heading anchored inside the clean fade zone
                    if (!isImeVisible) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(horizontal = MidnightSpacing.lg)
                                .padding(bottom = MidnightSpacing.xs)
                        ) {
                            MidnightBrandLogo(
                                size = 38.dp,
                                showGlowUnderline = true,
                                reducedEffects = reducedEffects,
                                palette = palette
                            )
                            Spacer(Modifier.height(MidnightSpacing.sm))
                            Text(
                                text = copy.welcomeBack,
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontSize = 32.sp,
                                    lineHeight = 38.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = (-0.5).sp
                                ),
                                color = palette.textPrimary,
                                modifier = Modifier.semantics { heading() }
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = copy.brandName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            }

            // Form body on solid ink (#0B1220) or warm paper (#FAF7F2)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp)
                    .padding(horizontal = MidnightSpacing.lg)
                    .padding(top = MidnightSpacing.md, bottom = MidnightSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(MidnightSpacing.sm)
            ) {
                if (isImeVisible) {
                    Text(
                        text = copy.welcomeBack,
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary,
                        modifier = Modifier.semantics { heading() }
                    )
                }

                AnimatedVisibility(
                    visible = showOfflineBanner,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    AuthBanner(
                        message = copy.offlineBanner,
                        icon = Icons.Rounded.WifiOff,
                        containerColor = palette.infoBg,
                        contentColor = palette.infoFg,
                        actionLabel = copy.retry,
                        onAction = viewModel::checkBackendHealth,
                        modifier = Modifier.testTag("login_offline_banner")
                    )
                }

                AnimatedVisibility(
                    visible = !bannerErrorText.isNullOrBlank(),
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    val isWarning = state.errorType == LoginErrorType.PENDING_APPROVAL ||
                        state.errorType == LoginErrorType.LOCKED_OUT
                    AuthBanner(
                        message = bannerErrorText.orEmpty(),
                        icon = Icons.Rounded.ErrorOutline,
                        containerColor = if (isWarning) palette.warningBg else palette.errorBg,
                        contentColor = if (isWarning) palette.warningFg else palette.errorFg,
                        actionLabel = if (state.errorType == LoginErrorType.SERVER_ERROR ||
                            state.errorType == LoginErrorType.OFFLINE
                        ) copy.retry else null,
                        onAction = viewModel::signIn,
                        modifier = Modifier.testTag("login_error_banner")
                    )
                }

                // Floating-label dark fields (surface-1, 56dp, NO leading icons)
                OutlinedTextField(
                    value = state.email,
                    onValueChange = {
                        onClearSessionBanner()
                        viewModel.onEmailChange(it)
                    },
                    label = { Text(copy.identifierLabel) },
                    singleLine = true,
                    isError = isIdentifierError,
                    enabled = !state.isLoading,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    ),
                    shape = RoundedCornerShape(MidnightSpacing.cardRadius),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = MidnightSpacing.fieldHeight)
                        .testTag("login_email_input")
                )

                OutlinedTextField(
                    value = state.password,
                    onValueChange = {
                        onClearSessionBanner()
                        viewModel.onPasswordChange(it)
                    },
                    label = { Text(copy.passwordLabel) },
                    singleLine = true,
                    isError = isPasswordError,
                    enabled = !state.isLoading,
                    visualTransformation = if (state.isPasswordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = viewModel::togglePasswordVisibility,
                            modifier = Modifier.testTag("toggle_password_visibility")
                        ) {
                            Icon(
                                imageVector = if (state.isPasswordVisible) {
                                    Icons.Rounded.VisibilityOff
                                } else {
                                    Icons.Rounded.Visibility
                                },
                                contentDescription = if (state.isPasswordVisible) {
                                    copy.hidePasswordDesc
                                } else {
                                    copy.showPasswordDesc
                                },
                                tint = palette.textSecondary
                            )
                        }
                    },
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
                    shape = RoundedCornerShape(MidnightSpacing.cardRadius),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = MidnightSpacing.fieldHeight)
                        .testTag("login_password_input")
                )

                // Merged 48dp Keep me signed in + Forgot password?
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = MidnightSpacing.minTouchTarget)
                            .clip(RoundedCornerShape(10.dp))
                            .semantics(mergeDescendants = true) { role = Role.Checkbox }
                            .clickable(enabled = !state.isLoading) {
                                viewModel.onRememberSessionChange(!state.rememberSession)
                            }
                            .testTag("login_remember_checkbox"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = state.rememberSession,
                            onCheckedChange = null,
                            colors = CheckboxDefaults.colors(
                                checkedColor = palette.gold,
                                checkmarkColor = palette.onGold,
                                uncheckedColor = palette.textSecondary
                            )
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = copy.keepSignedIn,
                            color = palette.textPrimary,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    TextButton(
                        onClick = {
                            if (onOpenPasswordRecovery != null) onOpenPasswordRecovery()
                            else showForgotPasswordDialog = true
                        },
                        enabled = !state.isLoading,
                        modifier = Modifier
                            .heightIn(min = MidnightSpacing.minTouchTarget)
                            .testTag("forgot_password_button")
                    ) {
                        Text(
                            text = copy.forgotPassword,
                            color = palette.goldTextSafe,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }

                Spacer(Modifier.height(MidnightSpacing.xs))

                // Gold pill CTA with soft halo (disabled in reduced-effects mode)
                GlowButton(
                    label = copy.signIn,
                    loadingLabel = copy.signingIn,
                    isLoading = state.isLoading,
                    palette = palette,
                    reducedEffects = reducedEffects,
                    modifier = Modifier.testTag("login_submit_button"),
                    onClick = {
                        focusManager.clearFocus()
                        viewModel.signIn()
                    }
                )

                if (onOpenSelfRegister != null) {
                    Spacer(Modifier.height(MidnightSpacing.xs))
                    OutlinedButton(
                        onClick = onOpenSelfRegister,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, palette.hairline),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = palette.surface1,
                            contentColor = palette.textPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = MidnightSpacing.minTouchTarget)
                            .testTag("login_self_register_button")
                    ) {
                        Text(
                            text = "${copy.newHereDivider} ${copy.joinAcademy}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Single clean footer: ONE Need help? entry + dynamic version
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = MidnightSpacing.md),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TextButton(
                        onClick = viewModel::openSupportSheet,
                        modifier = Modifier
                            .heightIn(min = MidnightSpacing.minTouchTarget)
                            .testTag("login_contact_support_button")
                    ) {
                        Text(
                            text = copy.needHelp,
                            color = palette.textSecondary,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    Text(
                        text = "${copy.termsLabel} · ${copy.privacyLabel} · v${BuildConfig.VERSION_NAME}",
                        color = palette.textSecondary.copy(alpha = 0.78f),
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 64.dp, start = MidnightSpacing.md, end = MidnightSpacing.md)
        )
    }
}

@Composable
fun AuthBanner(
    message: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = RoundedCornerShape(MidnightSpacing.cardRadius),
        color = containerColor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(
                start = MidnightSpacing.sm,
                end = if (actionLabel != null) MidnightSpacing.xxs else MidnightSpacing.sm,
                top = MidnightSpacing.sm,
                bottom = MidnightSpacing.sm
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MidnightSpacing.xs)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                color = contentColor,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f)
            )
            if (actionLabel != null && onAction != null) {
                TextButton(
                    onClick = onAction,
                    modifier = Modifier.heightIn(min = MidnightSpacing.minTouchTarget)
                ) {
                    Text(
                        text = actionLabel,
                        color = contentColor,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MidnightSupportSheet(
    copy: FirstRunCopy,
    palette: MidnightPalette,
    onDismiss: () -> Unit,
    onOpenRecovery: (() -> Unit)?,
    onOpenExternal: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(
            topStart = MidnightSpacing.sheetRadius,
            topEnd = MidnightSpacing.sheetRadius
        ),
        containerColor = palette.surface1,
        contentColor = palette.textPrimary,
        tonalElevation = 0.dp,
        dragHandle = { BottomSheetDefaults.DragHandle(color = palette.hairline) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = MidnightSpacing.lg)
                .padding(bottom = MidnightSpacing.lg)
                .testTag("login_support_sheet"),
            verticalArrangement = Arrangement.spacedBy(MidnightSpacing.sm)
        ) {
            Text(
                text = copy.supportTitle,
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary,
                fontWeight = FontWeight.SemiBold
            )

            Surface(
                shape = RoundedCornerShape(MidnightSpacing.cardRadius),
                color = palette.surface2,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(MidnightSpacing.md)) {
                    Text(
                        text = copy.supportFaqTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = copy.supportFaqBody,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }

            MidnightSupportRow(
                icon = Icons.Rounded.Send,
                title = copy.supportTelegramTitle,
                subtitle = "@BirukTaekwondoAcademyBot",
                palette = palette,
                onClick = { onOpenExternal(CoachProfileDefaults.TELEGRAM_URL) }
            )
            HorizontalDivider(color = palette.hairline)
            MidnightSupportRow(
                icon = Icons.Rounded.Call,
                title = copy.supportCallTitle,
                subtitle = "Visit or contact the dojang reception",
                palette = palette,
                onClick = onDismiss
            )
            HorizontalDivider(color = palette.hairline)
            MidnightSupportRow(
                icon = Icons.Rounded.Email,
                title = copy.supportEmailTitle,
                subtitle = "biruktaekwondo@academy.et",
                palette = palette,
                onClick = { onOpenExternal("mailto:biruktaekwondo@academy.et") }
            )

            if (onOpenRecovery != null) {
                Spacer(Modifier.height(MidnightSpacing.xs))
                OutlinedButton(
                    onClick = onOpenRecovery,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, palette.hairline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = MidnightSpacing.minTouchTarget)
                ) {
                    Text(copy.forgotPassword, color = palette.textPrimary)
                }
            }
        }
    }
}

@Composable
private fun MidnightSupportRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    palette: MidnightPalette,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(MidnightSpacing.cardRadius))
            .clickable(onClick = onClick)
            .padding(horizontal = MidnightSpacing.xs, vertical = MidnightSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MidnightSpacing.sm)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.gold,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
    }
}

private fun localizedMidnightError(type: LoginErrorType, copy: FirstRunCopy): String = when (type) {
    LoginErrorType.EMPTY_IDENTIFIER -> copy.errEmptyIdentifier
    LoginErrorType.INVALID_EMAIL -> copy.errInvalidEmail
    LoginErrorType.INVALID_STUDENT_ID -> copy.errInvalidStudentId
    LoginErrorType.EMPTY_PASSWORD -> copy.errEmptyPassword
    LoginErrorType.INVALID_CREDENTIALS -> copy.errInvalidCredentials
    LoginErrorType.PENDING_APPROVAL -> copy.errPendingApproval
    LoginErrorType.INACTIVE_ACCOUNT -> copy.errInactiveAccount
    LoginErrorType.LOCKED_OUT -> copy.errLockedOut
    LoginErrorType.OFFLINE -> copy.errOffline
    LoginErrorType.SERVER_ERROR -> copy.errServer
}
