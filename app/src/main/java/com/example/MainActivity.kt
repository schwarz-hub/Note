package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.planner.CalendarSection
import com.example.planner.LeatherNotebookContainer
import com.example.planner.LocalPlannerTheme
import com.example.planner.NotebookTabBar
import com.example.planner.NotebookTopBar
import com.example.planner.NotesSection
import com.example.planner.PlannerTab
import com.example.planner.PlannerViewModel
import com.example.planner.ReminderScheduler
import com.example.planner.SciFiReminderAlertDialog
import com.example.planner.SettingsDrawerContent
import com.example.planner.TaskFormDialog
import com.example.planner.TasksSection
import com.example.planner.ai.AiCoachSection
import com.example.planner.ai.GeminiCoachViewModel
import com.example.planner.data.NoteEntity
import com.example.planner.data.TaskEntity
import com.example.planner.firebase.AuthScreen
import com.example.planner.firebase.CloudNote
import com.example.planner.firebase.CloudPlannerRepository
import com.example.planner.firebase.CloudSyncViewModel
import com.example.planner.firebase.CloudTask
import com.example.planner.firebase.CloudUiState
import com.example.planner.firebase.authStateFlow
import com.example.planner.firebase.configureAppCheck
import com.example.planner.firebase.signOutUser
import com.example.planner.readLiveClockSnapshot
import com.example.ui.theme.DarkPlannerTheme
import com.example.ui.theme.DangerMuted
import com.example.ui.theme.ObsidianBackground
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // KROK 1: Inicializácia Firebase App Check s launch Intentom pred vytvorením UI a ViewModelov
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(ObsidianBackground.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(ObsidianBackground.toArgb()),
        )
        setContent {
            DarkPlannerTheme {
                AppNavigation()
            }
        }
    }
}

/**
 * Koreňová navigácia strážiaca prístup k Firestore a Gemini AI za prihlásením cez Google Sign-In.
 */
@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            AuthenticatedDarkPlannerHost(
                currentUserId = user.uid,
                userDisplayName = user.displayName,
                userEmail = user.email,
                auth = auth,
            )
        }
    }
}

@Composable
private fun AuthenticatedDarkPlannerHost(
    currentUserId: String,
    userDisplayName: String?,
    userEmail: String?,
    auth: FirebaseAuth,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val plannerViewModel: PlannerViewModel = viewModel(key = "planner_$currentUserId")
    val aiCoachViewModel: GeminiCoachViewModel = viewModel(key = "ai_$currentUserId")
    val cloudSyncViewModel: CloudSyncViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                CloudSyncViewModel(
                    repository = CloudPlannerRepository(db, auth),
                    currentUserId = currentUserId,
                    displayName = userDisplayName ?: userEmail ?: "Dark Planner",
                    email = userEmail,
                )
            }
        },
    )

    val activeTheme by plannerViewModel.activeTheme.collectAsStateWithLifecycle()
    val clickCount by plannerViewModel.clickCount.collectAsStateWithLifecycle()
    val counterSoundId by plannerViewModel.counterSoundId.collectAsStateWithLifecycle()

    LaunchedEffect(currentUserId) {
        cloudSyncViewModel.bootstrapProfileAndSeed(
            selectedThemeId = activeTheme.id,
            clickCount = clickCount,
            counterSoundId = counterSoundId,
        )
    }

    DarkPlannerScreen(
        viewModel = plannerViewModel,
        cloudSyncViewModel = cloudSyncViewModel,
        aiCoachViewModel = aiCoachViewModel,
        accountDisplayName = userDisplayName,
        accountEmail = userEmail,
        onSignOut = {
            signOutUser(credentialManager = credentialManager, scope = scope)
        },
    )
}

/**
 * Hlavná obrazovka aplikácie Dark Planner s ľavým hamburger menu Nastavení,
 * cloudovou synchronizáciou (keď je pripojený účet) a Gemini AI koučom.
 */
