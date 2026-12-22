package com.example.ui.screens.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.LocalAcademyLanguage
import com.example.ui.components.AcademyDashboardSkeleton
import com.example.ui.components.ErrorStateCard
import com.example.ui.screens.student.DojoProfileColors
import com.example.ui.screens.student.DojoProfileType
import com.example.ui.screens.student.rememberDojoProfileColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    adminName: String,
    showEthiopianCalendar: Boolean,
    scrollToTopNonce: Int = 0,
    onBadgeCountsChanged: (pendingApps: Int, pendingPayments: Int) -> Unit = { _, _ -> },
    onNavigateToStudents: () -> Unit,
    onNavigateToActiveStudents: () -> Unit = onNavigateToStudents,
    onNavigateToInactiveStudents: () -> Unit = onNavigateToStudents,
    onNavigateToRegister: () -> Unit,
    onNavigateToFees: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToClasses: () -> Unit = {},
    onNavigateToApplications: () -> Unit = {},
    onNavigateToPaymentReview: () -> Unit = {},
    onNavigateToAdminExams: () -> Unit = {},
    onNavigateToAttendanceMgmt: () -> Unit = {},
    onNavigateToBeltMgmt: () -> Unit = {},
    onNavigateToStaffMgmt: () -> Unit = {},
    onNavigateToScheduleMgmt: () -> Unit = {},
    onNavigateToReports: () -> Unit = {},
    onNavigateToBankAccounts: () -> Unit = {},
    onNavigateToBulkImport: () -> Unit = {},
    onOpenStudentProfile: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val screenState by viewModel.screenState.collectAsStateWithLifecycle()
    val lang = LocalAcademyLanguage.current
    val copy = remember(lang) { AdminDashboardCopy.of(lang) }
    val colors = rememberDojoProfileColors()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val listState = rememberLazyListState()

    val isFabExpanded by remember {
        derivedStateOf { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 48 }
    }

    LaunchedEffect(scrollToTopNonce) {
        if (scrollToTopNonce > 0) {
            listState.animateScrollToItem(0)
        }
    }

    LaunchedEffect(state.pendingApplicationsCount, state.pendingPaymentsCount) {
        onBadgeCountsChanged(
            state.pendingApplicationsCount ?: 0,
            state.pendingPaymentsCount ?: 0
        )
    }

    var showSearch by remember { mutableStateOf(false) }
    var showNotifications by remember { mutableStateOf(false) }
    var showQuickCreate by remember { mutableStateOf(false) }
    var showBeltLegend by remember { mutableStateOf(false) }
    var showAllTools by remember { mutableStateOf(false) }

    val dateSubtitle = remember(showEthiopianCalendar, state.ethiopianCalendar) {
        val cal = state.ethiopianCalendar
        when {
            cal == null -> null
            showEthiopianCalendar -> cal.formattedDate
            else -> AdminDashboardFormatting.formatEffectiveDate(cal.gregorianDate, useEthiopian = false)
                .ifBlank { cal.formattedDate }
        }
    }

    val shortcuts = remember(state, copy) {
        buildList {
            if (state.permissions.canRecordAttendance) {
                add(
                    AdminShortcutSpec(
                        id = "attendance",
                        label = copy.attendanceShortcut,
                        status = copy.classesTodayStatus(state.todayClasses.size),
                        icon = Icons.Rounded.FactCheck,
                        testTag = "qa_attendance_mgmt",
                        onClick = onNavigateToAttendanceMgmt
                    )
                )
            }
            if (state.permissions.canManageExams) {
                add(
                    AdminShortcutSpec(
                        id = "exams",
                        label = copy.examsShortcut,
                        status = state.nextExamLabel?.let { copy.nextExamStatus(it) } ?: copy.noExamsStatus,
                        icon = Icons.Rounded.School,
                        testTag = "qa_admin_exams",
                        onClick = onNavigateToAdminExams
                    )
                )
            }
            if (state.permissions.canManageBelts) {
                add(
                    AdminShortcutSpec(
                        id = "belts",
                        label = copy.beltsShortcut,
                        status = copy.readyToPromoteStatus(state.readyToPromoteCount),
                        icon = Icons.Rounded.MilitaryTech,
                        testTag = "qa_belt_mgmt",
                        onClick = onNavigateToBeltMgmt
                    )
                )
            }
            if (state.permissions.canManageSchedule || state.permissions.canRecordAttendance) {
                add(
                    AdminShortcutSpec(
                        id = "timetable",
                        label = copy.timetableShortcut,
                        status = copy.weeklyClassesStatus(state.weeklyClassCount),
                        icon = Icons.Rounded.CalendarMonth,
                        testTag = "qa_schedule_mgmt",
                        onClick = onNavigateToScheduleMgmt
                    )
                )
            }
        }
    }

    val handleAttentionClick: (AttentionItem) -> Unit = { item ->
        when (item.target) {
            AttentionTarget.APPLICATIONS -> onNavigateToApplications()
            AttentionTarget.PAYMENT_REVIEW -> onNavigateToPaymentReview()
            AttentionTarget.OVERDUE_FEES -> onNavigateToFees()
            AttentionTarget.UPCOMING_EXAM -> onNavigateToAdminExams()
        }
    }

    val handleActivityClick: (DashboardActivity) -> Unit = { act ->
        when {
            !act.studentId.isNullOrBlank() && state.permissions.canViewStudents -> onOpenStudentProfile(act.studentId)
            act.kind == DashboardActivityKind.APPLICATION_RECORD -> onNavigateToApplications()
            act.kind == DashboardActivityKind.PAYMENT_SUBMISSION -> onNavigateToPaymentReview()
            act.kind == DashboardActivityKind.FEE_SETTING -> onNavigateToFees()
            else -> onNavigateToReports()
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = colors.background,
        topBar = {
            AdminTopAppBar(
                academyName = copy.academyDefaultName,
                dateSubtitle = dateSubtitle,
                unreadNotifications = state.unreadAlertCount,
                hasMultipleAcademies = false,
                copy = copy,
                colors = colors,
                scrollBehavior = scrollBehavior,
                onOpenAcademySwitcher = {},
                onOpenSearch = { showSearch = true },
                onOpenNotifications = { showNotifications = true }
            )
        },
        floatingActionButton = {
            val canQuickCreate = state.permissions.canRegisterStudents ||
                state.permissions.canRecordAttendance ||
                state.canSeeFinance ||
                state.permissions.canManageExams
            if (canQuickCreate && screenState !is DashboardScreenState.Loading) {
                RegisterFab(
                    expanded = isFabExpanded,
                    label = copy.registerStudentFab,
                    colors = colors,
                    onClick = { showQuickCreate = true }
                )
            }
        }
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.loadDashboard(isRefresh = true) },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (val ui = screenState) {
                is DashboardScreenState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        AcademyDashboardSkeleton()
                    }
                }
                is DashboardScreenState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 24.dp),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        ErrorStateCard(
                            message = copy.errorLoadDashboard,
                            onRetry = { viewModel.loadDashboard(isRefresh = true) }
                        )
                    }
                }
                is DashboardScreenState.Content,
                is DashboardScreenState.Offline -> {
                    val data = when (ui) {
                        is DashboardScreenState.Content -> ui.data
                        is DashboardScreenState.Offline -> ui.data
                        else -> state
                    }
                    val offlineAgo = (ui as? DashboardScreenState.Offline)?.savedAgoLabel

                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val isTwoPane = maxWidth >= 840.dp

                        if (isTwoPane) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 24.dp, vertical = 16.dp)
                                    .padding(bottom = 88.dp),
                                horizontalArrangement = Arrangement.spacedBy(24.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(24.dp)
                                ) {
                                    if (offlineAgo != null) {
                                        OfflineInfoBanner(
                                            text = copy.offlineBanner(offlineAgo),
                                            retryLabel = copy.retry,
                                            colors = colors,
                                            onRetry = { viewModel.loadDashboard(isRefresh = true) }
                                        )
                                    }
                                    if (data.isNewAcademy) {
                                        NewAcademyChecklistCard(
                                            hasLogo = data.hasLogoConfigured,
                                            hasFee = (data.feeSettings?.currentFee ?: 0.0) > 0.0,
                                            hasStudent = data.totalStudents > 0,
                                            copy = copy,
                                            colors = colors,
                                            onSetupFee = onNavigateToFees,
                                            onRegisterFirstStudent = onNavigateToRegister,
                                            onOpenSettings = onNavigateToSettings
                                        )
                                    } else {
                                        NeedsAttentionList(
                                            items = data.attentionItems,
                                            isOffline = data.isOffline,
                                            copy = copy,
                                            colors = colors,
                                            onItemClick = handleAttentionClick
                                        )
                                        if (data.permissions.canRecordAttendance || data.permissions.canManageSchedule) {
                                            TodayClassCard(
                                                todayClasses = data.todayClasses,
                                                hasAnySchedule = data.allSchedule.isNotEmpty(),
                                                nextClassLabel = data.nextClassLabel,
                                                canTakeAttendance = data.permissions.canRecordAttendance,
                                                copy = copy,
                                                colors = colors,
                                                onTakeAttendance = onNavigateToAttendanceMgmt,
                                                onOpenTimetable = onNavigateToScheduleMgmt
                                            )
                                        }
                                        if (shortcuts.isNotEmpty()) {
                                            ShortcutsGridSection(
                                                shortcuts = shortcuts,
                                                copy = copy,
                                                colors = colors,
                                                onSeeAll = { showAllTools = true }
                                            )
                                        }
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(24.dp)
                                ) {
                                    if (!data.isNewAcademy) {
                                        StudentSnapshotRow(
                                            totalStudents = data.totalStudents,
                                            activeStudents = data.activeStudents,
                                            inactiveStudents = data.inactiveStudents,
                                            newThisMonth = data.newStudentsThisMonth,
                                            beltCounts = data.analytics.beltCounts,
                                            copy = copy,
                                            colors = colors,
                                            onOpenAllStudents = onNavigateToStudents,
                                            onOpenInactiveStudents = onNavigateToInactiveStudents,
                                            onOpenBeltLegend = { showBeltLegend = true }
                                        )
                                        if (data.canSeeFinance && data.moneySnapshot != null) {
                                            MoneySnapshotCard(
                                                snapshot = data.moneySnapshot,
                                                useEthiopianCalendar = showEthiopianCalendar,
                                                copy = copy,
                                                colors = colors,
                                                onOpenFees = onNavigateToFees,
                                                onSetupFee = onNavigateToFees
                                            )
                                        }
                                        RecentActivitySection(
                                            activities = data.recentActivities,
                                            useEthiopianCalendar = showEthiopianCalendar,
                                            copy = copy,
                                            colors = colors,
                                            canSeeAll = data.permissions.canViewReports,
                                            onSeeAll = onNavigateToReports,
                                            onActivityClick = handleActivityClick
                                        )
                                    }
                                }
                            }
                        } else {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 12.dp,
                                    bottom = 96.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(24.dp)
                            ) {
                                if (offlineAgo != null) {
                                    item(key = "offline_banner") {
                                        OfflineInfoBanner(
                                            text = copy.offlineBanner(offlineAgo),
                                            retryLabel = copy.retry,
                                            colors = colors,
                                            onRetry = { viewModel.loadDashboard(isRefresh = true) }
                                        )
                                    }
                                }

                                if (data.isNewAcademy) {
                                    item(key = "new_academy") {
                                        NewAcademyChecklistCard(
                                            hasLogo = data.hasLogoConfigured,
                                            hasFee = (data.feeSettings?.currentFee ?: 0.0) > 0.0,
                                            hasStudent = data.totalStudents > 0,
                                            copy = copy,
                                            colors = colors,
                                            onSetupFee = onNavigateToFees,
                                            onRegisterFirstStudent = onNavigateToRegister,
                                            onOpenSettings = onNavigateToSettings
                                        )
                                    }
                                } else {
                                    // a) Needs attention (hero, always first)
                                    item(key = "needs_attention") {
                                        NeedsAttentionList(
                                            items = data.attentionItems,
                                            isOffline = data.isOffline,
                                            copy = copy,
                                            colors = colors,
                                            onItemClick = handleAttentionClick
                                        )
                                    }

                                    // b) Today's classes (compact)
                                    if (data.permissions.canRecordAttendance || data.permissions.canManageSchedule) {
                                        item(key = "today") {
                                            TodayClassCard(
                                                todayClasses = data.todayClasses,
                                                hasAnySchedule = data.allSchedule.isNotEmpty(),
                                                nextClassLabel = data.nextClassLabel,
                                                canTakeAttendance = data.permissions.canRecordAttendance,
                                                copy = copy,
                                                colors = colors,
                                                onTakeAttendance = onNavigateToAttendanceMgmt,
                                                onOpenTimetable = onNavigateToScheduleMgmt
                                            )
                                        }
                                    }

                                    // c) Students snapshot (compact row card)
                                    if (data.permissions.canViewStudents) {
                                        item(key = "students_snapshot") {
                                            StudentSnapshotRow(
                                                totalStudents = data.totalStudents,
                                                activeStudents = data.activeStudents,
                                                inactiveStudents = data.inactiveStudents,
                                                newThisMonth = data.newStudentsThisMonth,
                                                beltCounts = data.analytics.beltCounts,
                                                copy = copy,
                                                colors = colors,
                                                onOpenAllStudents = onNavigateToStudents,
                                                onOpenInactiveStudents = onNavigateToInactiveStudents,
                                                onOpenBeltLegend = { showBeltLegend = true }
                                            )
                                        }
                                    }

                                    // d) Money this month (role-gated: hidden from coaches without finance permission)
                                    if (data.canSeeFinance && data.moneySnapshot != null) {
                                        item(key = "money_this_month") {
                                            MoneySnapshotCard(
                                                snapshot = data.moneySnapshot,
                                                useEthiopianCalendar = showEthiopianCalendar,
                                                copy = copy,
                                                colors = colors,
                                                onOpenFees = onNavigateToFees,
                                                onSetupFee = onNavigateToFees
                                            )
                                        }
                                    }

                                    // e) Shortcuts 2x2 grid
                                    if (shortcuts.isNotEmpty()) {
                                        item(key = "shortcuts") {
                                            ShortcutsGridSection(
                                                shortcuts = shortcuts,
                                                copy = copy,
                                                colors = colors,
                                                onSeeAll = { showAllTools = true }
                                            )
                                        }
                                    }

                                    // f) Recent activity timeline
                                    item(key = "recent_activity") {
                                        RecentActivitySection(
                                            activities = data.recentActivities,
                                            useEthiopianCalendar = showEthiopianCalendar,
                                            copy = copy,
                                            colors = colors,
                                            canSeeAll = data.permissions.canViewReports,
                                            onSeeAll = onNavigateToReports,
                                            onActivityClick = handleActivityClick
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

    if (showSearch) {
        AdminGlobalSearchOverlay(
            state = state,
            copy = copy,
            colors = colors,
            onQueryChange = viewModel::onSearchQueryChange,
            onFilterChange = viewModel::onSearchFilterChange,
            onSubmitQuery = viewModel::recordRecentSearch,
            onClearRecent = viewModel::clearRecentSearches,
            onSelectResult = { item ->
                showSearch = false
                when (item.filter) {
                    DashboardSearchFilter.PAYMENTS -> onNavigateToPaymentReview()
                    DashboardSearchFilter.EXAMS -> onNavigateToAdminExams()
                    else -> if (!item.studentId.isNullOrBlank()) onOpenStudentProfile(item.studentId) else onNavigateToStudents()
                }
            },
            onDismiss = { showSearch = false }
        )
    }

    if (showNotifications) {
        DashboardNotificationsSheet(
            items = state.attentionItems,
            copy = copy,
            colors = colors,
            onItemClick = handleAttentionClick,
            onDismiss = { showNotifications = false }
        )
    }

    if (showQuickCreate) {
        QuickCreateSheet(
            state = state,
            copy = copy,
            colors = colors,
            onRegisterStudent = onNavigateToRegister,
            onTakeAttendance = onNavigateToAttendanceMgmt,
            onRecordPayment = onNavigateToPaymentReview,
            onAddExam = onNavigateToAdminExams,
            onDismiss = { showQuickCreate = false }
        )
    }

    if (showBeltLegend) {
        BeltDistributionSheet(
            beltCounts = state.analytics.beltCounts,
            copy = copy,
            colors = colors,
            onSelectBelt = onNavigateToStudents,
            onDismiss = { showBeltLegend = false }
        )
    }

    if (showAllTools) {
        AllToolsDialog(
            state = state,
            copy = copy,
            colors = colors,
            onDismiss = { showAllTools = false },
            onStudents = onNavigateToStudents,
            onRegister = onNavigateToRegister,
            onApplications = onNavigateToApplications,
            onBulkImport = onNavigateToBulkImport,
            onAttendance = onNavigateToAttendanceMgmt,
            onSchedule = onNavigateToScheduleMgmt,
            onExams = onNavigateToAdminExams,
            onBelts = onNavigateToBeltMgmt,
            onPayments = onNavigateToPaymentReview,
            onFees = onNavigateToFees,
            onBanks = onNavigateToBankAccounts,
            onStaff = onNavigateToStaffMgmt,
            onReports = onNavigateToReports,
            onSettings = onNavigateToSettings
        )
    }
}

@Composable
private fun OfflineInfoBanner(
    text: String,
    retryLabel: String,
    colors: DojoProfileColors,
    onRetry: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.warningBg,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_offline_banner")
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Rounded.WifiOff, contentDescription = null, tint = colors.warningText, modifier = Modifier.size(18.dp))
            Text(
                text = text,
                style = DojoProfileType.caption.copy(fontSize = 12.5.sp),
                color = colors.warningText,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onRetry, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(retryLabel, color = colors.warningText, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun ShortcutsGridSection(
    shortcuts: List<AdminShortcutSpec>,
    copy: AdminDashboardCopy,
    colors: DojoProfileColors,
    onSeeAll: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AdminSectionHeader(
            title = copy.shortcutsTitle,
            colors = colors,
            actionLabel = copy.seeAll,
            onAction = onSeeAll
        )
        val rows = shortcuts.chunked(2)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { spec ->
                        ShortcutTile(spec = spec, colors = colors, modifier = Modifier.weight(1f))
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun RecentActivitySection(
    activities: List<DashboardActivity>,
    useEthiopianCalendar: Boolean,
    copy: AdminDashboardCopy,
    colors: DojoProfileColors,
    canSeeAll: Boolean,
    onSeeAll: () -> Unit,
    onActivityClick: (DashboardActivity) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AdminSectionHeader(
            title = copy.recentActivityTitle,
            colors = colors,
            actionLabel = if (canSeeAll) copy.seeAllActivity else null,
            onAction = if (canSeeAll) onSeeAll else null
        )
        if (activities.isEmpty()) {
            Text(
                text = copy.noRecentActivity,
                style = DojoProfileType.body,
                color = colors.inkMuted,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
            return
        }

        val grouped = remember(activities, useEthiopianCalendar) {
            activities.map { act ->
                val (group, rel) = AdminDashboardFormatting.formatActivityDate(act.timestamp, useEthiopianCalendar)
                Triple(group, act, rel)
            }.groupBy { it.first }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.surfaceContainerLow,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("recent_activity_container")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                val orderedKeys = listOf("Today", "Yesterday", "Earlier").filter { grouped.containsKey(it) }
                orderedKeys.forEachIndexed { gIdx, key ->
                    val label = when (key) {
                        "Today" -> copy.todayGroup
                        "Yesterday" -> copy.yesterdayGroup
                        else -> copy.earlierGroup
                    }
                    Text(
                        text = label,
                        style = DojoProfileType.label.copy(fontSize = 12.sp),
                        color = colors.inkMuted,
                        modifier = Modifier.padding(start = 14.dp, top = if (gIdx == 0) 12.dp else 8.dp, bottom = 2.dp)
                    )
                    val entries = grouped[key].orEmpty()
                    entries.forEachIndexed { idx, (_, act, rel) ->
                        ActivityTimelineItem(
                            activity = act,
                            relativeTime = rel,
                            colors = colors,
                            onClick = { onActivityClick(act) }
                        )
                        if (idx < entries.lastIndex || gIdx < orderedKeys.lastIndex) {
                            HorizontalDivider(
                                color = colors.hairline,
                                modifier = Modifier.padding(start = 62.dp, end = 14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AllToolsDialog(
    state: DashboardUiState,
    copy: AdminDashboardCopy,
    colors: DojoProfileColors,
    onDismiss: () -> Unit,
    onStudents: () -> Unit,
    onRegister: () -> Unit,
    onApplications: () -> Unit,
    onBulkImport: () -> Unit,
    onAttendance: () -> Unit,
    onSchedule: () -> Unit,
    onExams: () -> Unit,
    onBelts: () -> Unit,
    onPayments: () -> Unit,
    onFees: () -> Unit,
    onBanks: () -> Unit,
    onStaff: () -> Unit,
    onReports: () -> Unit,
    onSettings: () -> Unit
) {
    val p = state.permissions
    val groups = buildList<Pair<String, List<Triple<String, ImageVector, () -> Unit>>>> {
        if (p.canViewStudents || p.canRegisterStudents || p.canReviewApplications) {
            add("Students" to buildList {
                if (p.canViewStudents) add(Triple("Student directory", Icons.Rounded.Group, onStudents))
                if (p.canRegisterStudents) add(Triple(copy.registerStudentFab, Icons.Rounded.HowToReg, onRegister))
                if (p.canReviewApplications) add(Triple("Applications", Icons.Rounded.HowToReg, onApplications))
                if (p.canRegisterStudents) add(Triple("Bulk import", Icons.Rounded.UploadFile, onBulkImport))
            })
        }
        if (p.canRecordAttendance || p.canManageExams || p.canManageBelts || p.canManageSchedule) {
            add("Classes" to buildList {
                if (p.canRecordAttendance) add(Triple(copy.attendanceShortcut, Icons.Rounded.FactCheck, onAttendance))
                if (p.canManageSchedule || p.canRecordAttendance) add(Triple(copy.timetableShortcut, Icons.Rounded.CalendarMonth, onSchedule))
                if (p.canManageExams) add(Triple(copy.examsShortcut, Icons.Rounded.School, onExams))
                if (p.canManageBelts) add(Triple(copy.beltsShortcut, Icons.Rounded.MilitaryTech, onBelts))
            })
        }
        if (p.canReviewPayments || p.canManageFeeSettings) {
            add("Finance" to buildList {
                if (p.canReviewPayments) add(Triple("Payment verification", Icons.Rounded.ReceiptLong, onPayments))
                if (p.canManageFeeSettings) add(Triple("Fee settings", Icons.Rounded.Payments, onFees))
                if (p.canManageFeeSettings) add(Triple("Bank accounts", Icons.Rounded.AccountBalance, onBanks))
            })
        }
        if (p.canManageStaff) add("Staff" to listOf(Triple("Staff and roles", Icons.Rounded.Badge, onStaff)))
        if (p.canViewReports) add("Reports" to listOf(Triple("Analytics & activity", Icons.Rounded.Analytics, onReports)))
        add("Account" to listOf(Triple("Academy & app settings", Icons.Rounded.Settings, onSettings)))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = colors.surface,
        title = { Text(copy.seeAll, style = DojoProfileType.title, color = colors.inkPrimary) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                groups.forEach { (heading, items) ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(heading, style = DojoProfileType.label, color = colors.inkMuted)
                        items.forEachIndexed { idx, (label, icon, action) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        onDismiss()
                                        action()
                                    }
                                    .padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(icon, contentDescription = null, tint = colors.inkPrimary, modifier = Modifier.size(20.dp))
                                Text(label, style = DojoProfileType.body, color = colors.inkPrimary, modifier = Modifier.weight(1f))
                                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.inkMuted, modifier = Modifier.size(18.dp))
                            }
                            if (idx < items.lastIndex) HorizontalDivider(color = colors.hairline)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(copy.close, color = colors.inkPrimary, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}
