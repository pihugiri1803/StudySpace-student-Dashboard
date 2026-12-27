package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.DateUtils
import com.example.data.StudyTask
import com.example.data.TaskCategory
import com.example.data.TaskPriority
import com.example.data.UiState
import com.example.ui.components.CategoryBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorPane
import com.example.ui.components.LoadingPane
import com.example.ui.components.PriorityBadge
import com.example.ui.components.StudyCard

private enum class TaskStatusFilter(val label: String) { ALL("All"), PENDING("Pending"), COMPLETED("Completed") }

@Composable
fun TasksScreen(
    tasksState: UiState<List<StudyTask>>,
    onAddTask: () -> Unit,
    onEditTask: (StudyTask) -> Unit,
    onToggleCompleted: (StudyTask) -> Unit,
    onDeleteTask: (StudyTask) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf(TaskStatusFilter.ALL) }
    var categoryFilter by remember { mutableStateOf<TaskCategory?>(null) }
    var priorityFilter by remember { mutableStateOf<TaskPriority?>(null) }

    val allTasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val filteredTasks = remember(allTasks, searchQuery, statusFilter, categoryFilter, priorityFilter) {
        val q = searchQuery.trim().lowercase()
        allTasks.filter { task ->
            val matchQuery = q.isEmpty() ||
                task.title.lowercase().contains(q) ||
                task.description.lowercase().contains(q) ||
                task.subjectName.lowercase().contains(q)
            val matchStatus = when (statusFilter) {
                TaskStatusFilter.ALL -> true
                TaskStatusFilter.PENDING -> !task.completed
                TaskStatusFilter.COMPLETED -> task.completed
            }
            val matchCategory = categoryFilter == null || task.resolvedCategory() == categoryFilter
            val matchPriority = priorityFilter == null || task.resolvedPriority() == priorityFilter
            matchQuery && matchStatus && matchCategory && matchPriority
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Search Input
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search tasks, subjects, or notes...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tasks_search_input")
            )
        }

        // Status & Category Filters
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    TaskStatusFilter.entries.forEach { sf ->
                        FilterChip(
                            selected = statusFilter == sf,
                            onClick = { statusFilter = sf },
                            label = { Text(sf.label) }
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    TaskPriority.entries.forEach { pr ->
                        FilterChip(
                            selected = priorityFilter == pr,
                            onClick = { priorityFilter = if (priorityFilter == pr) null else pr },
                            label = { Text(pr.label) }
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    FilterChip(
                        selected = categoryFilter == null,
                        onClick = { categoryFilter = null },
                        label = { Text("All Categories") }
                    )
                    TaskCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = categoryFilter == cat,
                            onClick = { categoryFilter = if (categoryFilter == cat) null else cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
            }
        }

        // Count summary
        item {
            Text(
                text = "${filteredTasks.size} task${if (filteredTasks.size == 1) "" else "s"} shown",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        when (tasksState) {
            is UiState.Loading -> item { LoadingPane("Loading tasks...") }
            is UiState.Error -> item { ErrorPane(tasksState.message) }
            is UiState.Success -> {
                if (filteredTasks.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = if (allTasks.isEmpty()) "No tasks yet" else "No matching tasks",
                            message = if (allTasks.isEmpty()) {
                                "Stay on top of assignments, projects, and exams by adding your first task."
                            } else {
                                "Try adjusting your search or filter chips."
                            },
                            useTasksIllustration = allTasks.isEmpty(),
                            icon = if (allTasks.isNotEmpty()) Icons.Rounded.Search else null,
                            actionLabel = if (allTasks.isEmpty()) "Create Task" else null,
                            onActionClick = if (allTasks.isEmpty()) onAddTask else null
                        )
                    }
                } else {
                    items(filteredTasks, key = { it.id }) { task ->
                        TaskItemCard(
                            task = task,
                            onToggleCompleted = { onToggleCompleted(task) },
                            onEdit = { onEditTask(task) },
                            onDelete = { onDeleteTask(task) }
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(80.dp)) }
    }
}

@Composable
private fun TaskItemCard(
    task: StudyTask,
    onToggleCompleted: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val today = DateUtils.todayEpochDay()
    val overdue = !task.completed && task.dueDateEpochDay < today

    StudyCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Checkbox(
                checked = task.completed,
                onCheckedChange = { onToggleCompleted() },
                modifier = Modifier.testTag("task_checkbox_${task.id}")
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (task.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (task.description.isNotBlank()) {
                    Text(
                        text = task.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(2.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PriorityBadge(task.resolvedPriority())
                    CategoryBadge(task.resolvedCategory())
                    if (task.subjectName.isNotBlank()) {
                        Text(
                            text = task.subjectName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                val timeSuffix = task.dueTimeMinutes?.let { " • ${DateUtils.formatMinutesOfDay(it)}" }.orEmpty()
                Text(
                    text = "${DateUtils.formatRelativeDue(task.dueDateEpochDay)}$timeSuffix",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column {
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit task",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete task",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
