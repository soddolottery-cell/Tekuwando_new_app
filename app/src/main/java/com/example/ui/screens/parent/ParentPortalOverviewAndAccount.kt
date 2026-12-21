package com.example.ui.screens.parent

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.AcademyLanguage
import com.example.core.i18n.AcademyThemeMode
import com.example.core.i18n.LocalAcademyText
import com.example.core.network.AdminSession
import com.example.core.network.LinkedChildSummary
import com.example.ui.components.AcademyCompactHeader
import com.example.ui.components.AcademyDashboardSkeleton
import com.example.ui.components.AcademyHeroNavyCard
import com.example.ui.components.AcademyIconButton
import com.example.ui.components.AcademyOfflineBanner
import com.example.ui.components.AcademySectionHeader
import com.example.ui.components.AcademySurfaceCard
import com.example.ui.components.BeltBadge
import com.example.ui.components.BeltConstants
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.TaekwondoBeltGraphic
import com.example.ui.components.formatCurrency
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavySurface
import com.example.ui.theme.PureWhite

@Composable
internal fun ParentTopBar(
    title: String,
    eyebrow: String,
    isRefreshing: Boolean,
    onRefresh: () -> Unit
) {
    AcademyCompactHeader(
        eyebrow = eyebrow,
        title = title,
        actions = {
            if (isRefreshing) {
                CircularProgressIndicator(
                    color = GoldPrimary,
                    strokeWidth = 2.dp,
                    modifier = Modifier.padding(end = 12.dp).size(19.dp)
                )
            } else {
                AcademyIconButton(
                    onClick = onRefresh,
                    icon = Icons.Default.Refresh,
                    contentDescription = "Refresh parent portal",
                    tint = PureWhite,
                    modifier = Modifier.testTag("parent_refresh_button")
                )
            }
        }
    )
}

