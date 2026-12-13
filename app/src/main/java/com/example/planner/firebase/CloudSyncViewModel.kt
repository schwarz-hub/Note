package com.example.planner.firebase

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface CloudUiState<out T> {
    data object Loading : CloudUiState<Nothing>
    data class Success<T>(val data: T) : CloudUiState<T>
    data class Error(val message: String) : CloudUiState<Nothing>
}

/**
 * ViewModel viazaný na UID prihláseného Google používateľa (key = currentUserId).
 * Synchronizuje poznámky, úlohy a preferencie v Cloud Firestore.
 */
class CloudSyncViewModel(
    private val repository: CloudPlannerRepository,
    val currentUserId: String,
    private val displayName: String,
    private val email: String?,
) : ViewModel() {

    val notesState: StateFlow<CloudUiState<List<CloudNote>>> = repository.observeNotes(currentUserId)
        .map<List<CloudNote>, CloudUiState<List<CloudNote>>> { CloudUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing cloud notes", rootError)
            emit(CloudUiState.Error(rootError.localizedMessage ?: "Nepodarilo sa načítať poznámky z cloudu."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = CloudUiState.Loading,
        )

    val tasksState: StateFlow<CloudUiState<List<CloudTask>>> = repository.observeTasks(currentUserId)
        .map<List<CloudTask>, CloudUiState<List<CloudTask>>> { CloudUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing cloud tasks", rootError)
            emit(CloudUiState.Error(rootError.localizedMessage ?: "Nepodarilo sa načítať úlohy z cloudu."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = CloudUiState.Loading,
        )

    private val _lastSyncError = MutableStateFlow<String?>(null)
    val lastSyncError: StateFlow<String?> = _lastSyncError.asStateFlow()

    fun bootstrapProfileAndSeed(
        selectedThemeId: String,
        clickCount: Int,
        counterSoundId: String,
    ) {
        viewModelScope.launch {
            repository.ensureUserProfile(
                userId = currentUserId,
                displayName = displayName,
                email = email,
                selectedThemeId = selectedThemeId,
                clickCount = clickCount,
                counterSoundId = counterSoundId,
            ).onFailure { err ->
                _lastSyncError.value = err.localizedMessage
            }

            repository.seedInitialCloudDataIfEmpty(currentUserId)
                .onFailure { err ->
                    _lastSyncError.value = err.localizedMessage
                }
        }
    }

    fun syncUserPreferences(
        selectedThemeId: String,
        clickCount: Int,
        counterSoundId: String,
    ) {
        viewModelScope.launch {
            repository.updateUserPreferences(
                userId = currentUserId,
                selectedThemeId = selectedThemeId,
                clickCount = clickCount,
                counterSoundId = counterSoundId,
            )
        }
    }

    suspend fun saveCloudNote(
        existingId: String?,
        title: String,
        content: String,
        colorKey: String,
        reminderTimeMillis: Long?,
        reminderSoundId: String,
    ): Result<String> {
        val result = repository.saveNote(
            userId = currentUserId,
            existingId = existingId,
            title = title,
            content = content,
            colorKey = colorKey,
            reminderTimeMillis = reminderTimeMillis,
            reminderSoundId = reminderSoundId,
        )
        result.onFailure { _lastSyncError.value = it.localizedMessage }
        return result
    }

    fun clearCloudNoteReminder(noteId: String) {
        viewModelScope.launch {
            repository.clearNoteReminder(currentUserId, noteId)
        }
    }

    fun deleteCloudNote(noteId: String) {
        viewModelScope.launch {
            repository.deleteNote(currentUserId, noteId)
                .onFailure { _lastSyncError.value = it.localizedMessage }
        }
    }

    fun addCloudTask(title: String, colorKey: String) {
        viewModelScope.launch {
            repository.addTask(currentUserId, title, colorKey)
                .onFailure { _lastSyncError.value = it.localizedMessage }
        }
    }

    fun toggleCloudTask(task: CloudTask) {
        viewModelScope.launch {
            repository.toggleTask(currentUserId, task.id, !task.completed)
                .onFailure { _lastSyncError.value = it.localizedMessage }
        }
    }

    fun updateCloudTaskDetails(taskId: String, newTitle: String, newColorKey: String) {
        viewModelScope.launch {
            repository.updateTaskDetails(currentUserId, taskId, newTitle, newColorKey)
                .onFailure { _lastSyncError.value = it.localizedMessage }
        }
    }

    fun deleteCloudTask(taskId: String) {
        viewModelScope.launch {
            repository.deleteTask(currentUserId, taskId)
                .onFailure { _lastSyncError.value = it.localizedMessage }
        }
    }

    fun clearSyncError() {
        _lastSyncError.value = null
    }

    private companion object {
        const val TAG = "CloudSyncVM"
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
