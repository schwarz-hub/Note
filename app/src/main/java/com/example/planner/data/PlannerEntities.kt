package com.example.planner.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entita poznámky ukladaná do lokálnej Room databázy.
 * Obsahuje aj farebné rozlíšenie a plánované sci-fi upozornenie.
 */
@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val content: String,
    val updatedAt: Long = System.currentTimeMillis(),
    val colorKey: String = "AMBER",
    val reminderTimeMillis: Long? = null,
    val reminderSoundId: String = "scifi_01",
)

/**
 * Entita úlohy (tasku) ukladaná do lokálnej Room databázy s farebným rozlíšením.
 */
@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val colorKey: String = "DEFAULT",
)

/**
 * Entita udalosti synchronizovanej z Google Kalendára (schwarz@orbis.sk).
 */
@Entity(tableName = "calendar_events")
data class CalendarEventEntity(
    @PrimaryKey val id: String,
    val calendarId: String,
    val title: String,
    val description: String,
    val location: String,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val isAllDay: Boolean,
    val year: Int,
    val month: Int, // 1..12
    val dayOfMonth: Int,
    val timeLabel: String,
    val accountEmail: String,
)
