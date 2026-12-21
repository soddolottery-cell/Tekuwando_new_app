package com.example.ui.screens.admin.operations

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.network.AcademyRole
import com.example.core.network.AnnouncementTimeUtils
import com.example.ui.components.AcademyCompactHeader
import com.example.ui.components.AcademyDonutChart
import com.example.ui.components.AcademyIconButton
import com.example.ui.components.ChartSlice
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateCard
import com.example.ui.components.SuccessBanner
import com.example.ui.components.formatCurrency
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDeep

@Composable
fun AdminStaffManagementScreen(
    viewModel: AdminStaffManagementViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = AcademyTheme.colors

    if (state.showCreateDialog) {
        val assignableRoles = listOf(
            AcademyRole.ACADEMY_ADMIN,
            AcademyRole.MASTER,
            AcademyRole.COACH,
            AcademyRole.ACCOUNTANT,
            AcademyRole.REGISTRATION_OFFICER
        )
        val staffFieldColors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.brandHeading,
            unfocusedBorderColor = colors.divider,
            focusedLabelColor = colors.brandHeading,
            unfocusedLabelColor = colors.textSecondary,
            focusedTextColor = colors.textPrimary,
            unfocusedTextColor = colors.textPrimary,
            cursorColor = colors.brandHeading
        )
        val staffFieldShape = RoundedCornerShape(14.dp)

        AlertDialog(
            onDismissRequest = viewModel::dismissCreateDialog,
            shape = RoundedCornerShape(22.dp),
            containerColor = colors.cardSurface,
            titleContentColor = colors.brandHeading,
            textContentColor = colors.textPrimary,
            title = { Text("Add Coach / Staff", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)) },
            text = {
                Column(
                    modifier = Modifier.imePadding().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = state.nameInput,
                        onValueChange = viewModel::onNameChange,
                        label = { Text("Full Name") },
                        singleLine = true,
                        shape = staffFieldShape,
                        colors = staffFieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = state.emailInput,
                        onValueChange = viewModel::onEmailChange,
                        label = { Text("Email Address") },
                        singleLine = true,
                        shape = staffFieldShape,
                        colors = staffFieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = state.phoneInput,
                        onValueChange = viewModel::onPhoneChange,
                        label = { Text("Phone Number") },
                        singleLine = true,
                        shape = staffFieldShape,
                        colors = staffFieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = state.passwordInput,
                        onValueChange = viewModel::onPasswordChange,
                        label = { Text("Initial Password (Optional)") },
                        singleLine = true,
                        shape = staffFieldShape,
                        colors = staffFieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = state.specializationInput,
                        onValueChange = viewModel::onSpecializationChange,
                        label = { Text("Specialization (e.g. Poomsae / Kyorugi)") },
                        singleLine = true,
                        shape = staffFieldShape,
                        colors = staffFieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Role", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                    assignableRoles.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { r ->
                                val selected = state.selectedRole == r
                                FilterChip(
                                    selected = selected,
                                    onClick = { viewModel.onRoleSelect(r) },
                                    label = {
                                        Text(
                                            text = r.displayLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        )
                                    },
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
                                        selectedBorderColor = GoldPrimary
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = viewModel::createStaff,
                    enabled = !state.isSubmitting,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = GoldBright),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Create", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(
                    onClick = viewModel::dismissCreateDialog,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Cancel", color = colors.textSecondary) }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.pageBackground)
    ) {
        AcademyCompactHeader(
            eyebrow = "ACADEMY TEAM",
            title = "Coaches & Staff",
            onBack = onBack,
            backTestTag = "admin_staff_back",
            actions = {
                AcademyIconButton(
                    onClick = viewModel::openCreateDialog,
                    icon = Icons.Default.Add,
                    contentDescription = "Add staff member"
                )
                AcademyIconButton(
                    onClick = viewModel::load,
                    icon = Icons.Default.Refresh,
                    contentDescription = "Refresh staff"
                )
            }
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 800.dp)
                    .testTag("admin_staff_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!state.successMessage.isNullOrBlank()) {
                    item { SuccessBanner(message = state.successMessage.orEmpty()) }
                }
                if (!state.errorMessage.isNullOrBlank()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.errorBg,
                            border = BorderStroke(1.dp, colors.errorFg.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_staff_error_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = colors.errorFg)
                                Text(
                                    text = state.errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.errorFg,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = viewModel::load,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("admin_staff_retry_button")
                                ) {
                                    Text("Retry", color = colors.errorFg, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                when {
                    state.isLoading -> item { LoadingStateCard("Loading coaches and staff…") }
                    state.staff.isEmpty() -> {
                        item {
                            EmptyStateCard(
                                title = "No Staff Listed Yet",
                                subtitle = "Add coaches, masters, accountants, or registration officers.",
                                icon = Icons.Default.Badge,
                                actionLabel = "Add Staff Member",
                                onAction = viewModel::openCreateDialog
                            )
                        }
                    }
                    else -> {
                        items(state.staff, key = { it.id.ifBlank { it.email } }) { member ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
                                border = BorderStroke(1.dp, colors.divider),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val initials = remember(member.name) {
                                            member.name.trim().split(" ")
                                                .filter { it.isNotBlank() }
                                                .take(2)
                                                .mapNotNull { it.firstOrNull()?.uppercaseChar() }
                                                .joinToString("")
                                                .ifBlank { "ST" }
                                        }
                                        Surface(
                                            shape = CircleShape,
                                            color = if (member.isActive) NavyDeep else colors.surfaceSubtle,
                                            border = BorderStroke(1.5.dp, if (member.isActive) GoldPrimary else colors.divider),
                                            modifier = Modifier.size(42.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = initials,
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = if (member.isActive) GoldBright else colors.textSecondary
                                                )
                                            }
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(member.name, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                            Text(member.email, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Surface(shape = RoundedCornerShape(50), color = colors.goldChipBg) {
                                                    Text(
                                                        text = member.role.displayLabel,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = colors.goldChipFg,
                                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                                    )
                                                }
                                                if (member.specialization.isNotBlank()) {
                                                    Text(member.specialization, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                                }
                                            }
                                        }
                                    }
                                    Switch(
                                        checked = member.isActive,
                                        onCheckedChange = { viewModel.toggleStaffActive(member) },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = GoldBright,
                                            checkedTrackColor = NavyDeep
                                        )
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

@Composable
fun AdminScheduleManagementScreen(
    viewModel: AdminScheduleManagementViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = AcademyTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.pageBackground)
    ) {
        AcademyCompactHeader(
            eyebrow = "DOJANG TIMETABLE",
            title = "Training Schedule",
            onBack = onBack,
            backTestTag = "admin_schedule_back",
            actions = {
                AcademyIconButton(
                    onClick = viewModel::load,
                    icon = Icons.Default.Refresh,
                    contentDescription = "Refresh schedule"
                )
            }
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 800.dp)
                    .testTag("admin_schedule_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (state.canManageSchedule) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
                            border = BorderStroke(1.dp, colors.divider),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            val schedFieldColors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.brandHeading,
                                unfocusedBorderColor = colors.divider,
                                focusedLabelColor = colors.brandHeading,
                                unfocusedLabelColor = colors.textSecondary,
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary,
                                cursorColor = colors.brandHeading
                            )
                            val schedFieldShape = RoundedCornerShape(14.dp)

                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Publish Training Session", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                OutlinedTextField(
                                    value = state.dayInput,
                                    onValueChange = viewModel::onDayChange,
                                    label = { Text("Days of Week *") },
                                    singleLine = true,
                                    shape = schedFieldShape,
                                    colors = schedFieldColors,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = state.timeInput,
                                    onValueChange = viewModel::onTimeChange,
                                    label = { Text("Time Range *") },
                                    singleLine = true,
                                    shape = schedFieldShape,
                                    colors = schedFieldColors,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = state.groupInput,
                                    onValueChange = viewModel::onGroupChange,
                                    label = { Text("Training Group / Belt Level *") },
                                    singleLine = true,
                                    shape = schedFieldShape,
                                    colors = schedFieldColors,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = state.coachInput,
                                        onValueChange = viewModel::onCoachChange,
                                        label = { Text("Coach") },
                                        singleLine = true,
                                        shape = schedFieldShape,
                                        colors = schedFieldColors,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = state.locationInput,
                                        onValueChange = viewModel::onLocationChange,
                                        label = { Text("Dojang Hall") },
                                        singleLine = true,
                                        shape = schedFieldShape,
                                        colors = schedFieldColors,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Button(
                                    onClick = viewModel::addSession,
                                    enabled = !state.isSubmitting,
                                    colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = GoldBright),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("schedule_add_button")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Add Class Session", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.surfaceSubtle,
                            border = BorderStroke(1.dp, colors.divider),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("schedule_readonly_notice")
                        ) {
                            Text(
                                text = "Read-only schedule view. Admin or Master accounts manage timetable edits.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                if (!state.successMessage.isNullOrBlank()) {
                    item { SuccessBanner(message = state.successMessage.orEmpty()) }
                }
                if (!state.errorMessage.isNullOrBlank()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.errorBg,
                            border = BorderStroke(1.dp, colors.errorFg.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_schedule_error_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = colors.errorFg)
                                Text(
                                    text = state.errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.errorFg,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = viewModel::load,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("admin_schedule_retry_button")
                                ) {
                                    Text("Retry", color = colors.errorFg, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                when {
                    state.isLoading -> item { LoadingStateCard("Loading training timetable…") }
                    state.schedules.isEmpty() -> {
                        item {
                            EmptyStateCard(
                                title = "No Schedule Sessions Yet",
                                subtitle = "Add weekly Taekwondo training sessions above.",
                                icon = Icons.Default.CalendarMonth
                            )
                        }
                    }
                    else -> {
                        items(state.schedules, key = { it.id }) { item ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
                                border = BorderStroke(1.dp, colors.divider),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = "${item.dayOfWeek} • ${item.timeRange}",
                                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = colors.brandHeading
                                        )
                                        Text(item.groupName, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                        val meta = listOfNotNull(
                                            item.coach.takeIf { it.isNotBlank() }?.let { "Coach: $it" },
                                            item.location.takeIf { it.isNotBlank() }
                                        ).joinToString(" • ")
                                        if (meta.isNotBlank()) {
                                            Text(meta, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                        }
                                    }
                                    if (state.canManageSchedule) {
                                        IconButton(onClick = { viewModel.deleteSession(item.id) }) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "Delete session",
                                                tint = colors.errorFg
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

@Composable
fun AdminReportsAnalyticsScreen(
    viewModel: AdminReportsAnalyticsViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = AcademyTheme.colors
    val a = state.analytics

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.pageBackground)
    ) {
        AcademyCompactHeader(
            eyebrow = "ACADEMY INTELLIGENCE",
            title = "Reports & Audit Trail",
            onBack = onBack,
            backTestTag = "admin_reports_back",
            actions = {
                AcademyIconButton(
                    onClick = viewModel::load,
                    icon = Icons.Default.Refresh,
                    contentDescription = "Refresh reports"
                )
            }
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 800.dp)
                    .testTag("admin_reports_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when {
                    state.isLoading -> item { LoadingStateCard("Computing live academy analytics…") }
                    state.errorMessage != null -> item { ErrorStateCard(state.errorMessage.orEmpty(), onRetry = viewModel::load) }
                    else -> {
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
                                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f)),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                modifier = Modifier.testTag("reports_status_demographics_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text("Membership & Gender Statistics", style = MaterialTheme.typography.titleMedium, color = colors.brandHeading)
                                    HorizontalDivider(color = colors.divider)
                                    AcademyDonutChart(
                                        slices = listOf(
                                            ChartSlice("Active", a.activeStudents, colors.successFg),
                                            ChartSlice("Inactive", a.inactiveStudents, colors.warningFg),
                                            ChartSlice("Terminated", a.terminatedStudents, colors.errorFg)
                                        ),
                                        centerValue = a.totalStudents.toString(),
                                        centerLabel = "Status",
                                        chartSize = 96.dp,
                                        ringWidth = 12.dp,
                                        modifier = Modifier.testTag("reports_membership_donut_chart")
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        ReportMetricPill("Active", a.activeStudents, colors.successBg, colors.successFg, Modifier.weight(1f))
                                        ReportMetricPill("Inactive", a.inactiveStudents, colors.warningBg, colors.warningFg, Modifier.weight(1f))
                                        ReportMetricPill("Terminated", a.terminatedStudents, colors.errorBg, colors.errorFg, Modifier.weight(1f))
                                    }
                                    HorizontalDivider(color = colors.divider)
                                    val otherGender = (a.totalStudents - a.maleStudents - a.femaleStudents).coerceAtLeast(0)
                                    AcademyDonutChart(
                                        slices = buildList {
                                            add(ChartSlice("Male", a.maleStudents, InfoBlue))
                                            add(ChartSlice("Female", a.femaleStudents, GoldPrimary))
                                            if (otherGender > 0) add(ChartSlice("Other", otherGender, colors.textSecondary))
                                        },
                                        centerValue = a.totalStudents.toString(),
                                        centerLabel = "Gender",
                                        chartSize = 96.dp,
                                        ringWidth = 12.dp,
                                        modifier = Modifier.testTag("reports_gender_donut_chart")
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        ReportMetricPill("Male", a.maleStudents, colors.surfaceSubtle, colors.brandHeading, Modifier.weight(1f))
                                        ReportMetricPill("Female", a.femaleStudents, colors.goldChipBg, colors.goldChipFg, Modifier.weight(1f))
                                        ReportMetricPill("Total", a.totalStudents, colors.surfaceSubtle, colors.brandHeading, Modifier.weight(1f))
                                    }
                                    state.feeSettings?.let { fee ->
                                        HorizontalDivider(color = colors.divider)
                                        Text(
                                            text = "Current Standard Monthly Fee: ${formatCurrency(fee.currentFee, fee.currency)}",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = colors.brandHeading
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
                                border = BorderStroke(1.dp, colors.divider),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                modifier = Modifier.testTag("reports_belt_breakdown_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("Belt Color Breakdown", style = MaterialTheme.typography.titleMedium, color = colors.brandHeading)
                                    HorizontalDivider(color = colors.divider)
                                    val denom = a.totalStudents.coerceAtLeast(1).toFloat()
                                    a.beltCounts.forEach { stat ->
                                        val animatedRatio by animateFloatAsState(
                                            targetValue = (stat.count / denom).coerceIn(0f, 1f),
                                            animationSpec = tween(durationMillis = 450),
                                            label = "beltBreakdownProgress"
                                        )
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(stat.beltName, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                                                Text(
                                                    text = "${stat.count}",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                                                    color = colors.brandHeading
                                                )
                                            }
                                            LinearProgressIndicator(
                                                progress = { animatedRatio },
                                                color = GoldPrimary,
                                                trackColor = colors.surfaceSubtle,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(6.dp)
                                                    .clip(RoundedCornerShape(50))
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (state.duplicateLogs.isNotEmpty()) {
                            item {
                                Text("Duplicate Payment Prevention Logs", style = MaterialTheme.typography.titleMedium, color = colors.brandHeading)
                            }
                            items(state.duplicateLogs, key = { it.id }) { dup ->
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
                                    border = BorderStroke(1.dp, colors.divider),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("${dup.beneficiaryStudentId} • ${dup.billingPeriodLabel}", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                        Text(dup.reason.ifBlank { "Duplicate month blocked" }, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                    }
                                }
                            }
                        }

                        item {
                            Text("Admin Audit Trail", style = MaterialTheme.typography.titleMedium, color = colors.brandHeading)
                        }
                        if (state.auditLogs.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "No Audit Entries Loaded",
                                    subtitle = "Administrative actions recorded by the server appear here.",
                                    icon = Icons.Default.Analytics
                                )
                            }
                        } else {
                            items(state.auditLogs, key = { it.id.ifBlank { it.timestamp + it.action } }) { log ->
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
                                    border = BorderStroke(1.dp, colors.divider),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(log.action.ifBlank { "ACTION" }, style = MaterialTheme.typography.titleSmall, color = colors.brandHeading)
                                            Text(AnnouncementTimeUtils.formatReadableDate(log.timestamp), style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"), color = colors.textSecondary)
                                        }
                                        Text("${log.actorEmail} (${log.actorRole})", style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                                        if (log.details.isNotBlank()) {
                                            Text(log.details, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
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

@Composable
private fun ReportMetricPill(
    label: String,
    count: Int,
    bg: androidx.compose.ui.graphics.Color,
    fg: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(shape = RoundedCornerShape(12.dp), color = bg, modifier = modifier) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = fg)
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = fg
            )
        }
    }
}
