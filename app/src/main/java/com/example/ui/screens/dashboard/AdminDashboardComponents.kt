package com.example.ui.screens.dashboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.network.BeltCountStat
import com.example.ui.components.AcademyLogoBadge
import com.example.ui.screens.student.DojoProfileColors
import com.example.ui.screens.student.DojoProfileType
import com.example.ui.screens.student.resolveDojoBeltAccent

/**
 * Edge-to-edge small collapsing M3 TopAppBar matching the warm paper / deep ink canvas.
 * Left: 40dp logo + academy name + Ethiopian date (optional dropdown arrow only if multiple academies).
 * Right: Search icon + Notifications bell with numeric badge. No unlabeled ID-badge button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AdminTopAppBar(
    academyName: String,
    dateSubtitle: String?,
    unreadNotifications: Int,
    hasMultipleAcademies: Boolean,
    copy: AdminDashboardCopy,
    colors: DojoProfileColors,
    scrollBehavior: TopAppBarScrollBehavior,
    onOpenAcademySwitcher: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenNotifications: () -> Unit
) {
    TopAppBar(
        scrollBehavior = scrollBehavior,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = colors.background,
            scrolledContainerColor = colors.headerSurface,
            titleContentColor = colors.inkPrimary,
            actionIconContentColor = colors.inkPrimary
        ),
        navigationIcon = {
            Box(
                modifier = Modifier
                    .padding(start = 12.dp, end = 6.dp)
                    .size(44.dp),
                contentAlignment = Alignment.Center
            ) {
                AcademyLogoBadge(size = 40.dp)
            }
        },
        title = {
            Column(
                modifier = Modifier
                    .then(
                        if (hasMultipleAcademies) {
                            Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onOpenAcademySwitcher)
                                .padding(end = 6.dp)
                        } else Modifier
                    ),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = academyName,
                        style = DojoProfileType.title.copy(
                            fontSize = 18.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colors.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (hasMultipleAcademies) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = copy.switchAcademyTitle,
                            tint = colors.inkSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                if (!dateSubtitle.isNullOrBlank()) {
                    Text(
                        text = dateSubtitle,
                        style = DojoProfileType.caption,
                        color = colors.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        actions = {
            IconButton(
                onClick = onOpenSearch,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("dashboard_global_student_search")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = copy.searchContentDesc,
                    tint = colors.inkPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
            IconButton(
                onClick = onOpenNotifications,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("dashboard_notifications_button")
            ) {
                BadgedBox(
                    badge = {
                        if (unreadNotifications > 0) {
                            Badge(
                                containerColor = colors.errorText,
                                contentColor = Color.White
                            ) {
                                Text(
                                    text = if (unreadNotifications > 99) "99+" else unreadNotifications.toString(),
                                    style = DojoProfileType.caption.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Notifications,
                        contentDescription = if (unreadNotifications > 0) {
                            "${copy.notificationsContentDesc}, $unreadNotifications unread"
                        } else {
                            "${copy.notificationsContentDesc}, ${copy.allCaughtUp}"
                        },
                        tint = colors.inkPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    )
}

/**
 * Sentence-case section header with standardized trailing action ("See all", etc.).
 */
@Composable
internal fun AdminSectionHeader(
    title: String,
    colors: DojoProfileColors,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 18.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = colors.inkPrimary,
            modifier = Modifier.semantics { heading() }
        )
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            TextButton(
                onClick = onAction,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = colors.linkTint
                )
            }
        }
    }
}

/**
 * Hero "Needs attention" tonal container listing actionable rows sorted by urgency.
 * Collapses into a single compact line when there are no pending actions.
 */
