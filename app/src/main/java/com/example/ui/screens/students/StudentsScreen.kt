package com.example.ui.screens.students

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.AcademyOfflineBanner
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateCard
import com.example.ui.components.StudentListCard
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.NavySurface
import com.example.ui.theme.PureWhite

@Composable
fun StudentsScreen(
    viewModel: StudentsViewModel,
    onOpenStudentProfile: (String) -> Unit,
    onRegisterStudent: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = AcademyTheme.colors

    Scaffold(
        containerColor = colors.pageBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (state.canRegisterStudents) {
                FloatingActionButton(
                    onClick = onRegisterStudent,
                    containerColor = GoldPrimary,
                    contentColor = NavyDeep,
                    modifier = Modifier.testTag("fab_register_student")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Register new student"
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Compact Navy Header + Search & Status Filter
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NavyDeep)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "STUDENT DIRECTORY",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = GoldBright
                        )
                        Text(
                            text = "${state.totalMatching} Students",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = PureWhite
                        )
                    }
                    IconButton(
                        onClick = viewModel::refresh,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("students_refresh_button")
                    ) {
                        if (state.isRefreshing) {
                            CircularProgressIndicator(
                                color = GoldPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh student directory",
                                tint = PureWhite
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = viewModel::onSearchQueryChange,
                    placeholder = { Text("Search by full name or student ID…", color = colors.textSecondary) },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, tint = colors.iconTint)
                    },
                    trailingIcon = {
                        if (state.searchQuery.isNotBlank()) {
                            IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search", tint = colors.textSecondary)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.cardSurface,
                        unfocusedContainerColor = colors.cardSurface,
                        focusedBorderColor = GoldPrimary,
                        unfocusedBorderColor = colors.divider,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        cursorColor = colors.brandHeading
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("students_search_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudentStatusFilter.entries.forEach { filter ->
                        val selected = state.statusFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.onStatusFilterChange(filter) },
                            label = {
                                Text(
                                    text = filter.label,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldPrimary,
                                selectedLabelColor = NavyDeep,
                                containerColor = NavySurface,
                                labelColor = PureWhite
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = NavyElevated,
                                selectedBorderColor = GoldPrimary
                            ),
                            modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = GoldPrimary.copy(alpha = 0.32f))

            // Content Area
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when {
                    state.isLoading && state.visibleStudents.isEmpty() -> {
                        Box(modifier = Modifier.padding(16.dp)) {
                            LoadingStateCard("Fetching students from Biruk Taekwondo…")
                        }
                    }

                    state.errorMessage != null && state.visibleStudents.isEmpty() -> {
                        Box(modifier = Modifier.padding(16.dp)) {
                            ErrorStateCard(
                                message = state.errorMessage!!,
                                onRetry = viewModel::refresh
                            )
                        }
                    }

                    state.visibleStudents.isEmpty() -> {
                        Box(modifier = Modifier.padding(16.dp)) {
                            EmptyStateCard(
                                title = "No Matching Students",
                                subtitle = if (state.searchQuery.isNotBlank()) {
                                    "No students found matching \"${state.searchQuery}\"."
                                } else {
                                    "No students match the selected status filter."
                                },
                                icon = Icons.Default.Group,
                                actionLabel = when {
                                    state.searchQuery.isNotBlank() || state.statusFilter != StudentStatusFilter.ALL -> "Reset Filters"
                                    state.canRegisterStudents -> "Register Student"
                                    else -> null
                                },
                                onAction = if (state.searchQuery.isNotBlank() || state.statusFilter != StudentStatusFilter.ALL || state.canRegisterStudents) {
                                    {
                                        if (state.searchQuery.isNotBlank() || state.statusFilter != StudentStatusFilter.ALL) {
                                            viewModel.onSearchQueryChange("")
                                            viewModel.onStatusFilterChange(StudentStatusFilter.ALL)
                                        } else {
                                            onRegisterStudent()
                                        }
                                    }
                                } else null
                            )
                        }
                    }

                    else -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            if (!state.errorMessage.isNullOrBlank()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, top = 12.dp, end = 16.dp),
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    AcademyOfflineBanner(
                                        subtitle = state.errorMessage,
                                        onRetry = viewModel::refresh,
                                        modifier = Modifier.widthIn(max = 840.dp)
                                    )
                                }
                            }
                            BoxWithConstraints(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                val isTabletGrid = maxWidth >= 700.dp
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .widthIn(max = 840.dp),
                                    contentPadding = PaddingValues(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                if (isTabletGrid) {
                                    val chunked = state.visibleStudents.chunked(2)
                                    items(chunked) { rowItems ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            rowItems.forEach { student ->
                                                StudentListCard(
                                                    student = student,
                                                    onClick = { onOpenStudentProfile(student.studentId) },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            if (rowItems.size == 1) {
                                                Spacer(Modifier.weight(1f))
                                            }
                                        }
                                    }
                                } else {
                                    items(
                                        items = state.visibleStudents,
                                        key = { it.studentId.ifBlank { it.fullName + it.phone } }
                                    ) { student ->
                                        StudentListCard(
                                            student = student,
                                            onClick = { onOpenStudentProfile(student.studentId) }
                                        )
                                    }
                                }

                                // Pagination Bar
                                if (state.totalPages > 1) {
                                    item {
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(16.dp),
                                            color = colors.cardSurface,
                                            shadowElevation = if (colors.isDark) 0.dp else 1.5.dp,
                                            border = BorderStroke(1.dp, colors.divider)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                OutlinedButton(
                                                    onClick = { viewModel.goToPage(state.currentPage - 1) },
                                                    enabled = state.currentPage > 1,
                                                    shape = RoundedCornerShape(10.dp),
                                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.brandHeading),
                                                    border = BorderStroke(1.dp, colors.divider),
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("pagination_prev")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                                        contentDescription = "Previous page"
                                                    )
                                                    Text("Prev")
                                                }

                                                Text(
                                                    text = "Page ${state.currentPage} of ${state.totalPages}",
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                    color = colors.textPrimary
                                                )

                                                OutlinedButton(
                                                    onClick = { viewModel.goToPage(state.currentPage + 1) },
                                                    enabled = state.currentPage < state.totalPages,
                                                    shape = RoundedCornerShape(10.dp),
                                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.brandHeading),
                                                    border = BorderStroke(1.dp, colors.divider),
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("pagination_next")
                                                ) {
                                                    Text("Next")
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                        contentDescription = "Next page"
                                                    )
                                                }
                                            }
                                        }
                                    }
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
}
