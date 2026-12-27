package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ThemeMode
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.SectionHeader
import com.example.ui.components.StudyCard
import com.example.ui.components.UserAvatar

@Composable
fun SettingsScreen(
    emailFallback: String,
    nameFallback: String,
    photoFallback: String,
    localAvatarPath: String?,
    profileState: UiState<UserProfile?>,
    currentThemeMode: ThemeMode,
    onSaveProfile: (name: String, major: String, semester: String, bio: String, goalHours: Double) -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onUpdateNotifications: (all: Boolean, tasks: Boolean, streak: Boolean) -> Unit,
    onPickAvatarUri: (android.net.Uri) -> Unit,
    onResetAvatar: () -> Unit,
    onLogout: () -> Unit
) {
    val profile = (profileState as? UiState.Success)?.data
    var displayName by remember { mutableStateOf(nameFallback) }
    var major by remember { mutableStateOf("") }
    var semester by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var goalText by remember { mutableStateOf("4.0") }
    var notifAll by remember { mutableStateOf(true) }
    var notifTasks by remember { mutableStateOf(true) }
    var notifStreak by remember { mutableStateOf(true) }
    var nameError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(profile) {
        if (profile != null) {
            displayName = profile.displayName.ifBlank { nameFallback }
            major = profile.major
            semester = profile.semester
            bio = profile.bio
            goalText = profile.dailyStudyGoalHours.toString()
            notifAll = profile.notificationsEnabled
            notifTasks = profile.taskRemindersEnabled
            notifStreak = profile.studyStreakRemindersEnabled
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickAvatarUri(uri)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Profile Header & Photo Picker
        item {
            StudyCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    UserAvatar(
                        displayName = displayName.ifBlank { nameFallback },
                        photoUrl = profile?.photoUrl ?: photoFallback,
                        localAvatarPath = localAvatarPath,
                        size = 72.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = displayName.ifBlank { nameFallback },
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = profile?.email?.ifBlank { emailFallback } ?: emailFallback,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("change_avatar_button")
                            ) {
                                Icon(Icons.Rounded.PhotoCamera, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Change Photo")
                            }
                            if (localAvatarPath != null) {
                                TextButton(onClick = onResetAvatar) {
                                    Text("Reset")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Edit Profile Form
        item {
            SectionHeader(title = "Personal & Academic Info", subtitle = "Synced to your private cloud profile")
            Spacer(Modifier.height(8.dp))
            StudyCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = {
                            displayName = it.take(80)
                            nameError = null
                        },
                        label = { Text("Display name *") },
                        isError = nameError != null,
                        supportingText = nameError?.let { e -> { Text(e) } },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_name_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = major,
                            onValueChange = { major = it.take(100) },
                            label = { Text("Major / Branch") },
                            placeholder = { Text("B.Tech CS") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1.3f)
                        )
                        OutlinedTextField(
                            value = semester,
                            onValueChange = { semester = it.take(40) },
                            label = { Text("Semester") },
                            placeholder = { Text("6th Sem") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = goalText,
                        onValueChange = { goalText = it.take(5) },
                        label = { Text("Daily study goal (hours)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it.take(300) },
                        label = { Text("Short bio / focus motto") },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val clean = displayName.trim()
                            if (clean.isEmpty()) {
                                nameError = "Display name cannot be empty"
                                return@Button
                            }
                            val goal = (goalText.toDoubleOrNull() ?: 4.0).coerceIn(0.5, 16.0)
                            onSaveProfile(clean, major, semester, bio, goal)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_profile_button")
                    ) {
                        Text("Save Profile")
                    }
                }
            }
        }

        // Theme Selection
        item {
            SectionHeader(title = "Appearance", subtitle = "Choose light, dark, or system theme")
            Spacer(Modifier.height(8.dp))
            StudyCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        val icon = when (mode) {
                            ThemeMode.SYSTEM -> Icons.Rounded.SettingsBrightness
                            ThemeMode.LIGHT -> Icons.Rounded.LightMode
                            ThemeMode.DARK -> Icons.Rounded.DarkMode
                        }
                        FilterChip(
                            selected = currentThemeMode == mode,
                            onClick = { onSelectTheme(mode) },
                            leadingIcon = { Icon(icon, contentDescription = null) },
                            label = { Text(mode.label) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Notification Preferences
        item {
            SectionHeader(title = "Notifications", subtitle = "Saved to your account preferences")
            Spacer(Modifier.height(8.dp))
            StudyCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PreferenceSwitchRow(
                        title = "Enable notifications",
                        subtitle = "Master switch for study reminders",
                        checked = notifAll,
                        onCheckedChange = {
                            notifAll = it
                            onUpdateNotifications(it, notifTasks, notifStreak)
                        }
                    )
                    PreferenceSwitchRow(
                        title = "Upcoming task deadlines",
                        subtitle = "Remind me before high-priority tasks are due",
                        checked = notifTasks,
                        enabled = notifAll,
                        onCheckedChange = {
                            notifTasks = it
                            onUpdateNotifications(notifAll, it, notifStreak)
                        }
                    )
                    PreferenceSwitchRow(
                        title = "Daily study goal streak",
                        subtitle = "Evening nudge to hit today's target hours",
                        checked = notifStreak,
                        enabled = notifAll,
                        onCheckedChange = {
                            notifStreak = it
                            onUpdateNotifications(notifAll, notifTasks, it)
                        }
                    )
                }
            }
        }

        // Logout Button
        item {
            Button(
                onClick = onLogout,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("settings_logout_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Log Out")
            }
        }

        item { Spacer(Modifier.height(40.dp)) }
    }
}

@Composable
private fun PreferenceSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Rounded.Notifications,
            contentDescription = null,
            tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange
        )
    }
}
