package com.example.ui.screens.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.network.BeltCountStat
import com.example.ui.screens.student.DojoProfileColors
import com.example.ui.screens.student.DojoProfileType
import com.example.ui.screens.student.resolveDojoBeltAccent

/**
 * Full-screen M3 search overlay matching Amharic and Latin names, IDs, and phones
 * across Students, Payments, and Exams with recent searches.
 */
@Composable
internal fun AdminGlobalSearchOverlay(
    state: DashboardUiState,
    copy: AdminDashboardCopy,
    colors: DojoProfileColors,
    onQueryChange: (String) -> Unit,
    onFilterChange: (DashboardSearchFilter) -> Unit,
    onSubmitQuery: (String) -> Unit,
    onClearRecent: () -> Unit,
    onSelectResult: (SearchResultItem) -> Unit,
    onDismiss: () -> Unit
) {
    val results = state.searchResults()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = colors.background,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .testTag("admin_search_overlay")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = copy.close, tint = colors.inkPrimary)
                    }
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        placeholder = {
                            Text(copy.searchPlaceholder, style = DojoProfileType.body, color = colors.inkMuted)
                        },
                        trailingIcon = if (state.searchQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = { onQueryChange("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = copy.searchClear, tint = colors.inkMuted)
                                }
                            }
                        } else null,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.inkPrimary,
                            unfocusedBorderColor = colors.hairline,
                            focusedContainerColor = colors.surfaceContainerLow,
                            unfocusedContainerColor = colors.surfaceContainerLow,
                            focusedTextColor = colors.inkPrimary,
                            unfocusedTextColor = colors.inkPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_search_input")
                    )
                    Spacer(Modifier.size(8.dp))
                }

                // Filter chips: All / Students / Payments / Exams (role-aware)
                val filters = buildList {
                    add(DashboardSearchFilter.ALL to copy.filterAll)
                    add(DashboardSearchFilter.STUDENTS to copy.filterStudents)
                    if (state.canSeeFinance) add(DashboardSearchFilter.PAYMENTS to copy.filterPayments)
                    if (state.permissions.canManageExams) add(DashboardSearchFilter.EXAMS to copy.filterExams)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filters.forEach { (filter, label) ->
                        val selected = state.searchFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { onFilterChange(filter) },
                            label = { Text(label, style = DojoProfileType.label.copy(fontSize = 13.sp)) },
                            shape = RoundedCornerShape(12.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.inkPrimary,
                                selectedLabelColor = colors.buttonInk,
                                containerColor = colors.surfaceContainerLow,
                                labelColor = colors.inkPrimary
                            ),
                            border = null,
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                HorizontalDivider(color = colors.hairline)

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (state.searchQuery.isBlank() && state.recentSearches.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(copy.searchRecent, style = DojoProfileType.label, color = colors.inkMuted)
                                TextButton(onClick = onClearRecent, modifier = Modifier.heightIn(min = 48.dp)) {
                                    Text(copy.searchClear, color = colors.inkSecondary)
                                }
                            }
                        }
                        items(state.recentSearches) { query ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { onQueryChange(query) }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Rounded.History, contentDescription = null, tint = colors.inkMuted, modifier = Modifier.size(18.dp))
                                Text(query, style = DojoProfileType.body, color = colors.inkPrimary)
                            }
                        }
                    }

                    if (results.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.inkMuted, modifier = Modifier.size(28.dp))
                                    Text(copy.searchEmpty, style = DojoProfileType.body, color = colors.inkMuted)
                                }
                            }
                        }
                    } else {
                        items(results, key = { it.id }) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .clickable {
                                        onSubmitQuery(state.searchQuery)
                                        onSelectResult(item)
                                    }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(colors.surfaceContainerLow),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = when (item.filter) {
                                            DashboardSearchFilter.PAYMENTS -> Icons.Rounded.ReceiptLong
                                            DashboardSearchFilter.EXAMS -> Icons.Rounded.School
                                            else -> Icons.Rounded.HowToReg
                                        },
                                        contentDescription = null,
                                        tint = colors.inkPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = item.title,
                                        style = DojoProfileType.body.copy(fontWeight = FontWeight.Medium),
                                        color = colors.inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.subtitle,
                                        style = DojoProfileType.caption,
                                        color = colors.inkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.inkMuted, modifier = Modifier.size(18.dp))
                            }
                            HorizontalDivider(color = colors.hairline, modifier = Modifier.padding(start = 64.dp, end = 16.dp))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Speed-dial bottom sheet triggered by the Extended "Register student" FAB.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun QuickCreateSheet(
    state: DashboardUiState,
    copy: AdminDashboardCopy,
    colors: DojoProfileColors,
    onRegisterStudent: () -> Unit,
    onTakeAttendance: () -> Unit,
    onRecordPayment: () -> Unit,
    onAddExam: () -> Unit,
    onDismiss: () -> Unit
) {
    val actions = buildList<Triple<String, ImageVector, () -> Unit>> {
        if (state.permissions.canRegisterStudents) {
            add(Triple(copy.registerStudentFab, Icons.Rounded.PersonAdd, onRegisterStudent))
        }
        if (state.permissions.canRecordAttendance) {
            add(Triple(copy.takeAttendance, Icons.Rounded.FactCheck, onTakeAttendance))
        }
        if (state.permissions.canReviewPayments || state.permissions.canManageFeeSettings) {
            add(Triple(copy.recordPaymentAction, Icons.Rounded.Payments, onRecordPayment))
        }
        if (state.permissions.canManageExams) {
            add(Triple(copy.addExamAction, Icons.Rounded.School, onAddExam))
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        containerColor = colors.surface,
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.inkMuted.copy(alpha = 0.45f)) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = copy.quickCreateTitle,
                style = DojoProfileType.title.copy(fontSize = 18.sp),
                color = colors.inkPrimary,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            actions.forEachIndexed { idx, (label, icon, action) ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (idx == 0) colors.surfaceContainerLow else Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .clickable {
                            onDismiss()
                            action()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(icon, contentDescription = null, tint = colors.inkPrimary, modifier = Modifier.size(20.dp))
                        Text(label, style = DojoProfileType.body.copy(fontWeight = FontWeight.Medium), color = colors.inkPrimary, modifier = Modifier.weight(1f))
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.inkMuted, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

/**
 * Belt-distribution legend modal bottom sheet opened when tapping the segmented belt bar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BeltDistributionSheet(
    beltCounts: List<BeltCountStat>,
    copy: AdminDashboardCopy,
    colors: DojoProfileColors,
    onSelectBelt: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        containerColor = colors.surface,
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.inkMuted.copy(alpha = 0.45f)) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(copy.beltDistributionTitle, style = DojoProfileType.title.copy(fontSize = 18.sp), color = colors.inkPrimary)
            beltCounts.filter { it.count > 0 }.forEach { stat ->
                val accent = resolveDojoBeltAccent(stat.beltName, colors.isDark)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable {
                            onDismiss()
                            onSelectBelt()
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(accent.fill)
                            .border(1.dp, accent.border, CircleShape)
                    )
                    Text("${stat.beltName} Belt", style = DojoProfileType.body, color = colors.inkPrimary, modifier = Modifier.weight(1f))
                    Text(
                        text = stat.count.toString(),
                        style = DojoProfileType.body.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                        color = colors.inkPrimary
                    )
                }
            }
        }
    }
}

/**
 * Notifications bottom sheet listing real actionable alerts deep-linking to filtered screens.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DashboardNotificationsSheet(
    items: List<AttentionItem>,
    copy: AdminDashboardCopy,
    colors: DojoProfileColors,
    onItemClick: (AttentionItem) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        containerColor = colors.surface,
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.inkMuted.copy(alpha = 0.45f)) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(copy.notificationsContentDesc, style = DojoProfileType.title.copy(fontSize = 18.sp), color = colors.inkPrimary)
            if (items.isEmpty()) {
                Row(
                    modifier = Modifier.padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.activeDot, modifier = Modifier.size(18.dp))
                    Text(copy.allCaughtUp, style = DojoProfileType.body, color = colors.inkSecondary)
                }
            } else {
                items.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clickable {
                                onDismiss()
                                onItemClick(item)
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    when (item.tone) {
                                        AttentionTone.ERROR -> colors.errorText
                                        AttentionTone.WARNING -> colors.warningText
                                        AttentionTone.NEUTRAL -> colors.inkMuted
                                    }
                                )
                        )
                        Text(item.title, style = DojoProfileType.body, color = colors.inkPrimary, modifier = Modifier.weight(1f))
                        Text(item.actionLabel, style = DojoProfileType.label, color = colors.linkTint)
                    }
                    HorizontalDivider(color = colors.hairline)
                }
            }
        }
    }
}

/**
 * First-time empty academy onboarding checklist shown instead of zeroed stats.
 */
@Composable
internal fun NewAcademyChecklistCard(
    hasLogo: Boolean,
    hasFee: Boolean,
    hasStudent: Boolean,
    copy: AdminDashboardCopy,
    colors: DojoProfileColors,
    onSetupFee: () -> Unit,
    onRegisterFirstStudent: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("new_academy_checklist")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(copy.newAcademyTitle, style = DojoProfileType.title.copy(fontSize = 18.sp), color = colors.inkPrimary)
            Text(copy.newAcademySubtitle, style = DojoProfileType.body, color = colors.inkSecondary)
            Spacer(Modifier.height(2.dp))
            ChecklistRow(copy.onboardingStepLogo, done = hasLogo, colors = colors, onClick = onOpenSettings)
            HorizontalDivider(color = colors.hairline)
            ChecklistRow(copy.onboardingStepFee, done = hasFee, colors = colors, onClick = onSetupFee)
            HorizontalDivider(color = colors.hairline)
            ChecklistRow(copy.onboardingStepStudent, done = hasStudent, colors = colors, onClick = onRegisterFirstStudent)
        }
    }
}

@Composable
private fun ChecklistRow(
    label: String,
    done: Boolean,
    colors: DojoProfileColors,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = if (done) Icons.Rounded.Check else Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = if (done) colors.activeDot else colors.inkSecondary,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = DojoProfileType.body.copy(fontWeight = if (done) FontWeight.Normal else FontWeight.Medium),
            color = if (done) colors.inkMuted else colors.inkPrimary,
            modifier = Modifier.weight(1f)
        )
    }
}
