package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.DateUtils
import com.example.data.StudySession
import com.example.data.StudyTask
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.CategoryBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorPane
import com.example.ui.components.LoadingPane
import com.example.ui.components.PriorityBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatMetricCard
import com.example.ui.components.StudyCard
import com.example.ui.components.WeeklyProductivityBarChart
import com.example.ui.theme.Amber500
import com.example.ui.theme.Blue600
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Indigo500
import com.example.ui.theme.Violet600
import com.example.ui.viewmodel.StudySpaceViewModel
import kotlinx.coroutines.delay

@Composable
fun DashboardScreen(
    displayNameFallback: String,
    profileState: UiState<UserProfile?>,
    tasksState: UiState<List<StudyTask>>,
    sessionsState: UiState<List<StudySession>>,
    onQuickAddTask: () -> Unit,
    onToggleTask: (StudyTask) -> Unit,
    onOpenTasks: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenAiAssistant: () -> Unit
) {
    var clockText by remember { mutableStateOf(DateUtils.formatCurrentClock()) }
    LaunchedEffect(Unit) {
        while (true) {
            clockText = DateUtils.formatCurrentClock()
            delay(30_000L)
        }
    }

    val profile = (profileState as? UiState.Success)?.data
    val studentName = (profile?.displayName?.takeIf { it.isNotBlank() } ?: displayNameFallback)
        .substringBefore(" ")
    val dailyGoalHours = profile?.dailyStudyGoalHours ?: 4.0

    val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val sessions = (sessionsState as? UiState.Success)?.data.orEmpty()

    val today = DateUtils.todayEpochDay()
    val totalTasks = tasks.size
    val completedTasks = tasks.count { it.completed }
    val pendingTasks = totalTasks - completedTasks
    val todayStudyHours = sessions
        .filter { it.dateEpochDay == today && it.completed }
        .sumOf { it.durationHours() }
    val goalProgress = if (dailyGoalHours <= 0.0) 0f
    else (todayStudyHours / dailyGoalHours).toFloat().coerceIn(0f, 1f)

    val upcomingDeadlines = remember(tasks) {
        tasks.filter { !it.completed }.sortedBy { it.dueDateEpochDay }.take(5)
    }
    val weeklyPoints = remember(tasks, sessions, today) {
        StudySpaceViewModel.buildWeeklyProductivity(tasks, sessions, today)
    }

    val previewHero = if (LocalInspectionMode.current) painterResource(R.drawable.img_study_hero) else null

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Personalized Welcome Hero Banner
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    AsyncImage(
                        model = R.drawable.img_study_hero,
                        contentDescription = null,
                        placeholder = previewHero,
                        error = previewHero,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xE81E1B4B),
                                        Color(0xCC312E81),
                                        Color(0x884C1D95)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = clockText,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Text(
                            text = "${DateUtils.greetingPrefix()}, $studentName",
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (pendingTasks == 0) {
                                "You're all caught up! Schedule a study session or ask AI for a quiz."
                            } else {
                                "You have $pendingTasks pending task${if (pendingTasks == 1) "" else "s"} and ${DateUtils.formatHours(todayStudyHours)} logged today."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = onQuickAddTask,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = Indigo500
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("dashboard_quick_add_task_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Quick Add Task")
                            }
                            Surface(
                                onClick = onOpenAiAssistant,
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.18f),
                                modifier = Modifier.testTag("dashboard_ask_ai_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Ask AI",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (tasksState is UiState.Error) {
            item { ErrorPane(tasksState.message) }
        } else if (tasksState is UiState.Loading) {
            item { LoadingPane("Loading your dashboard...") }
        }

        // KPI Grid (2x2)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatMetricCard(
                        label = "Total Tasks",
                        value = "$totalTasks",
                        icon = Icons.Rounded.TaskAlt,
                        accentColor = Indigo500,
                        subtitle = if (totalTasks > 0) "${(completedTasks * 100 / totalTasks)}% done" else "Add your first task",
                        onClick = onOpenTasks,
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricCard(
                        label = "Completed",
                        value = "$completedTasks",
                        icon = Icons.Rounded.CheckCircle,
                        accentColor = Emerald500,
                        subtitle = "Great momentum",
                        onClick = onOpenTasks,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatMetricCard(
                        label = "Pending",
                        value = "$pendingTasks",
                        icon = Icons.Rounded.PendingActions,
                        accentColor = Amber500,
                        subtitle = "Due soon",
                        onClick = onOpenTasks,
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricCard(
                        label = "Today's Study",
                        value = DateUtils.formatHours(todayStudyHours),
                        icon = Icons.Rounded.Timer,
                        accentColor = Violet600,
                        subtitle = "Goal ${DateUtils.formatHours(dailyGoalHours)}",
                        onClick = onOpenCalendar,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Today's Study Goal Progress Card
        item {
            StudyCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Today's Study Goal",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${DateUtils.formatHours(todayStudyHours)} of ${DateUtils.formatHours(dailyGoalHours)} completed",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "${(goalProgress * 100).toInt()}%",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    LinearProgressIndicator(
                        progress = { goalProgress },
                        color = if (goalProgress >= 1f) Emerald500 else Indigo500,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    val todaySessions = sessions.filter { it.dateEpochDay == today }
                    if (todaySessions.isNotEmpty()) {
                        Text(
                            text = "${todaySessions.size} study session${if (todaySessions.size == 1) "" else "s"} scheduled today",
                            style = MaterialTheme.typography.bodySmall,
                            color = Blue600
                        )
                    } else {
                        Text(
                            text = "No study sessions scheduled today — tap Calendar to block focus time.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Weekly Productivity Chart
        item {
            SectionHeader(
                title = "Weekly Productivity",
                subtitle = "Completed tasks & study hours (Mon–Sun)"
            )
            Spacer(Modifier.height(8.dp))
            StudyCard(modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.padding(18.dp)) {
                    WeeklyProductivityBarChart(points = weeklyPoints)
                }
            }
        }

        // Upcoming Deadlines
        item {
            SectionHeader(
                title = "Upcoming Deadlines",
                subtitle = "Next tasks requiring your focus",
                actionLabel = "View all",
                onActionClick = onOpenTasks
            )
        }

        if (upcomingDeadlines.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No upcoming deadlines",
                    message = "Add your next assignment, exam prep, or project milestone to stay ahead.",
                    useTasksIllustration = true,
                    actionLabel = "Add Task",
                    onActionClick = onQuickAddTask
                )
            }
        } else {
            items(upcomingDeadlines, key = { it.id }) { task ->
                StudyCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = task.completed,
                            onCheckedChange = { onToggleTask(task) }
                        )
                        Spacer(Modifier.width(4.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PriorityBadge(task.resolvedPriority())
                                CategoryBadge(task.resolvedCategory())
                                Icon(
                                    Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = DateUtils.formatRelativeDue(task.dueDateEpochDay),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (task.dueDateEpochDay < today) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(80.dp)) }
    }
}
