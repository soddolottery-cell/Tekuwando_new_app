package com.example.ui.screens.register

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.importexport.BulkImportRowStatus
import com.example.core.importexport.BulkRegistrationState
import com.example.core.importexport.BulkStudentImportRow
import com.example.core.importexport.BulkStudentSpreadsheet
import com.example.ui.components.AcademyCompactHeader
import com.example.ui.components.AcademyIconButton
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SuccessBanner
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.PureWhite
import com.example.ui.theme.WarningAmber

@Composable
fun BulkImportStudentsScreen(
    viewModel: BulkImportViewModel,
    onBack: () -> Unit,
    onOpenStudentProfile: (String) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = AcademyTheme.colors
    val context = LocalContext.current
    var templateNotice by remember { mutableStateOf<String?>(null) }

    val openSpreadsheetLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            templateNotice = null
            val name = resolveDisplayName(context, uri) ?: "students_import.xlsx"
            val bytes = readUriBytes(context, uri)
            if (bytes != null) {
                viewModel.loadSpreadsheet(name, bytes)
            } else {
                templateNotice = "Could not read selected file."
            }
        }
    }

    val saveXlsxTemplateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        )
    ) { uri: Uri? ->
        if (uri != null) {
            val saved = writeUriBytes(context, uri, BulkStudentSpreadsheet.generateXlsxTemplate())
            templateNotice = if (saved) {
                "Excel template (.xlsx) saved cleanly."
            } else {
                "Failed to save .xlsx template."
            }
        }
    }

    val saveCsvTemplateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            val saved = writeUriBytes(context, uri, BulkStudentSpreadsheet.generateCsvTemplate())
            templateNotice = if (saved) {
                "CSV template (.csv) saved cleanly."
            } else {
                "Failed to save .csv template."
            }
        }
    }

    state.editingRow?.let { row ->
        EditImportRowDialog(
            row = row,
            onDismiss = viewModel::dismissEditRow,
            onSave = { name, phone, dob, gender, emName, emPhone, notes ->
                viewModel.saveEditedRow(
                    rowNumber = row.rowNumber,
                    fullName = name,
                    phone = phone,
                    dateOfBirth = dob,
                    gender = gender,
                    emergencyContact = emName,
                    emergencyPhone = emPhone,
                    notes = notes
                )
            }
        )
    }

    if (state.showConfirmImportDialog) {
        AlertDialog(
            onDismissRequest = viewModel::dismissImportConfirmation,
            shape = RoundedCornerShape(22.dp),
            containerColor = colors.cardSurface,
            titleContentColor = colors.brandHeading,
            textContentColor = colors.textPrimary,
            modifier = Modifier.testTag("bulk_confirm_import_dialog"),
            title = {
                Text(
                    text = "Confirm Student Import",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Register ${state.validCount} valid student(s) with academy-generated Student IDs?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary
                    )
                    if (state.invalidCount > 0 || state.duplicateCount > 0) {
                        Text(
                            text = "${state.invalidCount} invalid and ${state.duplicateCount} duplicate row(s) will be skipped without overwriting existing records.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = viewModel::confirmAndStartImport,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = GoldBright),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("bulk_confirm_import_button")
                ) {
                    Text("Import ${state.validCount} Students", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = viewModel::dismissImportConfirmation,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.pageBackground)
    ) {
        AcademyCompactHeader(
            eyebrow = "BATCH ENROLLMENT",
            title = "Bulk Student Import",
            onBack = onBack,
            backTestTag = "bulk_import_back_button",
            actions = {
                AcademyIconButton(
                    onClick = viewModel::refreshExistingDirectory,
                    icon = Icons.Default.Refresh,
                    contentDescription = "Refresh directory",
                    enabled = !state.isImporting,
                    modifier = Modifier.testTag("bulk_import_refresh_button")
                )
            }
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .testTag("bulk_import_lazy_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!state.canRegisterStudents) {
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
                            border = BorderStroke(1.dp, colors.divider),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bulk_import_restricted_card")
                        ) {
                            Row(
                                modifier = Modifier.padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = colors.iconTint)
                                Text(
                                    text = "Restricted: Your role does not allow registering students.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary
                                )
                            }
                        }
                    }
                } else {
                    if (!templateNotice.isNullOrBlank()) {
                        item { SuccessBanner(message = templateNotice.orEmpty()) }
                    }
                    if (!state.importBannerMessage.isNullOrBlank()) {
                        item {
                            val isErr = state.failedCount > 0 || state.importInterruptedByNetwork
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isErr) colors.errorBg else colors.successBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (isErr) colors.errorFg.copy(alpha = 0.35f)
                                    else colors.successFg.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bulk_import_status_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isErr) {
                                            Icons.Default.ErrorOutline
                                        } else {
                                            Icons.Default.CheckCircle
                                        },
                                        contentDescription = null,
                                        tint = if (isErr) colors.errorFg else colors.successFg
                                    )
                                    Text(
                                        text = state.importBannerMessage.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textPrimary
                                    )
                                }
                            }
                        }
                    }

                    // Step 1: Template download + File picker card
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
                            border = BorderStroke(1.dp, colors.divider),
                            elevation = CardDefaults.cardElevation(defaultElevation = if (colors.isDark) 0.dp else 1.5.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                        Icon(Icons.Default.TableChart, contentDescription = null, tint = colors.iconTint)
                                        Column {
                                            Text(
                                                text = "Spreadsheet Template & Upload",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = colors.textPrimary
                                            )
                                            Text(
                                                text = "Required: Full Name, Phone, DOB (YYYY-MM-DD), Gender, Emergency Contact & Phone",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.textSecondary
                                            )
                                        }
                                    }
                                    if (state.isLoadingDirectory) {
                                        CircularProgressIndicator(
                                            color = colors.brandHeading,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { saveXlsxTemplateLauncher.launch("biruk_student_import_template.xlsx") },
                                        enabled = !state.isImporting,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, colors.divider),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.brandHeading),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("download_xlsx_template_button")
                                    ) {
                                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(".XLSX Template", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    OutlinedButton(
                                        onClick = { saveCsvTemplateLauncher.launch("biruk_student_import_template.csv") },
                                        enabled = !state.isImporting,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, colors.divider),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.brandHeading),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("download_csv_template_button")
                                    ) {
                                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(".CSV Template", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }

                                Button(
                                    onClick = {
                                        openSpreadsheetLauncher.launch(
                                            arrayOf(
                                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                                "text/csv",
                                                "text/comma-separated-values",
                                                "application/csv",
                                                "*/*"
                                            )
                                        )
                                    },
                                    enabled = !state.isImporting,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = GoldBright),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("pick_spreadsheet_button")
                                ) {
                                    Icon(Icons.Default.UploadFile, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (state.fileName.isBlank()) "Select .xlsx or .csv File" else "Choose Different File",
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                if (state.fileName.isNotBlank()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Loaded: ${state.fileName} (${state.formatLabel}) • ${state.directoryCount} directory record(s) checked",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.textSecondary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(onClick = viewModel::clearFile, enabled = !state.isImporting) {
                                            Text("Clear", color = colors.brandHeading)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (!state.parseError.isNullOrBlank()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = colors.errorBg,
                                border = BorderStroke(1.dp, colors.errorFg.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bulk_parse_error_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = colors.errorFg)
                                    Text(state.parseError.orEmpty(), color = colors.errorFg, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }

                    if (state.rows.isNotEmpty()) {
                        // Preview Summary & Action Bar
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = NavyDeep),
                                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        SummaryMetric("Total", state.totalCount.toString(), PureWhite)
                                        SummaryMetric("Ready", state.validCount.toString(), GoldBright)
                                        SummaryMetric("Invalid", state.invalidCount.toString(), if (state.invalidCount > 0) WarningAmber else PureWhite.copy(alpha = 0.7f))
                                        SummaryMetric("Duplicates", state.duplicateCount.toString(), if (state.duplicateCount > 0) WarningAmber else PureWhite.copy(alpha = 0.7f))
                                        SummaryMetric("Done", state.succeededCount.toString(), GoldBright)
                                    }

                                    if (state.isImporting && state.importedTargetCount > 0) {
                                        val rawProgress = (state.importedProgressCount.toFloat() / state.importedTargetCount.toFloat()).coerceIn(0f, 1f)
                                        val animatedProgress by animateFloatAsState(
                                            targetValue = rawProgress,
                                            animationSpec = tween(durationMillis = 350),
                                            label = "bulkImportProgress"
                                        )
                                        LinearProgressIndicator(
                                            progress = { animatedProgress },
                                            color = GoldBright,
                                            trackColor = PureWhite.copy(alpha = 0.2f),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(50))
                                        )
                                        Text(
                                            text = "Registering ${state.importedProgressCount} of ${state.importedTargetCount}…",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = GoldBright
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Button(
                                            onClick = viewModel::requestImportConfirmation,
                                            enabled = !state.isImporting && state.validCount > 0,
                                            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = NavyDeep),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("bulk_start_import_button")
                                        ) {
                                            Icon(Icons.Default.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Import ${state.validCount} Valid", fontWeight = FontWeight.Bold)
                                        }

                                        if (state.failedCount > 0 || state.importInterruptedByNetwork) {
                                            OutlinedButton(
                                                onClick = viewModel::retryRemaining,
                                                enabled = !state.isImporting && state.retryableCount > 0,
                                                shape = RoundedCornerShape(12.dp),
                                                border = BorderStroke(1.dp, GoldBright),
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .testTag("bulk_retry_remaining_button")
                                            ) {
                                                Text("Retry Remaining (${state.retryableCount})", color = GoldBright)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Filter Chips
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BulkImportFilter.entries.forEach { filter ->
                                    val count = when (filter) {
                                        BulkImportFilter.ALL -> state.totalCount
                                        BulkImportFilter.READY -> state.validCount
                                        BulkImportFilter.ISSUES -> state.invalidCount + state.duplicateCount
                                        BulkImportFilter.SUCCEEDED -> state.succeededCount
                                        BulkImportFilter.FAILED -> state.failedCount
                                    }
                                    val selected = state.selectedFilter == filter
                                    FilterChip(
                                        selected = selected,
                                        onClick = { viewModel.onFilterChange(filter) },
                                        label = {
                                            Text(
                                                text = "${filter.label} ($count)",
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = NavyDeep,
                                            selectedLabelColor = GoldBright,
                                            containerColor = colors.cardSurface,
                                            labelColor = colors.textPrimary
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = selected,
                                            borderColor = colors.divider,
                                            selectedBorderColor = GoldPrimary.copy(alpha = 0.7f)
                                        ),
                                        modifier = Modifier.testTag("bulk_filter_${filter.name.lowercase()}")
                                    )
                                }
                            }
                        }

                        val filtered = state.filteredRows()
                        if (filtered.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "No Matching Rows",
                                    subtitle = "Select another filter tab to inspect rows.",
                                    icon = Icons.Default.TableChart
                                )
                            }
                        } else {
                            items(filtered, key = { it.rowNumber }) { row ->
                                BulkRowCard(
                                    row = row,
                                    isImporting = state.isImporting,
                                    onEdit = { viewModel.startEditingRow(row) },
                                    onRemove = { viewModel.removeRow(row.rowNumber) },
                                    onOpenProfile = onOpenStudentProfile
                                )
                            }
                        }
                    } else if (state.parseError.isNullOrBlank()) {
                        item {
                            EmptyStateCard(
                                title = "Ready for Batch Enrollment",
                                subtitle = "Download the blank .xlsx or .csv template, fill in student records, and pick the file to preview validation and duplicates before registering.",
                                icon = Icons.Default.UploadFile
                            )
                        }
                    }

                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
    }
}

