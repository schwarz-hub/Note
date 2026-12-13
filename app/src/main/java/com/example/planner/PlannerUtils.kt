package com.example.planner

import android.os.Build
import androidx.compose.runtime.Immutable
import java.text.SimpleDateFormat
import java.time.LocalDateTime
import java.util.Calendar
import java.util.Locale

/**
 * Záložky hlavnej navigácie v zápisníku.
 */
enum class PlannerTab {
    NOTES,
    TASKS,
    CALENDAR,
    AI,
}

/**
 * Snímka aktuálneho času, dátumu a slovenských menín pre hornú lištu.
 */
@Immutable
data class ClockSnapshot(
    val timeText: String,
    val dateLine: String,
    val nameDay: String,
    val currentDay: Int,
    val currentMonth: Int, // 1..12
    val currentYear: Int,
)

/**
 * Dátový model bunky v mesačnej mriežke kalendára.
 */
@Immutable
data class CalendarDayCell(
    val dayNumber: Int?,
    val isToday: Boolean = false,
    val isWeekend: Boolean = false,
)

/**
 * Kompletný model zobrazeného mesiaca v kalendári.
 */
@Immutable
data class CalendarMonthModel(
    val monthTitle: String,
    val year: Int,
    val month: Int, // 1..12
    val cells: List<CalendarDayCell>,
)

private val slovakWeekdaysShort = mapOf(
    Calendar.MONDAY to "PO",
    Calendar.TUESDAY to "UT",
    Calendar.WEDNESDAY to "ST",
    Calendar.THURSDAY to "ŠT",
    Calendar.FRIDAY to "PI",
    Calendar.SATURDAY to "SO",
    Calendar.SUNDAY to "NE",
)

private val slovakMonthsUpper = listOf(
    "JANUÁR", "FEBRUÁR", "MAREC", "APRÍL", "MÁJ", "JÚN",
    "JÚL", "AUGUST", "SEPTEMBER", "OKTÓBER", "NOVEMBER", "DECEMBER",
)

// Natvrdo definovaný zoznam slovenských menín pre kľúčové dátumy + celoročný fallback
private val fixedNameDays = mapOf(
    1 to mapOf(1 to "NOVÝ ROK", 2 to "ALEXANDRA", 6 to "ANTÓNIA", 15 to "DOBROSLAVA", 20 to "DALIBOR"),
    2 to mapOf(2 to "ERIKA", 14 to "VALENTÍN", 24 to "MATEJ"),
    3 to mapOf(8 to "ALAN", 19 to "JOZEF", 25 to "MARIÁN"),
    4 to mapOf(1 to "HUGO", 16 to "DANA", 24 to "JURAJ"),
    5 to mapOf(1 to "FILIP", 12 to "PANKRÁC", 16 to "SVETOZÁR", 24 to "ELA"),
    6 to mapOf(1 to "ŽANETA", 13 to "ANTON", 24 to "JÁN", 29 to "PETER A PAVOL"),
    7 to mapOf(5 to "CYRIL A METOD", 16 to "RÚT", 26 to "ANNA"),
    8 to mapOf(10 to "VAVRINEC", 15 to "MARIA", 20 to "ŠTEFAN"),
    9 to mapOf(1 to "DÁVID", 8 to "MÁRIA", 14 to "ĽUDOMIL", 29 to "MICHAL"),
    10 to mapOf(4 to "FRANTIŠEK", 15 to "TERÉZIA", 28 to "DUŠAN"),
    11 to mapOf(1 to "DENIS", 11 to "MARTIN", 19 to "ALŽBETA", 25 to "KATARÍNA", 30 to "ONDREJ"),
    12 to mapOf(
        1 to "EDMUND", 2 to "BIBIÁNA", 3 to "OLDŘICH", 4 to "BARBORA",
        5 to "OTO", 6 to "MIKULÁŠ", 7 to "AMRÓZ", 8 to "MARÍNA",
        9 to "IZABELA", 10 to "RADÚZ", 11 to "HILDA", 12 to "OTÍLIA",
        13 to "LUCIA", 14 to "BRANISLAVA", 15 to "IVICA", 16 to "ALBÍNA",
        17 to "KORNÉLIA", 18 to "SLÁVA", 19 to "JUDITA", 20 to "DAGMARA",
        21 to "BOHDAN", 22 to "ADELA", 23 to "NADEŽDA", 24 to "ADAM A EVA",
        25 to "1. SVIATOK", 26 to "ŠTEFAN", 27 to "FILOMÉNA", 28 to "IVANA",
        29 to "MILADA", 30 to "DÁVID", 31 to "SILVESTER",
    ),
)

