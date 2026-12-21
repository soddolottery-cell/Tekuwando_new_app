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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.LocalAcademyText
import com.example.core.network.StudentAttendanceEntry
import com.example.ui.components.AcademyCircularGauge
import com.example.ui.components.AcademyErrorState
import com.example.ui.components.AcademyListSkeleton
import com.example.ui.components.AcademyOfflineBanner
import com.example.ui.components.AcademySectionHeader
import com.example.ui.components.AcademySurfaceCard
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import java.text.DateFormatSymbols
import java.util.Calendar
import java.util.Locale

private enum class AttendanceDayKind {
    PRESENT,
    ABSENT,
    LATE,
    NO_CLASS
}

private fun classifyStatus(rawStatus: String): AttendanceDayKind {
    val s = rawStatus.trim().lowercase(Locale.US)
    return when {
        s.contains("present") -> AttendanceDayKind.PRESENT
        s.contains("late") -> AttendanceDayKind.LATE
        s.contains("absent") -> AttendanceDayKind.ABSENT
        else -> AttendanceDayKind.NO_CLASS
    }
}

private fun parseIsoYmd(rawDate: String): Triple<Int, Int, Int>? {
    val datePart = rawDate.trim().take(10)
    val parts = datePart.split("-")
    if (parts.size != 3) return null
    val y = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    val d = parts[2].toIntOrNull() ?: return null
    if (m !in 1..12 || d !in 1..31) return null
    return Triple(y, m, d)
}

private fun monthKey(year: Int, month1Based: Int): String =
    String.format(Locale.US, "%04d-%02d", year, month1Based)

private fun monthDisplayName(year: Int, month1Based: Int): String {
    val months = DateFormatSymbols(Locale.US).months
    val name = months.getOrNull(month1Based - 1)?.takeIf { it.isNotBlank() } ?: "Month $month1Based"
    return "$name $year"
}

private fun shiftMonth(year: Int, month1Based: Int, delta: Int): Pair<Int, Int> {
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month1Based - 1)
        set(Calendar.DAY_OF_MONTH, 1)
        add(Calendar.MONTH, delta)
    }
    return cal.get(Calendar.YEAR) to (cal.get(Calendar.MONTH) + 1)
}

