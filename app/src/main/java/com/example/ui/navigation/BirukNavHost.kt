package com.example.ui.navigation

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.AppContainer
import com.example.core.network.AcademyRole
import com.example.core.network.AdminSession
import com.example.ui.components.AcademyLogoBadge
import com.example.ui.screens.admin.applications.AdminApplicationsScreen
import com.example.ui.screens.admin.applications.AdminApplicationsViewModel
import com.example.ui.screens.admin.banks.AdminBankAccountsScreen
import com.example.ui.screens.admin.banks.AdminBankAccountsViewModel
import com.example.ui.screens.admin.exams.AdminExamsScreen
import com.example.ui.screens.admin.exams.AdminExamsViewModel
import com.example.ui.screens.admin.operations.AdminAttendanceScreen
import com.example.ui.screens.admin.operations.AdminAttendanceViewModel
import com.example.ui.screens.admin.operations.AdminBeltManagementScreen
import com.example.ui.screens.admin.operations.AdminBeltManagementViewModel
import com.example.ui.screens.admin.operations.AdminReportsAnalyticsScreen
import com.example.ui.screens.admin.operations.AdminReportsAnalyticsViewModel
import com.example.ui.screens.admin.operations.AdminScheduleManagementScreen
import com.example.ui.screens.admin.operations.AdminScheduleManagementViewModel
import com.example.ui.screens.admin.operations.AdminStaffManagementScreen
import com.example.ui.screens.admin.operations.AdminStaffManagementViewModel
import com.example.ui.screens.admin.payments.AdminPaymentReviewScreen
import com.example.ui.screens.admin.payments.AdminPaymentReviewViewModel
import com.example.ui.screens.dashboard.AdminClassesHubScreen
import com.example.ui.screens.dashboard.AdminDashboardCopy
import com.example.ui.screens.dashboard.DashboardScreen
import com.example.ui.screens.dashboard.DashboardViewModel
import com.example.ui.screens.fees.FeeSettingsScreen
import com.example.ui.screens.fees.FeeSettingsViewModel
import com.example.ui.screens.parent.ParentAccountScreen
import com.example.ui.screens.parent.ParentAttendanceScreen
import com.example.ui.screens.parent.ParentOverviewScreen
import com.example.ui.screens.parent.ParentPaymentsScreen
import com.example.ui.screens.parent.ParentPortalViewModel
import com.example.ui.screens.parent.ParentScheduleScreen
import com.example.ui.screens.profile.StudentProfileScreen
import com.example.ui.screens.profile.StudentProfileViewModel
import com.example.ui.screens.register.BulkImportStudentsScreen
import com.example.ui.screens.register.BulkImportViewModel
import com.example.ui.screens.register.RegisterStudentScreen
import com.example.ui.screens.register.RegisterStudentViewModel
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.screens.settings.SettingsViewModel
import com.example.core.i18n.LocalAcademyText
import com.example.ui.screens.student.LiveAnnouncementHeaderBanner
import com.example.ui.screens.student.StudentAccountSettingsScreen
import com.example.ui.screens.student.StudentAchievementsScreen
import com.example.ui.screens.student.StudentAnnouncementsScreen
// Student attendance page intentionally hidden for simplified navigation
import com.example.ui.screens.student.StudentBeltProgressScreen
import com.example.ui.screens.student.StudentChangePasswordScreen
import com.example.ui.screens.student.StudentDashboardScreen
import com.example.ui.screens.student.StudentExamResultsScreen
import com.example.ui.screens.student.StudentExamRunnerScreen
import com.example.ui.screens.student.StudentExamViewModel
import com.example.ui.screens.student.StudentFeeStatusScreen
import com.example.ui.screens.student.StudentLearningCentreScreen
import com.example.ui.screens.student.StudentNotificationDetailScreen
import com.example.ui.screens.student.StudentNotificationsScreen
import com.example.ui.screens.student.StudentOnlineExamsListScreen
import com.example.ui.screens.student.StudentPaymentHistoryScreen
import com.example.ui.screens.student.StudentPortalViewModel
import com.example.ui.screens.student.StudentProfileViewScreen
import com.example.ui.screens.student.StudentProgressHubScreen
import com.example.ui.screens.student.StudentScheduleScreen
import com.example.ui.screens.student.StudentTrainingHubScreen
import com.example.ui.screens.student.SubmitPaymentEvidenceScreen
import com.example.ui.screens.students.StudentStatusFilter
import com.example.ui.screens.students.StudentsScreen
import com.example.ui.screens.students.StudentsViewModel
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.PureWhite

@Composable
fun AuthenticatedShell(
    appContainer: AppContainer,
    session: AdminSession
) {
    val role = session.resolvedRole()
    val scope = rememberCoroutineScope()
    when {
        role == AcademyRole.UNKNOWN || !session.isAccountActiveAndVerified() -> {
            val restrictionMessage = if (!session.isAccountActiveStatus()) {
                "Your account status (${session.accountStatus.ifBlank { "inactive" }}) does not permit access. Contact Academy Administration."
            } else {
                "Access denied: your account role or identity could not be verified."
            }
            RestrictedAccessScreen(
                title = "Access Restricted",
                message = restrictionMessage,
                primaryActionLabel = "Sign Out",
                onPrimaryAction = {
                    scope.launch { appContainer.sessionManager.logout() }
                }
            )
        }
        role == AcademyRole.STUDENT -> {
            StudentPortalShell(appContainer = appContainer, session = session)
        }
        role == AcademyRole.PARENT -> {
            ParentPortalShell(appContainer = appContainer, session = session)
        }
        else -> {
            StaffPortalShell(appContainer = appContainer, session = session)
        }
    }
}

