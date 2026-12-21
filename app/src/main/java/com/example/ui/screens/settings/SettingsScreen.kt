package com.example.ui.screens.settings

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.core.i18n.AcademyLanguage
import com.example.core.i18n.AcademyThemeMode
import com.example.core.i18n.LocalAcademyText
import com.example.core.network.AdminSession
import com.example.ui.components.AcademyCompactHeader
import com.example.ui.components.AcademyIconButton
import com.example.ui.components.AcademyLogoBadge
import com.example.ui.components.SettingsGroupCard
import com.example.ui.components.SettingsIconTile
import com.example.ui.components.SettingsInsetRow
import com.example.ui.components.SettingsInsetSwitchRow
import com.example.ui.components.SettingsRowDivider
import com.example.ui.components.SettingsSectionLabel
import com.example.ui.components.SettingsSegmentOption
import com.example.ui.components.SettingsSegmentedControl
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.PureWhite

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    session: AdminSession,
    onOpenApplications: () -> Unit = {},
    onOpenPaymentReview: () -> Unit = {},
    onOpenFeeSettings: () -> Unit = {},
    onOpenAdminExams: () -> Unit = {},
    onOpenBankAccounts: () -> Unit = {},
    onOpenBulkImport: () -> Unit = {},
    onOpenAttendanceMgmt: () -> Unit = {},
    onOpenBeltMgmt: () -> Unit = {},
    onOpenStaffMgmt: () -> Unit = {},
    onOpenScheduleMgmt: () -> Unit = {},
    onOpenReports: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val ethiopianEnabled by viewModel.ethiopianCalendarEnabled.collectAsStateWithLifecycle()
    val langCode by viewModel.languageCode.collectAsStateWithLifecycle()
    val themeModeCode by viewModel.themeMode.collectAsStateWithLifecycle()
    val currentLanguage = AcademyLanguage.fromCode(langCode)
    val currentThemeMode = AcademyThemeMode.fromCode(themeModeCode)
    val text = LocalAcademyText.current
    val colors = AcademyTheme.colors
    var showLogoutDialog by remember { mutableStateOf(false) }
    var rolesExpanded by remember { mutableStateOf(false) }
    val clipboardManager = LocalClipboardManager.current
    var copiedPairText by remember { mutableStateOf<String?>(null) }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            shape = RoundedCornerShape(22.dp),
            containerColor = colors.cardSurface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { Text("${text.signOut}?", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)) },
            text = {
                Text(
                    text = "Your session will be cleared from this device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        viewModel.logout()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = PureWhite),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(text.signOut, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showLogoutDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }

    val healthy = state.healthStatus?.isHealthy == true
    val cal = state.ethiopianCalendar

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.pageBackground)
    ) {
        AcademyCompactHeader(
            eyebrow = "ADMINISTRATION",
            title = text.navSettings,
            actions = {
                AcademyIconButton(
                    onClick = viewModel::refresh,
                    icon = Icons.Default.Refresh,
                    contentDescription = "Refresh settings"
                )
            }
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
                // Staff Identity Card (Revolut-style)
                SettingsGroupCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(colors.goldChipBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = null,
                                tint = colors.goldChipFg,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = session.displayName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = session.email,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.goldChipBg
                        ) {
                            Text(
                                text = session.resolvedRole().apiLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = colors.goldChipFg,
                                modifier = Modifier
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                    .testTag("settings_role_badge")
                            )
                        }
                    }
                }

                // OPERATIONS Section (clean grouped inset rows, zero nested card clutter)
                val operations = buildList<Triple<String, Pair<androidx.compose.ui.graphics.vector.ImageVector, String>, () -> Unit>> {
                    if (state.permissions.canReviewApplications) add(Triple("settings_open_applications", Icons.Default.HowToReg to "Applications Queue", onOpenApplications))
                    if (state.permissions.canReviewPayments) add(Triple("settings_open_payments", Icons.Default.ReceiptLong to "Payment Verification", onOpenPaymentReview))
                    if (state.permissions.canManageExams) add(Triple("settings_open_exams", Icons.Default.Quiz to "Online Exams", onOpenAdminExams))
                    if (state.permissions.canRecordAttendance) add(Triple("settings_open_attendance", Icons.Default.FactCheck to "Attendance", onOpenAttendanceMgmt))
                    if (state.permissions.canManageBelts) add(Triple("settings_open_belts", Icons.Default.MilitaryTech to "Belt Promotions", onOpenBeltMgmt))
                    if (state.permissions.canManageSchedule || state.permissions.canRecordAttendance) {
                        add(Triple("settings_open_schedule", Icons.Default.CalendarMonth to "Timetable", onOpenScheduleMgmt))
                    }
                    if (state.permissions.canManageStaff) add(Triple("settings_open_staff", Icons.Default.Badge to "Staff & Coaches", onOpenStaffMgmt))
                    if (state.permissions.canViewReports) add(Triple("settings_open_reports", Icons.Default.Analytics to "Reports & Audit", onOpenReports))
                    if (state.permissions.canManageFeeSettings) {
                        add(Triple("settings_open_bank_accounts", Icons.Default.AccountBalance to "Bank Accounts", onOpenBankAccounts))
                        add(Triple("settings_open_fees", Icons.Default.Payments to "Fee Settings", onOpenFeeSettings))
                    }
                    if (state.permissions.canRegisterStudents) add(Triple("settings_open_bulk_import", Icons.Default.UploadFile to "Bulk Import", onOpenBulkImport))
                }
                if (operations.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SettingsSectionLabel(text.academyOperationsTitle)
                        SettingsGroupCard(modifier = Modifier.testTag("settings_management_hub_card")) {
                            operations.forEachIndexed { index, (tag, meta, action) ->
                                SettingsInsetRow(
                                    icon = meta.first,
                                    iconBg = if (index % 2 == 0) colors.goldChipBg else colors.infoBg,
                                    iconTint = if (index % 2 == 0) colors.goldChipFg else colors.infoFg,
                                    title = meta.second,
                                    onClick = action,
                                    modifier = Modifier.testTag(tag)
                                )
                                if (index < operations.lastIndex) SettingsRowDivider()
                            }
                        }
                    }
                }

                // PREFERENCES Section (Modern Segmented Controls)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SettingsSectionLabel("Preferences")
                    SettingsGroupCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("settings_theme_mode_card"),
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
                                        testTag = "settings_theme_mode_${mode.code}"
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
                                .testTag("settings_language_toggle"),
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
                                        testTag = "settings_lang_${lang.code}"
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
                            subtitle = when {
                                !ethiopianEnabled -> "Gregorian only"
                                cal != null -> cal.formattedDate
                                state.calendarError != null -> state.calendarError
                                else -> "Active"
                            },
                            checked = ethiopianEnabled,
                            onCheckedChange = viewModel::toggleEthiopianCalendar,
                            switchTestTag = "ethiopian_calendar_switch"
                        )
                    }
                }

                // INTEGRATIONS Section (Telegram Pairing)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SettingsSectionLabel("Integrations")
                    SettingsGroupCard(modifier = Modifier.testTag("telegram_admin_access_card")) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SettingsIconTile(
                                    icon = Icons.Default.Send,
                                    containerColor = colors.infoBg,
                                    iconTint = colors.infoFg
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Admin Telegram",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = "@BirukTaekwondoAcademyBot",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = colors.textSecondary
                                    )
                                }
                            }

                            if (!state.permissions.canPairAdminTelegram) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = colors.surfaceSubtle,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("telegram_pair_restricted_notice")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Default.Lock, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = "Only ADMIN accounts can generate pairing codes.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                }
                            } else {
                                if (!state.pairCodeError.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = colors.errorBg,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("telegram_pair_error")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = colors.errorFg, modifier = Modifier.size(18.dp))
                                            Text(state.pairCodeError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = colors.errorFg)
                                        }
                                    }
                                }

                                val pairCode = state.telegramPairCode
                                if (pairCode != null) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = NavyDeep,
                                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("telegram_pair_result_card")
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "ONE-TIME PAIRING CODE",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = GoldBright
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = pairCode.code,
                                                    style = MaterialTheme.typography.headlineSmall.copy(
                                                        fontFamily = JetBrainsMonoFontFamily,
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = PureWhite,
                                                    modifier = Modifier.testTag("telegram_pair_code_text")
                                                )
                                                IconButton(
                                                    onClick = {
                                                        clipboardManager.setText(AnnotatedString(pairCode.code))
                                                        copiedPairText = "Code ${pairCode.code} copied"
                                                    },
                                                    modifier = Modifier.testTag("copy_pair_code_button")
                                                ) {
                                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy pairing code", tint = GoldBright)
                                                }
                                            }
                                            val expiryLine = when {
                                                pairCode.expiresAt.isNotBlank() -> "Expires: ${pairCode.expiresAt}"
                                                pairCode.expiresInSeconds != null -> "Valid ${(pairCode.expiresInSeconds / 60L).coerceAtLeast(1L)} min"
                                                else -> "Single-use code"
                                            }
                                            Text(
                                                text = expiryLine,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = GoldBright,
                                                modifier = Modifier.testTag("telegram_pair_expiry_text")
                                            )
                                            TextButton(
                                                onClick = {
                                                    val command = "ADMIN ${pairCode.code}"
                                                    clipboardManager.setText(AnnotatedString(command))
                                                    copiedPairText = "Copied \"$command\""
                                                },
                                                modifier = Modifier.testTag("copy_pair_command_button")
                                            ) {
                                                Icon(Icons.Default.ContentCopy, contentDescription = null, tint = GoldBright, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Copy \"ADMIN ${pairCode.code}\"", color = GoldBright)
                                            }
                                        }
                                    }
                                    if (!copiedPairText.isNullOrBlank()) {
                                        Text(copiedPairText.orEmpty(), style = MaterialTheme.typography.labelMedium, color = colors.successFg)
                                    }
                                }

                                Button(
                                    onClick = {
                                        copiedPairText = null
                                        viewModel.generateTelegramPairCode()
                                    },
                                    enabled = !state.isGeneratingPairCode,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (colors.isDark) NavyElevated else NavyDeep,
                                        contentColor = GoldBright
                                    ),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("generate_telegram_pair_code_button")
                                ) {
                                    if (state.isGeneratingPairCode) {
                                        CircularProgressIndicator(color = GoldPrimary, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Generating…")
                                    } else {
                                        Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = if (state.telegramPairCode == null) "Generate Code" else "New Code",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // ACCESS CONTROL Section (Collapsible so Settings stays sleek and scannable!)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SettingsSectionLabel("Security & System")
                    SettingsGroupCard(modifier = Modifier.testTag("settings_rbac_matrix_card")) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .clickable { rolesExpanded = !rolesExpanded }
                                .padding(horizontal = 16.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SettingsIconTile(
                                icon = Icons.Default.Security,
                                containerColor = colors.surfaceSubtle,
                                iconTint = colors.brandHeading
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Role Permissions",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "7 academy roles",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                            Icon(
                                imageVector = if (rolesExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (rolesExpanded) "Collapse roles" else "Expand roles",
                                tint = colors.textSecondary
                            )
                        }
                        AnimatedVisibility(visible = rolesExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                HorizontalDivider(color = colors.divider.copy(alpha = 0.72f))
                                RoleSummaryLine("ADMIN", "Full academy control, staff, fees, exams & audit")
                                RoleSummaryLine("MASTER", "Attendance, belts, exams, schedule & reports")
                                RoleSummaryLine("COACH", "Attendance, roster & announcements")
                                RoleSummaryLine("ACCOUNTANT", "Payment review, banks, fees & reports")
                                RoleSummaryLine("REGISTRAR", "Enrollment & directory")
                                RoleSummaryLine("STUDENT", "Own portal, progress & fee payments")
                                RoleSummaryLine("PARENT", "Linked student read-only access")
                            }
                        }

                        SettingsRowDivider()

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .padding(horizontal = 16.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AcademyLogoBadge(size = 36.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Biruk Taekwondo Academy",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Admin Console",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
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

                // Tonal Sign Out Button
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.errorBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showLogoutDialog = true }
                        .testTag("settings_logout_button")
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
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun RoleSummaryLine(role: String, summary: String) {
    val colors = AcademyTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = role,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = colors.brandHeading,
            modifier = Modifier.width(84.dp)
        )
        Text(
            text = summary,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            modifier = Modifier.weight(1f)
        )
    }
}
