package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.DateUtils
import com.example.data.StudyNote
import com.example.data.StudySession
import com.example.data.StudySubject
import com.example.data.SubjectColor

@Composable
fun SubjectEditorDialog(
    initialSubject: StudySubject? = null,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        code: String,
        color: SubjectColor,
        targetHoursWeekly: Double,
        completedHours: Double
    ) -> Unit
) {
    var name by remember { mutableStateOf(initialSubject?.name.orEmpty()) }
    var code by remember { mutableStateOf(initialSubject?.code.orEmpty()) }
    var color by remember { mutableStateOf(initialSubject?.resolvedColor() ?: SubjectColor.INDIGO) }
    var targetText by remember { mutableStateOf((initialSubject?.targetHoursWeekly ?: 5.0).toString()) }
    var completedText by remember { mutableStateOf((initialSubject?.completedHours ?: 0.0).toString()) }
    var nameError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialSubject == null) "Add Subject" else "Edit Subject",
                style = MaterialTheme.typography.headlineMedium
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it.take(80)
                        nameError = null
                    },
                    label = { Text("Subject name *") },
                    placeholder = { Text("e.g., Data Structures") },
                    isError = nameError != null,
                    supportingText = nameError?.let { err -> { Text(err) } },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("subject_name_input")
                )

                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.take(24) },
                    label = { Text("Course code (optional)") },
                    placeholder = { Text("e.g., CS201") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = targetText,
                        onValueChange = { targetText = it.take(6) },
                        label = { Text("Weekly target (h)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    if (initialSubject != null) {
                        OutlinedTextField(
                            value = completedText,
                            onValueChange = { completedText = it.take(6) },
                            label = { Text("Completed (h)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text(
                    text = "Color tag",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    SubjectColor.entries.forEach { option ->
                        val selected = option == color
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(option.hex))
                                .border(
                                    width = if (selected) 3.dp else 0.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { color = option },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = option.label,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) {
                        nameError = "Please enter a subject name"
                        return@Button
                    }
                    val target = (targetText.toDoubleOrNull() ?: 4.0).coerceIn(0.5, 60.0)
                    val completed = (completedText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 500.0)
                    onSave(trimmed, code, color, target, completed)
                },
                modifier = Modifier.testTag("save_subject_button")
            ) {
                Text(if (initialSubject == null) "Add" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudySessionEditorDialog(
    initialSession: StudySession? = null,
    defaultEpochDay: Int = DateUtils.todayEpochDay(),
    subjects: List<StudySubject>,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        subjectId: String,
        subjectName: String,
        dateEpochDay: Int,
        startMinutes: Int,
        durationMinutes: Int,
        sessionNotes: String
    ) -> Unit
) {
    var title by remember { mutableStateOf(initialSession?.title.orEmpty()) }
    var subjectName by remember {
        mutableStateOf(
            initialSession?.subjectName ?: subjects.firstOrNull()?.name.orEmpty()
        )
    }
    var subjectId by remember {
        mutableStateOf(
            initialSession?.subjectId ?: subjects.firstOrNull()?.id.orEmpty()
        )
    }
    var epochDay by remember { mutableIntStateOf(initialSession?.dateEpochDay ?: defaultEpochDay) }
    var startMinutes by remember { mutableIntStateOf(initialSession?.startMinutes ?: 600) }
    var durationMinutes by remember { mutableIntStateOf(initialSession?.durationMinutes ?: 60) }
    var notes by remember { mutableStateOf(initialSession?.sessionNotes.orEmpty()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var titleError by remember { mutableStateOf<String?>(null) }

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = epochDay.toLong() * 86_400_000L)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { epochDay = (it / 86_400_000L).toInt() }
                        showDatePicker = false
                    }
                ) { Text("Select") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = state) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialSession == null) "Schedule Study Session" else "Edit Study Session",
                style = MaterialTheme.typography.headlineMedium
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it.take(120)
                        titleError = null
                    },
                    label = { Text("Session topic *") },
                    placeholder = { Text("e.g., Practice Graph Algorithms") },
                    isError = titleError != null,
                    supportingText = titleError?.let { err -> { Text(err) } },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("session_title_input")
                )

                OutlinedTextField(
                    value = subjectName,
                    onValueChange = {
                        subjectName = it.take(80)
                        subjectId = subjects.firstOrNull { s -> s.name.equals(it.trim(), true) }?.id.orEmpty()
                    },
                    label = { Text("Subject") },
                    placeholder = { Text("General Study") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (subjects.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        subjects.forEach { s ->
                            FilterChip(
                                selected = subjectName == s.name,
                                onClick = {
                                    subjectName = s.name
                                    subjectId = s.id
                                },
                                label = { Text(s.name) }
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                    Text(DateUtils.formatFullDate(epochDay))
                }

                Text("Start time", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    listOf(420, 480, 540, 600, 660, 720, 840, 960, 1080, 1140, 1200, 1260).forEach { mins ->
                        FilterChip(
                            selected = startMinutes == mins,
                            onClick = { startMinutes = mins },
                            label = { Text(DateUtils.formatMinutesOfDay(mins)) }
                        )
                    }
                }

                Text("Duration", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    listOf(30, 45, 60, 90, 120, 180).forEach { dur ->
                        FilterChip(
                            selected = durationMinutes == dur,
                            onClick = { durationMinutes = dur },
                            label = { Text(if (dur < 60) "${dur}m" else "${DateUtils.formatHours(dur / 60.0)}") }
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(400) },
                    label = { Text("Focus goal / notes") },
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = title.trim()
                    if (trimmed.isEmpty()) {
                        titleError = "Please enter a session title"
                        return@Button
                    }
                    onSave(
                        trimmed,
                        subjectId,
                        subjectName.trim().ifBlank { "General Study" },
                        epochDay,
                        startMinutes,
                        durationMinutes,
                        notes
                    )
                },
                modifier = Modifier.testTag("save_session_button")
            ) {
                Text(if (initialSession == null) "Schedule" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun NoteEditorDialog(
    initialNote: StudyNote? = null,
    subjects: List<StudySubject>,
    onDismiss: () -> Unit,
    onSave: (title: String, content: String, subjectName: String, tagsRaw: String) -> Unit
) {
    var title by remember { mutableStateOf(initialNote?.title.orEmpty()) }
    var content by remember { mutableStateOf(initialNote?.content.orEmpty()) }
    var subjectName by remember {
        mutableStateOf(initialNote?.subjectName ?: subjects.firstOrNull()?.name ?: "General")
    }
    var tagsRaw by remember { mutableStateOf(initialNote?.tags?.joinToString(", ").orEmpty()) }
    var titleError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialNote == null) "New Note" else "Edit Note",
                style = MaterialTheme.typography.headlineMedium
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it.take(140)
                        titleError = null
                    },
                    label = { Text("Note title *") },
                    placeholder = { Text("e.g., Operating Systems — Deadlocks") },
                    isError = titleError != null,
                    supportingText = titleError?.let { err -> { Text(err) } },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_title_input")
                )

                OutlinedTextField(
                    value = subjectName,
                    onValueChange = { subjectName = it.take(80) },
                    label = { Text("Subject") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (subjects.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        subjects.forEach { s ->
                            FilterChip(
                                selected = subjectName == s.name,
                                onClick = { subjectName = s.name },
                                label = { Text(s.name) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it.take(10000) },
                    label = { Text("Content") },
                    placeholder = { Text("Write key concepts, formulas, or lecture notes...") },
                    minLines = 5,
                    maxLines = 10,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_content_input")
                )

                OutlinedTextField(
                    value = tagsRaw,
                    onValueChange = { tagsRaw = it.take(200) },
                    label = { Text("Tags (comma separated)") },
                    placeholder = { Text("midterm, important, unit3") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = title.trim()
                    if (trimmed.isEmpty()) {
                        titleError = "Please enter a note title"
                        return@Button
                    }
                    onSave(trimmed, content, subjectName.trim().ifBlank { "General" }, tagsRaw)
                },
                modifier = Modifier.testTag("save_note_button")
            ) {
                Text(if (initialNote == null) "Save Note" else "Update")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
