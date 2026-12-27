package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.core.DateUtils
import com.example.data.StudySession
import com.example.data.StudySubject
import com.example.data.StudyTask
import com.example.data.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorPane
import com.example.ui.components.LoadingPane
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatMetricCard
import com.example.ui.components.StudyCard
import com.example.ui.components.StudyHoursTrendChart
import com.example.ui.components.SubjectProgressList
import com.example.ui.components.TaskCompletionDonutChart
import com.example.ui.components.WeeklyProductivityBarChart
import com.example.ui.theme.Blue600
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Indigo500
import com.example.ui.theme.Violet600
import com.example.ui.viewmodel.StudySpaceViewModel

@Composable
fun AnalyticsScreen(
    tasksState: UiState<List<StudyTask>>,
    sessionsState: UiState<List<StudySession>>,
    subjectsState: UiState<List<StudySubject>>,
    onOpenPlanner: () -> Unit
) {
    val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val sessions = (sessionsState as? UiState.Success)?.data.orEmpty()
    val subjects = (subjectsState as? UiState.Success)?.data.orEmpty()

    val today = remember { DateUtils.todayEpochDay() }
    val weeklyPoints = remember(tasks, sessions, today) {
        StudySpaceViewModel.buildWeeklyProductivity(tasks, sessions, today)
    }

    val completedTasks = tasks.count { it.completed }
    val pendingTasks = tasks.size - completedTasks
    val completionPct = if (tasks.isEmpty()) 0 else (completedTasks * 100) / tasks.size
    val totalWeeklyHours = weeklyPoints.sumOf { it.studyHours.toDouble() }
    val totalSubjectHours = subjects.sumOf { it.completedHours }
    val avgDailyHours = totalWeeklyHours / 7.0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (tasksState is UiState.Loading || sessionsState is UiState.Loading) {
            item { LoadingPane("Calculating analytics...") }
        }
        if (tasksState is UiState.Error) {
            item { ErrorPane(tasksState.message) }
        }

        // Top Metric Summary Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatMetricCard(
                        label = "Completion Rate",
                        value = "$completionPct%",
                        icon = Icons.Rounded.CheckCircle,
                        accentColor = Emerald500,
                        subtitle = "$completedTasks / ${tasks.size} tasks",
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricCard(
                        label = "Week Study Hrs",
                        value = DateUtils.formatHours(totalWeeklyHours),
                        icon = Icons.Rounded.Timer,
                        accentColor = Indigo500,
                        subtitle = "Avg ${DateUtils.formatHours(avgDailyHours)}/day",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatMetricCard(
                        label = "Active Subjects",
                        value = "${subjects.size}",
                        icon = Icons.Rounded.MenuBook,
                        accentColor = Violet600,
                        subtitle = "${DateUtils.formatHours(totalSubjectHours)} total logged",
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricCard(
                        label = "Sessions Done",
                        value = "${sessions.count { it.completed }}",
                        icon = Icons.Rounded.TrendingUp,
                        accentColor = Blue600,
                        subtitle = "of ${sessions.size} scheduled",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Completed vs Pending Donut Chart
        item {
            SectionHeader(
                title = "Completed vs Pending",
                subtitle = "Task execution ratio across all categories"
            )
            Spacer(Modifier.height(8.dp))
            StudyCard(modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.padding(18.dp)) {
                    TaskCompletionDonutChart(
                        completedCount = completedTasks,
                        pendingCount = pendingTasks
                    )
                }
            }
        }

        // Weekly Productivity Bar Chart
        item {
            SectionHeader(
                title = "Weekly Productivity",
                subtitle = "Daily completed tasks & study hours"
            )
            Spacer(Modifier.height(8.dp))
            StudyCard(modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.padding(18.dp)) {
                    WeeklyProductivityBarChart(points = weeklyPoints)
                }
            }
        }

        // Study Hours Trend Line/Area Chart
        item {
            SectionHeader(
                title = "Study Hours Trend",
                subtitle = "Smooth momentum curve for this week"
            )
            Spacer(Modifier.height(8.dp))
            StudyCard(modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.padding(18.dp)) {
                    StudyHoursTrendChart(points = weeklyPoints)
                }
            }
        }

        // Subject-wise Progress
        item {
            SectionHeader(
                title = "Subject-wise Progress",
                subtitle = "Weekly target completion per course"
            )
            Spacer(Modifier.height(8.dp))
            if (subjects.isEmpty()) {
                EmptyStateCard(
                    title = "No subjects tracked yet",
                    message = "Add subjects in Study Planner to compare your progress across courses.",
                    icon = Icons.Rounded.BarChart,
                    actionLabel = "Open Study Planner",
                    onActionClick = onOpenPlanner
                )
            } else {
                StudyCard(modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.padding(18.dp)) {
                        SubjectProgressList(subjects = subjects)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(80.dp)) }
    }
}
