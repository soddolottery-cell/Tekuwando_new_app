package com.example.ui.screens.students

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.text.NumberFormat
import java.util.Locale
import coil.compose.AsyncImage
import com.example.core.network.Student
import com.example.core.network.StudentStatus
import com.example.core.network.JsonParsers
import com.example.ui.components.AcademyOfflineBanner
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateCard
import com.example.ui.theme.AcademyTheme

private val DirectoryNavy = Color(0xFF101D35)
private val DirectoryGold = Color(0xFFF5B942)
private val DirectoryText = Color(0xFF101828)
private val DirectorySecondary = Color(0xFF667085)
private val DirectoryDivider = Color(0xFFEAECF0)
private val DirectoryGreen = Color(0xFF067647)
private val DirectoryGreenBg = Color(0xFFECFDF3)
private val DirectoryGray = Color(0xFF475467)
private val DirectoryGrayBg = Color(0xFFF2F4F7)
private val DirectoryRed = Color(0xFFB42318)
private val DirectoryRedBg = Color(0xFFFEF3F2)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentsScreen(
    viewModel: StudentsViewModel,
    onOpenStudentProfile: (String) -> Unit,
    onRegisterStudent: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = AcademyTheme.colors
    var showFilterSheet by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = colors.pageBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(start = 18.dp, end = 12.dp, top = 10.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Students",
                            color = DirectoryNavy,
                            fontSize = 25.sp,
                            lineHeight = 30.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${NumberFormat.getIntegerInstance(Locale.US).format(state.totalMatching)} students",
                            color = DirectorySecondary,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    IconButton(
                        onClick = viewModel::refresh,
                        modifier = Modifier.size(44.dp).testTag("students_refresh_button")
                    ) {
                        if (state.isRefreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(19.dp),
                                color = DirectoryNavy,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh students", tint = DirectoryNavy)
                        }
                    }
                    if (state.canRegisterStudents) {
                        Button(
                            onClick = onRegisterStudent,
                            modifier = Modifier.heightIn(min = 42.dp).testTag("header_register_student"),
                            shape = RoundedCornerShape(11.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DirectoryGold,
                                contentColor = DirectoryNavy
                            )
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = viewModel::onSearchQueryChange,
                        placeholder = {
                            Text(
                                "Search name, ID or phone",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = DirectorySecondary
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null, tint = DirectorySecondary)
                        },
                        trailingIcon = {
                            if (state.searchQuery.isNotBlank()) {
                                IconButton(
                                    onClick = { viewModel.onSearchQueryChange("") },
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color(0xFFF7F8FA),
                            unfocusedContainerColor = Color(0xFFF7F8FA),
                            focusedBorderColor = DirectoryNavy,
                            unfocusedBorderColor = DirectoryDivider,
                            focusedTextColor = DirectoryText,
                            unfocusedTextColor = DirectoryText,
                            cursorColor = DirectoryNavy
                        ),
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("students_search_input")
                    )
                    IconButton(
                        onClick = { showFilterSheet = true },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFF2F4F7))
                            .testTag("students_filter_button")
                    ) {
                        Icon(Icons.Default.FilterList, contentDescription = "Choose student status filter", tint = DirectoryNavy)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StudentStatusFilter.entries.forEach { filter ->
                        val selected = state.statusFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.onStatusFilterChange(filter) },
                            label = {
                                Text(
                                    filter.label,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    fontSize = 13.sp
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DirectoryNavy,
                                selectedLabelColor = Color.White,
                                containerColor = Color.White,
                                labelColor = DirectorySecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = DirectoryDivider,
                                selectedBorderColor = DirectoryNavy
                            ),
                            modifier = Modifier.heightIn(min = 36.dp)
                                .testTag("filter_chip_${filter.name.lowercase()}")
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${state.totalMatching} results",
                        color = DirectorySecondary,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            HorizontalDivider(color = DirectoryDivider, thickness = 1.dp)

            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                when {
                    state.isLoading && state.visibleStudents.isEmpty() -> {
                        Box(Modifier.padding(16.dp)) {
                            LoadingStateCard("Loading students…")
                        }
                    }
                    state.errorMessage != null && state.visibleStudents.isEmpty() -> {
                        Box(Modifier.padding(16.dp)) {
                            ErrorStateCard(message = state.errorMessage!!, onRetry = viewModel::refresh)
                        }
                    }
                    state.visibleStudents.isEmpty() -> {
                        Box(Modifier.padding(16.dp)) {
                            EmptyStateCard(
                                title = if (state.searchQuery.isNotBlank()) "No students found" else "No students to display",
                                subtitle = if (state.searchQuery.isNotBlank()) {
                                    "Try another name, student ID or phone number."
                                } else {
                                    "No students match the selected status."
                                },
                                icon = Icons.Default.Group,
                                actionLabel = if (state.searchQuery.isNotBlank() || state.statusFilter != StudentStatusFilter.ALL) "Clear search and filters" else if (state.canRegisterStudents) "Register student" else null,
                                onAction = if (state.searchQuery.isNotBlank() || state.statusFilter != StudentStatusFilter.ALL) {
                                    {
                                        viewModel.onSearchQueryChange("")
                                        viewModel.onStatusFilterChange(StudentStatusFilter.ALL)
                                    }
                                } else if (state.canRegisterStudents) onRegisterStudent else null
                            )
                        }
                    }
                    else -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            if (!state.errorMessage.isNullOrBlank()) {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    AcademyOfflineBanner(
                                        subtitle = state.errorMessage,
                                        onRetry = viewModel::refresh,
                                        modifier = Modifier.widthIn(max = 840.dp)
                                    )
                                }
                            }
                            LazyColumn(
                                modifier = Modifier.fillMaxSize().widthIn(max = 900.dp),
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 20.dp),
                                verticalArrangement = Arrangement.Top
                            ) {
                                items(
                                    items = state.visibleStudents,
                                    key = { it.studentId.ifBlank { it.fullName + it.phone } }
                                ) { student ->
                                    StudentDirectoryRow(
                                        student = student,
                                        onClick = { onOpenStudentProfile(student.studentId) }
                                    )
                                    HorizontalDivider(
                                        color = DirectoryDivider,
                                        thickness = 1.dp,
                                        modifier = Modifier.padding(start = 54.dp)
                                    )
                                }

                                if (state.totalPages > 1) {
                                    item {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            OutlinedButton(
                                                onClick = { viewModel.goToPage(state.currentPage - 1) },
                                                enabled = state.currentPage > 1,
                                                modifier = Modifier.heightIn(min = 44.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp)
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous page")
                                                Text("Previous")
                                            }
                                            Text(
                                                "Page ${state.currentPage} of ${state.totalPages}",
                                                color = DirectorySecondary,
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                            OutlinedButton(
                                                onClick = { viewModel.goToPage(state.currentPage + 1) },
                                                enabled = state.currentPage < state.totalPages,
                                                modifier = Modifier.heightIn(min = 44.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp)
                                            ) {
                                                Text("Next")
                                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next page")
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

    if (showFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            containerColor = Color.White
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Filter students", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = DirectoryNavy)
                Text("Choose a membership status", color = DirectorySecondary, style = MaterialTheme.typography.bodySmall)
                StudentStatusFilter.entries.forEach { filter ->
                    val selected = state.statusFilter == filter
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                viewModel.onStatusFilterChange(filter)
                                showFilterSheet = false
                            }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(filter.label, modifier = Modifier.weight(1f), color = DirectoryText, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
                        if (selected) Icon(Icons.Default.Check, contentDescription = "Selected", tint = DirectoryNavy)
                    }
                }
                OutlinedButton(
                    onClick = {
                        viewModel.onStatusFilterChange(StudentStatusFilter.ALL)
                        viewModel.onSearchQueryChange("")
                        showFilterSheet = false
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)
                ) {
                    Text("Reset search and filters")
                }
            }
        }
    }
}

@Composable
private fun StudentDirectoryRow(
    student: Student,
    onClick: () -> Unit
) {
    val avatarPalette = listOf(
        Color(0xFFE8F1FB) to Color(0xFF25456E),
        Color(0xFFE8F5EE) to Color(0xFF176B45),
        Color(0xFFF0EBFA) to Color(0xFF6941A5),
        Color(0xFFFFF3DF) to Color(0xFF926000),
        Color(0xFFF2F4F7) to Color(0xFF475467)
    )
    val initials = student.fullName.trim().split(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .take(2)
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .joinToString("")
        .ifBlank { "ST" }
    val avatarColors = avatarPalette[(student.studentId.ifBlank { student.fullName }).hashCode().let { kotlin.math.abs(it % avatarPalette.size) }]
    val (statusLabel, statusFg, statusBg) = when (student.status) {
        StudentStatus.ACTIVE -> Triple("Active", DirectoryGreen, DirectoryGreenBg)
        StudentStatus.INACTIVE -> Triple("Inactive", DirectoryGray, DirectoryGrayBg)
        StudentStatus.TERMINATED -> Triple("Terminated", DirectoryRed, DirectoryRedBg)
    }
    val belt = student.belt.trim().ifBlank { "Belt not assigned" }
    val beltColor = beltColorFor(belt)
    val photo = JsonParsers.normalizePhotoUrl(student.photoUrl)

    Row(
        modifier = Modifier.fillMaxWidth()
            .heightIn(min = 78.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag("student_card_${student.studentId}")
            .padding(horizontal = 2.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Box(
            modifier = Modifier.size(42.dp).clip(CircleShape).background(avatarColors.first),
            contentAlignment = Alignment.Center
        ) {
            if (photo.isNotBlank()) {
                Text(
                    text = initials,
                    color = avatarColors.second,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    modifier = Modifier.align(Alignment.Center)
                )
                AsyncImage(
                    model = photo,
                    contentDescription = "${student.fullName} profile photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                )
            } else {
                Text(text = initials, color = avatarColors.second, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = student.fullName.ifBlank { "Unnamed student" },
                color = DirectoryText,
                fontSize = 15.5.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val metadata = listOfNotNull(
                student.studentId.takeIf { it.isNotBlank() }?.let { "#$it" },
                student.phone.takeIf { it.isNotBlank() }
            ).joinToString("  ·  ")
            if (metadata.isNotBlank()) {
                Text(
                    text = metadata,
                    color = DirectorySecondary,
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier.width(15.dp).height(5.dp).clip(RoundedCornerShape(3.dp))
                        .background(beltColor)
                )
                Text(
                    text = belt,
                    color = DirectorySecondary,
                    fontSize = 11.5.sp,
                    lineHeight = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(statusBg)
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            ) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(statusFg))
                Text(statusLabel, color = statusFg, fontSize = 10.5.sp, fontWeight = FontWeight.Medium, maxLines = 1)
            }
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = "Open ${student.fullName}",
                tint = Color(0xFF98A2B3),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

private fun beltColorFor(belt: String): Color {
    val value = belt.lowercase()
    return when {
        "white" in value -> Color(0xFFE8E9EC)
        "yellow" in value -> Color(0xFFF2C94C)
        "orange" in value -> Color(0xFFE58A32)
        "green" in value -> Color(0xFF299764)
        "blue" in value -> Color(0xFF3577C8)
        "purple" in value -> Color(0xFF8056B3)
        "brown" in value -> Color(0xFF80502E)
        "red" in value -> Color(0xFFC83E45)
        "black" in value -> Color(0xFF20242B)
        else -> Color(0xFF98A2B3)
    }
}
