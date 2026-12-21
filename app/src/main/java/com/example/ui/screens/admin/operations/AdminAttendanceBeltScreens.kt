package com.example.ui.screens.admin.operations

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.network.AttendanceStatus
import com.example.ui.components.AcademyCompactHeader
import com.example.ui.components.AcademyIconButton
import com.example.ui.components.BeltBadge
import com.example.ui.components.BeltConstants
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateCard
import com.example.ui.components.SuccessBanner
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDeep

@Composable
fun AdminAttendanceScreen(
    viewModel: AdminAttendanceViewModel,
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
            eyebrow = "DOJANG ROLL CALL",
            title = "Attendance Management",
            onBack = onBack,
            backTestTag = "admin_attendance_back",
            actions = {
                AcademyIconButton(
                    onClick = viewModel::load,
                    icon = Icons.Default.Refresh,
                    contentDescription = "Refresh attendance"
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
                    .testTag("admin_attendance_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
                        border = BorderStroke(1.dp, colors.divider),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
                    ) {
                        val sessionFieldColors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.brandHeading,
                            unfocusedBorderColor = colors.divider,
                            focusedLabelColor = colors.brandHeading,
                            unfocusedLabelColor = colors.textSecondary,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary,
                            cursorColor = colors.brandHeading
                        )
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Session Details", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Surface(shape = RoundedCornerShape(50), color = colors.goldChipBg) {
                                    Text(
                                        text = state.ethiopianDateLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = colors.goldChipFg,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = state.selectedDate,
                                onValueChange = viewModel::onDateChange,
                                label = { Text("Date (YYYY-MM-DD)") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = sessionFieldColors,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = state.sessionName,
                                onValueChange = viewModel::onSessionNameChange,
                                label = { Text("Session Title") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = sessionFieldColors,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = viewModel::markAllPresent,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, colors.divider),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.brandHeading),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("attendance_mark_all_present")
                                ) {
                                    Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("All Present")
                                }
                                Button(
                                    onClick = viewModel::submitAttendance,
                                    enabled = !state.isSubmitting && state.students.isNotEmpty(),
                                    colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = GoldBright),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("attendance_save_button")
                                ) {
                                    if (state.isSubmitting) {
                                        CircularProgressIndicator(color = GoldBright, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                    } else {
                                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Save Roll", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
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
                                .testTag("admin_attendance_error_banner")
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
                                        .testTag("admin_attendance_retry_button")
                                ) {
                                    Text("Retry", color = colors.errorFg, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                when {
                    state.isLoading -> item { LoadingStateCard("Loading active students…") }
                    state.students.isEmpty() && !state.errorMessage.isNullOrBlank() -> {
                        item {
                            ErrorStateCard(
                                message = state.errorMessage.orEmpty(),
                                onRetry = viewModel::load
                            )
                        }
                    }
                    state.students.isEmpty() -> {
                        item {
                            EmptyStateCard(
                                title = "No Active Students",
                                subtitle = "Active students appear here for daily training roll call.",
                                icon = Icons.Default.FactCheck
                            )
                        }
                    }
                    else -> {
                        items(state.students, key = { it.studentId }) { student ->
                            val selectedStatus = state.statusByStudentId[student.studentId] ?: AttendanceStatus.PRESENT
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
                                border = BorderStroke(1.dp, colors.divider),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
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
                                            Text(student.fullName, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                            Text(
                                                text = student.studentId,
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                                color = colors.textSecondary
                                            )
                                        }
                                        BeltBadge(belt = student.belt)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        AttendanceStatus.entries.forEach { st ->
                                            val isSelected = selectedStatus == st
                                            val (selBg, selFg) = when (st) {
                                                AttendanceStatus.PRESENT -> colors.successBg to colors.successFg
                                                AttendanceStatus.ABSENT -> colors.errorBg to colors.errorFg
                                                AttendanceStatus.LATE -> colors.warningBg to colors.warningFg
                                                AttendanceStatus.EXCUSED -> colors.goldChipBg to colors.goldChipFg
                                            }
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = { viewModel.setStudentAttendance(student.studentId, st) },
                                                label = {
                                                    Text(
                                                        text = st.label,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                        )
                                                    )
                                                },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = selBg,
                                                    selectedLabelColor = selFg,
                                                    containerColor = colors.surfaceSubtle,
                                                    labelColor = colors.textPrimary
                                                ),
                                                border = FilterChipDefaults.filterChipBorder(
                                                    enabled = true,
                                                    selected = isSelected,
                                                    borderColor = colors.divider,
                                                    selectedBorderColor = selFg.copy(alpha = 0.5f)
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("att_${student.studentId}_${st.name.lowercase()}")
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
fun AdminBeltManagementScreen(
    viewModel: AdminBeltManagementViewModel,
    onBack: () -> Unit,
    onOpenStudentProfile: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = AcademyTheme.colors
    val filteredStudents = remember(state.students, state.searchQuery) {
        val q = state.searchQuery.trim().lowercase()
        if (q.isBlank()) state.students
        else state.students.filter {
            it.fullName.lowercase().contains(q) ||
                it.studentId.lowercase().contains(q) ||
                it.belt.lowercase().contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.pageBackground)
    ) {
        AcademyCompactHeader(
            eyebrow = "CURRICULUM & RANKS",
            title = "Belt Management",
            onBack = onBack,
            backTestTag = "admin_belts_back",
            actions = {
                AcademyIconButton(
                    onClick = viewModel::load,
                    icon = Icons.Default.Refresh,
                    contentDescription = "Refresh belt ranks"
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
                    .testTag("admin_belts_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Belt Distribution", style = MaterialTheme.typography.titleMedium, color = colors.brandHeading)
                            HorizontalDivider(color = colors.divider)
                            state.analytics.beltCounts.chunked(3).forEach { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    row.forEach { stat ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = colors.surfaceSubtle,
                                            border = BorderStroke(1.dp, colors.divider),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Text(stat.beltName, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                                Text(
                                                    text = stat.count.toString(),
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontFamily = JetBrainsMonoFontFamily,
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = colors.brandHeading
                                                )
                                            }
                                        }
                                    }
                                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = viewModel::onSearchQueryChange,
                        placeholder = { Text("Search student or belt rank…") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = colors.iconTint) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colors.cardSurface,
                            unfocusedContainerColor = colors.cardSurface,
                            focusedBorderColor = colors.brandHeading,
                            unfocusedBorderColor = colors.divider,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary,
                            cursorColor = colors.brandHeading
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (!state.successMessage.isNullOrBlank()) {
                    item { SuccessBanner(message = state.successMessage.orEmpty()) }
                }
                if (!state.errorMessage.isNullOrBlank()) {
                    item { ErrorStateCard(message = state.errorMessage.orEmpty(), onRetry = viewModel::load) }
                }

                when {
                    state.isLoading -> item { LoadingStateCard("Loading student belt ranks…") }
                    filteredStudents.isEmpty() -> {
                        item {
                            EmptyStateCard(
                                title = "No Matching Students",
                                subtitle = "Students appear here once enrolled.",
                                icon = Icons.Default.MilitaryTech
                            )
                        }
                    }
                    else -> {
                        items(filteredStudents, key = { it.studentId }) { student ->
                            var menuExpanded by remember { mutableStateOf(false) }
                            val isUpdating = state.updatingStudentId == student.studentId
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
                                border = BorderStroke(1.dp, colors.divider),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenStudentProfile(student.studentId) }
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
                                        val initials = remember(student.fullName) {
                                            student.fullName.trim().split(" ")
                                                .filter { it.isNotBlank() }
                                                .take(2)
                                                .mapNotNull { it.firstOrNull()?.uppercaseChar() }
                                                .joinToString("")
                                                .ifBlank { "BT" }
                                        }
                                        Surface(
                                            shape = CircleShape,
                                            color = NavyDeep,
                                            border = BorderStroke(1.5.dp, GoldPrimary),
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = initials,
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = GoldBright
                                                )
                                            }
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(student.fullName, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = student.studentId,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                                    color = colors.textSecondary
                                                )
                                                BeltBadge(belt = student.belt)
                                            }
                                        }
                                    }
                                    Box {
                                        OutlinedButton(
                                            onClick = { menuExpanded = true },
                                            enabled = !isUpdating,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, colors.divider),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.brandHeading),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("promote_belt_${student.studentId}")
                                        ) {
                                            if (isUpdating) {
                                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                            } else {
                                                Text("Promote")
                                            }
                                        }
                                        DropdownMenu(
                                            expanded = menuExpanded,
                                            onDismissRequest = { menuExpanded = false }
                                        ) {
                                            BeltConstants.belts.forEach { beltOption ->
                                                DropdownMenuItem(
                                                    text = { Text(beltOption) },
                                                    onClick = {
                                                        menuExpanded = false
                                                        viewModel.promoteBelt(student, beltOption)
                                                    }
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