@Composable
internal fun ParentChildSelectorBar(
    children: List<LinkedChildSummary>,
    selectedChildId: String,
    onSelectChild: (String) -> Unit
) {
    val colors = AcademyTheme.colors
    if (children.isEmpty()) return
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("parent_child_selector_row")
    ) {
        items(children, key = { it.student.studentId }) { child ->
            val selected = child.student.studentId == selectedChildId
            FilterChip(
                selected = selected,
                onClick = { onSelectChild(child.student.studentId) },
                leadingIcon = {
                    TaekwondoBeltGraphic(
                        belt = child.student.belt,
                        height = 8.dp,
                        modifier = Modifier.width(18.dp)
                    )
                },
                label = {
                    Text(
                        text = "${child.student.fullName} (${child.student.studentId})",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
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
                    selectedBorderColor = GoldPrimary
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("parent_child_chip_${child.student.studentId}")
            )
        }
    }
}

@Composable
internal fun ParentBackendGapCard(
    notice: String,
    session: AdminSession,
    onRetry: () -> Unit,
    onLogout: () -> Unit
) {
    val colors = AcademyTheme.colors
    AcademySurfaceCard(
        borderColor = GoldPrimary.copy(alpha = 0.5f),
        contentPadding = 18.dp,
        modifier = Modifier.testTag("parent_backend_gap_card")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.goldChipBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.FamilyRestroom, contentDescription = null, tint = colors.goldChipFg)
            }
            Column {
                Text(
                    text = "Parent / Guardian Account Active",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
                Text(
                    text = session.displayName.ifBlank { session.email },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.brandHeading
                )
            }
        }
        HorizontalDivider(color = colors.divider)
        Surface(shape = RoundedCornerShape(12.dp), color = colors.infoBg, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(Icons.Default.Info, contentDescription = null, tint = colors.infoFg, modifier = Modifier.size(18.dp))
                Text(notice, style = MaterialTheme.typography.bodySmall, color = colors.infoFg)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onRetry,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("parent_retry_button")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Retry")
            }
            Button(
                onClick = onLogout,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = GoldBright),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("parent_sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Sign Out", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun ParentOverviewScreen(
    viewModel: ParentPortalViewModel,
    session: AdminSession,
    onOpenAttendance: () -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenPayments: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = AcademyTheme.colors
    val text = LocalAcademyText.current
    val child = state.selectedChild()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.pageBackground)
    ) {
        ParentTopBar(
            eyebrow = text.parentPortal.uppercase(),
            title = session.displayName.ifBlank { text.parentPortal },
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.loadPortal(isRefresh = true) }
        )

        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 820.dp)
                    .testTag("parent_overview_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when {
                    state.isLoading && state.data == null -> item { AcademyDashboardSkeleton() }
                    state.backendGapNotice != null -> item {
                        ParentBackendGapCard(
                            notice = state.backendGapNotice.orEmpty(),
                            session = session,
                            onRetry = { viewModel.loadPortal(isRefresh = true) },
                            onLogout = viewModel::logout
                        )
                    }
                    state.errorMessage != null && state.data == null -> item {
                        ErrorStateCard(
                            message = state.errorMessage.orEmpty(),
                            onRetry = { viewModel.loadPortal(isRefresh = true) }
                        )
                    }
                    child == null -> item {
                        ParentBackendGapCard(
                            notice = "No student profiles are linked to this guardian account yet. Contact Academy Administration to link your child's Student ID.",
                            session = session,
                            onRetry = { viewModel.loadPortal(isRefresh = true) },
                            onLogout = viewModel::logout
                        )
                    }
                    else -> {
                        if (!state.errorMessage.isNullOrBlank()) {
                            item {
                                AcademyOfflineBanner(
                                    subtitle = state.errorMessage,
                                    onRetry = { viewModel.loadPortal(isRefresh = true) }
                                )
                            }
                        }
                        item {
                            ParentChildSelectorBar(
                                children = state.data?.children.orEmpty(),
                                selectedChildId = child.student.studentId,
                                onSelectChild = viewModel::selectChild
                            )
                        }

                        item {
                            val currentBelt = child.student.belt.ifBlank { "White Belt" }
                            val beltIdx = BeltConstants.belts.indexOfFirst {
                                it.equals(currentBelt, ignoreCase = true)
                            }.coerceAtLeast(0)
                            val nextBelt = BeltConstants.belts.getOrNull(beltIdx + 1) ?: "Highest Academy Dan"

                            AcademyHeroNavyCard(modifier = Modifier.testTag("parent_child_hero_card")) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "LINKED ATHLETE • ${child.student.studentId}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = GoldBright
                                        )
                                        Text(
                                            text = child.student.fullName,
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                            color = PureWhite
                                        )
                                    }
                                    Surface(shape = RoundedCornerShape(50), color = GoldPrimary.copy(alpha = 0.22f)) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Default.Lock, contentDescription = null, tint = GoldBright, modifier = Modifier.size(12.dp))
                                            Text("View-Only", style = MaterialTheme.typography.labelSmall, color = GoldBright)
                                        }
                                    }
                                }
                                TaekwondoBeltGraphic(belt = currentBelt, height = 14.dp, modifier = Modifier.fillMaxWidth())
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BeltBadge(belt = currentBelt)
                                    Text(
                                        text = "Next: $nextBelt",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = GoldBright
                                    )
                                }
                                if (child.student.trainingGroup.isNotBlank() || child.student.assignedCoach.isNotBlank()) {
                                    Text(
                                        text = listOfNotNull(
                                            child.student.trainingGroup.takeIf { it.isNotBlank() }?.let { "Group: $it" },
                                            child.student.assignedCoach.takeIf { it.isNotBlank() }?.let { "Coach: $it" }
                                        ).joinToString(" • "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = PureWhite.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }

                        item {
                            val totalAtt = child.attendanceRecords.size
                            val presentCount = child.attendanceRecords.count {
                                it.status.contains("present", ignoreCase = true) || it.status.contains("late", ignoreCase = true)
                            }
                            val pct = if (totalAtt > 0) (presentCount * 100) / totalAtt else null
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AcademySurfaceCard(
                                    onClick = onOpenAttendance,
                                    contentPadding = 12.dp,
                                    modifier = Modifier.weight(1f).testTag("parent_kpi_attendance")
                                ) {
                                    Text("Attendance", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                    Text(
                                        text = pct?.let { "$it%" } ?: "—",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = colors.brandHeading
                                    )
                                    Text("$totalAtt sessions", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                }
                                AcademySurfaceCard(
                                    onClick = onOpenPayments,
                                    contentPadding = 12.dp,
                                    modifier = Modifier.weight(1f).testTag("parent_kpi_fee")
                                ) {
                                    Text("Monthly Fee", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                    Text(
                                        text = child.monthlyFeeStatus.ifBlank { "Check" },
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = colors.brandHeading,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = child.monthlyFee?.let { formatCurrency(it, child.currency) } ?: child.currentBillingPeriod,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        val latestResult = child.examResults.firstOrNull()
                        if (latestResult != null) {
                            item {
                                AcademySectionHeader(title = "Latest Exam Result", icon = Icons.Default.Shield)
                                Spacer(Modifier.height(6.dp))
                                AcademySurfaceCard(contentPadding = 14.dp, modifier = Modifier.testTag("parent_latest_exam_card")) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(latestResult.examTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                                            if (latestResult.targetBelt.isNotBlank()) {
                                                Text("Target: ${latestResult.targetBelt}", style = MaterialTheme.typography.labelSmall, color = colors.brandHeading)
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (latestResult.passed == true) colors.successBg else colors.goldChipBg
                                        ) {
                                            Text(
                                                text = if (latestResult.passed == true) "PASSED" else latestResult.result.ifBlank { "RECORDED" },
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (latestResult.passed == true) colors.successFg else colors.goldChipFg,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    if (latestResult.examinerComments.isNotBlank()) {
                                        Text(
                                            text = "Coach Feedback: ${latestResult.examinerComments}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                }
                            }
                        }

                        val nextClass = child.trainingSchedule.firstOrNull()
                        if (nextClass != null) {
                            item {
                                AcademySurfaceCard(
                                    onClick = onOpenSchedule,
                                    contentPadding = 14.dp,
                                    modifier = Modifier.testTag("parent_next_class_card")
                                ) {
                                    Text("NEXT TRAINING SESSION", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = GoldPrimary)
                                    Text("${nextClass.dayOfWeek} • ${nextClass.timeRange}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                                    Text(
                                        text = listOfNotNull(
                                            nextClass.groupName.takeIf { it.isNotBlank() },
                                            nextClass.location.takeIf { it.isNotBlank() },
                                            nextClass.coach.takeIf { it.isNotBlank() }
                                        ).joinToString(" • "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        }

                        val announcements = state.data?.announcements.orEmpty()
                        if (announcements.isNotEmpty()) {
                            item {
                                AcademySectionHeader(title = text.announcements, icon = Icons.Default.Campaign)
                            }
                            items(announcements.take(3), key = { it.id }) { ann ->
                                AcademySurfaceCard(contentPadding = 14.dp) {
                                    Text(ann.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                                    Text(ann.body, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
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
fun ParentAccountScreen(
    viewModel: ParentPortalViewModel,
    session: AdminSession
) {
    val langCode by viewModel.languageCode.collectAsStateWithLifecycle()
    val themeCode by viewModel.themeMode.collectAsStateWithLifecycle()
    val currentLanguage = AcademyLanguage.fromCode(langCode)
    val currentTheme = AcademyThemeMode.fromCode(themeCode)
    val colors = AcademyTheme.colors
    val text = LocalAcademyText.current
    var showLogoutConfirm by remember { mutableStateOf(false) }

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            shape = RoundedCornerShape(22.dp),
            containerColor = colors.cardSurface,
            title = { Text("${text.signOut}?", fontWeight = FontWeight.Bold, color = colors.textPrimary) },
            text = { Text("Your encrypted session will be cleared from this device.", color = colors.textSecondary) },
            confirmButton = {
                Button(
                    onClick = { showLogoutConfirm = false; viewModel.logout() },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = PureWhite),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(text.signOut, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirm = false }, modifier = Modifier.heightIn(min = 48.dp)) {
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
        ParentTopBar(
            eyebrow = text.parentPortal.uppercase(),
            title = text.accountSettings,
            isRefreshing = false,
            onRefresh = { viewModel.loadPortal(isRefresh = true) }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AcademySurfaceCard(contentPadding = 16.dp) {
                    Text("Guardian Account", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    HorizontalDivider(color = colors.divider)
                    Text(session.displayName.ifBlank { "Parent / Guardian" }, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                    Text(session.email, style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily), color = colors.textSecondary)
                }

                AcademySurfaceCard(contentPadding = 16.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Language, contentDescription = null, tint = colors.iconTint)
                        Text(text.languageLabel, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AcademyLanguage.entries.forEach { lang ->
                            val selected = currentLanguage == lang
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.setLanguage(lang.code) },
                                label = { Text(lang.nativeLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NavyDeep,
                                    selectedLabelColor = GoldBright,
                                    containerColor = colors.surfaceSubtle,
                                    labelColor = colors.textPrimary
                                ),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            )
                        }
                    }
                }

                AcademySurfaceCard(contentPadding = 16.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.DarkMode, contentDescription = null, tint = colors.iconTint)
                        Text(text.appearanceTitle, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AcademyThemeMode.entries.forEach { mode ->
                            val selected = currentTheme == mode
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.setThemeMode(mode.code) },
                                label = { Text(mode.label(currentLanguage), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NavyDeep,
                                    selectedLabelColor = GoldBright,
                                    containerColor = colors.surfaceSubtle,
                                    labelColor = colors.textPrimary
                                ),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            )
                        }
                    }
                }

                AcademySurfaceCard(contentPadding = 16.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = GoldPrimary)
                        Text("Academy Guardian Desk", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    Text(
                        text = "Reach Academy Administration via @BirukTaekwondoAcademyBot on Telegram to link additional children or update guardian contact details.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }

                Button(
                    onClick = { showLogoutConfirm = true },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = PureWhite),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("parent_account_sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(text.signOut, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
