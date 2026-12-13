package com.example.planner.firebase

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private val VALID_COLOR_KEYS = setOf(
    "DEFAULT", "AMBER", "CRIMSON", "EMERALD", "COBALT", "VIOLET", "BRONZE"
)

/**
 * Cloud repozitár pre synchronizáciu poznámok, úloh a profilu cez pomenovanú Firestore databázu.
 */
class CloudPlannerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Používateľ musí byť prihlásený cez Google.")
    }

    private fun sanitizeColorKey(raw: String): String {
        return if (raw in VALID_COLOR_KEYS) raw else "AMBER"
    }

    fun observeNotes(userId: String): Flow<List<CloudNote>> = flow {
        require(userId.isNotBlank()) { "userId nesmie byť prázdny." }
        val path = "users/$userId/notes"
        emitAll(
            db.collection("users").document(userId).collection("notes")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudNote::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending {
                        it.localUpdatedAtMillis.takeIf { ts -> ts > 0L }
                            ?: (it.updatedAt?.toDate()?.time ?: 0L)
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeTasks(userId: String): Flow<List<CloudTask>> = flow {
        require(userId.isNotBlank()) { "userId nesmie byť prázdny." }
        val path = "users/$userId/tasks"
        emitAll(
            db.collection("users").document(userId).collection("tasks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudTask::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedWith(
                        compareBy<CloudTask> { it.completed }
                            .thenByDescending {
                                it.localCreatedAtMillis.takeIf { ts -> ts > 0L }
                                    ?: (it.createdAt?.toDate()?.time ?: 0L)
                            }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        userId: String,
        displayName: String,
        email: String?,
        selectedThemeId: String,
        clickCount: Int,
        counterSoundId: String,
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Nesúlad prihláseného používateľa." }
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            val cleanName = displayName.trim().ifEmpty { "Dark Planner" }.take(80)
            val cleanEmail = email?.trim()?.take(120)
            val cleanTheme = selectedThemeId.trim().ifEmpty { "obsidian_leather" }.take(40)
            val cleanCount = clickCount.coerceIn(0, 999_999).toLong()
            val cleanSound = counterSoundId.trim().ifEmpty { "scifi_01" }.take(32)

            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "email" to cleanEmail,
                    "selectedThemeId" to cleanTheme,
                    "clickCount" to cleanCount,
                    "counterSoundId" to cleanSound,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updatePayload = mutableMapOf<String, Any>(
                    "displayName" to cleanName,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (cleanEmail != null) {
                    updatePayload["email"] = cleanEmail
                }
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateUserPreferences(
        userId: String,
        selectedThemeId: String,
        clickCount: Int,
        counterSoundId: String,
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Nesúlad prihláseného používateľa." }
            db.collection("users").document(uid).update(
                mapOf(
                    "selectedThemeId" to selectedThemeId.trim().ifEmpty { "obsidian_leather" }.take(40),
                    "clickCount" to clickCount.coerceIn(0, 999_999).toLong(),
                    "counterSoundId" to counterSoundId.trim().ifEmpty { "scifi_01" }.take(32),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun seedInitialCloudDataIfEmpty(userId: String): Result<Unit> {
        val notesPath = "users/$userId/notes"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val existingNotes = db.collection("users").document(uid).collection("notes").limit(1).get().await()
            if (existingNotes.isEmpty) {
                saveNote(
                    userId = uid,
                    existingId = null,
                    title = "RANNÁ DISCIPLÍNA",
                    content = "Tridsať minút sústredeného čítania pred otvorením správ.\nKrátky prehľad priorít dňa a zápis myšlienok.",
                    colorKey = "AMBER",
                    reminderTimeMillis = null,
                    reminderSoundId = "scifi_01",
                )
                saveNote(
                    userId = uid,
                    existingId = null,
                    title = "NÁPADY NA PROJEKT",
                    content = "Minimalistické tmavé rozhranie bez rušivých prvkov.\nKonzistentné denné návyky a večerná reflexia.",
                    colorKey = "COBALT",
                    reminderTimeMillis = null,
                    reminderSoundId = "scifi_01",
                )
            }
            val existingTasks = db.collection("users").document(uid).collection("tasks").limit(1).get().await()
            if (existingTasks.isEmpty) {
                addTask(uid, "PREČÍTAŤ 20 STRÁN KNIHY", "EMERALD", completed = false)
                addTask(uid, "DOKONČIŤ TÝŽDENNÝ PLÁN", "AMBER", completed = true)
                addTask(uid, "VEČERNÁ PRECHÁDZKA BEZ TELEFÓNU", "VIOLET", completed = false)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, notesPath)
            Result.failure(e)
        }
    }

    suspend fun saveNote(
        userId: String,
        existingId: String?,
        title: String,
        content: String,
        colorKey: String,
        reminderTimeMillis: Long?,
        reminderSoundId: String,
    ): Result<String> {
        var docPath = "users/$userId/notes"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanTitle = title.trim().ifEmpty { "BEZ NÁZVU" }.take(160)
            val cleanContent = content.trim().take(10000)
            val cleanColor = sanitizeColorKey(colorKey)
            val cleanSound = reminderSoundId.trim().ifEmpty { "scifi_01" }.take(32)
            val nowMillis = System.currentTimeMillis()
            val notesCol = db.collection("users").document(uid).collection("notes")

            if (!existingId.isNullOrBlank()) {
                val docRef = notesCol.document(existingId)
                docPath = docRef.path
                val updateMap = mutableMapOf<String, Any>(
                    "title" to cleanTitle,
                    "content" to cleanContent,
                    "colorKey" to cleanColor,
                    "reminderSoundId" to cleanSound,
                    "localUpdatedAtMillis" to nowMillis,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (reminderTimeMillis != null && reminderTimeMillis >= 0L) {
                    updateMap["reminderTimeMillis"] = reminderTimeMillis
                } else {
                    updateMap["reminderTimeMillis"] = FieldValue.delete()
                }
                docRef.update(updateMap).await()
                Result.success(docRef.id)
            } else {
                val docRef = notesCol.document()
                docPath = docRef.path
                val createMap = mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "content" to cleanContent,
                    "colorKey" to cleanColor,
                    "reminderTimeMillis" to reminderTimeMillis?.takeIf { it >= 0L },
                    "reminderSoundId" to cleanSound,
                    "localUpdatedAtMillis" to nowMillis,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(createMap).await()
                Result.success(docRef.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val op = if (existingId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE
            handleFirestoreError(e, op, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearNoteReminder(userId: String, noteId: String): Result<Unit> {
        val docPath = "users/$userId/notes/$noteId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(noteId.isNotBlank())
            db.collection("users").document(uid).collection("notes").document(noteId)
                .update(
                    mapOf(
                        "reminderTimeMillis" to FieldValue.delete(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteNote(userId: String, noteId: String): Result<Unit> {
        val docPath = "users/$userId/notes/$noteId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(noteId.isNotBlank())
            db.collection("users").document(uid).collection("notes").document(noteId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addTask(
        userId: String,
        title: String,
        colorKey: String,
        completed: Boolean = false,
    ): Result<String> {
        var docPath = "users/$userId/tasks"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanTitle = title.trim().take(200)
            require(cleanTitle.isNotEmpty()) { "Názov úlohy nesmie byť prázdny." }
            val docRef = db.collection("users").document(uid).collection("tasks").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "completed" to completed,
                "colorKey" to sanitizeColorKey(colorKey),
                "localCreatedAtMillis" to System.currentTimeMillis(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleTask(userId: String, taskId: String, newCompleted: Boolean): Result<Unit> {
        val docPath = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(taskId.isNotBlank())
            db.collection("users").document(uid).collection("tasks").document(taskId)
                .update(
                    mapOf(
                        "completed" to newCompleted,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTaskDetails(
        userId: String,
        taskId: String,
        newTitle: String,
        newColorKey: String,
    ): Result<Unit> {
        val docPath = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanTitle = newTitle.trim().take(200)
            require(taskId.isNotBlank() && cleanTitle.isNotEmpty())
            db.collection("users").document(uid).collection("tasks").document(taskId)
                .update(
                    mapOf(
                        "title" to cleanTitle,
                        "colorKey" to sanitizeColorKey(newColorKey),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(userId: String, taskId: String): Result<Unit> {
        val docPath = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(taskId.isNotBlank())
            db.collection("users").document(uid).collection("tasks").document(taskId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