@Composable
fun DarkPlannerScreen(
    viewModel: PlannerViewModel = viewModel(),
    cloudSyncViewModel: CloudSyncViewModel? = null,
    aiCoachViewModel: GeminiCoachViewModel = viewModel(),
    accountDisplayName: String? = null,
    accountEmail: String? = null,
    onSignOut: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val localNotes by viewModel.notes.collectAsStateWithLifecycle()
    val localTasks by viewModel.tasks.collectAsStateWithLifecycle()

    val cloudNotesState by (cloudSyncViewModel?.notesState?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf<CloudUiState<List<CloudNote>>>(CloudUiState.Success(emptyList())) })
    val cloudTasksState by (cloudSyncViewModel?.tasksState?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf<CloudUiState<List<CloudTask>>>(CloudUiState.Success(emptyList())) })

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val editingNote by viewModel.editingNote.collectAsStateWithLifecycle()
    val editingTask by viewModel.editingTask.collectAsStateWithLifecycle()
    val showNewTaskDialog by viewModel.showNewTaskDialog.collectAsStateWithLifecycle()
    val activeTheme by viewModel.activeTheme.collectAsStateWithLifecycle()
    val clickCount by viewModel.clickCount.collectAsStateWithLifecycle()
    val counterSoundId by viewModel.counterSoundId.collectAsStateWithLifecycle()
    val monthOffset by viewModel.monthOffset.collectAsStateWithLifecycle()
    val calendarEvents by viewModel.calendarEvents.collectAsStateWithLifecycle()
    val calendarSyncState by viewModel.calendarSyncState.collectAsStateWithLifecycle()
    val activeReminderAlert by viewModel.activeReminderAlert.collectAsStateWithLifecycle()
    val aiUiState by aiCoachViewModel.uiState.collectAsStateWithLifecycle()

    // Mapovanie cloudových záznamov na UI entity so stabilnými prechodnými ID
    val cloudNotesList = (cloudNotesState as? CloudUiState.Success)?.data ?: emptyList()
    val cloudTasksList = (cloudTasksState as? CloudUiState.Success)?.data ?: emptyList()

    val cloudNoteMapping = remember(cloudNotesList) {
        cloudNotesList.mapIndexed { index, cn ->
            val uiId = index + 1
            val entity = NoteEntity(
                id = uiId,
                title = cn.title,
                content = cn.content,
                updatedAt = cn.localUpdatedAtMillis.takeIf { it > 0L }
                    ?: (cn.updatedAt?.toDate()?.time ?: System.currentTimeMillis()),
                colorKey = cn.colorKey,
                reminderTimeMillis = cn.reminderTimeMillis,
                reminderSoundId = cn.reminderSoundId,
            )
            uiId to Pair(entity, cn.id)
        }
    }
    val cloudTaskMapping = remember(cloudTasksList) {
        cloudTasksList.mapIndexed { index, ct ->
            val uiId = index + 1
            val entity = TaskEntity(
                id = uiId,
                title = ct.title,
                isCompleted = ct.completed,
                createdAt = ct.localCreatedAtMillis.takeIf { it > 0L }
                    ?: (ct.createdAt?.toDate()?.time ?: System.currentTimeMillis()),
                colorKey = ct.colorKey,
            )
            uiId to Pair(entity, ct)
        }
    }

    val displayedNotes = if (cloudSyncViewModel != null) {
        cloudNoteMapping.map { it.second.first }
    } else {
        localNotes
    }
    val cloudNoteIdByUiId = remember(cloudNoteMapping) {
        cloudNoteMapping.associate { (uiId, pair) -> uiId to pair.second }
    }

    val displayedTasks = if (cloudSyncViewModel != null) {
        cloudTaskMapping.map { it.second.first }
    } else {
        localTasks
    }
    val cloudTaskByUiId = remember(cloudTaskMapping) {
        cloudTaskMapping.associate { (uiId, pair) -> uiId to pair.second }
    }

    var editingCloudTask by remember { mutableStateOf<CloudTask?>(null) }

    // Kontrola splatných pripomienok pre cloudové poznámky v reálnom čase
    LaunchedEffect(cloudSyncViewModel, cloudNoteMapping) {
        if (cloudSyncViewModel == null) return@LaunchedEffect
        while (true) {
            delay(1_000L)
            val now = System.currentTimeMillis()
            val duePair = cloudNoteMapping.firstOrNull { (_, pair) ->
                val target = pair.first.reminderTimeMillis
                target != null && target <= now
            }
            if (duePair != null) {
                val (entity, cloudId) = duePair.second
                ReminderScheduler.cancelNoteReminder(context, cloudId.hashCode())
                cloudSyncViewModel.clearCloudNoteReminder(cloudId)
                viewModel.triggerCloudReminderAlert(entity)
            }
        }
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    BackHandler(enabled = drawerState.isOpen) {
        coroutineScope.launch { drawerState.close() }
    }

    // Živá aktualizácia hodín a dátumu v reálnom čase
    var clock by remember { mutableStateOf(readLiveClockSnapshot()) }
    LaunchedEffect(Unit) {
        while (true) {
            clock = readLiveClockSnapshot()
            delay(1_000L)
        }
    }

    CompositionLocalProvider(LocalPlannerTheme provides activeTheme) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            scrimColor = Color.Black.copy(alpha = 0.72f),
            drawerContent = {
                SettingsDrawerContent(
                    activeTheme = activeTheme,
                    clickCount = clickCount,
                    counterSoundId = counterSoundId,
                    accountDisplayName = accountDisplayName,
                    accountEmail = accountEmail,
                    onSignOut = if (onSignOut != null) {
                        {
                            coroutineScope.launch { drawerState.close() }
                            onSignOut()
                        }
                    } else null,
                    onSelectTheme = { theme ->
                        viewModel.selectTheme(theme)
                        cloudSyncViewModel?.syncUserPreferences(theme.id, clickCount, counterSoundId)
                    },
                    onIncrementCounter = {
                        viewModel.incrementClickCounter()
                        cloudSyncViewModel?.syncUserPreferences(
                            activeTheme.id,
                            (clickCount + 1).coerceAtMost(999_999),
                            counterSoundId,
                        )
                    },
                    onResetCounter = {
                        viewModel.resetClickCounter()
                        cloudSyncViewModel?.syncUserPreferences(activeTheme.id, 0, counterSoundId)
                    },
                    onSelectCounterSound = { soundId ->
                        viewModel.selectCounterSound(soundId)
                        cloudSyncViewModel?.syncUserPreferences(activeTheme.id, clickCount, soundId)
                    },
                    onPreviewCounterSound = viewModel::previewCounterSound,
                    onCloseDrawer = {
                        coroutineScope.launch { drawerState.close() }
                    },
                )
            },
        ) {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(activeTheme.obsidianBg)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                LeatherNotebookContainer(
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxSize(),
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        NotebookTopBar(
                            clock = clock,
                            onOpenMenu = {
                                coroutineScope.launch { drawerState.open() }
                            },
                        )

                        NotebookTabBar(
                            selectedTab = selectedTab,
                            onSelectTab = { tab ->
                                viewModel.closeNoteEditor()
                                viewModel.selectTab(tab)
                            },
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        AnimatedContent(
                            targetState = selectedTab,
                            transitionSpec = {
                                fadeIn(animationSpec = tween(260)) togetherWith
                                    fadeOut(animationSpec = tween(200))
                            },
                            label = "planner_tab_crossfade",
                            modifier = Modifier.weight(1f),
                        ) { tab ->
                            when (tab) {
                                PlannerTab.NOTES -> {
                                    when (val state = cloudNotesState) {
                                        is CloudUiState.Loading if cloudSyncViewModel != null -> {
                                            CloudLoadingStateBox()
                                        }
                                        is CloudUiState.Error if cloudSyncViewModel != null -> {
                                            CloudErrorStateBox(message = state.message)
                                        }
                                        else -> {
                                            NotesSection(
                                                notes = displayedNotes,
                                                editingNote = editingNote,
                                                onOpenNote = { note ->
                                                    val cloudId = cloudNoteIdByUiId[note.id]
                                                    viewModel.openNoteEditor(note, cloudNoteId = cloudId)
                                                },
                                                onTitleChange = viewModel::updateEditorTitle,
                                                onContentChange = viewModel::updateEditorContent,
                                                onColorChange = viewModel::updateEditorColor,
                                                onToggleReminder = viewModel::toggleEditorReminder,
                                                onChangeReminderTime = viewModel::setEditorReminderTime,
                                                onQuickReminderMinutes = viewModel::setEditorReminderInMinutes,
                                                onSelectSound = viewModel::setEditorReminderSound,
                                                onPreviewSound = viewModel::previewSound,
                                                onSaveNote = {
                                                    if (cloudSyncViewModel != null) {
                                                        viewModel.saveCurrentNote { draft, triggerMillis ->
                                                            cloudSyncViewModel.saveCloudNote(
                                                                existingId = draft.cloudNoteId,
                                                                title = draft.title,
                                                                content = draft.content,
                                                                colorKey = draft.colorKey,
                                                                reminderTimeMillis = triggerMillis,
                                                                reminderSoundId = draft.reminderSoundId,
                                                            ).getOrNull()
                                                        }
                                                    } else {
                                                        viewModel.saveCurrentNote()
                                                    }
                                                },
                                                onDeleteNote = {
                                                    if (cloudSyncViewModel != null) {
                                                        viewModel.deleteCurrentNote { cloudId ->
                                                            cloudSyncViewModel.deleteCloudNote(cloudId)
                                                        }
                                                    } else {
                                                        viewModel.deleteCurrentNote()
                                                    }
                                                },
                                                onCloseEditor = viewModel::closeNoteEditor,
                                            )
                                        }
                                    }
                                }

                                PlannerTab.TASKS -> {
                                    when (val state = cloudTasksState) {
                                        is CloudUiState.Loading if cloudSyncViewModel != null -> {
                                            CloudLoadingStateBox()
                                        }
                                        is CloudUiState.Error if cloudSyncViewModel != null -> {
                                            CloudErrorStateBox(message = state.message)
                                        }
                                        else -> {
                                            TasksSection(
                                                tasks = displayedTasks,
                                                onToggleTask = { task ->
                                                    val cloudTask = cloudTaskByUiId[task.id]
                                                    if (cloudSyncViewModel != null && cloudTask != null) {
                                                        cloudSyncViewModel.toggleCloudTask(cloudTask)
                                                    } else {
                                                        viewModel.toggleTask(task)
                                                    }
                                                },
                                                onEditTask = { task ->
                                                    val cloudTask = cloudTaskByUiId[task.id]
                                                    if (cloudSyncViewModel != null && cloudTask != null) {
                                                        editingCloudTask = cloudTask
                                                    } else {
                                                        viewModel.openTaskEditor(task)
                                                    }
                                                },
                                                onDeleteTask = { uiTaskId ->
                                                    val cloudTask = cloudTaskByUiId[uiTaskId]
                                                    if (cloudSyncViewModel != null && cloudTask != null) {
                                                        cloudSyncViewModel.deleteCloudTask(cloudTask.id)
                                                    } else {
                                                        viewModel.deleteTask(uiTaskId)
                                                    }
                                                },
                                            )
                                        }
                                    }
                                }

                                PlannerTab.CALENDAR -> CalendarSection(
                                    clock = clock,
                                    monthOffset = monthOffset,
                                    calendarEvents = calendarEvents,
                                    syncState = calendarSyncState,
                                    onPreviousMonth = viewModel::previousMonth,
                                    onNextMonth = viewModel::nextMonth,
                                    onResetToday = viewModel::resetToCurrentMonth,
                                    onSyncGoogleCalendar = viewModel::syncGoogleCalendar,
                                    onAuthorizationResult = viewModel::onAuthorizationIntentResult,
                                    onConsumePendingAuthIntent = viewModel::consumePendingAuthIntent,
                                    onDisconnectCalendar = viewModel::disconnectGoogleCalendar,
                                )

                                PlannerTab.AI -> {
                                    val notesDigest = remember(displayedNotes) {
                                        displayedNotes.take(6).joinToString("\n") { note ->
                                            "- ${note.title}: ${note.content.take(140)}"
                                        }
                                    }
                                    val tasksDigest = remember(displayedTasks) {
                                        displayedTasks.take(8).joinToString("\n") { task ->
                                            val mark = if (task.isCompleted) "[x]" else "[ ]"
                                            "$mark ${task.title}"
                                        }
                                    }
                                    AiCoachSection(
                                        uiState = aiUiState,
                                        notesCount = displayedNotes.size,
                                        tasksCount = displayedTasks.size,
                                        notesDigest = notesDigest,
                                        tasksDigest = tasksDigest,
                                        onAskStream = aiCoachViewModel::askCoachStream,
                                        onGenerateTasks = aiCoachViewModel::generateActionTasksFromGoal,
                                        onAddSuggestedTask = { index, title, colorKey ->
                                            if (cloudSyncViewModel != null) {
                                                cloudSyncViewModel.addCloudTask(title, colorKey)
                                            } else {
                                                viewModel.addTask(title, colorKey)
                                            }
                                            aiCoachViewModel.markSuggestedTaskAdded(index)
                                        },
                                    )
                                }
                            }
                        }
                    }

                    val showFab = (selectedTab == PlannerTab.NOTES && editingNote == null) ||
                        selectedTab == PlannerTab.TASKS
                    AnimatedVisibility(
                        visible = showFab,
                        enter = fadeIn(tween(200)) + scaleIn(tween(200)),
                        exit = fadeOut(tween(150)) + scaleOut(tween(150)),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp),
                    ) {
                        FloatingActionButton(
                            onClick = {
                                when (selectedTab) {
                                    PlannerTab.NOTES -> viewModel.openNoteEditor(null)
                                    PlannerTab.TASKS -> viewModel.openNewTaskDialog()
                                    PlannerTab.CALENDAR, PlannerTab.AI -> Unit
                                }
                            },
                            shape = CircleShape,
                            containerColor = activeTheme.pageCardTop,
                            contentColor = activeTheme.accent,
                            elevation = FloatingActionButtonDefaults.elevation(
                                defaultElevation = 6.dp,
                                pressedElevation = 10.dp,
                            ),
                            modifier = Modifier
                                .testTag("planner_add_fab")
                                .border(
                                    width = 1.dp,
                                    color = activeTheme.accentMuted.copy(alpha = 0.65f),
                                    shape = CircleShape,
                                ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(id = R.string.cd_add_fab),
                                tint = activeTheme.accent,
                            )
                        }
                    }
                }
            }
        }

        if (showNewTaskDialog) {
            TaskFormDialog(
                isEdit = false,
                initialTitle = "",
                initialColorKey = "AMBER",
                onDismiss = viewModel::closeNewTaskDialog,
                onConfirm = { title, colorKey ->
                    if (cloudSyncViewModel != null) {
                        cloudSyncViewModel.addCloudTask(title, colorKey)
                        viewModel.closeNewTaskDialog()
                    } else {
                        viewModel.addTask(title, colorKey)
                    }
                },
            )
        }

        val cloudTaskToEdit = editingCloudTask
        val localTaskToEdit = editingTask
        if (cloudTaskToEdit != null) {
            TaskFormDialog(
                isEdit = true,
                initialTitle = cloudTaskToEdit.title,
                initialColorKey = cloudTaskToEdit.colorKey,
                onDismiss = { editingCloudTask = null },
                onConfirm = { newTitle, newColorKey ->
                    cloudSyncViewModel?.updateCloudTaskDetails(cloudTaskToEdit.id, newTitle, newColorKey)
                    editingCloudTask = null
                },
            )
        } else if (localTaskToEdit != null) {
            TaskFormDialog(
                isEdit = true,
                initialTitle = localTaskToEdit.title,
                initialColorKey = localTaskToEdit.colorKey,
                onDismiss = viewModel::closeTaskEditor,
                onConfirm = { newTitle, newColorKey ->
                    viewModel.saveTaskEdit(localTaskToEdit, newTitle, newColorKey)
                },
            )
        }

        val dueNote = activeReminderAlert
        if (dueNote != null) {
            SciFiReminderAlertDialog(
                note = dueNote,
                onDismiss = viewModel::dismissReminderAlert,
            )
        }
    }
}

@Composable
private fun CloudLoadingStateBox() {
    val theme = LocalPlannerTheme.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("cloud_loading_box"),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(color = theme.accent, strokeWidth = 2.dp)
    }
}

@Composable
private fun CloudErrorStateBox(message: String) {
    val theme = LocalPlannerTheme.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(theme.editorFieldBg)
            .border(1.dp, DangerMuted.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
            .padding(14.dp)
            .testTag("cloud_error_box"),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = message,
            fontFamily = FontFamily.Serif,
            fontSize = 11.sp,
            color = DangerMuted,
            textAlign = TextAlign.Center,
        )
    }
}
