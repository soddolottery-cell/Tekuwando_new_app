package com.example.ui.screens.admin.applications

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.network.AnnouncementTimeUtils
import com.example.core.network.StudentApplication
import com.example.core.network.SubmissionStatus
import com.example.ui.components.AcademyCompactHeader
import com.example.ui.components.AcademyIconButton
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateCard
import com.example.ui.components.SuccessBanner
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SuccessGreen

@Composable
fun AdminApplicationsScreen(
    viewModel: AdminApplicationsViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = AcademyTheme.colors
    var pendingApprovalTarget by remember { mutableStateOf<StudentApplication?>(null) }
    var pendingRejectTarget by remember { mutableStateOf<StudentApplication?>(null) }
    var rejectReason by remember { mutableStateOf("") }

    pendingApprovalTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingApprovalTarget = null },
            shape = RoundedCornerShape(22.dp),
            containerColor = colors.cardSurface,
            titleContentColor = colors.brandHeading,
            textContentColor = colors.textPrimary,
            title = { Text("Approve Application?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "Approve ${target.fullName}'s registration application and create/activate their academy profile?",
                    color = colors.textPrimary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingApprovalTarget = null
                        viewModel.approveApplication(target.id)
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen, contentColor = PureWhite),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("confirm_approve_application_button")
                ) {
                    Text("Approve", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingApprovalTarget = null },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.brandHeading),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Cancel", fontWeight = FontWeight.SemiBold) }
            }
        )
    }

    pendingRejectTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingRejectTarget = null },
            shape = RoundedCornerShape(22.dp),
            containerColor = colors.cardSurface,
            titleContentColor = colors.brandHeading,
            textContentColor = colors.textPrimary,
            title = { Text("Reject Application?", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.imePadding().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Reject ${target.fullName}'s application. You can optionally enter a reason:",
                        color = colors.textPrimary
                    )
                    OutlinedTextField(
                        value = rejectReason,
                        onValueChange = { rejectReason = it },
                        label = { Text("Rejection Reason (Optional)") },
                        singleLine = false,
                        maxLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.brandHeading,
                            unfocusedBorderColor = colors.divider,
                            focusedLabelColor = colors.brandHeading,
                            unfocusedLabelColor = colors.textSecondary,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary,
                            cursorColor = colors.brandHeading
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reject_application_reason_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val reason = rejectReason
                        pendingRejectTarget = null
                        rejectReason = ""
                        viewModel.rejectApplication(target.id, reason)
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = PureWhite),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("confirm_reject_application_button")
                ) {
                    Text("Reject", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pendingRejectTarget = null
                        rejectReason = ""
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.brandHeading),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Cancel", fontWeight = FontWeight.SemiBold) }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.pageBackground)
    ) {
        AcademyCompactHeader(
            eyebrow = "ENROLLMENT QUEUE",
            title = "Student Applications",
            onBack = onBack,
            backTestTag = "applications_back_button",
            actions = {
                if (state.canReviewApplications) {
                    AcademyIconButton(
                        onClick = viewModel::loadApplications,
                        icon = Icons.Default.Refresh,
                        contentDescription = "Refresh applications",
                        modifier = Modifier.testTag("applications_refresh_button")
                    )
                }
            }
        )

        if (!state.canReviewApplications) {
            Box(modifier = Modifier.padding(16.dp)) {
                EmptyStateCard(
                    title = "Administrator Access Required",
                    subtitle = "Only ADMIN accounts can review, approve, or reject student applications.",
                    icon = Icons.Default.Lock
                )
            }
            return
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.cardSurface),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = viewModel::onSearchQueryChange,
                    placeholder = { Text("Search applicant name or phone…") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = colors.iconTint) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.brandHeading,
                        unfocusedBorderColor = colors.divider,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        cursorColor = colors.brandHeading
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("applications_search_input")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ApplicationFilter.entries) { filter ->
                        val selected = state.filter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.onFilterChange(filter) },
                            label = { Text(filter.label) },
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
                            modifier = Modifier.testTag("app_filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            if (!state.successMessage.isNullOrBlank()) {
                item { SuccessBanner(message = state.successMessage.orEmpty()) }
            }

            if (!state.errorMessage.isNullOrBlank() && state.applications.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.errorBg,
                        border = BorderStroke(1.dp, colors.errorFg.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("applications_error_banner")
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
                            TextButton(
                                onClick = viewModel::loadApplications,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("applications_retry_button")
                            ) {
                                Text("Retry", color = colors.errorFg, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            when {
                state.isLoading && state.applications.isEmpty() -> {
                    item { LoadingStateCard("Loading student applications…") }
                }
                state.errorMessage != null && state.applications.isEmpty() -> {
                    item {
                        ErrorStateCard(
                            message = state.errorMessage.orEmpty(),
                            onRetry = viewModel::loadApplications
                        )
                    }
                }
                state.filteredApplications.isEmpty() -> {
                    item {
                        EmptyStateCard(
                            title = "No ${state.filter.label} Applications",
                            subtitle = "There are no student enrollment applications matching this filter.",
                            icon = Icons.Default.HowToReg
                        )
                    }
                }
                else -> {
                    items(state.filteredApplications, key = { it.id.ifBlank { it.fullName + it.phone } }) { app ->
                        ApplicationReviewCard(
                            application = app,
                            isSubmitting = state.isSubmitting,
                            onApprove = { pendingApprovalTarget = app },
                            onReject = {
                                rejectReason = ""
                                pendingRejectTarget = app
                            }
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun ApplicationReviewCard(
    application: StudentApplication,
    isSubmitting: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    val colors = AcademyTheme.colors
    var expanded by remember { mutableStateOf(false) }
    val (pillBg, pillFg) = when (application.status) {
        SubmissionStatus.APPROVED -> colors.successBg to colors.successFg
        SubmissionStatus.REJECTED -> colors.errorBg to colors.errorFg
        SubmissionStatus.PENDING -> colors.warningBg to colors.warningFg
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, colors.divider),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .testTag("application_card_${application.id}")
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
                        text = application.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (application.id.isNotBlank()) {
                        Text(
                            text = "ID: ${application.id}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = colors.textSecondary
                        )
                    }
                }
                Surface(shape = RoundedCornerShape(50), color = pillBg) {
                    Text(
                        text = application.status.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = pillFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (application.phone.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Phone, contentDescription = null, tint = colors.iconTint, modifier = Modifier.size(15.dp))
                    Text(application.phone, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                }
            }

            if (application.submittedAt.isNotBlank()) {
                Text(
                    text = "Submitted: ${AnnouncementTimeUtils.formatReadableDateTime(application.submittedAt)}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = colors.textSecondary
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    HorizontalDivider(color = colors.divider)
                    if (application.dateOfBirth.isNotBlank()) {
                        Text("Date of Birth: ${AnnouncementTimeUtils.formatReadableDate(application.dateOfBirth)}", style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                    }
                    if (application.gender.isNotBlank()) {
                        Text("Gender: ${application.gender}", style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                    }
                    if (application.emergencyContact.isNotBlank() || application.emergencyPhone.isNotBlank()) {
                        Text(
                            text = "Emergency: ${application.emergencyContact} ${application.emergencyPhone}".trim(),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary
                        )
                    }
                    if (application.notes.isNotBlank()) {
                        Text("Notes: ${application.notes}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                    if (application.rejectionReason.isNotBlank()) {
                        Text("Rejection Reason: ${application.rejectionReason}", style = MaterialTheme.typography.bodySmall, color = colors.errorFg)
                    }
                }
            }

            HorizontalDivider(color = colors.divider)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { expanded = !expanded },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, colors.divider),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.brandHeading),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("view_details_application_button_${application.id}")
                ) {
                    Text(
                        text = if (expanded) "Hide Details" else "View Details",
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                if (application.status == SubmissionStatus.PENDING) {
                    OutlinedButton(
                        onClick = onReject,
                        enabled = !isSubmitting,
                        border = BorderStroke(1.dp, colors.errorFg.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.errorFg),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(0.95f)
                            .heightIn(min = 48.dp)
                            .testTag("reject_application_button_${application.id}")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "Reject",
                            maxLines = 1,
                            softWrap = false,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    Button(
                        onClick = onApprove,
                        enabled = !isSubmitting,
                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = GoldBright),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1.1f)
                            .heightIn(min = 48.dp)
                            .testTag("approve_application_button_${application.id}")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "Approve",
                            maxLines = 1,
                            softWrap = false,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }
}
