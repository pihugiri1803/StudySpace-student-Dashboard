package com.example.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import coil.compose.AsyncImage
import com.example.R
import com.example.core.DateUtils
import com.example.core.LocalPreferences
import com.example.data.AiStudyRepository
import com.example.data.StudyNote
import com.example.data.StudySession
import com.example.data.StudySpaceRepository
import com.example.data.StudySubject
import com.example.data.StudyTask
import com.example.data.ThemeMode
import com.example.data.UiState
import com.example.ui.auth.signOutUser
import com.example.ui.components.NoteEditorDialog
import com.example.ui.components.StudySessionEditorDialog
import com.example.ui.components.SubjectEditorDialog
import com.example.ui.components.TaskEditorDialog
import com.example.ui.components.UserAvatar
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudyPlannerScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.viewmodel.AiAssistantViewModel
import com.example.ui.viewmodel.StudySpaceViewModel
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

enum class StudyRoute(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val showInBottomBar: Boolean
) {
    DASHBOARD("Dashboard", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, true),
    TASKS("My Tasks", Icons.Rounded.CheckCircle, Icons.Outlined.CheckCircle, true),
    CALENDAR("Calendar", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth, true),
    PLANNER("Study Planner", Icons.Rounded.MenuBook, Icons.Outlined.MenuBook, false),
    NOTES("Notes", Icons.Rounded.Description, Icons.Outlined.Description, true),
    AI_ASSISTANT("AI Assistant", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, true),
    ANALYTICS("Analytics", Icons.Rounded.Analytics, Icons.Outlined.Analytics, false),
    SETTINGS("Settings", Icons.Rounded.Settings, Icons.Outlined.Settings, false)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudySpaceShell(
    user: FirebaseUser,
    localPrefs: LocalPreferences,
    currentThemeMode: ThemeMode
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val uid = user.uid
    val studyVm: StudySpaceViewModel = viewModel(
        key = "study_$uid",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                StudySpaceViewModel(
                    repository = StudySpaceRepository(db),
                    localPrefs = localPrefs,
                    currentUserId = uid,
                    initialDisplayName = user.displayName.orEmpty().ifBlank { "Student" },
                    initialEmail = user.email.orEmpty(),
                    initialPhotoUrl = user.photoUrl?.toString().orEmpty()
                )
            }
        }
    )

    val aiVm: AiAssistantViewModel = viewModel(
        key = "ai_$uid",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                AiAssistantViewModel(
                    aiRepository = AiStudyRepository(),
                    storageRepository = StudySpaceRepository(db),
                    currentUserId = uid
                )
            }
        }
    )

    val profileState by studyVm.profileState.collectAsStateWithLifecycle()
    val tasksState by studyVm.tasksState.collectAsStateWithLifecycle()
    val sessionsState by studyVm.sessionsState.collectAsStateWithLifecycle()
    val subjectsState by studyVm.subjectsState.collectAsStateWithLifecycle()
    val notesState by studyVm.notesState.collectAsStateWithLifecycle()
    val localAvatarPath by studyVm.localAvatarPath.collectAsStateWithLifecycle()

    val aiMessagesState by aiVm.messagesState.collectAsStateWithLifecycle()
    val aiMode by aiVm.selectedMode.collectAsStateWithLifecycle()
    val aiDraft by aiVm.draftPrompt.collectAsStateWithLifecycle()
    val aiStreamState by aiVm.streamState.collectAsStateWithLifecycle()

    val subjects = (subjectsState as? UiState.Success)?.data.orEmpty()
    val allTasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val pendingTasks = allTasks.filter { !it.completed }

    LaunchedEffect(studyVm) {
        studyVm.toastMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    var currentRoute by remember { mutableStateOf(StudyRoute.DASHBOARD) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)

    // Back handler returns to Dashboard from secondary routes
    BackHandler(enabled = currentRoute != StudyRoute.DASHBOARD || drawerState.isOpen) {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else {
            currentRoute = StudyRoute.DASHBOARD
        }
    }

    // Dialog states
    var showTaskDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<StudyTask?>(null) }

    var showSessionDialog by remember { mutableStateOf(false) }
    var editingSession by remember { mutableStateOf<StudySession?>(null) }
    var sessionDefaultDay by remember { mutableIntStateOf(DateUtils.todayEpochDay()) }

    var showSubjectDialog by remember { mutableStateOf(false) }
    var editingSubject by remember { mutableStateOf<StudySubject?>(null) }

    var showNoteDialog by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<StudyNote?>(null) }

    // Sync profile theme to local DataStore if fetched from Firestore
    val profile = (profileState as? UiState.Success)?.data
    val displayName = profile?.displayName?.ifBlank { user.displayName.orEmpty() }?.ifBlank { "Student" } ?: "Student"
    val photoUrl = profile?.photoUrl?.ifBlank { user.photoUrl?.toString().orEmpty() } ?: user.photoUrl?.toString().orEmpty()

    val handleLogout = {
        scope.launch { drawerState.close() }
        signOutUser(credentialManager, scope)
    }

    val drawerContent: @Composable () -> Unit = {
        StudyDrawerContent(
            currentRoute = currentRoute,
            displayName = displayName,
            email = user.email.orEmpty(),
            photoUrl = photoUrl,
            localAvatarPath = localAvatarPath,
            onSelectRoute = { route ->
                currentRoute = route
                scope.launch { drawerState.close() }
            },
            onLogout = handleLogout
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp

        val mainScaffold: @Composable () -> Unit = {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        title = {
                            Text(
                                text = currentRoute.label,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        navigationIcon = {
                            if (!isExpanded) {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier.testTag("open_drawer_button")
                                ) {
                                    Icon(Icons.Rounded.Menu, contentDescription = "Open navigation menu")
                                }
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { currentRoute = StudyRoute.SETTINGS },
                                modifier = Modifier.testTag("topbar_profile_button")
                            ) {
                                UserAvatar(
                                    displayName = displayName,
                                    photoUrl = photoUrl,
                                    localAvatarPath = localAvatarPath,
                                    size = 34.dp
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        )
                    )
                },
                bottomBar = {
                    if (!isExpanded) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp
                        ) {
                            StudyRoute.entries.filter { it.showInBottomBar }.forEach { route ->
                                val selected = currentRoute == route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentRoute = route },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) route.selectedIcon else route.unselectedIcon,
                                            contentDescription = route.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = when (route) {
                                                StudyRoute.TASKS -> "Tasks"
                                                StudyRoute.AI_ASSISTANT -> "AI"
                                                else -> route.label
                                            },
                                            maxLines = 1
                                        )
                                    }
                                )
                            }
                        }
                    }
                },
                floatingActionButton = {
                    when (currentRoute) {
                        StudyRoute.TASKS -> FloatingActionButton(
                            onClick = {
                                editingTask = null
                                showTaskDialog = true
                            },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_add_task")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add task")
                        }
                        StudyRoute.CALENDAR -> FloatingActionButton(
                            onClick = {
                                editingSession = null
                                sessionDefaultDay = DateUtils.todayEpochDay()
                                showSessionDialog = true
                            },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_add_session")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add study session")
                        }
                        StudyRoute.PLANNER -> FloatingActionButton(
                            onClick = {
                                editingSubject = null
                                showSubjectDialog = true
                            },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_add_subject")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add subject")
                        }
                        StudyRoute.NOTES -> FloatingActionButton(
                            onClick = {
                                editingNote = null
                                showNoteDialog = true
                            },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_add_note")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add note")
                        }
                        else -> Unit
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 920.dp)
                    ) {
                        when (currentRoute) {
                            StudyRoute.DASHBOARD -> DashboardScreen(
                                displayNameFallback = displayName,
                                profileState = profileState,
                                tasksState = tasksState,
                                sessionsState = sessionsState,
                                onQuickAddTask = {
                                    editingTask = null
                                    showTaskDialog = true
                                },
                                onToggleTask = studyVm::toggleTaskCompleted,
                                onOpenTasks = { currentRoute = StudyRoute.TASKS },
                                onOpenCalendar = { currentRoute = StudyRoute.CALENDAR },
                                onOpenAiAssistant = { currentRoute = StudyRoute.AI_ASSISTANT }
                            )
                            StudyRoute.TASKS -> TasksScreen(
                                tasksState = tasksState,
                                onAddTask = {
                                    editingTask = null
                                    showTaskDialog = true
                                },
                                onEditTask = { task ->
                                    editingTask = task
                                    showTaskDialog = true
                                },
                                onToggleCompleted = studyVm::toggleTaskCompleted,
                                onDeleteTask = { studyVm.deleteTask(it.id) }
                            )
                            StudyRoute.CALENDAR -> CalendarScreen(
                                sessionsState = sessionsState,
                                tasksState = tasksState,
                                subjects = subjects,
                                onAddSession = { day ->
                                    editingSession = null
                                    sessionDefaultDay = day
                                    showSessionDialog = true
                                },
                                onEditSession = { sess ->
                                    editingSession = sess
                                    showSessionDialog = true
                                },
                                onToggleSession = studyVm::toggleSessionCompleted,
                                onDeleteSession = { studyVm.deleteSession(it.id) },
                                onToggleTask = studyVm::toggleTaskCompleted
                            )
                            StudyRoute.PLANNER -> StudyPlannerScreen(
                                profileState = profileState,
                                subjectsState = subjectsState,
                                sessionsState = sessionsState,
                                onAddSubject = {
                                    editingSubject = null
                                    showSubjectDialog = true
                                },
                                onEditSubject = { subj ->
                                    editingSubject = subj
                                    showSubjectDialog = true
                                },
                                onLogSubjectHours = studyVm::logSubjectHours,
                                onDeleteSubject = { studyVm.deleteSubject(it.id) },
                                onScheduleSession = {
                                    editingSession = null
                                    sessionDefaultDay = DateUtils.todayEpochDay()
                                    showSessionDialog = true
                                }
                            )
                            StudyRoute.NOTES -> NotesScreen(
                                notesState = notesState,
                                onAddNote = {
                                    editingNote = null
                                    showNoteDialog = true
                                },
                                onEditNote = { note ->
                                    editingNote = note
                                    showNoteDialog = true
                                },
                                onTogglePin = studyVm::toggleNotePinned,
                                onDeleteNote = { studyVm.deleteNote(it.id) },
                                onSummarizeWithAi = { note ->
                                    aiVm.prefillForNoteSummary(note.title, note.content)
                                    currentRoute = StudyRoute.AI_ASSISTANT
                                }
                            )
                            StudyRoute.AI_ASSISTANT -> AiAssistantScreen(
                                messagesState = aiMessagesState,
                                selectedMode = aiMode,
                                draftPrompt = aiDraft,
                                streamState = aiStreamState,
                                subjects = subjects,
                                pendingTasks = pendingTasks,
                                onSelectMode = aiVm::selectMode,
                                onUpdateDraft = aiVm::updateDraft,
                                onSendMessage = aiVm::sendMessage,
                                onClearHistory = aiVm::clearHistory,
                                onDismissError = aiVm::dismissError
                            )
                            StudyRoute.ANALYTICS -> AnalyticsScreen(
                                tasksState = tasksState,
                                sessionsState = sessionsState,
                                subjectsState = subjectsState,
                                onOpenPlanner = { currentRoute = StudyRoute.PLANNER }
                            )
                            StudyRoute.SETTINGS -> SettingsScreen(
                                emailFallback = user.email.orEmpty(),
                                nameFallback = displayName,
                                photoFallback = photoUrl,
                                localAvatarPath = localAvatarPath,
                                profileState = profileState,
                                currentThemeMode = currentThemeMode,
                                onSaveProfile = studyVm::updateProfile,
                                onSelectTheme = studyVm::updateThemeMode,
                                onUpdateNotifications = studyVm::updateNotificationPrefs,
                                onPickAvatarUri = studyVm::saveLocalAvatar,
                                onResetAvatar = studyVm::resetLocalAvatar,
                                onLogout = handleLogout
                            )
                        }
                    }
                }
            }
        }

        if (isExpanded) {
            PermanentNavigationDrawer(
                drawerContent = {
                    PermanentDrawerSheet(
                        modifier = Modifier.width(268.dp),
                        drawerContainerColor = MaterialTheme.colorScheme.surface
                    ) {
                        drawerContent()
                    }
                },
                content = mainScaffold
            )
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        modifier = Modifier.width(284.dp),
                        drawerContainerColor = MaterialTheme.colorScheme.surface
                    ) {
                        drawerContent()
                    }
                },
                content = mainScaffold
            )
        }
    }

    // Dialogs
    if (showTaskDialog) {
        TaskEditorDialog(
            initialTask = editingTask,
            subjects = subjects,
            onDismiss = { showTaskDialog = false },
            onSave = { title, desc, priority, category, subj, day, time ->
                val target = editingTask
                if (target == null) {
                    studyVm.addTask(title, desc, priority, category, subj, day, time)
                } else {
                    studyVm.updateTask(target, title, desc, priority, category, subj, day, time)
                }
                showTaskDialog = false
            }
        )
    }

    if (showSessionDialog) {
        StudySessionEditorDialog(
            initialSession = editingSession,
            defaultEpochDay = sessionDefaultDay,
            subjects = subjects,
            onDismiss = { showSessionDialog = false },
            onSave = { title, subjId, subjName, day, start, dur, notes ->
                val target = editingSession
                if (target == null) {
                    studyVm.addSession(title, subjId, subjName, day, start, dur, notes)
                } else {
                    studyVm.updateSession(target, title, subjId, subjName, day, start, dur, notes)
                }
                showSessionDialog = false
            }
        )
    }

    if (showSubjectDialog) {
        SubjectEditorDialog(
            initialSubject = editingSubject,
            onDismiss = { showSubjectDialog = false },
            onSave = { name, code, color, targetHrs, doneHrs ->
                val target = editingSubject
                if (target == null) {
                    studyVm.addSubject(name, code, color, targetHrs)
                } else {
                    studyVm.updateSubject(target, name, code, color, targetHrs, doneHrs)
                }
                showSubjectDialog = false
            }
        )
    }

    if (showNoteDialog) {
        NoteEditorDialog(
            initialNote = editingNote,
            subjects = subjects,
            onDismiss = { showNoteDialog = false },
            onSave = { title, content, subjName, tagsRaw ->
                val target = editingNote
                if (target == null) {
                    studyVm.addNote(title, content, subjName, tagsRaw)
                } else {
                    studyVm.updateNote(target, title, content, subjName, tagsRaw)
                }
                showNoteDialog = false
            }
        )
    }
}