@Composable
private fun SummaryMetric(label: String, value: String, valueColor: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = valueColor
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = PureWhite.copy(alpha = 0.78f)
        )
    }
}

@Composable
private fun BulkRowCard(
    row: BulkStudentImportRow,
    isImporting: Boolean,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
    onOpenProfile: (String) -> Unit
) {
    val colors = AcademyTheme.colors
    val badgeBg = when {
        row.registrationState == BulkRegistrationState.SUCCEEDED -> colors.successBg
        row.registrationState == BulkRegistrationState.FAILED -> colors.errorBg
        row.status == BulkImportRowStatus.VALID -> colors.infoBg
        row.status == BulkImportRowStatus.DUPLICATE_IN_FILE || row.status == BulkImportRowStatus.ALREADY_REGISTERED -> colors.goldChipBg
        else -> colors.errorBg
    }
    val badgeFg = when {
        row.registrationState == BulkRegistrationState.SUCCEEDED -> colors.successFg
        row.registrationState == BulkRegistrationState.FAILED -> colors.errorFg
        row.status == BulkImportRowStatus.VALID -> colors.infoFg
        row.status == BulkImportRowStatus.DUPLICATE_IN_FILE || row.status == BulkImportRowStatus.ALREADY_REGISTERED -> colors.goldChipFg
        else -> colors.errorFg
    }
    val badgeText = when (row.registrationState) {
        BulkRegistrationState.SUCCEEDED -> "Registered (${row.createdStudentId.ifBlank { "OK" }})"
        BulkRegistrationState.FAILED -> "Failed"
        BulkRegistrationState.IMPORTING -> "Importing…"
        BulkRegistrationState.PENDING -> row.status.label
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
        border = BorderStroke(1.dp, colors.divider),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .testTag("bulk_row_card_${row.rowNumber}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Row ${row.rowNumber} • ${row.fullName.ifBlank { "(Missing Name)" }}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                    Text(
                        text = "${row.phone.ifBlank { "No phone" }} • DOB ${row.dateOfBirth.ifBlank { "—" }} • ${row.gender.ifBlank { "—" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    if (row.emergencyContact.isNotBlank() || row.emergencyPhone.isNotBlank()) {
                        Text(
                            text = "Emergency: ${row.emergencyContact.ifBlank { "—" }} (${row.emergencyPhone.ifBlank { "—" }})",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                }
                Surface(shape = RoundedCornerShape(50), color = badgeBg) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = badgeFg,
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("bulk_row_status_${row.rowNumber}")
                    )
                }
            }

            if (row.validationErrors.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.errorBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        row.validationErrors.forEach { err ->
                            Text("• $err", style = MaterialTheme.typography.bodySmall, color = colors.errorFg)
                        }
                    }
                }
            }

            if (!row.registrationError.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.errorBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = row.registrationError,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.errorFg,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (row.registrationState == BulkRegistrationState.SUCCEEDED && row.createdStudentId.isNotBlank()) {
                TextButton(
                    onClick = { onOpenProfile(row.createdStudentId) },
                    modifier = Modifier.testTag("bulk_open_profile_${row.rowNumber}")
                ) {
                    Text("Open Student Profile (${row.createdStudentId})", color = colors.brandHeading, fontWeight = FontWeight.Bold)
                }
            } else if (row.registrationState != BulkRegistrationState.SUCCEEDED) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onEdit,
                        enabled = !isImporting,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, colors.divider),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.brandHeading),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("bulk_edit_row_${row.rowNumber}")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Edit Row")
                    }
                    OutlinedButton(
                        onClick = onRemove,
                        enabled = !isImporting,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, colors.divider),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("bulk_remove_row_${row.rowNumber}")
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Skip row", tint = colors.errorFg)
                    }
                }
            }
        }
    }
}

