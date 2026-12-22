package com.example.ui.screens.student

import android.app.KeyguardManager
import android.app.LocaleManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.LocaleList
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.EventNote
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.core.calendar.EthiopianCalendarHelper
import com.example.core.i18n.AcademyLanguage
import com.example.core.i18n.AcademyThemeMode
import com.example.core.network.AdminSession
import com.example.ui.theme.NotoSansEthiopicFontFamily
import kotlinx.coroutines.launch

private const val SETTINGS_TELEGRAM_BOT_URL = "https://t.me/BirukTaekwondoAcademyBot"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentAccountSettingsScreen(
    viewModel: StudentPortalViewModel,
    session: AdminSession,
    onOpenChangePassword: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenBeltProgress: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val ethEnabled by viewModel.ethiopianCalendarEnabled.collectAsStateWithLifecycle()
    val langCode by viewModel.languageCode.collectAsStateWithLifecycle()
    val themeModeCode by viewModel.themeMode.collectAsStateWithLifecycle()
    val notifPrefs by viewModel.notificationPreferences.collectAsStateWithLifecycle()
    val biometricEnabled by viewModel.biometricUnlockEnabled.collectAsStateWithLifecycle()

    val currentLanguage = AcademyLanguage.fromCode(langCode)
    val currentThemeMode = AcademyThemeMode.fromCode(themeModeCode)
    val copy = remember(currentLanguage) { SettingsCopy.of(currentLanguage) }
    val colors = rememberDojoProfileColors()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    val student = state.portalData?.student
    val currentBelt = student?.belt?.takeIf { it.isNotBlank() } ?: "White Belt"
    val beltAccent = remember(currentBelt, colors.isDark) {
        resolveDojoBeltAccent(currentBelt, colors.isDark)
    }

    val fullName = student?.fullName?.takeIf { it.isNotBlank() && it != "Unnamed Student" }
        ?: session.displayName
    val studentId = student?.studentId?.takeIf { it.isNotBlank() }
        ?: session.studentId.ifBlank { session.email }
    val photoUrl = student?.photoUrl?.takeIf { it.isNotBlank() }
        ?: state.portalData?.profilePhotoUrl.orEmpty()
    val telegramLinked = student?.telegramLinked == true
    val telegramUsername = student?.telegramUsername.orEmpty().removePrefix("@")

    val cal = state.ethiopianCalendar ?: EthiopianCalendarHelper.today()
    val isOnline = state.healthStatus?.isHealthy == true
    val isOffline = state.healthStatus != null && !isOnline

    // Live OS notification permission state, refreshed on resume from Android Settings
    var osNotificationsEnabled by remember {
        mutableStateOf(runCatching { NotificationManagerCompat.from(context).areNotificationsEnabled() }.getOrDefault(true))
    }
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                osNotificationsEnabled = runCatching {
                    NotificationManagerCompat.from(context).areNotificationsEnabled()
                }.getOrDefault(true)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Check real device biometric / secure screen lock hardware availability
    val canUseDeviceLock = remember(context) {
        val pm = context.packageManager
        val hasBio = pm.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT) ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                (pm.hasSystemFeature(PackageManager.FEATURE_FACE) || pm.hasSystemFeature(PackageManager.FEATURE_IRIS)))
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        hasBio && (km?.isDeviceSecure == true)
    }

    var showThemeDialog by remember { mutableStateOf(false) }
    var showLanguageSheet by remember { mutableStateOf(false) }
    var showContactSheet by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var activeInfoSheet by remember { mutableStateOf<AccountInfoSheetType?>(null) }
    var lastFailedAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    // Surface save failures with Retry snackbar
    LaunchedEffect(state.settingsSaveError) {
        val err = state.settingsSaveError ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = copy.saveFailed,
            actionLabel = copy.retry,
            duration = SnackbarDuration.Short
        )
        viewModel.clearSettingsSaveError()
        if (result == SnackbarResult.ActionPerformed) {
            lastFailedAction?.invoke()
        }
    }

    fun copyToClipboard(label: String, value: String, toastMessage: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, value))
        scope.launch {
            snackbarHostState.showSnackbar(toastMessage, duration = SnackbarDuration.Short)
        }
    }

    fun openAppNotificationSettings() {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
        }
        runCatching { context.startActivity(intent) }
    }

    fun shareDiagnostics() {
        val connLabel = if (isOnline) copy.onlineLabel else copy.offlineLabel
        val summary = buildString {
            appendLine("Biruk Taekwondo Academy Diagnostics")
            appendLine("App version: ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})")
            appendLine("Android API: ${Build.VERSION.SDK_INT}")
            appendLine("Member ID: $studentId")
            appendLine("Connection: $connLabel")
            appendLine("Language: ${currentLanguage.code}")
            appendLine("Theme: ${currentThemeMode.code}")
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Biruk Taekwondo Diagnostics")
            putExtra(Intent.EXTRA_TEXT, summary)
        }
        runCatching { context.startActivity(Intent.createChooser(shareIntent, copy.appVersion)) }
    }

    fun applyLanguage(lang: AcademyLanguage) {
        lastFailedAction = { viewModel.toggleLanguage(lang.code) }
        viewModel.toggleLanguage(lang.code)
        // Android 13+ per-app language API (instant, gracefully ignored in tests/older SDKs)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                val localeManager = context.getSystemService(LocaleManager::class.java)
                val tag = if (lang == AcademyLanguage.EN) "en" else lang.code
                localeManager?.applicationLocales = LocaleList.forLanguageTags(tag)
            }
        }
        showLanguageSheet = false
        scope.launch {
            snackbarHostState.showSnackbar(
                copy.languageChanged(lang.nativeLabel),
                duration = SnackbarDuration.Short
            )
        }
    }

    if (showThemeDialog) {
        ThemePickerDialog(
            selectedMode = currentThemeMode,
            copy = copy,
            colors = colors,
            accentColor = beltAccent.accentText,
            onSelect = { mode ->
                lastFailedAction = { viewModel.setThemeMode(mode.code) }
                viewModel.setThemeMode(mode.code)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false }
        )
    }

    if (showLanguageSheet) {
        LanguagePickerSheet(
            selectedLanguage = currentLanguage,
            copy = copy,
            colors = colors,
            accentColor = beltAccent.accentText,
            onSelect = ::applyLanguage,
            onDismiss = { showLanguageSheet = false }
        )
    }

    if (showContactSheet) {
        ContactSupportSheet(
            copy = copy,
            colors = colors,
            onDismiss = { showContactSheet = false }
        )
    }

    if (showLogoutDialog) {
        SignOutConfirmDialog(
            copy = copy,
            colors = colors,
            onConfirm = {
                showLogoutDialog = false
                viewModel.logout()
            },
            onDismiss = { showLogoutDialog = false }
        )
    }

    if (showDeleteDialog) {
        DeleteAccountTwoStepDialog(
            studentId = studentId,
            copy = copy,
            colors = colors,
            onConfirmRequest = {
                showDeleteDialog = false
                // No server DELETE /account endpoint yet: open official Telegram support channel with pre-filled context
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(SETTINGS_TELEGRAM_BOT_URL))
                runCatching { context.startActivity(intent) }
                scope.launch {
                    snackbarHostState.showSnackbar(
                        "Contact @BirukTaekwondoAcademyBot with ID $studentId to complete deletion.",
                        duration = SnackbarDuration.Long
                    )
                }
            },
            onDismiss = { showDeleteDialog = false }
        )
    }

    activeInfoSheet?.let { sheet ->
        AccountSupportModalSheet(
            sheetType = sheet,
            onDismiss = { activeInfoSheet = null }
        )
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .testTag("student_settings_screen"),
        containerColor = colors.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            SettingsLargeTopAppBar(
                title = copy.title,
                colors = colors,
                scrollBehavior = scrollBehavior,
                onBack = onBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
                .verticalScroll(rememberScrollState())
                .padding(horizontal = DojoProfileSpacing.lg)
                .windowInsetsPadding(WindowInsets.navigationBars),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                verticalArrangement = Arrangement.spacedBy(DojoProfileSpacing.xl)
            ) {
                // Offline status banner (changes save locally & sync later)
                if (isOffline) {
                    SettingsPermissionBanner(
                        title = copy.offlineSyncNotice,
                        actionLabel = "",
                        colors = colors,
                        isOfflineBanner = true,
                        onOpenSettings = {}
                    )
                }

                // (a) Account summary row
                SettingsAccountSummaryRow(
                    fullName = fullName,
                    roleLabel = copy.studentRole,
                    studentId = studentId,
                    photoUrl = photoUrl,
                    beltAccent = beltAccent,
                    colors = colors,
                    onClick = onOpenProfile,
                    onLongClick = { copyToClipboard("Student ID", studentId, copy.idCopied) }
                )

                // (b) Account & security
                Column {
                    SettingsSectionHeader(
                        title = copy.sectionAccount,
                        accentColor = beltAccent.accentText
                    )
                    SettingsGroup(
                        items = listOf(
                            { shape ->
                                SettingsItem(
                                    headline = copy.changePassword,
                                    supportingText = copy.changePasswordSubtitle,
                                    leadingIcon = Icons.Rounded.LockReset,
                                    colors = colors,
                                    shape = shape,
                                    showChevron = true,
                                    onClick = onOpenChangePassword,
                                    modifier = Modifier.testTag("student_open_change_password")
                                )
                            },
                            { shape ->
                                SettingsSwitchItem(
                                    headline = copy.biometricUnlock,
                                    supportingText = if (canUseDeviceLock) copy.biometricSubtitle else copy.biometricUnavailable,
                                    leadingIcon = Icons.Rounded.Fingerprint,
                                    checked = biometricEnabled && canUseDeviceLock,
                                    enabled = canUseDeviceLock,
                                    onCheckedChange = { enabled ->
                                        lastFailedAction = { viewModel.setBiometricUnlockEnabled(enabled) }
                                        viewModel.setBiometricUnlockEnabled(enabled)
                                    },
                                    colors = colors,
                                    accentColor = beltAccent.accentText,
                                    shape = shape,
                                    copy = copy,
                                    switchTestTag = "settings_biometric_switch"
                                )
                            },
                            { shape ->
                                SettingsItem(
                                    headline = copy.telegram,
                                    supportingText = if (telegramLinked) {
                                        copy.telegramLinkedAs(telegramUsername.ifBlank { "linked" })
                                    } else {
                                        copy.telegramNotLinked
                                    },
                                    leadingIcon = Icons.AutoMirrored.Rounded.Send,
                                    colors = colors,
                                    shape = shape,
                                    trailing = if (!telegramLinked) {
                                        {
                                            TextButton(
                                                onClick = {
                                                    runCatching {
                                                        context.startActivity(
                                                            Intent(Intent.ACTION_VIEW, Uri.parse(SETTINGS_TELEGRAM_BOT_URL))
                                                        )
                                                    }
                                                },
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                modifier = Modifier.testTag("settings_telegram_link_button")
                                            ) {
                                                Text(
                                                    text = copy.telegramLinkAction,
                                                    style = androidx.compose.material3.MaterialTheme.typography.labelLarge.copy(
                                                        fontWeight = FontWeight.SemiBold
                                                    ),
                                                    color = beltAccent.accentText
                                                )
                                            }
                                        }
                                    } else null,
                                    onClick = if (!telegramLinked) {
                                        {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, Uri.parse(SETTINGS_TELEGRAM_BOT_URL))
                                                )
                                            }
                                        }
                                    } else null,
                                    modifier = Modifier.testTag("settings_telegram_row")
                                )
                            }
                        )
                    )
                }

                // (c) Appearance & language
                Column {
                    SettingsSectionHeader(
                        title = copy.sectionAppearance,
                        accentColor = beltAccent.accentText
                    )
                    SettingsGroup(
                        items = listOf(
                            { shape ->
                                SettingsItem(
                                    headline = copy.theme,
                                    supportingText = copy.themeLabel(currentThemeMode),
                                    leadingIcon = Icons.Rounded.Palette,
                                    colors = colors,
                                    shape = shape,
                                    showChevron = true,
                                    onClick = { showThemeDialog = true },
                                    modifier = Modifier.testTag("student_theme_mode_card")
                                )
                            },
                            { shape ->
                                SettingsItem(
                                    headline = copy.language,
                                    supportingText = currentLanguage.nativeLabel,
                                    leadingIcon = Icons.Rounded.Language,
                                    colors = colors,
                                    shape = shape,
                                    showChevron = true,
                                    onClick = { showLanguageSheet = true },
                                    modifier = Modifier.testTag("student_language_toggle")
                                )
                            },
                            { shape ->
                                SettingsSwitchItem(
                                    headline = copy.ethiopianCalendar,
                                    supportingText = if (ethEnabled) {
                                        copy.ethiopianCalendarPreview(cal.formattedDate)
                                    } else {
                                        copy.ethiopianCalendarOff
                                    },
                                    leadingIcon = Icons.Rounded.CalendarMonth,
                                    checked = ethEnabled,
                                    onCheckedChange = { enabled ->
                                        lastFailedAction = { viewModel.toggleEthiopianCalendar(enabled) }
                                        viewModel.toggleEthiopianCalendar(enabled)
                                    },
                                    colors = colors,
                                    accentColor = beltAccent.accentText,
                                    shape = shape,
                                    copy = copy,
                                    switchTestTag = "settings_ethiopian_calendar_switch"
                                )
                            }
                        )
                    )
                }

                // (d) Notifications
                Column(modifier = Modifier.testTag("student_notification_prefs_card")) {
                    SettingsSectionHeader(
                        title = copy.sectionNotifications,
                        accentColor = beltAccent.accentText
                    )
                    if (!osNotificationsEnabled) {
                        SettingsPermissionBanner(
                            title = copy.notifBannerTitle,
                            actionLabel = copy.notifBannerAction,
                            colors = colors,
                            onOpenSettings = ::openAppNotificationSettings,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                    }
                    val childrenEnabled = notifPrefs.masterEnabled
                    SettingsGroup(
                        items = listOf(
                            { shape ->
                                SettingsSwitchItem(
                                    headline = copy.allowNotifications,
                                    supportingText = copy.allowNotificationsSubtitle,
                                    leadingIcon = Icons.Rounded.Notifications,
                                    checked = notifPrefs.masterEnabled,
                                    onCheckedChange = { enabled ->
                                        val updated = notifPrefs.copy(masterEnabled = enabled)
                                        lastFailedAction = { viewModel.updateNotificationPreferences(updated) }
                                        viewModel.updateNotificationPreferences(updated)
                                    },
                                    colors = colors,
                                    accentColor = beltAccent.accentText,
                                    shape = shape,
                                    copy = copy,
                                    switchTestTag = "notif_pref_master_switch"
                                )
                            },
                            { shape ->
                                SettingsSwitchItem(
                                    headline = copy.notifPayments,
                                    supportingText = copy.notifPaymentsSubtitle,
                                    leadingIcon = Icons.Rounded.Payments,
                                    leadingIndent = 16.dp,
                                    checked = notifPrefs.paymentReminders,
                                    enabled = childrenEnabled,
                                    onCheckedChange = { enabled ->
                                        val updated = notifPrefs.copy(paymentReminders = enabled)
                                        lastFailedAction = { viewModel.updateNotificationPreferences(updated) }
                                        viewModel.updateNotificationPreferences(updated)
                                    },
                                    colors = colors,
                                    accentColor = beltAccent.accentText,
                                    shape = shape,
                                    copy = copy,
                                    switchTestTag = "notif_pref_payments_switch"
                                )
                            },
                            { shape ->
                                SettingsSwitchItem(
                                    headline = copy.notifExams,
                                    supportingText = copy.notifExamsSubtitle,
                                    leadingIcon = Icons.Rounded.School,
                                    leadingIndent = 16.dp,
                                    checked = notifPrefs.examAlerts,
                                    enabled = childrenEnabled,
                                    onCheckedChange = { enabled ->
                                        val updated = notifPrefs.copy(examAlerts = enabled)
                                        lastFailedAction = { viewModel.updateNotificationPreferences(updated) }
                                        viewModel.updateNotificationPreferences(updated)
                                    },
                                    colors = colors,
                                    accentColor = beltAccent.accentText,
                                    shape = shape,
                                    copy = copy,
                                    switchTestTag = "notif_pref_exams_switch"
                                )
                            },
                            { shape ->
                                SettingsSwitchItem(
                                    headline = copy.notifSchedule,
                                    supportingText = copy.notifScheduleSubtitle,
                                    leadingIcon = Icons.AutoMirrored.Rounded.EventNote,
                                    leadingIndent = 16.dp,
                                    checked = notifPrefs.scheduleUpdates,
                                    enabled = childrenEnabled,
                                    onCheckedChange = { enabled ->
                                        val updated = notifPrefs.copy(scheduleUpdates = enabled)
                                        lastFailedAction = { viewModel.updateNotificationPreferences(updated) }
                                        viewModel.updateNotificationPreferences(updated)
                                    },
                                    colors = colors,
                                    accentColor = beltAccent.accentText,
                                    shape = shape,
                                    copy = copy,
                                    switchTestTag = "notif_pref_schedule_switch"
                                )
                            },
                            { shape ->
                                SettingsSwitchItem(
                                    headline = copy.notifAnnouncements,
                                    supportingText = copy.notifAnnouncementsSubtitle,
                                    leadingIcon = Icons.Rounded.Campaign,
                                    leadingIndent = 16.dp,
                                    checked = notifPrefs.academyAnnouncements,
                                    enabled = childrenEnabled,
                                    onCheckedChange = { enabled ->
                                        val updated = notifPrefs.copy(academyAnnouncements = enabled)
                                        lastFailedAction = { viewModel.updateNotificationPreferences(updated) }
                                        viewModel.updateNotificationPreferences(updated)
                                    },
                                    colors = colors,
                                    accentColor = beltAccent.accentText,
                                    shape = shape,
                                    copy = copy,
                                    switchTestTag = "notif_pref_announcements_switch"
                                )
                            },
                            { shape ->
                                SettingsItem(
                                    headline = copy.moreNotificationOptions,
                                    leadingIcon = Icons.Rounded.Tune,
                                    colors = colors,
                                    shape = shape,
                                    showExternalLink = true,
                                    onClick = ::openAppNotificationSettings,
                                    modifier = Modifier.testTag("settings_more_notification_options")
                                )
                            }
                        )
                    )
                }

                // (e) Support & about
                Column(modifier = Modifier.testTag("student_support_legal_card")) {
                    SettingsSectionHeader(
                        title = copy.sectionSupport,
                        accentColor = beltAccent.accentText
                    )
                    val connectionText = if (isOnline) copy.onlineLabel else copy.offlineLabel
                    SettingsGroup(
                        items = listOf(
                            { shape ->
                                SettingsItem(
                                    headline = copy.helpCentre,
                                    leadingIcon = Icons.AutoMirrored.Rounded.HelpOutline,
                                    colors = colors,
                                    shape = shape,
                                    showChevron = true,
                                    onClick = { activeInfoSheet = AccountInfoSheetType.HELP_CENTRE },
                                    modifier = Modifier.testTag("student_help_centre_button")
                                )
                            },
                            { shape ->
                                SettingsItem(
                                    headline = copy.contactSupport,
                                    supportingText = copy.contactSupportSubtitle,
                                    leadingIcon = Icons.Rounded.SupportAgent,
                                    colors = colors,
                                    shape = shape,
                                    showChevron = true,
                                    onClick = { showContactSheet = true },
                                    modifier = Modifier.testTag("settings_contact_support_button")
                                )
                            },
                            { shape ->
                                SettingsItem(
                                    headline = copy.privacyPolicy,
                                    leadingIcon = Icons.Rounded.PrivacyTip,
                                    colors = colors,
                                    shape = shape,
                                    showExternalLink = true,
                                    onClick = { activeInfoSheet = AccountInfoSheetType.PRIVACY_POLICY },
                                    modifier = Modifier.testTag("student_privacy_policy_button")
                                )
                            },
                            { shape ->
                                SettingsItem(
                                    headline = copy.termsConditions,
                                    leadingIcon = Icons.Rounded.Description,
                                    colors = colors,
                                    shape = shape,
                                    showExternalLink = true,
                                    onClick = { activeInfoSheet = AccountInfoSheetType.TERMS_CONDITIONS },
                                    modifier = Modifier.testTag("student_terms_conditions_button")
                                )
                            },
                            { shape ->
                                SettingsItem(
                                    headline = copy.appVersion,
                                    supportingText = copy.appVersionValue(
                                        BuildConfig.VERSION_NAME,
                                        BuildConfig.VERSION_CODE,
                                        connectionText
                                    ),
                                    leadingIcon = Icons.Rounded.Info,
                                    colors = colors,
                                    shape = shape,
                                    onClick = {
                                        copyToClipboard(
                                            "App Version",
                                            "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                                            copy.versionCopied
                                        )
                                    },
                                    onLongClick = ::shareDiagnostics,
                                    modifier = Modifier.testTag("settings_app_version_row")
                                )
                            }
                        )
                    )
                }

                // (f) Session & danger zone (visually quieter)
                Column {
                    SettingsSectionHeader(
                        title = copy.sectionSession,
                        accentColor = colors.inkMuted
                    )
                    SettingsGroup(
                        items = listOf(
                            { shape ->
                                SettingsDangerRow(
                                    label = copy.signOut,
                                    leadingIcon = Icons.AutoMirrored.Rounded.Logout,
                                    colors = colors,
                                    shape = shape,
                                    onClick = { showLogoutDialog = true },
                                    modifier = Modifier.testTag("student_logout_button")
                                )
                            },
                            { shape ->
                                SettingsDangerRow(
                                    label = copy.deleteAccount,
                                    colors = colors,
                                    shape = shape,
                                    onClick = { showDeleteDialog = true },
                                    modifier = Modifier.testTag("settings_delete_account_button")
                                )
                            }
                        )
                    )
                }

                val footerFont = if (currentLanguage == AcademyLanguage.AM) {
                    NotoSansEthiopicFontFamily
                } else {
                    DojoProfileType.caption.fontFamily
                }
                Text(
                    text = copy.footer,
                    style = DojoProfileType.caption.copy(
                        fontFamily = footerFont,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    ),
                    color = colors.inkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 16.dp)
                )
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}
