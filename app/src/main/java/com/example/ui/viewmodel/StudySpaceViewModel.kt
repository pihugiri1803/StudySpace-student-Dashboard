package com.example.ui.viewmodel

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.DateUtils
import com.example.core.LocalPreferences
import com.example.core.userFriendlyFirestoreError
import com.example.data.StudyNote
import com.example.data.StudySession
import com.example.data.StudySpaceRepository
import com.example.data.StudySubject
import com.example.data.StudyTask
import com.example.data.SubjectColor
import com.example.data.TaskCategory
import com.example.data.TaskPriority
import com.example.data.ThemeMode
import com.example.data.UiState
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DailyProductivityPoint(
    val epochDay: Int,
    val label: String,
    val completedTasks: Int,
    val studyHours: Float,
    val isToday: Boolean
)

class StudySpaceViewModel(
    private val repository: StudySpaceRepository,
    private val localPrefs: LocalPreferences,
    private val currentUserId: String,
    initialDisplayName: String,
    initialEmail: String,
    initialPhotoUrl: String
) : ViewModel() {

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessages = _toastMessages.asSharedFlow()

    val localAvatarPath: StateFlow<String?> = localPrefs.localAvatarPathFlow(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeProfile(currentUserId)
        .toUiState("Failed to load profile")

    val tasksState: StateFlow<UiState<List<StudyTask>>> = repository.observeTasks(currentUserId)
        .toUiState("Failed to load tasks")

    val sessionsState: StateFlow<UiState<List<StudySession>>> = repository.observeSessions(currentUserId)
        .toUiState("Failed to load study sessions")

    val subjectsState: StateFlow<UiState<List<StudySubject>>> = repository.observeSubjects(currentUserId)
        .toUiState("Failed to load subjects")

    val notesState: StateFlow<UiState<List<StudyNote>>> = repository.observeNotes(currentUserId)
        .toUiState("Failed to load notes")

    init {
        viewModelScope.launch {
            val result = repository.ensureUserProfile(
                userId = currentUserId,
                displayName = initialDisplayName,
                email = initialEmail,
                photoUrl = initialPhotoUrl
            )
            result.onFailure {
                emitMessage(userFriendlyFirestoreError(it))
            }
        }
    }

    private fun <T> Flow<T>.toUiState(fallbackError: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, fallbackError, rootError)
                emit(UiState.Error(userFriendlyFirestoreError(rootError)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    private fun emitMessage(message: String) {
        _toastMessages.tryEmit(message)
    }

    // ---- Profile & Preferences ----

    fun updateProfile(
        displayName: String,
        major: String,
        semester: String,
        bio: String,
        dailyStudyGoalHours: Double
    ) {
        viewModelScope.launch {
            repository.updateProfile(
                userId = currentUserId,
                displayName = displayName,
                major = major,
                semester = semester,
                bio = bio,
                dailyStudyGoalHours = dailyStudyGoalHours
            ).onSuccess { emitMessage("Profile updated") }
                .onFailure { emitMessage(userFriendlyFirestoreError(it)) }
        }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            localPrefs.saveThemeMode(mode)
            repository.updateThemeMode(currentUserId, mode)
                .onSuccess { emitMessage("Theme set to ${mode.label}") }
                .onFailure { emitMessage(userFriendlyFirestoreError(it)) }
        }
    }

    fun updateNotificationPrefs(
        notificationsEnabled: Boolean,
        taskRemindersEnabled: Boolean,
        studyStreakRemindersEnabled: Boolean
    ) {
        viewModelScope.launch {
            repository.updateNotificationPreferences(
                userId = currentUserId,
                notificationsEnabled = notificationsEnabled,
                taskRemindersEnabled = taskRemindersEnabled,
                studyStreakRemindersEnabled = studyStreakRemindersEnabled
            ).onFailure { emitMessage(userFriendlyFirestoreError(it)) }
        }
    }

    fun saveLocalAvatar(uri: Uri) {
        viewModelScope.launch {
            localPrefs.saveLocalAvatarFromUri(currentUserId, uri)
                .onSuccess { emitMessage("Profile picture updated on this device") }
                .onFailure { emitMessage("Could not update profile picture") }
        }
    }

    fun resetLocalAvatar() {
        viewModelScope.launch {
            localPrefs.clearLocalAvatar(currentUserId)
            emitMessage("Reverted to account avatar")
        }
    }

    // ---- Tasks ----

    fun addTask(
        title: String,
        description: String,
        priority: TaskPriority,
        category: TaskCategory,
        subjectName: String,
        dueDateEpochDay: Int,
        dueTimeMinutes: Int?
    ) {
        viewModelScope.launch {
            repository.addTask(
                userId = currentUserId,
                title = title,
                description = description,
                priority = priority,
                category = category,
                subjectName = subjectName,
                dueDateEpochDay = dueDateEpochDay,
                dueTimeMinutes = dueTimeMinutes
            ).onSuccess { emitMessage("Task added") }
                .onFailure { emitMessage(userFriendlyFirestoreError(it)) }
        }
    }

    fun updateTask(
        task: StudyTask,
        title: String,
        description: String,
        priority: TaskPriority,
        category: TaskCategory,
        subjectName: String,
        dueDateEpochDay: Int,
        dueTimeMinutes: Int?
    ) {
        viewModelScope.launch {
            repository.updateTask(
                userId = currentUserId,
                taskId = task.id,
                title = title,
                description = description,
                priority = priority,
                category = category,
                subjectName = subjectName,
                dueDateEpochDay = dueDateEpochDay,
                dueTimeMinutes = dueTimeMinutes,
                completed = task.completed,
                completedAtEpochDay = task.completedAtEpochDay
            ).onSuccess { emitMessage("Task updated") }
                .onFailure { emitMessage(userFriendlyFirestoreError(it)) }
        }
    }

    fun toggleTaskCompleted(task: StudyTask) {
        viewModelScope.launch {
            repository.toggleTaskCompleted(currentUserId, task.id, !task.completed)
                .onFailure { emitMessage(userFriendlyFirestoreError(it)) }
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            repository.deleteTask(currentUserId, taskId)
                .onSuccess { emitMessage("Task deleted") }
                .onFailure { emitMessage(userFriendlyFirestoreError(it)) }
        }
    }

    // ---- Study Sessions ----

    fun addSession(
        title: String,
        subjectId: String,
        subjectName: String,
        dateEpochDay: Int,
        startMinutes: Int,
        durationMinutes: Int,
        sessionNotes: String
    ) {
        viewModelScope.launch {
            repository.addSession(
                userId = currentUserId,
                title = title,
                subjectId = subjectId,
                subjectName = subjectName,
                dateEpochDay = dateEpochDay,
                startMinutes = startMinutes,
                durationMinutes = durationMinutes,
                sessionNotes = sessionNotes
            ).onSuccess { emitMessage("Study session scheduled") }
                .onFailure { emitMessage(userFriendlyFirestoreError(it)) }
        }
    }

    fun updateSession(
        session: StudySession,
        title: String,
        subjectId: String,
        subjectName: String,
        dateEpochDay: Int,
        startMinutes: Int,
        durationMinutes: Int,
        sessionNotes: String
    ) {
        viewModelScope.launch {
            repository.updateSession(
                userId = currentUserId,
                sessionId = session.id,
                title = title,
                subjectId = subjectId,
                subjectName = subjectName,
                dateEpochDay = dateEpochDay,
                startMinutes = startMinutes,
                durationMinutes = durationMinutes,
                sessionNotes = sessionNotes,
                completed = session.completed
            ).onSuccess { emitMessage("Session updated") }
                .onFailure { emitMessage(userFriendlyFirestoreError(it)) }
        }
    }

    fun toggleSessionCompleted(session: StudySession, matchedSubject: StudySubject?) {
        val nextCompleted = !session.completed
        viewModelScope.launch {
            repository.toggleSessionCompleted(currentUserId, session, nextCompleted)
                .onSuccess {
                    if (matchedSubject != null) {
                        val delta = if (nextCompleted) session.durationHours() else -session.durationHours()
                        repository.incrementSubjectHours(
                            userId = currentUserId,
                            subjectId = matchedSubject.id,
                            currentHours = matchedSubject.completedHours,
                            deltaHours = delta
                        )
                    }
                    emitMessage(if (nextCompleted) "Session completed!" else "Session marked pending")
                }
                .onFailure { emitMessage(userFriendlyFirestoreError(it)) }
        }
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            repository.deleteSession(currentUserId, sessionId)
                .onSuccess { emitMessage("Session deleted") }
                .onFailure { emitMessage(userFriendlyFirestoreError(it)) }
        }
    }

    // ---- Subjects ----

    fun addSubject(
        name: String,
        code: String,
        color: SubjectColor,
        targetHoursWeekly: Double
    ) {
        viewModelScope.launch {
            repository.addSubject(
                userId = currentUserId,
                name = name,
                code = code,
                color = color,
                targetHoursWeekly = targetHoursWeekly
            ).onSuccess { emitMessage("Subject added") }
                .onFailure { emitMessage(userFriendlyFirestoreError(it)) }
        }
    }

    fun updateSubject(
        subject: StudySubject,
        name: String,
        code: String,
        color: SubjectColor,
        targetHoursWeekly: Double,
        completedHours: Double
    ) {
        viewModelScope.launch {
            repository.updateSubject(
                userId = currentUserId,
                subjectId = subject.id,
                name = name,
                code = code,
                color = color,
                targetHoursWeekly = targetHoursWeekly,
                completedHours = completedHours
            ).onSuccess { emitMessage("Subject updated") }
                .onFailure { emitMessage(userFriendlyFirestoreError(it)) }
        }
    }

    fun logSubjectHours(subject: StudySubject, deltaHours: Double) {
        viewModelScope.launch {
            repository.incrementSubjectHours(
                userId = currentUserId,
                subjectId = subject.id,
                currentHours = subject.completedHours,
                deltaHours = deltaHours
            ).onSuccess { emitMessage("Logged +${DateUtils.formatHours(deltaHours)} for ${subject.name}") }
                .onFailure { emitMessage(userFriendlyFirestoreError(it)) }
        }
    }

    fun deleteSubject(subjectId: String) {
        viewModelScope.launch {
            repository.deleteSubject(currentUserId, subjectId)
                .onSuccess { emitMessage("Subject deleted") }
                .onFailure { emitMessage(userFriendlyFirestoreError(it)) }
        }
    }

    // ---- Notes ----

    fun addNote(
        title: String,
        content: String,
        subjectName: String,
        tagsRaw: String,
        pinned: Boolean = false
    ) {
        val tags = tagsRaw.split(",", "#", " ")
            .map { it.trim() }
            .filter { it.isNotBlank() }
        viewModelScope.launch {
            repository.addNote(
                userId = currentUserId,
                title = title,
                content = content,
                subjectName = subjectName,
                tags = tags,
                pinned = pinned
            ).onSuccess { emitMessage("Note saved") }
                .onFailure { emitMessage(userFriendlyFirestoreError(it)) }
        }
    }

    fun updateNote(
        note: StudyNote,
        title: String,
        content: String,
        subjectName: String,
        tagsRaw: String
    ) {
        val tags = tagsRaw.split(",", "#", " ")
            .map { it.trim() }
            .filter { it.isNotBlank() }
        viewModelScope.launch {
            repository.updateNote(
                userId = currentUserId,
                noteId = note.id,
                title = title,
                content = content,
                subjectName = subjectName,
                tags = tags,
                pinned = note.pinned
            ).onSuccess { emitMessage("Note updated") }
                .onFailure { emitMessage(userFriendlyFirestoreError(it)) }
        }
    }

    fun toggleNotePinned(note: StudyNote) {
        viewModelScope.launch {
            repository.toggleNotePinned(currentUserId, note.id, !note.pinned)
                .onFailure { emitMessage(userFriendlyFirestoreError(it)) }
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            repository.deleteNote(currentUserId, noteId)
                .onSuccess { emitMessage("Note deleted") }
                .onFailure { emitMessage(userFriendlyFirestoreError(it)) }
        }
    }

    companion object {
        private const val TAG = "StudySpaceVM"
        private const val STOP_TIMEOUT_MS = 5000L

        fun buildWeeklyProductivity(
            tasks: List<StudyTask>,
            sessions: List<StudySession>,
            todayEpochDay: Int = DateUtils.todayEpochDay()
        ): List<DailyProductivityPoint> {
            val days = DateUtils.weekDaysStartingMonday(todayEpochDay)
            return days.map { day ->
                val doneTasks = tasks.count { task ->
                    task.completed && (
                        task.completedAtEpochDay == day ||
                            (task.completedAtEpochDay == 0 && task.dueDateEpochDay == day)
                        )
                }
                val hours = sessions
                    .filter { it.dateEpochDay == day }
                    .sumOf { if (it.completed) it.durationHours() else 0.0 }
                    .toFloat()
                DailyProductivityPoint(
                    epochDay = day,
                    label = DateUtils.formatDayLabel(day).take(3),
                    completedTasks = doneTasks,
                    studyHours = hours,
                    isToday = day == todayEpochDay
                )
            }
        }
    }
}