private val fallbackSlovakNames = listOf(
    "TOMÁŠ", "JAKUB", "EMA", "SOFIA", "LUKÁŠ", "HANA", "MAREK", "NINA",
    "SAMUEL", "LAURA", "ADAM", "KLÁRA", "FILIP", "ZUZANA", "MATÚŠ", "ELENA",
    "OLIVER", "NATÁLIA", "MARTIN", "SIMONA", "PETER", "VERONIKA", "DOMINIK", "KRISTÍNA",
)

fun resolveSlovakNameDay(month: Int, day: Int): String {
    val monthMap = fixedNameDays[month]
    if (monthMap != null && monthMap.containsKey(day)) {
        return monthMap.getValue(day)
    }
    val index = ((month * 31) + day) % fallbackSlovakNames.size
    return fallbackSlovakNames[index]
}

/**
 * Načíta aktuálny čas a dátum cez LocalDateTime (API 26+) alebo Calendar fallback.
 */
fun readLiveClockSnapshot(): ClockSnapshot {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val now = LocalDateTime.now()
        val calDayOfWeek = when (now.dayOfWeek.value) {
            1 -> Calendar.MONDAY
            2 -> Calendar.TUESDAY
            3 -> Calendar.WEDNESDAY
            4 -> Calendar.THURSDAY
            5 -> Calendar.FRIDAY
            6 -> Calendar.SATURDAY
            else -> Calendar.SUNDAY
        }
        val dowLabel = slovakWeekdaysShort[calDayOfWeek] ?: "DEŇ"
        val time = "%02d:%02d".format(Locale.ROOT, now.hour, now.minute)
        val dateStr = "$dowLabel · ${now.dayOfMonth}. ${now.monthValue}. ${now.year}"
        ClockSnapshot(
            timeText = time,
            dateLine = dateStr,
            nameDay = resolveSlovakNameDay(now.monthValue, now.dayOfMonth),
            currentDay = now.dayOfMonth,
            currentMonth = now.monthValue,
            currentYear = now.year,
        )
    } else {
        val cal = Calendar.getInstance()
        val dow = slovakWeekdaysShort[cal.get(Calendar.DAY_OF_WEEK)] ?: "DEŇ"
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val month = cal.get(Calendar.MONTH) + 1
        val year = cal.get(Calendar.YEAR)
        val time = SimpleDateFormat("HH:mm", Locale.ROOT).format(cal.time)
        ClockSnapshot(
            timeText = time,
            dateLine = "$dow · $day. $month. $year",
            nameDay = resolveSlovakNameDay(month, day),
            currentDay = day,
            currentMonth = month,
            currentYear = year,
        )
    }
}

/**
 * Vytvorí mriežku dní (Po–Ne) pre zadaný posun mesiacov od aktuálneho mesiaca.
 */
fun buildCalendarMonth(monthOffset: Int, today: ClockSnapshot): CalendarMonthModel {
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, today.currentYear)
        set(Calendar.MONTH, today.currentMonth - 1)
        set(Calendar.DAY_OF_MONTH, 1)
        add(Calendar.MONTH, monthOffset)
    }

    val year = cal.get(Calendar.YEAR)
    val monthZeroBased = cal.get(Calendar.MONTH)
    val month = monthZeroBased + 1
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

    // Prepočet začiatku týždňa tak, aby pondelok mal index 0 a nedeľa 6
    val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
    val leadingEmptyCount = (firstDayOfWeek - Calendar.MONDAY + 7) % 7

    val cells = mutableListOf<CalendarDayCell>()
    repeat(leadingEmptyCount) {
        cells.add(CalendarDayCell(dayNumber = null))
    }

    for (day in 1..daysInMonth) {
        val colIndex = (leadingEmptyCount + day - 1) % 7
        val isToday = year == today.currentYear &&
            month == today.currentMonth &&
            day == today.currentDay
        cells.add(
            CalendarDayCell(
                dayNumber = day,
                isToday = isToday,
                isWeekend = colIndex >= 5,
            )
        )
    }

    // Doplnenie posledného riadku do násobku 7 pre rovnomernú mriežku
    while (cells.size % 7 != 0) {
        cells.add(CalendarDayCell(dayNumber = null))
    }

    val monthName = slovakMonthsUpper.getOrElse(monthZeroBased) { "MESIAC" }
    return CalendarMonthModel(
        monthTitle = "$monthName $year",
        year = year,
        month = month,
        cells = cells,
    )
}

fun formatNoteTimestamp(millis: Long): String {
    val sdf = SimpleDateFormat("dd. MM. HH:mm", Locale.ROOT)
    return sdf.format(millis)
}