@Composable
private fun StudyDrawerContent(
    currentRoute: StudyRoute,
    displayName: String,
    email: String,
    photoUrl: String,
    localAvatarPath: String?,
    onSelectRoute: (StudyRoute) -> Unit,
    onLogout: () -> Unit
) {
    val previewLogo = if (LocalInspectionMode.current) painterResource(R.drawable.ic_studyspace_logo) else null

    Column(
        modifier = Modifier
            .fillMaxHeight()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Brand Header
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = R.drawable.ic_studyspace_logo,
                contentDescription = "StudySpace logo",
                placeholder = previewLogo,
                error = previewLogo,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = "StudySpace",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Smart Study Companion",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        // All 8 Primary Sidebar Items
        StudyRoute.entries.forEach { route ->
            val selected = currentRoute == route
            NavigationDrawerItem(
                label = { Text(route.label) },
                selected = selected,
                onClick = { onSelectRoute(route) },
                icon = {
                    Icon(
                        imageVector = if (selected) route.selectedIcon else route.unselectedIcon,
                        contentDescription = null
                    )
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("nav_${route.name.lowercase()}")
            )
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        // Item 9: Logout
        NavigationDrawerItem(
            label = { Text("Logout") },
            selected = false,
            onClick = onLogout,
            icon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Logout,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.testTag("nav_logout")
        )

        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(12.dp))

        // User Card at Footer
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                UserAvatar(
                    displayName = displayName,
                    photoUrl = photoUrl,
                    localAvatarPath = localAvatarPath,
                    size = 38.dp
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1
                    )
                    if (email.isNotBlank()) {
                        Text(
                            text = email,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