@Composable
internal fun NeedsAttentionList(
    items: List<AttentionItem>,
    isOffline: Boolean,
    copy: AdminDashboardCopy,
    colors: DojoProfileColors,
    onItemClick: (AttentionItem) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AdminSectionHeader(title = copy.needsAttentionTitle, colors = colors)
        if (items.isEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .padding(horizontal = 2.dp, vertical = 4.dp)
                    .testTag("needs_attention_empty"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = colors.activeDot,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = copy.allCaughtUp,
                    style = DojoProfileType.body,
                    color = colors.inkSecondary
                )
            }
        } else {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("needs_attention_container")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    items.forEachIndexed { idx, item ->
                        val serverActionDisabled = isOffline &&
                            (item.target == AttentionTarget.APPLICATIONS ||
                                item.target == AttentionTarget.PAYMENT_REVIEW ||
                                item.target == AttentionTarget.OVERDUE_FEES)
                        val dotColor = when (item.tone) {
                            AttentionTone.ERROR -> colors.errorText
                            AttentionTone.WARNING -> colors.warningText
                            AttentionTone.NEUTRAL -> colors.inkSecondary
                        }
                        val rowIcon = when (item.target) {
                            AttentionTarget.APPLICATIONS -> Icons.Rounded.HowToReg
                            AttentionTarget.PAYMENT_REVIEW -> Icons.Rounded.ReceiptLong
                            AttentionTarget.OVERDUE_FEES -> Icons.Rounded.ErrorOutline
                            AttentionTarget.UPCOMING_EXAM -> Icons.Rounded.School
                        }
                        val rowTag = when (item.target) {
                            AttentionTarget.APPLICATIONS -> "kpi_pending_applications"
                            AttentionTarget.PAYMENT_REVIEW -> "kpi_pending_payments"
                            AttentionTarget.OVERDUE_FEES -> "attention_overdue_fees"
                            AttentionTarget.UPCOMING_EXAM -> "attention_upcoming_exam"
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .clickable(enabled = !serverActionDisabled, role = Role.Button) {
                                    onItemClick(item)
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .semantics {
                                    contentDescription = "${copy.needsAttentionTitle}, ${item.title}, ${item.actionLabel}, button"
                                }
                                .testTag(rowTag),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                            Icon(
                                imageVector = rowIcon,
                                contentDescription = null,
                                tint = if (serverActionDisabled) colors.inkMuted else colors.inkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = item.title,
                                style = DojoProfileType.body.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (serverActionDisabled) colors.inkMuted else colors.inkPrimary,
                                modifier = Modifier.weight(1f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.actionLabel,
                                style = DojoProfileType.label.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = if (serverActionDisabled) colors.inkMuted else dotColor
                            )
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = if (serverActionDisabled) colors.inkMuted else colors.inkMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (idx < items.lastIndex) {
                            HorizontalDivider(
                                color = colors.hairline,
                                modifier = Modifier.padding(start = 36.dp, end = 16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact "Today" timetable card with "Take attendance" button on the current/next class,
 * or a quiet prompt if no classes today / timetable not configured yet.
 */
@Composable
internal fun TodayClassCard(
    todayClasses: List<TodayClassSummary>,
    hasAnySchedule: Boolean,
    nextClassLabel: String?,
    canTakeAttendance: Boolean,
    copy: AdminDashboardCopy,
    colors: DojoProfileColors,
    onTakeAttendance: () -> Unit,
    onOpenTimetable: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AdminSectionHeader(
            title = copy.todayTitle,
            colors = colors,
            actionLabel = if (hasAnySchedule) copy.seeAll else null,
            onAction = if (hasAnySchedule) onOpenTimetable else null
        )
        when {
            !hasAnySchedule -> {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenTimetable)
                        .testTag("today_setup_timetable_prompt")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = colors.inkSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = copy.setupTimetableTitle,
                            style = DojoProfileType.body.copy(fontWeight = FontWeight.Medium),
                            color = colors.inkPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = copy.setupTimetableAction,
                            style = DojoProfileType.label.copy(fontSize = 13.sp),
                            color = colors.linkTint
                        )
                    }
                }
            }
            todayClasses.isEmpty() -> {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenTimetable)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = colors.inkMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = copy.noClassesToday(nextClassLabel),
                            style = DojoProfileType.body,
                            color = colors.inkSecondary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            else -> {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("today_classes_card")
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        todayClasses.forEachIndexed { idx, cls ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "${cls.timeRange} · ${cls.groupName}",
                                        style = DojoProfileType.body.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = colors.inkPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${cls.coach} · ${cls.expectedStudents} students",
                                        style = DojoProfileType.caption,
                                        color = colors.inkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (cls.isNext && canTakeAttendance) {
                                    Button(
                                        onClick = onTakeAttendance,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.inkPrimary,
                                            contentColor = colors.buttonInk
                                        ),
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                            horizontal = 14.dp,
                                            vertical = 10.dp
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("today_take_attendance_button")
                                    ) {
                                        Text(
                                            text = copy.takeAttendance,
                                            style = DojoProfileType.label.copy(fontSize = 13.sp),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            if (idx < todayClasses.lastIndex) {
                                HorizontalDivider(
                                    color = colors.hairline,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact single-row student snapshot card with a subtle segmented belt-distribution bar
 * (no 100% progress bar, no duplicated counts). Tapping opens Students; tapping belt bar opens legend.
 */
@Composable
internal fun StudentSnapshotRow(
    totalStudents: Int,
    activeStudents: Int,
    inactiveStudents: Int,
    newThisMonth: Int,
    beltCounts: List<BeltCountStat>,
    copy: AdminDashboardCopy,
    colors: DojoProfileColors,
    onOpenAllStudents: () -> Unit,
    onOpenInactiveStudents: () -> Unit,
    onOpenBeltLegend: () -> Unit,
    modifier: Modifier = Modifier
) {
    val nonZeroBelts = remember(beltCounts) { beltCounts.filter { it.count > 0 } }
    val totalInBar = nonZeroBelts.sumOf { it.count }.coerceAtLeast(1)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceContainerLow,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenAllStudents)
            .semantics {
                contentDescription = "${copy.studentsCount(totalStudents)}, ${copy.activeLabel(activeStudents)}, ${copy.inactiveLabel(inactiveStudents)}"
            }
            .testTag("student_snapshot_row")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    AnimatedContent(
                        targetState = totalStudents,
                        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
                        label = "student_total_count"
                    ) { count ->
                        Text(
                            text = copy.studentsCount(count),
                            style = DojoProfileType.title.copy(
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = colors.inkPrimary
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = copy.activeLabel(activeStudents),
                            style = DojoProfileType.caption,
                            color = colors.inkSecondary
                        )
                        Text("·", style = DojoProfileType.caption, color = colors.inkMuted)
                        Text(
                            text = copy.inactiveLabel(inactiveStudents),
                            style = DojoProfileType.caption.copy(
                                fontWeight = if (inactiveStudents > 0) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (inactiveStudents > 0) colors.warningText else colors.inkMuted,
                            modifier = if (inactiveStudents > 0) Modifier.clickable(onClick = onOpenInactiveStudents) else Modifier
                        )
                        if (newThisMonth > 0) {
                            Text("·", style = DojoProfileType.caption, color = colors.inkMuted)
                            Text(
                                text = copy.newThisMonthLabel(newThisMonth),
                                style = DojoProfileType.caption,
                                color = colors.activeDot
                            )
                        }
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = colors.inkMuted,
                    modifier = Modifier.size(20.dp)
                )
            }

            if (nonZeroBelts.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 24.dp)
                        .clickable(onClick = onOpenBeltLegend)
                        .testTag("student_belt_bar"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(8.dp)
                            .clip(CircleShape),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        nonZeroBelts.forEach { stat ->
                            val accent = resolveDojoBeltAccent(stat.beltName, colors.isDark)
                            val weight = (stat.count.toFloat() / totalInBar.toFloat()).coerceAtLeast(0.06f)
                            Box(
                                modifier = Modifier
                                    .weight(weight)
                                    .height(8.dp)
                                    .background(accent.fill, CircleShape)
                                    .then(
                                        if (stat.beltName.contains("white", ignoreCase = true)) {
                                            Modifier.border(0.75.dp, accent.border.copy(alpha = 0.55f), CircleShape)
                                        } else Modifier
                                    )
                            )
                        }
                    }
                    Text(
                        text = nonZeroBelts.take(2).joinToString(" · ") { "${it.beltName} ${it.count}" },
                        style = DojoProfileType.caption,
                        color = colors.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
            }
        }
    }
}

/**
 * Money snapshot replacing "Financial overview": real collected vs expected ETB with 300ms bar animation,
 * outstanding & pending counts, and a quiet scheduled fee change note.
 */
@Composable
internal fun MoneySnapshotCard(
    snapshot: MoneySnapshot,
    useEthiopianCalendar: Boolean,
    copy: AdminDashboardCopy,
    colors: DojoProfileColors,
    onOpenFees: () -> Unit,
    onSetupFee: () -> Unit,
    modifier: Modifier = Modifier
) {
    var animatedStart by remember { mutableStateOf(false) }
    LaunchedEffect(snapshot.progressFraction) { animatedStart = true }
    val fillFraction by animateFloatAsState(
        targetValue = if (animatedStart) snapshot.progressFraction else 0f,
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "money_progress"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AdminSectionHeader(
            title = copy.moneyTitle(snapshot.monthName),
            colors = colors,
            actionLabel = copy.seeAll,
            onAction = onOpenFees
        )
        if (!snapshot.isFeeConfigured) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("money_no_fee_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = copy.noFeeConfiguredTitle,
                        style = DojoProfileType.body,
                        color = colors.inkPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = onSetupFee,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.inkPrimary,
                            contentColor = colors.buttonInk
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(copy.setFeeAction, style = DojoProfileType.label.copy(fontSize = 13.sp))
                    }
                }
            }
            return
        }

        val collectedText = AdminDashboardFormatting.formatEtbPlain(snapshot.collectedAmount)
        val expectedText = AdminDashboardFormatting.formatEtb(snapshot.expectedAmount, snapshot.currency)
        val outstandingText = AdminDashboardFormatting.formatEtb(snapshot.outstandingAmount, snapshot.currency)

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.surfaceContainerLow,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenFees)
                .semantics {
                    contentDescription = "${copy.moneyTitle(snapshot.monthName)}, $collectedText of $expectedText collected, ${snapshot.progressPercent} percent"
                }
                .testTag("money_snapshot_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = copy.moneyOfExpected(collectedText, expectedText),
                            style = DojoProfileType.display.copy(
                                fontSize = 24.sp,
                                lineHeight = 30.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = colors.inkPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (snapshot.isEstimated) {
                            Text(
                                text = copy.moneyEstimated,
                                style = DojoProfileType.caption,
                                color = colors.inkMuted
                            )
                        }
                    }
                    Text(
                        text = "${snapshot.progressPercent}%",
                        style = DojoProfileType.title.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = colors.inkPrimary
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(colors.hairline)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fillFraction)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(colors.inkPrimary)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = copy.outstandingStat(outstandingText, snapshot.outstandingStudentsCount),
                            style = DojoProfileType.caption.copy(fontSize = 12.5.sp),
                            color = if (snapshot.outstandingStudentsCount > 0) colors.errorText else colors.inkMuted,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (snapshot.pendingReceiptsCount > 0) {
                        Text(
                            text = copy.awaitingVerificationStat(snapshot.pendingReceiptsCount),
                            style = DojoProfileType.caption.copy(fontSize = 12.5.sp),
                            color = colors.warningText
                        )
                    }
                    if (snapshot.scheduledFeeAmount != null && !snapshot.scheduledFeeEffectiveDate.isNullOrBlank()) {
                        val effDate = AdminDashboardFormatting.formatEffectiveDate(
                            snapshot.scheduledFeeEffectiveDate,
                            useEthiopianCalendar
                        )
                        val newAmt = AdminDashboardFormatting.formatEtb(snapshot.scheduledFeeAmount, snapshot.currency)
                        Text(
                            text = copy.feeChangeScheduled(newAmt, effDate),
                            style = DojoProfileType.caption,
                            color = colors.inkMuted,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

internal data class AdminShortcutSpec(
    val id: String,
    val label: String,
    val status: String,
    val icon: ImageVector,
    val testTag: String,
    val onClick: () -> Unit
)

/**
 * Tonal shortcut tile (min height 56dp, monochrome rounded icon, live one-line status).
 */
@Composable
internal fun ShortcutTile(
    spec: AdminShortcutSpec,
    colors: DojoProfileColors,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceContainerLow,
        modifier = modifier
            .heightIn(min = 68.dp)
            .clickable(onClick = spec.onClick)
            .semantics { contentDescription = "${spec.label}, ${spec.status}" }
            .testTag(spec.testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = spec.icon,
                contentDescription = null,
                tint = colors.inkPrimary,
                modifier = Modifier.size(20.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = spec.label,
                    style = DojoProfileType.body.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = spec.status,
                    style = DojoProfileType.caption,
                    color = colors.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Single timeline row with student initials avatar, real subject & actor sentence, and relative time.
 */
@Composable
internal fun ActivityTimelineItem(
    activity: DashboardActivity,
    relativeTime: String,
    colors: DojoProfileColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val avatarText = remember(activity.subjectName, activity.kind) {
        if (activity.subjectName.isNotBlank()) {
            AdminDashboardFormatting.initialsFor(activity.subjectName)
        } else {
            when (activity.kind) {
                DashboardActivityKind.PAYMENT_SUBMISSION -> "PY"
                DashboardActivityKind.APPLICATION_RECORD -> "AP"
                DashboardActivityKind.FEE_SETTING -> "FE"
                DashboardActivityKind.STUDENT_RECORD -> "ST"
            }
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(colors.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = avatarText,
                style = DojoProfileType.label.copy(fontSize = 12.sp),
                color = colors.inkPrimary
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            val headline = if (activity.amountLabel.isNotBlank() && activity.collapsedCount == 1 && !activity.title.contains(activity.amountLabel)) {
                "${activity.title} · ${activity.amountLabel}"
            } else activity.title
            Text(
                text = headline,
                style = DojoProfileType.body.copy(fontWeight = FontWeight.Medium),
                color = colors.inkPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = relativeTime,
                style = DojoProfileType.caption,
                color = colors.inkMuted,
                maxLines = 1
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.inkMuted,
            modifier = Modifier.size(18.dp)
        )
    }
}

/**
 * Extended FAB that collapses to a compact icon FAB on scroll.
 */
@Composable
internal fun RegisterFab(
    expanded: Boolean,
    label: String,
    colors: DojoProfileColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        expanded = expanded,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = label
            )
        },
        text = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
            )
        },
        shape = RoundedCornerShape(16.dp),
        containerColor = colors.inkPrimary,
        contentColor = colors.buttonInk,
        elevation = FloatingActionButtonDefaults.elevation(
            defaultElevation = 2.dp,
            pressedElevation = 4.dp
        ),
        modifier = modifier.testTag("admin_register_fab")
    )
}