@Composable
private fun EditImportRowDialog(
    row: BulkStudentImportRow,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String) -> Unit
) {
    val colors = AcademyTheme.colors
    var fullName by remember(row.rowNumber) { mutableStateOf(row.fullName) }
    var phone by remember(row.rowNumber) { mutableStateOf(row.phone) }
    var dob by remember(row.rowNumber) { mutableStateOf(row.dateOfBirth) }
    var gender by remember(row.rowNumber) { mutableStateOf(row.gender) }
    var emergencyContact by remember(row.rowNumber) { mutableStateOf(row.emergencyContact) }
    var emergencyPhone by remember(row.rowNumber) { mutableStateOf(row.emergencyPhone) }
    var notes by remember(row.rowNumber) { mutableStateOf(row.notes) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.brandHeading,
        unfocusedBorderColor = colors.divider,
        focusedLabelColor = colors.brandHeading,
        unfocusedLabelColor = colors.textSecondary,
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        cursorColor = colors.brandHeading
    )
    val fieldShape = RoundedCornerShape(14.dp)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        containerColor = colors.cardSurface,
        titleContentColor = colors.brandHeading,
        textContentColor = colors.textPrimary,
        modifier = Modifier.testTag("bulk_edit_dialog"),
        title = {
            Text(
                text = "Edit Row ${row.rowNumber}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Full Name *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("bulk_edit_fullname")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("bulk_edit_phone")
                )
                OutlinedTextField(
                    value = dob,
                    onValueChange = { dob = it },
                    label = { Text("Date of Birth (YYYY-MM-DD) *") },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("bulk_edit_dob")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("MALE", "FEMALE").forEach { option ->
                        val selected = gender.equals(option, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = { gender = option },
                            label = { Text(option, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NavyDeep,
                                selectedLabelColor = GoldBright,
                                containerColor = colors.surfaceSubtle,
                                labelColor = colors.textPrimary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = colors.divider,
                                selectedBorderColor = GoldPrimary.copy(alpha = 0.7f)
                            ),
                            modifier = Modifier.testTag("bulk_edit_gender_${option.lowercase()}")
                        )
                    }
                }
                OutlinedTextField(
                    value = emergencyContact,
                    onValueChange = { emergencyContact = it },
                    label = { Text("Emergency Contact Name *") },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("bulk_edit_emergency_name")
                )
                OutlinedTextField(
                    value = emergencyPhone,
                    onValueChange = { emergencyPhone = it },
                    label = { Text("Emergency Contact Phone *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("bulk_edit_emergency_phone")
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (Optional)") },
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("bulk_edit_notes")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(fullName, phone, dob, gender, emergencyContact, emergencyPhone, notes)
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = GoldBright),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("bulk_edit_save_button")
            ) {
                Text("Apply", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Cancel", color = colors.textSecondary) }
        }
    )
}

private fun resolveDisplayName(context: Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else null
        }
    }.getOrNull()
}

private fun readUriBytes(context: Context, uri: Uri): ByteArray? {
    return runCatching {
        context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
    }.getOrNull()
}

private fun writeUriBytes(context: Context, uri: Uri, bytes: ByteArray): Boolean {
    return runCatching {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(bytes)
            out.flush()
        }
        true
    }.getOrDefault(false)
}
