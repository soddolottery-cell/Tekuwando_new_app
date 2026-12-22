package com.example.ui.navigation

import android.net.Uri
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MilitaryTech
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Person
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.core.network.RolePermissions

object AppRoutes {
    const val ROUTE_DASHBOARD = "dashboard"
    const val ROUTE_STUDENTS = "students"
    const val ROUTE_CLASSES = "classes"
    const val ROUTE_REGISTER = "register"
    const val ROUTE_FEES = "fees"
    const val ROUTE_SETTINGS = "settings"
    const val ROUTE_APPLICATIONS = "applications"
    const val ROUTE_PAYMENT_REVIEW = "payment_review"
    const val ROUTE_ADMIN_EXAMS = "admin_exams"
    const val ROUTE_BANK_ACCOUNTS = "bank_accounts"
    const val ROUTE_BULK_IMPORT = "bulk_import"
    const val ROUTE_ATTENDANCE_MGMT = "admin_attendance"
    const val ROUTE_BELT_MGMT = "admin_belts"
    const val ROUTE_STAFF_MGMT = "admin_staff"
    const val ROUTE_SCHEDULE_MGMT = "admin_schedule"
    const val ROUTE_REPORTS_ANALYTICS = "admin_reports"
    const val ROUTE_STUDENT_PROFILE = "student_profile/{studentId}"

    fun studentProfile(studentId: String): String {
        return "student_profile/${Uri.encode(studentId)}"
    }
}

object StudentRoutes {
    const val HOME = "student_home"
    const val TRAINING = "student_training"
    const val PROGRESS = "student_progress"
    const val LEARNING_CENTRE = "student_learning_centre"
    const val PROFILE = "student_profile_me"
    const val BELT = "student_belt_progress"
    const val FEES = "student_fee_status"
    const val PAY = "student_submit_payment"
    const val PAYMENT_HISTORY = "student_payment_history"
    const val ATTENDANCE = "student_attendance"
    const val ONLINE_EXAMS = "student_online_exams"
    const val EXAM_RUNNER = "student_exam_runner"
    const val EXAMS = "student_exams"
    const val ACHIEVEMENTS = "student_achievements"
    const val SCHEDULE = "student_schedule"
    const val ANNOUNCEMENTS = "student_announcements"
    const val NOTIFICATIONS = "student_notifications"
    const val NOTIFICATION_DETAIL = "student_notification_detail"
    const val ACCOUNT = "student_account_settings"
    const val CHANGE_PASSWORD = "student_change_password"
    const val COACH = "student_meet_coach"
}

data class TopLevelDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

val topLevelDestinations = listOf(
    TopLevelDestination(
        route = AppRoutes.ROUTE_DASHBOARD,
        label = "Home",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_dashboard"
    ),
    TopLevelDestination(
        route = AppRoutes.ROUTE_STUDENTS,
        label = "Students",
        selectedIcon = Icons.Filled.Group,
        unselectedIcon = Icons.Outlined.Group,
        testTag = "nav_students"
    ),
    TopLevelDestination(
        route = AppRoutes.ROUTE_CLASSES,
        label = "Classes",
        selectedIcon = Icons.Filled.CalendarMonth,
        unselectedIcon = Icons.Outlined.CalendarMonth,
        testTag = "nav_classes"
    ),
    TopLevelDestination(
        route = AppRoutes.ROUTE_FEES,
        label = "Fees",
        selectedIcon = Icons.Filled.Payments,
        unselectedIcon = Icons.Outlined.Payments,
        testTag = "nav_fees"
    ),
    TopLevelDestination(
        route = AppRoutes.ROUTE_SETTINGS,
        label = "More",
        selectedIcon = Icons.Filled.Menu,
        unselectedIcon = Icons.Outlined.Menu,
        testTag = "nav_settings"
    )
)

fun staffTopLevelDestinations(permissions: RolePermissions): List<TopLevelDestination> {
    if (permissions.role == com.example.core.network.AcademyRole.UNKNOWN ||
        permissions.isStudent ||
        permissions.isParent
    ) {
        return emptyList()
    }
    return topLevelDestinations.filter { dest ->
        when (dest.route) {
            AppRoutes.ROUTE_DASHBOARD -> permissions.canViewDashboard
            AppRoutes.ROUTE_STUDENTS -> permissions.canViewStudents
            AppRoutes.ROUTE_CLASSES -> permissions.canRecordAttendance || permissions.canManageSchedule || permissions.canManageExams || permissions.canManageBelts
            AppRoutes.ROUTE_FEES -> permissions.canReviewPayments || permissions.canManageFeeSettings
            AppRoutes.ROUTE_SETTINGS -> true
            else -> false
        }
    }
}

val studentTopLevelDestinations = listOf(
    TopLevelDestination(
        route = StudentRoutes.HOME,
        label = "Home",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "student_nav_home"
    ),
    TopLevelDestination(
        route = StudentRoutes.PROGRESS,
        label = "Progress",
        selectedIcon = Icons.Filled.MilitaryTech,
        unselectedIcon = Icons.Outlined.MilitaryTech,
        testTag = "student_nav_progress"
    ),
    TopLevelDestination(
        route = StudentRoutes.FEES,
        label = "Payments",
        selectedIcon = Icons.Filled.Payments,
        unselectedIcon = Icons.Outlined.Payments,
        testTag = "student_nav_payments"
    ),
    TopLevelDestination(
        route = StudentRoutes.PROFILE,
        label = "Profile",
        selectedIcon = Icons.Filled.Person,
        unselectedIcon = Icons.Outlined.Person,
        testTag = "student_nav_profile"
    )
)

object ParentRoutes {
    const val OVERVIEW = "parent_overview"
    const val ATTENDANCE = "parent_attendance"
    const val SCHEDULE = "parent_schedule"
    const val PAYMENTS = "parent_payments"
    const val ACCOUNT = "parent_account"
}

val parentTopLevelDestinations = listOf(
    TopLevelDestination(
        route = ParentRoutes.OVERVIEW,
        label = "Home",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "parent_nav_home"
    ),
    TopLevelDestination(
        route = ParentRoutes.ATTENDANCE,
        label = "Attendance",
        selectedIcon = Icons.Filled.FactCheck,
        unselectedIcon = Icons.Outlined.FactCheck,
        testTag = "parent_nav_attendance"
    ),
    TopLevelDestination(
        route = ParentRoutes.SCHEDULE,
        label = "Schedule",
        selectedIcon = Icons.Filled.CalendarMonth,
        unselectedIcon = Icons.Outlined.CalendarMonth,
        testTag = "parent_nav_schedule"
    ),
    TopLevelDestination(
        route = ParentRoutes.PAYMENTS,
        label = "Payments",
        selectedIcon = Icons.Filled.Payments,
        unselectedIcon = Icons.Outlined.Payments,
        testTag = "parent_nav_payments"
    ),
    TopLevelDestination(
        route = ParentRoutes.ACCOUNT,
        label = "Account",
        selectedIcon = Icons.Filled.Person,
        unselectedIcon = Icons.Outlined.Person,
        testTag = "parent_nav_account"
    )
)
