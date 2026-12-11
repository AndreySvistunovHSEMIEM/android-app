package ru.orbita.calendar.domain

import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.util.UUID

enum class Category(val key: String, val label: String) {
    WORK("work", "Работа"),
    PERSONAL("personal", "Личное"),
    STUDY("study", "Учёба"),
    SPACE("space", "Космос")
}

data class Event(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val date: LocalDate,
    val start: LocalTime? = LocalTime.of(10, 0),
    val end: LocalTime? = LocalTime.of(11, 0),
    val allDay: Boolean = false,
    val category: Category = Category.PERSONAL,
    val location: String = "",
    val description: String = "",
    val completed: Boolean = false
)

enum class EventError { TITLE, DATE, TIME, LOCATION, DESCRIPTION }

object EventRules {
    val earliest = LocalDate.of(1900, 1, 1)
    val latest = LocalDate.of(2100, 12, 31)
    val order: Comparator<Event> = compareBy(
        { it.date }, { !it.allDay }, { it.start }, { it.title.lowercase() }, { it.id }
    )

    fun clean(event: Event): Event = event.copy(
        title = event.title.trim(),
        location = event.location.trim(),
        description = event.description.trim(),
        start = event.start.takeUnless { event.allDay },
        end = event.end.takeUnless { event.allDay }
    )

    fun error(event: Event): EventError? {
        val normalized = clean(event)
        return when {
            normalized.title.isEmpty() || normalized.title.codePointsCount() > 100 -> EventError.TITLE
            normalized.date !in earliest..latest -> EventError.DATE
            !normalized.allDay && (normalized.start == null || normalized.end == null ||
                normalized.end <= normalized.start) -> EventError.TIME
            normalized.location.codePointsCount() > 200 -> EventError.LOCATION
            normalized.description.codePointsCount() > 2000 -> EventError.DESCRIPTION
            else -> null
        }
    }

    fun monthDays(month: YearMonth): List<LocalDate> {
        val first = month.atDay(1)
        val start = first.minusDays((first.dayOfWeek.value - 1).toLong())
        val rows = (first.dayOfWeek.value - 1 + month.lengthOfMonth() + 6) / 7
        return List(rows * 7) { start.plusDays(it.toLong()) }
    }

    fun weekDays(day: LocalDate): List<LocalDate> {
        val monday = day.minusDays((day.dayOfWeek.value - 1).toLong())
        return List(7) { monday.plusDays(it.toLong()) }
    }

    fun search(events: List<Event>, query: String, category: Category?): List<Event> {
        val term = query.trim()
        return events.filter { event ->
            (category == null || event.category == category) &&
                (term.isEmpty() || listOf(event.title, event.location, event.description).any {
                    it.contains(term, ignoreCase = true)
                })
        }.sortedWith(order)
    }

    private fun String.codePointsCount() = codePointCount(0, length)
}

fun demoEvents(today: LocalDate): List<Event> = listOf(
    Event("demo-planning", "Планирование недели", today, LocalTime.of(10, 0), LocalTime.of(10, 45),
        category = Category.WORK, location = "Центр управления", description = "Выбрать главные задачи недели."),
    Event("demo-walk", "Время для себя", today, LocalTime.of(18, 30), LocalTime.of(19, 30),
        location = "Парк", description = "Прогулка после работы."),
    Event("demo-study", "Практика Kotlin", today.plusDays(1), LocalTime.of(14, 0), LocalTime.of(15, 30),
        category = Category.STUDY),
    Event("demo-stars", "Вечер под звёздами", today.plusDays(2), LocalTime.of(21, 0), LocalTime.of(22, 30),
        category = Category.SPACE, location = "За городом", description = "Проверить погоду перед поездкой."),
    Event("demo-day-off", "День без спешки", today.plusDays(5), start = null, end = null, allDay = true)
)
