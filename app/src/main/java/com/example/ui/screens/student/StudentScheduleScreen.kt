package com.example.ui.screens.student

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.LocalAcademyText
import com.example.core.network.NotificationCategory
import com.example.core.network.OnlineExamStatus
import com.example.core.network.TrainingScheduleItem
import com.example.ui.components.AcademyBadgeTone
import com.example.ui.components.AcademyErrorState
import com.example.ui.components.AcademyListSkeleton
import com.example.ui.components.AcademyOfflineBanner
import com.example.ui.components.AcademySectionHeader
import com.example.ui.components.AcademyStatusBadge
import com.example.ui.components.AcademySurfaceCard
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavySurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.WarningAmber
import java.util.Calendar
import java.util.Locale

private enum class ScheduleViewMode {
    LIST,
    CALENDAR
}

private val weekDaysOrdered = listOf(
    "Monday",
    "Tuesday",
    "Wednesday",
    "Thursday",
    "Friday",
    "Saturday",
    "Sunday"
)

private fun currentWeekdayName(cal: Calendar = Calendar.getInstance()): String {
    return when (cal.get(Calendar.DAY_OF_WEEK)) {
        Calendar.MONDAY -> "Monday"
        Calendar.TUESDAY -> "Tuesday"
        Calendar.WEDNESDAY -> "Wednesday"
        Calendar.THURSDAY -> "Thursday"
        Calendar.FRIDAY -> "Friday"
        Calendar.SATURDAY -> "Saturday"
        else -> "Sunday"
    }
}

private fun matchesWeekday(itemDay: String, targetWeekday: String): Boolean {
    val normItem = itemDay.trim().lowercase(Locale.US)
    val normTarget = targetWeekday.trim().lowercase(Locale.US)
    if (normItem.isBlank()) return false
    return normItem == normTarget ||
        normItem.contains(normTarget.take(3)) ||
        normTarget.startsWith(normItem.take(3))
}

private fun inferCategoryFromGroup(item: TrainingScheduleItem): String {
    if (item.category.isNotBlank()) return item.category
    val text = "${item.groupName} ${item.changeNote}".lowercase(Locale.US)
    return when {
        "poomsae" in text -> "Poomsae & Forms"
        "sparring" in text || "kyorugi" in text -> "Sparring (Kyorugi)"
        "kids" in text || "junior" in text -> "Youth Foundations"
        "black" in text || "dan" in text || "senior" in text -> "Senior & Dan Track"
        "fitness" in text || "conditioning" in text -> "Conditioning"
        else -> "General Taekwondo"
    }
}

private enum class ScheduleSessionState {
    SCHEDULED,
    CHANGED,
    CANCELLED
}

private fun resolveSessionState(item: TrainingScheduleItem): ScheduleSessionState {
    val s = item.status.trim().lowercase(Locale.US)
    return when {
        s.contains("cancel") -> ScheduleSessionState.CANCELLED
        s.contains("change") || s.contains("resched") || s.contains("delay") || item.changeNote.isNotBlank() ->
            ScheduleSessionState.CHANGED
        else -> ScheduleSessionState.SCHEDULED
    }
}

