package com.example.ui.screens.student

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.core.calendar.EthiopianCalendarHelper
import com.example.core.i18n.AcademyLanguage
import com.example.core.i18n.AcademyThemeMode
import com.example.core.i18n.LocalAcademyText
import com.example.core.network.AdminSession
import com.example.ui.components.AcademyConfirmDialog
import com.example.ui.components.SettingsGroupCard
import com.example.ui.components.SettingsIconTile
import com.example.ui.components.SettingsInsetRow
import com.example.ui.components.SettingsInsetSwitchRow
import com.example.ui.components.SettingsRowDivider
import com.example.ui.components.SettingsSectionLabel
import com.example.ui.components.SettingsSegmentOption
import com.example.ui.components.SettingsSegmentedControl
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.JetBrainsMonoFontFamily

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
    val currentLanguage = AcademyLanguage.fromCode(langCode)
    val currentThemeMode = AcademyThemeMode.fromCode(themeModeCode)
    val text = LocalAcademyText.current
    val colors = AcademyTheme.colors
    var showLogoutDialog by remember { mutableStateOf(false) }
    var activeInfoSheet by remember { mutableStateOf<AccountInfoSheetType?>(null) }

    if (showLogoutDialog) {
        AcademyConfirmDialog(
            title = "${text.signOut}?",
            message = "You will be signed out of this device.",
            confirmLabel = text.signOut,
            destructive = true,
            onConfirm = {
                showLogoutDialog = false
                viewModel.logout()
            },
            onDismiss = { showLogoutDialog = false },
            confirmTestTag = "student_confirm_logout_button"
        )
    }

    activeInfoSheet?.let { sheet ->
        AccountSupportModalSheet(
            sheetType = sheet,
            onDismiss = { activeInfoSheet = null }
        )
    }

    val fullName = state.portalData?.student?.fullName?.takeIf { it.isNotBlank() && it != "Unnamed Student" }
        ?: session.displayName
    val studentId = session.studentId.ifBlank { session.email }
    val cal = state.ethiopianCalendar ?: EthiopianCalendarHelper.today()
    val healthy = state.healthStatus?.isHealthy == true

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.pageBackground)
    ) {
        StudentTopBar(
            eyebrow = "PREFERENCES",
            title = text.accountSettings,
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // SECURITY Section (no duplicated Profile/Belt links!)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SettingsSectionLabel("Account & Security")
                    SettingsGroupCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "ID $studentId",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = colors.goldChipBg
                            ) {
                                Text(
                                    text = "STUDENT",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = colors.goldChipFg,
                                    modifier = Modifier
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                        .testTag("student_account_role_badge")
                                )
                            }
                        }
                        SettingsRowDivider(startIndentDp = 16)
                        SettingsInsetRow(
                            icon = Icons.Default.LockReset,
                            iconBg = colors.surfaceSubtle,
                            iconTint = colors.brandHeading,
                            title = text.changePasswordLabel,
                            subtitle = "Update login password",
                            onClick = onOpenChangePassword,
                            modifier = Modifier.testTag("student_open_change_password")
                        )
                    }
                }

                // PREFERENCES Section (Spotify / Material 3 Expressive Segmented Controls)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SettingsSectionLabel("Preferences")
                    SettingsGroupCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("student_theme_mode_card"),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SettingsIconTile(
                                    icon = Icons.Default.DarkMode,
                                    containerColor = colors.goldChipBg,
                                    iconTint = colors.goldChipFg,
                                    contentDescription = text.appearanceTitle
                                )
                                Column {
                                    Text(
                                        text = text.appearanceTitle,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = currentThemeMode.label(currentLanguage),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                            SettingsSegmentedControl(
                                options = AcademyThemeMode.entries.map { mode ->
                                    SettingsSegmentOption(
                                        label = mode.label(currentLanguage),
                                        testTag = "student_theme_mode_${mode.code}"
                                    )
                                },
                                selectedIndex = AcademyThemeMode.entries.indexOf(currentThemeMode).coerceAtLeast(0),
                                onSelect = { idx -> viewModel.setThemeMode(AcademyThemeMode.entries[idx].code) }
                            )
                        }

                        SettingsRowDivider()

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("student_language_toggle"),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SettingsIconTile(
                                    icon = Icons.Default.Language,
                                    containerColor = colors.infoBg,
                                    iconTint = colors.infoFg,
                                    contentDescription = text.languageLabel
                                )
                                Column {
                                    Text(
                                        text = text.languageLabel,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = currentLanguage.nativeLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                            SettingsSegmentedControl(
                                options = AcademyLanguage.entries.map { lang ->
                                    SettingsSegmentOption(
                                        label = lang.nativeLabel,
                                        testTag = "student_lang_${lang.code}"
                                    )
                                },
                                selectedIndex = AcademyLanguage.entries.indexOf(currentLanguage).coerceAtLeast(0),
                                onSelect = { idx -> viewModel.toggleLanguage(AcademyLanguage.entries[idx].code) }
                            )
                        }

                        SettingsRowDivider()

                        SettingsInsetSwitchRow(
                            icon = Icons.Default.CalendarMonth,
                            iconBg = colors.successBg,
                            iconTint = colors.successFg,
                            title = text.ethiopianCalendar,
                            subtitle = if (ethEnabled) cal.formattedDate else "Gregorian only",
                            checked = ethEnabled,
                            onCheckedChange = viewModel::toggleEthiopianCalendar
                        )
                    }
                }

                // NOTIFICATIONS Section
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SettingsSectionLabel("Notifications")
                    SettingsGroupCard(modifier = Modifier.testTag("student_notification_prefs_card")) {
                        SettingsInsetSwitchRow(
                            icon = Icons.Default.Payments,
                            iconBg = colors.successBg,
                            iconTint = colors.successFg,
                            title = "Payments",
                            subtitle = "Monthly fee & verification",
                            checked = notifPrefs.paymentReminders,
                            onCheckedChange = { viewModel.updateNotificationPreferences(notifPrefs.copy(paymentReminders = it)) },
                            switchTestTag = "notif_pref_payments_switch"
                        )
                        SettingsRowDivider()
                        SettingsInsetSwitchRow(
                            icon = Icons.Default.Quiz,
                            iconBg = colors.infoBg,
                            iconTint = colors.infoFg,
                            title = "Exams & Results",
                            subtitle = "Upcoming tests & scores",
                            checked = notifPrefs.examAlerts,
                            onCheckedChange = { viewModel.updateNotificationPreferences(notifPrefs.copy(examAlerts = it)) },
                            switchTestTag = "notif_pref_exams_switch"
                        )
                        SettingsRowDivider()
                        SettingsInsetSwitchRow(
                            icon = Icons.Default.CalendarMonth,
                            iconBg = colors.goldChipBg,
                            iconTint = colors.goldChipFg,
                            title = "Schedule Updates",
                            subtitle = "Class time changes",
                            checked = notifPrefs.scheduleUpdates,
                            onCheckedChange = { viewModel.updateNotificationPreferences(notifPrefs.copy(scheduleUpdates = it)) },
                            switchTestTag = "notif_pref_schedule_switch"
                        )
                        SettingsRowDivider()
                        SettingsInsetSwitchRow(
                            icon = Icons.Default.Campaign,
                            iconBg = colors.warningBg,
                            iconTint = colors.warningFg,
                            title = "Announcements",
                            subtitle = "Academy notices",
                            checked = notifPrefs.academyAnnouncements,
                            onCheckedChange = { viewModel.updateNotificationPreferences(notifPrefs.copy(academyAnnouncements = it)) },
                            switchTestTag = "notif_pref_announcements_switch"
                        )
                    }
                }

                // SUPPORT & ABOUT Section
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SettingsSectionLabel("Support & About")
                    SettingsGroupCard(modifier = Modifier.testTag("student_support_legal_card")) {
                        SettingsInsetRow(
                            icon = Icons.Default.SupportAgent,
                            iconBg = colors.infoBg,
                            iconTint = colors.infoFg,
                            title = text.helpCentre,
                            onClick = { activeInfoSheet = AccountInfoSheetType.HELP_CENTRE },
                            modifier = Modifier.testTag("student_help_centre_button")
                        )
                        SettingsRowDivider()
                        SettingsInsetRow(
                            icon = Icons.Default.PrivacyTip,
                            iconBg = colors.surfaceSubtle,
                            iconTint = colors.brandHeading,
                            title = text.privacyPolicy,
                            onClick = { activeInfoSheet = AccountInfoSheetType.PRIVACY_POLICY },
                            modifier = Modifier.testTag("student_privacy_policy_button")
                        )
                        SettingsRowDivider()
                        SettingsInsetRow(
                            icon = Icons.Default.Gavel,
                            iconBg = colors.surfaceSubtle,
                            iconTint = colors.brandHeading,
                            title = text.termsConditions,
                            onClick = { activeInfoSheet = AccountInfoSheetType.TERMS_CONDITIONS },
                            modifier = Modifier.testTag("student_terms_conditions_button")
                        )
                        SettingsRowDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .padding(horizontal = 16.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SettingsIconTile(
                                icon = Icons.Default.CloudDone,
                                containerColor = if (healthy) colors.successBg else colors.errorBg,
                                iconTint = if (healthy) colors.successFg else colors.errorFg
                            )
                            Text(
                                text = "Academy Server",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (healthy) colors.successBg else colors.errorBg
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (healthy) colors.successFg else colors.errorFg,
                                        modifier = Modifier.size(6.dp)
                                    ) {}
                                    Text(
                                        text = if (healthy) text.onlineStatus else text.offlineStatus,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (healthy) colors.successFg else colors.errorFg
                                    )
                                }
                            }
                        }
                    }
                }

                // Tonal Sign Out Action (Revolut / Airbnb Style)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.errorBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showLogoutDialog = true }
                        .testTag("student_logout_button")
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            tint = colors.errorFg,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = text.signOut,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.errorFg
                        )
                    }
                }

                Text(
                    text = "Biruk Taekwondo Academy • v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                )
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}