@Composable
fun StudentAttendanceScreen(
    viewModel: StudentPortalViewModel,
    onBack: (() -> Unit)? = null
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val text = LocalAcademyText.current
    val colors = AcademyTheme.colors
    val records = state.portalData?.attendanceRecords.orEmpty()
    val summary = state.portalData?.attendanceSummary.orEmpty()

    val availableMonthKeys = remember(records) {
        val fromRecords = records.mapNotNull { rec ->
            parseIsoYmd(rec.date)?.let { (y, m, _) -> monthKey(y, m) }
        }
        val cal = Calendar.getInstance()
        val currentKey = monthKey(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
        (fromRecords + currentKey).distinct().sortedDescending()
    }

    val initialCalPair = remember(records) {
        records.firstNotNullOfOrNull { parseIsoYmd(it.date) }?.let { it.first to it.second }
            ?: Calendar.getInstance().let { it.get(Calendar.YEAR) to (it.get(Calendar.MONTH) + 1) }
    }

    var selectedFilterMonthKey by remember { mutableStateOf<String?>(null) }
    var calendarYear by remember(initialCalPair) { mutableStateOf(initialCalPair.first) }
    var calendarMonth by remember(initialCalPair) { mutableStateOf(initialCalPair.second) }

    val filteredRecords = remember(records, selectedFilterMonthKey) {
        val filter = selectedFilterMonthKey
        if (filter == null) records
        else records.filter { rec ->
            parseIsoYmd(rec.date)?.let { (y, m, _) -> monthKey(y, m) == filter } == true
        }
    }

    val presentCount = filteredRecords.count { classifyStatus(it.status) == AttendanceDayKind.PRESENT }
    val absentCount = filteredRecords.count { classifyStatus(it.status) == AttendanceDayKind.ABSENT }
    val lateCount = filteredRecords.count { classifyStatus(it.status) == AttendanceDayKind.LATE }
    val activeAttended = presentCount + lateCount
    val computedRate = if (filteredRecords.isNotEmpty()) ((activeAttended * 100f) / filteredRecords.size).toInt() else null

    val monthDayStatusMap = remember(records, calendarYear, calendarMonth) {
        val map = mutableMapOf<Int, StudentAttendanceEntry>()
        records.forEach { rec ->
            val ymd = parseIsoYmd(rec.date)
            if (ymd != null && ymd.first == calendarYear && ymd.second == calendarMonth) {
                map[ymd.third] = rec
            }
        }
        map
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.pageBackground)
    ) {
        StudentTopBar(
            eyebrow = "TRAINING PRESENCE",
            title = text.attendance,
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
                    .testTag("student_attendance_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when {
                    state.isLoading && state.portalData == null -> {
                        item { AcademyListSkeleton(itemCount = 4) }
                    }
                    state.errorMessage != null && state.portalData == null -> {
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

                        // Monthly Percentage Hero Card
                        item {
                            Card(
                                shape = RoundedCornerShape(22.dp),
                                colors = CardDefaults.cardColors(containerColor = NavyDeep),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.28f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("student_attendance_summary_card")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Brush.linearGradient(colors = listOf(NavyElevated, NavyDeep)))
                                        .padding(18.dp),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = selectedFilterMonthKey?.let { key ->
                                                val parts = key.split("-")
                                                if (parts.size == 2) {
                                                    monthDisplayName(parts[0].toInt(), parts[1].toInt()).uppercase(Locale.US)
                                                } else "ATTENDANCE SUMMARY"
                                            } ?: "MONTHLY ATTENDANCE",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = GoldBright
                                        )
                                        val displayHeadline = if (selectedFilterMonthKey == null && summary.isNotBlank() && computedRate == null) {
                                            summary
                                        } else {
                                            "${computedRate ?: 0}% ($activeAttended/${filteredRecords.size} classes)"
                                        }
                                        Text(
                                            text = displayHeadline,
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                            color = PureWhite
                                        )
                                        Text(
                                            text = "$presentCount Present • $lateCount Late • $absentCount Absent",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = PureWhite.copy(alpha = 0.85f)
                                        )
                                    }
                                    AcademyCircularGauge(
                                        progress = (computedRate ?: 0) / 100f,
                                        valueText = computedRate?.let { "$it%" } ?: "—",
                                        subtitleText = "Presence",
                                        gaugeSize = 78.dp,
                                        ringWidth = 8.dp,
                                        accentColor = GoldBright,
                                        modifier = Modifier.testTag("student_attendance_gauge")
                                    )
                                }
                            }
                        }

                        // 3 Breakdown Count Chips (Present, Absent, Late)
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AttendanceStatCard(
                                    label = "Present",
                                    count = presentCount,
                                    accent = SuccessGreen,
                                    bg = colors.successBg,
                                    fg = colors.successFg,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("attendance_stat_present")
                                )
                                AttendanceStatCard(
                                    label = "Absent",
                                    count = absentCount,
                                    accent = ErrorRed,
                                    bg = colors.errorBg,
                                    fg = colors.errorFg,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("attendance_stat_absent")
                                )
                                AttendanceStatCard(
                                    label = "Late",
                                    count = lateCount,
                                    accent = WarningAmber,
                                    bg = colors.warningBg,
                                    fg = colors.warningFg,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("attendance_stat_late")
                                )
                            }
                        }

                        // Monthly Filter Chips
                        item {
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                item {
                                    FilterChip(
                                        selected = selectedFilterMonthKey == null,
                                        onClick = { selectedFilterMonthKey = null },
                                        label = { Text("All Months (${records.size})") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = NavyDeep,
                                            selectedLabelColor = GoldBright
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("student_attendance_month_filter_all")
                                    )
                                }
                                items(availableMonthKeys) { key ->
                                    val parts = key.split("-")
                                    val label = if (parts.size == 2) {
                                        monthDisplayName(parts[0].toInt(), parts[1].toInt())
                                    } else key
                                    FilterChip(
                                        selected = selectedFilterMonthKey == key,
                                        onClick = {
                                            selectedFilterMonthKey = key
                                            if (parts.size == 2) {
                                                calendarYear = parts[0].toInt()
                                                calendarMonth = parts[1].toInt()
                                            }
                                        },
                                        label = { Text(label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = NavyDeep,
                                            selectedLabelColor = GoldBright
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("student_attendance_month_filter_$key")
                                    )
                                }
                            }
                        }

                        // Interactive Monthly Calendar Grid
                        item {
                            AttendanceMonthCalendarCard(
                                year = calendarYear,
                                month1Based = calendarMonth,
                                dayRecords = monthDayStatusMap,
                                onPrevMonth = {
                                    val (ny, nm) = shiftMonth(calendarYear, calendarMonth, -1)
                                    calendarYear = ny
                                    calendarMonth = nm
                                    selectedFilterMonthKey = monthKey(ny, nm)
                                },
                                onNextMonth = {
                                    val (ny, nm) = shiftMonth(calendarYear, calendarMonth, 1)
                                    calendarYear = ny
                                    calendarMonth = nm
                                    selectedFilterMonthKey = monthKey(ny, nm)
                                }
                            )
                        }

                        // Official Coach Read-Only Notice
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.surfaceSubtle,
                                border = BorderStroke(1.dp, colors.divider),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("student_attendance_readonly_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "Official attendance is logged by Academy Coaches during sessions and is view-only for students.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        }

                        item {
                            AcademySectionHeader(
                                title = "Training Session Records",
                                icon = Icons.AutoMirrored.Filled.FactCheck,
                                badgeText = "${filteredRecords.size}"
                            )
                        }

                        if (records.isEmpty()) {
                            item {
                                StudentEmptyStateCard(
                                    icon = Icons.AutoMirrored.Filled.FactCheck,
                                    title = "No Attendance Records Yet",
                                    description = "Your class attendance will show up here once logged by your coach.",
                                    testTag = "student_attendance_empty_card"
                                )
                            }
                        } else if (filteredRecords.isEmpty()) {
                            item {
                                StudentEmptyStateCard(
                                    icon = Icons.AutoMirrored.Filled.FactCheck,
                                    title = "No Sessions Logged for This Month",
                                    description = "Select All Months or another period above to view prior attendance.",
                                    testTag = "student_attendance_filtered_empty_card"
                                )
                            }
                        } else {
                            items(filteredRecords, key = { it.id }) { rec ->
                                AttendanceRecordCard(rec = rec)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AttendanceStatCard(
    label: String,
    count: Int,
    accent: Color,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier
) {
    val colors = AcademyTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.cardSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.38f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(shape = CircleShape, color = bg) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = fg,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textSecondary
            )
        }
    }
}

@Composable
private fun AttendanceMonthCalendarCard(
    year: Int,
    month1Based: Int,
    dayRecords: Map<Int, StudentAttendanceEntry>,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    val colors = AcademyTheme.colors
    val cal = remember(year, month1Based) {
        Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month1Based - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
    }
    val startOffset = (cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY).coerceIn(0, 6)
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val totalCells = startOffset + daysInMonth
    val weeks = (totalCells + 6) / 7

    AcademySurfaceCard(
        modifier = Modifier.testTag("student_attendance_calendar_card"),
        cornerRadius = 18.dp,
        contentPadding = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onPrevMonth,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("attendance_calendar_prev_month")
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month", tint = colors.brandHeading)
            }
            Text(
                text = monthDisplayName(year, month1Based),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )
            IconButton(
                onClick = onNextMonth,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("attendance_calendar_next_month")
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month", tint = colors.brandHeading)
            }
        }

        val dayLabels = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            dayLabels.forEach { d ->
                Text(
                    text = d,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            for (week in 0 until weeks) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (dow in 0 until 7) {
                        val cellIndex = week * 7 + dow
                        val dayNum = cellIndex - startOffset + 1
                        if (dayNum in 1..daysInMonth) {
                            val entry = dayRecords[dayNum]
                            val kind = entry?.let { classifyStatus(it.status) } ?: AttendanceDayKind.NO_CLASS
                            val (cellBg, cellFg, dotColor) = when (kind) {
                                AttendanceDayKind.PRESENT -> Triple(SuccessGreen.copy(alpha = 0.16f), SuccessGreen, SuccessGreen)
                                AttendanceDayKind.ABSENT -> Triple(ErrorRed.copy(alpha = 0.16f), ErrorRed, ErrorRed)
                                AttendanceDayKind.LATE -> Triple(WarningAmber.copy(alpha = 0.18f), WarningAmber, WarningAmber)
                                AttendanceDayKind.NO_CLASS -> Triple(SlateMuted.copy(alpha = 0.08f), colors.textSecondary, SlateMuted.copy(alpha = 0.45f))
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = cellBg,
                                border = if (entry != null) BorderStroke(1.dp, dotColor.copy(alpha = 0.45f)) else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 38.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = dayNum.toString(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = if (entry != null) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (entry != null) cellFg else colors.textSecondary
                                    )
                                    if (entry != null) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 2.dp)
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(dotColor)
                                        )
                                    }
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f).heightIn(min = 38.dp))
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = colors.divider)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("attendance_calendar_legend"),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendItem("Present", SuccessGreen)
            LegendItem("Absent", ErrorRed)
            LegendItem("Late", WarningAmber)
            LegendItem("No Class", SlateMuted)
        }
    }
}

@Composable
private fun LegendItem(label: String, color: Color) {
    val colors = AcademyTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
    }
}

@Composable
private fun AttendanceRecordCard(rec: StudentAttendanceEntry) {
    val colors = AcademyTheme.colors
    val kind = classifyStatus(rec.status)
    val (badgeBg, badgeFg) = when (kind) {
        AttendanceDayKind.PRESENT -> colors.successBg to SuccessGreen
        AttendanceDayKind.ABSENT -> colors.errorBg to ErrorRed
        AttendanceDayKind.LATE -> colors.warningBg to WarningAmber
        AttendanceDayKind.NO_CLASS -> colors.goldChipBg to SlateMuted
    }
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, colors.divider),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("attendance_record_${rec.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    rec.sessionName.ifBlank { "Taekwondo Session" },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary
                )
                Text(
                    rec.date,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = colors.textSecondary
                )
                if (rec.notes.isNotBlank()) {
                    Text(rec.notes, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
            }
            Spacer(Modifier.width(10.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = badgeBg,
                border = BorderStroke(1.dp, badgeFg.copy(alpha = 0.25f))
            ) {
                Text(
                    text = rec.status,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = badgeFg,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}
