package com.example.ui.screens.student

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.network.BankAccountItem
import com.example.ui.theme.AcademyGoldPrimary
import com.example.ui.theme.AcademyNavyPrimary
import com.example.ui.theme.AcademySuccess
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun AcademyBankTransferCard(
    bankName: String,
    bankAccountNumber: String,
    bankAccountHolder: String,
    accounts: List<BankAccountItem> = emptyList(),
    modifier: Modifier = Modifier
) {
    val colors = AcademyTheme.colors
    val clipboard = LocalClipboardManager.current
    var copiedAccount by remember(bankAccountNumber, accounts) { mutableStateOf<String?>(null) }

    val displayAccounts = remember(bankName, bankAccountNumber, bankAccountHolder, accounts) {
        val active = accounts.filter { it.isActive && (it.bankName.isNotBlank() || it.accountNumber.isNotBlank()) }
        if (active.isNotEmpty()) {
            active
        } else if (bankName.isNotBlank() || bankAccountNumber.isNotBlank()) {
            listOf(
                BankAccountItem(
                    id = "primary",
                    bankName = bankName,
                    accountNumber = bankAccountNumber,
                    accountHolder = bankAccountHolder,
                    isActive = true
                )
            )
        } else {
            emptyList()
        }
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, colors.divider),
        modifier = modifier
            .fillMaxWidth()
            .testTag("academy_bank_transfer_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (displayAccounts.isEmpty()) {
                Text(
                    text = "No bank account posted yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    modifier = Modifier.testTag("academy_bank_unavailable_text")
                )
            } else {
                displayAccounts.forEachIndexed { index, account ->
                    val isPrimary = index == 0
                    val isCopied = copiedAccount == account.accountNumber && account.accountNumber.isNotBlank()
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Single clean bank + holder row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(colors.surfaceSubtle),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AccountBalance,
                                        contentDescription = null,
                                        tint = AcademyGoldPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = account.bankName.ifBlank { "Bank" },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = if (isPrimary) Modifier.testTag("academy_bank_name_text") else Modifier
                                )
                            }
                            if (account.accountHolder.isNotBlank()) {
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = account.accountHolder,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = if (isPrimary) Modifier.testTag("academy_bank_holder_text") else Modifier
                                )
                            }
                        }

                        // Clean single-row account number + gold Copy button
                        if (account.accountNumber.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.surfaceSubtle,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(1.dp)
                                    ) {
                                        Text(
                                            text = "Account No.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textSecondary
                                        )
                                        Text(
                                            text = account.accountNumber,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.8.sp
                                            ),
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = if (isPrimary) {
                                                Modifier.testTag("academy_bank_account_number_text")
                                            } else {
                                                Modifier.testTag("academy_bank_account_number_text_$index")
                                            }
                                        )
                                    }
                                    val copyBg by animateColorAsState(
                                        targetValue = if (isCopied) AcademySuccess else AcademyGoldPrimary,
                                        animationSpec = tween(200),
                                        label = "copy_btn_bg_$index"
                                    )
                                    Button(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(account.accountNumber))
                                            copiedAccount = account.accountNumber
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = copyBg,
                                            contentColor = AcademyNavyPrimary
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag(if (isPrimary) "copy_bank_account_button" else "copy_bank_account_button_$index")
                                    ) {
                                        AnimatedContent(
                                            targetState = isCopied,
                                            transitionSpec = { fadeIn(tween(140)) togetherWith fadeOut(tween(140)) },
                                            label = "copy_btn_content_$index"
                                        ) { copiedNow ->
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = if (copiedNow) Icons.Default.Check else Icons.Default.ContentCopy,
                                                    contentDescription = "Copy account number",
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(Modifier.width(5.dp))
                                                Text(
                                                    text = if (copiedNow) "Copied" else "Copy",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
