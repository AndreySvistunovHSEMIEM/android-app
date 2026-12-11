package ru.orbita.calendar.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EventRulesTest {
    private val day = LocalDate.of(2026, 12, 11)
    private val event = Event(title = "Наблюдение", date = day, category = Category.SPACE)

    @Test fun rejectsWhitespaceAndLongTitles() {
        assertEquals(EventError.TITLE, EventRules.error(event.copy(title = " \t  ")))
        assertEquals(EventError.TITLE, EventRules.error(event.copy(title = "🚀".repeat(101))))
        assertNull(EventRules.error(event.copy(title = "🚀".repeat(100))))
    }

    @Test fun trimsFieldsAndDiscardsUnusedTimes() {
        val clean = EventRules.clean(event.copy(title = "  План  ", location = " Парк ",
            description = " Заметка ", allDay = true))
        assertEquals("План", clean.title)
        assertEquals("Парк", clean.location)
        assertEquals("Заметка", clean.description)
        assertNull(clean.start)
        assertNull(clean.end)
        assertNull(EventRules.error(clean))
    }

    @Test fun rejectsEqualReversedAndMissingTimes() {
        assertEquals(EventError.TIME, EventRules.error(event.copy(end = event.start)))
        assertEquals(EventError.TIME, EventRules.error(event.copy(end = LocalTime.of(9, 0))))
        assertEquals(EventError.TIME, EventRules.error(event.copy(start = null)))
        assertNull(EventRules.error(event))
    }

    @Test fun constrainsDatesAndOptionalFields() {
        assertEquals(EventError.DATE, EventRules.error(event.copy(date = EventRules.earliest.minusDays(1))))
        assertNull(EventRules.error(event.copy(date = EventRules.latest)))
        assertEquals(EventError.LOCATION, EventRules.error(event.copy(location = "о".repeat(201))))
        assertEquals(EventError.DESCRIPTION, EventRules.error(event.copy(description = "о".repeat(2001))))
    }

    @Test fun monthAndWeekBeginOnMondayAndCoverLeapDay() {
        val month = EventRules.monthDays(YearMonth.of(2024, 2))
        assertEquals(DayOfWeek.MONDAY, month.first().dayOfWeek)
        assertEquals(DayOfWeek.SUNDAY, month.last().dayOfWeek)
        assertTrue(LocalDate.of(2024, 2, 29) in month)
        val week = EventRules.weekDays(day)
        assertEquals(LocalDate.of(2026, 12, 7), week.first())
        assertEquals(7, week.size)
    }

    @Test fun searchSpansDatesAndRespectsCategory() {
        val newer = event.copy(title = "Журнал", date = day.plusDays(3), description = "Наблюдение звёзд")
        val earlier = event.copy(title = "Встреча", date = day.minusDays(10), location = "Наблюдение")
        val work = event.copy(category = Category.WORK)
        assertEquals(listOf(earlier, newer), EventRules.search(listOf(work, newer, earlier), "  НАБЛЮДЕНИЕ ", Category.SPACE))
    }
}
