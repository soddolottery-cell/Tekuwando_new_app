package com.example.ui.screens.admin.banks

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.network.BankAccountItem
import com.example.ui.components.AcademyCompactHeader
import com.example.ui.components.AcademyIconButton
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateCard
import com.example.ui.components.SuccessBanner
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.PureWhite

@Composable
fun AdminBankAccountsScreen(
    viewModel: AdminBankAccountsViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = AcademyTheme.colors
    val clipboard = LocalClipboardManager.current
    var copiedNotice by remember { mutableStateOf<String?>(null) }

    if (state.showEditorDialog) {
        val draft = state.draft
        val isEditing = !draft.editingAccountId.isNullOrBlank()
        val bankFieldColors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.brandHeading,
            unfocusedBorderColor = colors.divider,
            focusedLabelColor = colors.brandHeading,
            unfocusedLabelColor = colors.textSecondary,
            focusedTextColor = colors.textPrimary,
            unfocusedTextColor = colors.textPrimary,
            cursorColor = colors.brandHeading
        )
        AlertDialog(
            onDismissRequest = viewModel::dismissDialog,
            shape = RoundedCornerShape(22.dp),
            containerColor = colors.cardSurface,
            titleContentColor = colors.brandHeading,
            textContentColor = colors.textPrimary,
            modifier = Modifier.testTag("bank_account_editor_dialog"),
            title = {
                Text(
                    text = if (isEditing) "Edit Bank Account" else "Add Bank Account",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (!state.errorMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.errorBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = state.errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.errorFg,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = draft.bankName,
                        onValueChange = { v -> viewModel.updateDraft { it.copy(bankName = v) } },
                        label = { Text("Bank / Wallet Name *") },
                        placeholder = { Text("e.g. Commercial Bank of Ethiopia") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = bankFieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bank_editor_name_input")
                    )

                    OutlinedTextField(
                        value = draft.accountNumber,
                        onValueChange = { v -> viewModel.updateDraft { it.copy(accountNumber = v) } },
                        label = { Text("Account Number *") },
                        placeholder = { Text("e.g. 1000123456789") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        colors = bankFieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bank_editor_number_input")
                    )

                    OutlinedTextField(
                        value = draft.accountHolder,
                        onValueChange = { v -> viewModel.updateDraft { it.copy(accountHolder = v) } },
                        label = { Text("Account Holder Name *") },
                        placeholder = { Text("Biruk Taekwondo Academy") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = bankFieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bank_editor_holder_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Active for Students",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Only active accounts appear on student payment pages",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Switch(
                            checked = draft.isActive,
                            onCheckedChange = { checked -> viewModel.updateDraft { it.copy(isActive = checked) } },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = GoldBright,
                                checkedTrackColor = NavyDeep
                            ),
                            modifier = Modifier.testTag("bank_editor_active_switch")
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = viewModel::saveDraft,
                    enabled = !state.isSaving,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = GoldBright),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("bank_editor_save_button")
                ) {
                    if (state.isSaving) {
                        CircularProgressIndicator(
                            color = GoldPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(if (isEditing) "Save Changes" else "Add Account", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = viewModel::dismissDialog,
                    enabled = !state.isSaving,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }

    Scaffold(
        containerColor = colors.pageBackground
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AcademyCompactHeader(
                eyebrow = "SETTINGS • FINANCE",
                title = "Bank Accounts",
                onBack = onBack,
                backTestTag = "bank_accounts_back_button",
                actions = {
                    AcademyIconButton(
                        onClick = viewModel::loadAccounts,
                        icon = Icons.Default.Refresh,
                        contentDescription = "Refresh bank accounts",
                        modifier = Modifier.testTag("bank_accounts_refresh_button")
                    )
                }
            )

            Box(
                modifier = Modifier
                    .fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp)
                        .testTag("bank_accounts_lazy_list"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!state.canManageBankAccounts) {
                        item {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
                                border = BorderStroke(1.dp, colors.divider),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bank_accounts_restricted_card")
                            ) {
                                Row(
                                    modifier = Modifier.padding(18.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = colors.iconTint)
                                    Text(
                                        text = "Restricted: Only ADMIN accounts can configure academy bank accounts.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textPrimary
                                    )
                                }
                            }
                        }
                    } else {
                        item {
                            androidx.compose.animation.AnimatedVisibility(visible = !state.successMessage.isNullOrBlank()) {
                                SuccessBanner(message = state.successMessage.orEmpty())
                            }
                        }
                        if (!copiedNotice.isNullOrBlank()) {
                            item {
                                Text(
                                    text = copiedNotice.orEmpty(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.successFg
                                )
                            }
                        }
                        if (!state.errorMessage.isNullOrBlank() && state.accounts.isNotEmpty() && !state.showEditorDialog) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = colors.errorBg,
                                    border = BorderStroke(1.dp, colors.errorFg.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("bank_accounts_error_banner")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = colors.errorFg)
                                        Text(
                                            text = state.errorMessage.orEmpty(),
                                            color = colors.errorFg,
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(
                                            onClick = viewModel::loadAccounts,
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("bank_accounts_retry_button")
                                        ) {
                                            Text("Retry", color = colors.errorFg, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            val activeCount = state.accounts.count { it.isActive }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = NavyDeep,
                                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Configured Accounts",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = GoldBright
                                        )
                                        Text(
                                            text = "$activeCount active • ${state.accounts.size} total",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = PureWhite
                                        )
                                        Text(
                                            text = "Students see active only",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PureWhite.copy(alpha = 0.78f)
                                        )
                                    }
                                    Button(
                                        onClick = viewModel::openAddDialog,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = GoldPrimary,
                                            contentColor = NavyDeep
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("add_bank_account_button")
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Add Bank Account", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        when {
                            state.isLoading && state.accounts.isEmpty() -> {
                                item { LoadingStateCard("Loading configured bank accounts…") }
                            }
                            !state.errorMessage.isNullOrBlank() && state.accounts.isEmpty() -> {
                                item {
                                    ErrorStateCard(
                                        message = state.errorMessage.orEmpty(),
                                        onRetry = viewModel::loadAccounts
                                    )
                                }
                            }
                            state.accounts.isEmpty() -> {
                                item {
                                    EmptyStateCard(
                                        title = "No Bank Accounts Yet",
                                        subtitle = "Add your academy's CBE, Telebirr, or partner bank account so students can pay fees.",
                                        icon = Icons.Default.AccountBalance,
                                        actionLabel = "Add Bank Account",
                                        onAction = viewModel::openAddDialog
                                    )
                                }
                            }
                            else -> {
                                items(state.accounts, key = { it.id.ifBlank { it.accountNumber + it.bankName } }) { account ->
                                    BankAccountAdminCard(
                                        account = account,
                                        isBusy = state.isSaving,
                                        onEdit = { viewModel.openEditDialog(account) },
                                        onToggleActive = { viewModel.toggleAccountActive(account) },
                                        onCopy = {
                                            clipboard.setText(AnnotatedString(account.accountNumber))
                                            copiedNotice = "Copied ${account.accountNumber}"
                                        }
                                    )
                                }
                                item { Spacer(Modifier.height(72.dp)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BankAccountAdminCard(
    account: BankAccountItem,
    isBusy: Boolean,
    onEdit: () -> Unit,
    onToggleActive: () -> Unit,
    onCopy: () -> Unit
) {
    val colors = AcademyTheme.colors
    val safeTagId = account.id.ifBlank { account.accountNumber }
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
        border = BorderStroke(
            width = 1.dp,
            color = if (account.isActive) GoldPrimary.copy(alpha = 0.65f) else colors.divider
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (account.isActive) 2.5.dp else 1.5.dp),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .testTag("bank_account_card_$safeTagId")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (account.isActive) NavyDeep else colors.surfaceSubtle
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountBalance,
                            contentDescription = null,
                            tint = if (account.isActive) GoldBright else colors.textSecondary,
                            modifier = Modifier.padding(8.dp).size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = account.bankName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        if (account.accountHolder.isNotBlank()) {
                            Text(
                                text = account.accountHolder,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (account.isActive) colors.successBg else colors.errorBg
                ) {
                    Text(
                        text = if (account.isActive) "Active" else "Inactive",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (account.isActive) colors.successFg else colors.errorFg,
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("bank_status_pill_$safeTagId")
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.surfaceSubtle,
                border = BorderStroke(1.dp, colors.divider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Account Number", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                        Text(
                            text = account.accountNumber,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = colors.brandHeading
                        )
                    }
                    IconButton(onClick = onCopy) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy account number", tint = colors.iconTint)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.divider),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.brandHeading),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("bank_edit_button_$safeTagId")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Edit")
                }

                Button(
                    onClick = onToggleActive,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (account.isActive) colors.errorBg else colors.successBg,
                        contentColor = if (account.isActive) colors.errorFg else colors.successFg
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("bank_toggle_active_$safeTagId")
                ) {
                    Text(
                        text = if (account.isActive) "Deactivate" else "Activate",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