@Composable
private fun RestrictedAccessScreen(
    title: String,
    message: String,
    primaryActionLabel: String,
    onPrimaryAction: () -> Unit,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null
) {
    val colors = AcademyTheme.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.pageBackground)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(24.dp)
            .testTag("restricted_access_screen"),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
            border = BorderStroke(1.dp, colors.errorFg.copy(alpha = 0.35f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.errorBg,
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Access denied",
                            tint = colors.errorFg,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onPrimaryAction,
                    colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = GoldBright),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("restricted_access_primary_button")
                ) {
                    Icon(
                        imageVector = if (secondaryActionLabel == null) Icons.AutoMirrored.Filled.Logout else Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(primaryActionLabel, fontWeight = FontWeight.Bold)
                }
                if (!secondaryActionLabel.isNullOrBlank() && onSecondaryAction != null) {
                    OutlinedButton(
                        onClick = onSecondaryAction,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("restricted_access_secondary_button")
                    ) {
                        Text(secondaryActionLabel, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleGuard(
    allowed: Boolean,
    deniedMessage: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit
) {
    if (allowed) {
        content()
    } else {
        BackHandler(onBack = onBack)
        RestrictedAccessScreen(
            title = "Permission Required",
            message = deniedMessage,
            primaryActionLabel = "Go Back",
            onPrimaryAction = onBack
        )
    }
}

@Composable
internal fun StaffPortalShell(
    appContainer: AppContainer,
    session: AdminSession,
    navController: NavHostController = rememberNavController()
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val permissions = session.permissions()
    val language = com.example.core.i18n.LocalAcademyLanguage.current
    val dashCopy = remember(language) { AdminDashboardCopy.of(language) }
    var pendingAppsBadge by rememberSaveable { mutableIntStateOf(0) }
    var pendingPaymentsBadge by rememberSaveable { mutableIntStateOf(0) }
    var dashboardScrollTopNonce by rememberSaveable { mutableIntStateOf(0) }

    val visibleDestinations = staffTopLevelDestinations(permissions).map { dest ->
        val label = when (dest.route) {
            AppRoutes.ROUTE_DASHBOARD -> dashCopy.navHome
            AppRoutes.ROUTE_STUDENTS -> dashCopy.navStudents
            AppRoutes.ROUTE_CLASSES -> dashCopy.navClasses
            AppRoutes.ROUTE_FEES -> dashCopy.navFees
            AppRoutes.ROUTE_SETTINGS -> dashCopy.navMore
            else -> dest.label
        }
        dest.copy(label = label)
    }
    val tabBadges = buildMap {
        if (permissions.canReviewApplications && pendingAppsBadge > 0) {
            put(AppRoutes.ROUTE_STUDENTS, pendingAppsBadge)
        }
        if (permissions.canReviewPayments && pendingPaymentsBadge > 0) {
            put(AppRoutes.ROUTE_FEES, pendingPaymentsBadge)
        }
    }
    val showTopLevelNav = visibleDestinations.any { it.route == currentRoute }
    val ethiopianEnabled by appContainer.sessionManager.ethiopianCalendarEnabled.collectAsStateWithLifecycle()

    fun navigateTopLevel(route: String) {
        if (route == currentRoute && route == AppRoutes.ROUTE_DASHBOARD) {
            dashboardScrollTopNonce += 1
            return
        }
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    AdaptiveShellScaffold(
        destinations = visibleDestinations,
        currentRoute = currentRoute,
        showTopLevelNav = showTopLevelNav,
        badges = tabBadges,
        useWarmDojoChrome = true,
        onNavigateTopLevel = ::navigateTopLevel
    ) {
        BirukStaffNavHost(
            navController = navController,
            appContainer = appContainer,
            session = session,
            ethiopianEnabled = ethiopianEnabled,
            dashboardScrollTopNonce = dashboardScrollTopNonce,
            onBadgeCountsChanged = { apps, pays ->
                pendingAppsBadge = apps
                pendingPaymentsBadge = pays
            },
            onNavigateTopLevel = ::navigateTopLevel
        )
    }
}

@Composable
internal fun StudentPortalShell(
    appContainer: AppContainer,
    session: AdminSession
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showTopLevelNav = studentTopLevelDestinations.any { it.route == currentRoute }
    val studentVm: StudentPortalViewModel = viewModel(
        key = "student_portal_${session.studentId}_${session.token.hashCode()}",
        factory = StudentPortalViewModel.Factory(
            repository = appContainer.repository,
            sessionManager = appContainer.sessionManager,
            permissions = session.permissions()
        )
    )
    val examVm: StudentExamViewModel = viewModel(
        key = "student_exams_${session.studentId}_${session.token.hashCode()}",
        factory = StudentExamViewModel.Factory(
            repository = appContainer.repository,
            examDraftStorage = appContainer.examDraftStorage,
            studentId = session.studentId.ifBlank { session.email },
            permissions = session.permissions(),
            onExamSubmitted = { studentVm.loadPortal(isRefresh = true) }
        )
    )
    val studentState by studentVm.uiState.collectAsStateWithLifecycle()
    val ethiopianEnabled by appContainer.sessionManager.ethiopianCalendarEnabled.collectAsStateWithLifecycle()
    var progressScrollTopNonce by remember { mutableIntStateOf(0) }
    var paymentsScrollTopNonce by remember { mutableIntStateOf(0) }
    val unreadNotifs = studentState.unreadNotificationCount()
    val activeBanner = studentState.activeHeaderAnnouncement()
    val currentStudentBelt = studentState.portalData?.student?.belt.orEmpty()
    val currentStudentGroup = studentState.portalData?.student?.trainingGroup.orEmpty()

    LaunchedEffect(currentStudentBelt, currentStudentGroup) {
        if (currentStudentBelt.isNotBlank() || currentStudentGroup.isNotBlank()) {
            examVm.updateStudentContext(belt = currentStudentBelt, group = currentStudentGroup)
        }
    }

    LaunchedEffect(activeBanner?.id) {
        if (activeBanner != null) {
            while (true) {
                kotlinx.coroutines.delay(1000L)
                val now = System.currentTimeMillis()
                studentVm.updateClock(now)
                if (now >= activeBanner.expiresAtMs) break
            }
        }
    }

    fun navigateTopLevel(route: String) {
        if (route == currentRoute) {
            when (route) {
                StudentRoutes.PROGRESS -> progressScrollTopNonce += 1
                StudentRoutes.FEES -> paymentsScrollTopNonce += 1
            }
            return
        }
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val text = LocalAcademyText.current
    val localizedStudentDestinations = studentTopLevelDestinations.map { dest ->
        val label = when (dest.route) {
            StudentRoutes.HOME -> text.navHome
            StudentRoutes.TRAINING -> text.navTraining
            StudentRoutes.PROGRESS -> text.navProgress
            StudentRoutes.FEES -> text.navPayments
            StudentRoutes.PROFILE -> text.navProfile
            else -> dest.label
        }
        dest.copy(label = label)
    }

    val restrictedReason = studentState.accountRestrictedMessage
    if (!restrictedReason.isNullOrBlank()) {
        RestrictedAccessScreen(
            title = "Student Account Restricted",
            message = restrictedReason,
            primaryActionLabel = "Sign Out",
            onPrimaryAction = { studentVm.logout() },
            secondaryActionLabel = "Retry Verification",
            onSecondaryAction = { studentVm.loadPortal(isRefresh = true) }
        )
        return
    }

    val studentBillingState = studentState.currentBillingState()
    val hasOpenExam = studentState.onlineExams.any { exam ->
        val effective = exam.effectiveStatus(studentState.clockMillis)
        exam.isBeltMatch(currentStudentBelt.ifBlank { "White Belt" }) &&
            (effective == com.example.core.network.OnlineExamStatus.AVAILABLE ||
                effective == com.example.core.network.OnlineExamStatus.IN_PROGRESS)
    }
    val studentBadges = buildMap {
        if (studentBillingState.status == com.example.core.network.BillingCycleStatus.UNPAID) {
            put(StudentRoutes.FEES, -1) // Clean dot badge for actionable due fee
        }
        if (hasOpenExam) {
            put(StudentRoutes.PROGRESS, -1) // Clean dot badge for open exam
        }
    }
    val studentBeltAccent = com.example.ui.screens.student.resolveDojoBeltAccent(
        belt = currentStudentBelt.ifBlank { "White Belt" },
        isDark = AcademyTheme.colors.isDark
    )

    AdaptiveShellScaffold(
        destinations = localizedStudentDestinations,
        currentRoute = currentRoute,
        showTopLevelNav = showTopLevelNav,
        badges = studentBadges,
        useWarmDojoChrome = true,
        dojoAccentColor = studentBeltAccent.accentText,
        onNavigateTopLevel = ::navigateTopLevel
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            AnimatedVisibility(
                visible = activeBanner != null,
                enter = expandVertically(tween(220, easing = FastOutSlowInEasing)) + fadeIn(tween(220)),
                exit = shrinkVertically(tween(180, easing = FastOutSlowInEasing)) + fadeOut(tween(180))
            ) {
                activeBanner?.let { banner ->
                    LiveAnnouncementHeaderBanner(
                        banner = banner,
                        onOpen = {
                            val notif = banner.sourceNotification
                            if (notif != null) {
                                studentVm.selectNotification(notif)
                                navController.navigate(StudentRoutes.NOTIFICATION_DETAIL) {
                                    launchSingleTop = true
                                }
                            } else {
                                navController.navigate(StudentRoutes.ANNOUNCEMENTS) {
                                    launchSingleTop = true
                                }
                            }
                        },
                        onDismiss = { studentVm.dismissHeaderAnnouncement(banner.id) }
                    )
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                NavHost(
                    navController = navController,
                    startDestination = StudentRoutes.HOME,
                    enterTransition = {
                        fadeIn(tween(230, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(tween(230, easing = FastOutSlowInEasing)) { it / 22 }
                    },
                    exitTransition = {
                        fadeOut(tween(170, easing = FastOutSlowInEasing)) +
                            slideOutHorizontally(tween(170, easing = FastOutSlowInEasing)) { -it / 28 }
                    },
                    popEnterTransition = {
                        fadeIn(tween(230, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(tween(230, easing = FastOutSlowInEasing)) { -it / 22 }
                    },
                    popExitTransition = {
                        fadeOut(tween(170, easing = FastOutSlowInEasing)) +
                            slideOutHorizontally(tween(170, easing = FastOutSlowInEasing)) { it / 22 }
                    }
                ) {
            composable(StudentRoutes.HOME) {
                StudentDashboardScreen(
                    viewModel = studentVm,
                    fallbackName = session.displayName,
                    fallbackStudentId = session.studentId,
                    onOpenProfile = { navigateTopLevel(StudentRoutes.PROFILE) },
                    onOpenBeltProgress = { navigateTopLevel(StudentRoutes.PROGRESS) },
                    onOpenFeeStatus = { navigateTopLevel(StudentRoutes.FEES) },
                    onOpenSubmitPayment = { navController.navigate(StudentRoutes.PAY) },
                    onOpenPaymentHistory = { navController.navigate(StudentRoutes.PAYMENT_HISTORY) },
                    onOpenAttendance = { },
                    onOpenOnlineExams = { navController.navigate(StudentRoutes.ONLINE_EXAMS) },
                    onOpenExams = { navController.navigate(StudentRoutes.EXAMS) },
                    onOpenSchedule = { navController.navigate(StudentRoutes.SCHEDULE) },
                    onOpenAnnouncements = { navController.navigate(StudentRoutes.ANNOUNCEMENTS) },
                    onOpenNotifications = {
                        navController.navigate(StudentRoutes.NOTIFICATIONS) {
                            launchSingleTop = true
                        }
                    },
                    onOpenAccountSettings = { navController.navigate(StudentRoutes.ACCOUNT) },
                    onOpenChangePassword = { navController.navigate(StudentRoutes.CHANGE_PASSWORD) },
                    onOpenAchievements = { navController.navigate(StudentRoutes.ACHIEVEMENTS) },
                    onOpenLearningCentre = { navController.navigate(StudentRoutes.LEARNING_CENTRE) },
                    onOpenCoach = { navController.navigate(StudentRoutes.COACH) }
                )
            }
            composable(StudentRoutes.TRAINING) {
                StudentTrainingHubScreen(
                    viewModel = studentVm,
                    onOpenAttendance = { },
                    onOpenSchedule = { navController.navigate(StudentRoutes.SCHEDULE) },
                    onOpenLearningCentre = { navController.navigate(StudentRoutes.LEARNING_CENTRE) }
                )
            }
            composable(StudentRoutes.PROGRESS) {
                StudentProgressHubScreen(
                    viewModel = studentVm,
                    examViewModel = examVm,
                    onOpenBeltProgress = { navController.navigate(StudentRoutes.BELT) },
                    onOpenOnlineExams = { navController.navigate(StudentRoutes.ONLINE_EXAMS) },
                    onOpenExamResults = { navController.navigate(StudentRoutes.EXAMS) },
                    onOpenAchievements = { navController.navigate(StudentRoutes.ACHIEVEMENTS) },
                    useEthiopianCalendar = ethiopianEnabled,
                    scrollToTopNonce = progressScrollTopNonce
                )
            }
            composable(StudentRoutes.LEARNING_CENTRE) {
                StudentLearningCentreScreen(
                    viewModel = studentVm,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(StudentRoutes.FEES) {
                StudentFeeStatusScreen(
                    viewModel = studentVm,
                    onNavigateToSubmitPayment = { navController.navigate(StudentRoutes.PAY) },
                    onNavigateToPaymentHistory = { navController.navigate(StudentRoutes.PAYMENT_HISTORY) },
                    useEthiopianCalendar = ethiopianEnabled,
                    scrollToTopNonce = paymentsScrollTopNonce
                )
            }
            composable(StudentRoutes.PAY) {
                SubmitPaymentEvidenceScreen(
                    viewModel = studentVm,
                    onBack = { navController.popBackStack() },
                    onNavigateToHistory = {
                        navController.navigate(StudentRoutes.PAYMENT_HISTORY) {
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable(StudentRoutes.PAYMENT_HISTORY) {
                StudentPaymentHistoryScreen(
                    viewModel = studentVm,
                    onBack = { navController.popBackStack() },
                    onSubmitPayment = { navController.navigate(StudentRoutes.PAY) }
                )
            }
            composable(StudentRoutes.ONLINE_EXAMS) {
                StudentOnlineExamsListScreen(
                    viewModel = examVm,
                    onBack = { navController.popBackStack() },
                    onOpenExamRunner = { navController.navigate(StudentRoutes.EXAM_RUNNER) },
                    onOpenResults = { navController.navigate(StudentRoutes.EXAMS) }
                )
            }
            composable(StudentRoutes.EXAM_RUNNER) {
                StudentExamRunnerScreen(
                    viewModel = examVm,
                    onExitToExams = { navController.popBackStack() },
                    onOpenResults = {
                        navController.popBackStack()
                        navController.navigate(StudentRoutes.EXAMS)
                    }
                )
            }
            composable(StudentRoutes.ACCOUNT) {
                StudentAccountSettingsScreen(
                    viewModel = studentVm,
                    session = session,
                    onOpenChangePassword = { navController.navigate(StudentRoutes.CHANGE_PASSWORD) },
                    onOpenProfile = { navigateTopLevel(StudentRoutes.PROFILE) },
                    onOpenBeltProgress = { navController.navigate(StudentRoutes.BELT) },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(StudentRoutes.PROFILE) {
                StudentProfileViewScreen(
                    viewModel = studentVm,
                    onBack = null,
                    onOpenPaymentHistory = { navController.navigate(StudentRoutes.PAYMENT_HISTORY) },
                    onOpenExamResults = { navController.navigate(StudentRoutes.EXAMS) },
                    onOpenBeltProgress = { navController.navigate(StudentRoutes.BELT) },
                    onOpenAttendance = null,
                    onOpenAchievements = { navController.navigate(StudentRoutes.ACHIEVEMENTS) },
                    onOpenAccountSettings = { navController.navigate(StudentRoutes.ACCOUNT) },
                    onOpenChangePassword = { navController.navigate(StudentRoutes.CHANGE_PASSWORD) }
                )
            }
            composable(StudentRoutes.BELT) {
                StudentBeltProgressScreen(
                    viewModel = studentVm,
                    onBack = { navController.popBackStack() },
                    onOpenExams = { navController.navigate(StudentRoutes.EXAMS) },
                    onOpenAchievements = { navController.navigate(StudentRoutes.ACHIEVEMENTS) },
                    useEthiopianCalendar = ethiopianEnabled
                )
            }
            composable(StudentRoutes.EXAMS) {
                StudentExamResultsScreen(
                    viewModel = studentVm,
                    onBack = { navController.popBackStack() },
                    onOpenOnlineExams = { navController.navigate(StudentRoutes.ONLINE_EXAMS) }
                )
            }
            composable(StudentRoutes.ACHIEVEMENTS) {
                StudentAchievementsScreen(
                    viewModel = studentVm,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(StudentRoutes.COACH) {
                com.example.ui.screens.student.MeetYourCoachScreen(
                    onBack = { navController.popBackStack() }
                )
            }
            composable(StudentRoutes.SCHEDULE) {
                StudentScheduleScreen(
                    viewModel = studentVm,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(StudentRoutes.ANNOUNCEMENTS) {
                StudentAnnouncementsScreen(
                    viewModel = studentVm,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(StudentRoutes.NOTIFICATIONS) {
                StudentNotificationsScreen(
                    viewModel = studentVm,
                    onBack = { navController.popBackStack() },
                    onOpenDetail = { navController.navigate(StudentRoutes.NOTIFICATION_DETAIL) }
                )
            }
            composable(StudentRoutes.NOTIFICATION_DETAIL) {
                StudentNotificationDetailScreen(
                    viewModel = studentVm,
                    onBack = { navController.popBackStack() },
                    onOpenRelatedFeature = { category ->
                        when (category) {
                            com.example.core.network.NotificationCategory.PAYMENT ->
                                navController.navigate(StudentRoutes.PAYMENT_HISTORY)
                            com.example.core.network.NotificationCategory.EXAM_NOTICE ->
                                navController.navigate(StudentRoutes.ONLINE_EXAMS)
                            com.example.core.network.NotificationCategory.EXAM_RESULT ->
                                navController.navigate(StudentRoutes.EXAMS)
                            com.example.core.network.NotificationCategory.TRAINING_SCHEDULE ->
                                navController.navigate(StudentRoutes.SCHEDULE)
                            else -> Unit
                        }
                    }
                )
            }
            composable(StudentRoutes.CHANGE_PASSWORD) {
                StudentChangePasswordScreen(
                    onBack = { navController.popBackStack() },
                    repository = appContainer.repository,
                    defaultStudentId = session.studentId.ifBlank { session.email },
                    defaultPhone = studentState.portalData?.student?.phone.orEmpty()
                )
            }
        }
            }
        }
    }
}

@Composable
internal fun ParentPortalShell(
    appContainer: AppContainer,
    session: AdminSession,
    navController: NavHostController = rememberNavController()
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showTopLevelNav = parentTopLevelDestinations.any { it.route == currentRoute }
    val parentVm: ParentPortalViewModel = viewModel(
        key = "parent_portal_${session.email}_${session.token.hashCode()}",
        factory = ParentPortalViewModel.Factory(
            repository = appContainer.repository,
            sessionManager = appContainer.sessionManager,
            permissions = session.permissions()
        )
    )
    val text = LocalAcademyText.current
    val localizedDestinations = parentTopLevelDestinations.map { dest ->
        val label = when (dest.route) {
            ParentRoutes.OVERVIEW -> text.navHome
            ParentRoutes.ATTENDANCE -> text.navAttendance
            ParentRoutes.SCHEDULE -> text.trainingSchedule.substringBefore(" ")
            ParentRoutes.PAYMENTS -> text.navPayments
            ParentRoutes.ACCOUNT -> text.navSettings
            else -> dest.label
        }
        dest.copy(label = label)
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    AdaptiveShellScaffold(
        destinations = localizedDestinations,
        currentRoute = currentRoute,
        showTopLevelNav = showTopLevelNav,
        onNavigateTopLevel = ::navigateTopLevel
    ) {
        NavHost(
            navController = navController,
            startDestination = ParentRoutes.OVERVIEW,
            enterTransition = {
                fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                    slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 22 }
            },
            exitTransition = {
                fadeOut(tween(160, easing = FastOutSlowInEasing)) +
                    slideOutHorizontally(tween(160, easing = FastOutSlowInEasing)) { -it / 28 }
            },
            popEnterTransition = {
                fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                    slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { -it / 22 }
            },
            popExitTransition = {
                fadeOut(tween(160, easing = FastOutSlowInEasing)) +
                    slideOutHorizontally(tween(160, easing = FastOutSlowInEasing)) { it / 22 }
            }
        ) {
            composable(ParentRoutes.OVERVIEW) {
                ParentOverviewScreen(
                    viewModel = parentVm,
                    session = session,
                    onOpenAttendance = { navigateTopLevel(ParentRoutes.ATTENDANCE) },
                    onOpenSchedule = { navigateTopLevel(ParentRoutes.SCHEDULE) },
                    onOpenPayments = { navigateTopLevel(ParentRoutes.PAYMENTS) }
                )
            }
            composable(ParentRoutes.ATTENDANCE) {
                ParentAttendanceScreen(viewModel = parentVm, session = session)
            }
            composable(ParentRoutes.SCHEDULE) {
                ParentScheduleScreen(viewModel = parentVm, session = session)
            }
            composable(ParentRoutes.PAYMENTS) {
                ParentPaymentsScreen(viewModel = parentVm, session = session)
            }
            composable(ParentRoutes.ACCOUNT) {
                ParentAccountScreen(viewModel = parentVm, session = session)
            }
        }
    }
}

@Composable
internal fun AdaptiveShellScaffold(
    destinations: List<TopLevelDestination>,
    currentRoute: String?,
    showTopLevelNav: Boolean,
    badges: Map<String, Int> = emptyMap(),
    useWarmDojoChrome: Boolean = false,
    dojoAccentColor: Color? = null,
    onNavigateTopLevel: (String) -> Unit,
    content: @Composable () -> Unit
) {
    val isDark = AcademyTheme.colors.isDark
    val barBg = when {
        useWarmDojoChrome && isDark -> com.example.ui.theme.MidnightPalette.Dark.surface1
        useWarmDojoChrome -> Color(0xFFF3EFE6)
        else -> com.example.ui.theme.MidnightPalette.Dark.surface1
    }
    val canvasBg = when {
        useWarmDojoChrome && isDark -> com.example.ui.theme.MidnightPalette.Dark.ink
        useWarmDojoChrome -> Color(0xFFFAF7F2)
        else -> com.example.ui.theme.MidnightPalette.Dark.ink
    }
    val borderCol = when {
        useWarmDojoChrome && isDark -> com.example.ui.theme.MidnightPalette.Dark.hairline
        useWarmDojoChrome -> Color(0xFFE6E0D6)
        else -> com.example.ui.theme.MidnightPalette.Dark.hairline
    }
    val selectedFg = when {
        useWarmDojoChrome && isDark -> com.example.ui.theme.MidnightPalette.Dark.onGold
        useWarmDojoChrome && dojoAccentColor != null -> dojoAccentColor
        useWarmDojoChrome -> Color(0xFF0F172A)
        else -> com.example.ui.theme.MidnightPalette.Dark.onGold
    }
    val indicatorCol = when {
        useWarmDojoChrome && isDark -> com.example.ui.theme.MidnightPalette.Dark.gold
        useWarmDojoChrome -> (dojoAccentColor ?: Color(0xFF0F172A)).copy(alpha = 0.14f)
        else -> com.example.ui.theme.MidnightPalette.Dark.gold
    }
    val unselectedFg = when {
        useWarmDojoChrome && isDark -> com.example.ui.theme.MidnightPalette.Dark.textSecondary
        useWarmDojoChrome -> Color(0xFF64748B)
        else -> com.example.ui.theme.MidnightPalette.Dark.textSecondary
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasBg)
    ) {
        val useNavigationRail = maxWidth >= 600.dp

        if (useNavigationRail) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                if (showTopLevelNav) {
                    Surface(
                        color = barBg,
                        contentColor = selectedFg,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        NavigationRail(
                            containerColor = barBg,
                            contentColor = selectedFg,
                            header = {
                                Spacer(Modifier.height(6.dp))
                                AcademyLogoBadge(size = 36.dp)
                                Spacer(Modifier.height(8.dp))
                            },
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .testTag("adaptive_navigation_rail")
                        ) {
                            destinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                val badgeCount = badges[dest.route] ?: 0
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { onNavigateTopLevel(dest.route) },
                                    icon = {
                                        DestinationIcon(
                                            selected = selected,
                                            dest = dest,
                                            badgeCount = badgeCount,
                                            tint = if (selected) selectedFg else unselectedFg,
                                            badgeColor = if (useWarmDojoChrome) Color(0xFFB45309) else GoldBright
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = dest.label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = selectedFg,
                                        selectedTextColor = if (isDark) com.example.ui.theme.MidnightPalette.Dark.gold else selectedFg,
                                        indicatorColor = indicatorCol,
                                        unselectedIconColor = unselectedFg,
                                        unselectedTextColor = unselectedFg
                                    ),
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                    VerticalDivider(
                        thickness = 1.dp,
                        color = borderCol
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(if (useWarmDojoChrome) canvasBg else AcademyTheme.colors.pageBackground)
                ) {
                    content()
                }
            }
        } else {
            Scaffold(
                containerColor = canvasBg,
                contentWindowInsets = WindowInsets.statusBars,
                bottomBar = {
                    AnimatedVisibility(
                        visible = showTopLevelNav,
                        enter = expandVertically(tween(180, easing = FastOutSlowInEasing)) + fadeIn(tween(160)),
                        exit = shrinkVertically(tween(150, easing = FastOutSlowInEasing)) + fadeOut(tween(140))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(barBg)
                                .testTag("adaptive_bottom_bar")
                        ) {
                            HorizontalDivider(
                                thickness = 0.75.dp,
                                color = borderCol
                            )
                            NavigationBar(
                                containerColor = barBg,
                                contentColor = selectedFg,
                                tonalElevation = 0.dp,
                                windowInsets = WindowInsets.navigationBars,
                                modifier = Modifier.heightIn(min = 80.dp)
                            ) {
                                destinations.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    val badgeCount = badges[dest.route] ?: 0
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { onNavigateTopLevel(dest.route) },
                                        alwaysShowLabel = true,
                                        icon = {
                                            DestinationIcon(
                                                selected = selected,
                                                dest = dest,
                                                badgeCount = badgeCount,
                                                tint = if (selected) selectedFg else unselectedFg,
                                                badgeColor = if (useWarmDojoChrome) Color(0xFFDC2626) else GoldBright
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = dest.label,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 11.5.sp,
                                                    lineHeight = 14.sp,
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = selectedFg,
                                            selectedTextColor = if (isDark) com.example.ui.theme.MidnightPalette.Dark.gold else selectedFg,
                                            indicatorColor = indicatorCol,
                                            unselectedIconColor = unselectedFg,
                                            unselectedTextColor = unselectedFg
                                        ),
                                        modifier = Modifier.testTag(dest.testTag)
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                        .let { mod ->
                            if (!showTopLevelNav) mod.windowInsetsPadding(WindowInsets.navigationBars) else mod
                        }
                        .background(if (useWarmDojoChrome) canvasBg else AcademyTheme.colors.pageBackground)
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun DestinationIcon(
    selected: Boolean,
    dest: TopLevelDestination,
    badgeCount: Int,
    tint: Color = if (selected) GoldBright else PureWhite.copy(alpha = 0.68f),
    badgeColor: Color = GoldBright
) {
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.06f else 1f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "nav_icon_scale_${dest.route}"
    )
    val iconModifier = Modifier
        .size(22.dp)
        .graphicsLayer {
            scaleX = iconScale
            scaleY = iconScale
        }
    val icon = if (selected) dest.selectedIcon else dest.unselectedIcon
    when {
        badgeCount == -1 -> {
            BadgedBox(
                badge = {
                    Badge(
                        containerColor = badgeColor,
                        modifier = Modifier.size(8.dp)
                    )
                }
            ) {
                Icon(imageVector = icon, contentDescription = dest.label, tint = tint, modifier = iconModifier)
            }
        }
        badgeCount > 0 -> {
            BadgedBox(
                badge = {
                    Badge(containerColor = badgeColor, contentColor = PureWhite) {
                        Text(badgeCount.coerceAtMost(99).toString())
                    }
                }
            ) {
                Icon(imageVector = icon, contentDescription = dest.label, tint = tint, modifier = iconModifier)
            }
        }
        else -> {
            Icon(imageVector = icon, contentDescription = dest.label, tint = tint, modifier = iconModifier)
        }
    }
}

@Composable
private fun BirukStaffNavHost(
    navController: NavHostController,
    appContainer: AppContainer,
    session: AdminSession,
    ethiopianEnabled: Boolean,
    dashboardScrollTopNonce: Int = 0,
    onBadgeCountsChanged: (Int, Int) -> Unit = { _, _ -> },
    onNavigateTopLevel: (String) -> Unit
) {
    val permissions = session.permissions()
    val scope = rememberCoroutineScope()
    var pendingDirectoryFilterName by rememberSaveable { mutableStateOf<String?>(null) }
    var filterRequestNonce by rememberSaveable { mutableIntStateOf(0) }

    fun navigateToDirectory(filter: StudentStatusFilter) {
        if (!permissions.canViewStudents) return
        pendingDirectoryFilterName = filter.name
        filterRequestNonce += 1
        onNavigateTopLevel(AppRoutes.ROUTE_STUDENTS)
    }

    fun guardStaffReturn() {
        if (!navController.popBackStack()) {
            if (permissions.canViewDashboard) {
                onNavigateTopLevel(AppRoutes.ROUTE_DASHBOARD)
            } else {
                scope.launch { appContainer.sessionManager.logout() }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = if (permissions.canViewDashboard) AppRoutes.ROUTE_DASHBOARD else AppRoutes.ROUTE_STUDENTS,
        enterTransition = {
            fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 22 }
        },
        exitTransition = {
            fadeOut(tween(160, easing = FastOutSlowInEasing)) +
                slideOutHorizontally(tween(160, easing = FastOutSlowInEasing)) { -it / 28 }
        },
        popEnterTransition = {
            fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { -it / 22 }
        },
        popExitTransition = {
            fadeOut(tween(160, easing = FastOutSlowInEasing)) +
                slideOutHorizontally(tween(160, easing = FastOutSlowInEasing)) { it / 22 }
        }
    ) {
        composable(AppRoutes.ROUTE_DASHBOARD) {
            RoleGuard(
                allowed = permissions.canViewDashboard,
                deniedMessage = "Dashboard access requires an authorized staff role.",
                onBack = { scope.launch { appContainer.sessionManager.logout() } }
            ) {
                val vm: DashboardViewModel = viewModel(
                    key = "dashboard_${permissions.role.apiLabel}",
                    factory = DashboardViewModel.Factory(appContainer.repository, permissions)
                )
                DashboardScreen(
                    viewModel = vm,
                    adminName = session.displayName,
                    showEthiopianCalendar = ethiopianEnabled,
                    scrollToTopNonce = dashboardScrollTopNonce,
                    onBadgeCountsChanged = onBadgeCountsChanged,
                    onNavigateToStudents = { navigateToDirectory(StudentStatusFilter.ALL) },
                    onNavigateToActiveStudents = { navigateToDirectory(StudentStatusFilter.ACTIVE) },
                    onNavigateToInactiveStudents = { navigateToDirectory(StudentStatusFilter.INACTIVE) },
                    onNavigateToRegister = {
                        if (permissions.canRegisterStudents) navController.navigate(AppRoutes.ROUTE_REGISTER)
                    },
                    onNavigateToFees = {
                        if (permissions.canReviewPayments || permissions.canManageFeeSettings) {
                            onNavigateTopLevel(AppRoutes.ROUTE_FEES)
                        }
                    },
                    onNavigateToSettings = { onNavigateTopLevel(AppRoutes.ROUTE_SETTINGS) },
                    onNavigateToClasses = { onNavigateTopLevel(AppRoutes.ROUTE_CLASSES) },
                    onNavigateToApplications = {
                        if (permissions.canReviewApplications) navController.navigate(AppRoutes.ROUTE_APPLICATIONS)
                    },
                    onNavigateToPaymentReview = {
                        if (permissions.canReviewPayments) navController.navigate(AppRoutes.ROUTE_PAYMENT_REVIEW)
                    },
                    onNavigateToAdminExams = {
                        if (permissions.canManageExams) navController.navigate(AppRoutes.ROUTE_ADMIN_EXAMS)
                    },
                    onNavigateToAttendanceMgmt = {
                        if (permissions.canRecordAttendance) navController.navigate(AppRoutes.ROUTE_ATTENDANCE_MGMT)
                    },
                    onNavigateToBeltMgmt = {
                        if (permissions.canManageBelts) navController.navigate(AppRoutes.ROUTE_BELT_MGMT)
                    },
                    onNavigateToStaffMgmt = {
                        if (permissions.canManageStaff) navController.navigate(AppRoutes.ROUTE_STAFF_MGMT)
                    },
                    onNavigateToScheduleMgmt = {
                        if (permissions.canManageSchedule || permissions.canRecordAttendance) {
                            navController.navigate(AppRoutes.ROUTE_SCHEDULE_MGMT)
                        }
                    },
                    onNavigateToReports = {
                        if (permissions.canViewReports) navController.navigate(AppRoutes.ROUTE_REPORTS_ANALYTICS)
                    },
                    onNavigateToBankAccounts = {
                        if (permissions.canManageFeeSettings) navController.navigate(AppRoutes.ROUTE_BANK_ACCOUNTS)
                    },
                    onNavigateToBulkImport = {
                        if (permissions.canRegisterStudents) navController.navigate(AppRoutes.ROUTE_BULK_IMPORT)
                    },
                    onOpenStudentProfile = { id ->
                        if (id.isNotBlank() && permissions.canViewStudents) {
                            navController.navigate(AppRoutes.studentProfile(id))
                        }
                    }
                )
            }
        }

        composable(AppRoutes.ROUTE_STUDENTS) {
            RoleGuard(
                allowed = permissions.canViewStudents,
                deniedMessage = "Access denied. Your role cannot view the student directory.",
                onBack = ::guardStaffReturn
            ) {
                val initialFilter = pendingDirectoryFilterName
                    ?.let { runCatching { StudentStatusFilter.valueOf(it) }.getOrNull() }
                    ?: StudentStatusFilter.ALL
                val vm: StudentsViewModel = viewModel(
                    key = "students_${permissions.role.apiLabel}",
                    factory = StudentsViewModel.Factory(
                        repository = appContainer.repository,
                        permissions = permissions,
                        initialFilter = initialFilter
                    )
                )
                LaunchedEffect(filterRequestNonce) {
                    val requested = pendingDirectoryFilterName
                        ?.let { runCatching { StudentStatusFilter.valueOf(it) }.getOrNull() }
                    if (filterRequestNonce > 0 && requested != null) {
                        vm.onStatusFilterChange(requested)
                        pendingDirectoryFilterName = null
                    }
                }
                StudentsScreen(
                    viewModel = vm,
                    onOpenStudentProfile = { id ->
                        if (id.isNotBlank()) {
                            navController.navigate(AppRoutes.studentProfile(id))
                        }
                    },
                    onRegisterStudent = {
                        if (permissions.canRegisterStudents) navController.navigate(AppRoutes.ROUTE_REGISTER)
                    }
                )
            }
        }

        composable(AppRoutes.ROUTE_CLASSES) {
            RoleGuard(
                allowed = permissions.canRecordAttendance || permissions.canManageSchedule || permissions.canManageExams || permissions.canManageBelts,
                deniedMessage = "Access denied. Classes hub requires coaching or admin access.",
                onBack = ::guardStaffReturn
            ) {
                AdminClassesHubScreen(
                    permissions = permissions,
                    attendanceContent = {
                        val vm: AdminAttendanceViewModel = viewModel(
                            key = "hub_attendance_${permissions.role.apiLabel}",
                            factory = AdminAttendanceViewModel.Factory(appContainer.repository, permissions)
                        )
                        AdminAttendanceScreen(viewModel = vm, onBack = ::guardStaffReturn)
                    },
                    timetableContent = {
                        val vm: AdminScheduleManagementViewModel = viewModel(
                            key = "hub_schedule_${permissions.role.apiLabel}",
                            factory = AdminScheduleManagementViewModel.Factory(appContainer.repository, permissions)
                        )
                        AdminScheduleManagementScreen(viewModel = vm, onBack = ::guardStaffReturn)
                    },
                    examsContent = {
                        val vm: AdminExamsViewModel = viewModel(
                            key = "hub_exams_${permissions.role.apiLabel}",
                            factory = AdminExamsViewModel.Factory(appContainer.repository, permissions)
                        )
                        AdminExamsScreen(viewModel = vm, onBack = ::guardStaffReturn)
                    },
                    beltsContent = {
                        val vm: AdminBeltManagementViewModel = viewModel(
                            key = "hub_belts_${permissions.role.apiLabel}",
                            factory = AdminBeltManagementViewModel.Factory(appContainer.repository, permissions)
                        )
                        AdminBeltManagementScreen(
                            viewModel = vm,
                            onBack = ::guardStaffReturn,
                            onOpenStudentProfile = { id ->
                                if (id.isNotBlank()) navController.navigate(AppRoutes.studentProfile(id))
                            }
                        )
                    }
                )
            }
        }

        composable(AppRoutes.ROUTE_REGISTER) {
            RoleGuard(
                allowed = permissions.canRegisterStudents,
                deniedMessage = "Access denied. Only Admin or Registration Officer can register students.",
                onBack = ::guardStaffReturn
            ) {
                val vm: RegisterStudentViewModel = viewModel(
                    key = "register_${permissions.role.apiLabel}",
                    factory = RegisterStudentViewModel.Factory(appContainer.repository, permissions)
                )
                RegisterStudentScreen(
                    viewModel = vm,
                    onStudentRegisteredNavigateProfile = { id ->
                        navController.navigate(AppRoutes.studentProfile(id))
                    },
                    onOpenBulkImport = { navController.navigate(AppRoutes.ROUTE_BULK_IMPORT) }
                )
            }
        }

        composable(AppRoutes.ROUTE_FEES) {
            RoleGuard(
                allowed = permissions.canViewFeeSettings,
                deniedMessage = "Access denied. Your role cannot view academy fee settings.",
                onBack = ::guardStaffReturn
            ) {
                val vm: FeeSettingsViewModel = viewModel(
                    key = "fees_${permissions.role.apiLabel}",
                    factory = FeeSettingsViewModel.Factory(appContainer.repository, permissions)
                )
                FeeSettingsScreen(viewModel = vm)
            }
        }

        composable(AppRoutes.ROUTE_SETTINGS) {
            RoleGuard(
                allowed = permissions.role != AcademyRole.UNKNOWN && !permissions.isStudent && !permissions.isParent,
                deniedMessage = "Access denied. Staff account required.",
                onBack = { scope.launch { appContainer.sessionManager.logout() } }
            ) {
                val vm: SettingsViewModel = viewModel(
                    factory = SettingsViewModel.Factory(appContainer.repository, appContainer.sessionManager)
                )
                SettingsScreen(
                    viewModel = vm,
                    session = session,
                    onOpenApplications = {
                        if (permissions.canReviewApplications) navController.navigate(AppRoutes.ROUTE_APPLICATIONS)
                    },
                    onOpenPaymentReview = {
                        if (permissions.canReviewPayments) navController.navigate(AppRoutes.ROUTE_PAYMENT_REVIEW)
                    },
                    onOpenFeeSettings = {
                        if (permissions.canViewFeeSettings) onNavigateTopLevel(AppRoutes.ROUTE_FEES)
                    },
                    onOpenAdminExams = {
                        if (permissions.canManageExams) navController.navigate(AppRoutes.ROUTE_ADMIN_EXAMS)
                    },
                    onOpenBankAccounts = {
                        if (permissions.canManageFeeSettings) navController.navigate(AppRoutes.ROUTE_BANK_ACCOUNTS)
                    },
                    onOpenBulkImport = {
                        if (permissions.canRegisterStudents) navController.navigate(AppRoutes.ROUTE_BULK_IMPORT)
                    },
                    onOpenAttendanceMgmt = {
                        if (permissions.canRecordAttendance) navController.navigate(AppRoutes.ROUTE_ATTENDANCE_MGMT)
                    },
                    onOpenBeltMgmt = {
                        if (permissions.canManageBelts) navController.navigate(AppRoutes.ROUTE_BELT_MGMT)
                    },
                    onOpenStaffMgmt = {
                        if (permissions.canManageStaff) navController.navigate(AppRoutes.ROUTE_STAFF_MGMT)
                    },
                    onOpenScheduleMgmt = {
                        if (permissions.canManageSchedule || permissions.canRecordAttendance) {
                            navController.navigate(AppRoutes.ROUTE_SCHEDULE_MGMT)
                        }
                    },
                    onOpenReports = {
                        if (permissions.canViewReports) navController.navigate(AppRoutes.ROUTE_REPORTS_ANALYTICS)
                    }
                )
            }
        }

        composable(AppRoutes.ROUTE_APPLICATIONS) {
            RoleGuard(
                allowed = permissions.canReviewApplications,
                deniedMessage = "Access denied. Only Admin accounts can review student applications.",
                onBack = ::guardStaffReturn
            ) {
                val vm: AdminApplicationsViewModel = viewModel(
                    key = "applications_${permissions.role.apiLabel}",
                    factory = AdminApplicationsViewModel.Factory(appContainer.repository, permissions)
                )
                AdminApplicationsScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable(AppRoutes.ROUTE_PAYMENT_REVIEW) {
            RoleGuard(
                allowed = permissions.canReviewPayments,
                deniedMessage = "Access denied. Only Admin or Accountant accounts can verify payment submissions.",
                onBack = ::guardStaffReturn
            ) {
                val vm: AdminPaymentReviewViewModel = viewModel(
                    key = "payment_review_${permissions.role.apiLabel}",
                    factory = AdminPaymentReviewViewModel.Factory(appContainer.repository, permissions)
                )
                AdminPaymentReviewScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable(AppRoutes.ROUTE_ADMIN_EXAMS) {
            RoleGuard(
                allowed = permissions.canManageExams,
                deniedMessage = "Access denied. Only Admin or Master accounts can manage exams and broadcasts.",
                onBack = ::guardStaffReturn
            ) {
                val vm: AdminExamsViewModel = viewModel(
                    key = "admin_exams_${permissions.role.apiLabel}",
                    factory = AdminExamsViewModel.Factory(appContainer.repository, permissions)
                )
                AdminExamsScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable(AppRoutes.ROUTE_BANK_ACCOUNTS) {
            RoleGuard(
                allowed = permissions.canManageFeeSettings,
                deniedMessage = "Access denied. Only Admin or Accountant accounts can manage academy bank accounts.",
                onBack = ::guardStaffReturn
            ) {
                val vm: AdminBankAccountsViewModel = viewModel(
                    key = "bank_accounts_${permissions.role.apiLabel}",
                    factory = AdminBankAccountsViewModel.Factory(appContainer.repository, permissions)
                )
                AdminBankAccountsScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable(AppRoutes.ROUTE_BULK_IMPORT) {
            RoleGuard(
                allowed = permissions.canRegisterStudents,
                deniedMessage = "Access denied. Only Admin or Registration Officer accounts can bulk import students.",
                onBack = ::guardStaffReturn
            ) {
                val vm: BulkImportViewModel = viewModel(
                    key = "bulk_import_${permissions.role.apiLabel}",
                    factory = BulkImportViewModel.Factory(appContainer.repository, permissions)
                )
                BulkImportStudentsScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onOpenStudentProfile = { id ->
                        if (id.isNotBlank()) {
                            navController.navigate(AppRoutes.studentProfile(id))
                        }
                    }
                )
            }
        }

        composable(AppRoutes.ROUTE_ATTENDANCE_MGMT) {
            RoleGuard(
                allowed = permissions.canRecordAttendance,
                deniedMessage = "Access denied. Only Admin, Master, or Coach accounts can manage class attendance.",
                onBack = ::guardStaffReturn
            ) {
                val vm: AdminAttendanceViewModel = viewModel(
                    key = "attendance_mgmt_${permissions.role.apiLabel}",
                    factory = AdminAttendanceViewModel.Factory(appContainer.repository, permissions)
                )
                AdminAttendanceScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable(AppRoutes.ROUTE_BELT_MGMT) {
            RoleGuard(
                allowed = permissions.canManageBelts,
                deniedMessage = "Access denied. Only Admin or Master Head Coach can manage belt progressions.",
                onBack = ::guardStaffReturn
            ) {
                val vm: AdminBeltManagementViewModel = viewModel(
                    key = "belt_mgmt_${permissions.role.apiLabel}",
                    factory = AdminBeltManagementViewModel.Factory(appContainer.repository, permissions)
                )
                AdminBeltManagementScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onOpenStudentProfile = { id ->
                        if (id.isNotBlank()) {
                            navController.navigate(AppRoutes.studentProfile(id))
                        }
                    }
                )
            }
        }

        composable(AppRoutes.ROUTE_STAFF_MGMT) {
            RoleGuard(
                allowed = permissions.canManageStaff,
                deniedMessage = "Access denied. Only Admin accounts can manage staff and coaches.",
                onBack = ::guardStaffReturn
            ) {
                val vm: AdminStaffManagementViewModel = viewModel(
                    key = "staff_mgmt_${permissions.role.apiLabel}",
                    factory = AdminStaffManagementViewModel.Factory(appContainer.repository, permissions)
                )
                AdminStaffManagementScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable(AppRoutes.ROUTE_SCHEDULE_MGMT) {
            RoleGuard(
                allowed = permissions.canManageSchedule || permissions.canRecordAttendance,
                deniedMessage = "Access denied. Only Admin, Master, or Coach accounts can view the training timetable.",
                onBack = ::guardStaffReturn
            ) {
                val vm: AdminScheduleManagementViewModel = viewModel(
                    key = "schedule_mgmt_${permissions.role.apiLabel}",
                    factory = AdminScheduleManagementViewModel.Factory(appContainer.repository, permissions)
                )
                AdminScheduleManagementScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable(AppRoutes.ROUTE_REPORTS_ANALYTICS) {
            RoleGuard(
                allowed = permissions.canViewReports,
                deniedMessage = "Access denied. Only Admin, Master, or Accountant accounts can view reports.",
                onBack = ::guardStaffReturn
            ) {
                val vm: AdminReportsAnalyticsViewModel = viewModel(
                    key = "reports_mgmt_${permissions.role.apiLabel}",
                    factory = AdminReportsAnalyticsViewModel.Factory(appContainer.repository, permissions)
                )
                AdminReportsAnalyticsScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable(
            route = AppRoutes.ROUTE_STUDENT_PROFILE,
            arguments = listOf(navArgument("studentId") { type = NavType.StringType })
        ) { entry ->
            RoleGuard(
                allowed = permissions.canViewStudents,
                deniedMessage = "Access denied. Your role cannot view student directory profiles.",
                onBack = ::guardStaffReturn
            ) {
                val encodedId = entry.arguments?.getString("studentId").orEmpty()
                val studentId = Uri.decode(encodedId)
                val vm: StudentProfileViewModel = viewModel(
                    key = "profile_${studentId}_${permissions.role.apiLabel}",
                    factory = StudentProfileViewModel.Factory(studentId, appContainer.repository, permissions)
                )
                StudentProfileScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
