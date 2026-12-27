package com.example.data

import androidx.annotation.Keep
import com.example.core.DateUtils
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class TaskPriority(val label: String) {
    HIGH("High"),
    MEDIUM("Medium"),
    LOW("Low");

    companion object {
        fun fromRaw(raw: String?): TaskPriority =
            enumValues<TaskPriority>().firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class TaskCategory(val label: String) {
    COLLEGE("College"),
    PERSONAL("Personal"),
    PROJECTS("Projects"),
    EXAMS("Exams");

    companion object {
        fun fromRaw(raw: String?): TaskCategory =
            enumValues<TaskCategory>().firstOrNull { it.name == raw } ?: COLLEGE
    }
}

enum class SubjectColor(val label: String, val hex: Long) {
    INDIGO("Indigo", 0xFF4F46E5),
    VIOLET("Violet", 0xFF7C3AED),
    BLUE("Blue", 0xFF2563EB),
    TEAL("Teal", 0xFF0D9488),
    AMBER("Amber", 0xFFD97706),
    ROSE("Rose", 0xFFE11D48),
    EMERALD("Emerald", 0xFF059669);

    companion object {
        fun fromRaw(raw: String?): SubjectColor =
            enumValues<SubjectColor>().firstOrNull { it.name == raw } ?: INDIGO
    }
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromRaw(raw: String?): ThemeMode =
            enumValues<ThemeMode>().firstOrNull { it.name == raw } ?: SYSTEM
    }
}

enum class AiMode(val label: String, val shortLabel: String, val promptHint: String) {
    DOUBT("Academic Doubt", "Doubt", "Ask any academic doubt or paste a problem..."),
    EXPLAIN("Explain Topic", "Explain", "Enter a concept to break down clearly..."),
    SUMMARIZE("Summarize Notes", "Summarize", "Paste lecture notes to summarize concisely..."),
    QUIZ("Generate Quiz", "Quiz", "Enter a topic for a 5-question practice quiz..."),
    PLAN("Study Plan", "Plan", "Describe your exam date, subjects, and daily hours...");

    companion object {
        fun fromRaw(raw: String?): AiMode =
            enumValues<AiMode>().firstOrNull { it.name == raw } ?: DOUBT
    }
}

enum class AiRole {
    USER,
    MODEL;

    companion object {
        fun fromRaw(raw: String?): AiRole =
            enumValues<AiRole>().firstOrNull { it.name == raw } ?: MODEL
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val major: String = "",
    val semester: String = "",
    val bio: String = "",
    val dailyStudyGoalHours: Double = 4.0,
    val themeMode: String = ThemeMode.SYSTEM.name,
    val notificationsEnabled: Boolean = true,
    val taskRemindersEnabled: Boolean = true,
    val studyStreakRemindersEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedThemeMode(): ThemeMode = ThemeMode.fromRaw(themeMode)
}

@Keep
@IgnoreExtraProperties
data class StudyTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val priority: String = TaskPriority.MEDIUM.name,
    val category: String = TaskCategory.COLLEGE.name,
    val subjectName: String = "",
    val dueDateEpochDay: Int = DateUtils.todayEpochDay(),
    val dueTimeMinutes: Int? = null,
    val completed: Boolean = false,
    val completedAtEpochDay: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedPriority(): TaskPriority = TaskPriority.fromRaw(priority)
    fun resolvedCategory(): TaskCategory = TaskCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class StudySession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subjectId: String = "",
    val subjectName: String = "",
    val dateEpochDay: Int = DateUtils.todayEpochDay(),
    val startMinutes: Int = 600,
    val durationMinutes: Int = 60,
    val sessionNotes: String = "",
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun durationHours(): Double = durationMinutes / 60.0
}

@Keep
@IgnoreExtraProperties
data class StudySubject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val code: String = "",
    val colorKey: String = SubjectColor.INDIGO.name,
    val targetHoursWeekly: Double = 4.0,
    val completedHours: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedColor(): SubjectColor = SubjectColor.fromRaw(colorKey)
    fun progressFraction(): Float =
        if (targetHoursWeekly <= 0.0) 0f
        else (completedHours / targetHoursWeekly).toFloat().coerceIn(0f, 1f)
}

@Keep
@IgnoreExtraProperties
data class StudyNote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val content: String = "",
    val subjectName: String = "",
    val tags: List<String> = emptyList(),
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = AiRole.USER.name,
    val mode: String = AiMode.DOUBT.name,
    val content: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun resolvedRole(): AiRole = AiRole.fromRaw(role)
    fun resolvedMode(): AiMode = AiMode.fromRaw(mode)
}
