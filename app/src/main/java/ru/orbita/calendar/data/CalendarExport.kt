package ru.orbita.calendar.data

import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import ru.orbita.calendar.domain.Event

object CalendarExport {
    private val dateTime = DateTimeFormatter.ofPattern("uuuuMMdd'T'HHmmss", Locale.ROOT)
    private val date = DateTimeFormatter.BASIC_ISO_DATE

    fun encode(events: List<Event>, now: Instant = Instant.now()): String {
        val lines = buildList {
            addAll(listOf("BEGIN:VCALENDAR", "VERSION:2.0", "PRODID:-//Orbita//Calendar//RU", "CALSCALE:GREGORIAN"))
            for (event in events) {
                add("BEGIN:VEVENT")
                add("UID:${event.id}@orbita.local")
                add("DTSTAMP:${dateTime.withZone(ZoneOffset.UTC).format(now)}Z")
                if (event.allDay) {
                    add("DTSTART;VALUE=DATE:${date.format(event.date)}")
                    add("DTEND;VALUE=DATE:${date.format(event.date.plusDays(1))}")
                } else {
                    add("DTSTART:${dateTime.format(event.date.atTime(requireNotNull(event.start)))}")
                    add("DTEND:${dateTime.format(event.date.atTime(requireNotNull(event.end)))}")
                }
                add("SUMMARY:${escape(event.title)}")
                add("CATEGORIES:${escape(event.category.label)}")
                if (event.location.isNotBlank()) add("LOCATION:${escape(event.location)}")
                if (event.description.isNotBlank()) add("DESCRIPTION:${escape(event.description)}")
                add("END:VEVENT")
            }
            add("END:VCALENDAR")
        }
        return lines.joinToString(separator = "\r\n", postfix = "\r\n", transform = ::fold)
    }

    private fun escape(text: String) = text.replace("\\", "\\\\")
        .replace(Regex("\\r\\n|\\r|\\n")) { "\\n" }
        .replace(",", "\\,").replace(";", "\\;")

    private fun fold(line: String): String = buildString {
        var columns = 0
        var index = 0
        while (index < line.length) {
            val point = line.codePointAt(index)
            val unit = String(Character.toChars(point))
            val width = unit.toByteArray(Charsets.UTF_8).size
            if (columns + width > 75) {
                append("\r\n ")
                columns = 1
            }
            append(unit)
            columns += width
            index += unit.length
        }
    }
}
