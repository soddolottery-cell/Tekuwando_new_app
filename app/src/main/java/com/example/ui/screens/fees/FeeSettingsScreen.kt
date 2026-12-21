package com.example.ui.screens.fees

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.network.FeeAuditEntry
import com.example.ui.components.AcademyCompactHeader
import com.example.ui.components.AcademyIconButton
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateCard
import com.example.ui.components.SuccessBanner
import com.example.ui.components.formatCurrency
import com.example.core.network.AnnouncementTimeUtils
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.PureWhite
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeeSettingsScreen(
    viewModel: FeeSettingsViewModel
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = AcademyTheme.colors
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var showEffectiveDatePicker by remember { mutableStateOf(false) }
    var showCancelConfirmDialog by remember { mutableStateOf(false) }

    if (showCancelConfirmDialog) {
        val pending = state.settings?.pendingChange
        AlertDialog(
            onDismissRequest = { showCancelConfirmDialog = false },
            shape = RoundedCornerShape(22.dp),
            containerColor = colors.cardSurface,
            titleContentColor = colors.brandHeading,
            textContentColor = colors.textPrimary,
            title = {
                Text(
                    text = "Cancel Pending Fee Change?",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                val amountText = pending?.let {
                    formatCurrency(it.newFee, state.settings?.currency ?: "ETB")
                } ?: "this scheduled fee"
                Text(
                    text = "This will cancel the scheduled change to $amountText effective ${pending?.effectiveDate.orEmpty()}.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textPrimary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCancelConfirmDialog = false
                        viewModel.cancelPendingChange()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ErrorRed,
                        contentColor = PureWhite
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("confirm_cancel_pending_fee_button")
                ) {
                    Text("Yes, Cancel", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showCancelConfirmDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Keep Schedule", color = colors.textSecondary)
                }
            }
        )
    }

    if (showEffectiveDatePicker) {
        val addisTz = remember { TimeZone.getTimeZone("Africa/Addis_Ababa") }
        val todayEndUtcMillis = remember {
            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                val localToday = Calendar.getInstance(addisTz)
                set(
                    localToday.get(Calendar.YEAR),
                    localToday.get(Calendar.MONTH),
                    localToday.get(Calendar.DAY_OF_MONTH),
                    23, 59, 59
                )
                set(Calendar.MILLISECOND, 999)
            }
            cal.timeInMillis
        }

        val datePickerState = rememberDatePickerState(
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    return utcTimeMillis > todayEndUtcMillis
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { showEffectiveDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                                timeZone = TimeZone.getTimeZone("UTC")
                            }
                            viewModel.onEffectiveDateChange(fmt.format(Date(millis)))
                        }
                        showEffectiveDatePicker = false
                    }
                ) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { showEffectiveDatePicker = false }) { Text("Cancel") }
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
            eyebrow = "MEMBERSHIP BILLING",
            title = "Fee Settings",
            actions = {
                AcademyIconButton(
                    onClick = viewModel::loadFeeSettings,
                    icon = Icons.Default.Refresh,
                    contentDescription = "Refresh fee settings",
                    modifier = Modifier.testTag("fees_refresh_button")
                )
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when {
                state.isLoading && state.settings == null -> {
                    LoadingStateCard("Loading membership fee settings…")
                }

                state.errorMessage != null && state.settings == null -> {
                    ErrorStateCard(
                        message = state.errorMessage!!,
                        onRetry = viewModel::loadFeeSettings
                    )
                }

                state.settings != null -> {
                    val settings = state.settings!!
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        AnimatedVisibility(visible = !state.successMessage.isNullOrBlank()) {
                            SuccessBanner(message = state.successMessage.orEmpty())
                        }

                        AnimatedVisibility(visible = !state.errorMessage.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.errorBg,
                                border = BorderStroke(1.dp, colors.errorFg.copy(alpha = 0.3f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("fee_error_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = colors.errorFg)
                                    Text(
                                        text = state.errorMessage.orEmpty(),
                                        color = colors.errorFg,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (state.feeValidationError == null && state.dateValidationError == null) {
                                        TextButton(
                                            onClick = viewModel::loadFeeSettings,
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("fee_retry_button")
                                        ) {
                                            Text("Retry", color = colors.errorFg, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        // Current Monthly Fee Card with Admin Audit Info
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = NavyDeep),
                            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.28f)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Brush.linearGradient(listOf(NavyElevated, NavyDeep)))
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "CURRENT MONTHLY TRAINING FEE",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = GoldBright
                                )
                                Text(
                                    text = formatCurrency(settings.currentFee, settings.currency),
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = PureWhite,
                                    modifier = Modifier.testTag("current_monthly_fee_text")
                                )
                                val ethCal = state.ethiopianCalendar
                                if (ethCal != null) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = NavyElevated,
                                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.4f))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CalendarMonth,
                                                contentDescription = null,
                                                tint = GoldBright,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "Current Ethiopian Period: ${ethCal.monthName.ifBlank { ethCal.formattedDate }} ${ethCal.year ?: ""}".trim(),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = GoldBright,
                                                modifier = Modifier.testTag("fee_ethiopian_period_text")
                                            )
                                        }
                                    }
                                }
                                if (settings.updatedBy.isNotBlank() || settings.updatedAt.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = NavyElevated
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AdminPanelSettings,
                                                contentDescription = null,
                                                tint = GoldPrimary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Column {
                                                if (settings.updatedBy.isNotBlank()) {
                                                    Text(
                                                        text = "Updated by ${settings.updatedBy}",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = PureWhite
                                                    )
                                                }
                                                if (settings.updatedAt.isNotBlank()) {
                                                    Text(
                                                        text = "Timestamp: ${settings.updatedAt}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = PureWhite.copy(alpha = 0.72f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Pending Fee Change Card
                        val pending = settings.pendingChange
                        if (pending != null) {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
                                border = BorderStroke(1.5.dp, colors.warningFg.copy(alpha = 0.45f)),
                                elevation = CardDefaults.cardElevation(defaultElevation = if (colors.isDark) 0.dp else 1.5.dp),
                                modifier = Modifier.testTag("pending_fee_card")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = colors.warningBg
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Schedule,
                                                    contentDescription = null,
                                                    tint = colors.warningFg,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = "Pending Fee Change",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = colors.warningFg
                                                )
                                            }
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = colors.goldChipBg
                                        ) {
                                            Text(
                                                text = pending.status.replaceFirstChar { it.uppercase() },
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = colors.goldChipFg,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = formatCurrency(pending.newFee, settings.currency),
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = "Effective Date: ${pending.effectiveDate.takeIf { it.isNotBlank() }?.let(AnnouncementTimeUtils::formatReadableDate) ?: "Scheduled"}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = colors.textPrimary
                                    )
                                    if (pending.scheduledAt.isNotBlank()) {
                                        Text(
                                            text = "Scheduled At: ${AnnouncementTimeUtils.formatReadableDateTime(pending.scheduledAt)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                    if (pending.reason.isNotBlank()) {
                                        Text(
                                            text = "Reason: ${pending.reason}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                    }

                                    if (state.canManageFeeSettings) {
                                        OutlinedButton(
                                            onClick = { showCancelConfirmDialog = true },
                                            enabled = !state.isSubmitting,
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, colors.errorFg.copy(alpha = 0.5f)),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.errorFg),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("cancel_pending_fee_button")
                                        ) {
                                            Icon(Icons.Default.Cancel, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text("Cancel Pending Fee Change", fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }

                        // Schedule New Monthly Fee Form (ADMIN only)
                        if (state.canManageFeeSettings) {
                            Card(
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
                                    Text(
                                        text = "Schedule Future Fee Change",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = "Schedule an upcoming monthly fee adjustment. Future changes take effect automatically on the server starting on the effective date.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )

                                val currencyCode = settings.currency.ifBlank { "ETB" }
                                val feeFieldColors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = colors.brandHeading,
                                    unfocusedBorderColor = colors.divider,
                                    focusedLabelColor = colors.brandHeading,
                                    unfocusedLabelColor = colors.textSecondary,
                                    focusedTextColor = colors.textPrimary,
                                    unfocusedTextColor = colors.textPrimary,
                                    cursorColor = colors.brandHeading
                                )
                                OutlinedTextField(
                                    value = state.newFeeInput,
                                    onValueChange = viewModel::onNewFeeChange,
                                    label = { Text("New Monthly Fee ($currencyCode)") },
                                    placeholder = { Text("e.g. 250") },
                                    isError = state.feeValidationError != null,
                                    supportingText = state.feeValidationError?.let { err ->
                                        { Text(err, color = colors.errorFg) }
                                    },
                                    leadingIcon = {
                                        Text(
                                            text = currencyCode,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = colors.brandHeading,
                                            modifier = Modifier
                                                .padding(start = 12.dp, end = 4.dp)
                                                .testTag("fee_currency_prefix")
                                        )
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Next
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = feeFieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("new_fee_amount_input")
                                )

                                OutlinedTextField(
                                    value = state.effectiveDateInput,
                                    onValueChange = viewModel::onEffectiveDateChange,
                                    label = { Text("Future Effective Date (YYYY-MM-DD)") },
                                    placeholder = { Text("2026-12-01") },
                                    isError = state.dateValidationError != null,
                                    supportingText = state.dateValidationError?.let { err ->
                                        { Text(err, color = colors.errorFg) }
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = colors.iconTint)
                                    },
                                    trailingIcon = {
                                        IconButton(onClick = { showEffectiveDatePicker = true }) {
                                            Icon(
                                                Icons.Default.CalendarMonth,
                                                contentDescription = "Choose future effective date",
                                                tint = GoldPrimary
                                            )
                                        }
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                    keyboardActions = KeyboardActions(
                                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = feeFieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("new_fee_date_input")
                                )

                                OutlinedTextField(
                                    value = state.reasonInput,
                                    onValueChange = viewModel::onReasonChange,
                                    label = { Text("Reason / Note (Optional)") },
                                    placeholder = { Text("Annual academy schedule update") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            focusManager.clearFocus()
                                            keyboardController?.hide()
                                        }
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = feeFieldColors,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Button(
                                    onClick = viewModel::scheduleFeeChange,
                                    enabled = !state.isSubmitting,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = NavyDeep,
                                        contentColor = GoldBright
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("schedule_fee_button")
                                ) {
                                    if (state.isSubmitting) {
                                        CircularProgressIndicator(
                                            color = GoldPrimary,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    } else {
                                        Text("Schedule Fee Update", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = colors.cardSurface,
                                border = BorderStroke(1.dp, colors.divider),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("fee_readonly_notice")
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = colors.textSecondary)
                                    Text(
                                        text = "Read-only access: Only ADMIN accounts can schedule or cancel monthly fee changes.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        }

                        // Academy Bank Account for Student Payments
                        AcademyBankAccountCard(
                            state = state,
                            onBankNameChange = viewModel::onBankNameChange,
                            onBankAccountNumberChange = viewModel::onBankAccountNumberChange,
                            onBankAccountHolderChange = viewModel::onBankAccountHolderChange,
                            onSave = viewModel::saveAcademyBankAccount
                        )

                        // Fee Change History & Administrator Audit Trail
                        FeeAuditHistoryCard(
                            entries = state.auditEntries,
                            currency = settings.currency
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun AcademyBankAccountCard(
    state: FeeSettingsUiState,
    onBankNameChange: (String) -> Unit,
    onBankAccountNumberChange: (String) -> Unit,
    onBankAccountHolderChange: (String) -> Unit,
    onSave: () -> Unit
) {
    val colors = AcademyTheme.colors
    val settings = state.settings
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
        border = BorderStroke(1.dp, colors.divider),
        elevation = CardDefaults.cardElevation(defaultElevation = if (colors.isDark) 0.dp else 1.5.dp),
        modifier = Modifier.testTag("admin_bank_settings_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AccountBalance,
                    contentDescription = null,
                    tint = colors.iconTint,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Academy Bank Payment Account",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
            }
            Text(
                text = "Students use this official bank name and account number when transferring monthly school fees.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )

            if (!settings?.bankName.isNullOrBlank() || !settings?.bankAccountNumber.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.goldChipBg,
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (!settings?.bankName.isNullOrBlank()) {
                            Text(
                                text = "Bank: ${settings?.bankName.orEmpty()}",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.goldChipFg
                            )
                        }
                        if (!settings?.bankAccountNumber.isNullOrBlank()) {
                            Text(
                                text = "Account No: ${settings?.bankAccountNumber.orEmpty()}",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = colors.textPrimary
                            )
                        }
                        if (!settings?.bankAccountHolder.isNullOrBlank()) {
                            Text(
                                text = "Account Holder: ${settings?.bankAccountHolder.orEmpty()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            }

            if (!state.bankSuccessMessage.isNullOrBlank()) {
                SuccessBanner(message = state.bankSuccessMessage.orEmpty())
            }
            if (!state.bankErrorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.errorBg,
                    modifier = Modifier.fillMaxWidth().testTag("bank_error_banner")
                ) {
                    Text(
                        text = state.bankErrorMessage.orEmpty(),
                        color = colors.errorFg,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (state.canManageFeeSettings) {
                val bankFieldColors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.brandHeading,
                    unfocusedBorderColor = colors.divider,
                    focusedLabelColor = colors.brandHeading,
                    unfocusedLabelColor = colors.textSecondary,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary,
                    cursorColor = colors.brandHeading
                )

                OutlinedTextField(
                    value = state.bankNameInput,
                    onValueChange = onBankNameChange,
                    label = { Text("Academy Bank Name *") },
                    placeholder = { Text("Commercial Bank of Ethiopia") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = bankFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bank_name_input")
                )

                OutlinedTextField(
                    value = state.bankAccountNumberInput,
                    onValueChange = onBankAccountNumberChange,
                    label = { Text("Bank Account Number *") },
                    placeholder = { Text("1000XXXXXXXXX") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    colors = bankFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bank_account_number_input")
                )

                OutlinedTextField(
                    value = state.bankAccountHolderInput,
                    onValueChange = onBankAccountHolderChange,
                    label = { Text("Account Holder Name (Optional)") },
                    placeholder = { Text("Biruk Taekwondo Academy") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = bankFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bank_account_holder_input")
                )

                Button(
                    onClick = onSave,
                    enabled = !state.isSavingBank,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NavyDeep,
                        contentColor = GoldBright
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("save_bank_account_button")
                ) {
                    if (state.isSavingBank) {
                        CircularProgressIndicator(
                            color = GoldPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Text("Save Academy Bank Details", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun FeeAuditHistoryCard(
    entries: List<FeeAuditEntry>,
    currency: String
) {
    val colors = AcademyTheme.colors
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
        border = BorderStroke(1.dp, colors.divider),
        elevation = CardDefaults.cardElevation(defaultElevation = if (colors.isDark) 0.dp else 1.5.dp),
        modifier = Modifier.testTag("fee_audit_history_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = null,
                    tint = colors.iconTint,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Fee Change History & Audit Trail",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
            }
            HorizontalDivider(color = colors.divider)

            if (entries.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surfaceSubtle,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = GoldPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "No previous fee changes recorded yet. Updates will appear here automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
            } else {
                entries.forEachIndexed { index, entry ->
                    FeeAuditRow(entry = entry, currency = currency)
                    if (index < entries.lastIndex) {
                        HorizontalDivider(color = colors.divider)
                    }
                }
            }
        }
    }
}

@Composable
private fun FeeAuditRow(
    entry: FeeAuditEntry,
    currency: String
) {
    val colors = AcademyTheme.colors
    val isCancelled = entry.status.equals("cancelled", ignoreCase = true)
    val isActivated = entry.status.equals("activated", ignoreCase = true) ||
        entry.status.equals("active", ignoreCase = true)

    val (pillBg, pillFg) = when {
        isCancelled -> colors.errorBg to colors.errorFg
        isActivated -> colors.successBg to colors.successFg
        else -> colors.warningBg to colors.warningFg
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val amountLabel = if (entry.previousFee != null) {
                "${formatCurrency(entry.previousFee, currency)} -> ${formatCurrency(entry.newFee, currency)}"
            } else {
                formatCurrency(entry.newFee, currency)
            }
            Text(
                text = amountLabel,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = colors.textPrimary
            )
            Surface(shape = RoundedCornerShape(50), color = pillBg) {
                Text(
                    text = entry.status.replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = pillFg,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
        if (entry.effectiveDate.isNotBlank()) {
            Text(
                text = "Effective: ${AnnouncementTimeUtils.formatReadableDate(entry.effectiveDate)}",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textPrimary
            )
        }
        val actor = listOfNotNull(
            entry.adminName.takeIf { it.isNotBlank() },
            entry.adminEmail.takeIf { it.isNotBlank() }
        ).joinToString(" • ")
        if (actor.isNotBlank() || entry.actionAt.isNotBlank()) {
            Text(
                text = listOfNotNull(
                    actor.takeIf { it.isNotBlank() }?.let { "Admin: $it" },
                    entry.actionAt.takeIf { it.isNotBlank() }
                ).joinToString(" • "),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        }
        if (entry.reason.isNotBlank()) {
            Text(
                text = entry.reason,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        }
    }
}
