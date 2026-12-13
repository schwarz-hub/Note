package com.example.planner

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.planner.data.CalendarEventEntity
import com.example.planner.data.NoteEntity
import com.example.planner.data.PlannerDatabase
import com.example.planner.data.PlannerRepository
import com.example.planner.data.TaskEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * Stav otvoreného editora poznámky vrátane farby a nastavení upozornenia.
 */
@Immutable
data class NoteEditorState(
    val noteId: Int? = null,
    val cloudNoteId: String? = null,
    val title: String = "",
    val content: String = "",
    val colorKey: String = "AMBER",
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val reminderTomorrow: Boolean = false,
    val reminderSoundId: String = "scifi_01",
    val exactReminderMillisOverride: Long? = null,
)

/**
 * Stav synchronizácie s Google Kalendárom (schwarz@orbis.sk).
 */
@Immutable
data class CalendarSyncUiState(
    val targetAccountEmail: String = GoogleCalendarSyncClient.TARGET_ACCOUNT_EMAIL,
    val connectedEmail: String? = null,
    val isSyncing: Boolean = false,
    val lastSyncedAtMillis: Long? = null,
    val errorMessage: String? = null,
    val pendingIntentSender: IntentSender? = null,
)

/**
 * ViewModel prepájajúci Room databázu, sci-fi pripomienky, správu tém, počítadlo a Google Kalendár.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PlannerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: PlannerRepository
    private val prefs = application.getSharedPreferences("dark_planner_prefs", Context.MODE_PRIVATE)

    // Krátkodobý OAuth token uchovávaný výhradne v operačnej pamäti (nie v SharedPreferences)
    private var inMemoryCalendarAccessToken: String? = null

    val notes: StateFlow<List<NoteEntity>>
    val tasks: StateFlow<List<TaskEntity>>
    val calendarEvents: StateFlow<List<CalendarEventEntity>>

    private val _selectedTab = MutableStateFlow(PlannerTab.NOTES)
    val selectedTab: StateFlow<PlannerTab> = _selectedTab.asStateFlow()

    private val _editingNote = MutableStateFlow<NoteEditorState?>(null)
    val editingNote: StateFlow<NoteEditorState?> = _editingNote.asStateFlow()

    private val _editingTask = MutableStateFlow<TaskEntity?>(null)
    val editingTask: StateFlow<TaskEntity?> = _editingTask.asStateFlow()

    private val _showNewTaskDialog = MutableStateFlow(false)
    val showNewTaskDialog: StateFlow<Boolean> = _showNewTaskDialog.asStateFlow()

    private val _activeTheme = MutableStateFlow(
        findThemeById(prefs.getString(KEY_THEME_ID, "obsidian_leather"))
    )
    val activeTheme: StateFlow<NotebookThemeSpec> = _activeTheme.asStateFlow()

    // Počítadlo klikov + zvolený sci-fi zvuk kliku uložené natrvalo v SharedPreferences
    private val _clickCount = MutableStateFlow(
        prefs.getInt(KEY_CLICK_COUNT, 0).coerceAtLeast(0)
    )
    val clickCount: StateFlow<Int> = _clickCount.asStateFlow()

    private val _counterSoundId = MutableStateFlow(
        findSciFiSound(prefs.getString(KEY_COUNTER_SOUND_ID, "scifi_01")).id
    )
    val counterSoundId: StateFlow<String> = _counterSoundId.asStateFlow()

    private val _monthOffset = MutableStateFlow(0)
    val monthOffset: StateFlow<Int> = _monthOffset.asStateFlow()

    private val _calendarSyncState = MutableStateFlow(
        CalendarSyncUiState(
            connectedEmail = prefs.getString(KEY_CONNECTED_CALENDAR_EMAIL, null),
            lastSyncedAtMillis = prefs.getLong(KEY_LAST_CALENDAR_SYNC_MILLIS, 0L)
                .takeIf { it > 0L },
        )
    )
    val calendarSyncState: StateFlow<CalendarSyncUiState> = _calendarSyncState.asStateFlow()

    private val _activeReminderAlert = MutableStateFlow<NoteEntity?>(null)
    val activeReminderAlert: StateFlow<NoteEntity?> = _activeReminderAlert.asStateFlow()

    init {
        val dao = PlannerDatabase.getInstance(application).plannerDao()
        repository = PlannerRepository(dao)

        notes = repository.notes.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList(),
        )
        tasks = repository.tasks.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList(),
        )
        calendarEvents = _monthOffset
            .flatMapLatest { offset ->
                val (year, month) = resolveDisplayedYearMonth(offset)
                repository.observeCalendarEventsForMonth(year, month)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = emptyList(),
            )

        viewModelScope.launch {
            repository.seedInitialDataIfEmpty()
        }

        // Sledovanie aktívnych upozornení v reálnom čase, keď je aplikácia otvorená
        viewModelScope.launch {
            while (true) {
                delay(1_000L)
                val now = System.currentTimeMillis()
                val dueNote = notes.value.firstOrNull { note ->
                    val target = note.reminderTimeMillis
                    target != null && target <= now
                }
                if (dueNote != null) {
                    ReminderScheduler.cancelNoteReminder(getApplication(), dueNote.id)
                    repository.clearNoteReminder(dueNote.id)
                    SciFiSoundPlayer.play(getApplication(), dueNote.reminderSoundId)
                    _activeReminderAlert.value = dueNote
                }
            }
        }
    }

    fun selectTab(tab: PlannerTab) {
        _selectedTab.value = tab
    }

    fun selectTheme(theme: NotebookThemeSpec) {
        _activeTheme.value = theme
        prefs.edit().putString(KEY_THEME_ID, theme.id).apply()
    }

    /**
     * Zvýši počítadlo klikov o 1, okamžite ho uloží a prehrá zvolený sci-fi zvuk.
     */
    fun incrementClickCounter() {
        val updated = (_clickCount.value + 1).coerceAtMost(999_999)
        _clickCount.value = updated
        prefs.edit().putInt(KEY_CLICK_COUNT, updated).apply()
        SciFiSoundPlayer.play(getApplication(), _counterSoundId.value)
    }

    fun selectCounterSound(soundId: String) {
        val valid = findSciFiSound(soundId).id
        _counterSoundId.value = valid
        prefs.edit().putString(KEY_COUNTER_SOUND_ID, valid).apply()
        SciFiSoundPlayer.play(getApplication(), valid)
    }

    fun previewCounterSound() {
        SciFiSoundPlayer.play(getApplication(), _counterSoundId.value)
    }

    /**
     * Vynuluje počítadlo klikov a uloží zmenu.
     */
    fun resetClickCounter() {
        _clickCount.value = 0
        prefs.edit().putInt(KEY_CLICK_COUNT, 0).apply()
    }

    fun dismissReminderAlert() {
        SciFiSoundPlayer.stop()
        _activeReminderAlert.value = null
    }

    fun openNoteEditor(note: NoteEntity? = null, cloudNoteId: String? = null) {
        if (note != null) {
            val reminderCal = Calendar.getInstance()
            val hasReminder = note.reminderTimeMillis != null
            var isTomorrow = false
            if (hasReminder && note.reminderTimeMillis != null) {
                reminderCal.timeInMillis = note.reminderTimeMillis
                val todayCal = Calendar.getInstance()
                isTomorrow = reminderCal.get(Calendar.DAY_OF_YEAR) != todayCal.get(Calendar.DAY_OF_YEAR) ||
                    reminderCal.get(Calendar.YEAR) != todayCal.get(Calendar.YEAR)
            } else {
                reminderCal.add(Calendar.MINUTE, 5)
            }
            _editingNote.value = NoteEditorState(
                noteId = note.id,
                cloudNoteId = cloudNoteId,
                title = note.title,
                content = note.content,
                colorKey = note.colorKey,
                reminderEnabled = hasReminder,
                reminderHour = reminderCal.get(Calendar.HOUR_OF_DAY),
                reminderMinute = reminderCal.get(Calendar.MINUTE),
                reminderTomorrow = isTomorrow,
                reminderSoundId = note.reminderSoundId,
                exactReminderMillisOverride = note.reminderTimeMillis,
            )
        } else {
            val defaultCal = Calendar.getInstance().apply { add(Calendar.MINUTE, 5) }
            _editingNote.value = NoteEditorState(
                colorKey = "AMBER",
                reminderEnabled = false,
                reminderHour = defaultCal.get(Calendar.HOUR_OF_DAY),
                reminderMinute = defaultCal.get(Calendar.MINUTE),
                reminderSoundId = "scifi_01",
            )
        }
    }

    fun updateEditorTitle(title: String) {
        _editingNote.update { it?.copy(title = title) }
    }

    fun updateEditorContent(content: String) {
        _editingNote.update { it?.copy(content = content) }
    }

    fun updateEditorColor(colorKey: String) {
        _editingNote.update { it?.copy(colorKey = colorKey) }
    }

    fun toggleEditorReminder(enabled: Boolean) {
        _editingNote.update { current ->
            if (current == null) return@update null
            if (enabled && current.exactReminderMillisOverride == null) {
                val cal = Calendar.getInstance().apply { add(Calendar.MINUTE, 5) }
                current.copy(
                    reminderEnabled = true,
                    reminderHour = cal.get(Calendar.HOUR_OF_DAY),
                    reminderMinute = cal.get(Calendar.MINUTE),
                    reminderTomorrow = false,
                )
            } else {
                current.copy(
                    reminderEnabled = enabled,
                    exactReminderMillisOverride = null,
                )
            }
        }
    }

    fun setEditorReminderTime(hour: Int, minute: Int, tomorrow: Boolean) {
        _editingNote.update {
            it?.copy(
                reminderHour = hour.coerceIn(0, 23),
                reminderMinute = minute.coerceIn(0, 59),
                reminderTomorrow = tomorrow,
                exactReminderMillisOverride = null,
            )
        }
    }

    fun setEditorReminderInMinutes(minutesFromNow: Int) {
        val target = Calendar.getInstance().apply {
            add(Calendar.MINUTE, minutesFromNow)
        }
        val today = Calendar.getInstance()
        val isTomorrow = target.get(Calendar.DAY_OF_YEAR) != today.get(Calendar.DAY_OF_YEAR) ||
            target.get(Calendar.YEAR) != today.get(Calendar.YEAR)

        _editingNote.update {
            it?.copy(
                reminderEnabled = true,
                reminderHour = target.get(Calendar.HOUR_OF_DAY),
                reminderMinute = target.get(Calendar.MINUTE),
                reminderTomorrow = isTomorrow,
                exactReminderMillisOverride = target.timeInMillis,
            )
        }
    }

    fun setEditorReminderSound(soundId: String) {
        _editingNote.update { it?.copy(reminderSoundId = soundId) }
        SciFiSoundPlayer.play(getApplication(), soundId)
    }

    fun previewSound(soundId: String) {
        SciFiSoundPlayer.play(getApplication(), soundId)
    }

    fun closeNoteEditor() {
        SciFiSoundPlayer.stop()
        _editingNote.value = null
    }

    fun saveCurrentNote(onCloudSave: (suspend (NoteEditorState, Long?) -> String?)? = null) {
        val draft = _editingNote.value ?: return
        SciFiSoundPlayer.stop()
        viewModelScope.launch {
            val triggerMillis = if (draft.reminderEnabled) {
                computeTriggerMillis(draft)
            } else {
                null
            }

            val appContext = getApplication<Application>()
            if (onCloudSave != null) {
                val savedCloudId = onCloudSave(draft, triggerMillis)
                if (savedCloudId != null) {
                    val localAlarmId = savedCloudId.hashCode()
                    if (triggerMillis != null) {
                        ReminderScheduler.scheduleNoteReminder(
                            context = appContext,
                            noteId = localAlarmId,
                            title = draft.title.trim().ifEmpty { "BEZ NÁZVU" },
                            content = draft.content.trim(),
                            triggerAtMillis = triggerMillis,
                            soundId = draft.reminderSoundId,
                        )
                    } else {
                        ReminderScheduler.cancelNoteReminder(appContext, localAlarmId)
                    }
                    _editingNote.value = null
                }
            } else {
                val savedNote = repository.saveNote(
                    existingId = draft.noteId,
                    title = draft.title,
                    content = draft.content,
                    colorKey = draft.colorKey,
                    reminderTimeMillis = triggerMillis,
                    reminderSoundId = draft.reminderSoundId,
                )

                if (triggerMillis != null) {
                    ReminderScheduler.scheduleNoteReminder(
                        context = appContext,
                        noteId = savedNote.id,
                        title = savedNote.title,
                        content = savedNote.content,
                        triggerAtMillis = triggerMillis,
                        soundId = savedNote.reminderSoundId,
                    )
                } else {
                    ReminderScheduler.cancelNoteReminder(appContext, savedNote.id)
                }
                _editingNote.value = null
            }
        }
    }

    fun deleteCurrentNote(onCloudDelete: ((String) -> Unit)? = null) {
        val draft = _editingNote.value ?: return
        SciFiSoundPlayer.stop()
        viewModelScope.launch {
            val cloudId = draft.cloudNoteId
            if (onCloudDelete != null && cloudId != null) {
                ReminderScheduler.cancelNoteReminder(getApplication(), cloudId.hashCode())
                onCloudDelete(cloudId)
                _editingNote.value = null
            } else {
                val noteId = draft.noteId ?: return@launch
                ReminderScheduler.cancelNoteReminder(getApplication(), noteId)
                repository.deleteNote(noteId)
                _editingNote.value = null
            }
        }
    }

    fun triggerCloudReminderAlert(note: NoteEntity) {
        SciFiSoundPlayer.play(getApplication(), note.reminderSoundId)
        _activeReminderAlert.value = note
    }

    fun toggleTask(task: TaskEntity) {
        viewModelScope.launch {
            repository.toggleTask(task)
        }
    }

    fun openTaskEditor(task: TaskEntity) {
        _editingTask.value = task
    }

    fun closeTaskEditor() {
        _editingTask.value = null
    }

    fun saveTaskEdit(task: TaskEntity, newTitle: String, newColorKey: String) {
        viewModelScope.launch {
            repository.updateTaskDetails(task, newTitle, newColorKey)
            _editingTask.value = null
        }
    }

    fun deleteTask(taskId: Int) {
        viewModelScope.launch {
            repository.deleteTask(taskId)
        }
    }

    fun openNewTaskDialog() {
        _showNewTaskDialog.value = true
    }

    fun closeNewTaskDialog() {
        _showNewTaskDialog.value = false
    }

    fun addTask(title: String, colorKey: String) {
        viewModelScope.launch {
            repository.addTask(title, colorKey)
            _showNewTaskDialog.value = false
        }
    }

    fun previousMonth() {
        _monthOffset.update { it - 1 }
    }

    fun nextMonth() {
        _monthOffset.update { it + 1 }
    }

    fun resetToCurrentMonth() {
        _monthOffset.value = 0
    }

    fun syncGoogleCalendar(activityContext: Context) {
        if (_calendarSyncState.value.isSyncing) return
        viewModelScope.launch {
            _calendarSyncState.update {
                it.copy(isSyncing = true, errorMessage = null, pendingIntentSender = null)
            }
            val (year, month) = resolveDisplayedYearMonth(_monthOffset.value)
            val outcome = GoogleCalendarSyncClient.authorizeAndSyncMonth(
                context = activityContext,
                existingAccessToken = inMemoryCalendarAccessToken,
                targetEmail = GoogleCalendarSyncClient.TARGET_ACCOUNT_EMAIL,
                year = year,
                month = month,
            )
            handleCalendarSyncOutcome(outcome, year, month)
        }
    }

    fun onAuthorizationIntentResult(activityContext: Context, intentData: Intent?) {
        viewModelScope.launch {
            _calendarSyncState.update {
                it.copy(isSyncing = true, errorMessage = null, pendingIntentSender = null)
            }
            val (year, month) = resolveDisplayedYearMonth(_monthOffset.value)
            val outcome = GoogleCalendarSyncClient.completeAuthorizationFromIntent(
                context = activityContext,
                intentData = intentData,
                targetEmail = GoogleCalendarSyncClient.TARGET_ACCOUNT_EMAIL,
                year = year,
                month = month,
            )
            handleCalendarSyncOutcome(outcome, year, month)
        }
    }

    fun consumePendingAuthIntent() {
        _calendarSyncState.update { it.copy(pendingIntentSender = null) }
    }

    fun disconnectGoogleCalendar() {
        inMemoryCalendarAccessToken = null
        prefs.edit()
            .remove(KEY_CONNECTED_CALENDAR_EMAIL)
            .remove(KEY_LAST_CALENDAR_SYNC_MILLIS)
            .apply()
        _calendarSyncState.value = CalendarSyncUiState()
        viewModelScope.launch {
            repository.clearAllCalendarEvents()
        }
    }

    private suspend fun handleCalendarSyncOutcome(
        outcome: GoogleCalendarAuthOutcome,
        year: Int,
        month: Int,
    ) {
        when (outcome) {
            is GoogleCalendarAuthOutcome.Authorized -> {
                inMemoryCalendarAccessToken = outcome.accessToken
                repository.replaceCalendarEventsForMonth(year, month, outcome.events)
                val now = System.currentTimeMillis()
                val email = outcome.connectedEmail ?: GoogleCalendarSyncClient.TARGET_ACCOUNT_EMAIL
                prefs.edit()
                    .putString(KEY_CONNECTED_CALENDAR_EMAIL, email)
                    .putLong(KEY_LAST_CALENDAR_SYNC_MILLIS, now)
                    .apply()
                _calendarSyncState.update {
                    it.copy(
                        connectedEmail = email,
                        isSyncing = false,
                        lastSyncedAtMillis = now,
                        errorMessage = null,
                        pendingIntentSender = null,
                    )
                }
            }

            is GoogleCalendarAuthOutcome.NeedsResolution -> {
                _calendarSyncState.update {
                    it.copy(
                        isSyncing = false,
                        errorMessage = null,
                        pendingIntentSender = outcome.intentSender,
                    )
                }
            }

            is GoogleCalendarAuthOutcome.Error -> {
                inMemoryCalendarAccessToken = null
                _calendarSyncState.update {
                    it.copy(
                        isSyncing = false,
                        errorMessage = outcome.message,
                        pendingIntentSender = null,
                    )
                }
            }
        }
    }

    private fun resolveDisplayedYearMonth(offset: Int): Pair<Int, Int> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, offset)
        }
        return cal.get(Calendar.YEAR) to (cal.get(Calendar.MONTH) + 1)
    }

    private fun computeTriggerMillis(draft: NoteEditorState): Long {
        val overrideMillis = draft.exactReminderMillisOverride
        if (overrideMillis != null && overrideMillis > System.currentTimeMillis()) {
            return overrideMillis
        }
        val cal = Calendar.getInstance().apply {
            if (draft.reminderTomorrow) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
            set(Calendar.HOUR_OF_DAY, draft.reminderHour)
            set(Calendar.MINUTE, draft.reminderMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (!draft.reminderTomorrow && cal.timeInMillis <= System.currentTimeMillis()) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    override fun onCleared() {
        super.onCleared()
        inMemoryCalendarAccessToken = null
        SciFiSoundPlayer.stop()
    }

    companion object {
        private const val KEY_THEME_ID = "selected_theme_id"
        private const val KEY_CLICK_COUNT = "click_counter_value"
        private const val KEY_COUNTER_SOUND_ID = "click_counter_sound_id"
        private const val KEY_CONNECTED_CALENDAR_EMAIL = "connected_google_calendar_email"
        private const val KEY_LAST_CALENDAR_SYNC_MILLIS = "last_google_calendar_sync_millis"
    }
}
