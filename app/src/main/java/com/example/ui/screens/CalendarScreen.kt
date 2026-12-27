package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.DateUtils
import com.example.data.StudySession
import com.example.data.StudySubject
import com.example.data.StudyTask
import com.example.data.UiState
import com.example.ui.components.CategoryBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorPane
import com.example.ui.components.LoadingPane
import com.example.ui.components.PriorityBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StudyCard
import com.example.ui.components.subjectAccentColor

@Composable
fun CalendarScreen(
    sessionsState: UiState<List<StudySession>>,
    tasksState: UiState<List<StudyTask>>,
    subjects: List<StudySubject>,
    onAddSession: (selectedEpochDay: Int) -> Unit,
    onEditSession: (StudySession) -> Unit,
    onToggleSession: (StudySession, StudySubject?) -> Unit,
    onDeleteSession: (StudySession) -> Unit,
    onToggleTask: (StudyTask) -> Unit
) {
    val today = remember { DateUtils.todayEpochDay() }
    var selectedDay by remember { mutableIntStateOf(today) }
    var weekMonday by remember { mutableIntStateOf(DateUtils.mondayOfWeek(today)) }

    val weekDays = remember(weekMonday) { (0..6).map { weekMonday + it } }
    val allSessions = (sessionsState as? UiState.Success)?.data.orEmpty()
    val allTasks = (tasksState as? UiState.Success)?.data.orEmpty()

    val daySessions = remember(allSessions, selectedDay) {
        allSessions.filter { it.dateEpochDay == selectedDay }.sortedBy { it.startMinutes }
    }
    val dayTasks = remember(allTasks, selectedDay) {
        allTasks.filter { it.dueDateEpochDay == selectedDay }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Week Navigation Header + Mon–Sun Strip
        item {
            StudyCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = DateUtils.formatMonthYear(weekMonday),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = DateUtils.formatWeekRange(weekMonday),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    weekMonday -= 7
                                    selectedDay = weekMonday
                                }
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous week")
                            }
                            IconButton(
                                onClick = {
                                    weekMonday = DateUtils.mondayOfWeek(today)
                                    selectedDay = today
                                }
                            ) {
                                Icon(Icons.Rounded.Today, contentDescription = "Jump to today")
                            }
                            IconButton(
                                onClick = {
                                    weekMonday += 7
                                    selectedDay = weekMonday
                                }
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next week")
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        weekDays.forEach { day ->
                            val isSelected = day == selectedDay
                            val isToday = day == today
                            val hasEvents = allSessions.any { it.dateEpochDay == day } ||
                                allTasks.any { it.dueDateEpochDay == day }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = when {
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    isToday -> MaterialTheme.colorScheme.primaryContainer
                                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = if (isToday && !isSelected) {
                                    BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                } else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { selectedDay = day }
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = DateUtils.formatDayLabel(day).take(3),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = when {
                                            isSelected -> Color.White.copy(alpha = 0.85f)
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                    Text(
                                        text = DateUtils.formatDayNumber(day),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            isSelected -> Color.White
                                            isToday -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    !hasEvents -> Color.Transparent
                                                    isSelected -> Color.White
                                                    else -> MaterialTheme.colorScheme.secondary
                                                }
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Selected Day Heading
        item {
            SectionHeader(
                title = DateUtils.formatFullDate(selectedDay),
                subtitle = "${daySessions.size} session${if (daySessions.size == 1) "" else "s"} • ${dayTasks.size} task${if (dayTasks.size == 1) "" else "s"} due",
                actionLabel = "+ Session",
                onActionClick = { onAddSession(selectedDay) }
            )
        }

        if (sessionsState is UiState.Loading) {
            item { LoadingPane("Loading schedule...") }
        } else if (sessionsState is UiState.Error) {
            item { ErrorPane(sessionsState.message) }
        }

        // Study Sessions for Selected Day
        if (daySessions.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No study sessions on this day",
                    message = "Block focused time for a subject to build steady weekly momentum.",
                    icon = Icons.Rounded.CalendarMonth,
                    actionLabel = "Add Study Session",
                    onActionClick = { onAddSession(selectedDay) }
                )
            }
        } else {
            items(daySessions, key = { it.id }) { session ->
                val matchedSubject = subjects.firstOrNull {
                    it.id == session.subjectId || it.name.equals(session.subjectName, ignoreCase = true)
                }
                val accent = matchedSubject?.let { subjectAccentColor(it.colorKey) }
                    ?: MaterialTheme.colorScheme.primary

                StudyCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(5.dp)
                                .height(58.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(accent)
                        )
                        Checkbox(
                            checked = session.completed,
                            onCheckedChange = { onToggleSession(session, matchedSubject) }
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = session.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textDecoration = if (session.completed) TextDecoration.LineThrough else TextDecoration.None,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = session.subjectName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent
                                )
                                Icon(
                                    Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "${DateUtils.formatMinutesOfDay(session.startMinutes)} • ${DateUtils.formatHours(session.durationHours())}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (session.sessionNotes.isNotBlank()) {
                                Text(
                                    text = session.sessionNotes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(onClick = { onEditSession(session) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit session", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onDeleteSession(session) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete session", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        // Tasks Due on Selected Day
        if (dayTasks.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Tasks Due",
                    subtitle = "Deadlines scheduled for ${DateUtils.formatShortDate(selectedDay)}"
                )
            }
            items(dayTasks, key = { "cal_task_${it.id}" }) { task ->
                StudyCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = task.completed,
                            onCheckedChange = { onToggleTask(task) }
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.titleSmall,
                                textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PriorityBadge(task.resolvedPriority())
                                CategoryBadge(task.resolvedCategory())
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(80.dp)) }
    }
}
