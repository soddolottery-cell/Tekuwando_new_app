package com.example.ui.screens.student

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.network.OnlineExamStatus
import com.example.ui.components.AcademyErrorState
import com.example.ui.components.AcademyListSkeleton
import com.example.ui.components.AcademyOfflineBanner
import com.example.ui.components.BeltConstants
import java.util.Locale

private val PROGRESS_TABS = listOf("Belt", "Exams", "Attendance")

/**
 * Single tab-root Progress screen hosting Belt | Exams | Attendance inside M3 secondary tabs.
 * Bottom navigation stays visible; no navy hero, no refresh icon, pull-to-refresh enabled.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentProgressHubScreen(
    viewModel: StudentPortalViewModel,
    examViewModel: StudentExamViewModel,
    onOpenBeltProgress: () -> Unit,
    onOpenOnlineExams: () -> Unit,
    onOpenExamResults: () -> Unit,
    onOpenAchievements: () -> Unit,
    useEthiopianCalendar: Boolean = true,
    requirementProvider: BeltRequirementProvider = NoOpBeltRequirementProvider,
    initialTab: Int = 0,
    scrollToTopNonce: Int = 0
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val examState by examViewModel.uiState.collectAsStateWithLifecycle()
    val colors = rememberDojoProfileColors()
    val haptics = LocalHapticFeedback.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    var selectedTab by rememberSaveable { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var showProgressInfoSheet by remember { mutableStateOf(false) }

    val beltListState = rememberLazyListState()
    val examsListState = rememberLazyListState()
    val attendanceListState = rememberLazyListState()

    LaunchedEffect(scrollToTopNonce) {
        if (scrollToTopNonce > 0) {
            when (selectedTab) {
                0 -> beltListState.animateScrollToItem(0)
                1 -> examsListState.animateScrollToItem(0)
                else -> attendanceListState.animateScrollToItem(0)
            }
        }
    }

    var wasRefreshing by remember { mutableStateOf(false) }
    LaunchedEffect(state.isRefreshing) {
        if (wasRefreshing && !state.isRefreshing) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        wasRefreshing = state.isRefreshing
    }

    val portal = state.portalData
    val student = portal?.student
    val currentBelt = student?.belt?.ifBlank { "White Belt" } ?: "White Belt"
    val beltIndex = remember(currentBelt) {
        BeltConstants.belts.indexOfFirst {
            it.equals(currentBelt, ignoreCase = true) ||
                currentBelt.lowercase(Locale.US).contains(it.substringBefore(" ").lowercase(Locale.US))
        }.coerceAtLeast(0)
    }
    val nextBelt = BeltConstants.belts.getOrNull(beltIndex + 1)
    val beltAccent = remember(currentBelt, colors.isDark) {
        resolveDojoBeltAccent(currentBelt, colors.isDark)
    }
    val requirements = remember(currentBelt, nextBelt, requirementProvider) {
        if (nextBelt != null) requirementProvider.requirementsFor(currentBelt, nextBelt) else emptyList()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .nestedScroll(scrollBehavior.nestedScrollConnection)
    ) {
        LargeTopAppBar(
            title = {
                Text(
                    text = "Progress",
                    style = DojoProfileType.display.copy(fontSize = 30.sp, lineHeight = 36.sp),
                    color = colors.inkPrimary
                )
            },
            scrollBehavior = scrollBehavior,
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = colors.background,
                scrolledContainerColor = colors.background,
                titleContentColor = colors.inkPrimary
            )
        )

        // M3 TabsHeader: Belt | Exams | Attendance
        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = colors.background,
            contentColor = beltAccent.accentText,
            indicator = {
                TabRowDefaults.PrimaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(selectedTab),
                    color = beltAccent.accentText,
                    height = 2.5.dp
                )
            },
            divider = { HorizontalDivider(color = colors.hairline) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("progress_tabs_header")
        ) {
            PROGRESS_TABS.forEachIndexed { idx, title ->
                val isSelected = selectedTab == idx
                Tab(
                    selected = isSelected,
                    onClick = { selectedTab = idx },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("progress_tab_${title.lowercase(Locale.US)}")
                ) {
                    Text(
                        text = title,
                        style = DojoProfileType.body.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = if (isSelected) beltAccent.accentText else colors.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
            }
        }

        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = {
                viewModel.loadPortal(isRefresh = true)
                examViewModel.loadExams()
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            if (state.isLoading && portal == null) {
                Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxSize().padding(16.dp)) {
                    AcademyListSkeleton(itemCount = 4)
                }
            } else if (state.errorMessage != null && portal == null) {
                Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxSize().padding(16.dp)) {
                    AcademyErrorState(
                        message = "Couldn't load your progress. Pull down to try again.",
                        onRetry = { viewModel.loadPortal(isRefresh = true) }
                    )
                }
            } else {
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        fadeIn(tween(180, easing = FastOutSlowInEasing)) togetherWith
                            fadeOut(tween(140, easing = FastOutSlowInEasing))
                    },
                    label = "progress_tab_content"
                ) { tab ->
                    when (tab) {
                        0 -> {
                            LazyColumn(
                                state = beltListState,
                                modifier = Modifier
                                    .widthIn(max = 720.dp)
                                    .fillMaxSize()
                                    .testTag("student_progress_hub_list"),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(20.dp)
                            ) {
                                if (!state.errorMessage.isNullOrBlank()) {
                                    item {
                                        AcademyOfflineBanner(
                                            subtitle = "You're offline. Showing saved data",
                                            onRetry = { viewModel.loadPortal(isRefresh = true) }
                                        )
                                    }
                                }
                                item {
                                    BeltHeroCard(
                                        currentBelt = currentBelt,
                                        rankIndex = beltIndex,
                                        totalRanks = BeltConstants.belts.size,
                                        nextBelt = nextBelt,
                                        beltAccent = beltAccent,
                                        colors = colors,
                                        onOpenProgressInfo = { showProgressInfoSheet = true }
                                    )
                                }
                                if (requirements.isNotEmpty() && nextBelt != null) {
                                    item {
                                        RequirementsChecklistCard(
                                            nextBelt = nextBelt,
                                            items = requirements,
                                            beltAccent = beltAccent,
                                            colors = colors,
                                            onActionClick = { onOpenOnlineExams() }
                                        )
                                    }
                                }
                                item {
                                    BeltJourneyPath(
                                        belts = BeltConstants.belts,
                                        currentIndex = beltIndex,
                                        lastPromotionDate = student?.lastPromotionDate.orEmpty(),
                                        useEthiopianCalendar = useEthiopianCalendar,
                                        beltAccent = beltAccent,
                                        colors = colors
                                    )
                                }
                                item {
                                    val results = portal?.examResults.orEmpty()
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Promotion history",
                                                style = DojoProfileType.title.copy(fontSize = 18.sp),
                                                color = colors.inkPrimary,
                                                modifier = Modifier.semantics { heading() }
                                            )
                                            if (results.isNotEmpty()) {
                                                TextButton(onClick = onOpenExamResults, modifier = Modifier.heightIn(min = 48.dp)) {
                                                    Text("See all", color = beltAccent.accentText, style = DojoProfileType.label)
                                                }
                                            }
                                        }
                                        if (results.isEmpty()) {
                                            Text(
                                                text = "Your first promotion will appear here.",
                                                style = DojoProfileType.body,
                                                color = colors.inkMuted,
                                                modifier = Modifier.padding(vertical = 8.dp)
                                            )
                                        } else {
                                            results.take(5).forEachIndexed { idx, res ->
                                                PromotionHistoryRow(
                                                    result = res,
                                                    useEthiopianCalendar = useEthiopianCalendar,
                                                    colors = colors,
                                                    onClick = onOpenExamResults
                                                )
                                                if (idx < minOf(results.lastIndex, 4)) {
                                                    HorizontalDivider(color = colors.hairline)
                                                }
                                            }
                                        }
                                    }
                                }
                                item { Spacer(Modifier.height(12.dp)) }
                            }
                        }

                        1 -> {
                            val exams = examState.exams.ifEmpty { portal?.availableExams.orEmpty() }
                            val results = portal?.examResults.orEmpty()
                            val nextExam = exams.firstOrNull {
                                val st = it.effectiveStatus(state.clockMillis)
                                st == OnlineExamStatus.AVAILABLE || st == OnlineExamStatus.IN_PROGRESS || st == OnlineExamStatus.UPCOMING
                            }
                            LazyColumn(
                                state = examsListState,
                                modifier = Modifier
                                    .widthIn(max = 720.dp)
                                    .fillMaxSize()
                                    .testTag("progress_exams_tab_list"),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                if (nextExam != null) {
                                    item {
                                        Surface(
                                            shape = RoundedCornerShape(20.dp),
                                            color = colors.surfaceContainerLow,
                                            modifier = Modifier.fillMaxWidth().testTag("student_progress_exams_card")
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(18.dp),
                                                verticalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Text(
                                                    text = "Next exam",
                                                    style = DojoProfileType.label,
                                                    color = beltAccent.accentText
                                                )
                                                Text(
                                                    text = nextExam.title,
                                                    style = DojoProfileType.title,
                                                    color = colors.inkPrimary
                                                )
                                                val meta = listOfNotNull(
                                                    nextExam.startAt.takeIf { it.isNotBlank() }?.let {
                                                        EthiopianDateFormatter.formatPrimaryDate(it, useEthiopianCalendar)
                                                    },
                                                    "${nextExam.durationMinutes} min",
                                                    nextExam.targetBelt.takeIf { it.isNotBlank() }
                                                ).joinToString(" · ")
                                                Text(text = meta, style = DojoProfileType.body, color = colors.inkMuted)
                                                Button(
                                                    onClick = onOpenOnlineExams,
                                                    shape = RoundedCornerShape(12.dp),
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = colors.inkPrimary,
                                                        contentColor = colors.buttonInk
                                                    ),
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                ) {
                                                    Text("Open exams", style = DojoProfileType.body.copy(fontWeight = FontWeight.SemiBold, color = colors.buttonInk))
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    item {
                                        Surface(
                                            shape = RoundedCornerShape(20.dp),
                                            color = colors.surfaceContainerLow,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text("No upcoming exams", style = DojoProfileType.title.copy(fontSize = 18.sp), color = colors.inkPrimary)
                                                Text("New theory and grading exams will appear here when published.", style = DojoProfileType.body, color = colors.inkMuted)
                                            }
                                        }
                                    }
                                }

                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Results",
                                            style = DojoProfileType.title.copy(fontSize = 18.sp),
                                            color = colors.inkPrimary,
                                            modifier = Modifier.semantics { heading() }
                                        )
                                        TextButton(onClick = onOpenAchievements, modifier = Modifier.heightIn(min = 48.dp)) {
                                            Text("Achievements", color = beltAccent.accentText, style = DojoProfileType.label)
                                        }
                                    }
                                }
                                if (results.isEmpty()) {
                                    item {
                                        Text("No exam results recorded yet.", style = DojoProfileType.body, color = colors.inkMuted)
                                    }
                                } else {
                                    items(results) { res ->
                                        PromotionHistoryRow(
                                            result = res,
                                            useEthiopianCalendar = useEthiopianCalendar,
                                            colors = colors,
                                            onClick = onOpenExamResults
                                        )
                                        HorizontalDivider(color = colors.hairline)
                                    }
                                }
                            }
                        }

                        else -> {
                            val records = portal?.attendanceRecords.orEmpty()
                            val presentCount = records.count {
                                it.status.equals("present", true) || it.status.equals("late", true)
                            }
                            val absentCount = records.count { it.status.equals("absent", true) }
                            val pct = if (records.isNotEmpty()) ((presentCount * 100f) / records.size).toInt() else 0
                            LazyColumn(
                                state = attendanceListState,
                                modifier = Modifier
                                    .widthIn(max = 720.dp)
                                    .fillMaxSize()
                                    .testTag("progress_attendance_tab_list"),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = colors.surfaceContainerLow,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(18.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Text(
                                                text = if (records.isNotEmpty()) "$presentCount of ${records.size} classes · $pct%" else "No classes logged yet",
                                                style = DojoProfileType.display.copy(fontSize = 24.sp, lineHeight = 30.sp),
                                                color = colors.inkPrimary
                                            )
                                            if (records.isNotEmpty()) {
                                                // Compact dot heat strip of recent classes
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    records.take(14).reversed().forEach { rec ->
                                                        val s = rec.status.lowercase(Locale.US)
                                                        val dotColor = when {
                                                            "present" in s -> colors.activeDot
                                                            "late" in s -> colors.warningText
                                                            "absent" in s -> colors.errorText
                                                            else -> colors.hairline
                                                        }
                                                        Box(
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .height(10.dp)
                                                                .clip(CircleShape)
                                                                .background(dotColor)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = if (absentCount == 0) "No absences recorded" else "$absentCount absence${if (absentCount == 1) "" else "s"} recorded",
                                                    style = DojoProfileType.caption,
                                                    color = colors.inkMuted
                                                )
                                            }
                                        }
                                    }
                                }
                                if (records.isNotEmpty()) {
                                    items(records.take(20)) { entry ->
                                        val isPresent = entry.status.equals("present", true)
                                        val isLate = entry.status.equals("late", true)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 52.dp)
                                                .padding(vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = EthiopianDateFormatter.formatPrimaryDate(entry.date, useEthiopianCalendar),
                                                    style = DojoProfileType.body.copy(fontWeight = FontWeight.SemiBold),
                                                    color = colors.inkPrimary
                                                )
                                                if (entry.sessionName.isNotBlank()) {
                                                    Text(entry.sessionName, style = DojoProfileType.caption, color = colors.inkMuted)
                                                }
                                            }
                                            Text(
                                                text = entry.status.replaceFirstChar { it.uppercaseChar() },
                                                style = DojoProfileType.label,
                                                color = when {
                                                    isPresent -> colors.activeDot
                                                    isLate -> colors.warningText
                                                    else -> colors.errorText
                                                }
                                            )
                                        }
                                        HorizontalDivider(color = colors.hairline)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showProgressInfoSheet) {
        ModalBottomSheet(
            onDismissRequest = { showProgressInfoSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "How progress is calculated",
                    style = DojoProfileType.title,
                    color = colors.inkPrimary
                )
                Text(
                    text = "Your rank progress reflects your current standing across the academy's ${BeltConstants.belts.size} belt ranks (${beltIndex + 1} of ${BeltConstants.belts.size}). Individual requirement breakdowns appear when published by your instructor.",
                    style = DojoProfileType.body,
                    color = colors.inkSecondary
                )
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}
