package com.example.planner.data

import kotlinx.coroutines.flow.Flow

/**
 * Repozitár oddeľujúci prístup k Room databáze od ViewModelu.
 */
class PlannerRepository(private val dao: PlannerDao) {

    val notes: Flow<List<NoteEntity>> = dao.observeAllNotes()
    val tasks: Flow<List<TaskEntity>> = dao.observeAllTasks()

    /**
     * Pri úplne prvom spustení vloží základné slovenské ukážkové záznamy s farebným rozlíšením.
     */
    suspend fun seedInitialDataIfEmpty() {
        if (dao.getNotesCount() == 0) {
            dao.insertNote(
                NoteEntity(
                    title = "RANNÁ DISCIPLÍNA",
                    content = "Tridsať minút sústredeného čítania pred otvorením správ.\nKrátky prehľad priorít dňa a zápis myšlienok.",
                    colorKey = "AMBER",
                )
            )
            dao.insertNote(
                NoteEntity(
                    title = "NÁPADY NA PROJEKT",
                    content = "Minimalistické tmavé rozhranie bez rušivých prvkov.\nKonzistentné denné návyky a večerná reflexia.",
                    colorKey = "COBALT",
                )
            )
        }
        if (dao.getTasksCount() == 0) {
            dao.insertTask(
                TaskEntity(
                    title = "PREČÍTAŤ 20 STRÁN KNIHY",
                    isCompleted = false,
                    colorKey = "EMERALD",
                )
            )
            dao.insertTask(
                TaskEntity(
                    title = "DOKONČIŤ TÝŽDENNÝ PLÁN",
                    isCompleted = true,
                    colorKey = "AMBER",
                )
            )
            dao.insertTask(
                TaskEntity(
                    title = "VEČERNÁ PRECHÁDZKA BEZ TELEFÓNU",
                    isCompleted = false,
                    colorKey = "VIOLET",
                )
            )
        }
    }

    /**
     * Uloží poznámku a vráti uloženú entitu vrátane jej databázového ID.
     */
    suspend fun saveNote(
        existingId: Int?,
        title: String,
        content: String,
        colorKey: String,
        reminderTimeMillis: Long?,
        reminderSoundId: String,
    ): NoteEntity {
        val cleanTitle = title.trim().ifEmpty { "BEZ NÁZVU" }
        val cleanContent = content.trim()
        val now = System.currentTimeMillis()
        return if (existingId != null && existingId > 0) {
            val updated = NoteEntity(
                id = existingId,
                title = cleanTitle,
                content = cleanContent,
                updatedAt = now,
                colorKey = colorKey,
                reminderTimeMillis = reminderTimeMillis,
                reminderSoundId = reminderSoundId,
            )
            dao.updateNote(updated)
            updated
        } else {
            val inserted = NoteEntity(
                title = cleanTitle,
                content = cleanContent,
                updatedAt = now,
                colorKey = colorKey,
                reminderTimeMillis = reminderTimeMillis,
                reminderSoundId = reminderSoundId,
            )
            val newId = dao.insertNote(inserted).toInt()
            inserted.copy(id = newId)
        }
    }

    suspend fun clearNoteReminder(noteId: Int) {
        dao.clearNoteReminder(noteId)
    }

    suspend fun deleteNote(noteId: Int) {
        dao.deleteNoteById(noteId)
    }

    suspend fun addTask(title: String, colorKey: String) {
        val cleanTitle = title.trim()
        if (cleanTitle.isNotEmpty()) {
            dao.insertTask(TaskEntity(title = cleanTitle, colorKey = colorKey))
        }
    }

    suspend fun updateTaskDetails(task: TaskEntity, newTitle: String, newColorKey: String) {
        val cleanTitle = newTitle.trim()
        if (cleanTitle.isNotEmpty()) {
            dao.updateTask(task.copy(title = cleanTitle, colorKey = newColorKey))
        }
    }

    suspend fun toggleTask(task: TaskEntity) {
        dao.updateTask(task.copy(isCompleted = !task.isCompleted))
    }

    suspend fun deleteTask(taskId: Int) {
        dao.deleteTaskById(taskId)
    }

    fun observeCalendarEventsForMonth(year: Int, month: Int): Flow<List<CalendarEventEntity>> {
        return dao.observeCalendarEventsForMonth(year, month)
    }

    suspend fun replaceCalendarEventsForMonth(
        year: Int,
        month: Int,
        events: List<CalendarEventEntity>,
    ) {
        dao.deleteCalendarEventsForMonth(year, month)
        if (events.isNotEmpty()) {
            dao.insertCalendarEvents(events)
        }
    }

    suspend fun clearAllCalendarEvents() {
        dao.clearAllCalendarEvents()
    }
}
