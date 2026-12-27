package com.example.data

import com.example.core.DateUtils
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class StudySpaceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun tasksCol(uid: String) = userDoc(uid).collection("tasks")
    private fun sessionsCol(uid: String) = userDoc(uid).collection("study_sessions")
    private fun subjectsCol(uid: String) = userDoc(uid).collection("subjects")
    private fun notesCol(uid: String) = userDoc(uid).collection("notes")
    private fun aiMessagesCol(uid: String) = userDoc(uid).collection("ai_messages")

    private fun <T> Flow<T>.logAndRethrowFirestoreErrors(uid: String, path: String, op: OperationType): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, op, path)
            }
            throw error
        }

    // ---- Profile ----

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            userDoc(userId).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .logAndRethrowFirestoreErrors(userId, path, OperationType.GET)
        )
    }

    suspend fun ensureUserProfile(
        userId: String,
        displayName: String,
        email: String,
        photoUrl: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed." }
            val ref = userDoc(uid)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val safeName = displayName.trim().ifBlank { "Student" }.take(80)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to email.trim().take(160),
                    "photoUrl" to photoUrl.trim().take(600),
                    "major" to "",
                    "semester" to "",
                    "bio" to "",
                    "dailyStudyGoalHours" to 4.0,
                    "themeMode" to ThemeMode.SYSTEM.name,
                    "notificationsEnabled" to true,
                    "taskRemindersEnabled" to true,
                    "studyStreakRemindersEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        userId: String,
        displayName: String,
        major: String,
        semester: String,
        bio: String,
        dailyStudyGoalHours: Double
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanName = displayName.trim()
            require(cleanName.length in 1..80) { "Display name must be 1–80 characters." }
            val goal = dailyStudyGoalHours.coerceIn(0.5, 16.0)
            userDoc(uid).update(
                mapOf(
                    "displayName" to cleanName,
                    "major" to major.trim().take(100),
                    "semester" to semester.trim().take(40),
                    "bio" to bio.trim().take(300),
                    "dailyStudyGoalHours" to goal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateThemeMode(userId: String, mode: ThemeMode): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            userDoc(uid).update(
                mapOf(
                    "themeMode" to mode.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateNotificationPreferences(
        userId: String,
        notificationsEnabled: Boolean,
        taskRemindersEnabled: Boolean,
        studyStreakRemindersEnabled: Boolean
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            userDoc(uid).update(
                mapOf(
                    "notificationsEnabled" to notificationsEnabled,
                    "taskRemindersEnabled" to taskRemindersEnabled,
                    "studyStreakRemindersEnabled" to studyStreakRemindersEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- Tasks ----

    fun observeTasks(userId: String): Flow<List<StudyTask>> = flow {
        val path = "users/$userId/tasks"
        emitAll(
            tasksCol(userId).snapshots()
                .map { snap ->
                    snap.toObjects(StudyTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareBy<StudyTask> { it.completed }
                                .thenBy { it.dueDateEpochDay }
                                .thenBy { it.resolvedPriority().ordinal }
                        )
                }
                .logAndRethrowFirestoreErrors(userId, path, OperationType.LIST)
        )
    }

    suspend fun addTask(
        userId: String,
        title: String,
        description: String,
        priority: TaskPriority,
        category: TaskCategory,
        subjectName: String,
        dueDateEpochDay: Int,
        dueTimeMinutes: Int?
    ): Result<Unit> {
        var path = "users/$userId/tasks"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanTitle = title.trim()
            require(cleanTitle.length in 1..140) { "Task title must be 1–140 characters." }
            val ref = tasksCol(uid).document()
            path = ref.path
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "title" to cleanTitle,
                "description" to description.trim().take(600),
                "priority" to priority.name,
                "category" to category.name,
                "subjectName" to subjectName.trim().take(80),
                "dueDateEpochDay" to dueDateEpochDay.coerceIn(0, 100000),
                "completed" to false,
                "completedAtEpochDay" to 0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (dueTimeMinutes != null) {
                payload["dueTimeMinutes"] = dueTimeMinutes.coerceIn(0, 1439)
            }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTask(
        userId: String,
        taskId: String,
        title: String,
        description: String,
        priority: TaskPriority,
        category: TaskCategory,
        subjectName: String,
        dueDateEpochDay: Int,
        dueTimeMinutes: Int?,
        completed: Boolean,
        completedAtEpochDay: Int
    ): Result<Unit> {
        val path = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(taskId.isNotBlank())
            val cleanTitle = title.trim()
            require(cleanTitle.length in 1..140) { "Task title must be 1–140 characters." }
            val payload = mutableMapOf<String, Any>(
                "title" to cleanTitle,
                "description" to description.trim().take(600),
                "priority" to priority.name,
                "category" to category.name,
                "subjectName" to subjectName.trim().take(80),
                "dueDateEpochDay" to dueDateEpochDay.coerceIn(0, 100000),
                "completed" to completed,
                "completedAtEpochDay" to completedAtEpochDay.coerceIn(0, 100000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (dueTimeMinutes != null) {
                payload["dueTimeMinutes"] = dueTimeMinutes.coerceIn(0, 1439)
            } else {
                payload["dueTimeMinutes"] = FieldValue.delete()
            }
            tasksCol(uid).document(taskId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleTaskCompleted(userId: String, taskId: String, completed: Boolean): Result<Unit> {
        val path = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            tasksCol(uid).document(taskId).update(
                mapOf(
                    "completed" to completed,
                    "completedAtEpochDay" to if (completed) DateUtils.todayEpochDay() else 0,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(userId: String, taskId: String): Result<Unit> {
        val path = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            tasksCol(uid).document(taskId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- Study Sessions ----

    fun observeSessions(userId: String): Flow<List<StudySession>> = flow {
        val path = "users/$userId/study_sessions"
        emitAll(
            sessionsCol(userId).snapshots()
                .map { snap ->
                    snap.toObjects(StudySession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<StudySession> { it.dateEpochDay }.thenBy { it.startMinutes })
                }
                .logAndRethrowFirestoreErrors(userId, path, OperationType.LIST)
        )
    }

    suspend fun addSession(
        userId: String,
        title: String,
        subjectId: String,
        subjectName: String,
        dateEpochDay: Int,
        startMinutes: Int,
        durationMinutes: Int,
        sessionNotes: String
    ): Result<Unit> {
        var path = "users/$userId/study_sessions"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanTitle = title.trim()
            val cleanSubject = subjectName.trim().ifBlank { "General Study" }
            require(cleanTitle.length in 1..120) { "Session title must be 1–120 characters." }
            val ref = sessionsCol(uid).document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "subjectId" to subjectId.trim().take(128),
                    "subjectName" to cleanSubject.take(80),
                    "dateEpochDay" to dateEpochDay.coerceIn(0, 100000),
                    "startMinutes" to startMinutes.coerceIn(0, 1439),
                    "durationMinutes" to durationMinutes.coerceIn(15, 480),
                    "sessionNotes" to sessionNotes.trim().take(400),
                    "completed" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSession(
        userId: String,
        sessionId: String,
        title: String,
        subjectId: String,
        subjectName: String,
        dateEpochDay: Int,
        startMinutes: Int,
        durationMinutes: Int,
        sessionNotes: String,
        completed: Boolean
    ): Result<Unit> {
        val path = "users/$userId/study_sessions/$sessionId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanTitle = title.trim()
            val cleanSubject = subjectName.trim().ifBlank { "General Study" }
            require(cleanTitle.length in 1..120) { "Session title must be 1–120 characters." }
            sessionsCol(uid).document(sessionId).update(
                mapOf(
                    "title" to cleanTitle,
                    "subjectId" to subjectId.trim().take(128),
                    "subjectName" to cleanSubject.take(80),
                    "dateEpochDay" to dateEpochDay.coerceIn(0, 100000),
                    "startMinutes" to startMinutes.coerceIn(0, 1439),
                    "durationMinutes" to durationMinutes.coerceIn(15, 480),
                    "sessionNotes" to sessionNotes.trim().take(400),
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleSessionCompleted(
        userId: String,
        session: StudySession,
        completed: Boolean
    ): Result<Unit> {
        val path = "users/$userId/study_sessions/${session.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            sessionsCol(uid).document(session.id).update(
                mapOf(
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSession(userId: String, sessionId: String): Result<Unit> {
        val path = "users/$userId/study_sessions/$sessionId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            sessionsCol(uid).document(sessionId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- Subjects ----

    fun observeSubjects(userId: String): Flow<List<StudySubject>> = flow {
        val path = "users/$userId/subjects"
        emitAll(
            subjectsCol(userId).snapshots()
                .map { snap ->
                    snap.toObjects(StudySubject::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name.lowercase() }
                }
                .logAndRethrowFirestoreErrors(userId, path, OperationType.LIST)
        )
    }

    suspend fun addSubject(
        userId: String,
        name: String,
        code: String,
        color: SubjectColor,
        targetHoursWeekly: Double
    ): Result<Unit> {
        var path = "users/$userId/subjects"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanName = name.trim()
            require(cleanName.length in 1..80) { "Subject name must be 1–80 characters." }
            val ref = subjectsCol(uid).document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "code" to code.trim().take(24),
                    "colorKey" to color.name,
                    "targetHoursWeekly" to targetHoursWeekly.coerceIn(0.5, 60.0),
                    "completedHours" to 0.0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSubject(
        userId: String,
        subjectId: String,
        name: String,
        code: String,
        color: SubjectColor,
        targetHoursWeekly: Double,
        completedHours: Double
    ): Result<Unit> {
        val path = "users/$userId/subjects/$subjectId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanName = name.trim()
            require(cleanName.length in 1..80) { "Subject name must be 1–80 characters." }
            subjectsCol(uid).document(subjectId).update(
                mapOf(
                    "name" to cleanName,
                    "code" to code.trim().take(24),
                    "colorKey" to color.name,
                    "targetHoursWeekly" to targetHoursWeekly.coerceIn(0.5, 60.0),
                    "completedHours" to completedHours.coerceIn(0.0, 500.0),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementSubjectHours(
        userId: String,
        subjectId: String,
        currentHours: Double,
        deltaHours: Double
    ): Result<Unit> {
        val path = "users/$userId/subjects/$subjectId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val next = (currentHours + deltaHours).coerceIn(0.0, 500.0)
            subjectsCol(uid).document(subjectId).update(
                mapOf(
                    "completedHours" to next,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSubject(userId: String, subjectId: String): Result<Unit> {
        val path = "users/$userId/subjects/$subjectId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            subjectsCol(uid).document(subjectId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- Notes ----

    fun observeNotes(userId: String): Flow<List<StudyNote>> = flow {
        val path = "users/$userId/notes"
        emitAll(
            notesCol(userId).snapshots()
                .map { snap ->
                    snap.toObjects(StudyNote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<StudyNote> { it.pinned }
                                .thenByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                        )
                }
                .logAndRethrowFirestoreErrors(userId, path, OperationType.LIST)
        )
    }

    suspend fun addNote(
        userId: String,
        title: String,
        content: String,
        subjectName: String,
        tags: List<String>,
        pinned: Boolean = false
    ): Result<Unit> {
        var path = "users/$userId/notes"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanTitle = title.trim()
            val cleanSubject = subjectName.trim().ifBlank { "General" }
            require(cleanTitle.length in 1..140) { "Note title must be 1–140 characters." }
            val cleanTags = tags.map { it.trim().take(32) }.filter { it.isNotBlank() }.distinct().take(10)
            val ref = notesCol(uid).document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "content" to content.trim().take(10000),
                    "subjectName" to cleanSubject.take(80),
                    "tags" to cleanTags,
                    "pinned" to pinned,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateNote(
        userId: String,
        noteId: String,
        title: String,
        content: String,
        subjectName: String,
        tags: List<String>,
        pinned: Boolean
    ): Result<Unit> {
        val path = "users/$userId/notes/$noteId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanTitle = title.trim()
            val cleanSubject = subjectName.trim().ifBlank { "General" }
            require(cleanTitle.length in 1..140) { "Note title must be 1–140 characters." }
            val cleanTags = tags.map { it.trim().take(32) }.filter { it.isNotBlank() }.distinct().take(10)
            notesCol(uid).document(noteId).update(
                mapOf(
                    "title" to cleanTitle,
                    "content" to content.trim().take(10000),
                    "subjectName" to cleanSubject.take(80),
                    "tags" to cleanTags,
                    "pinned" to pinned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleNotePinned(userId: String, noteId: String, pinned: Boolean): Result<Unit> {
        val path = "users/$userId/notes/$noteId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            notesCol(uid).document(noteId).update(
                mapOf(
                    "pinned" to pinned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteNote(userId: String, noteId: String): Result<Unit> {
        val path = "users/$userId/notes/$noteId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            notesCol(uid).document(noteId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- AI Messages ----

    fun observeAiMessages(userId: String): Flow<List<AiMessage>> = flow {
        val path = "users/$userId/ai_messages"
        emitAll(
            aiMessagesCol(userId).snapshots()
                .map { snap ->
                    snap.toObjects(AiMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrowFirestoreErrors(userId, path, OperationType.LIST)
        )
    }

    suspend fun addAiMessage(
        userId: String,
        role: AiRole,
        mode: AiMode,
        content: String
    ): Result<Unit> {
        var path = "users/$userId/ai_messages"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val clean = content.trim().take(12000)
            if (clean.isBlank()) return Result.success(Unit)
            val ref = aiMessagesCol(uid).document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "role" to role.name,
                    "mode" to mode.name,
                    "content" to clean,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearAiHistory(userId: String, messageIds: List<String>): Result<Unit> {
        val path = "users/$userId/ai_messages"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            if (messageIds.isEmpty()) return Result.success(Unit)
            val batch = db.batch()
            messageIds.take(450).forEach { id ->
                batch.delete(aiMessagesCol(uid).document(id))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
