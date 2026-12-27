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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.DateUtils
import com.example.data.StudySession
import com.example.data.StudySubject
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorPane
import com.example.ui.components.LoadingPane
import com.example.ui.components.SectionHeader
import com.example.ui.components.StudyCard
import com.example.ui.components.subjectAccentColor
import com.example.ui.theme.Emerald500

@Composable
fun StudyPlannerScreen(
    profileState: UiState<UserProfile?>,
    subjectsState: UiState<List<StudySubject>>,
    sessionsState: UiState<List<StudySession>>,
    onAddSubject: () -> Unit,
    onEditSubject: (StudySubject) -> Unit,
    onLogSubjectHours: (StudySubject, Double) -> Unit,
    onDeleteSubject: (StudySubject) -> Unit,
    onScheduleSession: () -> Unit
) {
    val profile = (profileState as? UiState.Success)?.data
    val dailyGoal = profile?.dailyStudyGoalHours ?: 4.0
    val subjects = (subjectsState as? UiState.Success)?.data.orEmpty()
    val sessions = (sessionsState as? UiState.Success)?.data.orEmpty()

    val today = DateUtils.todayEpochDay()
    val todayCompleted = sessions.filter { it.dateEpochDay == today && it.completed }.sumOf { it.durationHours() }
    val totalTarget = subjects.sumOf { it.targetHoursWeekly }
    val totalLogged = subjects.sumOf { it.completedHours }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Daily & Weekly Summary Card
        item {
            StudyCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Study Goal Overview",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Daily target: ${DateUtils.formatHours(dailyGoal)}  •  Logged today: ${DateUtils.formatHours(todayCompleted)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }

                    val overallFrac = if (totalTarget <= 0.0) 0f
                    else (totalLogged / totalTarget).toFloat().coerceIn(0f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Weekly Subject Progress",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = "${DateUtils.formatHours(totalLogged)} / ${DateUtils.formatHours(totalTarget)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { overallFrac },
                            color = if (overallFrac >= 1f) Emerald500 else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilledTonalButton(
                            onClick = onAddSubject,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("planner_add_subject_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add Subject")
                        }
                        FilledTonalButton(
                            onClick = onScheduleSession,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("planner_schedule_session_button")
                        ) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Plan Session")
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Your Subjects",
                subtitle = "${subjects.size} course${if (subjects.size == 1) "" else "s"} tracked"
            )
        }

        when (subjectsState) {
            is UiState.Loading -> item { LoadingPane("Loading subjects...") }
            is UiState.Error -> item { ErrorPane(subjectsState.message) }
            is UiState.Success -> {
                if (subjects.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "No subjects added yet",
                            message = "Add your semester courses to set weekly study targets and log hours.",
                            icon = Icons.Rounded.MenuBook,
                            actionLabel = "Add First Subject",
                            onActionClick = onAddSubject
                        )
                    }
                } else {
                    items(subjects, key = { it.id }) { subject ->
                        SubjectCard(
                            subject = subject,
                            onLogHalfHour = { onLogSubjectHours(subject, 0.5) },
                            onLogOneHour = { onLogSubjectHours(subject, 1.0) },
                            onEdit = { onEditSubject(subject) },
                            onDelete = { onDeleteSubject(subject) }
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(80.dp)) }
    }
}

@Composable
private fun SubjectCard(
    subject: StudySubject,
    onLogHalfHour: () -> Unit,
    onLogOneHour: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = subjectAccentColor(subject.colorKey)
    val pct = (subject.progressFraction() * 100).toInt()

    StudyCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = subject.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (subject.code.isNotBlank()) {
                        Text(
                            text = subject.code,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit subject", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete subject", tint = MaterialTheme.colorScheme.error)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${DateUtils.formatHours(subject.completedHours)} completed of ${DateUtils.formatHours(subject.targetHoursWeekly)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.Bold
                    )
                }
                LinearProgressIndicator(
                    progress = { subject.progressFraction() },
                    color = accent,
                    trackColor = accent.copy(alpha = 0.14f),
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    onClick = onLogHalfHour,
                    shape = RoundedCornerShape(10.dp),
                    color = accent.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = "+30 min",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
                Surface(
                    onClick = onLogOneHour,
                    shape = RoundedCornerShape(10.dp),
                    color = accent.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = "+1 hour",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}
