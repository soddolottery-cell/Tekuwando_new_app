package com.example.ui.screens.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.network.RolePermissions
import com.example.ui.screens.student.DojoProfileType
import com.example.ui.screens.student.rememberDojoProfileColors

enum class ClassesHubTab(val label: String, val testTag: String) {
    ATTENDANCE("Attendance", "classes_tab_attendance"),
    TIMETABLE("Timetable", "classes_tab_timetable"),
    EXAMS("Exams", "classes_tab_exams"),
    BELTS("Belts", "classes_tab_belts")
}

/**
 * Top-level "Classes" tab hub hosting Attendance (first), Timetable, Exams, and Belt ranks
 * behind a clean Material 3 segmented control tailored to role permissions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminClassesHubScreen(
    permissions: RolePermissions,
    attendanceContent: @Composable () -> Unit,
    timetableContent: @Composable () -> Unit,
    examsContent: @Composable () -> Unit,
    beltsContent: @Composable () -> Unit
) {
    val colors = rememberDojoProfileColors()
    val tabs = buildList {
        if (permissions.canRecordAttendance) add(ClassesHubTab.ATTENDANCE)
        if (permissions.canManageSchedule || permissions.canRecordAttendance) add(ClassesHubTab.TIMETABLE)
        if (permissions.canManageExams) add(ClassesHubTab.EXAMS)
        if (permissions.canManageBelts) add(ClassesHubTab.BELTS)
    }
    var selectedTabName by rememberSaveable { mutableStateOf(tabs.firstOrNull()?.name ?: ClassesHubTab.ATTENDANCE.name) }
    val selectedTab = tabs.firstOrNull { it.name == selectedTabName } ?: tabs.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("admin_classes_hub")
    ) {
        if (tabs.size > 1) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.background)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Classes",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = colors.inkPrimary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    SingleChoiceSegmentedButtonRow {
                        tabs.forEachIndexed { idx, tab ->
                            val isSelected = selectedTab == tab
                            SegmentedButton(
                                selected = isSelected,
                                onClick = { selectedTabName = tab.name },
                                shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                                colors = SegmentedButtonDefaults.colors(
                                    activeContainerColor = colors.inkPrimary,
                                    activeContentColor = colors.buttonInk,
                                    inactiveContainerColor = Color.Transparent,
                                    inactiveContentColor = colors.inkPrimary,
                                    activeBorderColor = colors.inkPrimary,
                                    inactiveBorderColor = colors.hairline
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag(tab.testTag)
                            ) {
                                Text(
                                    text = tab.label,
                                    style = DojoProfileType.label.copy(fontSize = 13.sp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = colors.hairline)
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (selectedTab) {
                ClassesHubTab.ATTENDANCE -> attendanceContent()
                ClassesHubTab.TIMETABLE -> timetableContent()
                ClassesHubTab.EXAMS -> examsContent()
                ClassesHubTab.BELTS -> beltsContent()
                null -> Unit
            }
        }
    }
}
