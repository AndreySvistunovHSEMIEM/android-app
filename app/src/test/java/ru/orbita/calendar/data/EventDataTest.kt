package ru.orbita.calendar.data

import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.orbita.calendar.domain.Event
import ru.orbita.calendar.domain.EventRules

class EventDataTest {
    private val event = Event(id = "sample", title = "Звёзды", date = LocalDate.of(2026, 12, 11),
        description = "Спустя час\nНа площадке", location = "Парк", completed = true)
    private val now = Instant.parse("2026-12-11T12:00:00Z")

    @Test fun jsonRoundTripPreservesTimedAndAllDayEvents() {
        val allDay = EventRules.clean(event.copy(id = "another", allDay = true))
        val events = listOf(event, allDay)
        assertEquals(events, EventJson.decode(EventJson.encode(events)))
    }

    @Test fun exportPreservesTimeAndExclusiveEndForAllDay() {
        val allDay = EventRules.clean(event.copy(id = "all-day", allDay = true))
        val result = CalendarExport.encode(listOf(event, allDay), now)
        assertTrue(result.contains("DTSTAMP:20261211T120000Z\r\n"))
        assertTrue(result.contains("DTSTART:20261211T100000\r\n"))
        assertTrue(result.contains("DTEND:20261211T110000\r\n"))
        assertTrue(result.contains("DTSTART;VALUE=DATE:20261211\r\nDTEND;VALUE=DATE:20261212\r\n"))
    }

    @Test fun escapesTextAndFoldsLongUtf8Lines() {
        val description = "Запятая, точка; перевод\n" + "лунный свет 🚀 ".repeat(12)
        val result = CalendarExport.encode(listOf(event.copy(description = description)), now)
        val lines = result.split("\r\n")
        assertTrue(lines.all { it.toByteArray(Charsets.UTF_8).size <= 75 })
        assertTrue(lines.any { it.startsWith(" ") })
        assertTrue(result.replace("\r\n ", "").contains("DESCRIPTION:Запятая\\, точка\\; перевод\\n"))
        assertTrue(result.replace("\r\n ", "").contains("лунный свет 🚀 ".repeat(12)))
    }
}