@Composable
fun StudentScheduleScreen(
    viewModel: StudentPortalViewModel,
    onBack: (() -> Unit)? = null
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = AcademyTheme.colors
    val text = LocalAcademyText.current
    val portal = state.portalData
    val schedule = portal?.trainingSchedule.orEmpty()

    var viewMode by remember { mutableStateOf(ScheduleViewMode.LIST) }
    val todayName = remember { currentWeekdayName() }
    var selectedWeekday by remember { mutableStateOf(todayName) }

    val todaysClasses = remember(schedule, todayName) {
        schedule.filter { matchesWeekday(it.dayOfWeek, todayName) }
    }
    val selectedDayClasses = remember(schedule, selectedWeekday) {
        schedule.filter { matchesWeekday(it.dayOfWeek, selectedWeekday) }
    }
    val changedOrCancelled = remember(schedule) {
        schedule.filter { resolveSessionState(it) != ScheduleSessionState.SCHEDULED }
    }
    val eventAnnouncements = remember(portal?.announcements) {
        portal?.announcements.orEmpty().filter {
            it.category == NotificationCategory.TRAINING_SCHEDULE ||
                it.category == NotificationCategory.IMPORTANT ||
                it.category == NotificationCategory.EXAM_NOTICE
        }
    }
    val upcomingExams = remember(state.onlineExams, state.clockMillis) {
        state.onlineExams.filter {
            val eff = it.effectiveStatus(state.clockMillis)
            eff == OnlineExamStatus.AVAILABLE || eff == OnlineExamStatus.UPCOMING
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.pageBackground)
    ) {
        StudentTopBar(
            eyebrow = "DOJANG TIMETABLE",
            title = text.trainingSchedule,
            onBack = onBack,
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.loadPortal(isRefresh = true) }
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
                    .widthIn(max = 760.dp)
                    .testTag("student_schedule_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when {
                    state.isLoading && portal == null -> {
                        item { AcademyListSkeleton(itemCount = 4) }
                    }
                    state.errorMessage != null && portal == null -> {
                        item {
                            AcademyErrorState(
                                message = state.errorMessage.orEmpty(),
                                onRetry = { viewModel.loadPortal(isRefresh = true) }
                            )
                        }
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

                        // Today's Class Hero Card
                        item {
                            val todayFocus = todaysClasses.firstOrNull() ?: schedule.firstOrNull()
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = NavyDeep),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("student_schedule_today_card")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Brush.linearGradient(colors = listOf(NavyDeep, NavySurface)))
                                        .padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (todaysClasses.isNotEmpty()) "TODAY'S CLASS ($todayName)" else "NEXT SCHEDULED CLASS",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = GoldBright
                                        )
                                        if (todayFocus != null) {
                                            val st = resolveSessionState(todayFocus)
                                            AcademyStatusBadge(
                                                label = when (st) {
                                                    ScheduleSessionState.CANCELLED -> "Cancelled"
                                                    ScheduleSessionState.CHANGED -> "Changed"
                                                    ScheduleSessionState.SCHEDULED -> if (todaysClasses.isNotEmpty()) "Today" else todayFocus.dayOfWeek
                                                },
                                                tone = when (st) {
                                                    ScheduleSessionState.CANCELLED -> AcademyBadgeTone.ERROR
                                                    ScheduleSessionState.CHANGED -> AcademyBadgeTone.WARNING
                                                    ScheduleSessionState.SCHEDULED -> AcademyBadgeTone.GOLD
                                                }
                                            )
                                        }
                                    }

                                    if (todayFocus != null) {
                                        Text(
                                            text = todayFocus.groupName.ifBlank { inferCategoryFromGroup(todayFocus) },
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                            color = PureWhite
                                        )
                                        Text(
                                            text = "${todayFocus.dayOfWeek} • ${todayFocus.timeRange.ifBlank { "Time TBD" }}",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = GoldBright
                                        )
                                        val meta = listOfNotNull(
                                            todayFocus.location.takeIf { it.isNotBlank() },
                                            todayFocus.coach.takeIf { it.isNotBlank() }?.let { "Coach $it" },
                                            inferCategoryFromGroup(todayFocus)
                                        ).joinToString(" • ")
                                        Text(
                                            text = meta,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = PureWhite.copy(alpha = 0.84f)
                                        )
                                    } else {
                                        Text(
                                            text = "No classes scheduled yet",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = PureWhite
                                        )
                                        Text(
                                            text = "Weekly group hours appear here as soon as posted by your Academy.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = PureWhite.copy(alpha = 0.8f)
                                        )
                                    }
                                }
                            }
                        }

                        // View Mode Switcher: List vs Weekly Calendar
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = viewMode == ScheduleViewMode.LIST,
                                    onClick = { viewMode = ScheduleViewMode.LIST },
                                    leadingIcon = {
                                        Icon(Icons.Default.ViewList, contentDescription = null, modifier = Modifier.size(18.dp))
                                    },
                                    label = { Text("List View") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NavyDeep,
                                        selectedLabelColor = GoldBright,
                                        selectedLeadingIconColor = GoldBright
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("student_schedule_view_list")
                                )
                                FilterChip(
                                    selected = viewMode == ScheduleViewMode.CALENDAR,
                                    onClick = { viewMode = ScheduleViewMode.CALENDAR },
                                    leadingIcon = {
                                        Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                                    },
                                    label = { Text("Calendar View") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NavyDeep,
                                        selectedLabelColor = GoldBright,
                                        selectedLeadingIconColor = GoldBright
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("student_schedule_view_calendar")
                                )
                            }
                        }

                        if (viewMode == ScheduleViewMode.CALENDAR) {
                            item {
                                LazyRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("student_schedule_weekday_strip"),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(weekDaysOrdered) { day ->
                                        val countForDay = schedule.count { matchesWeekday(it.dayOfWeek, day) }
                                        val isSelected = selectedWeekday == day
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { selectedWeekday = day },
                                            label = {
                                                Text(
                                                    text = if (countForDay > 0) "${day.take(3)} ($countForDay)" else day.take(3),
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = GoldPrimary,
                                                selectedLabelColor = NavyDeep
                                            ),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("schedule_day_chip_${day.take(3)}")
                                        )
                                    }
                                }
                            }
                        }

                        // Classes Section
                        if (schedule.isEmpty()) {
                            item {
                                StudentEmptyStateCard(
                                    icon = Icons.Default.CalendarMonth,
                                    title = "No Training Schedule",
                                    description = "Class hours will appear here once posted by Academy Coaches.",
                                    testTag = "student_schedule_empty_card"
                                )
                            }
                        } else {
                            val displayedList = if (viewMode == ScheduleViewMode.CALENDAR) selectedDayClasses else schedule
                            item {
                                AcademySectionHeader(
                                    title = if (viewMode == ScheduleViewMode.CALENDAR) "$selectedWeekday Classes" else "Weekly Timetable",
                                    icon = Icons.Default.CalendarMonth,
                                    badgeText = "${displayedList.size}"
                                )
                            }
                            if (displayedList.isEmpty()) {
                                item {
                                    StudentEmptyStateCard(
                                        icon = Icons.Default.EventAvailable,
                                        title = "Rest Day on $selectedWeekday",
                                        description = "No sessions scheduled for $selectedWeekday. Select another day or switch to List View.",
                                        testTag = "student_schedule_day_empty_card"
                                    )
                                }
                            } else {
                                items(displayedList, key = { it.id }) { item ->
                                    ScheduleSessionCard(item = item)
                                }
                            }
                        }

                        // Academy Event Reminders & Schedule Changes Card
                        item {
                            AcademySurfaceCard(
                                modifier = Modifier.testTag("student_schedule_reminders_card"),
                                cornerRadius = 18.dp,
                                contentPadding = 16.dp
                            ) {
                                AcademySectionHeader(
                                    title = "Schedule Changes & Event Reminders",
                                    icon = Icons.Default.Campaign
                                )
                                HorizontalDivider(color = colors.divider)
                                if (changedOrCancelled.isEmpty() && eventAnnouncements.isEmpty() && upcomingExams.isEmpty()) {
                                    Text(
                                        text = "All weekly sessions are running normally. No cancellations or upcoming event notices right now.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                } else {
                                    changedOrCancelled.forEach { changed ->
                                        val isCancelled = resolveSessionState(changed) == ScheduleSessionState.CANCELLED
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isCancelled) colors.errorBg else colors.warningBg,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = "${if (isCancelled) "CANCELLED" else "SCHEDULE UPDATE"} • ${changed.dayOfWeek} ${changed.timeRange}",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = if (isCancelled) colors.errorFg else colors.warningFg
                                                )
                                                Text(
                                                    text = changed.changeNote.ifBlank { changed.groupName.ifBlank { "Check with dojang coach for updated timing." } },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colors.textPrimary
                                                )
                                            }
                                        }
                                    }
                                    upcomingExams.forEach { exam ->
                                        Text(
                                            text = "Upcoming Grading/Exam: ${exam.title} (${exam.targetBelt.ifBlank { "All Belts" }})",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                            color = colors.brandHeading
                                        )
                                    }
                                    eventAnnouncements.take(3).forEach { ann ->
                                        Text(
                                            text = "${ann.title}: ${ann.body}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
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

@Composable
private fun ScheduleSessionCard(item: TrainingScheduleItem) {
    val colors = AcademyTheme.colors
    val sessionState = resolveSessionState(item)
    val stripColor = when (sessionState) {
        ScheduleSessionState.CANCELLED -> ErrorRed
        ScheduleSessionState.CHANGED -> WarningAmber
        ScheduleSessionState.SCHEDULED -> GoldPrimary
    }
    val category = inferCategoryFromGroup(item)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(
            1.dp,
            if (sessionState == ScheduleSessionState.CANCELLED) ErrorRed.copy(alpha = 0.4f) else colors.divider
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("schedule_session_card_${item.id}")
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.goldChipBg,
                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = item.dayOfWeek.ifBlank { "Training Day" }.uppercase(Locale.US),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.goldChipFg,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    if (sessionState != ScheduleSessionState.SCHEDULED) {
                        AcademyStatusBadge(
                            label = if (sessionState == ScheduleSessionState.CANCELLED) "Cancelled" else "Updated",
                            tone = if (sessionState == ScheduleSessionState.CANCELLED) AcademyBadgeTone.ERROR else AcademyBadgeTone.WARNING
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AccessTime,
                        contentDescription = null,
                        tint = colors.iconTint,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = item.timeRange.ifBlank { "Schedule TBD" },
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = colors.brandHeading
                    )
                }
            }

            Text(
                text = item.groupName.ifBlank { category },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Category,
                        contentDescription = null,
                        tint = GoldPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = category,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
                if (item.coach.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Coach ${item.coach}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }

            if (item.location.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = item.location,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }

            if (item.changeNote.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.surfaceSubtle,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = item.changeNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (sessionState == ScheduleSessionState.CANCELLED) colors.errorFg else colors.warningFg,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
        }
    }
}
